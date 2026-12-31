package dev.gaens.ferry.fetch

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.text.format.Formatter
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import dev.gaens.ferry.MainActivity
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.delivery.MediaLibrary
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.fileSize
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.share.choiceSummary
import dev.gaens.ferry.share.loadThumbnail
import dev.gaens.ferry.view.ViewerActivity
import java.util.UUID
import kotlinx.coroutines.withTimeoutOrNull

/** What does not change while item [number] of [count] is fetched, of [size] bytes in all: text that changes with the bar cannot be read. */
fun Context.progressText(number: Int, count: Int, size: Long?): String? = listOfNotNull(
    if (count > 1) getString(R.string.item_number, number, count) else null,
    size?.let { getString(R.string.about_size, Formatter.formatShortFileSize(this, it)) },
).joinToString(" · ").ifEmpty { null }

/** The notifications of one fetch job, all under the job's own id. [link] is what it fetches. Of another try for a [share], its end and all taps belong to that one. */
class Notifications(private val context: Context, private val job: UUID, private val link: String = "", val share: Int = job.hashCode()) {
    val id = job.hashCode()
    private val manager = channels(context)

    /** The text of a failure, some of which name the site. */
    fun reason(res: Int): String = context.getString(res, Site.of(link)?.label.orEmpty())

    /** The picture for a notification; null when it does not come soon, because no notification should wait long for it. */
    suspend fun picture(url: String?): Bitmap? = url?.let { withTimeoutOrNull(3_000) { loadThumbnail(context, it) } }

    fun progressText(number: Int, count: Int, size: Long?): String? = context.progressText(number, count, size)

    /** A null [percent] shows a bar without a known end. Tapping it opens the share's page. */
    fun progress(title: String, percent: Int?, text: String? = null, picture: Bitmap? = null): Notification = NotificationCompat.Builder(context, PROGRESS)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(title)
        .setContentText(text)
        .setLargeIcon(picture)
        .setProgress(100, percent ?: 0, percent == null)
        .setContentIntent(openShare())
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .addAction(0, context.getString(R.string.cancel), WorkManager.getInstance(context).createCancelPendingIntent(job))
        .build()

    /** Tapping it opens the file with this [key] in the list; [uri] and [key] are null when Android could not index it. */
    fun saved(title: String, uri: Uri?, key: String?, choice: Choice, picture: Bitmap? = null): Notification {
        val details = listOfNotNull(
            context.getString(R.string.saved), choiceSummary(context.resources, choice),
            uri?.let { fileSize(context, it) }?.let { Formatter.formatShortFileSize(context, it) }, MediaLibrary.folder(choice.type),
        ).joinToString(" · ")
        return result(title, listOf(details), android.R.drawable.stat_sys_download_done, picture).apply {
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            if (key != null) setContentIntent(
                if (choice.type == MediaType.AUDIO) PendingIntent.getActivity(context, share, MainActivity.play(context, share, key), flags)
                // Going back leads to the list.
                else PendingIntent.getActivities(context, share, arrayOf(list(), ViewerActivity.intent(context, key)), flags),
            )
        }.build()
    }

    /** Tapping it opens the share's page. [failed] more items could not be fetched, for [reasons]. The files at [ready] were not saved, but can be sent. */
    fun savedSeveral(
        title: String, uris: List<Uri>, failed: Int = 0, reasons: List<Int> = emptyList(), picture: Bitmap? = null, missing: List<String> = emptyList(), ready: List<Uri> = emptyList(),
    ): Notification = result(
        title,
        listOfNotNull(
            failures(uris.size + ready.size, failed, reasons), missing(failed, missing),
            if (uris.isEmpty() && ready.isNotEmpty()) null else "${context.getString(R.string.saved)} · ${contents(uris)}",
            if (ready.isEmpty()) null else "${context.getString(R.string.channel_ready)} · ${contents(ready)}",
        ),
        if (failed == 0) android.R.drawable.stat_sys_download_done else android.R.drawable.stat_notify_error,
        picture,
    ).setContentIntent(openShare()).build()

    /** For a save that was stopped with the files at [uris] saved, of [count] items; tapping it opens the share's page. */
    fun stopped(title: String, uris: List<Uri>, count: Int): Notification =
        result(title, listOf(context.getString(R.string.stopped, uris.size, count), "${context.getString(R.string.saved)} · ${contents(uris)}"), android.R.drawable.stat_sys_download_done, null)
            .setContentIntent(openShare()).build()

