package dev.gaens.ferry.defaults

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.share.ShareAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class SiteDefault(val site: String, val action: ShareAction, val choice: Choice)

/** The choices that skip the sheet, one per site and action; the two actions never share one. */
class SiteDefaults(private val store: DataStore<Preferences>) {
    /** Ordered by site, Save before Send. */
    val all: Flow<List<SiteDefault>> = store.data.map { prefs ->
        prefs.asMap().mapNotNull { (key, value) ->
            val (action, site) = key.name.split(" ", limit = 2)
            Choice.decode(value as String)?.let { SiteDefault(site, ShareAction.valueOf(action), it) }
        }.sortedWith(compareBy({ it.site }, { it.action }))
    }

    suspend fun get(site: String, action: ShareAction): Choice? =
        store.data.first()[key(site, action)]?.let(Choice::decode)

    suspend fun set(default: SiteDefault) {
        store.edit { it[key(default.site, default.action)] = default.choice.encode() }
    }

    suspend fun remove(site: String, action: ShareAction) {
        store.edit { it.remove(key(site, action)) }
    }

    private fun key(site: String, action: ShareAction) = stringPreferencesKey("$action $site")

    companion object {
        private val Context.store by preferencesDataStore("site-defaults")
        fun of(context: Context) = SiteDefaults(context.applicationContext.store)
    }
}
