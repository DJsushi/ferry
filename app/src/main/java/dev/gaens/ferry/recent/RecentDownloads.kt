package dev.gaens.ferry.recent

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** A finished send or save, and where its file is, or was. */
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
    /** A sent file's name in [SentFiles.dir], a saved one's content URI. Null once the file is gone, which is final. */
    val location: String?,
    val mimeType: String,
    /** The notification id of the job that handed the file over last. */
    val job: Int,
    /** The title of the post or playlist it came with. */
    val post: String? = null,
    /** Its place among the files of [job]. */
    val place: Int = 0,
    /** `FetchTarget.song` of what the file was made from. */
    val song: String? = null,
    /** Further ids that led to the same song. */
    val others: List<String> = emptyList(),
    /** Leads to the item alone where a playlist told its page, else the same as [shared]. Entries of older versions have none of these four. */
    val link: String? = null,
    /** The link it came with, without tracking parameters. */
    val shared: String? = null,
    val artist: String? = null,
    /** When it was downloaded for the first time. */
    val first: Long? = null,
    /** The choice in the sheet, where [choice] had to be another one: a video may have no 1080p. */
    val asked: Choice? = null,
) {
    val ids get() = listOf(item) + others

    val gone get() = location == null

    /** One record per item, choice and action. */
    val key get() = (if (gone) GONE else "") + "$action ${choice.encode()} $item"

    fun uri(context: Context): Uri =
        if (action == ShareAction.SEND) SentFiles.uri(context, File(SentFiles.dir(context), location!!)) else Uri.parse(location)
}

/** Begins the key of an entry whose file is gone, so that nobody takes it for a file. */
private const val GONE = "gone "

/** The files of each share together, in the order they were picked; the share used last goes first. */
fun List<Download>.groups(): List<List<Download>> = groupBy { it.job }.values.map { files -> files.sortedBy { it.place } }

/** When one of these files was used last. */
fun List<Download>.used() = maxOf { it.used }

/** What to share to get these again: the item's own link for one, the link of the whole share for several. Null for what an older version downloaded. */
fun List<Download>.link(): String? = if (size == 1) this[0].link else firstNotNullOfOrNull { it.shared }

/** What the user did with them. A send may include files that were saved before, a save has only saved ones. */
fun List<Download>.action() = if (any { it.action == ShareAction.SEND }) ShareAction.SEND else ShareAction.SAVE

/** For [Limits]. A number like the others, so that nothing has to ask for it. */
const val NO_LIMIT = Int.MAX_VALUE

private const val DAY_MS = 24 * 3_600_000L

/** How long Ferry keeps its own copy of a sent file that is not used, and how much space all of them may take. */
data class Limits(val days: Int = 7, val megabytes: Int = 2000) {
    /** How long to keep what only saves time or is left over, in milliseconds: a month at most. */
    val spare get() = minOf(days, 30) * DAY_MS

    companion object {
        val DAYS = listOf(1, 3, 7, 14, 30, NO_LIMIT)
        val MEGABYTES = listOf(500, 1000, 2000, 5000, 10_000, NO_LIMIT)
    }
}

/** What Ferry's copies of sent files take, and what is left on the phone, in bytes. */
data class Space(val taken: Long, val free: Long)

