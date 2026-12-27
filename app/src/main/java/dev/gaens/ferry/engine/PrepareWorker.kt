package dev.gaens.ferry.engine

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.gaens.ferry.resolve.ShareFailure

/** Prepares a new engine once, see [Engine.prepare]. */
class PrepareWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        try {
            Log.i(TAG, "prepared=${Engine.prepare(applicationContext)}")
        } catch (e: ShareFailure) {
            Log.w(TAG, "preparing failed", e) // no retry: Ferry looks again at its next start
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "FerryEngine"

        fun start(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork("engine-prepare", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<PrepareWorker>().build())
        }

        /** Returns once the engine is unpacked; compiling goes on in the background. */
        suspend fun startIfNeeded(context: Context) {
            try {
                if (!Engine.isPrepared(context)) start(context)
            } catch (e: Exception) {
                Log.w(TAG, "no engine", e) // the next link tells the user
            }
        }
    }
}
