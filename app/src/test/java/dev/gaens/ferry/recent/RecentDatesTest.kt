package dev.gaens.ferry.recent

import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The dates in the list of recent downloads, on Sunday, 27 December 2026. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w360dp-h800dp")
class RecentDatesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val zone = TimeZone.getDefault()

    @Before fun prague() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Prague"))
        hours("24")
    }

    @After fun back() = TimeZone.setDefault(zone)

    private fun hours(of: String) { Settings.System.putString(compose.activity.contentResolver, Settings.System.TIME_12_24, of) }
    private fun at(time: String) = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).parse(time)!!.time

    private var jobs = 0
    private fun file(title: String, used: String, job: Int = ++jobs, post: String? = null, first: String? = null) = Download(
        title, title, "reddit.com", null, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4), ShareAction.SEND, at(used), "$title.mp4", "video/mp4", job, post, first = first?.let(::at),
    )
    private fun files(count: Int, name: String, day: String) = (1..count).map { file("$name $it,", "$day 10:00") }
    private fun post(used: String, title: String? = "A post", first: String? = null) = listOf("One", "Two", "Three").map { file(it, used, job = 99, post = title, first = first) }

    private var downloads by mutableStateOf(emptyList<Download>())
    private var grouped by mutableStateOf(true)
    private var now = "2026-12-27 12:00"

    private fun show(vararg files: List<Download>) {
        downloads = files.toList().flatten()
        compose.setContent {
            val scope = rememberCoroutineScope()
            FerryTheme {
                RecentScreen(
                    downloads, grouped, { grouped = it }, {}, {},
                    onRemove = { files, undone ->
                        val before = downloads
                        downloads = downloads - files.toSet()
                        scope.launch { if (undone()) downloads = before }
                    },
                    clock = { at(now) },
                )
            }
        }
    }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)
    private fun inside(text: String) = compose.onNodeWithText(text, substring = true, useUnmergedTree = true)
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun top(text: String) = text(text).getUnclippedBoundsInRoot().top
    private fun scroll(by: Dp) = list().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, with(compose.density) { by.toPx() }) }
    private val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
    /** Their texts from top to bottom, without the comma that only some versions of the language data have. */
    private fun headers() = compose.onAllNodes(heading).fetchSemanticsNodes().sortedBy { it.positionInRoot.y }.map { it.config[SemanticsProperties.Text].single().text.replace(",", "") }

    @Test fun `both lists have a header for each day of the week and each month before`() {
        show(files(1, "New", "2026-12-27"), files(2, "Friday's", "2026-12-25"), files(1, "Older", "2026-12-14"), files(1, "Oldest", "2026-11-28"))
        for (mode in listOf("Groups", "Files")) {
            text(mode).performClick()
            assertEquals(listOf("Today", "Friday 25 December", "December 2026", "November 2026"), headers())
            val order = listOf("Today", "New 1,", "25 December", "Friday's 1,", "Friday's 2,", "December 2026", "Older 1,", "November 2026", "Oldest 1,").map { compose.onAllNodesWithText(it, substring = true)[0].getUnclippedBoundsInRoot().top }
            assertEquals(order.sorted(), order)
        }
    }

    @Test fun `what is sent again moves below today`() {
        show(files(1, "Friday's", "2026-12-25"), files(1, "Oldest", "2026-11-28"))
        downloads = listOf(downloads[1].copy(used = at(now)), downloads[0])
        compose.waitForIdle()
        assertEquals(listOf("Today", "Friday 25 December"), headers())
        assertTrue(top("Today") < top("Oldest 1,") && top("Oldest 1,") < top("25 December"))
    }

    @Test fun `at midnight today becomes yesterday while the list is open`() {
        show(files(30, "Video", "2026-12-27"))
        list().performScrollToIndex(12)
        val before = top("Video 14,")
        now = "2026-12-28 00:00"
        compose.activity.sendBroadcast(Intent(Intent.ACTION_DATE_CHANGED))
        compose.waitForIdle()
        assertEquals(listOf("Yesterday"), headers())
        assertEquals(before, top("Video 14,"))
    }

    @Test fun `the headers are right again after a night in the background`() {
        show(files(1, "Video", "2026-12-27"))
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        now = "2026-12-28 08:00"
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        assertEquals(listOf("Yesterday"), headers())
    }

    @Test fun `a header goes with its last row and comes back with it`() {
        show(files(1, "New", "2026-12-27"), files(2, "Oldest", "2026-11-28"))
        text("New 1,").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("Remove").performClick()
        assertEquals(listOf("November 2026"), headers())
        compose.onNodeWithText("Undo").performClick()
        assertEquals(listOf("Today", "November 2026"), headers())
    }

    @Test fun `a header glides to its new place like a row`() {
        show(files(2, "New", "2026-12-27"), files(2, "Oldest", "2026-11-28"))
        val before = top("November 2026")
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { downloads = downloads.drop(1) }
        repeat(8) { compose.mainClock.advanceTimeByFrame(); compose.waitForIdle() } // each frame is laid out only then
        val between = top("November 2026")
        val row = top("Oldest 1,")
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val after = top("November 2026")
        assertTrue("$before $between $after", between < before && between > after)
        assertEquals((top("Oldest 1,") - after).value, (row - between).value, 1f)
    }

    @Test fun `the header of a month stays at the top all through its rows`() {
        show(files(40, "Video", "2026-11-28"), files(20, "Older", "2026-10-01"))
        val start = top("November 2026")
        for (row in listOf(1, 7, 20, 38)) {
            list().performScrollToIndex(row)
            scroll(20.dp)
            assertEquals(start, top("November 2026"))
        }
    }

    @Test fun `the next header pushes the current one away`() {
        show(files(3, "New", "2026-12-27"), files(40, "Oldest", "2026-11-28"))
        val start = top("Today")
        val height = compose.onNodeWithText("Today").getUnclippedBoundsInRoot().run { bottom - top }
        scroll(top("November 2026") - start - height / 2)
        val next = compose.onNodeWithText("November 2026").getUnclippedBoundsInRoot()
        val today = compose.onNodeWithText("Today").getUnclippedBoundsInRoot()
        assertEquals((start + height / 2).value, next.top.value, 1f)
        assertEquals(next.top.value, today.bottom.value, 1f)
        scroll(height)
        assertEquals(start, top("November 2026"))
        compose.onNodeWithText("Today").assertDoesNotExist()
    }

    @Test fun `a header is a heading and nothing to select`() {
        show(files(2, "New", "2026-12-27"))
        compose.onNodeWithText("Today").assertHasNoClickAction().performTouchInput { longClick() }
        text("selected").assertDoesNotExist()
        text("New 1,").performTouchInput { longClick() }
        compose.onNodeWithText("Today").assertHasNoClickAction().assert(!SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
    }

    @Test fun `back from a share's page, which has no headers, leads to the same place`() {
        show(files(5, "New", "2026-12-27"), files(20, "Older", "2026-11-28"), post("2026-11-03 10:00"), files(20, "Oldest", "2026-10-28"))
        list().performScrollToIndex(24)
        val places = listOf("November 2026", "A post", "October 2026", "Oldest 1,").map { it to top(it) }
        text("A post").performClick()
        assertEquals(emptyList<String>(), headers())
        Espresso.pressBack()
        for ((text, place) in places) assertEquals(text, place, top(text))
    }

    @Test fun `a row says its time below a day, and only its date below a month`() {
        show(listOf(file("New", "2026-12-27 14:32"), file("Old", "2026-11-14 18:05")))
        text("New").assertTextEquals("New", "14:32", "reddit.com · Sent · Video · 720p · MP4")
        text("Old").assertTextEquals("Old", "14 Nov", "reddit.com · Sent · Video · 720p · MP4")
    }

    @Test fun `a group has the time of its file used last`() {
        show(post("2026-12-27 09:00").mapIndexed { i, file -> if (i == 1) file.copy(used = at("2026-12-27 11:15")) else file })
        text("11:15").assertExists()
        text("09:00").assertDoesNotExist()
    }

    @Config(qualifiers = "en-rUS-w360dp-h800dp")
    @Test fun `the time follows the phone's clock of 12 hours`() {
        hours("12")
        show(listOf(file("New", "2026-12-27 14:32")))
        text("2:32").assertExists()
        text("PM").assertExists()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `with times rows are equally high, nine and three headers to a screen`() {
        show(listOf(file("New", "2026-12-27 14:32"), file("Old", "2026-11-14 18:05"), file("A very long title ".repeat(7), "2026-11-13 18:06")), post("2026-10-03 10:00"))
        fun height(text: String) = text(text).getUnclippedBoundsInRoot().run { bottom - top }
        for (title in listOf("Old", "A very long title", "A post")) assertEquals(height("New"), height(title))
        // Less the status bar (24), the top bar (64), the tabs (80) and the gesture bar (24).
        val taken = height("New") * 9 + height("November 2026") * 3
        assertTrue("$taken", taken <= (800 - 192).dp)
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `a long title leaves room for the time`() {
        show(listOf(file("Old", "2026-11-13 18:06")))
        val before = inside("13 Nov").getUnclippedBoundsInRoot()
        downloads = listOf(file("A very long title ".repeat(7), "2026-11-13 18:06"))
        compose.waitForIdle()
        assertEquals(before, inside("13 Nov").getUnclippedBoundsInRoot())
        assertTrue(inside("A very long title").getUnclippedBoundsInRoot().right < before.left)
        assertTrue(before.right <= compose.onNodeWithContentDescription("Send").getUnclippedBoundsInRoot().left)
        val title = mutableListOf<TextLayoutResult>()
        inside("A very long title").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(title) }
        assertTrue(title.single().isLineEllipsized(0))
    }

    @Test fun `without the button the time keeps away from the edge`() {
        show(listOf(file("New", "2026-12-27 14:32"), file("Gone", "2026-12-27 13:31").copy(location = null)))
        for (time in listOf("14:32", "13:31")) assertEquals(308.dp, inside(time).getUnclippedBoundsInRoot().right)
        text("New").performTouchInput { longClick() }
        for (time in listOf("14:32", "13:31")) assertEquals(344.dp, inside(time).getUnclippedBoundsInRoot().right)
    }

    private fun Dp.near(other: Dp) = assertEquals(other.value, value, 0.5f)
    private fun halfway(text: String) = inside(text).getUnclippedBoundsInRoot().run { (top + bottom) / 2 }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `the time is level with the button, in the list and in the results of a search`() {
        show(listOf(file("Old", "2026-11-14 18:05")))
        for (search in listOf(false, true)) {
            if (search) {
                compose.onNodeWithContentDescription("Search").performClick()
                compose.onNode(hasSetTextAction()).performTextInput("Old")
                compose.waitForIdle()
            }
            val button = compose.onNodeWithContentDescription("Send").getUnclippedBoundsInRoot()
            halfway("14 Nov").near((button.top + button.bottom) / 2)
        }
    }

    @Test fun `below a month the date ends at the same place with and without a button`() {
        show(listOf(file("Sent", "2026-11-14 18:05"), file("Gone", "2026-11-14 18:04").copy(location = null)))
        val (sent, gone) = compose.onAllNodesWithText("14 Nov", useUnmergedTree = true).run { get(0).getUnclippedBoundsInRoot() to get(1).getUnclippedBoundsInRoot() }
        assertEquals(sent.right, gone.right)
        assertTrue(sent.top < gone.top)
    }

    @Test fun `a group's row says its number only on the picture, where a screen reader reads it`() {
        show(post("2026-12-27 09:00"))
        text("A post").assertTextEquals("A post", "09:00", "reddit.com · Sent")
        compose.onAllNodesWithContentDescription("3 items").assertCountEquals(1)
    }

    @Test fun `a screen reader hears the number of a group without a title once, as its title`() {
        show(post("2026-12-27 09:00", title = null))
        text("3 items").assertTextEquals("3 items", "09:00", "reddit.com · Sent")
        compose.onAllNodesWithContentDescription("3 items").assertCountEquals(0)
    }

    private fun TouchInjectionScope.longPressAndHold() { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); move() }
    private fun middle(text: String) = text(text).getUnclippedBoundsInRoot().run { (top + bottom) / 2 }
    private fun drag(from: String, to: String, lift: Boolean = true) {
        val way = middle(to) - middle(from)
        text(from).performTouchInput { longPressAndHold(); moveBy(Offset(0f, way.toPx())); if (lift) up() }
    }

    @Test fun `a drag passes over a header`() {
        show(files(3, "New", "2026-12-27"), files(3, "Friday's", "2026-12-25"))
        drag("New 3,", "Friday's 1,")
        compose.onNodeWithText("2 selected").assertExists()
        for (row in listOf("New 3,", "Friday's 1,")) text(row).assertIsOn()
        compose.onNodeWithContentDescription("Stop selecting").performClick()
        drag("Friday's 2,", "25 December")
        text("Friday's 1,").assertIsOn()
        text("New 2,").assertIsOff()
    }

    @Test fun `a drag passes over headers while the list scrolls by itself`() {
        show((21..26).reversed().flatMap { files(6, "Day $it row", "2026-12-$it") })
        text("Day 26 row 2,").performTouchInput { longPressAndHold(); moveBy(Offset(0f, 2000f)) }
        compose.waitForIdle() // the list stops at its end
        text("Day 21 row 6,").assertIsOn()
        compose.onNodeWithText("35 selected").assertExists()
        compose.onRoot().performTouchInput { moveTo(Offset(center.x, -10f)) }
        compose.waitForIdle()
        text("Day 26 row 1,").assertIsOn()
        compose.onNodeWithText("2 selected").assertExists()
        compose.onRoot().performTouchInput { up() }
    }

    @Test fun `a drag onto the header at the top does not select the row behind it`() {
        show(files(30, "Video", "2026-12-27"))
        list().performScrollToIndex(12)
        scroll(40.dp) // what is left of row 12 is behind the header
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        drag("Video 15,", "Today", lift = false)
        compose.mainClock.advanceTimeByFrame()
        text("Video 13,").assertIsOn()
        text("Video 12,").assertIsOff()
        compose.onRoot().performTouchInput { up() }
    }

    @Test fun `a share's page has its date once`() {
        show(post("2026-11-14 16:37", first = "2026-11-14 16:30"))
        text("A post").performClick()
        text("14 November 2026").assertExists()
        text("Saturday").assertExists()
        compose.onAllNodesWithText("16:37", substring = true).assertCountEquals(1)
        compose.onAllNodesWithText("14 Nov", substring = true).assertCountEquals(1)
        text("First downloaded").assertDoesNotExist()
        text("One").assertTextEquals("One", "reddit.com · Sent · Video · 720p · MP4")
    }

    @Test fun `a share that was sent again on another day has both dates`() {
        show(post("2026-11-14 16:37", first = "2026-11-03 10:00"))
        text("A post").performClick()
        text("14 November 2026").assertExists()
        text("First downloaded on 3 November 2026").assertExists()
        assertTrue(top("First downloaded") < top("One"))
    }

    @Test fun `without a known first time there is only the date of the last use`() {
        show(post("2026-11-14 16:37", first = "2026-11-03 10:00").mapIndexed { i, file -> if (i == 0) file.copy(first = null) else file })
        text("A post").performClick()
        text("14 November 2026").assertExists()
        text("First downloaded").assertDoesNotExist()
    }
}
