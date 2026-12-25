package dev.gaens.ferry.fetch

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.commonMimeType
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class NotificationsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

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
        val uris = listOf("a.mp4", "b.jpg", "c.mp4").map { Uri.parse("content://dev.gaens.ferry.sent/sent/$it") }
        val notification = Notifications(app, UUID.randomUUID()).readyToSend("4 items", uris, commonMimeType(listOf("video/mp4", "image/jpeg", "video/mp4")), failed = 1)

        assertEquals("1 of 4 couldn't be downloaded. Ready to send. Tap to pick an app.", notification.extras.getString(NotificationCompat.EXTRA_TEXT))
        val send = IntentCompat.getParcelableExtra(shadowOf(notification.contentIntent).savedIntent, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND_MULTIPLE, send.action)
        assertEquals("*/*", send.type)
        assertEquals(uris, IntentCompat.getParcelableArrayListExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
    }

    @Test fun `one type covers files sent together`() {
        assertEquals("video/mp4", commonMimeType(listOf("video/mp4", "video/mp4")))
        assertEquals("video/*", commonMimeType(listOf("video/mp4", "video/webm")))
        assertEquals("image/*", commonMimeType(listOf("image/jpeg", "image/webp")))
    }
}
