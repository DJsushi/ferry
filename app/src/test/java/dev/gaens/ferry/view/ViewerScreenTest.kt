package dev.gaens.ferry.view

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Failed
import dev.gaens.ferry.recent.Reason
import dev.gaens.ferry.share.ShareAction
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class ViewerScreenTest {
    @get:Rule val compose = createComposeRule()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val made = mutableListOf<FakeMedia>()
    private val player = Player(app) { FakeMedia().also { made += it } }
    private val asked = mutableListOf<String>()

    @After fun close() = player.close()

    private fun file(name: String, type: MediaType, place: Int, job: Int = 1) = Download(
        name, name, "instagram.com", null, if (type == MediaType.PHOTO) Options.PHOTO else Choice(type, Quality.Best, if (type == MediaType.VIDEO) Format.MP4 else Format.MP3),
        ShareAction.SAVE, 0, "content://$name", "a/b", job, "Post", place,
    )
    private val photos = List(9) { file("photo$it", MediaType.PHOTO, it) }
    private val video = file("video", MediaType.VIDEO, 1)

    private fun show(files: List<Download>, start: Int = 0, unknown: Set<String> = emptySet(), owner: LifecycleOwner? = null) = compose.setContent {
        CompositionLocalProvider(LocalLifecycleOwner provides (owner ?: LocalLifecycleOwner.current)) { ViewerScreen(
            files, start, player, { Uri.parse(it.location) }, { if (it.item in unknown) null else Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888) },
            { asked += "back" }, { asked += "send ${it.item}" }, { asked += "open ${it.item}" }, { asked += "controls $it" },
        ) }
    }
    private fun page(name: String) = compose.onNodeWithContentDescription(name)
    private fun button(name: String) = compose.onNodeWithContentDescription(name)

    @Test fun `a share is seen in the order of its page, without songs, missing and failed ones and other shares`() {
        val files = listOf(
            file("c", MediaType.PHOTO, 3), file("song", MediaType.AUDIO, 1), file("gone", MediaType.PHOTO, 2).copy(location = null), file("a", MediaType.VIDEO, 0),
            file("failed", MediaType.VIDEO, 4).copy(location = null, failed = Failed(Reason.NO_ANSWER)), file("other", MediaType.PHOTO, 0, job = 2),
        )
        fun seen(name: String) = files.viewable(files.find { it.item == name }!!.key).map { it.item }
        assertEquals(listOf("a", "c"), seen("c"))
        assertEquals(listOf("other"), seen("other"))
        for (name in listOf("song", "gone", "failed")) assertEquals(emptyList<String>(), seen(name))
        assertEquals(emptyList<Download>(), files.viewable("unknown"))
    }

    @Test fun `swiping leads to the next photo and says which one it is`() {
        show(photos, 2)
        compose.onNodeWithText("3 / 9").assertIsDisplayed()
        page("photo2").performTouchInput { swipeLeft() }
        compose.onNodeWithText("4 / 9").assertIsDisplayed()
        page("photo3").assertIsDisplayed()
        page("photo3").performTouchInput { swipeRight() }
        page("photo2").assertIsDisplayed()
    }

    @Test fun `a single photo has no number and stays`() {
        show(photos.take(1))
        compose.onNodeWithText("1 / 1").assertDoesNotExist()
        page("photo0").performTouchInput { swipeLeft() }
        page("photo0").assertIsDisplayed()
    }

    @Test fun `an enlarged photo moves instead of the page, until it is whole again`() {
        show(photos)
        page("photo0").performTouchInput { doubleClick() }
        page("photo0").performTouchInput { swipeLeft() }
        compose.onNodeWithText("1 / 9").assertExists()
        page("photo0").performTouchInput { doubleClick() }
        page("photo0").performTouchInput { swipeLeft() }
        compose.onNodeWithText("2 / 9").assertExists()
    }

    @Test fun `the controls are there again after coming back to ferry`() {
        val owner = object : LifecycleOwner { override val lifecycle = LifecycleRegistry(this) }
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        show(photos, owner = owner)
        page("photo0").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(1000) // it could have been the first of two taps
        button("Back").assertDoesNotExist()
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.CREATED; owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        button("Back").assertIsDisplayed()
    }

    @Test fun `two fingers enlarge a photo`() {
        show(photos)
        page("photo0").performTouchInput { pinch(center - Offset(20f, 0f), center - Offset(120f, 0f), center + Offset(20f, 0f), center + Offset(120f, 0f)) }
        page("photo0").performTouchInput { swipeLeft() }
        compose.onNodeWithText("1 / 9").assertExists()
    }

    @Test fun `an enlarged photo stays where the finger is, and its edges at those of the screen`() {
        val zoom = Zoom().apply { photo = Size(400f, 400f); fit(Size(400f, 800f)) }
        zoom.by(2f, Offset(100f, 0f))
        assertEquals("the spot under the finger", Offset(-100f, 0f), zoom.offset)
        zoom.by(1f, Offset.Zero, Offset(-500f, 50f))
        assertEquals("not past the edge, and not up or down where all of it shows", Offset(-200f, 0f), zoom.offset)
        zoom.fit(Size(300f, 400f))
        assertEquals("turned", Offset(-150f, 0f), zoom.offset)
        zoom.by(100f, Offset.Zero)
        assertEquals(6f, zoom.scale)
        zoom.by(0.001f, Offset.Zero)
        assertTrue(zoom.scale == 1f && zoom.offset.getDistance() == 0f)
    }

    @Test fun `a tap hides and shows the controls`() {
        show(photos)
        page("photo0").performTouchInput { click(center) }
        compose.mainClock.advanceTimeBy(1000) // it could be a double tap
        button("Back").assertDoesNotExist()
        page("photo0").performTouchInput { click(center) }
        compose.mainClock.advanceTimeBy(1000)
        button("Back").assertExists()
        assertEquals(listOf("controls true", "controls false", "controls true"), asked)
    }

    @Test fun `the buttons are for the file on the screen`() {
        show(photos)
        page("photo0").performTouchInput { swipeLeft() }
        for (name in listOf("Send", "Open in another app", "Back")) button(name).performClick()
        assertEquals(listOf("send photo1", "open photo1", "back"), asked - "controls true")
    }

    private fun play() = compose.runOnIdle { player.surface = android.view.Surface(android.graphics.SurfaceTexture(0)); made.last().ready() }

    @Test fun `a video plays at once, its controls go after three seconds and come back at its end`() {
        show(listOf(video))
        play()
        assertTrue(made.single().runs)
        button("Pause").assertExists()
        compose.mainClock.advanceTimeBy(2500)
        button("Pause").assertExists()
        compose.mainClock.advanceTimeBy(1500)
        button("Pause").assertDoesNotExist()
        compose.runOnIdle { made.single().end() }
        button("Play again").performClick()
        assertTrue(made.single().runs)
    }

    @Test fun `the controls stay over a paused video and with a screen reader`() {
        show(listOf(video))
        play()
        button("Pause").performClick()
        compose.mainClock.advanceTimeBy(10_000)
        button("Play").assertExists()
        shadowOf(app.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
        button("Play").performClick()
        compose.mainClock.advanceTimeBy(10_000)
        button("Pause").assertExists()
    }

    @Test fun `a video stops when the next file comes, and one that comes plays`() {
        show(listOf(photos[0], video, photos[2]))
        assertTrue(made.isEmpty())
        page("photo0").performTouchInput { swipeLeft() }
        play()
        assertTrue(made.single().runs)
        page("video").performTouchInput { swipeLeft() }
        page("photo2").assertIsDisplayed()
        assertTrue(made.single().released)
        button("Pause").assertDoesNotExist()
    }

    @Test fun `what this phone cannot show says so, and the others still come`() {
        show(listOf(photos[0], video, photos[2]), unknown = setOf("photo0"))
        compose.onNodeWithText("This phone can't show this file").assertIsDisplayed()
        compose.onNodeWithText("Open in another app").performClick()
        page("photo0").performTouchInput { swipeLeft() }
        compose.runOnIdle { made.single().fail() }
        compose.onNodeWithText("This phone can't show this file").assertIsDisplayed()
        button("Position").assertDoesNotExist()
        compose.onNodeWithText("Open in another app").performClick()
        assertEquals(listOf("open photo0", "open video"), asked - "controls true")
        page("video").performTouchInput { swipeLeft() }
        page("photo2").assertIsDisplayed()
        assertFalse(player.failed)
    }

    @Test fun `large photos are read smaller`() = assertEquals(listOf(1, 1, 2, 4), listOf(sample(1080, 1350), sample(4096, 100), sample(3000, 4097), sample(9000, 12_000)))
}
