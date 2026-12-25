package dev.gaens.ferry.fetch

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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

    /** Tapping it opens the file; [uri] is null when Android could not index it. */
    fun saved(title: String, uri: Uri?, mimeType: String): Notification = result(title, context.getString(R.string.saved), android.R.drawable.stat_sys_download_done)
        .apply {
            if (uri != null) {
                val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mimeType)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                setContentIntent(PendingIntent.getActivity(context, id, view, PendingIntent.FLAG_IMMUTABLE))
            }
        }.build()

    fun failed(title: String, reason: String): Notification = result(title, reason, android.R.drawable.stat_notify_error)
        .setStyle(NotificationCompat.BigTextStyle().bigText(reason)).build()

    private fun result(title: String, text: String, icon: Int) = NotificationCompat.Builder(context, RESULT)
        .setSmallIcon(icon).setContentTitle(title).setContentText(text).setAutoCancel(true)

    /** Under a tag, because WorkManager removes the progress notification of the same id at the end. */
    fun showResult(notification: Notification) = show(notification, "result")

    fun cancelProgress() = manager.cancel(id)

    /** Without the permission the job goes on, only unseen. */
    fun show(notification: Notification, tag: String? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) manager.notify(tag, id, notification)
    }

    private companion object {
        const val PROGRESS = "progress"
        const val RESULT = "result"
    }
}
