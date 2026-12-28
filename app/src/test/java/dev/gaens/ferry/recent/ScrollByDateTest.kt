package dev.gaens.ferry.recent

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.running.ItemState
import dev.gaens.ferry.running.RunningItem
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.STRIP_ROWS
import dev.gaens.ferry.ui.theme.FerryTheme
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Scrolling the list of recent downloads with the handle, on Sunday, 27 December 2026. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real heights of text
class ScrollByDateTest {
    /** 0 is with animations off. */
    private var slowness = 1f
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>(object : MotionDurationScale { override val scaleFactor get() = slowness })
    private val zone = TimeZone.getDefault()

    @Before fun prague() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Prague"))

    @After fun back() = TimeZone.setDefault(zone)

    private val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).parse("2026-12-27 12:00")!!.time
    private var jobs = 0
    private fun file(title: String, daysAgo: Float, job: Int = ++jobs, post: String? = null) = Download(
        title, title, "reddit.com", null, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4), ShareAction.SEND, now - (daysAgo * 86_400_000).toLong(), "$title.mp4", "video/mp4", job, post,
    )
    /** One after the other, so many [days] apart. */
    private fun files(count: Int, days: Float = 1f) = List(count) { file("Video ${it + 1},", it * days) }

    private var downloads by mutableStateOf(emptyList<Download>())
    private var running by mutableStateOf(emptyList<RunningShare>())
    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private var fontScale by mutableFloatStateOf(1f)
    private var hint by mutableStateOf(false)
    private val held = mutableListOf<Boolean>()

    private fun show(files: List<Download>) {
        downloads = files
        compose.setContent {
            FerryTheme {
                CompositionLocalProvider(LocalLayoutDirection provides direction, LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    RecentScreen(downloads, true, {}, {}, {}, onRemove = { _, _ -> }, clock = { now }, running = running, hint = hint, onHeld = { held += it })
                }
            }
        }
    }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun top(text: String) = text(text).getUnclippedBoundsInRoot().top.value

    // What only the tests see, all in dp.
    private class Seen(val text: String, val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val middle get() = (top + bottom) / 2
        override fun toString() = "$text at $middle"
    }
    private fun seen(kind: String): List<Seen> {
        val nodes = compose.onAllNodes(SemanticsMatcher("a $kind") { node: SemanticsNode -> node.config.getOrNull(SemanticsProperties.TestTag)?.let { it == kind || it.startsWith("$kind ") } == true }, useUnmergedTree = true)
        return nodes.fetchSemanticsNodes().map {
            val density = compose.density.density
            Seen(it.config[SemanticsProperties.TestTag].removePrefix(kind).trim(), it.positionInRoot.x / density, it.positionInRoot.y / density, (it.positionInRoot.x + it.size.width) / density, (it.positionInRoot.y + it.size.height) / density)
        }.sortedBy { it.top }
    }
    private val plate get() = seen("plate").single()
    /** The scale, from 0 to 2. */
    private val scale get() = plate.text[0].digitToInt()
    private val month get() = plate.text.drop(2)
    private val labels get() = seen("label").map { it.text }

    // The finger, in dp.
    private var x = 0f
    private var y = 0f
    private fun touch(block: androidx.compose.ui.test.TouchInjectionScope.(Offset) -> Unit) {
        compose.onRoot().performTouchInput { block(Offset(x * density, y * density)) }
        compose.waitForIdle()
    }
    private fun grab() {
        if (seen("grip").isEmpty()) scroll()
        seen("grip").single().let { x = (it.left + it.right) / 2; y = it.middle }
        touch { down(it) }
    }
    /** In a few steps, as a hand does. */
    private fun move(inwards: Float = 0f, down: Float = 0f) = repeat(4) {
        x += (if (direction == LayoutDirection.Ltr) -inwards else inwards) / 4
        y += down / 4
        touch { moveTo(it) }
    }
    private fun moveTo(height: Float) = move(down = height - y)
    private fun letGo() = touch { up() }
    /** A little, so that the handle shows. */
    private fun scroll() {
        list().performTouchInput { down(center); moveBy(Offset(0f, -viewConfiguration.touchSlop - 60)); advanceEventTime(200); moveBy(Offset.Zero); up() }
        compose.waitForIdle()
    }
    /** To the end of the handle's way. */
    private fun toEnd() = moveTo(2000f)
    private fun pause(ms: Long) { compose.mainClock.advanceTimeBy(ms); compose.waitForIdle() }

    // Handle

    @Test fun `while a long list scrolls the handle says the month, and is gone two seconds later`() {
        show(files(200))
        assertTrue(seen("grip").isEmpty())
        list().performScrollToIndex(45)
        scroll()
        assertEquals("November 2026", seen("date").single().text)
        assertEquals(360f, seen("handle").single().right, 0.5f)
        pause(1500)
        assertEquals(1, seen("handle").size)
        pause(1500)
        assertTrue(seen("grip").isEmpty() && seen("handle").isEmpty())
    }

    @Test fun `a short list has no handle`() {
        show(files(12))
        scroll()
        assertTrue(seen("grip").isEmpty())
    }

    @Test fun `the page of a share has no handle`() {
        show((1..100).map { file("Song $it,", 1f, job = 500, post = "A playlist") })
        text("A playlist").performClick()
        text("Song 1,").assertExists()
        scroll()
        assertTrue(seen("grip").isEmpty())
    }

    @Test fun `the handle leads through the results of a search`() {
        show(files(200) + (1..100).map { file("Other $it,", 200f + it) })
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("video")
        compose.waitUntil(5000) { compose.onAllNodesWithText("Video 1,", substring = true).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        grab()
        move(inwards = 100f)
        toEnd()
        text("Video 200,").assertExists()
        compose.onAllNodesWithText("Other", substring = true).assertCountEquals(0)
    }

    @Test fun `the handle stays above the button and below the header`() {
        show(files(200))
        val paste = compose.onNodeWithContentDescription("Paste link", useUnmergedTree = true).getUnclippedBoundsInRoot().top.value
        list().performScrollToIndex(200)
        scroll()
        assertTrue("${seen("grip")} $paste", seen("grip").single().bottom <= paste)
        letGoTop()
        assertTrue(seen("handle").single().top >= list().getUnclippedBoundsInRoot().top.value)
    }

    private fun letGoTop() {
        grab()
        move(inwards = 100f)
        moveTo(0f)
        letGo()
        pause(500)
    }

    @Test fun `from right to left it is all mirrored`() {
        direction = LayoutDirection.Rtl
        show(files(1000))
        grab()
        assertEquals(0f, seen("handle").single().left, 0.5f)
        assertEquals(78f, plate.left, 1f)
        move(inwards = 60f)
        assertEquals(1, scale)
        assertTrue(plate.left > 124)
    }

    // Scrolling

    @Test fun `the height of a row moves the list by three rows`() {
        show(files(200))
        list().performScrollToIndex(60)
        grab()
        val row = text("Video 60,").getUnclippedBoundsInRoot().run { (bottom - top).value }
        val before = top("Video 63,")
        move(down = row)
        assertEquals(before - 3 * row, top("Video 63,"), 2f)
    }

    @Test fun `at the large scale both ends of a very long list are within one movement`() {
        show(files(2000))
        grab()
        move(inwards = 100f)
        toEnd()
        text("Video 2000,").assertExists()
        moveTo(0f)
        text("Video 1,").assertExists()
    }

    @Test fun `back at the edge the list stays and moves in small steps again`() {
        show(files(2000))
        grab()
        move(inwards = 100f)
        moveTo(400f)
        val before = month
        val rows = visible()
        move(inwards = -100f)
        assertEquals(0, scale)
        assertEquals(before, month)
        assertEquals(rows, visible())
        val first = rows.keys.toList()[6]
        move(down = 20f)
        assertEquals(rows[first]!! - 60, visible()[first]!!, 2f)
    }

    /** Which rows show, and where. */
    private fun visible() = compose.onAllNodes(SemanticsMatcher("a row") { node -> node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.startsWith("Video") } == true }).fetchSemanticsNodes()
        .associate { it.config[SemanticsProperties.Text].first { text -> text.text.startsWith("Video") }.text to it.positionInRoot.y / compose.density.density }

    @Test fun `there and back leads to the same rows, and moving sideways scrolls nothing`() {
        show(files(2000))
        grab()
        move(inwards = 100f)
        moveTo(300f)
        val rows = visible()
        move(down = 120f)
        assertFalse(rows == visible())
        moveTo(300f)
        assertEquals(rows, visible())
        for (way in listOf(150f, -200f, 30f)) { move(inwards = way); assertEquals(rows, visible()) }
    }

    @Test fun `a finger that drifts back does not change the scale`() {
        show(files(1000))
        grab()
        move(inwards = 54f)
        assertEquals(1, scale)
        for (way in listOf(-20f, 20f, -20f)) { move(inwards = way, down = 30f); assertEquals(1, scale) }
        move(inwards = -10f)
        assertEquals(0, scale)
    }

    @Test fun `grabbed again a second later the list goes on from where it is, at the small scale`() {
        show(files(1000))
        grab()
        move(inwards = 100f)
        moveTo(350f)
        letGo()
        pause(1000)
        val rows = visible()
        grab()
        assertEquals(rows, visible())
        assertEquals(0, scale)
    }

    @Test fun `a selection stays as it is`() {
        show(files(500))
        text("Video 2,").performTouchInput { longClick() }
        text("1 selected").assertExists()
        grab()
        move(inwards = 100f)
        toEnd()
        letGo()
        text("1 selected").assertExists()
        grab()
        move(inwards = 100f)
        moveTo(0f)
        text("Video 2,").assertIsOn()
    }

    @Test fun `a download that ends meanwhile leaves the rows where they are`() {
        show(files(1000))
        grab()
        move(inwards = 100f)
        moveTo(300f)
        val rows = visible()
        downloads = listOf(file("Video new,", -0.1f)) + downloads
        compose.waitForIdle()
        assertEquals(rows, visible())
        move(inwards = -100f)
        assertSmallStep()
        move(inwards = 100f)
        toEnd()
        text("Video 1000,").assertExists()
        moveTo(0f)
        text("Video new,").assertExists()
    }

    @Test fun `when the topmost row goes meanwhile the next touch does not move the list`() {
        show(files(1000))
        list().performScrollToIndex(60)
        grab()
        move(down = 7f)
        val first = visible().minBy { it.value }.key
        downloads = downloads.filter { it.title != first }
        compose.waitForIdle()
        assertSmallStep()
    }

    /** One dp of the finger at the small scale is three of the list. */
    private fun assertSmallStep() {
        val rows = visible()
        y += 1
        touch { moveTo(it) }
        val after = visible().filterKeys { it in rows }
        assertTrue(after.size >= 5)
        for ((row, top) in after) assertEquals(rows[row]!! - 3, top, 1.5f)
    }

    private fun share(name: String) = RunningShare(
        UUID.nameUUIDFromBytes(name.toByteArray()), ShareAction.SAVE, "youtube.com", name, items = listOf(RunningItem(name, name, state = ItemState.FETCHING, percent = 40)), percent = 40,
    )

    @Test fun `running downloads are at the very top, with the month of the first row with a date`() {
        running = listOf(share("Harbour"))
        show(files(400, days = 1f).map { it.copy(used = it.used - 40 * 86_400_000L) })
        list().performScrollToIndex(100)
        grab()
        move(inwards = 100f)
        moveTo(0f)
        text("Harbour").assertExists()
        assertEquals("Nov 2026", month)
    }

    @Test fun `running rows count with their own height, also with the largest text`() {
        running = List(3) { share("Harbour $it,") }
        fontScale = 2f
        show(files(400))
        fun height(text: String) = text(text).getUnclippedBoundsInRoot().run { (bottom - top).value }
        assertTrue(abs(height("Harbour 1,") - height("Video 1,")) > 1) // or this shows nothing
        grab()
        val rows = visible()
        move(down = 100f) // past the running rows
        val both = visible().filterKeys { it in rows }
        assertTrue(both.isNotEmpty())
        for ((row, top) in both) assertEquals(rows[row]!! - 300, top, 2f)
        move(down = -100f)
        assertEquals(rows, visible())
    }

    @Test fun `the handle shows while running downloads fill the screen`() {
        running = List(20) { share("Harbour $it,") }
        show(files(400))
        assertEquals(emptyMap<String, Float>(), visible())
        grab()
        move(inwards = 100f)
        toEnd()
        text("Video 400,").assertExists()
        moveTo(0f)
        text("Harbour 0,").assertExists()
    }

    // Back

    private fun reserved(): List<Rect> {
        fun rects(view: View): List<Rect> = view.systemGestureExclusionRects + ((view as? ViewGroup)?.let { group -> (0 until group.childCount).flatMap { rects(group.getChildAt(it)) } } ?: emptyList())
        return rects(compose.activity.window.decorView)
    }

    @Test fun `back does nothing while the handle is held, and works before and after`() {
        show(files(300))
        text("Video 2,").performTouchInput { longClick() }
        grab()
        Espresso.pressBack()
        compose.waitForIdle()
        text("1 selected").assertExists()
        assertEquals(0, scale)
        letGo()
        Espresso.pressBack()
        compose.waitForIdle()
        text("1 selected").assertDoesNotExist()
    }

    @Test fun `the area of the handle is reserved for as long as it shows`() {
        show(files(300))
        assertEquals(emptyList<Rect>(), reserved())
        scroll()
        val grip = seen("grip").single()
        val area = reserved().single()
        val density = compose.density.density
        assertEquals(48f, area.width() / density, 1f)
        assertEquals(64f, area.height() / density, 1f)
        assertEquals(grip.top, area.top / density, 1f)
        pause(3000)
        assertEquals(emptyList<Rect>(), reserved())
    }

    // Plate, labels and hint

    @Test fun `the plate stands beside the finger and snaps to a place for each scale`() {
        show(files(1000))
        grab()
        assertEquals(360 - 78f, plate.right, 1f)
        assertEquals(y, plate.middle, 1f)
        move(inwards = 40f)
        assertEquals(0, scale)
        assertTrue("${plate.right}", plate.right in 360f - 92..360f - 84) // gives way a little
        move(inwards = 12f)
        assertEquals(1, scale)
        assertTrue("${plate.right}", plate.right in 360f - 138..360f - 124)
        move(inwards = 44f)
        assertEquals(2, scale)
        move(inwards = 200f)
        assertTrue("${plate.right}", plate.right in 360f - 184.5f..360f - 170)
    }

    @Test fun `within a month the plate says the same all the time`() {
        show(files(200, days = 0.5f))
        list().performScrollToIndex(62)
        grab()
        repeat(8) { assertEquals("Nov 2026", month); move(down = 10f) }
    }

    @Test fun `labels show days, then months, then years`() {
        show(files(1800))
        grab()
        moveTo(300f)
        assertTrue("$labels", labels.all { Regex("\\d+ \\w+").matches(it) } && labels.size >= 4)
        move(inwards = 54f)
        assertTrue("$labels", labels.all { Regex("[A-Z]\\w+( \\d{4})?").matches(it) } && labels.size >= 4)
        move(inwards = 44f)
        assertTrue("$labels", labels.all { Regex("\\d{4}").matches(it) } && labels.size >= 3)
    }

    @Test fun `a label of a year leads to its last month`() {
        show(files(1800))
        grab()
        moveTo(300f)
        move(inwards = 100f)
        val label = seen("label").single { it.text == "2024" }
        moveTo(label.middle)
        assertTrue(month, month in listOf("Dec 2024", "Jan 2025")) // one dp is several rows here
        move(down = 2f)
        assertEquals("Dec 2024", month)
    }

    @Test fun `a list of one year shows months at the large scale`() {
        show(files(330))
        grab()
        moveTo(300f)
        move(inwards = 100f)
        assertTrue("$labels", labels.size >= 3 && labels.none { Regex("\\d{4}").matches(it) })
    }

    @Test fun `labels never overlap each other or the plate, also with the largest text`() {
        fontScale = 2f
        show(files(1800))
        grab()
        for (way in listOf(0f, 54f, 46f)) {
            move(inwards = way)
            for (height in listOf(200f, 330f, 480f)) {
                moveTo(height)
                val all = (seen("label") + plate).sortedBy { it.top }
                for ((a, b) in all.zipWithNext()) assertTrue("$a $b", a.bottom <= b.top)
            }
        }
    }

    @Test fun `labels stand still while the scale stays`() {
        show(files(1800))
        grab()
        moveTo(300f)
        move(inwards = 54f)
        val before = seen("label").associate { it.text to it.middle }
        move(down = 60f, inwards = 10f)
        val after = seen("label").associate { it.text to it.middle }
        assertTrue(before.keys.intersect(after.keys).size >= 3)
        for (label in before.keys.intersect(after.keys)) assertEquals(before[label]!!, after[label]!!, 0.5f)
    }

    /** Whether plate and labels are already in their places two frames after the scale changed. */
    private fun changesAtOnce(): Boolean {
        show(files(1800))
        grab()
        moveTo(300f)
        fun places() = (seen("label") + plate).map { listOf(it.text, it.left, it.top) }
        compose.mainClock.autoAdvance = false
        x -= 54
        touch { moveTo(it) }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val before = places()
        assertEquals(1, scale)
        compose.mainClock.advanceTimeBy(2000)
        return before == places()
    }

    @Test fun `with animations off plate and labels change at once`() {
        slowness = 0f
        assertTrue(changesAtOnce())
    }

    @Test fun `with animations on plate and labels take a moment`() = assertFalse(changesAtOnce())

    @Test fun `each change of the scale comes with a light vibration`() {
        show(files(1000))
        fun views(view: View): List<View> = listOf(view) + ((view as? ViewGroup)?.let { group -> (0 until group.childCount).flatMap { views(group.getChildAt(it)) } } ?: emptyList())
        fun felt() = views(compose.activity.window.decorView).map { shadowOf(it).lastHapticFeedbackPerformed() }.filter { it != -1 }
        grab()
        move(inwards = 40f)
        assertEquals(emptyList<Int>(), felt())
        move(inwards = 14f)
        assertEquals(1, felt().size)
    }

    private val hints get() = seen("hint").map { it.text }

    @Test fun `the hint leads from one scale to the next and goes at the large one`() {
        hint = true
        show(files(1000))
        scroll()
        compose.mainClock.autoAdvance = false
        grab()
        compose.mainClock.advanceTimeBy(200)
        assertEquals(1, seen("plate").size)
        assertEquals(emptyList<String>(), hints)
        compose.mainClock.autoAdvance = true
        pause(500)
        assertEquals(listOf("Pull inwards for bigger steps"), hints)
        fun free() = seen("hint").single().let { it.bottom <= plate.top || it.top >= plate.bottom }
        assertTrue(free())
        assertEquals(listOf(false), held)
        move(inwards = 54f)
        assertEquals(listOf("Pull further for even bigger steps"), hints)
        assertTrue(free())
        assertEquals(listOf(false), held)
        move(inwards = 46f)
        pause(500)
        assertEquals(emptyList<String>(), hints)
        assertEquals(listOf(false, true), held)
        move(inwards = -100f)
        pause(500)
        assertEquals(emptyList<String>(), hints)
        assertEquals(listOf(false, true), held)
    }

    @Test fun `the third hint stays to its end, then none shows`() {
        hint = true
        show(files(1000))
        grab()
        hint = false // as this was the third time
        pause(500)
        assertEquals(1, hints.size)
        letGo()
        pause(500)
        grab()
        pause(500)
        assertEquals(emptyList<String>(), hints)
        assertEquals(listOf(false), held)
    }

    @Test fun `a screen reader finds nothing of it`() {
        hint = true
        show(files(1000))
        fun words() = compose.onAllNodes(SemanticsMatcher("says something") { it.config.contains(SemanticsProperties.Text) || it.config.contains(SemanticsProperties.ContentDescription) })
            .fetchSemanticsNodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { text -> text.text } + it.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() }
        scroll()
        assertTrue(seen("date").isNotEmpty())
        grab()
        pause(500)
        move(inwards = 54f) // the rows say days themselves
        assertTrue(seen("hint").isNotEmpty() && seen("label").isNotEmpty())
        val said = words()
        for (part in listOf("Pull", "Dec 2026")) assertTrue("$said", said.none { it.startsWith(part) })
        assertEquals(emptyList<String>(), said.filter { it in labels })
    }

    // Strip

    /** While a strip runs or lands: what its rows are, as indexes in the list with its headers, and where their tops are, in dp. */
    private val strip get() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(STRIP_ROWS)).fetchSemanticsNodes().singleOrNull()
        ?.let { it.config[STRIP_ROWS]() }.orEmpty().map { (index, y) -> index to y / compose.density.density }
    private fun gaps() = strip.zipWithNext().count { (a, b) -> b.first != a.first + 1 }
    private fun frames(count: Int) = repeat(count) { compose.mainClock.advanceTimeByFrame(); compose.waitForIdle() }
    /** So many steps of a frame each. The clock then stands still. */
    private fun fly(height: Float, steps: Int, each: () -> Unit = {}) {
        compose.mainClock.autoAdvance = false
        val way = (height - y) / steps
        repeat(steps) { y += way; touch { moveTo(it) }; frames(1); each() }
    }
    private fun screen(): Bitmap {
        val view = compose.activity.window.decorView
        return createBitmap(view.width, view.height).also { view.draw(Canvas(it)) }
    }
    /** The large scale, with the finger near the top. */
    private fun ready(count: Int = 5000) {
        show(files(count, days = 0.2f))
        grab()
        move(inwards = 100f)
    }

    @Test fun `quickly at the large scale a strip runs past, each row older than the one above`() {
        ready()
        assertEquals(emptyList<Any>(), strip)
        var gaps = 0
        var frames = 0
        fly(700f, steps = 60) {
            if (strip.isNotEmpty()) frames++
            assertTrue("$strip", strip.zipWithNext().all { (a, b) -> b.first > a.first && b.second > a.second })
            gaps += gaps()
        }
        assertTrue("$frames", frames > 50)
        assertTrue("$gaps", gaps > 50)
    }

    @Test fun `when the finger stops the list soon stands where the plate says`() {
        ready()
        fly(400f, steps = 30)
        val month = month
        assertTrue(gaps() > 0)
        pause(250)
        assertEquals(0, gaps())
        pause(400)
        assertEquals(emptyList<Any>(), strip)
        assertEquals(month, this.month)
        // As if the list had been led there slowly.
        val rows = visible()
        compose.mainClock.autoAdvance = true
        move(down = 40f)
        move(down = -40f)
        pause(600)
        assertEquals(rows, visible())
    }

    @Test fun `no row lies over another one, also when the finger turns round at once`() {
        ready()
        val area = list().getUnclippedBoundsInRoot().run { top.value.toInt()..bottom.value.toInt() }
        var clean: List<Int>? = null
        /** All rows begin alike, with "Video". The first frame shows how: there the list still draws them all. */
        fun check() {
            val screen = screen()
            for ((row, next) in strip.zipWithNext()) if (next.second - row.second > 45 && row.second > 40 && area.first + next.second < area.last) {
                val begin = List(28 * 40) { screen[72 + it % 28, area.first + row.second.toInt() + 8 + it / 28] }
                if (clean == null) clean = begin
                assertTrue("$row of $strip", begin.zip(clean).count { (a, b) -> abs((a and 255) - (b and 255)) > 3 } == 0)
            }
        }
        for (steps in listOf(3, 6, 9)) {
            fly(y + 20 * steps, steps, ::check)
            fly(y - 15 * steps, steps, ::check)
            assertTrue(strip.isNotEmpty())
            repeat(20) { frames(1); check() }
            pause(500)
            assertEquals(emptyList<Any>(), strip)
        }
        assertTrue(clean!!.distinct().size > 5)
    }

    @Test fun `let go in full flight the list ends where the finger was`() {
        ready()
        fly(400f, steps = 30)
        val month = month
        letGo()
        compose.mainClock.autoAdvance = true
        pause(600)
        assertEquals(emptyList<Any>(), strip)
        val (name, year) = seen("date").single().text.split(" ") // in full, unlike on the plate
        assertEquals(month, "${name.take(3)} $year")
    }

    @Test fun `the rows run the other way when the finger turns round`() {
        ready()
        fly(600f, steps = 40)
        val before = strip.first().first
        fly(200f, steps = 40)
        assertTrue(strip.first().first < before)
        assertTrue("$strip", strip.zipWithNext().all { (a, b) -> b.first > a.first })
        val month = month
        pause(600)
        assertEquals(emptyList<Any>(), strip)
        assertEquals(month, this.month)
    }

    @Test fun `a strip leads to both ends`() {
        ready()
        fly(2000f, steps = 60)
        pause(600)
        val last = text("Video 5000,").getUnclippedBoundsInRoot().bottom.value
        assertTrue("$last", last in list().getUnclippedBoundsInRoot().bottom.value.let { it - 140..it - 80 }) // just above the buttons
        fly(-500f, steps = 60)
        pause(600)
        assertEquals(1, numbers().min())
        assertTrue(top("Video 1,") > top("Today"))
    }

    @Test fun `the list takes over from the strip unseen, also with running downloads and other headers`() {
        running = listOf(share("One"), share("Two"))
        for ((to, direction) in listOf(500f to LayoutDirection.Ltr, 40f to LayoutDirection.Rtl)) {
            this.direction = direction
            if (downloads.isEmpty()) ready() else { compose.waitForIdle(); grab(); move(inwards = 100f); moveTo(500f); pause(600) }
            fly(to, steps = 30)
            pause(100)
            var last = screen()
            var looked = 0
            while (strip.isNotEmpty()) { last = screen(); frames(1); looked++ }
            assertTrue(looked in 1..60)
            val now = screen()
            var other = 0
            for (x in 0 until now.width step 3) for (y in 0 until now.height) if (listOf(16, 8, 0).any { abs((last[x, y] shr it and 255) - (now[x, y] shr it and 255)) > 3 }) other++
            assertEquals(0, other)
            compose.mainClock.autoAdvance = true
            letGo()
            pause(3000)
        }
    }

    @Test fun `no strip at the small scale, nor when a finger scrolls the list, nor for a slow one`() {
        show(files(5000, days = 0.2f))
        grab()
        fly(700f, steps = 10) { assertEquals(emptyList<Any>(), strip) }
        compose.mainClock.autoAdvance = true
        letGo()
        pause(3000)
        compose.mainClock.autoAdvance = false
        list().performTouchInput { down(center) }
        repeat(30) { list().performTouchInput { moveBy(Offset(0f, -300f)) }; frames(1); assertEquals(emptyList<Any>(), strip) }
        list().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        pause(3000)
        grab()
        move(inwards = 100f)
        fly(y + 4, steps = 60) { assertEquals(emptyList<Any>(), strip) }
    }

    @Test fun `with animations off no strip runs`() {
        slowness = 0f
        ready()
        val before = visible()
        fly(600f, steps = 10) { assertEquals(emptyList<Any>(), strip) }
        assertFalse(before == visible())
    }

    @Test fun `a download that ends in full flight ends the strip, and the list goes on from its place`() {
        ready()
        fly(400f, steps = 30)
        val month = month
        downloads = listOf(file("New", 0f)) + downloads
        frames(2)
        assertEquals(emptyList<Any>(), strip)
        assertEquals(month, this.month)
        fly(700f, steps = 30)
        assertTrue(gaps() > 0)
        val end = this.month
        pause(600)
        assertEquals(end, this.month)
        assertFalse(end == month)
    }

    @Test fun `grabbed again in full flight it goes on`() {
        ready()
        fly(500f, steps = 30)
        letGo()
        val index = strip.first().first
        grab()
        assertTrue(strip.isNotEmpty() && abs(strip.first().first - index) < 1000)
        val month = month
        pause(600)
        assertEquals(emptyList<Any>(), strip)
        assertEquals(month, this.month)
    }

    // Pictures

    private val asked = CopyOnWriteArrayList<Int>()
    /** Has a blue picture for each number. */
    private val server = ServerSocket(0).also { socket ->
        thread(isDaemon = true) {
            while (true) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    runCatching {
                        client.use {
                            val lines = it.getInputStream().bufferedReader()
                            asked += lines.readLine().split(' ')[1].drop(1).toInt()
                            generateSequence { lines.readLine() }.takeWhile { line -> line.isNotEmpty() }.count()
                            val picture = ByteArrayOutputStream().also { out -> createBitmap(1, 1).apply { eraseColor(Color.BLUE) }.compress(Bitmap.CompressFormat.PNG, 100, out) }.toByteArray()
                            it.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: ${picture.size}\r\nConnection: close\r\n\r\n".toByteArray() + picture)
                        }
                    }
                }
            }
        }
    }

    @After fun close() = server.close()

    /** 5,000 files, and no more waiting once the first pictures are there. */
    private fun showPictures() {
        show(files(5000, days = 0.2f).mapIndexed { i, file -> file.copy(thumbnail = "http://127.0.0.1:${server.localPort}/${i + 1}") })
        awaitPictures()
    }
    private fun numbers() = visible().keys.map { it.filter(Char::isDigit).toInt() }
    private fun awaitPictures() {
        compose.waitUntil(5000) { asked.containsAll(numbers()) && blue(numbers()[2]) }
        compose.waitForIdle()
    }
    /** Whether the picture of a row shows. */
    private fun blue(number: Int): Boolean {
        val row = text("Video $number,").getUnclippedBoundsInRoot()
        return blue(row.top.value, row.bottom.value)
    }
    private fun blue(top: Float, bottom: Float) = screen()[36, ((top + bottom) / 2).toInt()] == Color.BLUE

    @Test fun `pictures that fly past are not loaded, and those at the end are`() {
        showPictures()
        grab()
        move(inwards = 100f)
        fly(790f, steps = 60)
        text("Video 5000,").assertExists()
        compose.mainClock.autoAdvance = true
        awaitPictures()
        assertEquals(emptyList<Int>(), asked.filter { it in 40..4960 })
    }

    @Test fun `pictures that are in memory show while the list flies past`() {
        showPictures()
        grab()
        move(inwards = 100f)
        val begin = y
        fly(790f, steps = 60)
        fly(begin, steps = 60)
        frames(12) // so that the strip has the first rows, but does not end yet
        val tops = strip.toMap()
        val (top, bottom) = listOf(3, 4).map { list().getUnclippedBoundsInRoot().top.value + tops.getValue(it) } // the first is the header
        assertTrue(blue(top, bottom))
        assertEquals(asked.distinct(), asked)
    }

    @Test fun `pictures load as soon as the finger on the handle slows down`() {
        showPictures()
        grab()
        move(inwards = 100f)
        fly(400f, steps = 30)
        fly(401f, steps = 20) // slower than the strip, which lands
        compose.waitUntil(5000) { asked.count { it in 40..4960 } > 10 }
    }

    @Test fun `pictures load while a finger scrolls the list`() {
        showPictures()
        compose.mainClock.autoAdvance = false
        list().performTouchInput { down(center) }
        repeat(60) { list().performTouchInput { moveBy(Offset(0f, -50f)) }; compose.mainClock.advanceTimeByFrame() }
        val top = numbers().min()
        assertTrue("$top", top > 40)
        compose.waitUntil(5000) { asked.containsAll((1..top).toList()) }
    }
}
