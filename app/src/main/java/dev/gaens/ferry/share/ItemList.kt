package dev.gaens.ferry.share

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import dev.gaens.ferry.R
import dev.gaens.ferry.fetch.MAX_PICKS
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.tellApart
import dev.gaens.ferry.search.Finds
import dev.gaens.ferry.search.Search
import dev.gaens.ferry.search.SearchField
import dev.gaens.ferry.ui.backSwipe
import dev.gaens.ferry.ui.pageMotion
import dev.gaens.ferry.ui.rememberDragSelect
import dev.gaens.ferry.ui.rememberListSpring
import dev.gaens.ferry.ui.swipeCorner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** All items of a link on a screen of their own, which moves over the sheet while [open] and back off it. [onDrag] gets all picks, the nearest to where it began first, the others only what changes. */
@Composable
fun ItemList(
    open: Boolean, items: List<MediaItem>, loading: Boolean, picks: List<String>, done: (MediaItem) -> Boolean, snackbar: SnackbarHostState,
    onToggle: (id: String) -> Unit, onDrag: (picks: List<String>, starts: Boolean) -> Unit, onPick: (ids: List<String>, on: Boolean) -> Unit, onClose: () -> Unit,
) {
    val pages = remember { SeekableTransitionState(open) }
    if (!open && !pages.currentState && !pages.targetState) return
    // The sheet is a window too, and only another one can lie over it.
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
        SideEffect {
            val window = (view.parent as DialogWindowProvider).window
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
            WindowCompat.getInsetsController(window, view).apply { isAppearanceLightStatusBars = light; isAppearanceLightNavigationBars = light }
        }
        val swipe = backSwipe(pages, open, false, enabled = open, onClose)
        rememberTransition(pages, label = "list").AnimatedContent(transitionSpec = { pageMotion(swipe, forward = targetState) }) { shown ->
            val corner by swipeCorner(swipe)
            if (shown) Surface(Modifier.fillMaxSize(), RoundedCornerShape(corner), MaterialTheme.colorScheme.background, shadowElevation = corner / 5) {
                Page(items, loading, picks, done, snackbar, onToggle, onDrag, onPick, onClose)
            } else Box(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun Page(
    items: List<MediaItem>, loading: Boolean, picks: List<String>, done: (MediaItem) -> Boolean, snackbar: SnackbarHostState,
    onToggle: (id: String) -> Unit, onDrag: (picks: List<String>, starts: Boolean) -> Unit, onPick: (ids: List<String>, on: Boolean) -> Unit, onClose: () -> Unit,
) {
    val named = remember(items) { tellApart(items.map { it.info.title }) }
    val mixed = remember(items) { items.any { it.info.photo != items[0].info.photo || it.info.hasVideo != items[0].info.hasVideo } }
    val artists = remember(items) { items.any { it.info.artist != null } }
    var query by rememberSaveable { mutableStateOf("") }
    val state = rememberLazyListState()
    val rows = rows(items, query, state)
    val found = rows.found
    fun type(typed: String) {
        query = typed
        state.requestScrollToItem(0)
    }
    BackHandler(query.isNotEmpty()) { type("") }
    val focus = LocalFocusManager.current
    LaunchedEffect(state.isScrollInProgress) { if (state.isScrollInProgress) focus.clearFocus() } // closes the keyboard

    Box(Modifier.safeDrawingPadding().imePadding()) {
        Column {
            Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClose) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) }
                if (named) SearchField(query, stringResource(if (artists) R.string.search_artist else R.string.search_title), Modifier.weight(1f).padding(end = 12.dp), ::type)
                else Text(items[0].post.orEmpty(), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.weight(1f)) {
                var starts by remember { mutableStateOf(false) }
                val drag = rememberDragSelect(state, rows.ids) { onDrag(it, starts); starts = false }
                LazyColumn(Modifier.fillMaxSize().then(drag.follow).then(rememberListSpring().modifier(state)), state) {
                    val part = if (query.isEmpty() && !loading) part(items) else null
                    if (part != null) item { Text(part(), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(found, key = { (_, item) -> item.id }) { (i, item, parts) ->
                        ListRow(item, name(item, named, i, items.size), parts, named, mixed, item.id in picks, { starts = true; drag.start(item.id, picks) }) { onToggle(item.id) }
                    }
                    if (found.isEmpty()) item { Text(stringResource(R.string.nothing_found), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
            HorizontalDivider()
            // Down here, so that no row moves when it comes and goes.
            if (loading) Text(
                loaded(items).let { if (query.isEmpty()) it else stringResource(R.string.not_all_searched, it) },
                Modifier.padding(horizontal = 16.dp).padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                PickAll(rows.items, loading, picks, done, searching = found.size < items.size, onPick)
                Button(onClose) { Text(if (picks.isEmpty()) stringResource(R.string.done) else stringResource(R.string.done_count, picks.size)) }
            }
        }
        if (query.isNotEmpty()) Finds(query, found.size)
    }
}

/** What the list shows, all items or what a search for [query] [found]: each with its index and the parts of its texts that match. */
private class Rows(val query: String, val found: List<Triple<Int, MediaItem, List<List<IntRange>>>>) {
    val items = found.map { it.second }
    val ids = items.map { it.id }
}

/** Up to here a search is over before anybody notices. A longer list is searched beside the drawing, and shows the finds from before for that moment. */
private const val SHORT = 300

@Composable
private fun rows(items: List<MediaItem>, query: String, state: LazyListState): Rows {
    val finder = remember { Finder() }
    if (query.isEmpty() || items.size <= SHORT) return remember(items, query) { finder.rows(items, query) }
    var rows by remember { mutableStateOf(finder.rows(items, "")) }
    LaunchedEffect(items, query) {
        val new = withContext(Dispatchers.Default) { finder.rows(items, query) }
        // Else the list would stay at the row that was on top. Finds that come in later move nothing.
        if (new.query != rows.query) state.requestScrollToItem(0)
        rows = new
    }
    return rows
}

private class Finder {
    /** The last items, and the search in them. */
    @Volatile private var last: Pair<List<MediaItem>, Search>? = null

    fun rows(items: List<MediaItem>, query: String): Rows {
        if (query.isEmpty()) return Rows(query, items.mapIndexed { i, item -> Triple(i, item, NOTHING) })
        val before = last
        val search = if (before?.first === items) before.second else Search(items.map { listOf(it.info.title, it.info.artist.orEmpty()) }, before?.second).also { last = items to it }
        return Rows(query, search.find(query).map { (i, parts) -> Triple(i, items[i], parts) })
    }

    private companion object {
        /** No match in the title, and none in the artist. */
        val NOTHING = listOf<List<IntRange>>(emptyList(), emptyList())
    }
}

/** Picks or unpicks [items], which are what a search left while [searching], or the next ones of them that are not [done] where not all fit. */
@Composable
fun PickAll(items: List<MediaItem>, loading: Boolean, picks: List<String>, done: (MediaItem) -> Boolean, searching: Boolean, onPick: (ids: List<String>, on: Boolean) -> Unit) {
    val more = loading && !searching && items[0].total.let { it == Listing.UNKNOWN || it != null && it > MAX_PICKS }
    val button = remember(items, picks, done, more) {
        val byId = items.associateBy { it.id }
        pickButton(items.map { it.id }, picks, more) { done(byId.getValue(it)) }
    } ?: return Box(Modifier) {} // keeps the button beside it in its place
    val (ids, on, next) = button
    TextButton({ onPick(ids, on) }) {
        Text(when {
            next -> stringResource(R.string.pick_next, ids.size)
            !searching -> stringResource(if (on) R.string.pick_all else R.string.pick_none)
            ids.size == 1 -> stringResource(if (on) R.string.pick_one else R.string.unpick_one)
            else -> stringResource(if (on) R.string.pick_these else R.string.unpick_these, ids.size)
        })
    }
}

/** How many are there while others are still loading. */
@Composable
fun loaded(items: List<MediaItem>): String {
    val total = items[0].total ?: Listing.UNKNOWN
    return if (total > items.size) stringResource(R.string.loaded_of, items.size, total) else stringResource(R.string.loaded, items.size)
}

/** What to say when [items] are not all there is. */
fun part(items: List<MediaItem>): (@Composable () -> String)? = items[0].let { first ->
    first.total?.let { { if (it == Listing.UNKNOWN) stringResource(R.string.first_ones, items.size) else stringResource(R.string.first_of, items.size, it) } } ?: if (first.top) ({ stringResource(R.string.most_played) }) else null
}
