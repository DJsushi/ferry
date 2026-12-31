package dev.gaens.ferry.recent

import android.content.Context
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.gaens.ferry.R
import dev.gaens.ferry.delivery.MediaLibrary
import dev.gaens.ferry.fetch.FileNames
import dev.gaens.ferry.fetch.attempt
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Saves files that were sent, one after another. A job, so that it goes on after the user has left Ferry. */
class KeepWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val recent = RecentDownloads.of(applicationContext)
        val list = list(applicationContext, id)
        val keys = withContext(Dispatchers.IO) { if (list.exists()) list.readLines() else emptyList() }
        val failures = mutableListOf<Exception>()
        val saved = keys.count { key ->
            currentCoroutineContext().ensureActive() // Android runs a job that it stopped again, with the same list
            // Not to be stopped halfway: Ferry would not know the file and save it again.
            attempt(failures) { withContext(NonCancellable) { recent.keep(key) { sent, file -> save(sent, file) } } } == true
        }
        list.delete()
        if (keys.isNotEmpty()) tell(saved, keys.size - saved)
        return Result.success()
    }

    private suspend fun save(sent: Download, file: File): String? =
        MediaLibrary.save(applicationContext, file, sent.choice.type) { taken -> FileNames.of(file.nameWithoutExtension, null, file.extension, taken) }?.toString()

    private fun tell(saved: Int, failed: Int) {
        val text = listOfNotNull(
            if (saved > 0) applicationContext.getString(R.string.saved_count, saved) else null,
            if (failed > 0) applicationContext.getString(R.string.not_saved_count, failed) else null,
        ).joinToString(" · ")
        ContextCompat.getMainExecutor(applicationContext).execute { Toast.makeText(applicationContext, text, Toast.LENGTH_LONG).show() }
    }

    companion object {
        /** The keys of what a job saves, which may be too many for its input data. */
        internal fun list(context: Context, id: UUID) = File(context.noBackupFilesDir, "keep/$id")

        /** One job after the other, so that none saves what another is just saving. */
        suspend fun start(context: Context, downloads: List<Download>) = withContext(NonCancellable + Dispatchers.IO) {
            val work = OneTimeWorkRequestBuilder<KeepWorker>().build()
            list(context, work.id).run { parentFile!!.mkdirs(); writeText(downloads.joinToString("\n") { it.key }) }
            WorkManager.getInstance(context).enqueueUniqueWork("keep", ExistingWorkPolicy.APPEND_OR_REPLACE, work)
        }
    }
}
