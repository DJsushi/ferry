package dev.gaens.ferry.recent

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.delivery.MediaLibrary
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.fetch.Notifications
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.share.ShareAction
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** A finished send or save, and where its file is. */
data class Download(
    /** `MediaItem.id`: the same for every link that leads to the item. */
    val item: String,
    val title: String,
    val site: String,
    val thumbnail: String?,
    val choice: Choice,
    val action: ShareAction,
    /** When it was downloaded or last sent. */
    val used: Long,
    /** A sent file's name in [SentFiles.dir], a saved one's content URI. */
    val location: String,
    val mimeType: String,
    /** The notification id of the job that handed the file over last. */
    val job: Int,
) {
    fun uri(context: Context): Uri =
        if (action == ShareAction.SEND) SentFiles.uri(context, File(SentFiles.dir(context), location)) else Uri.parse(location)
}

/** How long an unused download is remembered, and how much space Ferry's own copies may take. */
data class Limits(val days: Int = 7, val megabytes: Int = 2000) {
    companion object {
        val DAYS = listOf(1, 3, 7, 14, 30)
        val MEGABYTES = listOf(500, 1000, 2000, 5000, 10_000)
    }
}

/** What Ferry downloaded lately: one record per item, choice and action. It owns the sent files. */
class RecentDownloads(
    private val store: DataStore<Preferences>,
    private val sentDir: File,
    private val savedExists: (uri: String) -> Boolean,
    private val cancelNotification: (id: Int) -> Unit,
) {
    /** Last used first. */
    val all: Flow<List<Download>> = store.data.map { it.downloads() }.distinctUntilChanged()
    val limits: Flow<Limits> = store.data.map { it.limits() }.distinctUntilChanged()

    suspend fun add(download: Download, now: Long = System.currentTimeMillis()) = add(listOf(download), now)

    /** Together, so that a clean-up does not take the first ones to make room for the last. */
    suspend fun add(downloads: List<Download>, now: Long = System.currentTimeMillis()) {
        store.edit { prefs -> downloads.forEach { prefs.put(it) } }
        clean(now)
    }

    /** What the job with this notification id handed over last, in the order it was picked. */
    suspend fun handedOver(job: Int): List<Download> = all.first().filter { it.job == job }

    /** The choices [item] is already there in. */
    suspend fun choices(item: String): Set<Choice> = withContext(Dispatchers.IO) {
        store.data.first().downloads(item).filter(::exists).map { it.choice }.toSet()
    }

    /**
     * The download whose file [action] can use, counted as used now; null when there is none.
     * One of the same action goes first. [job] is the notification id of the job that hands it over.
     */
    suspend fun reuse(item: String, choice: Choice, action: ShareAction, job: Int?, now: Long = System.currentTimeMillis()): Download? =
        withContext(Dispatchers.IO) {
            var found: Download? = null
            // In one step, so that a clean-up at the same time either comes first or sees it as just used.
            store.edit { prefs ->
                found = prefs.downloads().filter { it.item == item && it.choice == choice && exists(it) }
                    .sortedByDescending { it.action == action }.firstOrNull()
                    ?.let { it.copy(used = now, job = if (action == ShareAction.SEND && job != null) job else it.job) }
                    ?.also { prefs.put(it) }
            }
            found
        }

    /** Forgets [download] and deletes Ferry's own copy; a saved file stays. */
    suspend fun remove(download: Download) = withContext(Dispatchers.IO) {
        store.edit { it.remove(key(download)) }
        discard(download)
    }

    suspend fun setLimits(limits: Limits, now: Long = System.currentTimeMillis()) {
        store.edit { it[DAYS] = limits.days; it[MEGABYTES] = limits.megabytes }
        clean(now)
    }

    /** Drops what is gone, unused for too long or over the space, and deletes Ferry's own copies of it. */
    suspend fun clean(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        var dropped = emptyList<Download>()
        var kept = emptySet<String>()
        var period = 0L
        store.edit { prefs ->
            val limits = prefs.limits()
            period = limits.days * DAY_MS
            val all = prefs.downloads()
            val current = all.filter { now - it.used <= period && exists(it) }
            var bytes = 0L
            val sent = current.filter { it.action == ShareAction.SEND }
            val tooMuch = sent.filter {
                bytes += File(sentDir, it.location).length()
                it.job != sent.first().job && bytes > limits.megabytes * 1_000_000L // never what was sent last
            }
            val left = current - tooMuch.toSet()
            dropped = all - left.toSet()
            kept = left.filter { it.action == ShareAction.SEND }.map { it.location }.toSet()
            dropped.forEach { prefs.remove(key(it)) }
        }
        dropped.forEach(::discard)
        // Left behind when Ferry died between moving a file and recording it.
        sentDir.listFiles().orEmpty().filter { it.name !in kept && now - it.lastModified() > period }.forEach { it.delete() }
    }

    private fun discard(download: Download) {
        if (download.action != ShareAction.SEND) return
        File(sentDir, download.location).delete()
        cancelNotification(download.job)
    }

    private fun exists(download: Download) =
        if (download.action == ShareAction.SEND) File(sentDir, download.location).exists() else savedExists(download.location)

    companion object {
        private const val DAY_MS = 24 * 3_600_000L
        private val DAYS = intPreferencesKey("days")
        private val MEGABYTES = intPreferencesKey("megabytes")
        private val JSON = ObjectMapper()

        private val Context.store by preferencesDataStore("recent-downloads")
        fun of(context: Context): RecentDownloads {
            val app = context.applicationContext
            return RecentDownloads(app.store, SentFiles.dir(app), { MediaLibrary.exists(app, Uri.parse(it)) }, { Notifications.cancelResult(app, it) })
        }

        private fun key(d: Download) = stringPreferencesKey("${d.action} ${d.choice.encode()} ${d.item}")

        private fun MutablePreferences.put(d: Download) {
            this[key(d)] = JSON.writeValueAsString(mapOf(
                "item" to d.item, "title" to d.title, "site" to d.site, "thumbnail" to d.thumbnail,
                "choice" to d.choice.encode(), "action" to d.action.name, "used" to d.used,
                "location" to d.location, "mimeType" to d.mimeType, "job" to d.job,
            ))
        }

        private fun Preferences.limits() = Limits().let { Limits(this[DAYS] ?: it.days, this[MEGABYTES] ?: it.megabytes) }

        /** All, or those of one [item], which saves reading the others. */
        private fun Preferences.downloads(item: String? = null): List<Download> = asMap().filterKeys { item == null || it.name.endsWith(" $item") }.values.filterIsInstance<String>().mapNotNull { text ->
            runCatching {
                val json = JSON.readTree(text)
                Download(
                    item = json["item"].asText(), title = json["title"].asText(), site = json["site"].asText(),
                    thumbnail = json["thumbnail"].takeUnless { it.isNull }?.asText(),
                    choice = Choice.decode(json["choice"].asText())!!, action = ShareAction.valueOf(json["action"].asText()),
                    used = json["used"].asLong(), location = json["location"].asText(),
                    mimeType = json["mimeType"].asText(), job = json["job"].asInt(),
                )
            }.getOrNull()
        }.sortedByDescending { it.used }
    }
}
