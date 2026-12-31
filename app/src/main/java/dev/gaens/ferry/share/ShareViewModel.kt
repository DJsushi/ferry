package dev.gaens.ferry.share

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.FetchState
import dev.gaens.ferry.fetch.Fetches
import dev.gaens.ferry.fetch.MAX_PICKS
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.LoginNeeded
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
        val missing: List<String> = emptyList(),
    ) : ShareEnd
    /** Try the failed downloads again, now with the account. */
    data object Retry : ShareEnd
    data object Close : ShareEnd
}

/** One share: resolves its link once and follows a send, surviving rotation. */
class ShareViewModel(
    private val defaults: SiteDefaults,
    private val send: (UUID, FetchRequest) -> Flow<FetchState> = { _, _ -> emptyFlow() },
    /** Fills in the sizes that the item's site left out. */
    private val askSizes: suspend (MediaItem) -> MediaInfo = { it.info },
    /** The choices whose file is already there, for each `MediaItem.id` that has any. */
    private val downloaded: suspend (items: Set<String>) -> Map<String, Set<Choice>> = { emptyMap() },
    /** The choices that Ferry lists as downloaded for this action, with or without a file. */
    private val done: suspend (items: Set<String>, ShareAction) -> Map<String, Set<Choice>> = { _, _ -> emptyMap() },
    /** Those that failed with this action for a reason that another try would not change. */
    private val hopeless: suspend (items: Set<String>, ShareAction) -> Set<String> = { _, _ -> emptySet() },
    private val links: ReadLinks? = null,
    /** The link as [links] knows it. */
    private val canonical: suspend (SharedLink) -> SharedLink = { it },
    private val accounts: Accounts? = null,
    /** Reads the link with the account, for which it opens one page. */
    private val withAccount: LinkResolver = LinkResolver { throw LoginNeeded() },
    private val resolver: LinkResolver,
) : ViewModel() {
    /** The share's id, and its job's. */
    var id: UUID = UUID.randomUUID()
        private set
    /** Closed until it is known that no site default skips the sheet. */
    val state = MutableStateFlow<SheetState>(SheetState.Closed)
    val end = MutableStateFlow<ShareEnd?>(null)
    /** A confirmed save that waits for the storage permission (Android 9 and older). */
    var pendingSave: FetchRequest? = null
    private lateinit var link: SharedLink
    /** [link] as [links] knows it. */
    private var address: SharedLink? = null
    private lateinit var action: ShareAction
    private var reading: Job? = null
    /** A default whose link is still being read here, so that no job knows of it yet. */
    private var unread: Choice? = null
    /** Only the question about the account, for another try of failed downloads. Their job then opens the page. */
    private var retry = false
    /** Whether this share may still open its one page with the account. */
    private var page = false
    val url: String get() = link.url
    /** The site whose account can read the link; null where Ferry uses none. */
    private val site: Site? get() = Site.of(url)
    private val fetching get() = state.value as? SheetState.Fetching
    /** Names the share in a notification: the post or item once known, its site before that. */
    val title: String get() = fetching?.let { (if (it.count > 1) it.item?.post else null) ?: it.item?.info?.title } ?: link.site
    val thumbnail: String? get() = fetching?.item?.info?.thumbnail

    /** With [ask] the link is known to need an account, and the question comes first. With [retry] nothing comes after it. */
    fun start(link: SharedLink, action: ShareAction, ask: Boolean = false, retry: Boolean = false) {
        if (::link.isInitialized) return
        this.link = link
        this.action = action
        this.retry = retry
        reading = viewModelScope.launch {
            if (ask && accounts != null) return@launch needAccount(accounts)
            page = accounts != null && site?.let { withContext(Dispatchers.IO) { !accounts.asks(it) } } == true
            if (retry && accounts != null) return@launch needAccount(accounts)
            val default = defaults.get(link.site, action)
            if (default != null && action == ShareAction.SAVE && link.holdsOne) {
                end.value = ShareEnd.Save(FetchRequest(action, default, link.url, page = page)) // the job reads the link
                return@launch
            }
            unread = default
            state.value = if (default != null && action == ShareAction.SEND) SheetState.Fetching(null, null) else SheetState.Loading
            val address = canonical(link).also { address = it }
            val known = known(address)
            if (accounts != null && known != null && known.any { it.account }) return@launch needAccount(accounts)
            var shown = known != null && (default == null || asks(known))
            // Known only in part when the last share ended before the whole list was there.
            if (known != null && shown) show(ready(known, default, loading = known.isPart()))
            if (known != null && !shown) {
                val item = known.single()
                if (Options.fit(default!!, item.info) in downloaded(setOf(item.id))[item.id].orEmpty()) {
                    unread = null
                    return@launch fetch(known, known, default)
                }
            }
            var loaded: List<MediaItem>? = null
            val items = try {
                resolver.resolve(address, known.orEmpty()) { part ->
                    withContext(Dispatchers.Main.immediate) {
                        // What is known stays until the new reading is complete, or it would shrink and grow again.
                        if (!shown || known == null || known.isPart() && part.size > known.size) {
                            show(ready(part, default, loading = true))
                            loaded = part
                            shown = true
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FerryShare", "resolve failed", e)
                if (shown) { // the sheet goes on with what it has
                    loaded?.let { keep(address, it) }
                    return@launch loadingEnds()
                }
                unread = null
                return@launch if (e is LoginNeeded && accounts != null) needAccount(accounts) else fail(e)
            }
            // Broke off before it came as far as the last time.
            if (known != null && shown && items.isPart() && items.size < known.size) return@launch loadingEnds()
            keep(address, items)
            goOn(address, items, default, shown)
        }
    }

    /** Whether more of this playlist could be loaded. */
    private fun List<MediaItem>.isPart() = this[0].total != null && size < Listing.MAX_ITEMS

    private fun loadingEnds() = state.update { if (it is SheetState.Ready) it.copy(loading = false) else it }

    private fun fail(e: Exception) {
        end.value = ShareEnd.Message((e as? ShareFailure)?.messageRes ?: R.string.link_unreadable)
    }

    /** Offers what the link holds, unless a [default] makes that needless. */
    private suspend fun goOn(address: SharedLink, items: List<MediaItem>, default: Choice?, shown: Boolean) {
        if (!shown && default != null && !asks(items)) {
            unread = null
            return fetch(items, items, default)
        }
        if (!shown) show(ready(items, default))
        // Only a list's own items have no formats yet, and there may be thousands.
        val sized = if (items.all { it.listed }) items else coroutineScope { items.map { async { it.copy(info = askSizes(it)) } }.awaitAll() }.also { keep(address, it) }
        val ready = ready(sized, default)
        // The user may have pressed the button meanwhile.
        if (state.value is SheetState.Ready) show(ready)
    }

    /**
     * The link can only be read with the account. Without a question only when the warning is off, which [page] says; a
     * [refused] account is always asked about.
     */
    private suspend fun needAccount(accounts: Accounts, refused: LoginNeeded? = null) {
        unread = null
        val site = site ?: return fail(refused ?: ShareFailure(R.string.login_required))
        val ask = withContext(Dispatchers.IO) {
            when {
                !accounts.signedIn(site) -> if (refused?.messageRes == R.string.signed_out_of) Ask.SIGNED_OUT else Ask.SIGN_IN
                accounts.paused(site) -> Ask.PAUSED
                page && refused == null -> null
                else -> Ask.TRY
            }
        }
        if (ask == null) readWithAccount(accounts) else state.value = SheetState.Login(ask, site)
    }

    /** The user is back from the sign-in page, or from anywhere else. */
    fun returned() {
        val before = (state.value as? SheetState.Login)?.ask ?: return
        if (before == Ask.TRY || accounts == null) return
        page = false // a new login, or a look at the site: the warning comes in any case
        reading = viewModelScope.launch { needAccount(accounts, if (before == Ask.SIGNED_OUT) LoginNeeded(R.string.signed_out_of) else null) }
    }

    /** The user's yes to [Ask.TRY], for this share. With [dontAsk] it counts for the next ones too. */
    fun useAccount(dontAsk: Boolean) {
        val site = (state.value as? SheetState.Login)?.takeIf { it.ask == Ask.TRY }?.site ?: return
        if (accounts == null) return
        state.value = SheetState.Loading
        page = true
        reading = viewModelScope.launch {
            if (dontAsk) withContext(Dispatchers.IO) { accounts.setAsks(site, false) }
            readWithAccount(accounts)
        }
    }

    private suspend fun readWithAccount(accounts: Accounts) {
        if (retry) {
            end.value = ShareEnd.Retry
            return
        }
        val default = defaults.get(link.site, action)
        state.value = SheetState.Loading // also with a default: nothing would go on if the user closed the sheet now
        val address = canonical(link)
        // What was read before needs no page here; the job may need it, if the addresses have expired.
        val items = known(address)?.takeIf { it.all { item -> item.account } } ?: try {
            page = false
            withAccount.resolve(address).also { keep(address, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FerryShare", "account failed", e)
            return if (e is LoginNeeded) needAccount(accounts, e) else fail(e)
        }
        goOn(address, items, default, shown = false)
    }

    private suspend fun known(address: SharedLink) = links?.let { withContext(Dispatchers.IO) { it.get(address.url) } }

    /** A default skips the choices only where there is nothing to pick and nothing to know first. */
    private fun asks(items: List<MediaItem>) = items.size > 1 || items.any { it.info.preview }

    private fun show(ready: SheetState.Ready) {
        unread = null // the user picks now
        state.value = ready
        if (ready.items.size > MAX_PICKS && !ready.loading) viewModelScope.launch { lookUp(ready) }
    }

    /** Looks for the files of a long list while the sheet is already there: Android is asked about each file. */
    private suspend fun lookUp(ready: SheetState.Ready) {
        val downloaded = downloaded(ready.items.ids())
        state.update { if (it is SheetState.Ready && it.items === ready.items) it.copy(downloaded = downloaded) else it }
    }

    private fun List<MediaItem>.ids() = mapTo(HashSet()) { it.id }

    private suspend fun ready(items: List<MediaItem>, default: Choice?, loading: Boolean = false): SheetState.Ready {
        val offer = Options.offer(items.map { it.info })
        val video = items.map { it.info }.filterNot { it.photo }.maxByOrNull { it.heights.maxOrNull() ?: 0 }
        val initial = if (default != null && video != null) Options.fit(default, video) else offer.initial
        val before = (state.value as? SheetState.Ready)?.downloaded.orEmpty()
        val long = items.size > MAX_PICKS
        val done = if (long || loading) done(items.ids(), action) else emptyMap()
        val hopeless = if (long || loading) hopeless(items.ids(), action) else emptySet()
        return SheetState.Ready(items, offer.copy(initial = initial), if (long) before else downloaded(items.ids()), loading, done, hopeless, link.part)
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
        FetchRequest(action, it, link.url, page = page)
    }

    /** The sheet's action button. */
    fun confirm(picked: List<MediaItem>, choice: Choice, remember: Boolean) {
        reading?.cancel() // at most a second read, the rest of a list or the sizes, and the job should not wait for the engine
        val ready = state.value as? SheetState.Ready
        val items = ready?.items ?: picked
        state.value = if (action == ShareAction.SEND) SheetState.Fetching(picked.first(), null, picked.size) else SheetState.Closed
        viewModelScope.launch {
            if (ready?.loading == true) address?.let { keep(it, items) } // where the job looks for the picks
            // Before the end: closing the activity would cancel the write.
            if (remember) defaults.set(SiteDefault(link.site, action, choice))
            fetch(items, picked, choice)
        }
    }

    private suspend fun fetch(items: List<MediaItem>, picked: List<MediaItem>, choice: Choice) {
        val request = FetchRequest.of(action, choice, link.url, items, picked, page)
        if (action == ShareAction.SEND) follow(picked.first(), picked.size, request) else end.value = ShareEnd.Save(request)
    }

    private suspend fun follow(item: MediaItem?, count: Int, request: FetchRequest) {
        send(id, request).collect {
            when (it) {
                is FetchState.Running -> state.value = SheetState.Fetching(item, it.percent, count, it.waiting)
                is FetchState.Done -> end.value = ShareEnd.Send(it.title, it.uris, it.mimeType, it.failed, it.reasons, it.thumbnail, it.missing)
                is FetchState.Failed -> if (it.loginNeeded && accounts != null) {
                    // A finished job's id cannot be used again.
                    val old = id
                    id = UUID.randomUUID()
                    if (Fetches.onScreen.remove(old)) Fetches.onScreen += id
                    needAccount(accounts, LoginNeeded(it.messageRes))
                } else end.value = ShareEnd.Message(it.messageRes)
                FetchState.Cancelled -> end.value = ShareEnd.Close
            }
        }
    }
}
