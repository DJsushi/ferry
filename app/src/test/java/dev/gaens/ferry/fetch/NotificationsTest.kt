package dev.gaens.ferry.fetch

import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.delivery.SentFiles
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
        val notification = Notifications(app, UUID.randomUUID()).readyToSend(file, "video/mp4")

        val channel = app.getSystemService(NotificationManager::class.java).getNotificationChannel(notification.channelId)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
        assertEquals(SentFiles.MAX_AGE_MS, notification.timeoutAfter)

        val chooser = shadowOf(notification.contentIntent).savedIntent
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("video/mp4", send.type)
        assertEquals("Clip.mp4", IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!.lastPathSegment)
    }
}
