package dev.gaens.ferry.settings

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.engine.PrepareWorker
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.resolve.ShareFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SiteDefaults.of(app)
    val defaults = store.all
    val engine = MutableStateFlow(EngineStatus())
    private val accounts = Accounts.of(app)
    /** Null until it is known. */
    val accountStatus = MutableStateFlow<List<AccountStatus>?>(null)

    /** What to save once the user has allowed it. */
    var toSave = emptyList<Download>()

    fun checkAccount() = changeAccount {}

    fun signOut(site: Site) = changeAccount { accounts.signOut(site) }

    fun setAsks(site: Site, asks: Boolean) = changeAccount { accounts.setAsks(site, asks) }

    /** Off the main thread, because the first look at the cookies loads the WebView. */
    private fun changeAccount(change: () -> Unit) {
        viewModelScope.launch {
            accountStatus.value = withContext(Dispatchers.IO) {
                change()
                Site.entries.map { AccountStatus(it, accounts.signedIn(it), accounts.asks(it), accounts.paused(it)) }
            }
        }
    }

    fun change(default: SiteDefault) = viewModelScope.launch { store.set(default) }

    fun remove(default: SiteDefault) = viewModelScope.launch { store.remove(default.site, default.action) }

    /**
     * Reads the installed version, which the daily update may have changed, and asks whether there is
     * a newer one. Without an answer everything stays as it is.
     */
    fun checkEngine() = viewModelScope.launch {
        readVersion()
        val installed = engine.value.version ?: return@launch
        val newest = Engine.newest() ?: return@launch
        engine.update {
            val newer = Engine.isNewer(newest, installed)
            if (it.updating) it else it.copy(newer = newer, message = if (newer) null else R.string.update_current)
        }
    }

    fun updateEngine() = viewModelScope.launch {
        engine.update { it.copy(updating = true, message = null) }
        var newer = false
        val message = try {
            if (Engine.update(getApplication())) R.string.update_installed.also { PrepareWorker.start(getApplication()) } else R.string.update_current
        } catch (e: ShareFailure) {
            Log.w("FerryUpdate", "update failed", e)
            newer = true
            e.messageRes
        }
        readVersion()
        engine.update { it.copy(newer = newer, updating = false, message = message) }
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
