package dev.gaens.ferry.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.resolve.ShareFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SiteDefaults.of(app)
    val defaults = store.all
    val engine = MutableStateFlow(EngineStatus())

    init {
        viewModelScope.launch { readVersion() }
    }

    fun change(default: SiteDefault) = viewModelScope.launch { store.set(default) }

    fun remove(default: SiteDefault) = viewModelScope.launch { store.remove(default.site, default.action) }

    fun updateEngine() = viewModelScope.launch {
        engine.update { it.copy(updating = true, message = null) }
        val message = try {
            if (Engine.update(getApplication())) R.string.update_installed else R.string.update_current
        } catch (e: ShareFailure) {
            Log.w("FerryUpdate", "update failed", e)
            e.messageRes
        }
        readVersion()
        engine.update { it.copy(updating = false, message = message) }
    }

    private suspend fun readVersion() {
        try {
            val version = Engine.version(getApplication())
            engine.update { it.copy(version = version) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FerryUpdate", "no engine version", e)
        }
    }
}
