package dev.gaens.ferry.fetch

import android.app.NotificationManager
import android.content.Context
import android.os.Build

/**
 * What Do Not Disturb, or another of the user's modes, does to "Ready to send" right now: the interruption [filter],
 * whether the user lets the channel [override] it, and the text of the current [policy].
 */
class Quiet(private val filter: Int, val override: Boolean, private val policy: String?) {
    /** The mode that is on lets no app through, allowed or not. */
    val blocksAll get() = when (filter) {
        NotificationManager.INTERRUPTION_FILTER_ALARMS, NotificationManager.INTERRUPTION_FILTER_NONE -> true
        // shortcut: Android offers this only as text; where it words it differently, a mode without apps goes unnoticed
        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> policy.orEmpty().contains("allowPriorityChannels=false")
        else -> false
    }

    /** The notification would not pop up. */
    val holdsBack get() = blocksAll || filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY && !override

    companion object {
        fun now(context: Context): Quiet {
            val manager = context.getSystemService(NotificationManager::class.java)
            return Quiet(
                manager.currentInterruptionFilter,
                Notifications.channels(context).getNotificationChannelCompat(Notifications.READY)?.canBypassDnd() == true,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) manager.consolidatedNotificationPolicy.toString() else null,
            )
        }
    }
}
