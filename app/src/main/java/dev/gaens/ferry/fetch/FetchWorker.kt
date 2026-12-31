package dev.gaens.ferry.fetch

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.fasterxml.jackson.databind.JsonNode
import com.yausername.youtubedl_android.YoutubeDLRequest
import dev.gaens.ferry.R
import dev.gaens.ferry.delivery.MediaLibrary
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.commonMimeType
import dev.gaens.ferry.delivery.mimeType
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.engine.fastYouTube
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.SizeEstimate
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Failed
import dev.gaens.ferry.recent.Reason
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.resolve.LoginNeeded
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.Readings
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.resolve.SignedInPage
import dev.gaens.ferry.resolve.at
import dev.gaens.ferry.resolve.tellApart
import dev.gaens.ferry.running.ItemState
import dev.gaens.ferry.running.Running
import dev.gaens.ferry.running.RunningItem
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.ShareActivity
import dev.gaens.ferry.share.SharedLink
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Fetches the items of one share, one after another, in a folder of its own, which is gone when the job ends, however it ends.
 * A save puts each item where it belongs at once, a send hands over all of them at the end.
 */
class FetchWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val request = FetchRequest.from(params.inputData)
    private val link = SharedLink.parse(request.link)!!
    /** The failed or missing downloads that this job tries again. */
    private var tried = emptyList<Download>()
    private val notifications = Notifications(context, id, request.link, request.retryOf ?: id.hashCode())
    private val recent = RecentDownloads.of(context)
    private val dir = File(context.cacheDir, "fetch/$id")
    /** Which items the user cancelled, for when Android runs the job again. */
    private val cancelled = File(context.noBackupFilesDir, "cancelled/$id")
    /** What the app is told. It forgets the share at once when the user cancels it, while the job still has to say what is saved. */
    private var share = running(id, request)
        get() = Running.find(id)?.also { field = it } ?: field
    /** Whether the user agreed to use the account for this share. */
    private var agreed = false
    /** Whether this job may still open its one page. When Android runs a job again, the run before may have used it. */
    private var page = false
    /** What that page told, for all items. */
    private var pageRead: kotlin.Result<List<MediaItem>>? = null
    /** What it is to fetch, once it has read the link. */
    private var picks = emptyList<Pick>()
    /** What this job has so far. */
    private val fetched = mutableListOf<Fetched>()
    /** What of [picks] failed, by its place there. */
    private val failed = sortedMapOf<Int, Exception>()
    /** Why it asks for nothing more. */
    private var stop: Exception? = null
    /** How often the site refused since the last download. */
    private var refusals = 0

    /** [page] is its own where a playlist told it. */
    private class Pick(val target: FetchTarget, val choice: Choice, val size: Long?, val listed: Boolean = false, val post: String? = null, val page: String? = null, val artist: String? = null)
    /** A file from an earlier download, or one just fetched. */
    private class Fetched(val target: FetchTarget, val choice: Choice, val known: Download?, val file: File, val page: String?, val artist: String? = null) {
        val song = if (known != null) known.song else target.song
        /** Its own id first, then others that led to the same song. */
        var ids = known?.ids ?: listOf(target.id)
        /** Its record, once it is saved. */
        var saved: Download? = null
        /** Its place among [picks]. */
        var place = 0
    }
    /** [download] is null when Ferry could not find the saved file again. */
    private class Delivered(val action: ShareAction, val uri: Uri?, val mimeType: String, val choice: Choice, val download: Download?, val undo: () -> Unit = {})

    override suspend fun doWork(): Result {
        agreed = request.page
        page = request.page && runAttemptCount == 0
        val saves = request.action == ShareAction.SAVE
        val start = System.currentTimeMillis()
        val delivered = mutableListOf<Delivered>()
        Running.start(share)
        return try {
            if (share.retry) tried = recent.retried(id).ifEmpty { return Result.success() } // all cancelled
            Notifications.cancelResult(applicationContext, notifications.share) // of a run that Android stopped, or of the first try
            foreground(title())
            dir.deleteRecursively() // left over when the process died and WorkManager runs the job again
            picks = connected { picks(request, link) }
            val before = withContext(Dispatchers.IO) { if (cancelled.exists()) cancelled.readLines() else emptyList() }
            // Those of a retry are known, and can be cancelled, before the link is read.
            val without = before + share.items.filter { it.state == ItemState.CANCELLED }.map { it.id }
            tried = tried.filter { it.item !in without }
            val items = picks.map { it.target.run { RunningItem(id, title, thumbnail, it.size, if (id in without) ItemState.CANCELLED else ItemState.WAITING) } }
            val read = share.copy(title = if (picks.size == 1) picks[0].target.title else picks[0].post, thumbnail = picks[0].target.thumbnail, items = items, over = items.none { it.open })
            share = read
            Running.update(id) { read }
            val failures = mutableListOf<Exception>()
            val missing = mutableListOf<String>()
            val named = tellApart(picks.map { it.target.title })
            reporting { progress ->
                picks.forEachIndexed { i, pick ->
                    val atOnce = action(i) == ShareAction.SAVE
                    val end = attempt(failures) {
                        val item = unlessCancelled(i) { connected { fetch(pick, i, action(i), link) { progress(i, it) } } }
                        if (item == null) return@attempt ItemState.CANCELLED
                        if (item !in fetched && item.known == null) refusals = 0
                        // From here on it is too late to cancel the item.
                        if (item in fetched) item.saved?.let { recent.record(it.copy(others = item.ids.drop(1))) }
                        else {
                            item.place = i
                            // Not to be stopped halfway: Ferry would not know the file and save it again.
                            if (atOnce) withContext(NonCancellable) { delivered += save(item, start - i) }
                            fetched += item
                        }
                        ItemState.DONE
                    } ?: ItemState.FAILED
                    if (end == ItemState.FAILED) failed[i] = failures.last()
                    if (end == ItemState.FAILED && named) missing += pick.target.title
                    if (end == ItemState.FAILED && Reason.of(failures.last()) == Reason.REFUSED && ++refusals == REFUSALS) stop = failures.last()
                    if (atOnce || end == ItemState.CANCELLED) File(dir, "$i").deleteRecursively()
                    Running.update(id, i) { it.copy(state = end) }
                    if (end == ItemState.DONE) Running.update(id) { it.copy(over = false) } // the cancel came too late
                }
            }
            for (lost in lost()) {
                failures += ShareFailure(R.string.content_unavailable)
                if (named) missing += lost.title
            }
            if (share.retry && failures.isEmpty() && fetched.isEmpty()) return Result.success() // all cancelled
            if (share.over && !share.retry && (saves || fetched.isEmpty())) {
                WorkManager.getInstance(applicationContext).cancelWorkById(id)
                awaitCancellation()
            }
            // Before the files are handed over: after that a cancel could no longer take them back.
            val picture = if (saves || id !in Fetches.onScreen) notifications.picture(share.thumbnail) else null
            if (saves) recent.clean() else delivered += send(fetched.filter { action(it.place) == ShareAction.SEND }, failures)
            if (delivered.isEmpty()) throw failures.first()
            recent.fail(missed(start))
            done(request.action, title(), picture, delivered, failures, missing.filter { it.isNotBlank() }.take(Notifications.NAMED))
        } catch (e: CancellationException) {
            val saved = delivered.of(ShareAction.SAVE)
            if (saved.isNotEmpty()) tellEnd(notifications.stopped(title(), saved, share.items.size))
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetch failed", e)
            val reason = reason(e)
            // The sheet goes on with the offer to sign in.
            if (e !is LoginNeeded || id !in Fetches.onScreen) recent.fail(when {
                failed.isNotEmpty() || picks.isNotEmpty() && lost().isNotEmpty() -> missed(start)
                picks.size == 1 -> listOf(missed(0, e, start))
                tried.isNotEmpty() -> recent.retried(id).mapIndexed { i, it -> it.copy(used = start - i, failed = Failed(Reason.of(e))) }
                else -> listOf(unread(e, start))
            })
            if (id !in Fetches.onScreen) tellEnd(notifications.failed(
                title(), notifications.reason(reason), notifications.picture(share.thumbnail),
                tap = if (e is LoginNeeded) ShareActivity.ask(applicationContext, link.url, request.action) else notifications.list(),
            ))
            Result.failure(workDataOf(ERROR to reason, LOGIN_NEEDED to (e is LoginNeeded)))
        } finally {
            dir.deleteRecursively()
            notifications.cancelProgress()
            if (!runsAgain()) {
                cancelled.delete()
                if (share.retry) withContext(NonCancellable) { recent.endRetry(setOf(id)) }
            }
            Running.end(id)
        }
    }

    private fun title() = share.name(applicationContext)

    /** Not needed while the user sees the rows of a retry. */
    private fun tellEnd(notification: Notification) {
        if (!share.retry || !Fetches.listOnScreen) notifications.showResult(notification)
    }

    /** Which of [picks] is the [download] that failed before. */
    private fun of(download: Download): Pick? = picks.find { it.target.id in download.ids } ?: picks.singleOrNull().takeIf { download.item == download.shared }

    /** The other way round. */
    private fun before(pick: Pick): Download? = tried.find { of(it) == pick }

    private fun place(i: Int) = before(picks[i])?.place ?: i
    private fun post(i: Int) = before(picks[i])?.post ?: picks[0].post
    /** A share may have files that were sent and others that were saved. */
    private fun action(i: Int) = before(picks[i])?.action ?: request.action
    /** So may files that are gone have been asked for in different choices. */
    private fun asked(item: String) = tried.find { item in it.ids }?.run { asked ?: choice } ?: request.choice

    /** All that failed or is not there any more. */
    private suspend fun missed(used: Long) = failed.map { (i, e) -> missed(i, e, used) } + lost().map { it.copy(used = used - picks.size, failed = Failed(Reason.UNAVAILABLE)) }

    /** What the list tells about pick [i], which failed. [used] falls from item to item, as for files. */
    private fun missed(i: Int, e: Exception, used: Long): Download {
        val pick = picks[i]
        val target = pick.target
        val shared = link.withoutTracking().url
        return Download(
            target.id, target.title.ifBlank { shared }, link.site, target.thumbnail, pick.choice, action(i), used - i, null, "", notifications.share, post(i), place(i),
            link = pick.page ?: shared, shared = shared, artist = pick.artist, asked = asked(target.id).takeIf { it != pick.choice }, failed = Failed(Reason.of(e)),
        )
    }

    /** What this job was to try again and the link does not hold any more. Not from [tried], as the user may have cancelled some since. */
    private suspend fun lost() = recent.retried(id).filter { of(it) == null }

    /** The same for a link that could not be read. */
    private fun unread(e: Exception, used: Long): Download {
        val shared = link.withoutTracking().url
        return Download(shared, shared, link.site, null, request.choice, request.action, used, null, "", notifications.share, link = shared, shared = shared, failed = Failed(Reason.of(e)))
    }

    /** Whether Android stopped the job, and not the user. */
    @SuppressLint("NewApi") // WorkManager itself tells the reason on every version
    private fun runsAgain() = isStopped && stopReason != WorkInfo.STOP_REASON_CANCELLED_BY_APP

    /** Null when the user cancels the [item], which ends only this [step]. */
    private suspend fun <T : Any> unlessCancelled(item: Int, step: suspend () -> T?): T? {
        fun gone() = share.items[item].state == ItemState.CANCELLED
        Running.update(id, item) { if (it.open) it.copy(state = ItemState.FETCHING) else it }
        if (gone()) return null
        return try {
            coroutineScope {
                val work = async { step() }
                val watch = launch { Running.shares.first { gone() }; work.cancel() }
                work.await().also { watch.cancel() }
            }
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (gone()) null else throw e
        }
    }

    /** Waits for the connection when [step] fails without one, and then does it again. */
    private suspend fun <T> connected(step: suspend () -> T): T {
        while (true) try {
            return step()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e === stop || online(applicationContext)) throw e
            Log.w(TAG, "waiting for the connection", e)
            if (!awaitConnection()) throw ShareFailure(R.string.no_network, e).also { stop = it }
        }
    }

    /** False when it stays away. */
    private suspend fun awaitConnection(): Boolean {
        Running.update(id) { it.copy(waiting = true) }
        // Later the reporter tells it.
        if (picks.isEmpty()) tell(0, applicationContext.getString(R.string.waiting_for_connection))
        val back = try {
            withTimeoutOrNull(patience) {
                while (!online(applicationContext)) delay(1000)
                true
            } ?: false
        } finally {
            Running.update(id) { it.copy(waiting = false) }
        }
        if (picks.isEmpty()) tell(null, null)
        return back
    }

    /** Shows how far the job is, in the sheet and in the notification. */
    private suspend fun tell(percent: Int?, text: String?, picture: Bitmap? = null, title: String = title()) {
        setProgress(workDataOf(PERCENT to (percent ?: -1), WAITING to share.waiting))
        notifications.show(notifications.progress(title, percent, text, picture))
    }

    private suspend fun picks(request: FetchRequest, link: SharedLink): List<Pick> {
        if (request.target != null) return listOf(Pick(request.target, request.choice, request.size))
        val links = ReadLinks.of(applicationContext)
        val address = Resolver.canonical(link)
        val known = links.get(address.url)
        suspend fun read() = if (known.orEmpty().any { it.account }) readWithAccount(address) else read(address).also { links.put(address.url, it) }
        fun pick(item: MediaItem) = Options.fit(asked(item.id), item.info).let { Pick(FetchTarget.of(item), it, SizeEstimate.of(item.info, it), item.listed, item.post, item.url.takeIf { _ -> item.listed }, FetchTarget.of(item).artist ?: item.info.artist) }
        // Some of a retry may have been cancelled before Android ran it again.
        val wanted = if (share.retry) request.picks.intersect(tried.map { it.item.hashCode() }.toSet()) else request.picks.toSet()
        fun List<MediaItem>.picked() = filter { it.id.hashCode() in wanted }.map(::pick)

        if (request.picks.isNotEmpty()) {
            val there = known?.picked().orEmpty()
            // A list may be known only in part, as when it was shared again and the sheet closed early.
            if (there.isNotEmpty() && (!share.retry || there.size == wanted.size)) return there
            return read().picked().ifEmpty { throw ShareFailure(R.string.content_unavailable) }
        }
        // One read with the account needs a yes even so, but not always a page.
        fun List<MediaItem>.shared() = singleOrNull() ?: find { it.id == link.part }
        val item = known?.shared()?.takeIf { (it.account && agreed) || Options.fit(request.choice, it.info) in recent.choices(it.id) }
            ?: read().shared() ?: throw ShareFailure(R.string.several_items)
        return listOf(pick(item))
    }

    /** Reads the link, with the account only if that is needed. */
    private suspend fun read(address: SharedLink): List<MediaItem> = try {
        resolve(applicationContext, address)
    } catch (e: LoginNeeded) {
        Log.i(TAG, "needs the account", e)
        readWithAccount(address)
    }

    /** Opens the post's page with the account, once for all items of the job. */
    private suspend fun readWithAccount(address: SharedLink): List<MediaItem> {
        pageRead?.let { return it.getOrThrow() }
        if (!page) throw if (agreed) ShareFailure(R.string.share_again) else LoginNeeded()
        page = false
        val read = try {
            kotlin.Result.success(withAccount(applicationContext, address).also { ReadLinks.of(applicationContext).put(address.url, it) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            kotlin.Result.failure(e)
        }
        pageRead = read
        return read.getOrThrow()
    }

    private suspend fun foreground(title: String) {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        try {
            setForeground(ForegroundInfo(notifications.id, notifications.progress(title, null), type))
        } catch (e: IllegalStateException) {
            // Android 12+ refuses it once Ferry is no longer on screen; the job then has WorkManager's 10 minutes.
            Log.w(TAG, "no foreground service", e)
        }
    }

    /** Shows the progress over all items while [work] runs, which tells how far the current one is. */
    private suspend fun <T> reporting(work: suspend (progress: (item: Int, percent: Int?) -> Unit) -> T): T = coroutineScope {
        val all = OverallProgress(share.items.size)
        val progress = MutableStateFlow<Pair<Int, Int?>>(0 to null)
        val picture = MutableStateFlow<Bitmap?>(null)
        val reporter = launch {
            launch { picture.value = notifications.picture(share.thumbnail) }
            launch { Running.shares.map { share.items.filter { it.state == ItemState.CANCELLED }.map { it.id } }.distinctUntilChanged().collect(::note) }
            val texts = Running.shares.map {
                title() to share.run { if (waiting) applicationContext.getString(R.string.waiting_for_connection) else notifications.progressText(number, left.size, size) }
            }.distinctUntilChanged()
            combine(progress, texts, picture, ::Triple).conflate().collect { (at, texts, picture) ->
                val (item, percent) = at
                // Also when the user cancelled an item, and not with how far the one before was.
                val overall = share.run { all.percent(number - 1, percent.takeIf { items.getOrNull(item)?.state == ItemState.FETCHING }, left.size) ?: 0.takeIf { waiting } } // the bar stands still
                Running.update(id) { it.copy(percent = overall) }
                Running.update(id, item) { it.copy(percent = percent) }
                tell(overall, texts.second, picture, texts.first)
                delay(500) // Android drops notification updates that come faster
            }
        }
        work { item, percent -> progress.value = item to percent }.also { reporter.cancel() }
    }

    private suspend fun note(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) cancelled.delete() else {
            cancelled.parentFile!!.mkdirs()
            cancelled.writeText(ids.joinToString("\n"))
        }
    }

    /** Finds the song in this job or the file of an earlier download, or fetches it. Null when a missing file is there again, in another share. */
    private suspend fun fetch(pick: Pick, number: Int, action: ShareAction, link: SharedLink, progress: (Int?) -> Unit): Fetched? {
        progress(null)
        sameSong(pick)?.let { return it }
        val missing = tried.find { it.gone && pick.target.id in it.ids }
        if (missing == null) reuse(pick, action)?.let { return it }
        else {
            // It must not take a file out of another share, but may copy one that was sent.
            val there = recent.files(pick.target.id, pick.choice)
            if (there.any { it.action == action }) return null.also { recent.remove(listOf(missing)) }
            if (action == ShareAction.SAVE) there.firstOrNull()?.let { return Fetched(pick, it.copy(link = null)).apply { ids = listOf(pick.target.id) } }
        }
        stop?.let { throw it }
        if (pick.listed) {
            val item = item(applicationContext, pick.target.url, link.site)
            return fetch(Pick(FetchTarget.of(item), Options.fit(pick.choice, item.info), pick.size, page = pick.page), number, action, link, progress)
        }
        Log.i(TAG, "$action ${pick.target.id}: fetch")
        val dir = File(dir, "$number")
        val file = if (pick.choice.type == MediaType.PHOTO) photo(pick.target, link, dir) else {
            fromKept(pick, dir, progress) ?: readAgain(pick, link, dir, progress)
        }
        val artist = if (pick.choice.type != MediaType.AUDIO) null else pick.target.artist ?: File(dir, "artist").takeIf { it.exists() }?.readText()?.trim()?.ifEmpty { null }
        return Fetched(pick.target, pick.choice, null, file, pick.page, artist)
    }

    /** What this job already has of the song, when its link holds it under two ids. */
    private fun sameSong(pick: Pick): Fetched? {
        val id = pick.target.id
        val same = fetched.find { it.song != null && it.choice == pick.choice && (id in it.ids || it.song == pick.target.song) } ?: return null
        Log.i(TAG, "$id: same song as ${same.ids[0]}")
        same.ids = (same.ids + id).distinct()
        return same
    }

    private suspend fun reuse(pick: Pick, action: ShareAction): Fetched? {
        val known = recent.reuse(pick.target.id, pick.choice, action, notifications.share, song = pick.target.song) ?: return null
        Log.i(TAG, "$action ${pick.target.id}: reuse ${known.action} ${known.location}")
        return Fetched(pick, known)
    }

    private fun Fetched(pick: Pick, known: Download) =
        Fetched(pick.target, pick.choice, known, File(SentFiles.dir(applicationContext), known.location!!), pick.page, known.artist ?: pick.target.artist)

    private suspend fun readAgain(pick: Pick, link: SharedLink, dir: File, progress: (Int?) -> Unit): File {
        if (!pick.target.account) try {
            return fastYouTube(pick.target.url) { fetch(pick, dir, it, null, progress) }
        } catch (e: ShareFailure) {
            if (e.at(link.url) !is LoginNeeded) throw e
        }
        agreed = agreed || pick.target.account
        readWithAccount(Resolver.canonical(link))
        return fromKept(pick, dir, progress) ?: throw ShareFailure(R.string.fetch_failed)
    }

    /** Downloads what the sheet's reading found; null when there is none or its addresses no longer work, and the link has to be read again. */
    private suspend fun fromKept(pick: Pick, dir: File, progress: (Int?) -> Unit): File? {
        val kept = withContext(Dispatchers.IO) { Readings.of(applicationContext).get(pick.target.url, pick.target.index) } ?: return null
        return try {
            fetch(pick, dir, emptyList(), kept, progress)
        } catch (e: ShareFailure) {
            // Other failures are no reason to open a page with the account.
            if (pick.target.account && "HTTP Error 4" !in e.cause?.message.orEmpty()) throw e
            Log.w(TAG, "${pick.target.id}: the earlier reading failed, reading again", e)
            progress(null)
            null
        }
    }

    private suspend fun fetch(pick: Pick, dir: File, youTubeOptions: List<String>, kept: JsonNode?, progress: (Int?) -> Unit): File {
        empty(dir)
        val info = File(dir, "info.json").apply { writeText(pick.target.infoJson(kept)) }
        val reader = ProgressReader()
        val args = listOf("--load-info-json", info.path, "--no-playlist", "--playlist-items", "${pick.target.index}", "-o", "$dir/media.%(ext)s",
            "--print-to-file", "%(artist|)s", "$dir/artist") +
            youTubeOptions + Engine.READERS + EngineArgs.of(pick.choice)
        ytDlp(applicationContext, args) { progress(reader.percent(it)) }
        return dir.listFiles()?.singleOrNull { it.name.startsWith("media.") } ?: throw ShareFailure(R.string.fetch_failed)
    }

    private suspend fun photo(target: FetchTarget, link: SharedLink, dir: File): File = withContext(Dispatchers.IO) {
        empty(dir)
        try {
            Photos.fetch(target.url, dir, agent(target.account))
        } catch (e: IOException) {
            // The address of a link read days ago may have expired.
            val address = Resolver.canonical(link)
            val items = if (!target.account) read(address) else {
                if (e !is Photos.Refused) throw e // no reason to open a page with the account
                agreed = true
                readWithAccount(address)
            }
            val fresh = items.find { it.id == target.id } ?: throw e
            empty(dir)
            Photos.fetch(fresh.url, dir, agent(fresh.account))
        }
    }

    /** The files of a post read with the account are asked for as by the browser that read it. */
    private fun agent(account: Boolean) = if (account) SignedInPage.agent(applicationContext) else null

    private fun empty(dir: File) {
        dir.deleteRecursively() // left over from a failed run
        dir.mkdirs()
    }

    /** Puts one file of a save where it belongs and lists it. [used] falls from item to item, so that the list keeps the post's order. */
    private suspend fun save(item: Fetched, used: Long): Delivered {
        val saved = deliver(item, ShareAction.SAVE, link)
        item.saved = saved.download?.copy(used = used)?.with(item.place)?.also { recent.record(it) }
        return saved
    }

    /** With what the job knows about its pick [i]. */
    private fun Download.with(i: Int) = copy(post = post(i), place = place(i), asked = asked(picks[i].target.id).takeIf { it != choice } ?: asked)

    /** Puts all files of a send where they belong; a cancel takes back those already there. */
    private suspend fun send(fetched: List<Fetched>, failures: MutableList<Exception>): List<Delivered> {
        val delivered = mutableListOf<Delivered>()
        try {
            fetched.forEach { item ->
                val sent = attempt(failures) { deliver(item, ShareAction.SEND, link) }
                if (sent != null) delivered += sent else failed[item.place] = failures.last()
            }
        } catch (e: CancellationException) {
            delivered.forEach { it.undo() }
            throw e
        }
        val now = System.currentTimeMillis()
        // The first pick counts as used last, so the list and the share menu keep the post's order.
        recent.add(delivered.mapNotNull { it.download }.mapIndexed { i, it -> it.copy(used = now - i).with(it.place) }, now, ShareAction.SEND)
        return delivered
    }

    private suspend fun deliver(item: Fetched, action: ShareAction, link: SharedLink): Delivered {
        val known = item.known
        val shared = link.withoutTracking().url
        val own = known?.link ?: item.page ?: shared
        if (known != null && (action == ShareAction.SEND || known.action == ShareAction.SAVE)) {
            return Delivered(action, known.uri(applicationContext), known.mimeType, known.choice, known.copy(place = item.place, others = item.ids.drop(1), link = own, shared = shared, artist = item.artist))
        }
        val type = item.choice.type
        val file = item.file
        // A copy sent before is saved under the name it has.
        val name = { taken: (String) -> Boolean ->
            if (known != null) FileNames.of(file.nameWithoutExtension, null, file.extension, taken)
            else FileNames.of(item.target.title, item.artist, file.extension, taken)
        }
        val mimeType = mimeType(file, type)
        val uri: Uri?
        val location: String?
        var undo = {}
        when (action) {
            ShareAction.SAVE -> {
                uri = MediaLibrary.save(applicationContext, file, type, name)
                location = uri?.toString()
            }
            ShareAction.SEND -> {
                val sent = SentFiles.add(SentFiles.dir(applicationContext), file, name = name)
                uri = SentFiles.uri(applicationContext, sent)
                location = sent.name
                undo = { sent.delete() }
            }
        }
        val download = location?.let {
            Download(
                item.ids[0], item.target.title, link.site, item.target.thumbnail, item.choice, action, 0, it, mimeType, notifications.share, place = item.place,
                song = item.song, others = item.ids.drop(1), link = own, shared = shared, artist = item.artist,
                first = if (known != null) known.first else System.currentTimeMillis(),
            )
        }
        return Delivered(action, uri, mimeType, item.choice, download, undo)
    }

    /** The files that were sent, or saved. */
    private fun List<Delivered>.of(action: ShareAction) = filter { it.action == action }.mapNotNull { it.uri }

    private fun done(action: ShareAction, title: String, picture: Bitmap?, delivered: List<Delivered>, failures: List<Exception>, missing: List<String>): Result {
        val failed = failures.size
        val reasons = failures.map(::reason).distinct() - R.string.fetch_failed // which says nothing more
        val mimeType = commonMimeType(delivered.map { it.mimeType })
        if (share.retry) {
            // No share menu for a send: its moment may be over.
            tellEnd(notifications.savedSeveral(title, delivered.of(ShareAction.SAVE), failed, reasons, picture, missing, delivered.of(ShareAction.SEND)))
            return Result.success()
        }
        if (action == ShareAction.SAVE) {
            val single = delivered.singleOrNull()?.takeIf { failed == 0 }
            notifications.showResult(
                if (single != null) notifications.saved(title, single.uri, single.download?.key, single.choice, picture)
                else notifications.savedSeveral(title, delivered.mapNotNull { it.uri }, failed, reasons, picture, missing),
            )
            return Result.success()
        }
        if (id !in Fetches.onScreen) notifications.showResult(notifications.readyToSend(title, delivered.map { it.uri!! }, mimeType, failed, reasons, picture, missing))
        // Not the URIs: a job's output is limited to 10 KB. `RecentDownloads.handedOver` has them.
        return Result.success(workDataOf(TITLE to title, MIME_TYPE to mimeType, FAILED to failed, REASONS to reasons.toIntArray(), MISSING to missing.map { it.take(100) }.toTypedArray()))
    }

    companion object {
        private const val TAG = "FerryFetch"
        /** After so many in a row the site means it. */
        private const val REFUSALS = 5
        /** The seam that lets tests run whole jobs without the engine. */
        internal var ytDlp: suspend (Context, args: List<String>, onLine: (String) -> Unit) -> Unit = { context, args, onLine ->
            Engine.run(context) { it.execute(YoutubeDLRequest(emptyList<String>()).addCommands(args)) { _, _, line -> onLine(line) } }
        }

        /** Reading a link, without and with the account: seams for the same tests. */
        internal var resolve: suspend (Context, SharedLink) -> List<MediaItem> = { context, link -> Resolver.resolve(context, link) }
        /** Reading what is only listed so far, when it is its turn. */
        internal var item: suspend (Context, url: String, site: String) -> MediaItem = { context, url, site -> Resolver.item(context, url, site) }
        /** Whether Android has a network with internet access: a seam too, as is how long a job waits for one. */
        internal var online: (Context) -> Boolean = { context ->
            context.getSystemService(ConnectivityManager::class.java).run { getNetworkCapabilities(activeNetwork) }?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }
        internal var patience = 10 * 60_000L
        internal var withAccount: suspend (Context, SharedLink) -> List<MediaItem> = { context, link -> Resolver.withAccount(context, link) }

        /** Progress data: 0-100, or -1 while there is nothing to count. */
        const val PERCENT = "percent"
        /** Whether it waits for the connection. */
        const val WAITING = "waiting"
        /** Output data of a failed job: the string resource with the reason. */
        const val ERROR = "error"
        /** Whether the reason is that it needs an account. */
        const val LOGIN_NEEDED = "loginNeeded"
        /** Output data of a finished send. */
        const val TITLE = "title"
        const val MIME_TYPE = "mimeType"
        /** How many of the picked items could not be fetched. */
        const val FAILED = "failed"
        /** Why, as string resources. */
        const val REASONS = "reasons"
        /** The names of the first of them. */
        const val MISSING = "missing"

        private fun reason(e: Exception) = (e as? ShareFailure)?.messageRes ?: R.string.fetch_failed
    }
}

/** Null when [step] fails, which must not stop the other items. */
internal inline fun <T> attempt(failures: MutableList<Exception>, step: () -> T): T? = try {
    step()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w("FerryFetch", "item failed", e)
    failures += e
    null
}
