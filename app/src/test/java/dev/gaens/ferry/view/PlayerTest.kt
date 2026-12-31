package dev.gaens.ferry.view

import android.app.Application
import android.content.Intent
import android.graphics.SurfaceTexture
import android.media.AudioManager
import android.net.Uri
import android.os.Looper
import android.view.Surface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class PlayerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val audio = shadowOf(app.getSystemService(AudioManager::class.java))
    private val made = mutableListOf<FakeMedia>()
    private var width = 640
    private val player = Player(app) { FakeMedia(width).also { made += it } }
    private val media get() = made.last()
    private val screen = Surface(SurfaceTexture(0))

    @After fun close() = player.close()

    private fun song() { player.open(Uri.parse("content://song"), false); media.ready() }
    private fun video() { player.surface = screen; player.open(Uri.parse("content://video"), true); media.ready() }
    private fun pass(seconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

    @Test fun `it plays as soon as it can, and pauses and goes on`() {
        player.open(Uri.parse("content://song"), false)
        assertTrue(player.playing)
        assertFalse(media.runs)
        assertEquals(0, player.position)
        media.ready()
        assertTrue(media.runs)
        assertEquals(200_000, player.length)
        player.toggle()
        assertFalse(player.playing || media.runs)
        player.toggle()
        assertTrue(player.playing && media.runs)
    }

    @Test fun `paused before it was ready it stays so`() {
        player.open(Uri.parse("content://song"), false)
        player.pause()
        media.ready()
        assertFalse(player.playing || media.runs)
    }

    @Test fun `another one takes the place of the first`() {
        song()
        song()
        assertTrue(made[0].released)
        assertTrue(made[1].runs)
        assertEquals("content://song", "${media.source}")
    }

    @Test fun `a video waits for its place on the screen, and stands in a new one when paused`() {
        player.open(Uri.parse("content://video"), true)
        media.ready()
        assertFalse(media.runs)
        player.surface = screen
        assertTrue(media.runs)
        assertEquals(screen, media.shows)
        assertEquals(640f / 360, player.ratio)
        media.at = 7000
        player.pause()
        player.surface = null
        player.surface = Surface(SurfaceTexture(0))
        assertEquals("draws its picture", listOf("7000"), media.jumps)
        assertFalse(media.runs)
    }

    @Test fun `a jump is exact and goes on or stays paused`() {
        song()
        player.jumpTo(100_000)
        assertEquals("before it is there", 100_000, player.position)
        media.arrive()
        assertTrue(media.runs)
        player.pause()
        player.jumpTo(50_000)
        media.arrive()
        assertFalse(media.runs || player.playing)
        assertEquals(50_000, player.position)
        assertEquals(listOf("100000", "50000"), media.jumps)
    }

    @Test fun `while a finger drags, a video follows roughly, skips what the finger has passed, and then goes to the exact place`() {
        video()
        player.drag(10_000)
        assertFalse("waits", media.runs)
        assertTrue(player.playing && player.dragging)
        for (ms in listOf(11_000, 12_000, 13_000)) player.drag(ms)
        assertEquals(13_000, player.position)
        media.arrive()
        player.jumpTo(17_500)
        assertEquals(listOf("~10000", "~13000"), media.jumps)
        media.arrive()
        assertEquals("17500", media.jumps.last())
        media.arrive()
        assertTrue(media.runs)
        assertFalse(player.dragging)
    }

    @Test fun `a song goes on while a finger drags`() {
        song()
        player.drag(10_000)
        assertTrue(media.runs)
        assertEquals(emptyList<String>(), media.jumps)
    }

    @Test fun `a jump before it is ready is made then`() {
        player.open(Uri.parse("content://song"), false)
        player.jumpTo(5000)
        assertEquals(5000, player.position)
        media.ready()
        assertEquals(listOf("5000"), media.jumps)
    }

    @Test @Config(sdk = [25]) fun `android 7 knows no exact jump`() {
        shadowOf(app).grantPermissions("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") // from androidx's manifest, which Robolectric does not grant
        video()
        player.jumpTo(17_500)
        assertEquals(listOf("~17500"), media.jumps)
    }

    @Test fun `at the end it can be played again, or from another place`() {
        song()
        media.end()
        assertTrue(player.over)
        assertFalse(player.playing)
        assertEquals(200_000, player.position)
        player.toggle()
        assertTrue(media.runs && !player.over)
        media.end()
        player.jumpTo(3000)
        media.arrive()
        assertFalse(player.over || media.runs)
        assertEquals(3000, player.position)
    }

    @Test fun `what cannot be played says so`() {
        song()
        media.fail()
        assertTrue(player.failed && media.released)
        assertFalse(player.playing)
        player.play()
        assertFalse(player.playing)
        player.open(Uri.parse("content://gone"), false)
        assertTrue(player.failed)
        song()
        assertFalse(player.failed)
    }

    @Test fun `a video without a known picture makes no sound`() {
        width = 0
        video()
        assertTrue(player.failed)
        assertFalse(media.runs)
    }

    @Test fun `a video that never shows a picture stops`() {
        video()
        media.at = 2400
        pass(3)
        assertTrue(player.failed)
        video()
        media.picture()
        media.at = 2400
        pass(3)
        assertFalse(player.failed)
    }

    @Test fun `it pauses for a call and does not go on by itself`() {
        song()
        audio.lastAudioFocusRequest.listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertFalse(media.runs || player.playing)
        audio.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        player.play()
        assertFalse("still in the call", media.runs || player.playing)
    }

    @Test fun `it pauses when the headphones are unplugged`() {
        song()
        app.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY).setPackage(app.packageName))
        pass(0)
        assertFalse(media.runs || player.playing)
    }

    @Test fun `closed it leaves nothing behind`() {
        song()
        player.close()
        assertTrue(media.released)
        assertFalse(player.playing)
        assertEquals(0, player.length)
        assertEquals(audio.lastAbandonedAudioFocusListener, audio.lastAudioFocusRequest.listener)
        assertNull(player.surface)
    }
}
