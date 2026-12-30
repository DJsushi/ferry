package dev.gaens.ferry.recent

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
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
import dev.gaens.ferry.ui.theme.FerryTheme
import java.util.UUID
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Failed downloads in the list, on the page of their share and in the search. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h1200dp")
class FailedScreenTest {
    @get:Rule val compose = createComposeRule()

    private val mp4 = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val now = System.currentTimeMillis()

    /** Item [n] of the share [job]. */
    private fun file(n: Int, job: Int = 1, post: String? = "A set", action: ShareAction = ShareAction.SAVE) = Download(
        "$job-$n", "Song $n of $job", "youtube.com", null, mp4, action, now - job * 1000 - n, "content://$job/$n", "video/mp4", job, post, n, link = "https://youtu.be/$job-$n", shared = "https://share/$job",
    )
    private fun Download.failed(reason: Reason = Reason.NO_ANSWER, retry: UUID? = null) = copy(location = null, failed = Failed(reason, retry))
    private fun Download.gone() = copy(location = null)
    /** A share of 50 songs of which these failed. */
    private fun set(vararg failed: Int) = (1..50).map { if (it in failed) file(it).failed() else file(it) }

    private var downloads by mutableStateOf<List<Download>?>(null)
    private var running by mutableStateOf(emptyList<RunningShare>())
    private var grouped by mutableStateOf(true)
    private val events = mutableListOf<String>()

    private fun show(files: List<Download>) {
        downloads = files.sortedByDescending { it.used }
        compose.setContent {
            val scope = rememberCoroutineScope()
            FerryTheme {
                RecentScreen(
                    downloads, grouped, { grouped = it }, { events += "open ${it.item}" }, { files -> events += "send ${files.size}" },
                    onRemove = { files, undone ->
                        events += "remove ${files.size}"
                        val before = downloads
                        downloads = downloads!! - files.toSet()
                        scope.launch { if (undone()) downloads = before }
                    },
                    onAgain = { link, _ -> events += "again $link" }, running = running,
                    onRetry = { events += "retry ${it.joinToString { file -> file.item }}" }, onSignIn = { events += "sign in ${it.shared}" },
                    onCancelRetry = { events += "cancel ${it.joinToString { file -> file.item }}" },
                )
            }
        }
    }

    private fun row(title: String) = compose.onNodeWithText(title)
    private fun node(text: String) = compose.onNodeWithText(text)
    private fun gone(text: String) = compose.onNodeWithText(text, substring = true).assertDoesNotExist()
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun SemanticsNodeInteraction.top() = getUnclippedBoundsInRoot().top
    private fun SemanticsNodeInteraction.longPress() = performTouchInput { longClick() }

    // Single rows

    @Test fun `a video that failed says why, looks different without its colour, and offers another try`() {
        show(listOf(file(1, post = null).failed()))
        for (mode in listOf("Groups", "Files")) {
            node(mode).performClick()
            row("Song 1 of 1").assertTextContains("No answer in time", substring = true).assert(hasContentDescription("Not downloaded"))
            compose.onAllNodesWithContentDescription("Send").assertCountEquals(0)
            node("Retry").performClick()
        }
        assertEquals(listOf("retry 1-1", "retry 1-1"), events)
    }

    @Test fun `where no try helps there is only the reason, and a missing login offers to sign in`() {
        show(listOf(file(1, 1, null).failed(Reason.NO_MATCH), file(1, 2, null).failed(Reason.PAUSED).copy(shared = "https://www.instagram.com/p/x/")))
        row("Song 1 of 1").assertTextContains("No matching song found on YouTube Music")
        row("Song 1 of 2").assertTextContains("Instagram wants your attention", substring = true)
        gone("Retry")
        node("Sign in").performClick()
        assertEquals(listOf("sign in https://www.instagram.com/p/x/"), events)
    }

