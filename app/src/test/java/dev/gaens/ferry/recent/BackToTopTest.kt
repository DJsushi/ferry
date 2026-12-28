package dev.gaens.ferry.recent

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The two ways back to the top of a long list: a tap on the open tab, and the button with the arrow. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real heights of text
class BackToTopTest {
    /** 0 is with animations off. */
    private var slowness = 1f
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>(object : MotionDurationScale { override val scaleFactor get() = slowness })

    private val now = 1_800_000_000_000L
    private val day = 86_400_000L
    private fun file(title: String, job: Int, used: Long, post: String? = null) =
        Download(title, title, "soundcloud.com", null, Choice(MediaType.AUDIO, Quality.Best, Format.MP3), ShareAction.SAVE, used, "content://$title", "audio/mpeg", job, post)

    /** A share of a hundred songs, then many of one each, all below one header. */
    private val long = (1..100).map { file("Song $it,", 1, now - 60 * day - it, "A playlist") } + (2..400).map { file("Video $it,", it, now - 60 * day - 100 - it) }
    private var grouped by mutableStateOf(true)
    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private var pasted = 0

    private fun show(files: List<Download> = long) = compose.setContent {
        FerryTheme { CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Tabs(
                recent = { taps -> RecentScreen(files, grouped, { grouped = it }, {}, {}, { _, _ -> }, onPaste = { pasted++ }, clock = { now }, taps = taps) },
                settings = { Text("the settings") },
            )
        } }
    }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun bounds(name: String): DpRect = button(name).getUnclippedBoundsInRoot()
    private fun tap(text: String) = compose.onNodeWithText(text).performClick()
    private fun there(name: String) = compose.onAllNodesWithContentDescription(name).fetchSemanticsNodes().isNotEmpty()
    private val arrow get() = there("Back to top")

    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun scrolled() = list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
    private fun isAtTop(first: String) {
        assertEquals(0f, scrolled())
        text(first).assertIsDisplayed()
    }
    /** Down by so many heights of the list, to the pixel, or up. */
    private fun scroll(screens: Float) {
        list().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, screens * list().fetchSemanticsNode().size.height) }
        compose.waitForIdle()
    }
    private fun toEnd() = repeat(3) { scroll(200f) }
    private fun search(text: String, first: String) {
        button("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput(text)
        compose.waitUntil(5000) { compose.onAllNodesWithText(first, substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }
    /** Shows each of the places that have a top, one after the other, and gives [check] its first row. */
    private fun everywhere(check: (first: String) -> Unit) {
        show()
        check("A playlist")
        tap("Files")
        check("Song 1,")
        search("video", "Video 2,")
        check("Video 2,")
        button("Back").performClick()
        tap("Groups")
        list().performScrollToIndex(0)
        text("A playlist").performClick()
        check("Song 1,")
        search("song", "Song 1,")
        check("Song 1,")
    }

    // The tab

    @Test fun `a tap on the open tab leads to the top from one screen down, wherever that is`() = everywhere { first ->
        scroll(1f)
        text(first).assertDoesNotExist()
        tap("Recent")
        isAtTop(first)
    }

    @Test fun `and from any depth`() = everywhere { first ->
        toEnd()
        tap("Recent")
        isAtTop(first)
    }

    @Test fun `on a page and in a search it stays there`() {
        show()
        text("A playlist").performClick()
        scroll(2f)
        tap("Recent")
        button("Back").assertExists()
        text("A playlist").assertIsDisplayed()
        isAtTop("Song 1,")
        search("song 1", "Song 1,")
        scroll(1f)
        tap("Recent")
        compose.onNode(hasSetTextAction()).assertExists()
        isAtTop("Song 1,")
        text("Song 2,").assertDoesNotExist()
    }

    @Test fun `from the settings the first tap leads to where the list was, and the second to the top`() {
        show()
        list().performScrollToIndex(200)
        val place = text("Video 205,").getUnclippedBoundsInRoot().top
        tap("Settings")
        text("the settings").assertExists()
        tap("Recent")
        assertEquals(place, text("Video 205,").getUnclippedBoundsInRoot().top)
        tap("Recent")
        isAtTop("A playlist")
    }

    @Test fun `what is selected stays so`() {
        show()
        list().performScrollToIndex(200)
        text("Video 205,").performTouchInput { longClick() }
        text("Video 207,").performClick()
        tap("Recent")
        isAtTop("A playlist")
        text("2 selected").assertExists()
        list().performScrollToIndex(200)
        for (title in listOf("Video 205,", "Video 207,")) assertEquals("On", text(title).fetchSemanticsNode().config[SemanticsProperties.ToggleableState].name)
    }

    /** Taps with a second finger, so that the first one can stay down. */
    private fun touch(name: String) {
        val at = (if (name == "Recent") text(name) else button(name)).fetchSemanticsNode().boundsInRoot.center
        compose.onRoot().performTouchInput { down(1, at); up(1) }
    }

    @Test fun `also while a finger or a fling still moves the list`() {
        show()
        for (name in listOf("Recent", "Back to top")) {
            list().performScrollToIndex(200)
            compose.onRoot().performTouchInput { down(0, center); repeat(8) { moveBy(0, Offset(0f, -40f)) } }
            touch(name)
            isAtTop("A playlist")
            compose.onRoot().performTouchInput { up(0) }
            isAtTop("A playlist")

            list().performScrollToIndex(200)
            compose.mainClock.autoAdvance = false
            list().performTouchInput { swipeUp(durationMillis = 60) }
            compose.mainClock.advanceTimeBy(64)
            val before = scrolled()
            compose.mainClock.advanceTimeBy(32)
            assertNotEquals("it must still move", before, scrolled())
            touch(name)
            compose.mainClock.autoAdvance = true
            isAtTop("A playlist")
        }
    }

    // The button

    @Test fun `far down an arrow leads to the top, wherever that is, and is gone there`() = everywhere { first ->
        assertTrue(!arrow)
        toEnd()
        button("Back to top").performClick()
        isAtTop(first)
        assertTrue(!arrow)
    }

    @Test fun `it comes after four screens, not after three`() = everywhere {
        scroll(3f)
        assertTrue(!arrow)
        scroll(1.05f)
        assertTrue(arrow)
        scroll(-20f)
    }

    @Test fun `it does not come and go around the limit`() {
        show()
        scroll(3.8f)
        repeat(3) {
            assertTrue(!arrow)
            scroll(0.05f)
        }
        scroll(0.1f)
        repeat(3) {
            assertTrue(arrow)
            scroll(-0.1f)
        }
        scroll(-0.4f)
        assertTrue(!arrow)
    }

    @Test fun `rows and headers of other heights do not mislead it`() {
        // Each row below a header of its own.
        show((1..200).map { file("Video $it,", it, now - it * 31 * day) })
        scroll(3f)
        assertTrue(!arrow)
        scroll(1.05f)
        assertTrue(arrow)
    }

    @Test fun `nor does a day with many followed by days with one each`() {
        val today = (1..47).map { file("Video $it,", it, now - it) }
        show(today + (1..6).map { file("Older $it,", 100 + it, now - it * day) } + (1..100).map { file("Old $it,", 200 + it, now - 60 * day - it) })
        scroll(3f)
        assertTrue(!arrow)
        scroll(1.05f)
        text("Older 1,").assertIsDisplayed() // or this tests nothing
        assertTrue(arrow)
    }

    @Test fun `with animations off either way is at the top at once`() {
        slowness = 0f
        show()
        for (name in listOf("Recent", "Back to top")) {
            toEnd()
            compose.mainClock.autoAdvance = false
            touch(name)
            compose.mainClock.advanceTimeByFrame()
            compose.mainClock.advanceTimeByFrame()
            isAtTop("A playlist")
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun `with animations on it glides only the last bit`() {
        show()
        toEnd()
        compose.mainClock.autoAdvance = false
        touch("Back to top")
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val left = scrolled()
        assertTrue("$left", left > 0)
        compose.mainClock.advanceTimeBy(1000)
        isAtTop("A playlist")
        compose.mainClock.autoAdvance = true
    }

    @Test fun `it makes room for the buttons of a selection and comes back after them`() {
        show()
        list().performScrollToIndex(200)
        for (end in listOf("Stop selecting", "Remove")) {
            text("Video 205,").performTouchInput { longClick() }
            assertTrue(!arrow)
            button("Send 1").assertExists()
            button(end).performClick()
            button("Send 1").assertDoesNotExist()
            assertTrue(arrow)
        }
    }

    @Test fun `paste link is only its icon meanwhile, and works`() {
        show()
        for (mode in listOf("Groups", "Files")) {
            tap(mode)
            list().performScrollToIndex(0)
            val wide = bounds("Paste link")
            assertTrue("$wide", wide.right - wide.left > 100.dp)
            toEnd()
            val small = bounds("Paste link")
            assertEquals(56f, (small.right - small.left).value, 0.5f)
            assertEquals(wide.right, small.right)
            button("Paste link").performClick()
            button("Back to top").performClick()
            assertEquals(wide, bounds("Paste link"))
        }
        assertEquals(2, pasted)
    }

    @Test fun `it stands beside paste link, towards the middle`() {
        show()
        toEnd()
        fun gap() = bounds("Paste link").left - bounds("Back to top").right
        assertTrue("${gap()}", gap() in 16.dp..20.dp)
        direction = LayoutDirection.Rtl
        compose.waitForIdle()
        val mirrored = bounds("Back to top").left - bounds("Paste link").right
        assertTrue("$mirrored", mirrored in 16.dp..20.dp)
    }

    @Test fun `on a page and in a search it stands alone in the corner, and covers no button of the last row`() {
        show()
        for (last in listOf("Song 100,", "Video 400,")) {
            if (last == "Song 100,") text("A playlist").performClick() else { button("Back").performClick(); search("video", "Video 2,") }
            toEnd()
            assertTrue(!there("Paste link"))
            assertTrue("${bounds("Back to top")}", bounds("Back to top").right >= 340.dp)
            assertTrue(text(last).getUnclippedBoundsInRoot().bottom <= bounds("Back to top").top)
        }
        compose.onNodeWithText("Recent").assertIsSelected()
    }
}
