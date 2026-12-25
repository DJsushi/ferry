package dev.gaens.ferry.fetch

import android.app.NotificationManager.INTERRUPTION_FILTER_ALARMS
import android.app.NotificationManager.INTERRUPTION_FILTER_ALL
import android.app.NotificationManager.INTERRUPTION_FILTER_NONE
import android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
import android.app.NotificationManager.INTERRUPTION_FILTER_UNKNOWN
import org.junit.Assert.assertEquals
import org.junit.Test

/** The cases as Android 17 behaved with a real notification; the policies are cut from its own text. */
class QuietTest {
    private val apps = "NotificationManager.Policy[priorityCategories=PRIORITY_CATEGORY_ALARMS,hasPriorityChannels=true,allowPriorityChannels=true,allowSoundFor=]"
    private val noApps = apps.replace("allowPriorityChannels=true", "allowPriorityChannels=false")

    private fun held(filter: Int, override: Boolean, policy: String?) = Quiet(filter, override, policy).holdsBack

    @Test fun `nothing is held back while no mode is on`() {
        for (filter in listOf(INTERRUPTION_FILTER_ALL, INTERRUPTION_FILTER_UNKNOWN)) for (override in listOf(true, false)) {
            assertEquals(false, held(filter, override, apps))
        }
    }

    @Test fun `do not disturb lets only an allowed channel through`() {
        assertEquals(true, held(INTERRUPTION_FILTER_PRIORITY, false, apps))
        assertEquals(false, held(INTERRUPTION_FILTER_PRIORITY, true, apps))
    }

    @Test fun `a mode without apps holds an allowed channel back too`() {
        assertEquals(true, held(INTERRUPTION_FILTER_PRIORITY, true, noApps))
        assertEquals(true, Quiet(INTERRUPTION_FILTER_PRIORITY, true, noApps).blocksAll)
    }

    @Test fun `alarms only and total silence hold everything back`() {
        for (filter in listOf(INTERRUPTION_FILTER_ALARMS, INTERRUPTION_FILTER_NONE)) assertEquals(true, held(filter, true, apps))
    }

    @Test fun `without a policy to read the channel decides`() {
        assertEquals(false, held(INTERRUPTION_FILTER_PRIORITY, true, null))
        assertEquals(true, held(INTERRUPTION_FILTER_PRIORITY, false, null))
    }
}