    @Test fun `a tap shows the whole reason`() {
        show(listOf(file(1, post = null).failed(Reason.NEEDS_SIGN_IN)))
        row("Song 1 of 1").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Ferry can't read this post without signing in").assertCountEquals(2) // in the row, and below in full
        assertEquals(emptyList<String>(), events)
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `a failed row shows its time and is as high as the others`() {
        show(listOf(file(1, 1, null), file(1, 2, null).failed(), file(1, 3, null).gone(), file(1, 4, null).failed(Reason.NO_MATCH), file(1, 5, null)))
        val heights = (1..5).map { row("Song 1 of $it").getUnclippedBoundsInRoot().run { bottom - top } }
        assertEquals(List(5) { 56.dp }, heights)
        row("Song 1 of 2").assertTextContains(ApplicationProvider.getApplicationContext<Application>().time(now - 2001, now))
    }

    // Groups

    @Test fun `one of fifty failed`() {
        show(set(7))
        row("A set").assertTextContains("1 failed · Video · 720p · MP4 · Saved").assert(hasContentDescription("49 items"))
        compose.onNodeWithTag("count", useUnmergedTree = true).assertExists()
        button("Send").performClick()
        assertEquals(listOf("send 49"), events)
    }

    @Test fun `failed and deleted`() {
        show(set(7).map { if (it.place in 1..2) it.gone() else it })
        row("A set").assertTextContains("1 failed · Video · 720p · MP4 · 2 missing")
        button("Send").performClick()
        assertEquals(listOf("send 47"), events)
    }

    @Test fun `nothing arrived`() {
        show((1..3).map { file(it).failed(if (it == 3) Reason.NO_MATCH else Reason.NO_NETWORK) })
        row("A set").assertTextContains("3 failed · Video · 720p · MP4")
        compose.onAllNodesWithTag("count", useUnmergedTree = true).assertCountEquals(0)
        node("Retry all").performClick()
        assertEquals(listOf("retry 1-1, 1-2"), events)
    }

    @Test fun `with everything else deleted a group offers another try, or to download it again`() {
        show(listOf(file(1).gone(), file(2).failed()))
        node("Retry").performClick()
        downloads = listOf(file(1).gone(), file(2).failed(Reason.NO_MATCH))
        button("Download again").performClick()
        assertEquals(listOf("retry 1-2", "again https://share/1"), events)
    }

    @Test fun `one file and one failed item open a page with both`() {
        show(listOf(file(1), file(2).failed()))
        row("A set").performClick()
        button("Back").assertExists()
        assertTrue(row("Song 2 of 1").top() < row("Song 1 of 1").top())
        gone("Retry all")
        row("Song 1 of 1").performClick()
        assertEquals(listOf("open 1-1"), events)
    }

    // The page

    @Test fun `failed items stand on top of the page in their order, below one button for all`() {
        show(set(7, 30))
        row("A set").performClick()
        val tops = listOf("2 not downloaded", "Song 7 of 1", "Song 30 of 1", "Song 1 of 1", "Song 2 of 1").map { node(it).top() }
        assertEquals(tops.sorted(), tops)
        node("Retry all").performClick()
        assertEquals(listOf("retry 1-7, 1-30"), events)
    }

    @Test fun `the button for all leaves out what no try would change`() {
        show((1..5).map { file(it).failed(if (it == 4) Reason.NO_MATCH else Reason.NO_ANSWER) } + file(6))
        row("A set").performClick()
        node("5 not downloaded").assertExists()
        node("Retry all").performClick()
        assertEquals(listOf("retry 1-1, 1-2, 1-3, 1-5"), events)
    }

    @Test fun `the page closes when everything on it was removed`() {
        show(listOf(file(1), file(2).failed()))
        row("A set").performClick()
        row("Song 2 of 1").longPress()
        row("Song 1 of 1").performClick()
        button("Remove").performClick()
        button("Back").assertDoesNotExist()
        assertEquals(listOf("remove 2"), events)
    }

    // Single files

    @Test fun `among single files the failures of a share are one row, which opens its page`() {
        grouped = false
        show((1..100).map { if (it <= 4) file(it) else file(it).failed() } + file(1, 2).failed())
        for (n in 1..4) node("Song $n of 1").assertExists()
        node("A set").assertTextContains("96 not downloaded · Video · 720p · MP4")
        row("Song 1 of 2").assertTextContains("No answer in time", substring = true)
        gone("Song 5 of 1")
        node("Retry all").performClick()
        assertEquals(96, events.single().split(", ").size)
        node("A set").performClick()
        button("Back").assertExists()
        node("96 not downloaded").assertExists()
    }

    // Selecting

    @Test fun `a group with a failed item sends its files only`() {
        show((1..10).map { if (it == 3) file(it).failed() else file(it) })
        row("A set").longPress()
        node("1 selected · 9 files").assertExists()
        button("Send 9").performClick()
        assertEquals(listOf("send 9"), events)
    }

    @Test fun `with only failed ones selected there is no send button, and removing them can be undone`() {
        show(listOf(file(1, 1, null).failed(), file(1, 2, null)))
        row("Song 1 of 1").longPress()
        button("Send 1").assertDoesNotExist()
        button("Remove").performClick()
        gone("Song 1 of 1")
        node("Undo").performClick()
        row("Song 1 of 1").assertTextContains("No answer in time", substring = true)
        node("Retry").assertExists()
    }

    @Test fun `failed rows are selected like files, also many at once`() {
        grouped = false
        show(listOf(file(1, 1, null), file(1, 2, null).failed(), file(1, 3, null)) + (1..3).map { file(it, 4).failed() })
        row("Song 1 of 1").longPress()
        row("Song 1 of 2").performClick()
        row("A set").performClick()
        node("3 selected · 1 files").assertExists()
        button("Remove").performClick()
        assertEquals(listOf("remove 5"), events)
    }

    @Test fun `a drag selects failed rows on its way, but none that is tried again`() {
        grouped = false
        show(listOf(file(1, 0, null), file(1, 1, null).failed(), file(1, 2, null).failed(retry = job), file(1, 3, null)))
        row("Song 1 of 0").performTouchInput { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); move() }
        val way = row("Song 1 of 3").top() - row("Song 1 of 0").top()
        row("Song 1 of 0").performTouchInput { repeat(6) { moveBy(Offset(0f, way.toPx() / 6)) }; up() }
        node("3 selected").assertExists()
        button("Remove").performClick()
        assertEquals(listOf("2-1"), downloads!!.map { it.item })
    }

