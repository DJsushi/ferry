package dev.gaens.ferry.view

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
class ViewerActivityTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun `an old notification says that the file is gone and opens nothing`() {
        val activity = Robolectric.buildActivity(ViewerActivity::class.java, ViewerActivity.intent(app, "gone")).setup()
        for (i in 1..100) {
            shadowOf(Looper.getMainLooper()).idle()
            if (activity.get().isFinishing) break
            Thread.sleep(50) // the list is read on another thread
        }
        assertEquals(true, activity.get().isFinishing)
        assertEquals("1 file no longer exists", ShadowToast.getTextOfLatestToast())
        activity.pause().stop().destroy()
    }
}
