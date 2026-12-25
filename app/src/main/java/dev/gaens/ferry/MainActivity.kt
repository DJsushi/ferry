package dev.gaens.ferry

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.viewFile
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Limits
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.recent.RecentScreen
import dev.gaens.ferry.settings.SettingsScreen
import dev.gaens.ferry.settings.SettingsViewModel
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlinx.coroutines.launch

/** Ferry from the launcher: the recent downloads and the settings. */
class MainActivity : ComponentActivity() {
    private val model: SettingsViewModel by viewModels()
    private val recent by lazy { RecentDownloads.of(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val downloads by recent.all.collectAsState(null)
            val limits by recent.limits.collectAsState(Limits())
            val defaults by model.defaults.collectAsState(null)
            val engine by model.engine.collectAsState()
            FerryTheme {
                Tabs(
                    recent = { RecentScreen(downloads, ::open, ::send) { lifecycleScope.launch { recent.remove(listOf(it)) } } },
                    settings = {
                        SettingsScreen(
                            defaults, engine, limits, model::change, model::remove, model::updateEngine,
                            onLimits = { lifecycleScope.launch { recent.setLimits(it) } },
                        )
                    },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { recent.clean() } // a saved file may have been deleted in the gallery
    }

    private fun open(download: Download) = try {
        startActivity(viewFile(download.uri(this), download.mimeType))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_opens, Toast.LENGTH_SHORT).show()
    }

    private fun send(download: Download) {
        lifecycleScope.launch {
            val current = recent.reuse(download.item, download.choice, download.action, null)
            if (current == null) recent.clean() // gone since the list was read
            else startActivity(SentFiles.shareMenu(this@MainActivity, listOf(current.uri(this@MainActivity)), current.mimeType))
        }
    }
}

@Composable
fun Tabs(recent: @Composable () -> Unit, settings: @Composable () -> Unit) {
    var inSettings by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        contentWindowInsets = WindowInsets(0), // each screen has its own top bar
        bottomBar = {
            NavigationBar {
                NavigationBarItem(!inSettings, { inSettings = false }, { Icon(painterResource(R.drawable.ic_recent), null) }, label = { Text(stringResource(R.string.tab_recent)) })
                NavigationBarItem(inSettings, { inSettings = true }, { Icon(painterResource(R.drawable.ic_settings), null) }, label = { Text(stringResource(R.string.tab_settings)) })
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) { if (inSettings) settings() else recent() }
    }
}
