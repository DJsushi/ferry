package dev.gaens.ferry.recent

import androidx.activity.ComponentActivity
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The two ways back to the top of a long list, a tap on the open tab and the button with the arrow, and the spring at both ends. */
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
    /** What was left for Android's own stretch: the speed at the end of each fling, and each step of a finger beyond an end. */
    private val flung = mutableListOf<Float>()
    private val pulled = mutableListOf<Float>()

    private inner class Stretch(private val android: OverscrollFactory) : OverscrollFactory {
        override fun createOverscrollEffect(): OverscrollEffect {
            val effect = android.createOverscrollEffect()
            return object : OverscrollEffect {
                override fun applyToScroll(delta: Offset, source: NestedScrollSource, performScroll: (Offset) -> Offset) =
                    effect.applyToScroll(delta, source) { step -> performScroll(step).also { if (source == NestedScrollSource.UserInput && it != step) pulled += (step - it).y } }
                override suspend fun applyToFling(velocity: Velocity, performFling: suspend (Velocity) -> Velocity) =
                    effect.applyToFling(velocity) { speed -> performFling(speed).also { flung += (speed - it).y } }
                override val isInProgress get() = effect.isInProgress
                override val node get() = effect.node
            }
        }
        override fun equals(other: Any?) = this === other
        override fun hashCode() = 1
    }

    private fun show(files: List<Download> = long) = compose.setContent {
        FerryTheme { CompositionLocalProvider(LocalLayoutDirection provides direction, LocalOverscrollFactory provides LocalOverscrollFactory.current!!.let { remember { Stretch(it) } }) {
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

    // The spring

    private fun top(text: String) = text(text).getUnclippedBoundsInRoot().top.value
    /** How far below its place the row [first] is, in dp, in each frame once [start] brought the list to its top, and that it then rests there. */
    private fun way(first: String, rest: Float, start: () -> Unit): List<Float> {
        compose.mainClock.autoAdvance = false
        start()
        val way = mutableListOf<Float>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            if (scrolled() == 0f) way += top(first) - rest
        }
        compose.mainClock.autoAdvance = true
        isAtTop(first)
        assertEquals(rest, top(first))
        return way
    }
    private fun fling(millis: Long = 60) = list().performTouchInput { swipe(center, bottomCenter, millis) }

    private fun springs(way: List<Float>) {
        val furthest = way.max()
        assertTrue("$way", furthest in 8f..24f && way.min() in -5f..-0.5f)
        assertTrue("no halt before it: $way", way[1] > 1)
        // Up, then back beyond its place, then into it.
        val turns = way.zipWithNext { a, b -> b - a }.filter { abs(it) > 0.1f }.zipWithNext().count { (a, b) -> a * b < 0 }
        assertTrue("$turns turns: $way", turns <= 2)
        val over = way.indexOfLast { abs(it) >= 0.5f } * 16
        assertTrue("$over ms: $way", over in 200..500)
    }
    private fun still(way: List<Float>) = assertEquals(emptyList<Float>(), way.filter { it != 0f })

    @Test fun `after the arrow and the tab the list goes a little too far and comes back, wherever that is`() = everywhere { first ->
        val rest = top(first)
        for (name in listOf("Recent", "Back to top")) {
            toEnd()
            springs(way(first, rest) { touch(name) })
        }
    }

    @Test fun `a fling that runs into the top springs in place of Android's stretch, wherever that is`() = everywhere { first ->
        val rest = top(first)
        scroll(1.5f)
        flung.clear()
        springs(way(first, rest) { fling() })
        assertEquals(listOf(0f), flung)
        assertEquals(emptyList<Float>(), pulled)
    }

    @Test fun `the faster the list arrives, the further it goes`() {
        show()
        val rest = top("A playlist")
        val furthest = listOf(700L, 300L, 60L).map { millis ->
            list().performScrollToIndex(0)
            scroll(0.55f)
            way("A playlist", rest) { fling(millis) }.max()
        }
        assertTrue("$furthest", furthest[0] > 0.5f && furthest[0] < furthest[1] - 1 && furthest[1] < furthest[2] - 1 && furthest[2] <= 24)
    }

    @Test fun `the header goes along, and nothing gets over the top bar`() {
        show()
        val bar = list().fetchSemanticsNode().boundsInRoot.top
        val rest = top("November 2026")
        toEnd()
        val shown = mutableListOf<Float>()
        compose.mainClock.autoAdvance = false
        touch("Recent")
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            shown += top("November 2026") - rest
            assertTrue(text("November 2026").fetchSemanticsNode().boundsInRoot.top >= bar)
        }
        compose.mainClock.autoAdvance = true
        assertTrue("$shown", shown.max() > 8 && shown.min() < -0.5f)
    }

    @Test fun `a finger that pulls at the top gets only Android's stretch`() = everywhere { first ->
        val rest = top(first)
        for (millis in listOf(1000L, 60L)) {
            pulled.clear()
            flung.clear()
            still(way(first, rest) { fling(millis) })
            assertTrue("$pulled", pulled.sum() > 0)
        }
        assertTrue("$flung", flung.single() > 0) // the quick one, let go with speed
    }

    @Test fun `nor does a finger that drags the list to the top and goes on`() {
        show()
        val rest = top("A playlist")
        scroll(0.1f)
        still(way("A playlist", rest) { fling() })
        assertTrue("$flung", flung.single() > 0)
    }

    /** The last row of the list that shows, which is at its end. */
    private fun last() = listOf("Video 400,", "Song 100,").first { compose.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private val atEnd get() = list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].run { value() == maxValue() }
    /** As [way], but how far above its place the last row is at the end of the list. */
    private fun wayUp(last: String, rest: Float, start: () -> Unit): List<Float> {
        compose.mainClock.autoAdvance = false
        start()
        val way = mutableListOf<Float>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            if (atEnd) way += rest - top(last)
        }
        compose.mainClock.autoAdvance = true
        assertTrue(atEnd)
        assertEquals(rest, top(last))
        return way
    }
    private fun flingUp(millis: Long = 60) = list().performTouchInput { swipe(center, topCenter, millis) }

    @Test fun `a fling that runs into the end springs there too, wherever that is`() = everywhere {
        toEnd()
        val last = last()
        val rest = top(last)
        scroll(-1.5f)
        flung.clear()
        pulled.clear()
        springs(wayUp(last, rest) { flingUp() })
        assertEquals(listOf(0f), flung)
        assertEquals(emptyList<Float>(), pulled)
        for (button in listOf("Paste link", "Back to top")) if (there(button)) assertTrue(text(last).getUnclippedBoundsInRoot().bottom <= bounds(button).top)
    }

    @Test fun `a finger that pulls at the end gets only Android's stretch`() = everywhere {
        toEnd()
        val last = last()
        val rest = top(last)
        for (millis in listOf(1000L, 60L)) {
            pulled.clear()
            flung.clear()
            still(wayUp(last, rest) { flingUp(millis) })
            assertTrue("$pulled", pulled.sum() < 0)
        }
        assertTrue("$flung", flung.single() < 0) // the quick one, let go with speed
    }

    @Test fun `touched on the way it scrolls at once and ends in its place`() {
        show()
        val rest = top("A playlist")
        for (name in listOf("Recent", "Back to top")) {
            toEnd()
            compose.mainClock.autoAdvance = false
            touch(name)
            var frames = 0
            while (compose.onAllNodesWithText("A playlist").fetchSemanticsNodes().isEmpty() || top("A playlist") - rest < 10) { compose.mainClock.advanceTimeByFrame(); assertTrue(frames++ < 60) }
            list().performTouchInput { down(0, center); moveBy(0, Offset(0f, -viewConfiguration.touchSlop)); moveBy(0, Offset(0f, -30f)) }
            compose.mainClock.advanceTimeByFrame()
            assertTrue(scrolled() > 0)
            repeat(60) { compose.mainClock.advanceTimeByFrame() }
            assertEquals(rest - 30, top("A playlist"), 1f)
            list().performTouchInput { moveBy(0, Offset(0f, 30f), delayMillis = 500); up(0) }
            compose.mainClock.autoAdvance = true
            isAtTop("A playlist")
            assertEquals(rest, top("A playlist"))
        }
    }

    private fun nothingSprings(first: String) {
        val rest = top(first)
        for (name in listOf("Recent", "Back to top")) {
            toEnd()
            still(way(first, rest) { touch(name) })
        }
        scroll(1.5f)
        flung.clear()
        still(way(first, rest) { fling() })
        assertEquals(listOf(0f), flung) // nor does it stretch
        toEnd()
        val last = last()
        val end = top(last)
        scroll(-1.5f)
        flung.clear()
        still(wayUp(last, end) { flingUp() })
        assertEquals(listOf(0f), flung)
        list().performScrollToIndex(0)
    }

    @Test fun `with animations off nothing springs in groups, on a page and in a search`() {
        slowness = 0f
        show()
        nothingSprings("A playlist")
        text("A playlist").performClick()
        nothingSprings("Song 1,")
        search("song", "Song 1,")
        nothingSprings("Song 1,")
    }

    @Test fun `nor in files`() {
        slowness = 0f
        grouped = false
        show()
        nothingSprings("Song 1,")
    }

    @Test fun `a list at its top stays still when the tab is tapped`() = everywhere { first ->
        still(way(first, top(first)) { touch("Recent") })
    }

    @Test fun `the handle for scrolling by date does not make it spring`() {
        show()
        val rest = top("A playlist")
        scroll(2f)
        val grip = compose.onNodeWithTag("grip", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center
        still(way("A playlist", rest) {
            compose.onRoot().performTouchInput { down(grip) }
            // Inwards it moves the list further.
            for (step in listOf(Offset(-120f, 0f), Offset(0f, -100f), Offset(0f, -100f))) {
                compose.mainClock.advanceTimeByFrame()
                compose.onRoot().performTouchInput { moveBy(step) }
            }
            compose.onRoot().performTouchInput { up() }
        })
    }

    @Test fun `nor at the end`() {
        show()
        toEnd()
        val last = last()
        val rest = top(last)
        scroll(-2f)
        val grip = compose.onNodeWithTag("grip", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center
        still(wayUp(last, rest) {
            compose.onRoot().performTouchInput { down(grip) }
            for (step in listOf(Offset(-120f, 0f), Offset(0f, 100f), Offset(0f, 100f))) {
                compose.mainClock.advanceTimeByFrame()
                compose.onRoot().performTouchInput { moveBy(step) }
            }
            compose.onRoot().performTouchInput { up() }
        })
    }
}
