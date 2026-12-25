package dev.gaens.ferry.recent

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
class RecentScreenTest {
    @get:Rule val compose = createComposeRule()

    private val mp4 = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val song = Download("b", "A song", "open.spotify.com", null, Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3), ShareAction.SAVE, 9, "content://b", "audio/mpeg", 1)
    private val video = Download("a", "A video", "reddit.com", null, mp4, ShareAction.SEND, 8, "a.mp4", "video/mp4", 2)
    private val post = listOf("One", "Two", "Three").mapIndexed { i, title ->
        Download(title, title, "instagram.com", null, mp4, ShareAction.SEND, 7L - i, "$title.mp4", "video/mp4", 3, "Post by natgeo", i)
    }
    private var downloads by mutableStateOf<List<Download>?>(listOf(song, video))
    private var grouped by mutableStateOf(true)
    private val events = mutableListOf<String>()
    private var undone: Boolean? = null
    private var shown by mutableStateOf(true)

    private fun show() = compose.setContent {
        val scope = rememberCoroutineScope()
        FerryTheme {
            if (shown) RecentScreen(
                downloads, grouped, { grouped = it }, { events += "open ${it.item}" }, { files -> events += "send ${files.joinToString { it.item }}" },
                onRemove = { files, undo ->
                    events += "remove ${files.joinToString { it.item }}"
                    val before = downloads
                    downloads = downloads!! - files.toSet()
                    scope.launch { undone = undo(); if (undone == true) downloads = before }
                },
                onHelp = { events += "help" },
            )
        }
    }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun longPress(title: String) = text(title).performTouchInput { longClick() }

    @Test fun `a save and a send are listed in the given order with their details`() {
        show()
        text("open.spotify.com · Saved").assertExists()
        text("Audio · 320k · MP3").assertExists()
        text("reddit.com · Sent").assertExists()
        text("Video · 720p · MP4").assertExists()
        assertTrue(text("A song").getUnclippedBoundsInRoot().top < text("A video").getUnclippedBoundsInRoot().top)
    }

    @Test fun `open and send act on their own entry`() {
        show()
        text("A video").performClick()
        compose.onAllNodesWithContentDescription("Send")[1].performClick()
        assertEquals(listOf("open a", "send a"), events)
    }

    @Test fun `a post is one row that sends all of its files in order`() {
        downloads = listOf(video) + post
        show()
        text("3 items · instagram.com · Sent").assertExists()
        text("Two").assertDoesNotExist()
        compose.onAllNodesWithContentDescription("Send")[1].performClick()
        assertEquals(listOf("send One, Two, Three"), events)
    }

    @Test fun `a group without a title says how many items it has`() {
        downloads = post.map { it.copy(post = null) }
        show()
        compose.onNodeWithText("3 items", useUnmergedTree = true).assertExists() // not only within the second line
    }

    @Test fun `the switch at the top names the mode and changes it`() {
        downloads = listOf(video) + post
        show()
        text("Groups").assertIsSelected()
        text("Files").assertIsNotSelected().performClick()
        text("Files").assertIsSelected()
        text("Post by natgeo").assertDoesNotExist()
        text("Two").assertExists()
        text("Groups").performClick()
        text("Post by natgeo").assertExists()
    }

    @Test fun `only a group has a count on its picture`() {
        downloads = listOf(video) + post
        show()
        compose.onAllNodesWithTag("count", useUnmergedTree = true).assertCountEquals(1)
        text("Files").performClick()
        compose.onAllNodesWithTag("count", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun `a group with one file left becomes a single file`() {
        downloads = listOf(video) + post.map { it.copy(post = null) }
        show()
        compose.onNodeWithText("3 items", useUnmergedTree = true).performClick()
        longPress("One")
        text("Two").performClick()
        button("Remove").performClick()
        compose.onAllNodesWithText("Three", useUnmergedTree = true).assertCountEquals(2) // the page's title and the row
        Espresso.pressBack()
        compose.onAllNodesWithTag("count", useUnmergedTree = true).assertCountEquals(0)
        text("Three").performClick()
        assertEquals("open Three", events.last())
    }

    @Test fun `a group opens on a page of its own and back leads to where the list was`() {
        downloads = (1..40).map { video.copy(item = "v$it", title = "Video $it,", job = 100 + it) } + post
        show()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        val top = text("Post by natgeo").getUnclippedBoundsInRoot().top
        text("Post by natgeo").performClick()
        compose.onNodeWithText("Post by natgeo").assertExists() // the title
        text("One").performClick()
        assertEquals(listOf("open One"), events)
        text("Video 40,").assertDoesNotExist()
        Espresso.pressBack()
        assertEquals(top, text("Post by natgeo").getUnclippedBoundsInRoot().top)
        text("Post by natgeo").performClick()
        button("Back").performClick()
        text("Video 40,").assertExists()
    }

    @Test fun `files of different shares are sent together`() {
        downloads = listOf(video) + post
        grouped = false
        show()
        longPress("A video")
        compose.onNodeWithText("1 selected").assertExists()
        text("Three").performClick()
        compose.onNodeWithText("2 selected").assertExists()
        button("Send 2").performClick()
        assertEquals(listOf("send a, Three"), events)
        text("One").performClick() // no longer selecting
        assertEquals("open One", events.last())
    }

    @Test fun `remove sits left of send, both at the bottom right`() {
        grouped = false
        show()
        longPress("A video")
        val remove = button("Remove").getUnclippedBoundsInRoot()
        val send = button("Send 1").getUnclippedBoundsInRoot()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        assertTrue(remove.right < send.left)
        assertTrue(screen.right - send.right < 24.dp && screen.bottom - send.bottom < 24.dp)
        assertTrue(send.right - send.left > remove.right - remove.left)
    }

    @Test fun `selecting ends with the last file taken out, with back and with the cross`() {
        grouped = false
        show()
        val ends = listOf({ text("A video").performClick(); Unit }, { Espresso.pressBack() }, { button("Stop selecting").performClick(); Unit })
        for (end in ends) {
            longPress("A video")
            end()
            compose.onNodeWithText("Groups").assertExists()
            button("Send 1").assertDoesNotExist()
        }
        text("A video").performClick()
        assertEquals(listOf("open a"), events)
    }

    @Test fun `groups cannot be selected, but files on a group's page can`() {
        downloads = listOf(video) + post
        show()
        longPress("A video")
        longPress("Post by natgeo")
        text("selected").assertDoesNotExist()
        text("Post by natgeo").performClick()
        longPress("Three")
        text("One").performClick()
        button("Send 2").performClick()
        assertEquals("send One, Three", events.last())
        compose.onNodeWithText("Post by natgeo").assertExists()
    }

    @Test fun `removed files come back with undo`() {
        grouped = false
        show()
        longPress("A video")
        text("A song").performClick()
        button("Remove").performClick()
        assertEquals(listOf("remove b, a"), events)
        text("A video").assertDoesNotExist()
        compose.onNodeWithText("2 removed").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.waitForIdle()
        assertEquals(true, undone)
        text("A video").assertExists()
    }

    @Test fun `a removal stands after a few seconds`() {
        grouped = false
        show()
        compose.mainClock.autoAdvance = false
        longPress("A video")
        compose.mainClock.advanceTimeBy(1000)
        button("Remove").performClick()
        compose.mainClock.advanceTimeBy(2000)
        assertNull(undone)
        compose.mainClock.advanceTimeBy(6000)
        assertEquals(false, undone)
    }

    @Test fun `a removal stands once the user leaves the list`() {
        grouped = false
        show()
        longPress("A video")
        button("Remove").performClick()
        compose.onNodeWithText("Undo").assertExists()
        assertNull(undone)
        shown = false
        compose.waitForIdle()
        assertEquals(false, undone)
    }

    @Test fun `the page closes with its last file`() {
        downloads = listOf(video) + post
        show()
        text("Post by natgeo").performClick()
        longPress("One")
        text("Two").performClick()
        text("Three").performClick()
        button("Remove").performClick()
        compose.onNodeWithText("Groups").assertExists()
        text("A video").assertExists()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `rows are equally high whatever the title, nine to a screen`() {
        downloads = listOf(song, video.copy(title = "A very long title ".repeat(8)))
        show()
        fun height(title: String) = text(title).getUnclippedBoundsInRoot().run { bottom - top }
        assertEquals(height("A song"), height("A very long title"))
        // Less the status bar (24), the top bar (64), the tabs (80) and the gesture bar (24).
        assertTrue(height("A song") * 9 <= (800 - 192).dp)
    }

    @Test fun `the rows make room for the checkboxes little by little`() {
        grouped = false
        show()
        fun left() = compose.onNodeWithText("A song", useUnmergedTree = true).getUnclippedBoundsInRoot().left
        val before = left()
        compose.mainClock.autoAdvance = false
        text("A video").performTouchInput { longClick() }
        compose.mainClock.advanceTimeBy(80)
        val between = left()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("$before $between ${left()}", between > before && between < left())
    }

    @Test fun `the back gesture previews the list behind a group's page`() {
        downloads = post + song
        lateinit var back: OnBackPressedDispatcher
        compose.setContent {
            back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            FerryTheme { RecentScreen(downloads, true, {}, {}, {}, { _, _ -> }) }
        }
        fun swipe() = compose.runOnIdle {
            back.dispatchOnBackStarted(BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT))
            back.dispatchOnBackProgressed(BackEventCompat(100f, 0f, 0.5f, BackEventCompat.EDGE_LEFT))
        }
        text("Post by natgeo").performClick()
        text("Groups").assertDoesNotExist()
        swipe()
        text("Two").assertExists()
        text("Groups").assertExists()
        compose.runOnIdle { back.dispatchOnBackCancelled() }
        text("Two").assertExists()
        text("Groups").assertDoesNotExist()
        swipe()
        compose.runOnIdle { back.onBackPressed() }
        text("Two").assertDoesNotExist()
        text("Groups").assertExists()
    }

    @Test fun `the empty state shows only once the list is read`() {
        downloads = null
        show()
        text("Nothing downloaded lately").assertDoesNotExist()
        downloads = emptyList()
        text("Nothing downloaded lately").assertExists()
        text("Share the link to Ferry").assertExists()
    }

    @Test fun `the question mark opens the help, but not over a group or a selection`() {
        downloads = listOf(video) + post
        show()
        button("How Ferry works").performClick()
        assertEquals(listOf("help"), events)
        text("Post by natgeo").performClick()
        button("How Ferry works").assertDoesNotExist()
    }

    @Test fun `ferry opens on the recent downloads, with the settings beside them`() {
        compose.setContent { FerryTheme { Tabs({ Text("the list") }, { Text("the settings") }) } }
        compose.onNodeWithText("the list").assertExists()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("the settings").assertExists()
        compose.onNodeWithText("the list").assertDoesNotExist()
        compose.onNodeWithText("Recent").performClick()
        compose.onNodeWithText("the list").assertExists()
    }
}
