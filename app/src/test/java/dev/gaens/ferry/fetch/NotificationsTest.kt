package dev.gaens.ferry.fetch

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.testing.WorkManagerTestInitHelper
import dev.gaens.ferry.MainActivity
import dev.gaens.ferry.R
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.commonMimeType
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.ShareActivity
import dev.gaens.ferry.view.ViewerActivity
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class NotificationsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val notifications = Notifications(app, UUID.randomUUID())

    @Test fun `a reason names the site of the link`() {
        fun reason(link: String) = Notifications(app, UUID.randomUUID(), link).reason(R.string.site_wants_you)
        assertEquals("X wants your attention", reason("https://twitter.com/NASA/status/1"))
        assertEquals("Instagram wants your attention", reason("https://www.instagram.com/p/A/"))
    }

    /** Its files have the size and name in their address; `FileProvider` keeps the folder of the first test. */
    class Files : ContentProvider() {
        override fun onCreate() = true
        override fun getType(uri: Uri) = when (uri.path!!.substringAfterLast('.')) { "mp4" -> "video/mp4"; "jpg" -> "image/jpeg"; else -> "audio/mpeg" }
        override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?) =
            MatrixCursor(arrayOf(OpenableColumns.SIZE)).apply { addRow(arrayOf(uri.pathSegments[0].toLong() * 1_000_000)) }
        override fun insert(uri: Uri, values: ContentValues?) = null
        override fun delete(uri: Uri, selection: String?, args: Array<String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 0
    }
    private fun sent(name: String, mb: Int): Uri = Uri.parse("content://files/$mb/$name")

    /** The line that always shows. */
    private val Notification.text get() = extras.getCharSequence(NotificationCompat.EXTRA_TEXT)?.toString()
    /** All lines, once unfolded. */
    private val Notification.lines get() = extras.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT).toString().lines()

    @Before fun setUp() {
        Robolectric.setupContentProvider(Files::class.java, "files")
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
    }

    @Test fun `ready to send pops up and opens the share menu with the file`() {
        val file = File(SentFiles.dir(app).apply { mkdirs() }, "Clip.mp4").apply { writeText("x") }
        val notification = Notifications(app, UUID.randomUUID()).readyToSend("Clip", listOf(SentFiles.uri(app, file)), "video/mp4")

        val channel = app.getSystemService(NotificationManager::class.java).getNotificationChannel(notification.channelId)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)

        val chooser = shadowOf(notification.contentIntent).savedIntent
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("video/mp4", send.type)
        assertEquals("Clip.mp4", IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!.lastPathSegment)
    }

    @Test fun `several files go to the share menu together`() {
        val uris = listOf("a.mp4", "b.jpg", "c.mp4").map { sent(it, 0) }
        val notification = Notifications(app, UUID.randomUUID()).readyToSend("4 items", uris, commonMimeType(listOf("video/mp4", "image/jpeg", "video/mp4")), failed = 1)

        assertEquals(listOf("1 of 4 couldn't be downloaded.", "Ready to send · 2 videos, 1 photo", "Tap to pick an app"), notification.lines)
        val send = IntentCompat.getParcelableExtra(shadowOf(notification.contentIntent).savedIntent, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND_MULTIPLE, send.action)
        assertEquals("*/*", send.type)
        assertEquals(uris, IntentCompat.getParcelableArrayListExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
    }

    @Test fun `a mixed post says what is in it and how large it is`() {
        val picture = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        val uris = listOf(sent("a.mp4", 6), sent("b.jpg", 1), sent("c.mp4", 6))
        val ready = notifications.readyToSend("Post by natgeo", uris, "*/*", picture = picture)
        assertEquals("Post by natgeo", ready.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals("Ready to send · 2 videos, 1 photo · 13 MB", ready.text)
        assertNotNull(ready.getLargeIcon())
        assertEquals("Saved · 2 videos, 1 photo · 13 MB", notifications.savedSeveral("Post by natgeo", uris).text)
        assertEquals("Ready to send · 1 audio file · 3.0 MB", notifications.readyToSend("Song", listOf(sent("d.mp3", 3)), "audio/mpeg").text)
    }

    @Test fun `failed items are counted, with the reason`() {
        val uris = listOf(sent("a.mp4", 6), sent("b.mp4", 6))
        val lines = notifications.savedSeveral("Post by natgeo", uris, failed = 1, reasons = listOf(R.string.content_unavailable)).lines
        assertEquals(listOf("1 of 3 couldn't be downloaded. This content was removed or isn't available", "Saved · 2 videos · 12 MB"), lines)
    }

    @Test fun `missing items are named, three at most`() {
        fun lines(failed: Int, vararg missing: String) =
            notifications.savedSeveral("All Out 80s", listOf(sent("a.mp3", 3)), failed, listOf(R.string.no_matching_song), missing = missing.toList()).lines
        assertEquals("Missing: Time", lines(1, "Time")[1])
        assertEquals("Missing: Time, Money, Eclipse", lines(3, "Time", "Money", "Eclipse")[1])
        assertEquals("Missing: Time, Money, Eclipse and 2 more", lines(5, "Time", "Money", "Eclipse")[1])
        assertEquals("some have no name", "Missing: Time and 1 more", lines(2, "Time")[1])
        assertEquals("Saved · 1 audio file · 3.0 MB", lines(3)[1])
        assertEquals("Missing: ${"a".repeat(39)}…, Money", lines(2, "a".repeat(500), "Money")[1])
        val ready = notifications.readyToSend("All Out 80s", listOf(sent("a.mp3", 3)), "audio/mpeg", 1, listOf(R.string.no_matching_song), missing = listOf("Time"))
        assertEquals("Missing: Time", ready.lines[1])
    }

    @Test fun `a stopped save says how much of it is there, and opens the page of its share`() {
        val stopped = notifications.stopped("Post by natgeo", listOf(sent("a.mp4", 6), sent("b.mp4", 6), sent("c.jpg", 1)), 10)
        assertEquals("Post by natgeo", stopped.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals(listOf("Stopped · 3 of 10 saved", "Saved · 2 videos, 1 photo · 13 MB"), stopped.lines)
        assertOpensPage(notifications.id, stopped)
    }

    private val Notification.target get() = shadowOf(contentIntent).savedIntent
    private fun assertOpensPage(job: Int, notification: Notification) {
        assertEquals(MainActivity::class.java.name, notification.target.component!!.className)
        assertEquals(job, MainActivity.job(notification.target))
    }

    @Test fun `a running download and several saved files open the page of their share, each its own`() {
        val uris = listOf(sent("a.mp4", 6), sent("b.jpg", 1))
        val other = Notifications(app, UUID.randomUUID())
        val shown = listOf(notifications.progress("Post by natgeo", 45), notifications.savedSeveral("Post by natgeo", uris), other.progress("Album", null), other.savedSeveral("Album", uris))
        for (notification in shown.take(2)) assertOpensPage(notifications.id, notification)
        for (notification in shown.drop(2)) assertOpensPage(other.id, notification)
    }

    @Test fun `one saved file opens in ferry and a failure what helps against it`() {
        val video = shadowOf(notifications.saved("Clip", sent("e.mp4", 7), "SAVE VIDEO 0 MP4 e", Choice(MediaType.VIDEO, Quality.Best, Format.MP4)).contentIntent).savedIntents
        assertEquals("going back leads to the list", listOf(MainActivity::class.java, ViewerActivity::class.java).map { it.name }, video.map { it.component!!.className })
        assertEquals("SAVE VIDEO 0 MP4 e", video[1].getStringExtra("key"))
        val song = notifications.saved("Song", sent("e.mp3", 7), "SAVE AUDIO 0 MP3 e", Choice(MediaType.AUDIO, Quality.Best, Format.MP3))
        assertOpensPage(notifications.id, song)
        assertEquals("SAVE AUDIO 0 MP3 e", song.target.getStringExtra("song"))
        val ask = ShareActivity.ask(app, "https://www.instagram.com/p/A/", ShareAction.SAVE)
        assertTrue(ask.filterEquals(notifications.failed("Clip", "Why", tap = ask).target))
        assertNull(notifications.failed("Clip", "Why").contentIntent)
    }

    @Test fun `a saved file shows its settings, size and folder`() {
        val choice = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
        assertEquals("Saved · Video · 720p · MP4 · 7.0 MB · Movies/Ferry", notifications.saved("Clip", sent("e.mp4", 7), "key", choice).text)
        // Not indexed, on an old Android.
        assertEquals("Saved · Photo · Pictures/Ferry", notifications.saved("Photo", null, null, Options.PHOTO).text)
    }

    @Test fun `progress names the item and the size of all, as far as they are known`() {
        assertEquals("2 of 3 · about 13 MB", notifications.progressText(2, 3, 13_000_000))
        assertEquals("2 of 3", notifications.progressText(2, 3, null))
        assertEquals("about 7.0 MB", notifications.progressText(1, 1, 7_000_000))
        assertNull(notifications.progressText(1, 1, null))
        val shown = notifications.progress("Post by natgeo", 45, "2 of 3")
        assertEquals("Post by natgeo", shown.extras.getString(NotificationCompat.EXTRA_TITLE))
        assertEquals("2 of 3", shown.text)
    }

    @Test fun `one type covers files sent together`() {
        assertEquals("video/mp4", commonMimeType(listOf("video/mp4", "video/mp4")))
        assertEquals("video/*", commonMimeType(listOf("video/mp4", "video/webm")))
        assertEquals("image/*", commonMimeType(listOf("image/jpeg", "image/webp")))
    }
}