/** What Ferry downloaded: one record per item, choice and action, until the user removes it. It owns the sent files. */
class RecentDownloads(
    private val store: DataStore<Preferences>,
    private val sentDir: File,
    private val savedExists: (uri: String) -> Boolean,
    private val cancelNotification: (id: Int) -> Unit,
) {
    /** Every file, last used first. */
    val all: Flow<List<Download>> = store.data.map { it.downloads() }.distinctUntilChanged()
    /**
     * For the list only: [all] and, in their places, the entries whose file is gone. With them comes the state of [other], and
     * no entry is missing that was recorded before that state.
     */
    fun <T> entriesWith(other: StateFlow<T>): Flow<Pair<List<Download>, T>> = flow {
        var read: Preferences? = null
        var entries = emptyList<Download>()
        combine(store.data, other) { _, _ -> }.conflate().collect {
            val state = other.value // before the entries, which are then as new or newer
            val prefs = store.data.first()
            if (prefs != read) entries = prefs.entries()
            read = prefs
            emit(entries to state)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default) // there may be thousands
    val limits: Flow<Limits> = store.data.map { it.limits() }.distinctUntilChanged()

    /** Counts the clean-ups: they delete files after the list has changed. */
    private val cleaned = MutableStateFlow(0)
    val space: Flow<Space> = combine(store.data, cleaned) { prefs, _ ->
        Space(prefs.downloads().filter { it.action == ShareAction.SEND }.sumOf { File(sentDir, it.location!!).length() }, sentDir.parentFile!!.usableSpace)
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    /** Whether the list shows one row per share. */
    val grouped: Flow<Boolean> = store.data.map { it[GROUPED] ?: true }.distinctUntilChanged()

    suspend fun setGrouped(grouped: Boolean) {
        store.edit { it[GROUPED] = grouped }
    }

    suspend fun add(download: Download, now: Long = System.currentTimeMillis()) = add(listOf(download), now)

    /**
     * Together, so that a clean-up does not take the first ones to make room for the last. [action] is what the user
     * chose, if that is not the files' own: a send may hand over saved ones.
     */
    suspend fun add(downloads: List<Download>, now: Long = System.currentTimeMillis(), action: ShareAction? = null) {
        store.edit { prefs -> downloads.forEach { prefs.put(it, action ?: it.action) } }
        clean(now)
    }

    /** One item of a job that goes on; unlike [add] without a clean-up, which looks for every listed file. */
    suspend fun record(download: Download) {
        store.edit { it.put(download) }
    }

    /** What the job with this notification id handed over last, in the order it was picked. */
    suspend fun handedOver(job: Int): List<Download> = all.first().filter { it.job == job }

    /** The choices [item] is already there in. */
    suspend fun choices(item: String): Set<Choice> = choices(setOf(item))[item].orEmpty()

    /** The same for many [items] at once; those of which there is no file are left out. */
    suspend fun choices(items: Set<String>): Map<String, Set<Choice>> = withContext(Dispatchers.IO) {
        store.data.first().downloads(items).filter(::exists).byItem(items) { setOf(it.choice) }
    }

    /**
     * The choices in which the list has each of these [items], also those without a file: what came out, and what was asked for. For a save only
     * saved ones, as a sent file is not in the phone's library. Items without any are left out.
     */
    suspend fun done(items: Set<String>, action: ShareAction): Map<String, Set<Choice>> = withContext(Dispatchers.IO) {
        val prefs = store.data.first()
        (prefs.downloads(items) + prefs.records(gone = true, items)).filter { action == ShareAction.SEND || it.action == ShareAction.SAVE }
            .byItem(items) { setOfNotNull(it.choice, it.asked) }
    }

    /**
     * The download whose file [action] can use, counted as used now; null when there is none.
     * One of the same action goes first. [job] is the notification id of the job that hands it over.
     * Without one for [item], a file of the same [song] does, which then counts as [item]'s too.
     */
    suspend fun reuse(item: String, choice: Choice, action: ShareAction, job: Int?, now: Long = System.currentTimeMillis(), song: String? = null): Download? =
        withContext(Dispatchers.IO) {
            var found: Download? = null
            // In one step, so that a clean-up at the same time either comes first or sees it as just used.
            store.edit { prefs ->
                val there = prefs.downloads().filter { it.choice == choice && (item in it.ids || song != null && it.song == song) && exists(it) }
                    .sortedByDescending { it.action == action }
                found = (there.find { item in it.ids } ?: there.firstOrNull())
                    ?.let { it.copy(used = now, job = if (job != null && (action == ShareAction.SEND || it.action == action)) job else it.job, others = (it.ids + item).distinct().drop(1)) }
                    ?.also { prefs.write(it) }
            }
            found
        }

    /**
     * Forgets [downloads] at once, then deletes Ferry's own copies unless [undone] says that the user
     * took it back; saved files stay. A cancel while waiting for that answer counts as a no.
     */
    suspend fun remove(downloads: List<Download>, undone: suspend () -> Boolean = { false }) {
        // Not to be stopped halfway: a record without its file, or a file without its record, would stay.
        var before = emptySet<String>()
        withContext(NonCancellable) {
            store.edit { prefs ->
                before = prefs.asMap().keys.map { it.name }.toSet()
                // Its file may have gone since the list was read.
                downloads.forEach { prefs.remove(key(it)); prefs.remove(key(it.copy(location = null))) }
            }
        }
        var gone = downloads
        try {
            if (undone()) withContext(NonCancellable) {
                store.edit { prefs ->
                    // One that was downloaded again meanwhile has a new record and a file of its own. Any choice makes an entry without a file needless.
                    val (replaced, back) = downloads.partition { d ->
                        if (d.gone) prefs.records(gone = false, d.ids.toSet()).any { it.action == d.action && it.key !in before } else key(d) in prefs
                    }
                    back.forEach { prefs.write(it) }
                    gone = replaced
                }
            }
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { gone.forEach(::discard) }
        }
    }

    suspend fun setLimits(limits: Limits, now: Long = System.currentTimeMillis()) {
        store.edit { it[DAYS] = limits.days; it[MEGABYTES] = limits.megabytes }
        clean(now)
    }

    /** Deletes Ferry's own copies that are unused for too long or over the space. Entries whose file is gone, by this or otherwise, stay without it. */
    suspend fun clean(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        var lost = emptyList<Download>()
        var kept = emptySet<String?>()
        var spare = 0L
        store.edit { prefs ->
            val limits = prefs.limits()
            val period = limits.days * DAY_MS
            spare = limits.spare
            val all = prefs.downloads()
            val current = all.filter { (it.action == ShareAction.SAVE || now - it.used <= period) && exists(it) }
            var bytes = 0L
            val sent = current.filter { it.action == ShareAction.SEND }
            val tooMuch = sent.filter {
                bytes += File(sentDir, it.location!!).length()
                it.job != sent.first().job && bytes > limits.megabytes * 1_000_000L // never what was sent last
            }
            val left = current - tooMuch.toSet()
            lost = all - left.toSet()
            kept = left.filter { it.action == ShareAction.SEND }.map { it.location }.toSet()
            lost.forEach { prefs.remove(key(it)); prefs.write(it.copy(location = null)) }
        }
        lost.forEach(::discard)
        // Left behind when Ferry died between moving a file and recording it.
        sentDir.listFiles().orEmpty().filter { it.name !in kept && now - it.lastModified() > spare }.forEach { it.delete() }
        cleaned.update { it + 1 }
    }

    private fun discard(download: Download) {
        if (download.action != ShareAction.SEND || download.location == null) return
        File(sentDir, download.location).delete()
        cancelNotification(download.job)
    }

    private fun exists(download: Download) =
        if (download.action == ShareAction.SEND) File(sentDir, download.location!!).exists() else savedExists(download.location!!)

    companion object {
        private val DAYS = intPreferencesKey("days")
        private val MEGABYTES = intPreferencesKey("megabytes")
        private val GROUPED = booleanPreferencesKey("grouped")
        private val JSON = ObjectMapper()

        private val Context.store by preferencesDataStore("recent-downloads")
        fun of(context: Context): RecentDownloads {
            val app = context.applicationContext
            return RecentDownloads(app.store, SentFiles.dir(app), { MediaLibrary.exists(app, Uri.parse(it)) }, { Notifications.cancelResult(app, it) })
        }

        private fun key(d: Download) = stringPreferencesKey(d.key)

        /** Records a file. Its entry from before, and those of the same item and [action] without a file, make room and leave it what only they know. */
        private fun MutablePreferences.put(d: Download, action: ShareAction = d.action) {
            val gone = records(gone = true, d.ids.toSet()).filter { it.action == action }
            gone.forEach { remove(key(it)) }
            val before = gone + listOfNotNull(this[key(d)]?.let(::read))
            write(if (before.isEmpty()) d else d.copy(
                others = (d.others + before.flatMap { it.ids }).distinct() - d.item,
                first = before.map { it.first ?: 0 }.min().takeIf { it > 0 }, // unknown if one of them has none
                asked = d.asked ?: before.find { it.choice == d.choice }?.asked,
            ))
        }

        private fun MutablePreferences.write(d: Download) {
            this[key(d)] = JSON.writeValueAsString(listOfNotNull(
                "item" to d.item, "title" to d.title, "site" to d.site, "thumbnail" to d.thumbnail,
                "choice" to d.choice.encode(), "action" to d.action.name, "used" to d.used,
                d.location?.let { "location" to it }, "mimeType" to d.mimeType, "job" to d.job,
                "post" to d.post, "place" to d.place, "song" to d.song, "others" to d.others,
                "link" to d.link, "shared" to d.shared, "artist" to d.artist, "first" to d.first,
                d.asked?.let { "asked" to it.encode() },
            ).toMap())
        }

        private fun Preferences.limits() = Limits().let { Limits(this[DAYS] ?: it.days, this[MEGABYTES] ?: it.megabytes) }

        private fun Preferences.entries() = (records(gone = false) + records(gone = true)).sortedByDescending { it.used }

        private fun Preferences.downloads(items: Set<String>? = null) = records(gone = false, items)

        /** The [choices] for each of the [items]. */
        private fun List<Download>.byItem(items: Set<String>, choices: (Download) -> Set<Choice>): Map<String, Set<Choice>> =
            flatMap { d -> d.ids.filter(items::contains).map { it to choices(d) } }.groupBy({ it.first }, { it.second }).mapValues { it.value.flatten().toSet() }

        /** The item of a [Download.key], which stands after the action and the three words of the choice. */
        private fun itemOf(key: String) = key.removePrefix(GONE).split(" ", limit = 5).last()

        /** All, or those of some [items], which saves reading the others. */
        private fun Preferences.records(gone: Boolean, items: Set<String>? = null): List<Download> = asMap().filter { (key, text) ->
            key.name.startsWith(GONE) == gone && (items == null || itemOf(key.name) in items || text is String && "\"others\":[\"" in text)
        }.values.filterIsInstance<String>().mapNotNull(::read).filter { it.gone == gone && (items == null || it.ids.any(items::contains)) }.sortedByDescending { it.used }

        /** Null for what is no record. */
        private fun read(text: String): Download? = runCatching {
            val json = JSON.readTree(text)
            fun text(name: String) = json[name]?.takeUnless { it.isNull }?.asText()
            Download(
                item = json["item"].asText(), title = json["title"].asText(), site = json["site"].asText(), thumbnail = text("thumbnail"),
                choice = Choice.decode(json["choice"].asText())!!, action = ShareAction.valueOf(json["action"].asText()),
                used = json["used"].asLong(), location = text("location"),
                mimeType = json["mimeType"].asText(), job = json["job"].asInt(),
                post = text("post"), place = json["place"]?.asInt() ?: 0,
                song = text("song"), others = json["others"]?.map { it.asText() }.orEmpty(),
                link = text("link"), shared = text("shared"), artist = text("artist"), first = json["first"]?.takeUnless { it.isNull }?.asLong(),
                asked = text("asked")?.let(Choice::decode),
            )
        }.getOrNull()
    }
}
