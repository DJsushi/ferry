package dev.gaens.ferry

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity

enum class ShareAction { SAVE, SEND }

/**
 * Share target behind the "Ferry Save" and "Ferry Send" aliases. The alias the user picked
 * fixes the action; the activity floats over the sharing app.
 */
class ShareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = if (intent.component?.className?.endsWith(".ShareSend") == true) ShareAction.SEND else ShareAction.SAVE
        val link = SharedLink.parse(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        Log.i(TAG, "action=$action link=$link")
        when (link?.kind) {
            null -> return close(R.string.no_link_found)
            SharedLink.Kind.SpotifyCollection -> return close(R.string.collections_not_supported)
            else -> finish() // shortcut: the sheet (tasks 5.x) replaces this
        }
    }

    private fun close(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    private companion object {
        const val TAG = "FerryShare"
    }
}
