package dev.gaens.ferry.recent

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
import org.robolectric.shadows.ShadowToast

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
                onSave = { files -> events += "save ${files.joinToString { it.item }}" },
                onPaste = { events += "paste" },
                onAgain = { link, action -> events += "again $action $link" },
                onRetry = { files -> events += "fetch ${files.joinToString { it.item }}" },
            )
        }
    }

    private fun text(text: String) = compose.onNodeWithText(text, substring = true)
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun TouchInjectionScope.longPressAndHold() { down(center); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); move() }
    private fun longPress(title: String) = text(title).performTouchInput { longClick() }

    @Test fun `a save and a send are listed in the given order with their details`() {
        show()
        text("Audio · 320k · MP3").assertExists()
        text("A song").assertTextContains("Saved", substring = true).assert(hasContentDescription("Spotify"))
        text("Video · 720p · MP4").assertExists()
        text("A video").assertTextContains("Sent", substring = true).assert(hasContentDescription("Reddit"))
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
        text("Post by natgeo").assertTextContains("Video · 720p · MP4 · Sent")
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

    @Test fun `files on a group's page can be selected`() {
        downloads = listOf(video) + post
        show()
        text("Post by natgeo").performClick()
        longPress("Three")
        compose.onNodeWithText("1 selected").assertExists()
        text("One").performClick()
        button("Send 2").performClick()
        assertEquals("send One, Three", events.last())
        compose.onNodeWithText("Post by natgeo").assertExists()
    }

    @Test fun `a group is sent as a whole, together with a single file`() {
        downloads = listOf(video) + post
        show()
        longPress("Post by natgeo")
        compose.onNodeWithText("1 selected · 3 files").assertExists()
        text("A video").performClick()
        compose.onNodeWithText("2 selected · 4 files").assertExists()
        button("Send 4").performClick()
        assertEquals(listOf("send a, One, Two, Three"), events)
        text("Post by natgeo").performClick() // no longer selecting
        text("Two").assertExists()
    }

    @Test fun `single files in the grouped list are counted once`() {
        show()
        longPress("A video")
        text("A song").performClick()
        compose.onNodeWithText("2 selected").assertExists()
        button("Send 2").assertExists()
    }

    @Test fun `while selecting a tap on a group selects it instead of opening it`() {
        downloads = listOf(video) + post
        show()
        longPress("A video")
        text("Post by natgeo").assertIsOff().performClick().assertIsOn()
        text("Two").assertDoesNotExist()
        text("Post by natgeo").performClick().assertIsOff()
        compose.onNodeWithText("1 selected").assertExists()
    }

    @Test fun `a removed group comes back as a whole with undo`() {
        downloads = listOf(video) + post
        show()
        longPress("Post by natgeo")
        button("Remove").performClick()
        assertEquals(listOf("remove One, Two, Three"), events)
        text("Post by natgeo").assertDoesNotExist()
        compose.onNodeWithText("Undo").performClick()
        text("Post by natgeo").assertTextContains("Video · 720p · MP4 · Sent")
    }

    @Test fun `dragging selects groups and single files alike`() {
        downloads = listOf(video) + post + song
        show()
        drag("A video", "Post by natgeo", "A song")
        compose.onNodeWithText("3 selected · 5 files").assertExists()
    }

    /** Five rows of files, all above the edge at which the list scrolls. */
    private fun fiveFiles() {
        downloads = (1..5).map { video.copy(item = "v$it", title = "Video $it,", job = 100 + it) }
        grouped = false
        show()
    }

    /** Holds the row [from], moves over the rows [to] one after the other, and lifts the finger. */
    private fun drag(from: String, vararg to: String) {
        val start = text(from).getUnclippedBoundsInRoot().top
        val ways = to.map { text(it).getUnclippedBoundsInRoot().top - start }
        text(from).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            ways.forEach { moveTo(center + Offset(0f, it.toPx())) }
            up()
        }
    }

    private fun assertChecked(vararg numbers: Int) = (1..5).forEach { if (it in numbers) text("Video $it,").assertIsOn() else text("Video $it,").assertIsOff() }

    @Test fun `dragging after the long press selects the rows on the way`() {
        fiveFiles()
        drag("Video 2,", "Video 3,", "Video 4,")
        assertChecked(2, 3, 4)
        text("Video 1,").performClick() // taps still work
        assertChecked(1, 2, 3, 4)
        button("Send 4").performClick()
        assertEquals(listOf("send v1, v2, v3, v4"), events)
    }

    @Test fun `dragging back takes rows out again`() {
        fiveFiles()
        drag("Video 3,", "Video 5,", "Video 4,")
        assertChecked(3, 4)
    }

    @Test fun `dragging past the start selects the other way`() {
        fiveFiles()
        drag("Video 3,", "Video 5,", "Video 2,")
        assertChecked(2, 3)
    }

    @Test fun `rows selected before the drag stay selected`() {
        fiveFiles()
        longPress("Video 4,")
        drag("Video 2,", "Video 5,", "Video 2,")
        assertChecked(2, 4)
    }

    @Test fun `a row that comes in during the drag does not move its start`() {
        fiveFiles()
        fun middle(title: String) = text(title).getUnclippedBoundsInRoot().run { (top + bottom) / 2 }
        val finger = middle("Video 2,")
        text("Video 2,").performTouchInput { longPressAndHold() }
        downloads = listOf(video) + downloads!!
        compose.waitForIdle()
        val way = middle("Video 4,") - finger
        text("Video 2,").performTouchInput { moveBy(Offset(0f, way.toPx())); up() }
        assertChecked(2, 3, 4)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0)
        text("A video").assertIsOff()
    }

    @Test fun `a finger held at the edge selects on to the end of the list`() {
        downloads = (1..30).map { video.copy(item = "v$it", title = "Video $it,", job = 100 + it) }
        grouped = false
        show()
        text("Video 2,").performTouchInput { longPressAndHold(); moveBy(Offset(0f, 2000f)) }
        compose.waitForIdle() // the list stops at its end
        text("Video 30,").assertIsOn()
        compose.onNodeWithText("29 selected").assertExists()
        compose.onRoot().performTouchInput { moveTo(Offset(center.x, -10f)) }
        compose.waitForIdle()
        text("Video 1,").assertIsOn()
        compose.onNodeWithText("2 selected").assertExists()
        compose.onRoot().performTouchInput { up() }
    }

    @Test fun `a long press on a selected row takes it out`() {
        fiveFiles()
        longPress("Video 2,")
        longPress("Video 4,")
        longPress("Video 2,")
        assertChecked(4)
        longPress("Video 4,")
        text("selected").assertDoesNotExist()
    }

    @Test fun `dragging from a selected row deselects, and back selects again`() {
        fiveFiles()
        drag("Video 1,", "Video 5,")
        drag("Video 2,", "Video 5,", "Video 3,")
        assertChecked(1, 4, 5)
    }

    @Test fun `a drag without a long press selects nothing`() {
        fiveFiles()
        text("Video 4,").performTouchInput { swipeUp() }
        text("selected").assertDoesNotExist()
        assertEquals(emptyList<String>(), events)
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
        text("Nothing downloaded yet").assertDoesNotExist()
        downloads = emptyList()
        text("Nothing downloaded yet").assertExists()
        text("Share the link to Ferry").assertExists()
    }

    @Test fun `a link can be pasted from both lists, also when they are empty`() {
        show()
        for (list in listOf(downloads, emptyList())) for (mode in listOf("Groups", "Files")) {
            downloads = list
            text(mode).performClick()
            events.clear()
            button("Paste link").performClick()
            assertEquals(listOf("paste"), events)
        }
    }

    @Test fun `the buttons for a selection take the place of paste link`() {
        show()
        longPress("A video")
        button("Paste link").assertDoesNotExist()
        button("Send 1").assertExists()
        button("Stop selecting").performClick()
        button("Send 1").assertDoesNotExist()
        button("Paste link").assertExists()
    }

    @Test fun `a group's page has no paste link`() {
        downloads = listOf(video) + post
        show()
        text("Post by natgeo").performClick()
        button("Paste link").assertDoesNotExist()
        Espresso.pressBack()
        button("Paste link").assertExists()
    }

    @Test fun `the last row ends above paste link`() {
        downloads = (1..40).map { video.copy(item = "v$it", title = "Video $it,", job = 100 + it) }
        show()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        assertTrue(text("Video 40,").getUnclippedBoundsInRoot().bottom <= button("Paste link").getUnclippedBoundsInRoot().top)
    }

    private val shared = "https://www.instagram.com/p/1/"
    private fun Download.gone(link: String? = "https://$item", shared: String? = this@RecentScreenTest.shared) = copy(location = null, link = link, shared = shared)

    @Test fun `a file that is gone is a grey row in its place with a button to download it again`() {
        downloads = listOf(song, video.gone())
        show()
        text("A video").assertTextContains("Video · 720p · MP4 · Cleaned up") // which a screen reader reads out with the title
        compose.onAllNodesWithContentDescription("Send").assertCountEquals(1)
        button("Download again").performClick()
        text("A video").performClick()
        assertEquals(List(2) { "again SEND https://a" }, events)
        text("A song").performClick()
        assertEquals("open b", events.last())
    }

    @Test fun `without a link a grey row has no button, and a tap says why`() {
        downloads = listOf(video.gone(link = null, shared = null)) + post.map { it.gone(link = null, shared = null) }
        show()
        button("Download again").assertDoesNotExist()
        button("Send").assertDoesNotExist()
        for (title in listOf("A video")) {
            ShadowToast.reset()
            text(title).performClick()
            assertTrue("store this link yet" in ShadowToast.getTextOfLatestToast())
        }
        assertEquals(emptyList<String>(), events)
    }

    @Test fun `a group with some files left sends those and shows the others in their places`() {
        downloads = listOf(post[0], post[1].gone(), post[2])
        show()
        text("Video · 720p · MP4 · 1 cleaned up").assertExists()
        compose.onAllNodesWithContentDescription("3 items").assertCountEquals(1)
        button("Send").performClick()
        assertEquals("send One, Three", events.last())
        text("Post by natgeo").performClick()
        fun top(title: String) = text(title).getUnclippedBoundsInRoot().top
        assertTrue(top("One") < top("Two") && top("Two") < top("Three"))
        text("Two").assertTextContains("Cleaned up", substring = true).performClick()
        assertEquals("fetch Two", events.last())
        text("One").performClick()
        assertEquals("open One", events.last())
    }

    @Test fun `a group without any file is one grey row for the link of the whole share`() {
        downloads = post.map { it.gone() }
        show()
        text("Video · 720p · MP4 · Cleaned up").assertExists()
        compose.onAllNodesWithContentDescription("3 items").assertCountEquals(1)
        button("Send").assertDoesNotExist()
        button("Download again").performClick()
        assertEquals(listOf("again SEND $shared"), events)
        text("Post by natgeo").performClick()
        button("Back").assertExists()
        text("Download all again").assertExists()
        assertEquals("the sheet stays closed", listOf("again SEND $shared"), events)
        Espresso.pressBack()
        compose.onNodeWithText("Files").performClick()
        compose.onAllNodesWithContentDescription("Download again").assertCountEquals(3)
    }

    @Test fun `on the page each file that Ferry cleaned up can be downloaded again`() {
        downloads = post.map { if (it == post[0]) it else it.gone() }
        show()
        text("Post by natgeo").performClick()
        compose.onAllNodesWithContentDescription("Download again").assertCountEquals(2).onFirst().performClick()
        assertEquals(listOf("fetch Two"), events)
    }

    @Test fun `in the list of files the sheet opens for one of a group`() {
        downloads = listOf(post[0], post[1].gone(), post[2])
        grouped = false
        show()
        button("Download again").performClick()
        text("Two").performClick()
        assertEquals(List(2) { "again SEND https://Two" }, events)
    }

    @Test fun `with cleaned up and deleted files a row says how many are missing, and its page which is which`() {
        downloads = listOf(post[0].gone(), post[1].copy(action = ShareAction.SAVE).gone(), post[2].gone())
        show()
        text("Video · 720p · MP4 · 3 missing").assertExists()
        compose.onNodeWithText("Files").performClick()
        for ((title, said) in listOf("One" to "Cleaned up", "Two" to "File missing", "Three" to "Cleaned up")) text(title).assertTextContains(said, substring = true)
    }

    @Test fun `the button of a selection counts and sends only files`() {
        downloads = listOf(video, song.gone(), post[0], post[1].gone(), post[2])
        grouped = false
        show()
        longPress("A video")
        for (title in listOf("A song", "One", "Two", "Three")) text(title).performClick()
        compose.onNodeWithText("5 selected").assertExists()
        button("Send 3").performClick()
        assertEquals(listOf("send a, One, Three"), events)
    }

    @Test fun `with only grey rows selected there is no send button`() {
        downloads = listOf(video, song.gone())
        show()
        longPress("A song")
        compose.onNodeWithText("1 selected").assertExists()
        button("Send 1").assertDoesNotExist()
        text("A video").performClick()
        button("Send 1").assertExists()
        text("A video").performClick()
        button("Send 1").assertDoesNotExist()
        button("Remove").performClick()
        assertEquals(listOf("remove b"), events)
        text("A song").assertDoesNotExist()
        compose.onNodeWithText("Undo").performClick()
        button("Download again").performClick()
        assertEquals("again SAVE https://b", events.last())
    }

    @Test fun `a selected group counts the files it has left`() {
        downloads = listOf(video, post[0], post[1].gone(), post[2]) + listOf("x", "y").map { video.copy(item = it, job = 9, post = "Old post").gone() }
        show()
        longPress("Old post")
        compose.onNodeWithText("1 selected").assertExists()
        text("Post by natgeo").performClick()
        compose.onNodeWithText("2 selected · 2 files").assertExists()
        button("Send 2").assertExists()
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
    @Test fun `grey rows are as high as others`() {
        downloads = listOf(video, song.gone(), video.copy(item = "c", title = "Older", job = 5).gone(link = null)) + post.map { it.gone() }
        show()
        fun height(title: String) = text(title).getUnclippedBoundsInRoot().run { bottom - top }
        for (title in listOf("A song", "Older", "Post by natgeo")) assertEquals(height("A video"), height(title))
    }

    @Test fun `what is shared again is the item's own link for one and the share's for several`() {
        val songs = listOf("1", "2").map { song.copy(item = it).gone(link = "https://track/$it", shared = "https://playlist") }
        assertEquals("https://track/1", songs.take(1).link())
        assertEquals("https://playlist", songs.link())
        assertEquals("https://playlist", (listOf(song) + songs).link()) // one of them is from an older version
        assertNull(listOf(song).link())
        assertNull(listOf(song, video).link())
        assertEquals(ShareAction.SAVE, songs.action())
        assertEquals(ShareAction.SEND, (songs + video).action()) // a send of what was partly saved before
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

    @Test fun `the save button stands between remove and send while something was only sent`() {
        show()
        longPress("A video")
        val (remove, save, send) = listOf("Remove", "Save", "Send 1").map { button(it).getUnclippedBoundsInRoot() }
        assertTrue(remove.right < save.left && save.right < send.left)
        text("A song").performClick() // saved
        button("Save").assertExists()
        text("A video").performClick()
        button("Save").assertDoesNotExist()
        button("Send 1").assertExists()
        text("A video").performClick()
        button("Save").performClick()
        assertEquals(listOf("save a"), events)
        compose.onNodeWithText("Groups").assertExists() // no longer selecting
    }

    @Test fun `of a group only sent files that are there are saved`() {
        downloads = listOf(post[0], post[1].copy(location = null), post[2], song.copy(job = 3, place = 3))
        show()
        longPress("Post by natgeo")
        button("Save").performClick()
        assertEquals(listOf("save One, Three"), events)
    }

    @Test fun `files on a page and in a search can be saved`() {
        downloads = listOf(song) + post
        show()
        text("Post by natgeo").performClick()
        longPress("Two")
        button("Save").performClick()
        assertEquals("save Two", events.last())
        compose.waitForIdle() // or back would still end the selecting
        Espresso.pressBack()
        button("Search").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("natgeo")
        compose.waitUntil(5000) { compose.onAllNodesWithText("A song", substring = true).fetchSemanticsNodes().isEmpty() } // the finding runs beside the drawing
        longPress("Post by natgeo")
        button("Save").performClick()
        assertEquals("save One, Two, Three", events.last())
    }

    @Test fun `grey rows cannot be saved`() {
        downloads = listOf(video.copy(location = null))
        show()
        longPress("A video")
        button("Remove").assertExists()
        button("Save").assertDoesNotExist()
    }
}
