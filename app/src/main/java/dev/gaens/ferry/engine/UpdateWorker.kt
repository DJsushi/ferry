package dev.gaens.ferry.engine

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.gaens.ferry.resolve.ShareFailure
import java.util.concurrent.TimeUnit

/** The daily check for a newer stable yt-dlp. */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        try {
            val updated = Engine.update(applicationContext)
            Log.i(TAG, "updated=$updated")
            if (updated) Log.i(TAG, "prepared=${Engine.prepare(applicationContext)}")
        } catch (e: ShareFailure) {
            Log.w(TAG, "update failed", e) // no retry: the next daily check is soon enough
        }
        return Result.success()
    }

    companion object {
        private const val TAG = "FerryUpdate"

        fun schedule(context: Context) {
            val daily = PeriodicWorkRequestBuilder<UpdateWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("engine-update", ExistingPeriodicWorkPolicy.KEEP, daily)
        }
    }
}
