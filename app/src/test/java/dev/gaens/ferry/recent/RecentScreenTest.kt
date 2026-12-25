package dev.gaens.ferry.recent

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecentScreenTest {
    @get:Rule val compose = createComposeRule()

    private val song = Download("b", "A song", "open.spotify.com", null, Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3), ShareAction.SAVE, 2, "content://b", "audio/mpeg", 0)
    private val video = Download("a", "A video", "reddit.com", null, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4), ShareAction.SEND, 1, "a.mp4", "video/mp4", 0)
    private var downloads by mutableStateOf<List<Download>?>(listOf(song, video))
    private val events = mutableListOf<String>()

    private fun show() = compose.setContent {
        FerryTheme {
            RecentScreen(downloads, { events += "open ${it.item}" }, { events += "send ${it.item}" }, { events += "remove ${it.item}"; downloads = downloads!! - it })
        }
    }

    @Test fun `a save and a send are listed in the given order with their details`() {
        show()
        compose.onNodeWithText("open.spotify.com · Saved", substring = true).assertExists()
        compose.onNodeWithText("Audio · 320k · MP3", substring = true).assertExists()
        compose.onNodeWithText("reddit.com · Sent", substring = true).assertExists()
        compose.onNodeWithText("Video · 720p · MP4", substring = true).assertExists()
        fun top(text: String) = compose.onNodeWithText(text, substring = true).getUnclippedBoundsInRoot().top
        assertTrue(top("A song") < top("A video"))
    }

    @Test fun `open, send and remove act on their own entry`() {
        show()
        compose.onNodeWithText("A video", substring = true).performClick()
        compose.onAllNodesWithContentDescription("Send")[1].performClick()
        compose.onAllNodesWithContentDescription("Remove")[0].performClick()
        assertEquals(listOf("open a", "send a", "remove b"), events)
        compose.onNodeWithText("A song", substring = true).assertDoesNotExist()
        compose.onNodeWithText("A video", substring = true).assertExists()
    }

    @Test fun `the empty state shows only once the list is read`() {
        downloads = null
        show()
        compose.onNodeWithText("Nothing downloaded lately", substring = true).assertDoesNotExist()
        downloads = emptyList()
        compose.onNodeWithText("Nothing downloaded lately", substring = true).assertExists()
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
