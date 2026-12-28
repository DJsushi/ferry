package dev.gaens.ferry

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Failed
import dev.gaens.ferry.recent.Reason
import dev.gaens.ferry.recent.RecentScreen
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.ui.theme.FerryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config

/** What a tap on a notification shows. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class MainActivityTest {
    @get:Rule val compose = createComposeRule()
    private val tester by lazy { StateRestorationTester(compose) }

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var downloads by mutableStateOf<List<Download>?>(null)
    private var grouped by mutableStateOf(true)
    private var asked by mutableStateOf<Int?>(null)

    /** The first [files] files of the share with this [job]. */
    private fun share(job: Int, files: Int) = List(files) {
        Download("$job-$it", "Photo $job-$it", "instagram.com", null, Options.PHOTO, ShareAction.SAVE, job * 100L - it, "content://$job/$it", "image/jpeg", job, "Post $job", it)
    }

    private fun show() = tester.setContent {
        FerryTheme {
            Tabs(
                recent = { RecentScreen(downloads, grouped, { grouped = it }, {}, {}, { _, _ -> }, asked = asked, onAsked = { asked = null }) },
                settings = { Text("the settings") }, asked = asked,
            )
        }
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()
    private fun back() = compose.onNodeWithContentDescription("Back")
    private fun assertPage(job: Int, files: Int) {
        back().assertExists()
        compose.onNodeWithText("Post $job").assertExists()
        for (i in 0 until files) compose.onNodeWithText("Photo $job-$i").assertExists()
        assertNull("counts once", asked)
    }
    private fun assertList() {
        back().assertDoesNotExist()
        compose.onNodeWithText("Groups").assertExists()
        assertNull("counts once", asked)
    }

    @Test fun `a closed ferry opens the page once it has read the list, and back leads there`() {
        asked = 1
        show()
        assertEquals(1, asked)
        downloads = share(2, 3) + share(1, 9)
        assertPage(1, 9)
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("Post 2").assertExists()
    }

    @Test fun `the page of a running save shows what is there so far`() {
        downloads = share(1, 4)
        show()
        asked = 1
        assertPage(1, 4)
        downloads = share(1, 5)
        assertPage(1, 5)
    }

    @Test fun `a share with a failed item opens its page, and one with nothing else the list`() {
        val failed = share(1, 2)[1].copy(location = null, failed = Failed(Reason.NO_ANSWER))
        downloads = share(1, 1) + failed
        show()
        asked = 1
        assertPage(1, 2)
        Espresso.pressBack()
        downloads = listOf(failed)
        asked = 1
        assertList()
        compose.onNodeWithText("Retry").assertExists()
    }

    @Test fun `a share with one file so far opens the list, which stays when there are more`() {
        downloads = share(1, 1)
        show()
        asked = 1
        assertList()
        downloads = share(1, 2)
        assertList()
    }

    @Test fun `the page opens from the settings and leads back to the list`() {
        downloads = share(1, 2)
        show()
        click("Settings")
        compose.onNodeWithText("the settings").assertExists()
        asked = 1
        assertPage(1, 2)
        compose.onNodeWithText("the settings").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
    }

    @Test fun `a selection ends`() {
        downloads = share(2, 2) + share(1, 2)
        show()
        compose.onNodeWithText("Post 2").performTouchInput { longClick() }
        compose.onNodeWithText("1 selected · 2 files").assertExists()
        asked = 1
        assertPage(1, 2)
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("1 selected · 2 files").assertDoesNotExist()
    }

    @Test fun `it takes the place of another page, also over the list of files`() {
        downloads = share(2, 2) + share(1, 2)
        show()
        click("Post 2")
        asked = 1
        assertPage(1, 2)
        compose.onNodeWithText("Photo 2-0").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
        click("Files")
        asked = 2
        assertPage(2, 2)
        compose.onNodeWithText("Photo 1-0").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("Photo 1-0").assertExists()
    }

    @Test fun `a removed share opens the list at its top, also from another page`() {
        downloads = (40 downTo 1).flatMap { share(it, 2) }
        show()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        compose.onNodeWithText("Post 40").assertDoesNotExist()
        click("Post 1")
        asked = 99
        assertList()
        compose.onNodeWithText("Post 40").assertIsDisplayed()
    }

    @Test fun `turning the screen after going back keeps the list`() {
        downloads = share(1, 2)
        asked = 1
        show()
        assertPage(1, 2)
        Espresso.pressBack()
        tester.emulateSavedInstanceStateRestore()
        assertList()
    }

    @Test fun `each intent asks once`() {
        val started = mutableListOf<ActivityController<MainActivity>>()
        fun start(intent: Intent, state: Bundle? = null) = Robolectric.buildActivity(MainActivity::class.java, intent).create(state).also { started += it }
        val notification = MainActivity.intent(app, 7)
        assertEquals(7, start(notification).get().asked)
        assertNull("turned", start(notification, Bundle()).get().asked)
        val again = Intent(notification).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull("from the recent apps", start(again).get().asked)
        assertEquals("already open", 8, started[0].newIntent(MainActivity.intent(app, 8)).get().asked)
        started.forEach { it.destroy() }
        shadowOf(Looper.getMainLooper()).idle() // or Compose would not draw in later tests
    }
}