    // While it is tried again

    private val job = UUID.randomUUID()
    private fun retry(vararg states: ItemState, waiting: Boolean = false) = RunningShare(
        job, ShareAction.SAVE, "youtube.com", "A set", percent = 40, retry = true, waiting = waiting,
        items = states.mapIndexed { i, it -> RunningItem("1-${i + 1}", "Song ${i + 1} of 1", state = it, percent = 40) },
    )

    @Test fun `a video that is tried again shows it in its row and not at the top, and cannot be selected`() {
        running = listOf(retry(ItemState.FETCHING))
        show(listOf(file(1, 0, null), file(1, 1, null).failed(retry = job)))
        gone("Retry")
        assertTrue(row("Song 1 of 0").top() < row("Song 1 of 1").top())
        row("Song 1 of 1").assertTextContains("Downloading").assert(hasContentDescription("40%"))
        compose.onAllNodesWithText("Song 1 of 1").assertCountEquals(1)
        row("Song 1 of 0").longPress()
        row("Song 1 of 1").assert(!isToggleable())
        node("1 selected").assertExists()
        Espresso.pressBack()
        button("Cancel Song 1 of 1").performClick()
        assertEquals(listOf("cancel 1-1"), events)
        running = listOf(retry(ItemState.FETCHING, waiting = true))
        row("Song 1 of 1").assertTextContains("Waiting for connection")
    }

    @Test fun `before its job is back after a restart the row still says so`() {
        show(listOf(file(1, 1, null).failed(retry = job)))
        row("Song 1 of 1").assertTextContains("Waiting")
        button("Cancel Song 1 of 1").performClick()
        assertEquals(listOf("cancel 1-1"), events)
    }

