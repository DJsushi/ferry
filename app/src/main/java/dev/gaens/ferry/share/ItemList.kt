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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.tellApart
import dev.gaens.ferry.search.Search
import dev.gaens.ferry.ui.backSwipe
import dev.gaens.ferry.ui.pageMotion
import dev.gaens.ferry.ui.rememberDragSelect
import dev.gaens.ferry.ui.swipeCorner
import kotlinx.coroutines.delay

/** All items of a link on a screen of their own, which moves over the sheet while [open] and back off it. [onDrag] gets all picks, the others only what changes. */
@Composable
fun ItemList(
    open: Boolean, items: List<MediaItem>, picks: List<String>, snackbar: SnackbarHostState,
    onToggle: (id: String) -> Unit, onDrag: (picks: List<String>) -> Unit, onPick: (ids: List<String>, on: Boolean) -> Unit, onClose: () -> Unit,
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
                Page(items, picks, snackbar, onToggle, onDrag, onPick, onClose)
            } else Box(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun Page(
    items: List<MediaItem>, picks: List<String>, snackbar: SnackbarHostState,
    onToggle: (id: String) -> Unit, onDrag: (picks: List<String>) -> Unit, onPick: (ids: List<String>, on: Boolean) -> Unit, onClose: () -> Unit,
) {
    val named = tellApart(items.map { it.info.title })
    val mixed = items.map { it.info.photo to it.info.hasVideo }.distinct().size > 1
    var query by rememberSaveable { mutableStateOf("") }
    val search = remember(items) { Search(items.map { listOf(it.info.title, it.info.artist.orEmpty()) }) }
    val hits = remember(search, query) { search.find(query) }
    val found = hits.map { (i, parts) -> Triple(i, items[i], parts) }
    val foundItems = found.map { it.second }
    val state = rememberLazyListState()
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
                if (named) SearchField(query, items.any { it.info.artist != null }, Modifier.weight(1f).padding(end = 12.dp), ::type)
                else Text(items[0].post.orEmpty(), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.weight(1f)) {
                val drag = rememberDragSelect(state, foundItems.map { it.id }, onSelect = onDrag)
                LazyColumn(Modifier.fillMaxSize().then(drag.follow), state) {
                    val part = if (query.isEmpty()) part(items) else null
                    if (part != null) item { Text(part(), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    items(found, key = { (_, item) -> item.id }) { (i, item, parts) ->
                        ListRow(item, name(item, named, i, items.size), parts, named, mixed, item.id in picks, { drag.start(item.id, picks) }) { onToggle(item.id) }
                    }
                    if (found.isEmpty()) item { Text(stringResource(R.string.nothing_found), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
            HorizontalDivider()
            FlowRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                PickAll(foundItems, picks, searching = found.size < items.size, onPick)
                Button(onClose) { Text(if (picks.isEmpty()) stringResource(R.string.done) else stringResource(R.string.done_count, picks.size)) }
            }
        }
        Finds(query, found.size)
    }
}

@Composable
private fun SearchField(query: String, artists: Boolean, modifier: Modifier, onQuery: (String) -> Unit) {
    val focus = LocalFocusManager.current
    TextField(
        query, onQuery, modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.extraLarge,
        label = { Text(stringResource(if (artists) R.string.search_artist else R.string.search_title), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = if (query.isEmpty()) null else ({ IconButton({ onQuery("") }) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.clear_search)) } }),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search), keyboardActions = KeyboardActions { focus.clearFocus() },
        colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
    )
}

/** Tells a screen reader how many items a search left, once typing pauses. */
@Composable
private fun Finds(query: String, count: Int) {
    val text = if (count == 0) stringResource(R.string.nothing_found) else stringResource(R.string.found_count, count)
    var said by remember { mutableStateOf("") }
    LaunchedEffect(query, count) {
        said = ""
        if (query.isNotEmpty()) {
            delay(1000)
            said = text
        }
    }
    if (said.isNotEmpty()) Box(Modifier.size(1.dp).semantics { liveRegion = LiveRegionMode.Polite; contentDescription = said })
}

/** Picks or unpicks all of [items], which are what a search left while [searching]. */
@Composable
fun PickAll(items: List<MediaItem>, picks: Collection<String>, searching: Boolean, onPick: (ids: List<String>, on: Boolean) -> Unit) {
    if (items.isEmpty()) return Box(Modifier) {} // keeps the button beside it in its place
    val ids = items.map { it.id }
    val all = picks.containsAll(ids)
    TextButton({ onPick(ids, !all) }) {
        Text(when {
            !searching -> stringResource(if (all) R.string.pick_none else R.string.pick_all)
            items.size == 1 -> stringResource(if (all) R.string.unpick_one else R.string.pick_one)
            else -> stringResource(if (all) R.string.unpick_these else R.string.pick_these, items.size)
        })
    }
}

/** What to say when [items] are not all there is. */
fun part(items: List<MediaItem>): (@Composable () -> String)? = items[0].let { first ->
    first.total?.let { { stringResource(R.string.first_of, items.size, it) } } ?: if (first.top) ({ stringResource(R.string.most_played) }) else null
}
