package dev.gaens.ferry.share

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The question before the account is used, in the sheet. */
@RunWith(AndroidJUnit4::class)
class LoginContentTest {
    @get:Rule val compose = createComposeRule()
    private var state by mutableStateOf<SheetState>(SheetState.Loading)
    private val events = mutableListOf<String>()

    private fun show(ask: Ask, site: Site = Site.INSTAGRAM) {
        state = SheetState.Login(ask, site)
        compose.setContent {
            FerryTheme {
                ShareSheet(
                    ShareAction.SAVE, state, { _, _, _ -> }, { events += "cancel" }, { events += "dismiss" },
                    onSignIn = { events += "sign in" }, onTry = { events += "try $it" },
                )
            }
        }
    }

    @Test fun `the question names the risk, and does not call the post private`() {
        show(Ask.TRY)
        compose.onNodeWithText("Try with your Instagram account?").assertExists()
        for (part in listOf("if that can see the post", "can see that the app Ferry opens it, and may restrict or ban", "second account is safer")) {
            compose.onNodeWithText(part, substring = true).assertExists()
        }
        compose.onAllNodesWithText("private", substring = true, ignoreCase = true).assertCountEquals(0)
        compose.onNode(isHeading()).assertExists()
        compose.onNodeWithText("Download").assertDoesNotExist()
    }

    @Test fun `yes tells whether the box is ticked`() {
        show(Ask.TRY)
        compose.onNodeWithText("Don't ask again for Instagram").assertIsOff()
        compose.onNodeWithText("Try").performClick()
        compose.onNodeWithText("Don't ask again for Instagram").performClick().assertIsOn()
        compose.onNodeWithText("Try").performClick()
        assertEquals(listOf("try false", "try true"), events)
    }

    @Test fun `cancel ends the share`() {
        show(Ask.TRY)
        compose.onNodeWithText("Don't ask again for Instagram").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf("dismiss"), events)
    }

    @Test fun `signed out or paused, the button leads to the site's page and there is nothing to tick`() {
        show(Ask.SIGN_IN)
        for ((ask, title, button) in listOf(
            Triple(Ask.SIGN_IN, "Ferry can't read this post without signing in", "Sign in"),
            Triple(Ask.SIGNED_OUT, "You've been signed out of Instagram", "Sign in"),
            Triple(Ask.PAUSED, "Instagram wants your attention", "Open Instagram"),
        )) {
            state = SheetState.Login(ask, Site.INSTAGRAM)
            compose.onNodeWithText(title).assertExists()
            compose.onNodeWithText("Don't ask again for Instagram").assertDoesNotExist()
            compose.onNode(androidx.compose.ui.test.hasText(button) and hasClickAction()).performClick()
        }
        assertEquals(List(3) { "sign in" }, events)
    }

    @Test fun `the question for X names what X has done to other accounts`() {
        show(Ask.TRY, Site.X)
        compose.onNodeWithText("Try with your X account?").assertExists()
        for (part in listOf("X can see that the app Ferry opens it", "has suspended accounts that were only used for reading in other apps", "Use a second account")) {
            compose.onNodeWithText(part, substring = true).assertExists()
        }
        compose.onNodeWithText("Don't ask again for X").assertExists()
        compose.onAllNodesWithText("Instagram", substring = true).assertCountEquals(0)
    }

    @Test fun `signed out of X or paused, the texts name X`() {
        show(Ask.SIGNED_OUT, Site.X)
        compose.onNodeWithText("You've been signed out of X").assertExists()
        state = SheetState.Login(Ask.PAUSED, Site.X)
        compose.onNodeWithText("X wants your attention").assertExists()
        compose.onNodeWithText("Open X").assertExists()
    }
}
