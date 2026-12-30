package dev.gaens.ferry.recent

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CHIPS = listSaver<Set<Chip>, String>({ chips -> chips.flatMap { listOf(it.kind.name, it.value) } }, { it.chunked(2) { (kind, value) -> Chip(Kind.valueOf(kind), value) }.toSet() })

/** A search, from its icon to its results, which have a [place] of their own, so that leaving it leads back to where the list or page was. */
class SearchState(on: MutableState<Boolean>, query: MutableState<String>, chosen: MutableState<Set<Chip>>, val place: LazyListState) {
    var on by on
        private set
    var query by query
        private set
    var chosen by chosen
        private set
    val filtering get() = on && (query.isNotBlank() || chosen.isNotEmpty())
    /** What was found last. */
    internal var results by mutableStateOf<Results?>(null)
    val shown get() = results.takeIf { filtering }
    /** Whether the screen was turned during a search, whose results are not there again yet. */
    var restoring by mutableStateOf(filtering)
        internal set
    internal var search by mutableStateOf<RecentSearch?>(null)
    var chips by mutableStateOf(emptyList<Chip>())
        internal set
    /** How many files each choice would leave. */
    var counts by mutableStateOf(emptyMap<Chip, Int>())
        internal set
    /** Whether the results of a new text are still to come. */
    internal var toTop by mutableStateOf(false)
    val field = FocusRequester()
    /** Whether the field is to come up ready to type in. */
    var typing by mutableStateOf(false)

    /** Opens over what shows in [list]. */
    fun start(list: LazyListState) {
        place.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
        on = true
        typing = true
    }

    fun ask(text: String = query, chips: Set<Chip> = chosen) {
        query = text
        chosen = chips
        toTop = true
        if (text.isBlank() && chips.isEmpty()) place.requestScrollToItem(0) // everything shows at once
    }

    fun end() {
        on = false
        query = ""
        chosen = emptySet()
    }
}

/** The search in the list of these [files] or, with [page], on the page of the share that they are. */
@Composable
fun rememberSearch(files: List<Download>?, grouped: Boolean, now: Long, page: Boolean = false): SearchState {
    val on = rememberSaveable { mutableStateOf(false) }
    val query = rememberSaveable { mutableStateOf("") }
    val chosen = rememberSaveable(stateSaver = CHIPS) { mutableStateOf(emptySet<Chip>()) }
    val place = rememberLazyListState()
    val state = remember { SearchState(on, query, chosen, place) }
    val focus = LocalFocusManager.current
    LaunchedEffect(place.isScrollInProgress) { if (place.isScrollInProgress) focus.clearFocus() } // closes the keyboard
    LaunchedEffect(state.on, files) {
        state.search = if (state.on && files != null) withContext(Dispatchers.Default) { RecentSearch(files, page) } else null
    }
    LaunchedEffect(state.search, state.query, state.chosen, grouped, now) {
        if (state.filtering) state.results = state.search?.let { withContext(Dispatchers.Default) { it.results(state.query, state.chosen, grouped, now) } } ?: return@LaunchedEffect
        else state.results = null
        if (state.toTop) place.requestScrollToItem(0)
        state.toTop = false
        state.restoring = false
        state.search?.let { state.counts = withContext(Dispatchers.Default) { it.counts(state.query, state.chosen) } }
    }
    state.search?.let { search -> state.chips = remember(search, state.chosen) { search.chips(state.chosen) } } // they stay while they fold up
    return state
}
