package dev.gaens.ferry.recent

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.running.ItemState
import dev.gaens.ferry.running.RunningItem
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowToast

/** All missing files of a share downloaded again from its page. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h1200dp")
class MissingFilesTest {
    @get:Rule val compose = createComposeRule()

    private val job = UUID.randomUUID()
    /** Photo [n] of the post. */
    private fun file(n: Int) = Download(
        "$n", "Photo $n", "x.com", null, Options.PHOTO, ShareAction.SEND, 1000L - n, "$n.jpg", "image/jpeg", 1, "Post", n, link = "https://post", shared = "https://post",
    )
    private fun Download.gone(again: UUID? = null) = copy(location = null, again = again)
    private fun Download.failed(reason: Reason = Reason.NO_ANSWER) = copy(location = null, failed = Failed(reason))
    /** Nine photos of which these are gone. */
    private fun nine(vararg gone: Int) = (1..9).map { if (it in gone) file(it).gone() else file(it) }

    private var downloads by mutableStateOf(emptyList<Download>())
    private var running by mutableStateOf(emptyList<RunningShare>())
    private var asked by mutableStateOf<Int?>(1)
    private val events = mutableListOf<String>()

    /** Opens the page of the share. */
    private fun show(files: List<Download>) {
        downloads = files
        compose.setContent {
            FerryTheme {
                RecentScreen(
                    downloads, true, {}, { events += "open ${it.item}" }, { events += "send ${it.size}" }, { _, _ -> },
                    onAgain = { link, _ -> events += "again $link" }, asked = asked, onAsked = { asked = null }, running = running,
                    onRetry = { events += "fetch ${it.joinToString { file -> file.item }}" }, onCancelRetry = { events += "cancel ${it.joinToString { file -> file.item }}" },
                )
            }
        }
        compose.onNodeWithContentDescription("Back").assertExists()
    }

    private fun node(text: String) = compose.onNodeWithText(text)
    private fun count(text: String, count: Int) = compose.onAllNodesWithText(text).assertCountEquals(count)
    private fun SemanticsNodeInteraction.top() = getUnclippedBoundsInRoot().top
    private fun assertOrder(vararg texts: String) = texts.map { node(it).top() }.let { assertEquals(it.sorted(), it) }

    @Test fun `with one missing file there is only its own button`() {
        show(nine(4))
        count("Download all again", 0)
        compose.onNodeWithContentDescription("Download again").performClick()
        assertEquals(listOf("fetch 4"), events)
    }

    @Test fun `a tap on a grey row gets only that file, also in the search of the page, where the icon does too`() {
        show(nine(2, 4))
        node("Photo 4").performClick()
        assertEquals(listOf("fetch 4"), events)
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("photo 2")
        compose.waitUntil(5000) { compose.onAllNodesWithText("Photo 4").fetchSemanticsNodes().isEmpty() }
        node("Photo 2").performClick()
        compose.onNodeWithContentDescription("Download again").performClick()
        assertEquals(listOf("fetch 4", "fetch 2", "fetch 2"), events)
    }

    @Test fun `one that is on its way shows it, and another tap does nothing`() {
        show(nine(4))
        node("Photo 4").performClick()
        running = listOf(share(4 to ItemState.FETCHING))
        downloads = nine(4).map { if (it.gone) it.gone(job) else it }
        node("Photo 4").assertTextContains("Downloading").performClick()
        compose.onNodeWithContentDescription("Download again").assertDoesNotExist()
        compose.onNodeWithContentDescription("Cancel Photo 4").performClick()
        assertEquals(listOf("fetch 4", "cancel 4"), events)
    }

    @Test fun `beside a failed one, and while the rest of its share is still saved, only the missing one is fetched`() {
        val files = nine(1).map { if (it.place == 6) it.failed() else it }
        show(files)
        node("Photo 1").performClick()
        Espresso.pressBack()
        val saving = share(1 to ItemState.DONE, 2 to ItemState.FETCHING).copy(action = ShareAction.SAVE, retry = false)
        running = listOf(saving)
        downloads = listOf(file(1).gone().copy(action = ShareAction.SAVE, job = saving.job))
        asked = saving.job
        node("Photo 2").assertExists()
        compose.onNodeWithContentDescription("Download again").performClick()
        assertEquals(listOf("fetch 1", "fetch 1"), events)
    }

    @Test fun `from two on a button above the files gets them all, and only them`() {
        show(nine(2, 4, 9))
        assertOrder("3 files missing", "Photo 1", "Photo 2", "Photo 3")
        compose.onAllNodesWithContentDescription("Download again").assertCountEquals(3)
        node("Download all again").performClick()
        assertEquals(listOf("fetch 2, 4, 9"), events)
    }

    @Test fun `also with no file left`() {
        show(nine(*(1..9).toList().toIntArray()))
        node("9 files missing").assertExists()
        node("Download all again").performClick()
        assertEquals(listOf("fetch 1, 2, 3, 4, 5, 6, 7, 8, 9"), events)
    }

    @Test fun `a tap on a group without any file leads to the button for all, also from the results of a search`() {
        show(nine(*(1..9).toList().toIntArray()))
        Espresso.pressBack()
        for (search in listOf(false, true)) {
            if (search) {
                compose.onNodeWithContentDescription("Search").performClick()
                compose.onNode(hasSetTextAction()).performTextInput("photo")
                compose.waitUntil(5000) { compose.onAllNodesWithText("Post").fetchSemanticsNodes().size == 1 }
            }
            node("Post").performClick()
            node("Download all again").performClick()
            assertEquals(listOf("fetch 1, 2, 3, 4, 5, 6, 7, 8, 9"), events)
            events.clear()
            Espresso.pressBack()
            count("Download all again", 0)
            compose.onNodeWithContentDescription("Download again").performClick()
            assertEquals("its icon asks for the whole share", listOf("again https://post"), events)
            events.clear()
        }
    }

    @Test fun `a group without a file or a link opens its page too, which has no button`() {
        show(listOf(1, 2).map { file(it).gone().copy(link = null, shared = null) })
        Espresso.pressBack()
        node("Post").performClick()
        node("Photo 1").assertTextContains("Cleaned up", substring = true)
        count("Download all again", 0)
        compose.onNodeWithContentDescription("Download again").assertDoesNotExist()
        ShadowToast.reset()
        node("Photo 2").performClick()
        assertEquals("Ferry didn't store this link yet. Share it again to get it back.", ShadowToast.getTextOfLatestToast())
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `failed ones stand above it with their own button`() {
        show(nine(1, 5).map { if (it.place in 6..7) it.failed() else it })
        assertOrder("2 not downloaded", "Photo 6", "Photo 7", "2 files missing", "Photo 1", "Photo 2")
        node("Retry all").performClick()
        node("Download all again").performClick()
        assertEquals(listOf("fetch 6, 7", "fetch 1, 5"), events)
    }

    @Test fun `one missing and one failed need no button for all`() {
        show(nine(1).map { if (it.place == 6) it.failed() else it })
        count("Download all again", 0)
        count("Retry all", 0)
    }

    @Test fun `those without a link are left out`() {
        fun old(n: Int) = file(n).gone().copy(link = null, shared = null)
        show(listOf(file(1).gone(), old(2), file(3).gone(), file(4)))
        node("Download all again").performClick()
        assertEquals(listOf("fetch 1, 3"), events)
        downloads = listOf(file(1).gone(), old(2), old(3), file(4))
        count("Download all again", 0)
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `while selecting there is no button, and nothing moves`() {
        show(nine(2, 4))
        val top = node("Photo 1").top()
        node("Photo 1").performTouchInput { longClick() }
        node("1 selected").assertExists()
        count("Download all again", 0)
        assertEquals(top, node("Photo 1").top())
        Espresso.pressBack()
        node("Download all again").assertExists()
    }

    @Test fun `the search has only the button of each file`() {
        show(nine(2, 4))
        compose.onNodeWithContentDescription("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("photo 4")
        compose.waitUntil(5000) { compose.onAllNodesWithText("Photo 1").fetchSemanticsNodes().isEmpty() }
        count("Download all again", 0)
        compose.onNodeWithContentDescription("Download again").assertExists()
    }

    private fun share(vararg states: Pair<Int, ItemState>) = RunningShare(
        job, ShareAction.SEND, "x.com", "Post", percent = 40, retry = true, items = states.map { (n, state) -> RunningItem("$n", "Photo $n", state = state, percent = 40) },
    )

    @Test fun `on their way they show it in their places, each with a cancel, and cannot be selected or started again`() {
        running = listOf(share(2 to ItemState.FETCHING, 4 to ItemState.WAITING))
        show(nine(2, 4, 9).map { if (it.item in setOf("2", "4")) it.gone(job) else it })
        assertOrder("Photo 1", "Photo 2", "Photo 3", "Photo 4")
        node("Photo 2").assertTextContains("Downloading")
        node("Photo 4").assertTextContains("Waiting")
        count("Download all again", 0) // only one is left
        compose.onNodeWithContentDescription("Cancel Photo 4").performClick()
        assertEquals(listOf("cancel 4"), events)
        node("Photo 1").performTouchInput { longClick() }
        node("Photo 2").performClick()
        node("1 selected").assertExists()
        Espresso.pressBack()
        count("1 selected", 0)
        Espresso.pressBack()
        node("Post").assertTextContains("2 retrying", substring = true)
        compose.onNodeWithContentDescription("Send").performClick()
        assertEquals("send 6", events.last())
    }

    @Test fun `a share without a file still leads to its page while some are on their way`() {
        running = listOf(share(1 to ItemState.FETCHING))
        show(listOf(file(1).gone(job), file(2).gone()))
        Espresso.pressBack()
        node("Post").performClick()
        node("Photo 1").assertTextContains("Downloading")
        Espresso.pressBack()
        downloads = listOf(file(1).gone(job), file(2).gone(job))
        node("Post").performClick() // now one running row
        node("Photo 2").assertTextContains("Waiting")
        assertEquals(emptyList<String>(), events)
    }
}
