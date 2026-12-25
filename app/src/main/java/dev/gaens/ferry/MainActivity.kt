package dev.gaens.ferry

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.gaens.ferry.settings.SettingsScreen
import dev.gaens.ferry.settings.SettingsViewModel
import dev.gaens.ferry.ui.theme.FerryTheme

/** Ferry from the launcher: the settings. */
class MainActivity : ComponentActivity() {
    private val model: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val defaults by model.defaults.collectAsState(null)
            val engine by model.engine.collectAsState()
            FerryTheme { SettingsScreen(defaults, engine, model::change, model::remove, model::updateEngine) }
        }
    }
}
