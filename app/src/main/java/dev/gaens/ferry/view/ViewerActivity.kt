package dev.gaens.ferry.view

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.recent.openElsewhere
import dev.gaens.ferry.recent.send
import dev.gaens.ferry.recent.tellGone
import dev.gaens.ferry.ui.Motion
import dev.gaens.ferry.ui.setContent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A photo or a video full screen, and the others of its share beside it. Turning the phone does not start it anew, or a video would stop. */
class ViewerActivity : ComponentActivity() {
    private val motion by lazy { Motion(this) }
    internal val player by lazy { Player(this) }
    /** Null while the list is read. */
    private var files by mutableStateOf<List<Download>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dark = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(dark, dark)
        val key = intent.getStringExtra(KEY).orEmpty()
        lifecycleScope.launch {
            val recent = RecentDownloads.of(this@ViewerActivity)
            val found = recent.all.first().viewable(key)
            // A notification may be old.
            if (found.none { it.key == key && recent.isThere(it) }) {
                tellGone(1)
                recent.clean()
                finish()
            } else files = found
        }
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT // with the other one, going back would take two swipes
        setContent(motion) {
            files?.let { files ->
                ViewerScreen(
                    files, files.indexOfFirst { it.key == key }, player, { it.uri(this) }, { readPhoto(this, it.uri(this)) },
                    onBack = ::finish, onSend = { send(listOf(it)) }, onElsewhere = ::openElsewhere,
                    onControls = { if (it) bars.show(WindowInsetsCompat.Type.systemBars()) else bars.hide(WindowInsetsCompat.Type.systemBars()) },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        player.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        player.close()
    }

    @Suppress("DEPRECATION") // its successor needs Android 14
    override fun finish() {
        super.finish()
        if (!motion.enabled) overridePendingTransition(0, 0)
    }

    companion object {
        private const val KEY = "key"

        /** For the photo or video with this [Download.key]. */
        fun intent(context: Context, key: String): Intent = Intent(context, ViewerActivity::class.java).putExtra(KEY, key)

        fun open(activity: Activity, download: Download, motion: Motion) =
            activity.startActivity(intent(activity, download.key).addFlags(if (motion.enabled) 0 else Intent.FLAG_ACTIVITY_NO_ANIMATION))
    }
}
