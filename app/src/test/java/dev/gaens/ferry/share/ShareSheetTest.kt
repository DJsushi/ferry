package dev.gaens.ferry.share

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.spotify.YtMusicSong
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareSheetTest {
    @get:Rule val compose = createComposeRule()

    private val spotifyLink = SharedLink.parse("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC")!!
    private val rickItem = MediaItem(
        url = "https://music.youtube.com/watch?v=lYBUbBu4W08",
        info = MediaInfo(
            title = "Never Gonna Give You Up", thumbnail = null, site = "open.spotify.com", hasVideo = true,
            heights = setOf(1080), audioCodec = "opus", videoCodec = "vp9",
        ),
        spotify = SpotifyTrack("Never Gonna Give You Up", listOf("Rick Astley"), "Whenever You Need Somebody", "1987-11-12", 214, null),
        match = YtMusicSong("lYBUbBu4W08", "Never Gonna Give You Up", listOf("Rick Astley"), "Whenever You Need Somebody", 214),
    )

    /** The sheet as ShareActivity shows it, driven by a view model with the given resolver. */
    private fun showSheet(model: ShareViewModel, onConfirm: (Choice, Boolean) -> Unit = { _, _ -> }, onDismiss: () -> Unit = {}) {
        compose.setContent {
            val state by model.state.collectAsState()
            FerryTheme { ShareSheet(ShareAction.SAVE, state, onConfirm, onDismiss) }
        }
    }

    @Test fun `spotify track previews the matched youtube music song, audio only`() {
        val model = ShareViewModel { listOf(rickItem) }
        model.start(spotifyLink)
        showSheet(model)

        compose.onNodeWithText("Never Gonna Give You Up").assertExists()
        compose.onNodeWithText("Rick Astley · YouTube Music").assertExists()
        compose.onNodeWithText("Video").assertDoesNotExist()
        compose.onNodeWithText("Download").assertIsEnabled()
    }

    @Test fun `button stays disabled while the link is read`() {
        val answer = CompletableDeferred<List<MediaItem>>()
        val model = ShareViewModel { answer.await() }
        model.start(spotifyLink)
        showSheet(model)

        compose.onNodeWithText("Download").assertIsNotEnabled()
        answer.complete(listOf(rickItem))
        compose.onNodeWithText("Download").assertIsEnabled()
    }

    private fun assertDismissStartsNoFetch(dismiss: () -> Unit) {
        var confirmed: Choice? = null
        var dismissed = 0
        showSheet(ShareViewModel { listOf(rickItem) }.apply { start(spotifyLink) }, { c, _ -> confirmed = c }, { dismissed++ })
        compose.onNodeWithText("Download").assertIsEnabled()

        dismiss()
        compose.waitForIdle()

        assertEquals(1, dismissed)
        assertNull(confirmed)
    }

    @Test fun `back dismisses without starting a fetch`() = assertDismissStartsNoFetch { Espresso.pressBack() }

    @Test fun `swipe down dismisses without starting a fetch`() =
        assertDismissStartsNoFetch { compose.onNodeWithText("Rick Astley · YouTube Music").performTouchInput { swipeDown() } }

}
