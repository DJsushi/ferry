package dev.gaens.ferry.fetch

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.yausername.youtubedl_android.YoutubeDLRequest
import dev.gaens.ferry.R
import dev.gaens.ferry.delivery.MediaLibrary
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.mimeType
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.engine.fastYouTube
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SharedLink
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Fetches one item in a folder of its own, which is gone when the job ends, however it ends. */
class FetchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val notifications = Notifications(context, id)
    private val dir = File(context.cacheDir, "fetch/$id")

    override suspend fun doWork(): Result {
        val request = FetchRequest.from(inputData)
        val link = SharedLink.parse(request.link)!!
        var title = request.target?.title ?: link.site
        return try {
            foreground(title)
            var choice = request.choice
            val target = request.target ?: run {
                val links = ReadLinks.of(applicationContext)
                val address = Resolver.canonical(link)
                val item = links.get(address.url)?.takeIf { Options.fit(choice, it.info) in RecentDownloads.of(applicationContext).choices(it.id) }
                    ?: Resolver.resolve(applicationContext, address).single().also { links.put(address.url, it) }
                choice = Options.fit(choice, item.info)
                FetchTarget.of(item)
            }
            title = target.title
            deliver(request.action, target, choice, link.site)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetch failed", e)
            val reason = (e as? ShareFailure)?.messageRes ?: R.string.fetch_failed
            if (id !in Fetches.onScreen) notifications.showResult(notifications.failed(title, applicationContext.getString(reason)))
            Result.failure(workDataOf(ERROR to reason))
        } finally {
            dir.deleteRecursively()
            notifications.cancelProgress()
        }
    }

    private suspend fun foreground(title: String) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        try {
            setForeground(ForegroundInfo(notifications.id, notifications.progress(title, null), type))
        } catch (e: IllegalStateException) {
            // Android 12+ refuses it once Ferry is no longer on screen; the job then has WorkManager's 10 minutes.
            Log.w(TAG, "no foreground service", e)
        }
    }

    private suspend fun fetch(target: FetchTarget, choice: Choice, youTubeOptions: List<String>): File = coroutineScope {
        dir.deleteRecursively() // left over from a failed run, or when the process died and WorkManager runs the job again
        dir.mkdirs()
        val info = File(dir, "info.json").apply { writeText(target.infoJson()) }
        val progress = MutableStateFlow<Int?>(null)
        val reporter = launch {
            progress.collect {
                setProgress(workDataOf(PERCENT to (it ?: -1)))
                notifications.show(notifications.progress(target.title, it))
                delay(500) // Android drops notification updates that come faster
            }
        }
        val reader = ProgressReader()
        val args = listOf("--load-info-json", info.path, "--no-playlist", "--playlist-items", "1", "-o", "$dir/media.%(ext)s",
            "--print-to-file", "%(artist|)s", "$dir/artist") +
            youTubeOptions + EngineArgs.of(choice)
        Engine.run(applicationContext) {
            it.execute(YoutubeDLRequest(emptyList<String>()).addCommands(args)) { _, _, line -> progress.value = reader.percent(line) }
        }
        reporter.cancel()
        dir.listFiles()?.singleOrNull { it.name.startsWith("media.") } ?: throw ShareFailure(R.string.fetch_failed)
    }

    /** Hands over a file that is already there, or fetches it. */
    private suspend fun deliver(action: ShareAction, target: FetchTarget, choice: Choice, site: String): Result {
        val recent = RecentDownloads.of(applicationContext)
        val known = recent.reuse(target.id, choice, action, notifications.id)
        Log.i(TAG, "$action ${target.id}: ${known?.let { "reuse ${it.action} ${it.location}" } ?: "fetch"}")
        if (known != null && (action == ShareAction.SEND || known.action == ShareAction.SAVE)) {
            return done(action, target.title, known.uri(applicationContext), known.mimeType)
        }
        val type = choice.type
        // A copy sent before is saved under the name it has.
        val file = known?.let { File(SentFiles.dir(applicationContext), it.location) } ?: fastYouTube(target.url) { fetch(target, choice, it) }
        val name = { taken: (String) -> Boolean ->
            if (known != null) FileNames.of(file.nameWithoutExtension, null, file.extension, taken)
            else FileNames.of(target.title, artist(target, type), file.extension, taken)
        }
        val mimeType = mimeType(file, type)
        val uri: Uri?
        val location: String?
        when (action) {
            ShareAction.SAVE -> {
                uri = MediaLibrary.save(applicationContext, file, type, name)
                location = uri?.toString()
            }
            ShareAction.SEND -> {
                val sent = SentFiles.add(SentFiles.dir(applicationContext), file, name = name)
                uri = SentFiles.uri(applicationContext, sent)
                location = sent.name
            }
        }
        // Without a URI Ferry could not find the saved file again.
        if (location != null) recent.add(Download(
            target.id, target.title, site, target.thumbnail, choice, action, System.currentTimeMillis(), location, mimeType, notifications.id,
        ))
        return done(action, target.title, uri, mimeType)
    }

    private fun artist(target: FetchTarget, type: MediaType) =
        if (type == MediaType.AUDIO) target.artist ?: File(dir, "artist").takeIf { it.exists() }?.readText() else null

    private fun done(action: ShareAction, title: String, uri: Uri?, mimeType: String): Result {
        if (action == ShareAction.SAVE) {
            notifications.showResult(notifications.saved(title, uri, mimeType))
            return Result.success()
        }
        if (id !in Fetches.onScreen) notifications.showResult(notifications.readyToSend(title, uri!!, mimeType))
        return Result.success(workDataOf(TITLE to title, URI to uri.toString(), MIME_TYPE to mimeType))
    }

    companion object {
        private const val TAG = "FerryFetch"
        /** Progress data: 0-100, or -1 while there is nothing to count. */
        const val PERCENT = "percent"
        /** Output data of a failed job: the string resource with the reason. */
        const val ERROR = "error"
        /** Output data of a finished send. */
        const val TITLE = "title"
        const val URI = "uri"
        const val MIME_TYPE = "mimeType"
    }
}
