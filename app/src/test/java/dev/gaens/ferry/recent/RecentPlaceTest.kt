package dev.gaens.ferry.recent

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The spot that "Groups" and "Files" have in common. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w360dp-h800dp")
class RecentPlaceTest {
    @get:Rule val compose = createComposeRule()
    private val tester by lazy { StateRestorationTester(compose) }

    private var time = 1_800_000_000_000L
    /** Each older than the one before. */
    private fun file(title: String, job: Int, failed: Boolean = false) = Download(
        title, title, "soundcloud.com", null, Choice(MediaType.AUDIO, Quality.Best, Format.MP3), ShareAction.SAVE, time--, if (failed) null else "content://$title", "audio/mpeg", job, "Set $job",
        failed = if (failed) Failed(Reason.NO_ANSWER) else null,
    )
    private fun set(job: Int, count: Int) = (1..count).map { file("Song $job-$it", job) }

    // The row that belongs to another

    private val songs = (1..9).map { file("Song $it", 7) }
    private val half = listOf(file("Lost 1", 8, failed = true), file("Lost 2", 8, failed = true), file("Kept", 8))
    private val lost = listOf(file("Gone 1", 9, failed = true), file("Gone 2", 9, failed = true))
    private val files = rows(songs + half + lost, emptyList(), together = true)
    private val groups = rows(null, (songs + half + lost).groups())
    private fun toFiles(key: String) = counterpart(key, groups, files)
    private fun toGroups(key: String) = counterpart(key, files, groups)

    @Test fun `a group leads to its first file`() = assertEquals(songs[0].key, toFiles("7"))

    @Test fun `each file leads to its group`() {
        for (song in songs) assertEquals("7", toGroups(song.key))
        assertEquals("8", toGroups(half[2].key))
    }

    @Test fun `the failures of a share, which are one row, lead to its group and back`() {
        for (job in listOf("8", "9")) {
            assertEquals("together $job", toFiles(job))
            assertEquals(job, toGroups("together $job"))
        }
    }

    @Test fun `a header and a running share lead to the same one`() {
        for (key in listOf("day 20816", "month 2026 2", "running", "running 7")) {
            assertEquals(key, toFiles(key))
            assertEquals(key, toGroups(key))
        }
    }

    // The switch

