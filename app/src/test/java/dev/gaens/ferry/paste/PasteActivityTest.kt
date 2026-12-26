package dev.gaens.ferry.paste

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class PasteActivityTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val link = "https://www.reddit.com/r/x/comments/1"

    private fun open(copied: ClipData?, check: (ActivityScenario<PasteActivity>) -> Unit) {
        if (copied != null) app.getSystemService(ClipboardManager::class.java).setPrimaryClip(copied)
        ActivityScenario.launch(PasteActivity::class.java).use {
            compose.runOnIdle { focusDialog() }
            check(it)
        }
    }
    private fun field() = compose.onNode(hasSetTextAction())
    private fun assertEmpty(copied: ClipData?) = open(copied) { field().assertTextEquals("Link", "https://…", "") }

    @Test fun `the link is taken out of the copied text`() =
        open(ClipData.newPlainText("", "Look at this $link lol")) { field().assertTextContains(link) }

    @Test fun `a link copied as an address counts too`() = open(ClipData.newRawUri("", Uri.parse(link))) { field().assertTextContains(link) }

    @Test fun `words leave the field empty`() = assertEmpty(ClipData.newPlainText("", "just some words"))

    @Test fun `a picture leaves the field empty`() =
        assertEmpty(ClipData("", arrayOf("image/png"), ClipData.Item(Uri.parse("content://photos/1"))))

    @Test fun `an empty clipboard leaves the field empty`() = assertEmpty(null)

    @Test fun `save and send hand the link to the share entries`() {
        for ((button, entry) in listOf("Save" to "ShareSave", "Send" to "ShareSend")) open(ClipData.newPlainText("", link)) { scenario ->
            compose.onNodeWithText(button).performClick()
            val started = shadowOf(app).nextStartedActivity
            assertEquals("dev.gaens.ferry.$entry", started.component!!.className)
            assertEquals(link, started.getStringExtra(Intent.EXTRA_TEXT))
            scenario.onActivity { assertTrue(it.isFinishing) }
        }
    }
}
