package dev.gaens.ferry.view

import android.app.Application
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SeekBarTest {
    @get:Rule val compose = createComposeRule()
    private val media = FakeMedia()
    private val player = Player(ApplicationProvider.getApplicationContext<Application>()) { media }

    @After fun close() = player.close()

    private val bar get() = compose.onNodeWithContentDescription("Position")
    private fun assertSays(text: String) = bar.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text))

    @Test fun `times from an hour on have hours`() =
        assertEquals(listOf("0:00", "0:59", "3:07", "59:59", "1:00:00", "2:03:04"), listOf(0, 59_999, 187_000, 3_599_000, 3_600_000, 7_384_000).map(::time))

    @Test fun `a tap in the middle leads there, and the bar goes on from there`() {
        player.open(Uri.parse("content://song"), false)
        compose.setContent { FerryTheme { SeekBar(player) } }
        bar.assertIsNotEnabled()
        compose.runOnIdle { media.ready() }
        assertSays("0:00 of 3:20")
        bar.performTouchInput { click(center) }
        assertSays("1:40 of 3:20")
        assertEquals(1, media.jumps.size)
        assertEquals(100_000f, media.jumps[0].toFloat(), 1000f)
        compose.runOnIdle { media.arrive(); media.at = 110_000 }
        compose.mainClock.advanceTimeBy(200)
        assertSays("1:50 of 3:20")
    }

    @Test fun `the time follows the finger, and only letting go moves the song`() {
        player.open(Uri.parse("content://song"), false)
        media.ready()
        compose.setContent { FerryTheme { SeekBar(player) } }
        bar.performTouchInput { down(center); moveBy(Offset(viewConfiguration.touchSlop + 1, 0f)); moveTo(centerRight + Offset(100f, 0f)) }
        assertSays("3:20 of 3:20")
        assertTrue(media.jumps.isEmpty())
        bar.performTouchInput { moveTo(center); up() }
        assertSays("${time(media.jumps.single().toInt())} of 3:20")
    }

    @Test fun `a screen reader moves it, also while paused`() {
        player.open(Uri.parse("content://song"), false)
        media.ready()
        player.pause()
        compose.setContent { FerryTheme { SeekBar(player) } }
        bar.performSemanticsAction(SemanticsActions.SetProgress) { it(10_000f) }
        assertSays("0:10 of 3:20")
        assertEquals(listOf("10000"), media.jumps)
    }
}
