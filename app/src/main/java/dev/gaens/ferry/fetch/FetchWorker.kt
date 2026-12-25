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
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.resolve.ShareFailure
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
        return try {
            foreground(request.target.title)
            val file = fetch(request)
            Log.i(TAG, "fetched ${file.name} ${file.length()}")
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetch failed", e)
            Result.failure(workDataOf(ERROR to ((e as? ShareFailure)?.messageRes ?: R.string.fetch_failed)))
        } finally {
            dir.deleteRecursively()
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

    private suspend fun fetch(request: FetchRequest): File = coroutineScope {
        dir.deleteRecursively() // left over when the process died and WorkManager runs the job again
        dir.mkdirs()
        val info = File(dir, "info.json").apply { writeText(request.target.infoJson()) }
        val progress = MutableStateFlow<Int?>(null)
        val reporter = launch {
            progress.collect {
                setProgress(workDataOf(PERCENT to (it ?: -1)))
                notifications.show(notifications.progress(request.target.title, it))
                delay(500) // Android drops notification updates that come faster
            }
        }
        val reader = ProgressReader()
        val args = listOf("--load-info-json", info.path, "--no-playlist", "--playlist-items", "1", "-o", "$dir/media.%(ext)s") +
            EngineArgs.of(request.choice)
        Engine.run(applicationContext) {
            it.execute(YoutubeDLRequest(emptyList<String>()).addCommands(args)) { _, _, line -> progress.value = reader.percent(line) }
        }
        reporter.cancel()
        dir.listFiles()?.singleOrNull { it.name.startsWith("media.") } ?: throw ShareFailure(R.string.fetch_failed)
    }

    companion object {
        private const val TAG = "FerryFetch"
        /** Progress data: 0-100, or -1 while there is nothing to count. */
        const val PERCENT = "percent"
        /** Output data of a failed job: the string resource with the reason. */
        const val ERROR = "error"
    }
}
