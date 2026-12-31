package dev.gaens.ferry.view

import android.app.Application
import android.net.Uri
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.Tabs
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.RecentScreen
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h640dp")
class SongPanelTest {
    @get:Rule val compose = createComposeRule()
    private val made = mutableListOf<FakeMedia>()
    private val player = Player(ApplicationProvider.getApplicationContext<Application>()) { FakeMedia().also { made += it } }
    private var song by mutableStateOf<Download?>(null)
    private val asked = mutableListOf<String>()
    private val songs = listOf("One", "Two").mapIndexed { i, title ->
        Download("$i", "$title and only this very long title that no small screen can show whole", "soundcloud.com", null, Choice(MediaType.AUDIO, Quality.Best, Format.MP3), ShareAction.SAVE, 0, "content://$i", "audio/mpeg", i)
    }

    @After fun close() = player.close()

    private fun show() = compose.setContent {
        FerryTheme {
            Tabs(
                recent = { RecentScreen(songs, false, {}, ::play, {}, { _, _ -> }, song = song?.key, playing = player.playing) }, settings = { Text("the settings") },
                panel = { SongPanel(song, player, { asked += "open ${it.item}" }) { asked += "close"; song = null } },
            )
        }
    }
    private fun play(it: Download) { song = it; player.open(Uri.parse(it.location), false); made.last().ready() }
    private fun button(name: String) = compose.onNodeWithContentDescription(name)
    private fun row(state: String) = compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))

    @Test fun `a song shows in the panel, and its row is marked`() {
        show()
        button("Pause").assertDoesNotExist()
        compose.onNodeWithText("One", substring = true).performClick()
        button("Pause").assertIsDisplayed()
        button("Position").assertIsDisplayed()
        assertTrue(compose.onAllNodes(hasText("One", substring = true)).fetchSemanticsNodes().size == 2)
        row("Playing").assertExists()
        button("Pause").performClick()
        row("Paused").assertExists()
        button("Open in another app").performClick()
        button("Close").performClick()
        button("Position").assertDoesNotExist()
        row("Paused").assertDoesNotExist()
        assertEquals(listOf("open 0", "close"), asked)
    }

    @Test fun `it goes on in the settings`() {
        play(songs[0])
        show()
        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("the settings").assertExists()
        button("Pause").assertIsDisplayed()
        assertTrue(made.single().runs)
    }

    @Test fun `the buttons stand above it`() {
        play(songs[0])
        show()
        fun top(name: String) = button(name).getUnclippedBoundsInRoot()
        assertTrue(top("Paste link").bottom <= top("Close").top)
        compose.onNodeWithText("Two", substring = true).performTouchInput { longClick() }
        assertTrue(top("Send 1").bottom <= top("Close").top)
        assertTrue(made.single().runs)
    }

    @Test fun `at its end it can be played again, and the next song does not come`() {
        play(songs[0])
        show()
        compose.runOnIdle { made.single().end() }
        button("Play again").performClick()
        assertTrue(made.single().runs)
    }

    @Test fun `a song that cannot be played says so`() {
        play(songs[0])
        show()
        compose.runOnIdle { made.single().fail() }
        compose.onNodeWithText("This phone can't play this song").assertIsDisplayed()
        button("Position").assertDoesNotExist()
        button("Open in another app").assertIsDisplayed()
    }

    @Test @Config(fontScale = 2f) fun `every button has its size with the largest text`() {
        play(songs[0])
        show()
        val width = compose.onRoot().getUnclippedBoundsInRoot().right
        for (name in listOf("Pause", "Open in another app", "Close")) {
            compose.onNode(hasContentDescription(name)).assertIsDisplayed().assertWidthIsAtLeast(40.dp).assertHeightIsAtLeast(40.dp)
            assertTrue(button(name).getUnclippedBoundsInRoot().right <= width)
        }
        button("Position").assertWidthIsAtLeast(100.dp)
    }
}
