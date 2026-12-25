package dev.gaens.ferry.fetch

import android.content.Context
import android.content.pm.ServiceInfo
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
                val item = Resolver.resolve(applicationContext, link).single()
                choice = Options.fit(choice, item.info)
                FetchTarget.of(item)
            }
            title = target.title
            deliver(request.action, target, choice, fastYouTube(target.url) { fetch(target, choice, it) })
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

    private suspend fun deliver(action: ShareAction, target: FetchTarget, choice: Choice, file: File): Result {
        val type = choice.type
        val title = target.title
        val artist = if (type == MediaType.AUDIO) target.artist ?: File(dir, "artist").takeIf { it.exists() }?.readText() else null
        val name = { taken: (String) -> Boolean -> FileNames.of(title, artist, file.extension, taken) }
        return when (action) {
            ShareAction.SAVE -> {
                val uri = MediaLibrary.save(applicationContext, file, type, name)
                notifications.showResult(notifications.saved(title, uri, mimeType(file, type)))
                Result.success()
            }
            ShareAction.SEND -> {
                val mimeType = mimeType(file, type)
                val sent = SentFiles.add(SentFiles.dir(applicationContext), file, name = name)
                if (id !in Fetches.onScreen) notifications.showResult(notifications.readyToSend(sent, mimeType))
                Result.success(workDataOf(FILE to sent.path, MIME_TYPE to mimeType))
            }
        }
    }

    companion object {
        private const val TAG = "FerryFetch"
        /** Progress data: 0-100, or -1 while there is nothing to count. */
        const val PERCENT = "percent"
        /** Output data of a failed job: the string resource with the reason. */
        const val ERROR = "error"
        /** Output data of a finished send. */
        const val FILE = "file"
        const val MIME_TYPE = "mimeType"
    }
}
