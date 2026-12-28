package dev.gaens.ferry.running

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.RecentScreen
import dev.gaens.ferry.running.ItemState.CANCELLED
import dev.gaens.ferry.running.ItemState.DONE
import dev.gaens.ferry.running.ItemState.FAILED
import dev.gaens.ferry.running.ItemState.FETCHING
import dev.gaens.ferry.running.ItemState.WAITING
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Running shares in the list, and the page of one. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class RunningScreenTest {
    @get:Rule val compose = createComposeRule()
    private val tester by lazy { StateRestorationTester(compose) }

    private val mp3 = Choice(MediaType.AUDIO, Quality.Best, Format.MP3)
    private val now = System.currentTimeMillis()
    private fun file(title: String, job: Int, place: Int = 0, post: String? = null, action: ShareAction = ShareAction.SAVE) =
        Download(title, title, "soundcloud.com", null, mp3, action, now - place, "content://$title", "audio/mpeg", job, post, place)

    /** Its songs are called "Song 1" and so on. */
    private fun share(vararg states: ItemState, title: String? = "A set", action: ShareAction = ShareAction.SAVE, percent: Int? = 30, size: Long? = null) = RunningShare(
        UUID.nameUUIDFromBytes("$title".toByteArray()), action, "soundcloud.com", title, percent = percent,
        items = states.mapIndexed { i, it -> RunningItem("Song ${i + 1}", "Song ${i + 1}", size = size, state = it, percent = if (it == FETCHING) 45 else null) },
    )
    private fun RunningShare.files(vararg numbers: Int) = numbers.map { file("Song $it", job, it - 1, title, action) }

    private val old = listOf(file("An old song", 1))
    private var downloads by mutableStateOf<List<Download>?>(old)
    private var running by mutableStateOf(emptyList<RunningShare>())
    private var grouped by mutableStateOf(true)
    private var asked by mutableStateOf<Int?>(null)
    private val events = mutableListOf<String>()

    private fun show(vararg shares: RunningShare, files: List<Download> = old) {
        running = shares.toList()
        downloads = files
        tester.setContent {
            FerryTheme {
                RecentScreen(
                    downloads, grouped, { grouped = it }, { events += "open ${it.item}" }, { files -> events += "send ${files.joinToString { it.item }}" },
                    onRemove = { files, _ -> downloads = downloads!! - files.toSet() },
                    asked = asked, onAsked = { asked = null },
                    running = running, onCancel = { events += "cancel ${it.title}" }, onCancelItem = { share, item -> events += "cancel ${share.title}: $item" },
                )
            }
        }
    }

    private fun text(text: String) = compose.onNodeWithText(text)
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun SemanticsNodeInteraction.top() = getUnclippedBoundsInRoot().top
    private fun sends() = compose.onAllNodesWithContentDescription("Send")
    private fun assertPage() = button("Back").assertExists()
    private fun assertList() = button("Back").assertDoesNotExist()

    // The list

    @Test fun `a save of five videos is the top row of both lists, with its number and a bar`() {
        val share = share(DONE, FETCHING, WAITING, WAITING, WAITING, size = 2_600_000)
        show(share, files = share.files(1) + old)
        for (mode in listOf("Files", "Groups")) {
            text(mode).performClick()
            text("A set").assertTextContains("2 of 5 · about 13 MB").assert(hasContentDescription("30%"))
            assertTrue(text("Downloading").top() < text("A set").top())
            assertTrue(text("A set").top() < text("Today").top())
            text("Song 1").assertDoesNotExist() // it is only on the page
            text("An old song").assertExists()
        }
        button("Cancel A set").performClick()
        assertEquals(listOf("cancel A set"), events)
    }

    @Test fun `two shares are two rows, in the given order`() {
        show(share(FETCHING, title = "New", action = ShareAction.SEND), share(FETCHING, title = "Older"))
        assertTrue(text("New").top() < text("Older").top())
        compose.onAllNodesWithText("Downloading").assertCountEquals(1)
    }

    @Test fun `a link that is still read shows its site and can be cancelled`() {
        show(share(title = "soundcloud.com", percent = null))
        text("soundcloud.com").assertTextContains("Reading the link…").assertHasNoClickAction()
        button("Cancel soundcloud.com").performClick()
        assertEquals(listOf("cancel soundcloud.com"), events)
    }

    @Test fun `while the connection is gone the row and the item say that Ferry waits`() {
        val share = share(DONE, FETCHING, WAITING).copy(waiting = true)
        show(share, files = share.files(1) + old)
        text("A set").assertTextContains("Waiting for connection").assert(hasContentDescription("30%"))
        text("A set").performClick()
        text("Song 2").assertTextContains("Waiting for connection")
        text("Song 3").assertTextContains("Waiting")
        running = listOf(share.copy(waiting = false))
        text("Song 2").assertTextContains("Downloading")
    }

    @Test fun `when a save ends its row is a normal one below today`() {
        val share = share(DONE, FETCHING)
        show(share, files = share.files(1) + old)
        running = emptyList()
        downloads = share.files(1, 2) + old
        text("Downloading").assertDoesNotExist()
        compose.onAllNodesWithText("A set").assertCountEquals(1)
        assertTrue(text("Today").top() < text("A set").top())
        sends().assertCountEquals(2)
    }

    @Test fun `it shows in an otherwise empty list, without the text about that, which comes back`() {
        val share = share(DONE, FETCHING)
        for (files in listOf(emptyList(), share.files(1))) {
            if (running.isEmpty()) show(share, files = files) else downloads = files
            text("A set").assertIsDisplayed()
            compose.onNodeWithText("Nothing", substring = true).assertDoesNotExist()
        }
        running = emptyList()
        downloads = emptyList()
        compose.onNodeWithText("Nothing downloaded yet", substring = true).assertExists()
    }

    @Test fun `a share that starts shows also in a list longer than the screen, if that is at its top`() {
        val files = (1..40).map { file("Old $it,", 100 + it, it) }
        show(files = files)
        running = listOf(share(FETCHING))
        text("A set").assertIsDisplayed()
        running = listOf(share(FETCHING, title = "New")) + running
        text("New").assertIsDisplayed()
    }

    @Test fun `a list that was scrolled stays where it is when a share starts`() {
        show(files = (1..40).map { file("Old $it,", 100 + it, it) })
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        val top = text("Old 25,").top()
        running = listOf(share(FETCHING))
        assertEquals(top, text("Old 25,").top())
    }

    @Test fun `a search without text shows it, and one with text only what it finds, finished files too`() {
        val share = share(DONE, FETCHING)
        show(share, files = share.files(1) + old)
        button("Search").performClick()
        text("A set").assertExists()
        compose.onNode(hasSetTextAction()).performTextInput("song")
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Song 1").fetchSemanticsNodes().isNotEmpty() }
        text("An old song").assertExists()
        text("Downloading").assertDoesNotExist()
        Espresso.pressBack()
        text("Downloading").assertExists()
    }

    @Test fun `its page has no search until the last item is done`() {
        val share = share(DONE, FETCHING)
        show(share, files = share.files(1) + old)
        text("A set").performClick()
        button("Search").assertDoesNotExist()
        running = emptyList()
        downloads = share.files(1, 2) + old
        assertPage()
        button("Search").assertExists()
    }

    @Test fun `it cannot be selected, neither by a long press nor by a tap while selecting`() {
        show(share(FETCHING, WAITING))
        text("A set").performTouchInput { longClick() }
        compose.onNodeWithText("1 selected").assertDoesNotExist()
        if (compose.onAllNodesWithContentDescription("Back").fetchSemanticsNodes().isNotEmpty()) Espresso.pressBack()
        text("An old song").performTouchInput { longClick() }
        text("1 selected").assertExists()
        text("A set").assertHasNoClickAction()
        assertList()
    }

    @Test fun `a drag from a file up to it selects only files`() {
        show(share(FETCHING, WAITING))
        text("An old song").performTouchInput { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); move(); moveBy(Offset(0f, -300f)); up() }
        text("1 selected").assertExists()
    }

    // The page

    @Test fun `the seventh of 50 songs`() {
        val share = share(*Array(6) { DONE }, FETCHING, *Array(43) { WAITING })
        show(share, files = share.files(1, 2, 3, 4, 5, 6) + old)
        text("A set").performClick()
        assertPage()
        text("Song 6").assertTextContains("Audio · Best · MP3 · Saved", substring = true)
        sends().assertCountEquals(6)
        text("Song 7").assertTextContains("Downloading").assert(hasContentDescription("45%"))
        text("Song 8").assertTextContains("Waiting")
        val tops = (1..8).map { text("Song $it").top() }
        assertEquals(tops.sorted(), tops)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(49)
        text("Song 50").assertTextContains("Waiting")
        text("An old song").assertDoesNotExist()
    }

    @Test fun `a saved song opens and can be sent while others are still to come`() {
        val share = share(DONE, FETCHING)
        show(share, files = share.files(1) + old)
        text("A set").performClick()
        text("Song 1").performClick()
        sends()[0].performClick()
        assertEquals(listOf("open Song 1", "send Song 1"), events)
        text("Song 2").assertHasNoClickAction()
        text("Song 1").performTouchInput { longClick() }
        text("1 selected").assertExists()
    }

    @Test fun `the items of a send show as done but offer nothing before all are ready, also those Ferry had`() {
        val share = share(DONE, DONE, FETCHING, action = ShareAction.SEND)
        show(share, files = share.files(1) + old)
        text("A set").performClick()
        for (title in listOf("Song 1", "Song 2")) text(title).assertTextContains("Done").assertHasNoClickAction()
        sends().assertCountEquals(0)
        button("Cancel Song 1").assertDoesNotExist()
    }

    @Test fun `a failed item says so, a cancelled and a removed one are gone`() {
        val share = share(FAILED, CANCELLED, DONE, DONE, FETCHING)
        show(share, files = share.files(3, 4) + old)
        text("A set").assertTextContains("4 of 4")
        text("A set").performClick()
        text("Song 1").assertTextContains("The download failed").assertHasNoClickAction()
        text("Song 2").assertDoesNotExist()
        text("Song 3").assertExists()
        downloads = share.files(4) + old
        text("Song 3").assertDoesNotExist()
        button("Cancel Song 1").assertDoesNotExist()
    }

    @Test fun `what waits and what is fetched can be cancelled`() {
        show(share(FETCHING, WAITING))
        text("A set").performClick()
        button("Cancel Song 2").performClick()
        button("Cancel Song 1").performClick()
        assertEquals(listOf("cancel A set: Song 2", "cancel A set: Song 1"), events)
    }

    @Test fun `the page stays when the share ends, for a save and a send`() {
        for (action in ShareAction.entries) {
            val share = share(DONE, FETCHING, action = action)
            val files = share.files(1, 2)
            if (action == ShareAction.SAVE) show(share, files = files.take(1) + old) else { running = listOf(share); downloads = old }
            text("A set").performClick()
            compose.onNodeWithText("2026", substring = true).assertDoesNotExist()
            running = emptyList()
            downloads = files + old
            assertPage()
            sends().assertCountEquals(2)
            text("Song 2").assertHasClickAction()
            compose.onNodeWithText("Downloading").assertDoesNotExist()
            Espresso.pressBack()
            assertList()
            assertTrue(text("Today").top() < text("A set").top())
        }
    }

    @Test fun `the page closes when the share is cancelled with nothing done, and stays with something`() {
        val share = share(DONE, FETCHING)
        show(share, files = share.files(1) + old)
        text("A set").performClick()
        running = emptyList()
        assertPage()
        text("Song 1").assertHasClickAction()
        Espresso.pressBack()
        running = listOf(share(FETCHING, WAITING, title = "A send", action = ShareAction.SEND))
        text("A send").performClick()
        assertPage()
        running = emptyList()
        assertList()
    }

    @Test fun `two items that are the same song are one row`() {
        val share = share(DONE, DONE, FETCHING)
        show(share, files = listOf(share.files(1)[0].copy(others = listOf("Song 2"))) + old)
        text("A set").performClick()
        text("Song 1").assertExists()
        text("Song 2").assertDoesNotExist()
        text("Song 3").assertExists()
    }

    @Test fun `a share with one item has no page, its row has the bar and the button`() {
        show(share(FETCHING, title = "One song"))
        text("One song").assertTextContains("soundcloud.com").assert(hasContentDescription("30%")).assertHasNoClickAction()
        button("Cancel One song").assertExists()
    }

    @Test fun `without a title in common the number of items left names it`() {
        show(share(DONE, CANCELLED, FETCHING, WAITING, title = null))
        text("3 items").assertTextContains("2 of 3").performClick()
        assertPage()
        text("3 items").assertExists()
    }

    @Test fun `a turned screen keeps the page`() {
        show(share(FETCHING, WAITING))
        text("A set").performClick()
        tester.emulateSavedInstanceStateRestore()
        assertPage()
        text("Song 2").assertExists()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real heights of text
    @Test fun `rows are as high as others, and the button is large enough`() {
        val share = share(DONE, FETCHING, WAITING)
        show(share, files = share.files(1) + old)
        fun height(title: String) = text(title).getUnclippedBoundsInRoot().run { bottom - top }
        assertEquals(height("An old song"), height("A set"))
        text("A set").performClick()
        assertEquals(1, listOf("Song 1", "Song 2", "Song 3").map(::height).distinct().size)
        button("Cancel Song 2").assertTouchWidthIsEqualTo(48.dp).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test fun `no step of the progress interrupts a screen reader`() {
        show(share(FETCHING, WAITING))
        val loud = SemanticsMatcher("announces changes") { it.config.contains(SemanticsProperties.LiveRegion) || it.config.contains(SemanticsProperties.ProgressBarRangeInfo) }
        compose.onAllNodes(loud, useUnmergedTree = true).assertCountEquals(0)
        text("A set").performClick()
        compose.onAllNodes(loud, useUnmergedTree = true).assertCountEquals(0)
    }

    // The notification

    @Test fun `the notification of a running save or send opens its page, that of a single video the list at its top`() {
        val share = share(FETCHING, WAITING, WAITING, action = ShareAction.SEND)
        val single = share(FETCHING, title = "A video")
        show(single, share, files = (1..40).map { file("Old $it,", 100 + it, it) })
        asked = share.job
        assertPage()
        text("Song 3").assertExists()
        Espresso.pressBack()
        assertList()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
        asked = single.job
        assertList()
        text("A video").assertIsDisplayed()
    }
}