    /** For a send whose sheet the user left; tapping it opens the share menu. */
    fun readyToSend(title: String, uris: List<Uri>, mimeType: String, failed: Int = 0, reasons: List<Int> = emptyList(), picture: Bitmap? = null, missing: List<String> = emptyList()): Notification =
        result(
            title,
            listOfNotNull(failures(uris.size, failed, reasons), missing(failed, missing), "${context.getString(R.string.channel_ready)} · ${contents(uris)}", context.getString(R.string.tap_to_pick)),
            android.R.drawable.stat_sys_download_done, picture, READY,
        )
            .setPriority(NotificationCompat.PRIORITY_HIGH) // Android 7, which has no channels
            .setContentIntent(PendingIntent.getActivity(
                context, share, SentFiles.shareMenu(context, uris, mimeType).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
            ))
            .build()

    /** Tapping it opens [tap]: [list], or what can be done about it. */
    fun failed(title: String, reason: String, picture: Bitmap? = null, tap: Intent? = null): Notification =
        result(title, listOf(reason), android.R.drawable.stat_notify_error, picture)
            .setContentIntent(tap?.let { PendingIntent.getActivity(context, share, it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE) })
            .build()

    /** Ferry's list, or the page of this share where it has several entries. */
    fun list(): Intent = MainActivity.intent(context, share)

    private fun openShare() =
        PendingIntent.getActivity(context, share, list(), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** "2 videos, 1 photo · 13 MB"; without the size when that of one file is unknown. */
    private fun contents(uris: List<Uri>): String {
        val counts = uris.groupingBy { context.contentResolver.getType(it)?.substringBefore('/').takeIf { type -> type in KINDS } }.eachCount()
        val kinds = (KINDS.keys + null).mapNotNull { kind ->
            counts[kind]?.let { context.resources.getQuantityString(KINDS[kind] ?: R.plurals.files, it, it) }
        }.joinToString()
        val sizes = uris.map { fileSize(context, it) }
        return if (null in sizes) kinds else "$kinds · ${Formatter.formatShortFileSize(context, sizes.sumOf { it!! })}"
    }

    private fun failures(fetched: Int, failed: Int, reasons: List<Int>): String? =
        if (failed == 0) null
        else (listOf(context.getString(R.string.some_failed, failed, fetched + failed)) + reasons.map(::reason)).joinToString(" ")

    /** The first few of the [failed] items by name, where they have one. */
    private fun missing(failed: Int, names: List<String>): String? {
        if (names.isEmpty()) return null
        val shown = names.take(NAMED).joinToString(", ") { if (it.length <= 40) it else it.take(39) + "…" }
        val more = failed - names.take(NAMED).size
        return if (more > 0) context.getString(R.string.missing_more, shown, more) else context.getString(R.string.missing, shown)
    }

    /** The first of [lines] shows at once, the others when the notification is unfolded. */
    private fun result(title: String, lines: List<String>, icon: Int, picture: Bitmap?, channel: String = RESULT) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(icon).setContentTitle(title).setContentText(lines[0]).setLargeIcon(picture).setAutoCancel(true)
        .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
        .setOnlyAlertOnce(true) // the job and a sheet just left may both show the same end

    /** Under a tag, because WorkManager removes the progress notification of the same id at the end. */
    fun showResult(notification: Notification) = show(notification, TAG, share)

    fun cancelProgress() = manager.cancel(id)

    /** Without the permission the job goes on, only unseen. */
    fun show(notification: Notification, tag: String? = null, id: Int = this.id) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) manager.notify(tag, id, notification)
    }

    companion object {
        /** How many missing items a notification names. */
        const val NAMED = 3
        private const val PROGRESS = "progress"
        private const val RESULT = "result"
        const val READY = "ready"
        private const val TAG = "result"
        /** MIME types and what a file of each is called. */
        private val KINDS = mapOf("video" to R.plurals.videos, "image" to R.plurals.photos, "audio" to R.plurals.audio_files)

        /** The manager, once Ferry's channels exist. */
        fun channels(context: Context) = NotificationManagerCompat.from(context).apply {
            createNotificationChannelsCompat(listOf(
                NotificationChannelCompat.Builder(PROGRESS, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(context.getString(R.string.channel_progress)).build(),
                NotificationChannelCompat.Builder(RESULT, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.channel_result)).build(),
                NotificationChannelCompat.Builder(READY, NotificationManagerCompat.IMPORTANCE_HIGH)
                    .setName(context.getString(R.string.channel_ready)).build(),
            ))
        }

        /** Takes back what [showResult] showed for the job with this notification [id]. */
        fun cancelResult(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(TAG, id)
    }
}
