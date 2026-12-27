package dev.gaens.ferry.share

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.FetchState
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.ShareFailure
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** How a share ends in the activity: the sheet closes and this happens. */
sealed interface ShareEnd {
    data class Message(val res: Int) : ShareEnd
    /** Go on in the background. */
    data class Save(val request: FetchRequest) : ShareEnd
    /** Hand the files to the Android share menu; [failed] more could not be fetched, for [reasons]. */
    data class Send(
        val title: String, val uris: List<Uri>, val mimeType: String, val failed: Int = 0, val reasons: List<Int> = emptyList(), val thumbnail: String? = null,
    ) : ShareEnd
    data object Close : ShareEnd
}

/** One share: resolves its link once and follows a send, surviving rotation. */
class ShareViewModel(
    private val defaults: SiteDefaults,
    private val send: (UUID, FetchRequest) -> Flow<FetchState> = { _, _ -> emptyFlow() },
    /** Fills in the sizes that the item's site left out. */
    private val askSizes: suspend (MediaInfo) -> MediaInfo = { it },
    /** The choices whose file is already there, for a `MediaItem.id`. */
    private val downloaded: suspend (String) -> Set<Choice> = { emptySet() },
    private val links: ReadLinks? = null,
    /** The link as [links] knows it. */
    private val canonical: suspend (SharedLink) -> SharedLink = { it },
    private val resolver: LinkResolver,
) : ViewModel() {
    /** The share's id, and its job's. */
    val id: UUID = UUID.randomUUID()
    /** Closed until it is known that no site default skips the sheet. */
    val state = MutableStateFlow<SheetState>(SheetState.Closed)
    val end = MutableStateFlow<ShareEnd?>(null)
    /** A confirmed save that waits for the storage permission (Android 9 and older). */
    var pendingSave: FetchRequest? = null
    private lateinit var link: SharedLink
    private lateinit var action: ShareAction
    private var reading: Job? = null
    /** A default whose link is still being read here, so that no job knows of it yet. */
    private var unread: Choice? = null
    private val fetching get() = state.value as? SheetState.Fetching
    /** Names the share in a notification: the post or item once known, its site before that. */
    val title: String get() = fetching?.let { (if (it.count > 1) it.item?.post else null) ?: it.item?.info?.title } ?: link.site
    val thumbnail: String? get() = fetching?.item?.info?.thumbnail

    fun start(link: SharedLink, action: ShareAction) {
        if (::link.isInitialized) return
        this.link = link
        this.action = action
        reading = viewModelScope.launch {
            val default = defaults.get(link.site, action)
            if (default != null && action == ShareAction.SAVE && link.holdsOne) {
                end.value = ShareEnd.Save(FetchRequest(action, default, link.url)) // the job reads the link
                return@launch
            }
            unread = default
            state.value = if (default != null && action == ShareAction.SEND) SheetState.Fetching(null, null) else SheetState.Loading
            val address = canonical(link)
            val known = links?.let { withContext(Dispatchers.IO) { it.get(address.url) } }
            val shown = known != null && (default == null || asks(known))
            if (known != null && shown) show(ready(known, default))
            if (known != null && !shown) {
                val item = known.single()
                if (Options.fit(default!!, item.info) in downloaded(item.id)) {
                    unread = null
                    return@launch fetch(known, known, default)
                }
            }
            val items = try {
                resolver.resolve(address)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FerryShare", "resolve failed", e)
                if (shown) return@launch // the sheet goes on with what it has
                unread = null
                end.value = ShareEnd.Message((e as? ShareFailure)?.messageRes ?: R.string.link_unreadable)
                return@launch
            }
            keep(address, items)
            if (!shown && default != null && !asks(items)) {
                unread = null
                return@launch fetch(items, items, default)
            }
            if (!shown) show(ready(items, default))
            val sized = coroutineScope { items.map { async { it.copy(info = askSizes(it.info)) } }.awaitAll() }
            keep(address, sized)
            val ready = ready(sized, default)
            // The user may have pressed the button meanwhile.
            state.update { if (it is SheetState.Ready) ready else it }
        }
    }

    /** A default skips the choices only where there is nothing to pick and nothing to know first. */
    private fun asks(items: List<MediaItem>) = items.size > 1 || items.any { it.info.preview }

    private fun show(ready: SheetState.Ready) {
        unread = null // the user picks now
        state.value = ready
    }

    private suspend fun ready(items: List<MediaItem>, default: Choice?): SheetState.Ready {
        val offer = Options.offer(items.map { it.info })
        val video = items.map { it.info }.filterNot { it.photo }.maxByOrNull { it.heights.maxOrNull() ?: 0 }
        val initial = if (default != null && video != null) Options.fit(default, video) else offer.initial
        return SheetState.Ready(items, offer.copy(initial = initial), items.associate { it.id to downloaded(it.id) })
    }

    private suspend fun keep(address: SharedLink, items: List<MediaItem>) {
        if (links != null) withContext(Dispatchers.IO) { links.put(address.url, items) }
    }

    /**
     * The user switches away. Android may drop the sheet now, so a share with a default whose link is
     * still being read here goes to the job, which reads the link itself. A save is returned, for the
     * activity to start.
     */
    fun leave(): FetchRequest? {
        val request = takeUnread() ?: return null
        if (action == ShareAction.SAVE) return request
        viewModelScope.launch { follow(null, 1, request) }
        return null
    }

    /**
     * The user closes the sheet, which ends this share before its action button and lets a running
     * send go on. One whose link is still being read here is returned, for the activity to start.
     */
    fun close(): FetchRequest? = if (state.value is SheetState.Fetching) takeUnread() else null

    private fun takeUnread(): FetchRequest? = unread?.let {
        unread = null
        reading?.cancel()
        FetchRequest(action, it, link.url)
    }

    /** The sheet's action button. */
    fun confirm(picked: List<MediaItem>, choice: Choice, remember: Boolean) {
        reading?.cancel() // at most a second read or the sizes, and the job should not wait for the engine
        val items = (state.value as? SheetState.Ready)?.items ?: picked
        state.value = if (action == ShareAction.SEND) SheetState.Fetching(picked.first(), null, picked.size) else SheetState.Closed
        viewModelScope.launch {
            // Before the end: closing the activity would cancel the write.
            if (remember) defaults.set(SiteDefault(link.site, action, choice))
            fetch(items, picked, choice)
        }
    }

    private suspend fun fetch(items: List<MediaItem>, picked: List<MediaItem>, choice: Choice) {
        val request = FetchRequest.of(action, choice, link.url, items, picked)
        if (action == ShareAction.SEND) follow(picked.first(), picked.size, request) else end.value = ShareEnd.Save(request)
    }

    private suspend fun follow(item: MediaItem?, count: Int, request: FetchRequest) {
        send(id, request).collect {
            when (it) {
                is FetchState.Running -> state.value = SheetState.Fetching(item, it.percent, count)
                is FetchState.Done -> end.value = ShareEnd.Send(it.title, it.uris, it.mimeType, it.failed, it.reasons, it.thumbnail)
                is FetchState.Failed -> end.value = ShareEnd.Message(it.messageRes)
                FetchState.Cancelled -> end.value = ShareEnd.Close
            }
        }
    }
}
