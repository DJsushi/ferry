package dev.gaens.ferry.settings

import android.view.MotionEvent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Limits
import dev.gaens.ferry.recent.Loss
import dev.gaens.ferry.recent.NO_LIMIT
import dev.gaens.ferry.recent.Space
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowDialog

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val save = SiteDefault("reddit.com", ShareAction.SAVE, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4))
    private val send = SiteDefault("reddit.com", ShareAction.SEND, Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3))
    private var defaults by mutableStateOf(listOf(save, send))
    private var engine by mutableStateOf(EngineStatus("2026.12.12", newer = true))
    private var limits by mutableStateOf(Limits())
    private var space by mutableStateOf<Space?>(null)
    private var updates = 0
    private var animations by mutableStateOf(true)

    private var accounts by mutableStateOf<List<AccountStatus>?>(null)
    private val account get() = accounts?.first()
    private val opened = mutableListOf<Site>()
    private val signedOut = mutableListOf<Site>()

    private var direction by mutableStateOf(LayoutDirection.Ltr)
    private var helped = 0

    private val tester by lazy { StateRestorationTester(compose) }
    /** What lower limits would delete, and those that Ferry looked at for it. */
    private var loss by mutableStateOf<Loss?>(null)
    private val looked = mutableListOf<Limits>()

    private fun show() = tester.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) { FerryTheme {
            SettingsScreen(
                defaults, engine, limits,
                onChange = { new -> defaults = defaults.map { if (it.action == new.action) new else it } },
                onRemove = { defaults = defaults - it },
                onUpdate = { updates++ },
                onLimits = { limits = it },
                animations = animations, onAnimations = { animations = it }, space = space,
                accounts = accounts, onSignIn = { opened += it }, onSignOut = { signedOut += it }, onAsks = { site, asks -> accounts = accounts?.map { if (it.site == site) it.copy(asks = asks) else it } },
                onHelp = { helped++ },
                onLower = { looked += it; loss },
            )
        } }
    }

    @Test fun `the question mark in the corner opens the help`() {
        show()
        for ((direction, right) in listOf(LayoutDirection.Ltr to true, LayoutDirection.Rtl to false)) {
            this.direction = direction
            val button = compose.onNodeWithContentDescription("How Ferry works")
            val (bounds, screen) = button.getUnclippedBoundsInRoot() to compose.onRoot().getUnclippedBoundsInRoot()
            assertEquals(right, bounds.left > screen.right / 2)
            button.performClick()
        }
        assertEquals(2, helped)
    }

    @Test fun `two defaults for one site make one group with a save and a send row`() {
        show()
        compose.onAllNodesWithText("reddit.com").assertCountEquals(1)
        compose.onNodeWithText("Save").assertExists()
        compose.onNodeWithText("Video · 720p · MP4").assertExists()
        compose.onNodeWithText("Send").assertExists()
        compose.onNodeWithText("Audio · 192k · MP3").assertExists()
    }

    @Test fun `no defaults shows the empty state`() {
        defaults = emptyList()
        show()
        compose.onNodeWithText("No site defaults yet", substring = true).assertExists()
    }

    @Test fun `editing a row changes only that default`() {
        show()
        compose.onNodeWithText("Video · 720p · MP4").performClick()
        compose.onNodeWithText("480p").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        assertEquals(listOf(save.copy(choice = save.choice.copy(quality = Quality.Height(480))), send), defaults)
        compose.onNodeWithText("Done").assertDoesNotExist()
    }

    @Test fun `removing a row leaves the other`() {
        show()
        compose.onNodeWithText("Video · 720p · MP4").performClick()
        compose.onNodeWithText("Remove").performClick()
        compose.waitForIdle()
        assertEquals(listOf(send), defaults)
    }

    @Test fun `period and space are set one at a time`() {
        defaults = emptyList()
        show()
        compose.onNodeWithText("1 week").performClick()
        compose.onNodeWithText("3 days").performClick()
        compose.onNodeWithText("2 GB").performClick()
        compose.onNodeWithText("500 MB").performClick()
        compose.waitForIdle()
        assertEquals(Limits(days = 3, megabytes = 500), limits)
        compose.onNodeWithText("3 days").assertExists()
        compose.onNodeWithText("500 MB").assertExists()
    }

    @Test fun `both limits can be turned off`() {
        defaults = emptyList()
        show()
        for (now in listOf("1 week", "2 GB")) {
            compose.onNodeWithText(now).performClick()
            compose.onNode(hasText("No limit") and hasAnyAncestor(isDialog())).performClick()
            compose.waitForIdle()
        }
        assertEquals(Limits(NO_LIMIT, NO_LIMIT), limits)
        compose.onAllNodesWithText("No limit").assertCountEquals(2)
    }

    private fun choose(now: String, new: String) {
        compose.onNodeWithText(now).performClick()
        compose.onNode(hasText(new) and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
    }

    @Test fun `a shorter period asks before it deletes files`() {
        defaults = emptyList()
        loss = Loss(12, 340_000_000)
        show()
        choose("1 week", "1 day")
        compose.onNodeWithText("Delete 12 sent files?").assertExists()
        compose.onNodeWithText("340 MB", substring = true).assertTextContains("only as long as their posts are online", substring = true)
        assertEquals(Limits(), limits)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(Limits(days = 1), limits)
        assertEquals(listOf(Limits(days = 1)), looked)
        compose.onNodeWithText("Delete 12 sent files?").assertDoesNotExist()
        compose.onNodeWithText("1 day").assertExists()
    }

    @Test fun `less space asks too, also for a single file`() {
        defaults = emptyList()
        loss = Loss(1, 500_000_000)
        show()
        choose("2 GB", "1 GB")
        compose.onNodeWithText("Delete 1 sent file?").assertExists()
        compose.onNodeWithText("500 MB", substring = true).assertTextContains("only as long as its post is online", substring = true)
        assertEquals(Limits(), limits)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(Limits(megabytes = 1000), limits)
    }

    @Test fun `cancel, back and a tap beside the question change nothing`() {
        defaults = emptyList()
        loss = Loss(12, 340_000_000)
        show()
        val ways = mapOf(
            "cancel" to { compose.onNodeWithText("Cancel").performClick() },
            "back" to { Espresso.pressBack() },
            "beside" to {
                for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) compose.runOnUiThread {
                    ShadowDialog.getLatestDialog().dispatchTouchEvent(MotionEvent.obtain(0, 0, action, -100f, -100f, 0))
                }
            },
        )
        for ((way, leave) in ways) for ((now, new) in listOf("1 week" to "1 day", "2 GB" to "1 GB")) {
            choose(now, new)
            compose.onNodeWithText("Delete 12 sent files?").assertExists()
            leave()
            compose.waitForIdle()
            compose.onNodeWithText("Delete 12 sent files?").assertDoesNotExist()
            assertEquals(way, Limits(), limits)
            compose.onNodeWithText(now).assertExists()
        }
    }

    @Test fun `a lower limit that deletes nothing asks nothing`() {
        defaults = emptyList()
        show()
        choose("1 week", "1 day")
        assertEquals(Limits(days = 1), limits)
        choose("2 GB", "1 GB")
        assertEquals(Limits(days = 1, megabytes = 1000), limits)
        assertEquals(listOf(Limits(days = 1), limits), looked)
        compose.onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test fun `a higher limit or the same one asks nothing`() {
        defaults = emptyList()
        loss = Loss(12, 340_000_000) // too old since the last clean-up, whatever the user picks
        show()
        choose("1 week", "1 week")
        choose("1 week", "No limit")
        choose("2 GB", "5 GB")
        assertEquals(Limits(NO_LIMIT, 5000), limits)
        assertEquals(emptyList<Limits>(), looked)
        compose.onNodeWithText("Cancel").assertDoesNotExist()
    }

    @Test fun `the question is still there on a turned screen`() {
        defaults = emptyList()
        loss = Loss(12, 340_000_000)
        show()
        choose("1 week", "1 day")
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Delete 12 sent files?").assertExists()
        assertEquals(Limits(), limits)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(Limits(days = 1), limits)
    }

    @Test fun `an open question with nothing left to delete is dropped without an answer`() {
        defaults = emptyList()
        loss = Loss(12, 340_000_000)
        show()
        choose("1 week", "1 day")
        loss = null // all were sent again, or removed, while the user was elsewhere
        tester.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Delete 12 sent files?").assertDoesNotExist()
        assertEquals(Limits(), limits)
        compose.onNodeWithText("1 week").assertExists()
        // A new choice counts as before.
        choose("1 week", "1 day")
        assertEquals(Limits(days = 1), limits)
    }

    @Test fun `the space row shows the limit, what is taken and what is free`() {
        defaults = emptyList()
        space = Space(1_200_000_000, 14_000_000_000)
        show()
        val row = compose.onNodeWithText("Space for sent files")
        row.assertTextContains("2 GB")
        row.assertTextContains("1.2 GB taken · 14 GB free on the phone")
        space = Space(900_000_000, 14_300_000_000)
        row.assertTextContains("900 MB taken", substring = true)
        compose.onNodeWithText("Keep unused sent files for").assertExists()
    }

    @Test fun `animations can be turned off and on again`() {
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Animations"))
        compose.onNodeWithText("Animations").assertIsOn().performClick()
        assertEquals(false, animations)
        compose.onNodeWithText("Animations").assertIsOff().performClick()
        assertEquals(true, animations)
    }

    private fun showAccount(vararg status: AccountStatus) {
        accounts = status.toList()
        defaults = emptyList()
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Appearance"))
    }

    @Test fun `signed out, a tap signs in, and there is no switch`() {
        showAccount(AccountStatus(Site.INSTAGRAM, signedIn = false))
        compose.onNodeWithText("Sign out").assertDoesNotExist()
        compose.onNodeWithText("Ask before using the account").assertDoesNotExist()
        compose.onNodeWithText("Not signed in", substring = true).performClick()
        assertEquals(listOf(Site.INSTAGRAM), opened)
    }

    @Test fun `signed in, the question can be turned off and on again`() {
        showAccount(AccountStatus(Site.INSTAGRAM, signedIn = true))
        compose.onNodeWithText("Signed in").assertExists()
        compose.onNodeWithText("Ask before using the account").assertIsOn().performClick()
        assertEquals(false, account!!.asks)
        compose.onNodeWithText("Ask before using the account").assertIsOff().performClick()
        assertEquals(true, account!!.asks)
        assertEquals(emptyList<Site>(), opened)
    }

    @Test fun `signing out asks first`() {
        showAccount(AccountStatus(Site.INSTAGRAM, signedIn = true))
        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(emptyList<Site>(), signedOut)
        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("may still list it", substring = true).assertExists()
        compose.onNode(hasText("Sign out") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf(Site.INSTAGRAM), signedOut)
        compose.onNodeWithText("Sign out of Instagram?").assertDoesNotExist()
    }

    @Test fun `paused, a tap shows the site, and signing out is still possible`() {
        showAccount(AccountStatus(Site.INSTAGRAM, signedIn = true, paused = true))
        compose.onNodeWithText("Sign out").assertExists()
        compose.onNodeWithText("Paused", substring = true).performClick()
        assertEquals(listOf(Site.INSTAGRAM), opened)
    }

    @Test fun `each site has its own login`() {
        showAccount(AccountStatus(Site.INSTAGRAM, signedIn = true), AccountStatus(Site.X, signedIn = false))
        compose.onAllNodesWithText("Accounts").assertCountEquals(1)
        compose.onNodeWithText("Ask before using the account").performClick()
        assertEquals(listOf(false, true), accounts!!.map { it.asks })
        compose.onNodeWithText("Not signed in", substring = true).performClick()
        assertEquals(listOf(Site.X), opened)
    }

    @Test fun `signing out names the site`() {
        showAccount(AccountStatus(Site.INSTAGRAM, signedIn = false), AccountStatus(Site.X, signedIn = true))
        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("Sign out of X?").assertExists()
        compose.onNode(hasText("Sign out") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf(Site.X), signedOut)
    }

    @Test fun `update now is off unless there is a newer engine`() {
        engine = EngineStatus("2026.12.12")
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Update now"))
        compose.onNodeWithText("Update now").assertIsNotEnabled()
        engine = engine.copy(message = R.string.update_current)
        compose.onNodeWithText("Already the newest version").assertExists()
        engine = engine.copy(newer = true)
        compose.onNodeWithText("Update now").assertIsEnabled()
    }

    @Test fun `update now reports its result and cannot run twice`() {
        show()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Update now"))
        compose.onNodeWithText("yt-dlp 2026.12.12").assertExists()
        compose.onNodeWithText("Update now").performClick()
        assertEquals(1, updates)
        engine = engine.copy(updating = true)
        compose.onNodeWithText("Updating…").assertIsNotEnabled()
        engine = EngineStatus("2026.12.12", message = R.string.update_failed)
        compose.onNodeWithText("Update failed. The current version stays in use.").assertExists()
    }
}
