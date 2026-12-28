package dev.gaens.ferry.recent

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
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

/** Changing between "Groups" and "Files" with a finger. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w360dp-h800dp")
class SwipeListsTest {
    /** 0 is with animations off. */
    private var slowness = 1f
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>(object : MotionDurationScale { override val scaleFactor get() = slowness })

    private val now = 1_800_000_000_000L
    /** Forty shares of nine songs, all below one header. */
    private val downloads = (1..40).flatMap { job -> (1..9).map { "Song $job-$it" to job } }.mapIndexed { i, (title, job) ->
        Download(title, title, "soundcloud.com", null, Choice(MediaType.AUDIO, Quality.Best, Format.MP3), ShareAction.SAVE, now - 60 * 86_400_000L - i, "content://$title", "audio/mpeg", job, "Set $job")
    }
    private var grouped by mutableStateOf(true)
    private var direction by mutableStateOf(LayoutDirection.Ltr)
    /** All that was opened, and each change of the list. */
    private val events = mutableListOf<String>()

    private fun show() = compose.setContent {
        FerryTheme { CompositionLocalProvider(LocalLayoutDirection provides direction) {
            RecentScreen(downloads, grouped, { grouped = it; events += if (it) "groups" else "files" }, { events += "open ${it.item}" }, {}, { _, _ -> }, clock = { now })
        } }
    }

    private fun text(text: String) = compose.onNodeWithText(text)
    private fun top(text: String) = text(text).getUnclippedBoundsInRoot().top
    private fun left(text: String) = text(text).getUnclippedBoundsInRoot().left
    private fun there(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun scroll(index: Int, above: Float = 0f) {
        list().performScrollToIndex(index)
        list().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, with(compose.density) { above.dp.toPx() }) }
        compose.waitForIdle()
    }
    /** What there is on the screen, and where. */
    private fun view() = compose.onAllNodes(hasAnyAncestor(hasScrollToIndexAction()) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].first().text to it.positionInRoot }.toSet()

    // The finger, in dp.
    private var x = 0f
    private var y = 0f
    private fun touch(block: TouchInjectionScope.(Offset) -> Unit) {
        compose.onRoot().performTouchInput { block(Offset(x * density, y * density)) }
        compose.waitForIdle()
    }
    private fun down(x: Float = 180f, y: Float = 400f) { this.x = x; this.y = y; touch { down(it) } }
    /** Slowly in a few steps, so that letting go has no speed. */
    private fun move(right: Float = 0f, down: Float = 0f) {
        repeat(8) {
            x += right / 8
            y += down / 8
            touch { moveTo(it, delayMillis = 30) }
        }
        touch { advanceEventTime(300); moveTo(it) }
    }
    private fun up() = touch { up() }
    private fun swipe(right: Float, down: Float = 0f) { down(); move(right, down); up() }

    private fun isAt(mode: String) {
        text(mode).assertIsSelected()
        text(if (mode == "Files") "Groups" else "Files").assertIsNotSelected()
        assertEquals(mode == "Groups", grouped)
        compose.onAllNodes(hasScrollToIndexAction()).fetchSemanticsNodes().single() // the other one is gone, to the last pixel
    }

    @Test fun `to the files and back, and nothing beyond them`() {
        show()
        swipe(right = 250f)
        isAt("Groups")
        swipe(right = -250f)
        isAt("Files")
        assertTrue(there("Song 1-1"))
        swipe(right = -250f)
        isAt("Files")
        swipe(right = 250f)
        isAt("Groups")
        assertEquals(listOf("files", "groups"), events)
    }

    @Test fun `a short quick swipe is enough`() {
        show()
        compose.onRoot().performTouchInput { down(center); repeat(5) { moveBy(Offset(-20f * density, 0f), delayMillis = 10) }; up() }
        isAt("Files")
    }

    @Test fun `the other list comes in with the finger, at the same spot from the start`() {
        show()
        scroll(21, 20f)
        val place = top("Set 21")
        val before = left("Set 21")
        down()
        move(right = -60f)
        assertEquals(place, top("Song 21-1"))
        val (group, file) = left("Set 21") to left("Song 21-1")
        assertEquals(360f, (file - group).value, 1f)
        assertTrue("$group", group < before - 30.dp)
        text("Groups").assertIsSelected()
        move(right = -200f)
        text("Files").assertIsSelected() // from where it would go on
        up()
        isAt("Files")
        assertEquals(place, top("Song 21-1"))
        assertEquals(before, left("Song 21-1"))
    }

    @Test fun `there and back by swiping or by the switch leads to exactly the same place`() {
        show()
        text("Files").performClick()
        scroll(1 + 24 * 9 + 3, 13f)
        val before = view()
        for (there in listOf({ swipe(right = 250f) }, { text("Groups").performClick(); Unit })) for (back in listOf({ swipe(right = -250f) }, { text("Files").performClick(); Unit })) {
            there()
            isAt("Groups")
            back()
            isAt("Files")
            assertEquals(before, view())
        }
    }

    @Test fun `a swipe that is taken back leaves no trace`() {
        show()
        text("Files").performClick()
        scroll(1 + 24 * 9 + 3, 13f)
        val files = view()
        text("Groups").performClick()
        val groups = view()
        events.clear()
        down()
        move(right = -150f)
        move(right = 150f)
        up()
        assertEquals(groups, view())
        swipe(right = -90f) // let go early
        assertEquals(groups, view())
        isAt("Groups")
        assertEquals(emptyList<String>(), events)
        swipe(right = -250f)
        assertEquals(files, view())
    }

    @Test fun `from right to left the files are on the left`() {
        direction = LayoutDirection.Rtl
        show()
        swipe(right = -250f)
        isAt("Groups")
        down()
        move(right = 60f)
        assertTrue(left("Song 1-1") < left("Set 1"))
        move(right = 200f)
        up()
        isAt("Files")
    }

    @Test fun `the switch slides the lists too, and a finger can stop that and take it back`() {
        show()
        compose.mainClock.autoAdvance = false
        text("Files").performClick()
        compose.mainClock.advanceTimeBy(100)
        assertTrue("${left("Set 1")}", left("Set 1") in (-300).dp..50.dp)
        assertTrue(there("Song 1-1"))
        text("Files").assertIsSelected()
        compose.onRoot().performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(50)
        compose.onRoot().performTouchInput { repeat(10) { moveBy(Offset(34f * density, 0f), delayMillis = 30) }; advanceEventTime(300); moveBy(Offset.Zero); up() }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        isAt("Groups")
    }

    @Test fun `the switch leads back from the middle of a swipe`() {
        show()
        down()
        move(right = -250f)
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.advanceTimeBy(32)
        text("Groups").performClick()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        isAt("Groups")
        assertTrue(there("Set 1") && !there("Song 1-1"))
    }

    @Test fun `with animations off the list follows the finger, and the other one is there on letting go`() {
        slowness = 0f
        show()
        down()
        move(right = -200f)
        assertTrue(there("Set 1") && there("Song 1-1"))
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.advanceTimeBy(50)
        assertTrue(there("Song 1-1") && !there("Set 1"))
        compose.mainClock.autoAdvance = true
        isAt("Files")
        text("Groups").performClick()
        isAt("Groups")
    }

    // Other gestures

    @Test fun `scrolling that drifts to the side only scrolls`() {
        show()
        scroll(10)
        val side = left("Set 10")
        for (drift in listOf(-100f, 100f)) {
            val before = view()
            down()
            move(right = drift, down = -140f)
            move(right = drift)
            assertNotEquals(before, view())
            assertTrue(view().none { (_, place) -> place.x > 360 * compose.density.density })
            up()
            isAt("Groups")
        }
        assertEquals(side, left("Set 20"))
    }

    @Test fun `pulling the handle inwards changes its scale, not the list`() {
        show()
        text("Files").performClick()
        events.clear()
        list().performTouchInput { down(center); moveBy(Offset(0f, -viewConfiguration.touchSlop - 60)); advanceEventTime(200); moveBy(Offset.Zero); up() }
        compose.waitForIdle()
        val grip = compose.onNodeWithTag("grip", useUnmergedTree = true).getUnclippedBoundsInRoot()
        down((grip.left + grip.right).value / 2, (grip.top + grip.bottom).value / 2)
        move(right = -150f)
        assertTrue(compose.onAllNodes(SemanticsMatcher("the plate at the large scale") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("plate 2") == true }, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        move(right = 150f)
        up()
        isAt("Files")
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `after a long press the finger selects, and while selecting nothing swipes`() {
        show()
        down(y = top("Set 3").value + 10)
        compose.mainClock.advanceTimeBy(1000)
        move(right = -170f)
        assertTrue(there("1 selected · 9 files") && !there("Song 1-1"))
        up()
        swipe(right = -250f)
        assertTrue(there("1 selected · 9 files") && !there("Song 1-1"))
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `neither the search nor the page of a share swipes`() {
        show()
        compose.onNodeWithContentDescription("Search").performClick()
        swipe(right = -250f)
        compose.onNode(hasSetTextAction()).assertExists()
        assertTrue(there("Set 1") && !there("Song 1-1"))
        compose.onNodeWithContentDescription("Back").performClick()
        text("Set 1").performClick()
        swipe(right = -250f)
        swipe(right = 250f)
        assertTrue(there("Song 1-1") && !there("Set 2"))
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `a search that opens while the lists still move is one list`() {
        show()
        compose.mainClock.autoAdvance = false
        text("Files").performClick()
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithContentDescription("Search").performClick()
        compose.mainClock.advanceTimeBy(50)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertExists()
        assertTrue(there("Song 1-1") && !there("Set 1"))
        compose.onNodeWithContentDescription("Back").performClick()
        isAt("Files")
    }
}
