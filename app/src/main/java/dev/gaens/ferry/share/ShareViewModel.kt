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
import dev.gaens.ferry.fetch.FetchTarget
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
    /** Hand the file to the Android share menu. */
    data class Send(val title: String, val uri: Uri, val mimeType: String) : ShareEnd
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
    /** A send default whose link is still being read here, so that no job knows of it yet. */
    private var unread: Choice? = null
    /** Names the share in a notification: the item once known, its site before that. */
    val title: String get() = (state.value as? SheetState.Fetching)?.item?.info?.title ?: link.site

    fun start(link: SharedLink, action: ShareAction) {
        if (::link.isInitialized) return
        this.link = link
        this.action = action
        reading = viewModelScope.launch {
            val default = defaults.get(link.site, action)
            if (default != null && action == ShareAction.SAVE) {
                end.value = ShareEnd.Save(FetchRequest(action, default, link.url)) // the job reads the link
                return@launch
            }
            unread = default
            state.value = if (default == null) SheetState.Loading else SheetState.Fetching(null, null)
            val address = canonical(link)
            val known = links?.let { withContext(Dispatchers.IO) { it.get(address.url) } }
            if (known != null && default == null) state.value = ready(known)
            if (known != null && default != null) {
                val choice = Options.fit(default, known.info)
                if (choice in downloaded(known.id)) {
                    unread = null
                    return@launch send(known, choice)
                }
            }
            val item = try {
                resolver.resolve(address).single() // v1: one item per share
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FerryShare", "resolve failed", e)
                if (known != null && default == null) return@launch // the sheet goes on with what it has
                unread = null
                end.value = ShareEnd.Message((e as? ShareFailure)?.messageRes ?: R.string.link_unreadable)
                return@launch
            }
            keep(address, item)
            if (default == null) {
                if (known == null) state.value = ready(item)
                val sized = item.copy(info = askSizes(item.info))
                keep(address, sized)
                val ready = ready(sized)
                // The user may have pressed the button meanwhile.
                state.update { if (it is SheetState.Ready) ready else it }
            } else {
                unread = null
                send(item, Options.fit(default, item.info))
            }
        }
    }

    private suspend fun ready(item: MediaItem) = SheetState.Ready(item, Options.offer(item.info), downloaded(item.id))

    private suspend fun keep(address: SharedLink, item: MediaItem) {
        if (links != null) withContext(Dispatchers.IO) { links.put(address.url, item) }
    }

    /**
     * The user switches away. Android may drop the sheet now, so a send default whose link is still
     * being read here goes to the job, which reads the link itself.
     */
    fun leave() {
        val choice = unread ?: return
        unread = null
        reading?.cancel()
        viewModelScope.launch { follow(null, FetchRequest(action, choice, link.url)) }
    }

    /** The sheet's action button. */
    fun confirm(item: MediaItem, choice: Choice, remember: Boolean) {
        reading?.cancel() // at most a second read or the sizes, and the job should not wait for the engine
        state.value = if (action == ShareAction.SEND) SheetState.Fetching(item, null) else SheetState.Closed
        viewModelScope.launch {
            // Before the end: closing the activity would cancel the write.
            if (remember) defaults.set(SiteDefault(link.site, action, choice))
            if (action == ShareAction.SEND) send(item, choice)
            else end.value = ShareEnd.Save(FetchRequest(action, choice, link.url, FetchTarget.of(item)))
        }
    }

    private suspend fun send(item: MediaItem, choice: Choice) =
        follow(item, FetchRequest(ShareAction.SEND, choice, link.url, FetchTarget.of(item)))

    private suspend fun follow(item: MediaItem?, request: FetchRequest) {
        send(id, request).collect {
            when (it) {
                is FetchState.Running -> state.value = SheetState.Fetching(item, it.percent)
                is FetchState.Done -> end.value = ShareEnd.Send(it.title, it.uri, it.mimeType)
                is FetchState.Failed -> end.value = ShareEnd.Message(it.messageRes)
                FetchState.Cancelled -> end.value = ShareEnd.Close
            }
        }
    }
}
