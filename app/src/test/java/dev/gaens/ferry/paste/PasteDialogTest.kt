package dev.gaens.ferry.paste

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowDialog

@RunWith(AndroidJUnit4::class)
class PasteDialogTest {
    @get:Rule val compose = createComposeRule()

    private val link = "https://www.reddit.com/r/x/comments/1"
    private var reads = 0
    private val shared = mutableListOf<Pair<ShareAction, String>>()
    private val tester by lazy { StateRestorationTester(compose) }

    private fun show(copied: String?) {
        tester.setContent { FerryTheme { PasteDialog({ reads++; copied }, { action, text -> shared += action to text }, {}) } }
        compose.runOnIdle { focusDialog() }
    }
    private fun field() = compose.onNode(hasSetTextAction())
    private fun button(name: String) = compose.onNodeWithText(name)

    @Test fun `the copied link is filled in and can be saved or sent`() {
        show(link)
        field().assertTextContains(link)
        button("Save").assertIsEnabled().performClick()
        button("Send").assertIsEnabled().performClick()
        assertEquals(listOf(ShareAction.SAVE to link, ShareAction.SEND to link), shared)
    }

    @Test fun `without a copied link the field waits for one`() {
        show(null)
        field().assertIsFocused()
        button("Save").assertIsNotEnabled()
        button("Send").assertIsNotEnabled()
        field().performTextReplacement(link)
        button("Send").assertIsEnabled()
    }

    @Test fun `words are nothing to save or send`() {
        show(link)
        field().performTextReplacement("just some words")
        button("Save").assertIsNotEnabled()
        button("Send").assertIsNotEnabled()
    }

    @Test fun `changed text survives a rotation, and the clipboard is read once`() {
        show(link)
        field().performTextReplacement("$link/changed")
        tester.emulateSavedInstanceStateRestore()
        compose.runOnIdle { focusDialog() }
        field().assertTextContains("$link/changed")
        assertEquals(1, reads)
    }
}

/** Android gives the focus to a dialog's window, Robolectric does not. */
fun focusDialog() = ShadowDialog.getLatestDialog().window!!.decorView.dispatchWindowFocusChanged(true)
