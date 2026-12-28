package dev.gaens.ferry.help

import android.app.StatusBarManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.gaens.ferry.MainActivity
import dev.gaens.ferry.R
import dev.gaens.ferry.fetch.Notifications
import dev.gaens.ferry.fetch.Quiet
import dev.gaens.ferry.paste.PasteTile
import dev.gaens.ferry.ui.Motion
import dev.gaens.ferry.ui.setContent

/** The help screen; an activity, so that Android brings its own back gesture. */
class HelpActivity : ComponentActivity() {
    private val motion by lazy { Motion(this) }
    /** Null before Android 8, which has no page for one kind of notification. */
    private var quiet by mutableStateOf<Quiet?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent(motion) {
            HelpScreen(
                quiet, onQuiet = ::openSettings, onBack = ::finish,
                onTile = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ::addTile else null,
                onDone = if (intent.getBooleanExtra(FIRST, false)) ::confirm else null,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        readQuiet()
    }

    /** Do Not Disturb may also be switched in the notification shade, which does not pause Ferry. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) readQuiet()
    }

    private fun readQuiet() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) quiet = Quiet.now(this)
    }

    private fun openSettings() {
        val page = if (quiet?.blocksAll == true) Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)
        else Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName).putExtra(Settings.EXTRA_CHANNEL_ID, Notifications.READY)
        try {
            startActivity(page)
        } catch (e: ActivityNotFoundException) { // some makers leave these pages out
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun confirm() {
        FirstStart(this).confirm()
        startActivity(MainActivity.intent(this))
        finish()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun addTile() = getSystemService(StatusBarManager::class.java).requestAddTileService(
        ComponentName(this, PasteTile::class.java), getString(R.string.tile_name), Icon.createWithResource(this, R.drawable.ic_paste), mainExecutor,
    ) {
        if (it == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) Toast.makeText(this, R.string.tile_there, Toast.LENGTH_SHORT).show()
    }

    @Suppress("DEPRECATION") // its successor needs Android 14
    override fun finish() {
        super.finish()
        if (!motion.enabled) overridePendingTransition(0, 0)
    }

    companion object {
        private const val FIRST = "first"

        fun open(context: Context, motion: Motion) = context.startActivity(
            Intent(context, HelpActivity::class.java).addFlags(if (motion.enabled) 0 else Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )

        /** In place of the list, which comes with "Got it". There is only one, also when a notification has opened the list over it. */
        fun openFirst(context: Context) = context.startActivity(
            Intent(context, HelpActivity::class.java).putExtra(FIRST, true)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }
}
