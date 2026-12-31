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
import java.io.Serializable
import java.util.UUID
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

/** Why a download failed. [retry] is the job that is trying it again, until that ends. */
data class Failed(val reason: Reason, val retry: UUID? = null)

/** A finished send or save, and where its file is, or was. Or one that [failed]. */
data class Download(
    /** `MediaItem.id`: the same for every link that leads to the item. Of a failed download the same as [shared] where the link could not be read. */
    val item: String,
    val title: String,
    val site: String,
    val thumbnail: String?,
    val choice: Choice,
    val action: ShareAction,
    /** When it was downloaded or last sent. */
    val used: Long,
    /** A sent file's name in [SentFiles.dir], a saved one's content URI. Null once the file is gone, which is final, and for what [failed]. */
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
    val failed: Failed? = null,
    /** The job that is downloading it again, until that ends, for an entry whose file is [gone]. It says so without having [failed]. */
    val again: UUID? = null,
) {
    val ids get() = listOf(item) + others

    /** There was a file. */
    val gone get() = location == null && failed == null

    /** The job that is trying to get it. */
    val retry get() = if (failed != null) failed.retry else again

    val retrying get() = retry != null

    fun triedBy(job: UUID?) = if (failed != null) copy(failed = failed.copy(retry = job)) else copy(again = job)

    /** One record per item, choice and action; of failed ones one per item and action. */
    val key get() = if (failed != null) "$FAILED$action $item" else (if (gone) GONE else "") + "$action ${choice.encode()} $item"

    fun uri(context: Context): Uri =
        if (action == ShareAction.SEND) SentFiles.uri(context, File(SentFiles.dir(context), location!!)) else Uri.parse(location)
}

/** Begins the key of an entry whose file is gone, so that nobody takes it for a file. */
private const val GONE = "gone "
/** The same for a download that failed. */
private const val FAILED = "failed "
/** Of what is there. */
private const val FILE = ""

/** The files of each share together, in the order they were picked; the share used last goes first. */
fun List<Download>.groups(): List<List<Download>> = groupBy { it.job }.values.map { files -> files.sortedBy { it.place } }

/** What another try may help, and is not tried again already. */
fun List<Download>.retryable() = filter { it.failed != null && !it.retrying && it.failed.reason.offer == Offer.RETRY }

/** What is gone and can be downloaded again: Ferry knows its link and is not at it already. */
fun List<Download>.fetchable() = filter { it.gone && !it.retrying && it.shared != null }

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
data class Limits(val days: Int = 7, val megabytes: Int = 2000) : Serializable {
    /** How long to keep what only saves time or is left over, in milliseconds: a month at most. */
    val spare get() = minOf(days, 30) * DAY_MS

    companion object {
        val DAYS = listOf(1, 3, 7, 14, 30, NO_LIMIT)
        val MEGABYTES = listOf(500, 1000, 2000, 5000, 10_000, NO_LIMIT)
    }
}

/** What Ferry's copies of sent files take, and what is left on the phone, in bytes. */
data class Space(val taken: Long, val free: Long)

