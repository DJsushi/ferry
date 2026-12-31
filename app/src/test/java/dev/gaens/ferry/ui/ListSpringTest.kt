package dev.gaens.ferry.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.recent.Limits
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.settings.AccountStatus
import dev.gaens.ferry.settings.EngineStatus
import dev.gaens.ferry.settings.SettingsScreen
import dev.gaens.ferry.share.ItemList
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The spring at both ends of the list of all items of a link and of the settings. That of the recent downloads is in `BackToTopTest`. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w360dp-h400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real heights of text
class ListSpringTest {
    /** 0 is with animations off. */
    private var slowness = 1f
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>(object : MotionDurationScale { override val scaleFactor get() = slowness })

    private fun show(content: @Composable () -> Unit) = compose.setContent { FerryTheme(content = content) }
    private fun items(count: Int) = show {
        val items = (1..count).map { MediaItem("https://youtu.be/$it", MediaInfo("Part $it,", null, "youtube.com", true, setOf(720), null, null, 60), post = "Series", listed = true) }
        ItemList(true, items, false, emptyList(), { false }, SnackbarHostState(), {}, { _, _ -> }, { _, _ -> }, {})
    }
    private fun settings() = show {
        SettingsScreen(emptyList(), EngineStatus("2026.12.12"), Limits(), {}, {}, {}, {}, true, {}, accounts = Site.entries.map { AccountStatus(it, signedIn = true) })
    }

    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun top(text: String) = compose.onNodeWithText(text, substring = true).getUnclippedBoundsInRoot().top.value
    private fun scroll(screens: Float) {
        list().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, screens * list().fetchSemanticsNode().size.height) }
        compose.waitForIdle()
    }

    /** How far too far the row [text] at an end of the list is, in dp, in each frame there after a swipe that takes so many [millis]. [begin] is how far from that end the list is before, in screens. */
    private fun way(text: String, end: Boolean, begin: Float, millis: Long = 60): List<Float> {
        scroll(if (end) 200f else -200f)
        val rest = top(text)
        scroll(if (end) -begin else begin)
        compose.mainClock.autoAdvance = false
        list().performTouchInput { swipe(center, if (end) topCenter else bottomCenter, millis) }
        val way = mutableListOf<Float>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            val there = list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].run { if (end) value() == maxValue() else value() == 0f }
            if (there) way += if (end) rest - top(text) else top(text) - rest
        }
        compose.mainClock.autoAdvance = true
        assertEquals(rest, top(text))
        return way
    }
    private fun springs(way: List<Float>) = assertTrue("$way", way.max() in 4f..24f && way.min() in -5f..-0.2f)
    private fun still(way: List<Float>) = assertEquals(List(way.size) { 0f }, way.ifEmpty { listOf(Float.NaN) })

    /** At the end, then at the top. */
    private fun bothEnds(first: String, last: String, begin: Float) {
        springs(way(last, true, begin))
        springs(way(first, false, begin))
        for (millis in listOf(1000L, 60L)) {
            still(way(last, true, 0f, millis))
            still(way(first, false, 0f, millis))
        }
        slowness = 0f
        still(way(last, true, begin))
        still(way(first, false, begin))
    }

    @Test fun `all items of a link spring at both ends after a fling, but not under a finger or with animations off`() {
        items(100)
        bothEnds("Part 1,", "Part 100,", 1.5f)
    }

    @Test fun `and so do the settings`() {
        settings()
        bothEnds("No site defaults", "yt-dlp", 0.8f)
    }

    @Test fun `a list that does not fill the screen stays still`() {
        items(3)
        still(way("Part 3,", true, 0f))
        still(way("Part 1,", false, 0f))
    }
}
