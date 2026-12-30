package dev.gaens.ferry.recent

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SupportedApp
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The site on the picture and the second line of the rows in the list. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real fonts
class RowLooksTest {
    @get:Rule val compose = createComposeRule()

    private val mp4 = Choice(MediaType.VIDEO, Quality.Height(1080), Format.MP4)
    private val mp3 = Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3)
    private val now = System.currentTimeMillis()

    private fun file(n: Int = 1, choice: Choice = mp4, action: ShareAction = ShareAction.SAVE, site: String = "tiktok.com") =
        Download("$n", "File $n", site, null, choice, action, now - n, "content://$n", "video/mp4", 1, "A post", n)
    private fun Download.gone() = copy(location = null)
    private fun Download.failed() = copy(location = null, failed = Failed(Reason.NO_ANSWER))

    private var downloads by mutableStateOf(emptyList<Download>())
    private fun show(vararg files: Download, fontScale: Float = 1f, direction: LayoutDirection = LayoutDirection.Ltr) {
        downloads = files.toList()
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale), LocalLayoutDirection provides direction) {
                FerryTheme { RecentScreen(downloads, true, {}, {}, {}, { _, _ -> }) }
            }
        }
    }

    private fun row() = compose.onNodeWithText(if (downloads.size == 1) "File 1" else "A post")
    /** The row says [text], and its line has these [icons], from the start to the end. */
    private fun line(text: String, vararg icons: String) {
        row().assertTextContains(text)
        for (icon in listOf("video", "audio", "photo", "saved", "deleted", "cleaned")) compose.onAllNodesWithTag(icon, useUnmergedTree = true).assertCountEquals(if (icon in icons) 1 else 0)
        val places = icons.map { compose.onNodeWithTag(it, useUnmergedTree = true).getUnclippedBoundsInRoot().left }
        assertEquals(places.sorted(), places)
    }
    private fun logo(name: String) = compose.onNodeWithContentDescription(name, useUnmergedTree = true)

    @Test fun `a saved video`() {
        show(file())
        line("Video · 1080p · MP4 · Saved", "video", "saved")
        row().assert(hasContentDescription("TikTok"))
    }

    @Test fun `a sent song has no mark, but a screen reader says it`() {
        show(file(choice = mp3, action = ShareAction.SEND, site = "open.spotify.com"))
        line("Audio · 320k · MP3 · Sent", "audio")
        row().assert(hasContentDescription("Spotify"))
        val saidOnly = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Audio · 320k · MP3 · Sent", useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(saidOnly) }
        val sent = saidOnly.single().layoutInput.text.text.indexOf(" · Sent")
        assertEquals(saidOnly.single().getHorizontalPosition(sent, true), saidOnly.single().getLineRight(0), 1f)
    }

    @Test fun `a photo is called so`() {
        show(file(choice = Options.PHOTO))
        row().assertTextContains("Photo · Saved", substring = true)
        compose.onNodeWithTag("photo", useUnmergedTree = true).assertExists()
    }

    @Test fun `some of nine files were deleted`() {
        show(*(1..9).map { if (it <= 2) file(it).gone() else file(it) }.toTypedArray())
        line("Video · 1080p · MP4 · 2 missing", "video", "deleted")
    }

    @Test fun `a saved video that was deleted in the gallery`() {
        show(file().gone())
        line("Video · 1080p · MP4 · File missing", "video", "deleted")
    }

    @Test fun `a sent video that Ferry cleaned up`() {
        show(file(action = ShareAction.SEND).gone())
        line("Video · 1080p · MP4 · Cleaned up", "video", "cleaned")
    }

    @Test fun `three of nine photos were cleaned up`() {
        show(*(1..9).map { file(it, Options.PHOTO, ShareAction.SEND).run { if (it <= 3) gone() else this } }.toTypedArray())
        row().assertTextContains("Photo · 3 cleaned up", substring = true)
        compose.onNodeWithTag("cleaned", useUnmergedTree = true).assertExists()
    }

    @Test fun `different files in one share have an icon for each type`() {
        show(file(1, Options.PHOTO, ShareAction.SEND), file(2, action = ShareAction.SEND), file(3, Options.PHOTO, ShareAction.SEND))
        line("Video, Photo · Sent", "video", "photo")
    }

    @Test fun `two of five were saved`() {
        show(*(1..5).map { file(it, action = if (it % 2 == 0) ShareAction.SAVE else ShareAction.SEND) }.toTypedArray())
        line("Video · 1080p · MP4 · 2 saved", "video", "saved")
    }

    @Test fun `one of 49 songs failed`() {
        show(*(1..49).map { if (it == 7) file(it, mp3).failed() else file(it, mp3) }.toTypedArray())
        line("1 failed · Audio · 320k · MP3 · Saved", "audio", "saved")
    }

    @Test fun `a site without a logo is named at the start`() {
        show(file(site = "vimeo.com"))
        line("vimeo.com · Video · 1080p · MP4 · Saved", "video", "saved")
        for (app in SupportedApp.entries) compose.onAllNodesWithContentDescription(app.label).assertCountEquals(0)
    }

    private fun corners(direction: LayoutDirection) {
        show(*(1..100).map { file(it, site = "reddit.com") }.toTypedArray(), direction = direction)
        val logo = logo("Reddit").getUnclippedBoundsInRoot()
        val count = compose.onNodeWithTag("count", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("$logo $count", if (direction == LayoutDirection.Ltr) logo.right <= count.left else count.right <= logo.left)
        val middle = row().getUnclippedBoundsInRoot().run { (top + bottom) / 2 }
        assertTrue(logo.top > middle && count.top > middle)
    }

    @Test fun `the logo and a number of three digits stand in the two lower corners`() = corners(LayoutDirection.Ltr)

    @Test fun `also in a language written from right to left`() = corners(LayoutDirection.Rtl)

    @Test fun `rows with a logo and icons are as high as before`() {
        show(file())
        assertEquals(56.dp, row().getUnclippedBoundsInRoot().run { bottom - top })
        downloads = (1..3).map { file(it) }
        assertEquals(56.dp, row().getUnclippedBoundsInRoot().run { bottom - top })
    }

    @Test fun `with large text the line is cut off at its end`() {
        show(*(1..9).map { file(it).run { if (it == 3) failed() else if (it == 4) gone() else this } }.toTypedArray(), fontScale = 2f)
        val lines = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("1 failed · Video · 1080p · MP4 · 1 missing", useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(lines) }
        assertEquals(1, lines.single().lineCount)
        assertTrue(lines.single().isLineEllipsized(0))
    }
}
