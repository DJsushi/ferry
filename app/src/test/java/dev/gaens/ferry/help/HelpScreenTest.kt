package dev.gaens.ferry.help

import android.app.NotificationManager.INTERRUPTION_FILTER_ALL
import android.app.NotificationManager.INTERRUPTION_FILTER_NONE
import android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.fetch.Quiet
import dev.gaens.ferry.share.SupportedApp
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class HelpScreenTest {
    @get:Rule val compose = createComposeRule()

    private var quiet by mutableStateOf<Quiet?>(Quiet(INTERRUPTION_FILTER_ALL, false, null))
    private val events = mutableListOf<String>()
    private var onTile: (() -> Unit)? = null
    private var onDone: (() -> Unit)? = null

    private fun show() = compose.setContent { FerryTheme { HelpScreen(quiet, { events += "settings" }, { events += "back" }, onTile, onDone) } }
    private fun text(text: String) = compose.onNodeWithText(text, substring = true)

    @Test fun `it tells the two entries apart and what does not work`() {
        show()
        text("“Ferry Save” to keep the file on your phone, or “Ferry Send” to pass it on").assertExists()
        text("They only work on Instagram and X, and only after you sign in").assertExists()
        text("Private ones and stories only after you sign in").assertExists()
        text("finds the same song on YouTube Music").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(listOf("back"), events)
    }

    @Test fun `at the first start a button leads on, and there is no arrow`() {
        onDone = { events += "done" }
        show()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        compose.onNodeWithText("Got it").performClick()
        assertEquals(listOf("done"), events)
    }

    @Test fun `opened by hand it has no such button`() {
        show()
        compose.onNodeWithText("Got it").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back").assertExists()
    }

    @Test @Config(qualifiers = "w360dp-h640dp") fun `the button is always in sight and covers nothing at the end`() {
        RuntimeEnvironment.setFontScale(2f)
        onDone = {}
        show()
        val button = compose.onNodeWithText("Got it")
        button.assertIsDisplayed()
        val top = button.getUnclippedBoundsInRoot().top
        assertTrue("$top", top > 500.dp)
        repeat(40) { compose.onRoot().performTouchInput { swipeUp(centerY, 0f) } }
        button.assertIsDisplayed()
        assertEquals(top, button.getUnclippedBoundsInRoot().top)
        val end = text("From other sites Ferry gets what everyone can see").getUnclippedBoundsInRoot().bottom
        assertTrue("$end is above $top", end < top && end > top - 100.dp)
    }

    @Test fun `the examples offer nothing to press`() {
        show()
        // Only the way back and the row about Do Not Disturb.
        compose.onAllNodes(hasClickAction()).assertCountEquals(2)
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)).assertCountEquals(0)
        text("lena").assertDoesNotExist()
    }

    @Test fun `each supported app has a row, read out once and without its icon`() {
        show()
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(9, SupportedApp.entries.size)
        for (app in SupportedApp.entries) compose.onNode(hasTextExactly(app.label, context.getString(app.works))).assertExists().assertHasNoClickAction()
        compose.onNode(hasText("TikTok") and hasText("Photo posts don't work", substring = true)).assertExists()
        compose.onNode(hasText("Spotify") and hasText("Songs, albums, public playlists", substring = true)).assertExists()
        text("Ferry is not connected with these apps").assertExists()
        // Only the way back has a description.
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)).assertCountEquals(1)
    }

    @Test fun `each icon stands between the name and the first line below, however long the text is`() {
        show()
        val icons = compose.onAllNodesWithTag("icon", useUnmergedTree = true)
        SupportedApp.entries.forEachIndexed { i, app ->
            val name = compose.onNode(hasTextExactly(app.label), useUnmergedTree = true).getUnclippedBoundsInRoot()
            val icon = icons[i].getUnclippedBoundsInRoot()
            // The name is 24 dp high and a line of the text 20 dp.
            assertEquals(app.label, name.top.value + 22, (icon.top + icon.bottom).value / 2, 1f)
        }
    }

    @Test fun `it says how to paste a link that cannot be shared`() {
        show()
        text("tap “Paste link” in Ferry").assertExists()
    }

    @Test fun `a tap on the row adds the tile`() {
        onTile = { events += "tile" }
        show()
        text("Paste from quick settings").performScrollTo().performClick()
        assertEquals(listOf("tile"), events)
    }

    @Test fun `on older android the tile is added by hand`() {
        show()
        text("tap the pencil and drag it").assertExists().assertHasNoClickAction()
    }

    @Test fun `the row follows do not disturb and opens the settings`() {
        show()
        text("Don't pop up").performScrollTo().performClick()
        assertEquals(listOf("settings"), events)
        quiet = Quiet(INTERRUPTION_FILTER_PRIORITY, true, null)
        text("“Ready to send” pops up").assertExists()
        quiet = Quiet(INTERRUPTION_FILTER_NONE, true, null)
        text("blocks all apps").assertExists()
        quiet = null
        text("Do Not Disturb").assertDoesNotExist()
    }
}
