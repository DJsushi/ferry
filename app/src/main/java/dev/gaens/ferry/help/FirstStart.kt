package dev.gaens.ferry.help

import android.content.Context
import androidx.core.content.edit

/** Whether the help has to come before the list: on a new installation, until the user confirmed it. */
class FirstStart(private val context: Context) {
    // Not a DataStore: the answer is needed before anything is drawn.
    private val prefs = context.getSharedPreferences("help", Context.MODE_PRIVATE)

    /** Settled by the first look, because every update changes what tells a new installation. */
    val due: Boolean
        get() {
            if (DUE !in prefs) {
                val ferry = context.packageManager.getPackageInfo(context.packageName, 0)
                prefs.edit { putBoolean(DUE, ferry.firstInstallTime == ferry.lastUpdateTime) }
            }
            return prefs.getBoolean(DUE, false)
        }

    fun confirm() = prefs.edit { putBoolean(DUE, false) }

    private companion object {
        const val DUE = "due"
    }
}
