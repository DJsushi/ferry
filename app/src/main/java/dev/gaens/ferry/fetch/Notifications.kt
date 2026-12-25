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
import dev.gaens.ferry.MainActivity
import dev.gaens.ferry.R
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.viewFile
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
            NotificationChannelCompat.Builder(READY, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.channel_ready)).build(),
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
                setContentIntent(PendingIntent.getActivity(context, id, viewFile(uri, mimeType), PendingIntent.FLAG_IMMUTABLE))
            }
        }.build()

    /** Tapping it opens Ferry's list. */
    fun savedSeveral(title: String, count: Int, failed: Int): Notification = result(
        title,
        if (failed == 0) context.getString(R.string.saved) else context.getString(R.string.saved_some, count, count + failed),
        if (failed == 0) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error,
    ).setContentIntent(PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build()

    /** For a send whose sheet the user left; tapping it opens the share menu. */
    fun readyToSend(title: String, uris: List<Uri>, mimeType: String, failed: Int = 0): Notification =
        result(title, listOfNotNull(
            if (failed > 0) context.getString(R.string.some_failed, failed, uris.size + failed) else null, context.getString(R.string.ready_to_send),
        ).joinToString(" "), android.R.drawable.stat_sys_download_done, READY)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Android 7, which has no channels
            .setContentIntent(PendingIntent.getActivity(
                context, id, SentFiles.shareMenu(context, uris, mimeType).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
            ))
            .build()

    fun failed(title: String, reason: String): Notification = result(title, reason, android.R.drawable.stat_notify_error)
        .setStyle(NotificationCompat.BigTextStyle().bigText(reason)).build()

    private fun result(title: String, text: String, icon: Int, channel: String = RESULT) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(icon).setContentTitle(title).setContentText(text).setAutoCancel(true)
        .setOnlyAlertOnce(true) // the job and a sheet just left may both show the same end

    /** Under a tag, because WorkManager removes the progress notification of the same id at the end. */
    fun showResult(notification: Notification) = show(notification, TAG)

    fun cancelProgress() = manager.cancel(id)

    /** Without the permission the job goes on, only unseen. */
    fun show(notification: Notification, tag: String? = null) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) manager.notify(tag, id, notification)
    }

    companion object {
        private const val PROGRESS = "progress"
        private const val RESULT = "result"
        private const val READY = "ready"
        private const val TAG = "result"

        /** Takes back what [showResult] showed for the job with this notification [id]. */
        fun cancelResult(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(TAG, id)
    }
}
