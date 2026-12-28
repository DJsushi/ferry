package dev.gaens.ferry.help

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Looper
import android.view.ViewGroup
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

/** Whether the help comes before the list. */
@RunWith(AndroidJUnit4::class)
class FirstStartTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun installed(first: Long, last: Long) = shadowOf(app.packageManager).getInternalMutablePackageInfo(app.packageName).run { firstInstallTime = first; lastUpdateTime = last }
    private val started = mutableListOf<ActivityController<*>>()
    private fun open(intent: Intent) = Robolectric.buildActivity(MainActivity::class.java, intent).create().also { started += it }
    private fun start(): Activity = open(MainActivity.intent(app)).get()

    /** What Compose still has posted would keep it from ever posting again, in the tests after this one too. */
    @After fun finishDrawing() {
        started.forEach { it.destroy() }
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** Ferry shows its help and nothing of the list, not even for a moment. */
    private fun assertHelp(start: Activity) {
        assertEquals(HelpActivity::class.java.name, shadowOf(start).nextStartedActivity.component!!.className)
        assertTrue(start.isFinishing)
        assertNull("nothing was drawn", start.findViewById<ViewGroup>(android.R.id.content).getChildAt(0))
    }
    private fun assertList(start: Activity) {
        assertNull(shadowOf(start).nextStartedActivity)
        assertFalse(start.isFinishing)
    }

    @Test fun `a new installation begins with the help until it is confirmed`() {
        installed(5, 5)
        assertHelp(start())
        assertHelp(start()) // left with back
        FirstStart(app).confirm()
        assertList(start())
    }

    @Test fun `an update goes straight to the list`() {
        installed(5, 9)
        assertList(start())
    }

    @Test fun `an update after the first look changes nothing`() {
        installed(5, 5)
        assertHelp(start())
        installed(5, 9)
        assertHelp(start())
        FirstStart(app).confirm()
        installed(5, 12)
        assertList(start())
    }

    @Test fun `a notification opens its share and leaves the help to the launcher`() {
        installed(5, 5)
        val open = open(MainActivity.intent(app, 7))
        assertList(open.get())
        installed(5, 9) // the first look counts
        open.newIntent(MainActivity.intent(app, 8))
        assertList(open.get())
        open.newIntent(MainActivity.intent(app))
        assertEquals(HelpActivity::class.java.name, shadowOf(open.get()).nextStartedActivity.component!!.className)
        assertTrue(open.get().isFinishing)
    }
}