    @Test fun `on the page each item of a retry has its own progress, and the others keep their buttons`() {
        running = listOf(retry(ItemState.DONE, ItemState.FETCHING, ItemState.WAITING))
        show(listOf(file(1), file(2).failed(retry = job), file(3).failed(retry = job), file(4).failed(Reason.NO_NETWORK), file(5)))
        row("A set").assertTextContains("1 failed · 2 retrying · Video · 720p · MP4 · Saved")
        button("Send").assertExists()
        row("A set").performClick()
        row("Song 2 of 1").assertTextContains("Downloading")
        row("Song 3 of 1").assertTextContains("Waiting")
        node("Retry").performClick()
        button("Cancel Song 3 of 1").performClick()
        assertEquals(listOf("retry 1-4", "cancel 1-3"), events)
    }

    @Test fun `a share that is tried again as a whole is one running row in its place, which opens its page`() {
        running = listOf(retry(ItemState.FETCHING, ItemState.WAITING))
        show(listOf(file(1, 0, null)) + (1..2).map { file(it).failed(retry = job) })
        for (mode in listOf("Groups", "Files")) {
            node(mode).performClick()
            assertTrue(row("Song 1 of 0").top() < row("A set").top())
            row("A set").assertTextContains("1 of 2")
        }
        button("Cancel A set").performClick()
        assertEquals(listOf("cancel 1-1, 1-2"), events)
        row("A set").performClick()
        row("Song 2 of 1").assertTextContains("Waiting")
    }

    @Test fun `what is on its way stays when its group is removed`() {
        running = listOf(retry(ItemState.DONE, ItemState.FETCHING))
        show(listOf(file(1), file(2).failed(retry = job), file(3)))
        row("A set").longPress()
        button("Remove").performClick()
        assertEquals(listOf("remove 2"), events)
        assertEquals(listOf("1-2"), downloads!!.map { it.item })
    }

    // The search

    private fun appears(text: String) = compose.waitUntil(5000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun leaves(text: String) = compose.waitUntil(5000) { compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isEmpty() }

    @Test fun `one failed song is found alone, also among single files, and tried again alone`() {
        show((1..5).map { file(it).failed() } + file(6))
        for (mode in listOf("Groups", "Files")) {
            node(mode).performClick()
            button("Search").performClick()
            compose.onNode(hasSetTextAction()).performTextInput("song 3 of")
            appears("Song 3 of 1")
            leaves("A set")
            gone("Song 2 of 1")
            node("Retry").performClick()
            button("Back").performClick()
        }
        assertEquals(listOf("retry 1-3", "retry 1-3"), events)
    }

    @Test fun `one failed song is found on the page of its share, and tried again alone`() {
        show(set(3, 17))
        row("A set").performClick()
        node("Retry all").assertExists()
        button("Search").performClick()
        node("Retry all").assertExists() // nothing is asked for yet
        compose.onNode(hasSetTextAction()).performTextInput("song 17")
        leaves("Song 3 of 1")
        gone("Retry all")
        row("Song 17 of 1").assertTextContains("No answer in time", substring = true)
        node("Retry").performClick()
        assertEquals(listOf("retry 1-17"), events)
        button("Back").performClick()
        node("Retry all").assertExists()
    }

    @Test fun `the chip leaves the failed ones, and is there only with some`() {
        grouped = false
        show((1..2).map { file(it).failed() } + file(3) + file(1, 2, null).gone())
        button("Search").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithContentDescription("State").fetchSemanticsNodes().isNotEmpty() }
        button("State").performScrollTo().performClick()
        node("Failed").performClick()
        leaves("Song 3 of 1")
        for (n in 1..2) row("Song $n of 1").assertExists() // each a row of its own
        compose.onNode(hasText("Failed") and isToggleable()).performClick()
        Espresso.pressBack()
        downloads = listOf(file(3), file(1, 2, null).gone())
        appears("Song 3 of 1")
        button("State").performClick()
        node("File missing").assertExists()
        node("Failed").assertDoesNotExist()
    }
}