    private var downloads by mutableStateOf<List<Download>?>(null)
    private var running by mutableStateOf(emptyList<RunningShare>())
    private var grouped by mutableStateOf(true)
    private val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).parse("2026-12-27 12:00")!!.time
    private val days = 24 * 60 * 60 * 1000L

    private fun show(files: List<Download>) {
        downloads = files
        tester.setContent {
            FerryTheme {
                Tabs(
                    recent = { RecentScreen(downloads, grouped, { grouped = it }, {}, {}, { _, _ -> }, clock = { now }, running = running) },
                    settings = { Text("the settings") },
                )
            }
        }
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun top(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top
    /** Scrolls so that the row [index] begins so far above the top of the list. */
    private fun scroll(index: Int, above: Dp = 0.dp) {
        list().performScrollToIndex(index)
        list().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, with(compose.density) { above.toPx() }) }
        compose.waitForIdle()
    }
    /** What there is on the screen, and where. */
    private fun view() = compose.onAllNodes(hasAnyAncestor(hasScrollToIndexAction()) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.Text].first().text to it.positionInRoot.y }.toSet()

    /** Forty shares of nine songs, all below one header. */
    private fun long(): List<Download> {
        time = now - 60 * days
        return (1..40).flatMap { set(it, 9) }
    }

    @Test fun `from a share to its first file, and from its fourth to the share, at the same height`() {
        show(long())
        scroll(21, 20.dp) // behind the header it shows in part
        val place = top("Set 21")
        click("Files")
        assertEquals(place, top("Song 21-1"))
        scroll(1 + 24 * 9 + 3, 10.dp)
        val fourth = top("Song 25-4")
        click("Groups")
        assertEquals(fourth, top("Set 25"))
        compose.onNodeWithText("Set 24").assertIsNotDisplayed()
    }

    @Test fun `a row that is wholly behind the header does not count`() {
        show(long())
        val header = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).getUnclippedBoundsInRoot().run { bottom - top }
        val row = top("Set 2") - top("Set 1")
        scroll(21, row - header) // to the pixel
        val place = top("Set 22")
        click("Files")
        assertEquals(place, top("Song 22-1"))
    }

    @Test fun `there and back without scrolling leads to exactly the same place`() {
        show(long())
        for ((mode, other) in listOf("Files" to "Groups", "Groups" to "Files")) {
            click(mode)
            scroll(if (mode == "Files") 200 else 25, 13.dp)
            val before = view()
            repeat(3) {
                click(other)
                assertNotEquals(before, view())
                click(mode)
                assertEquals(before, view())
            }
        }
    }

    @Test fun `also with a turned screen and the settings in between`() {
        show(long())
        click("Files")
        scroll(1 + 24 * 9 + 3)
        val before = view()
        click("Groups")
        tester.emulateSavedInstanceStateRestore()
        click("Settings")
        click("Recent")
        click("Files")
        assertEquals(before, view())
    }

    @Test fun `after scrolling it leads to what shows now`() {
        show(long())
        click("Files")
        scroll(1 + 24 * 9 + 3)
        click("Groups")
        scroll(8)
        val place = top("Set 8")
        click("Files")
        assertEquals(place, top("Song 8-1"))
        compose.onNodeWithText("Song 25-4").assertDoesNotExist()
    }

    @Test fun `a list at its top leads to the top`() {
        show(long())
        for ((mode, other) in listOf("Files" to "Groups", "Groups" to "Files")) {
            click(mode)
            scroll(30)
            click(other)
            scroll(0)
            click(mode)
            list().assert(SemanticsMatcher("is at its top") { it.config[SemanticsProperties.VerticalScrollAxisRange].value() == 0f })
        }
    }

    @Test fun `near the end the row is on the screen, and back leads to the same place`() {
        show(long())
        click("Files")
        scroll(1 + 39 * 9 + 1) // the second of the last nine, as far as it goes
        list().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        compose.waitForIdle()
        val before = view()
        click("Groups")
        compose.onNodeWithText("Set 40").assertIsDisplayed()
        click("Files")
        assertEquals(before, view())
    }

    @Test fun `groups that all fit on the screen lead back too`() {
        show((1..3).flatMap { set(it, 9) })
        click("Files")
        scroll(1 + 9 + 3)
        val before = view()
        click("Groups")
        compose.onNodeWithText("Set 1").assertIsDisplayed()
        click("Files")
        assertEquals(before, view())
    }

    @Test fun `a header at the top leads to the same one`() {
        time = now
        val new = (1..20).flatMap { set(it, 2) }
        time = now - 60 * days
        show(new + (21..60).flatMap { set(it, 2) })
        scroll(21)
        val place = top("October 2026")
        click("Files")
        assertEquals(place, top("October 2026"))
        compose.onNodeWithText("Song 21-1").assertIsDisplayed()
    }

    @Test fun `a header that only the files have leads to the share of the row below it`() {
        time = now - 60 * days
        val old = set(1, 9)
        val others = (2..40).flatMap { set(it, 9).map { file -> file.copy(used = file.used - 60 * days) } }
        show(listOf(old[0].copy(used = now)) + old.drop(1) + others) // one of the songs was sent again today, so its share stands there
        click("Files")
        scroll(2)
        compose.onNodeWithText("October 2026").assertIsDisplayed()
        val before = view()
        click("Groups")
        compose.onNodeWithText("Set 1").assertIsDisplayed()
        click("Files")
        assertEquals(before, view())
    }

    @Test fun `a running share leads to the same one`() {
        running = (1..12).map { RunningShare(UUID.randomUUID(), ShareAction.SAVE, "soundcloud.com", "Running $it") }
        show(long())
        scroll(5, 7.dp)
        val place = top("Running 6")
        for (mode in listOf("Files", "Groups")) {
            click(mode)
            assertEquals(place, top("Running 6"))
        }
    }

    @Test fun `a share that comes in meanwhile does not move the spot`() {
        val files = long()
        show(files)
        click("Files")
        scroll(1 + 24 * 9 + 3, 5.dp)
        val place = top("Song 25-4")
        click("Groups")
        assertEquals(place, top("Set 25"))
        time = files[0].used + 100
        downloads = set(50, 9) + files
        compose.waitForIdle()
        click("Files")
        assertEquals(place, top("Song 25-4"))
    }

    @Test fun `a list that is still read keeps its place`() {
        show(long())
        click("Files")
        scroll(100)
        val before = view()
        val files = downloads
        downloads = null
        tester.emulateSavedInstanceStateRestore()
        click("Groups")
        click("Files")
        downloads = files
        compose.waitForIdle()
        assertEquals(before, view())
    }
}
