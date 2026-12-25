package dev.gaens.ferry.fetch

import android.Manifest
import android.app.Notification
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import dev.gaens.ferry.R
import java.util.UUID

/** The notifications of one fetch job, all under the job's own id. */
class Notifications(private val context: Context, private val job: UUID) {
    val id = job.hashCode()
    private val manager = NotificationManagerCompat.from(context).apply {
        createNotificationChannelsCompat(listOf(
            NotificationChannelCompat.Builder(PROGRESS, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName(context.getString(R.string.channel_progress)).build(),
            NotificationChannelCompat.Builder(RESULT, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.channel_result)).build(),
        ))
    }

    /** A null [percent] shows a bar without a known end. */
    fun progress(title: String, percent: Int?): Notification = NotificationCompat.Builder(context, PROGRESS)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(title)
        .setProgress(100, percent ?: 0, percent == null)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .addAction(0, context.getString(R.string.cancel), WorkManager.getInstance(context).createCancelPendingIntent(job))
        .build()

    /** Without the permission the job goes on, only unseen. */
    fun show(notification: Notification, id: Int = this.id) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) manager.notify(id, notification)
    }

    private companion object {
        const val PROGRESS = "progress"
        const val RESULT = "result"
    }
}