/** The sent files that new [Limits] would delete: how many, and their size. */
data class Loss(val files: Int, val bytes: Long)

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
     * For the list only: [all] and, in their places, the entries whose file is gone and the downloads that failed. With them comes the state of [other], and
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
        Space(prefs.downloads().filter { it.action == ShareAction.SEND }.sumOf(::size), sentDir.parentFile!!.usableSpace)
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    /** Whether the list shows one row per share. */
    val grouped: Flow<Boolean> = store.data.map { it[GROUPED] ?: true }.distinctUntilChanged()

    suspend fun setGrouped(grouped: Boolean) {
        store.edit { it[GROUPED] = grouped }
    }

    /** Whether to show that pulling the date handle inwards makes bigger steps: until the user knows, and three times at most. */
    val hint: Flow<Boolean> = store.data.map { (it[HINTS] ?: 0) < 3 }.distinctUntilChanged()

    /** The date handle was held with the hint, which was [understood] or not. */
    suspend fun held(understood: Boolean) {
        store.edit { it[HINTS] = if (understood) 3 else minOf(3, (it[HINTS] ?: 0) + 1) }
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
        (prefs.downloads(items) + prefs.records(GONE, items)).filter { action == ShareAction.SEND || it.action == ShareAction.SAVE }
            .byItem(items) { setOfNotNull(it.choice, it.asked) }
    }

    /** Those of [items] that failed with this [action] for a reason that another try would not change. */
    suspend fun hopeless(items: Set<String>, action: ShareAction): Set<String> = withContext(Dispatchers.IO) {
        store.data.first().records(FAILED, items).filter { it.action == action && it.failed!!.reason.offer == Offer.NOTHING }.flatMap { it.ids }.filterTo(HashSet(), items::contains)
    }

    /** Lists [downloads] that failed. Each takes the place of an earlier failure and of entries without a file, of the same item and action. */
    suspend fun fail(downloads: List<Download>) {
        store.edit { prefs -> downloads.forEach { prefs.fail(it) } }
    }

    /** Notes that the [job] tries the failed or missing downloads with these [keys] again. Gives those for which that is new and can help, in their order. */
    suspend fun retry(keys: Collection<String>, job: UUID): List<Download> {
        var retried = emptyList<Download>()
        store.edit { prefs ->
            retried = prefs.lost().filter { it.key in keys }.run { retryable() + fetchable() }.sortedBy { it.place }.map { it.triedBy(job) }.onEach { prefs.write(it) }
        }
        return retried
    }

    /** What the [job] is trying again, in its order. */
    suspend fun retried(job: UUID): List<Download> = store.data.first().lost().filter { it.retry == job }.sortedBy { it.place }

    /** What is still listed as failed or gone is not tried again any more: all that these [jobs] tried, or some [items] of it. */
    suspend fun endRetry(jobs: Set<UUID>, items: Collection<String>? = null) {
        store.edit { prefs ->
            prefs.lost().filter { it.retry in jobs && (items == null || it.item in items) }.forEach { prefs.write(it.triedBy(null)) }
        }
    }

    /** The jobs that are trying something again, or have ended without noting it. */
    suspend fun retries(): Set<UUID> = store.data.first().lost().mapNotNull { it.retry }.toSet()

    /** The files there are of this [item] in this [choice]. Unlike [reuse] this leaves them as they are. */
    suspend fun files(item: String, choice: Choice): List<Download> = withContext(Dispatchers.IO) {
        store.data.first().downloads(setOf(item)).filter { it.choice == choice && exists(it) }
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
                        if (d.location != null) key(d) in prefs
                        else (prefs.records(FILE, d.ids.toSet()) + prefs.records(FAILED, d.ids.toSet())).any { it.action == d.action && it.key !in before - d.key }
                    }
                    back.forEach { prefs.write(it) }
                    gone = replaced
                }
            }
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { gone.forEach(::discard) }
        }
    }

    /**
     * Turns the sent file with this [key] into a saved one, in its place in the list. [copy] puts the file where saved ones belong and gives its URI, or null when an old
     * Android could not index it: then it stays listed as sent, too. False without a file.
     */
    suspend fun keep(key: String, copy: suspend (Download, File) -> String?): Boolean = withContext(Dispatchers.IO) {
        val before = store.data.first()
        val sent = before[stringPreferencesKey(key)]?.let(::read)
            ?: return@withContext stringPreferencesKey("${ShareAction.SAVE} ${key.removePrefix("${ShareAction.SEND} ")}") in before // done already
        if (sent.location == null || !exists(sent)) return@withContext false
        val there = before.downloads(sent.ids.toSet()).find { it.action == ShareAction.SAVE && it.choice == sent.choice && exists(it) }
        val uri = there?.location ?: copy(sent, File(sentDir, sent.location!!)) ?: return@withContext true
        var kept = false
        store.edit { prefs ->
            // Meanwhile it may have been sent again or cleaned up. What the user removed stays so, and its file has to wait for an undo.
            val now = listOf(sent, sent.copy(location = null)).firstNotNullOfOrNull { prefs[key(it)]?.let(::read) }
            kept = now != null
            if (now == null) return@edit
            prefs.remove(key(now))
            // Under the same key, so that [put] makes one entry of both.
            if (there != null) { prefs.remove(key(there)); prefs.write(there.copy(item = now.item, others = there.ids)) }
            prefs.put(now.copy(action = ShareAction.SAVE, location = uri, again = null))
        }
        if (kept) discard(sent)
        cleaned.update { it + 1 }
        true
    }

    suspend fun setLimits(limits: Limits, now: Long = System.currentTimeMillis()) {
        store.edit { it[DAYS] = limits.days; it[MEGABYTES] = limits.megabytes }
        clean(now)
    }

    /** What [setLimits] would delete now, or null for nothing. */
    suspend fun loss(limits: Limits, now: Long = System.currentTimeMillis()): Loss? = withContext(Dispatchers.IO) {
        store.data.first().downloads().filter { it.action == ShareAction.SEND && exists(it) }.over(limits, now)
            .takeIf { it.isNotEmpty() }?.let { files -> Loss(files.size, files.sumOf(::size)) }
    }

    /** The sent ones of these files, last used first, that are unused for too long or over the space. */
    private fun List<Download>.over(limits: Limits, now: Long): List<Download> {
        val (current, old) = filter { it.action == ShareAction.SEND }.partition { now - it.used <= limits.days * DAY_MS }
        var bytes = 0L
        return old + current.filter {
            bytes += size(it)
            it.job != current.first().job && bytes > limits.megabytes * 1_000_000L // never what was sent last
        }
    }

    /** Deletes Ferry's own copies that are unused for too long or over the space. Entries whose file is gone, by this or otherwise, stay without it. */
    suspend fun clean(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        var lost = emptyList<Download>()
        var kept = emptySet<String?>()
        var spare = 0L
        store.edit { prefs ->
            val limits = prefs.limits()
            spare = limits.spare
            val all = prefs.downloads()
            val there = all.filter(::exists)
            val left = there - there.over(limits, now).toSet()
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

    private fun size(sent: Download) = File(sentDir, sent.location!!).length()

    /** Whether the file of a listed [download] is still there, which may have been deleted since. */
    suspend fun isThere(download: Download) = withContext(Dispatchers.IO) { download.location != null && exists(download) }

    private fun exists(download: Download) =
        if (download.action == ShareAction.SEND) File(sentDir, download.location!!).exists() else savedExists(download.location!!)

    companion object {
        private val DAYS = intPreferencesKey("days")
        private val MEGABYTES = intPreferencesKey("megabytes")
        private val GROUPED = booleanPreferencesKey("grouped")
        /** How often the hint was shown, or 3 once it was understood. */
        private val HINTS = intPreferencesKey("hints")
        private val JSON = ObjectMapper()

        private val Context.store by preferencesDataStore("recent-downloads")
        fun of(context: Context): RecentDownloads {
            val app = context.applicationContext
            return RecentDownloads(app.store, SentFiles.dir(app), { MediaLibrary.exists(app, Uri.parse(it)) }, { Notifications.cancelResult(app, it) })
        }

        private fun key(d: Download) = stringPreferencesKey(d.key)

        /** Takes out all entries of the item or link of [d] that have no file and are of this [action]. */
        private fun MutablePreferences.takeOut(d: Download, action: ShareAction): List<Download> =
            (records(GONE, d.ids.toSet()) + records(FAILED, d.ids.toSet() + setOfNotNull(d.shared))).filter { it.action == action }.onEach { remove(key(it)) }

        private fun MutablePreferences.fail(d: Download) {
            // Where the link could not be read, the list may still know the one item behind it.
            val known = if (d.item != d.shared) null
                else (records(GONE) + records(FAILED)).filter { it.action == d.action && it.link == d.shared && it.item != d.item }.distinctBy { it.item }.singleOrNull()
            val new = if (known == null) d else d.copy(item = known.item, title = known.title, thumbnail = known.thumbnail, artist = known.artist)
            val before = takeOut(new, new.action)
            write(new.copy(others = (new.others + before.flatMap { it.ids }).distinct() - new.item - setOfNotNull(new.shared), first = before.firstNotNullOfOrNull { it.first }))
        }

        /** Records a file. Its entry from before, and those of the same item and [action] without a file, make room and leave it what only they know. */
        private fun MutablePreferences.put(d: Download, action: ShareAction = d.action) {
            // One that failed knows something only if there was a file before.
            val before = takeOut(d, action).filter { it.gone || it.first != null } + listOfNotNull(this[key(d)]?.let(::read))
            write(if (before.isEmpty()) d else d.copy(
                others = (d.others + before.flatMap { it.ids }).distinct() - d.item,
                first = (before.map { it.first ?: 0 } + listOfNotNull(d.first)).min().takeIf { it > 0 }, // unknown if one of them has none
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
                d.asked?.let { "asked" to it.encode() }, d.failed?.let { "reason" to it.reason.name }, d.retry?.let { "retry" to "$it" },
            ).toMap())
        }

        private fun Preferences.limits() = Limits().let { Limits(this[DAYS] ?: it.days, this[MEGABYTES] ?: it.megabytes) }

        private fun Preferences.entries() = (records(FILE) + records(GONE) + records(FAILED)).sortedByDescending { it.used }

        /** All that have no file. */
        private fun Preferences.lost() = records(GONE) + records(FAILED)

        private fun Preferences.downloads(items: Set<String>? = null) = records(FILE, items)

        /** The [choices] for each of the [items]. */
        private fun List<Download>.byItem(items: Set<String>, choices: (Download) -> Set<Choice>): Map<String, Set<Choice>> =
            flatMap { d -> d.ids.filter(items::contains).map { it to choices(d) } }.groupBy({ it.first }, { it.second }).mapValues { it.value.flatten().toSet() }

        /** [FILE], [GONE] or [FAILED]. */
        private fun kind(key: String) = when { key.startsWith(GONE) -> GONE; key.startsWith(FAILED) -> FAILED; else -> FILE }

        /** The item of a [Download.key], which stands after the action and, unless it failed, the three words of the choice. */
        private fun itemOf(key: String) = if (kind(key) == FAILED) key.removePrefix(FAILED).substringAfter(' ') else key.removePrefix(GONE).split(" ", limit = 5).last()

        /** All of a [kind], or those of some [items], which saves reading the others. */
        private fun Preferences.records(kind: String, items: Set<String>? = null): List<Download> = asMap().filter { (key, text) ->
            kind(key.name) == kind && (items == null || itemOf(key.name) in items || text is String && "\"others\":[\"" in text)
        }.values.filterIsInstance<String>().mapNotNull(::read).filter { kind(it.key) == kind && (items == null || it.ids.any(items::contains)) }.sortedByDescending { it.used }

        /** Null for what is no record. */
        private fun read(text: String): Download? = runCatching {
            val json = JSON.readTree(text)
            fun text(name: String) = json[name]?.takeUnless { it.isNull }?.asText()
            val retry = text("retry")?.let(UUID::fromString)
            val failed = text("reason")?.let { Failed(Reason.named(it), retry) }
            Download(
                item = json["item"].asText(), title = json["title"].asText(), site = json["site"].asText(), thumbnail = text("thumbnail"),
                choice = Choice.decode(json["choice"].asText())!!, action = ShareAction.valueOf(json["action"].asText()),
                used = json["used"].asLong(), location = text("location"),
                mimeType = json["mimeType"].asText(), job = json["job"].asInt(),
                post = text("post"), place = json["place"]?.asInt() ?: 0,
                song = text("song"), others = json["others"]?.map { it.asText() }.orEmpty(),
                link = text("link"), shared = text("shared"), artist = text("artist"), first = json["first"]?.takeUnless { it.isNull }?.asLong(),
                asked = text("asked")?.let(Choice::decode), failed = failed, again = retry.takeIf { failed == null },
            )
        }.getOrNull()
    }
}
