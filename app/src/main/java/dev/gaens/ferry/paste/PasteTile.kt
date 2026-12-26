package dev.gaens.ferry.paste

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** The quick settings tile that opens the paste dialog over the app the user is in. */
class PasteTile : TileService() {
    /** It is no switch, but older Android shows a new tile as switched on. */
    override fun onStartListening() {
        qsTile?.run { state = Tile.STATE_INACTIVE; updateTile() }
    }

    override fun onClick() {
        // A task of its own, or the dialog would bring Ferry or the sheet of a running share with it.
        val dialog = Intent(this, PasteActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Has a locked phone unlocked by itself. After unlockAndRun nothing opened on Android 17.
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, dialog, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated") // its successor needs Android 14
            fun open() = startActivityAndCollapse(dialog)
            if (isLocked) unlockAndRun(::open) else open()
        }
    }
}
