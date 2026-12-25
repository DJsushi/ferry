package dev.gaens.ferry.ui

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MotionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun android(scale: Float) = Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, scale)

    @Test fun `animations run at Android's speed until they are turned off`() {
        android(0.5f)
        val motion = Motion(context)
        assertTrue(motion.enabled)
        assertEquals(0.5f, motion.scaleFactor)
        motion.enabled = false
        assertEquals(0f, motion.scaleFactor)
    }

    @Test fun `the setting outlives a restart`() {
        Motion(context).enabled = false
        assertFalse(Motion(context).enabled)
    }

    @Test fun `animations removed in Android's settings stay off`() {
        android(0f)
        assertEquals(0f, Motion(context).scaleFactor)
    }
}
