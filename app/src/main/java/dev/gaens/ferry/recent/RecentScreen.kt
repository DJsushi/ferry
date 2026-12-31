package dev.gaens.ferry.recent

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Badge
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.running
import dev.gaens.ferry.help.Steps
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.running.RunningItem
import dev.gaens.ferry.running.RunningRow
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.search.Finds
import dev.gaens.ferry.search.SearchField
import dev.gaens.ferry.search.marked
import dev.gaens.ferry.share.Choices
import dev.gaens.ferry.share.LocalPicturesWait
import dev.gaens.ferry.share.Picture
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SupportedApp
import dev.gaens.ferry.share.qualityAndFormat
import dev.gaens.ferry.share.rememberThumbnail
import dev.gaens.ferry.share.typeLabel
import dev.gaens.ferry.ui.Appear
import dev.gaens.ferry.ui.DateHandle
import dev.gaens.ferry.ui.DateItem
import dev.gaens.ferry.ui.Fade
import dev.gaens.ferry.ui.Flight
import dev.gaens.ferry.ui.ItemKind
import dev.gaens.ferry.ui.Strip
import dev.gaens.ferry.ui.TopSpring
import dev.gaens.ferry.ui.backSwipe
import dev.gaens.ferry.ui.effects
import dev.gaens.ferry.ui.fastEffects
import dev.gaens.ferry.ui.moving
import dev.gaens.ferry.ui.pageMotion
import dev.gaens.ferry.ui.rememberDragSelect
import dev.gaens.ferry.ui.rememberFlight
import dev.gaens.ferry.ui.selectable
import dev.gaens.ferry.ui.spatial
import dev.gaens.ferry.ui.swipeCorner
import dev.gaens.ferry.ui.theme.FerryTheme
import java.util.UUID
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What Ferry downloaded, one row per share or per file; grey where the file is gone. A null [downloads] means it is still
 * being read. [onSend] gets only what has a file, and [onSave] of that only what was sent. [onRemove] gets a function that waits until the user took the removal back or let it stand.
 * The page of the share with the job [asked] opens, or the list if it has none; [onAsked] says that this was done.
 * The shares that are [running] stand at the top, and until they end their files are only on their pages. Retries among them show in the rows of what failed.
 * [onRetry] and [onCancelRetry] get failed or missing downloads of one share. For [hint] and [onHeld] see [DateHandle].
 * Each of the [taps] on the open tab leads to the top of what is on the screen. The row with the key [song] is marked, as [playing] or paused.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentScreen(
    downloads: List<Download>?,
    grouped: Boolean,
    onGrouped: (Boolean) -> Unit,
    onOpen: (Download) -> Unit,
    onSend: (List<Download>) -> Unit,
    onRemove: (List<Download>, undone: suspend () -> Boolean) -> Unit,
    onSave: (List<Download>) -> Unit = {},
    onPaste: () -> Unit = {},
    onAgain: (link: String, ShareAction) -> Unit = { _, _ -> },
    clock: () -> Long = System::currentTimeMillis,
    asked: Int? = null,
    onAsked: () -> Unit = {},
    running: List<RunningShare> = emptyList(),
    onCancel: (RunningShare) -> Unit = {},
    onCancelItem: (RunningShare, item: String) -> Unit = { _, _ -> },
    onRetry: (List<Download>) -> Unit = {},
    onSignIn: (Download) -> Unit = {},
    onCancelRetry: (List<Download>) -> Unit = {},
    hint: Boolean = false,
    onHeld: (understood: Boolean) -> Unit = {},
    taps: Flow<Unit> = emptyFlow(),
    song: String? = null,
    playing: Boolean = false,
) {
    val (retries, running) = remember(running) { running.partition { it.retry } }
    val groups = remember(downloads) { downloads.orEmpty().groups() }
    val jobs = running.map { it.job }.toSet()
    /** What the lists show below the running shares. */
    val listed = remember(downloads, jobs) { downloads.orEmpty().filter { it.job !in jobs } }
    val listedGroups = remember(groups, jobs) { groups.filter { it[0].job !in jobs } }
    fun page(job: Int?): Page? {
        val files = groups.find { it[0].job == job }.orEmpty()
        val share = running.find { it.job == job && it.items.size > 1 }
        return if (files.isEmpty() && share == null) null else Page(files.sortedBy { it.failed == null }, share) // failed ones first, or nobody would find one among 50
    }
    /** The job of the group whose page is open. */
    var openJob by rememberSaveable { mutableStateOf<Int?>(null) }
    val open = page(openJob)
    val now = now(clock)
    val above = running.map { it.job }
    /** What the groups, for true, and the files consist of. */
    val whole = remember(listed, listedGroups, above, now) { listOf(true, false).associateWith { Whole(listed.takeIf { _ -> !it }, listedGroups, above, now) } }
    // Beside the drawing: with thousands of rows a swipe would else begin with a jerk.
    LaunchedEffect(whole) { withContext(Dispatchers.Default) { whole.values.forEach { it.items } } }
    val listSearch = rememberSearch(downloads, grouped, now)
    // Each page starts without one, and at its top. Here and not in the page, which would not find its place again after the settings.
    val (pageSearch, pageState) = key(openJob) { rememberSearch(open?.files, grouped, now, page = true) to rememberLazyListState() }
    /** That of what is on the screen. */
    val search = if (open != null) pageSearch else listSearch
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val pickedRows = if (selected.isEmpty()) emptyList() else (search.shown?.rows ?: open?.let { rows(it.files, emptyList()) } ?: whole.getValue(grouped).rows).filterKeys { it in selected }.values
        .filter { files -> files.any { !it.retrying } }
    val picked = pickedRows.flatten().filterNot { it.retrying } // whose file is on the way
    val toSend = picked.filter { it.location != null }
    val toSave = toSend.filter { it.action == ShareAction.SEND }
    val selecting = picked.isNotEmpty()
    BackHandler(selecting) { selected = emptyList() }
    val pages = remember { SeekableTransitionState(openJob.takeIf { open != null }) }
    val swipe = backSwipe(pages, openJob.takeIf { open != null }, null, enabled = open != null && !selecting && !search.on) { openJob = null }

    // Kept while a group's page is open, so that going back leads to the same place.
    val groupsState = rememberLazyListState()
    val filesState = rememberLazyListState()
    // A list at its top stays there when the first running share comes, which it would else show only after scrolling up. One that did not show yet, as a page is open, cannot tell whether it can scroll.
    var wasRunning by remember { mutableStateOf(running.isNotEmpty()) }
    SideEffect {
        if (running.isNotEmpty() && !wasRunning) for (state in listOf(groupsState, filesState, listSearch.place)) if (state.firstVisibleItemIndex == 0 && state.firstVisibleItemScrollOffset == 0) state.requestScrollToItem(0)
        wasRunning = running.isNotEmpty()
    }
    /** The row where the switch left the hidden list, and the one that it led to in this list. */
    var switched by rememberSaveable { mutableStateOf<Pair<Place, Place>?>(null) }
    /** The next [switched], which counts once the other list has arrived. */
    var led by remember { mutableStateOf(switched) }
    /** Leads the hidden list to what shows at the top of this one, or back to where it was if this one stands as the switch left it. */
    fun leadOther() {
        val (state, other) = if (grouped) groupsState to filesState else filesState to groupsState
        val shown = state.shown().ifEmpty { return }
        val rows = whole.getValue(grouped).rows
        val others = whole.getValue(!grouped).rows
        val keys = whole.getValue(!grouped).items.map { it.key }
        val back = switched?.takeIf { (_, to) ->
            val y = shown.find { it.first == to.first }?.second
            // At an end of the list the row could not get to its height.
            y != null && (y == to.second || y > to.second && !state.canScrollForward || y < to.second && !state.canScrollBackward)
        }?.first
        // Of a share whose files were used on several days the groups have only one header, so a header of the files may have no counterpart.
        val same = if (state.canScrollBackward) shown.mapNotNull { (key, y) -> counterpart(key, rows, others)?.to(y) } else emptyList()
        val place = (listOfNotNull(back) + same).find { it.first in keys }
        led = place?.let { shown[0] to it }
        if (place == null) other.requestScrollToItem(0) else other.requestScrollToItem(keys.indexOf(place.first), -place.second)
    }
    val scope = rememberCoroutineScope()
    /** Whether animations are off, which a swipe would not notice by itself. */
    val still = scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f
    /** The list that is on the screen. */
    val place = if (search.on) search.place else if (open != null) pageState else if (grouped) groupsState else filesState
    val density = LocalDensity.current
    val topSpring = remember(density) { TopSpring(scope, density) }
    val toTop by rememberUpdatedState { scope.launch {
        place.stopScroll(MutatePriority.PreventUserInput) // also when a finger moves it
        // Only the last screen glides by, as thousands of rows would take long.
        val near = if (still) 0 else place.layoutInfo.visibleItemsInfo.size
        if (still || place.firstVisibleItemIndex > near) place.scrollToItem(near)
        topSpring.glide(place)
    } }
    LaunchedEffect(taps) { taps.collect { toTop() } }
    val flight = rememberFlight()
    /** Whether [place] is far from its top. Saved, so that the buttons come back from the settings as they were. */
    var far by rememberSaveable { mutableStateOf(false) }
    val nowFar by rememberUpdatedState { flight.place(place)?.let { it > farScreens(far) * flight.height } ?: place.far(far) }
    LaunchedEffect(Unit) { snapshotFlow { nowFar() }.collect { far = it } } // not while drawing, or each step of a scroll would draw all of this anew
    /** How often the handle moved a list further than a screen at once, and how many of these are over. */
    var leaps by remember { mutableIntStateOf(0) }
    var over by remember { mutableIntStateOf(0) }
    // Over in frames: on a slow phone any time could end between two of them.
    LaunchedEffect(Unit) { snapshotFlow { leaps }.collectLatest { repeat(3) { withFrameNanos {} }; over = it } }
    // The lists stand beside each other. Anew once both are read, as only then it is known which one shows.
    val lists = remember(downloads == null) { PagerState(if (grouped) 0 else 1) { 2 } }
    suspend fun slideTo(mode: Boolean) = lists.animateScrollToPage(if (mode) 0 else 1, animationSpec = SLIDE)
    LaunchedEffect(lists, grouped) { if (lists.targetPage == 0 != grouped) slideTo(grouped) }
    fun switchTo(mode: Boolean) {
        switched = led
        onGrouped(mode)
    }
    val arrived by rememberUpdatedState { mode: Boolean -> if (mode != grouped) switchTo(mode) }
    LaunchedEffect(lists) {
        // Null on the way, so that a swipe that was taken back arrives too: it may have stopped a switch.
        snapshotFlow { lists.currentPage.takeIf { !lists.isScrollInProgress && abs(lists.currentPageOffsetFraction) < 0.01f } }.collect {
            if (it == null) return@collect
            if (lists.currentPageOffsetFraction != 0f) lists.requestScrollToPage(it) // or a pixel of the other list may stay
            arrived(it == 0)
        }
    }
    val lead by rememberUpdatedState { leadOther() }
    val swipes = remember { MutableInteractionSource() }
    LaunchedEffect(swipes) { swipes.interactions.collect { if (it is DragInteraction.Start) lead() } }
    val swiped by swipes.collectIsDraggedAsState()
    fun ask(text: String = search.query, chips: Set<Chip> = search.chosen) {
        search.ask(text, chips)
        selected = emptyList() // what left the results while it was selected must not come back so
    }
    fun endSearch() {
        search.end()
        selected = emptyList()
    }
    BackHandler(search.on && !selecting) { endSearch() }

    LaunchedEffect(asked, downloads == null) {
        if (asked == null || downloads == null) return@LaunchedEffect
        // The share may not be among the results.
        listSearch.end()
        pageSearch.end()
        selected = emptyList()
        // A single file has no page.
        openJob = asked.takeIf { page(asked)?.run { files.size > 1 || share != null } == true }
        if (openJob == null) (if (grouped) groupsState else filesState).requestScrollToItem(0)
        onAsked()
    }

    val buttons = remember { MutableTransitionState(false) }
    buttons.targetState = selecting
    val snackbar = remember { SnackbarHostState() }
    // Without this screen nobody can undo any more.
    DisposableEffect(Unit) { onDispose { snackbar.currentSnackbarData?.dismiss() } }
    val resources = LocalResources.current
    val context = LocalContext.current
    fun again(row: List<Download>) {
        val link = row.link() ?: return Toast.makeText(context, R.string.link_not_stored, Toast.LENGTH_LONG).show()
        onAgain(link, row.action())
    }
    fun tell(reason: String) {
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(reason, duration = SnackbarDuration.Long) }
    }
    fun remove() {
        val count = picked.size
        onRemove(picked) {
            snackbar.currentSnackbarData?.dismiss()
            // It would appear above the leaving buttons and then drop. The user may also select again at once.
            withTimeoutOrNull(500) { snapshotFlow { buttons.isIdle && !buttons.currentState }.first { it } }
            snackbar.showSnackbar(resources.getString(R.string.removed_count, count), resources.getString(R.string.undo), duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed
        }
        selected = emptyList()
    }

    Scaffold(
        // Each page has its own top bar, which takes care of the top.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.ime).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        floatingActionButton = {
            // While the buttons leave nothing is picked any more, but they keep their count.
            var count by remember { mutableIntStateOf(0) }
            if (toSend.isNotEmpty()) count = toSend.size
            var sendable by remember { mutableStateOf(false) }
            if (selecting) sendable = toSend.isNotEmpty()
            var savable by remember { mutableStateOf(false) }
            if (selecting) savable = toSave.isNotEmpty()
            val enter = scaleIn(spatial()) + fadeIn(effects())
            val exit = scaleOut(spatial()) + fadeOut(fastEffects())
            Box(contentAlignment = Alignment.BottomEnd) {
                val colors = MaterialTheme.colorScheme
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(far && !selecting, enter = enter, exit = exit) {
                        SmallFloatingActionButton({ toTop() }, containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurfaceVariant) {
                            Icon(painterResource(R.drawable.ic_up), stringResource(R.string.back_to_top))
                        }
                    }
                    val paste = stringResource(R.string.paste_link)
                    // Its room comes and goes gradually, or the arrow would jump to the corner and back.
                    AnimatedVisibility(
                        !selecting && !search.on && open == null,
                        enter = enter + expandHorizontally(spatial(), clip = false), exit = exit + shrinkHorizontally(spatial(), clip = false),
                    ) {
                        ExtendedFloatingActionButton(
                            text = { Text(paste) }, icon = { Icon(painterResource(R.drawable.ic_paste), paste) }, onClick = onPaste,
                            modifier = Modifier.padding(start = 16.dp), expanded = !far,
                        )
                    }
                }
                AnimatedVisibility(buttons, enter = enter, exit = exit) { Row(verticalAlignment = Alignment.CenterVertically) {
                    SmallFloatingActionButton({ if (selecting) remove() }, containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurfaceVariant) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.remove))
                    }
                    // Its room comes and goes gradually, or "Remove" would jump.
                    AnimatedVisibility(savable, enter = enter + expandHorizontally(spatial(), clip = false), exit = exit + shrinkHorizontally(spatial(), clip = false)) {
                        SmallFloatingActionButton(
                            { if (toSave.isNotEmpty()) { onSave(toSave); selected = emptyList() } }, Modifier.padding(start = 8.dp),
                            containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurfaceVariant,
                        ) { Icon(painterResource(R.drawable.ic_download), stringResource(R.string.default_save)) }
                    }
                    val send = stringResource(R.string.action_count, stringResource(R.string.action_send), count)
                    AnimatedVisibility(sendable, enter = enter, exit = exit) {
                        ExtendedFloatingActionButton(
                            text = { Text(send) },
                            icon = { Icon(painterResource(R.drawable.ic_send), send) }, // the button hides its text from screen readers
                            onClick = { if (toSend.isNotEmpty()) { onSend(toSend); selected = emptyList() } },
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                } }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // The buttons must not cover the last row. Only a group's page is sometimes without any.
        val space by animateDpAsState(if (selecting || open != null && far) BUTTONS else 0.dp, spatial(), label = "space")
        search.shown?.let { Finds(search.query to search.chosen, it.rows.size) }
        rememberTransition(pages, label = "page").AnimatedContent(transitionSpec = {
            pageMotion(swipe, forward = targetState != null)
        }) { job ->
            // On its way out a page keeps its own rows, also when they were just removed.
            var page by remember { mutableStateOf<Page?>(null) }
            if (job != null) page(job)?.let { page = it }
            val share = page?.share
            val selecting = selecting && job == openJob
            val search = if (job == null) listSearch else pageSearch
            val searching = search.on && (job == null || job == openJob)
            val state = if (job != null) remember { pageState } else if (grouped) groupsState else filesState
            val corner by swipeCorner(swipe)
            Surface(Modifier.fillMaxSize(), RoundedCornerShape(corner), MaterialTheme.colorScheme.background, shadowElevation = corner / 5) {
                Column {
                    val field = with(LocalDensity.current) { MaterialTheme.typography.run { bodySmall.lineHeight.toDp() + bodyLarge.lineHeight.toDp() } }
                    CenterAlignedTopAppBar(
                        expandedHeight = if (searching) maxOf(64.dp, field + 24.dp) else 64.dp, // the field is higher with large text
                        title = {
                            // Null for the list, which has the switch there, and for the search.
                            val title = if (!selecting) page?.takeIf { !searching }?.run { share?.name(context) ?: groupTitle(files) }
                            else if (picked.size == pickedRows.size || toSend.isEmpty()) stringResource(R.string.selected_count, pickedRows.size)
                            else stringResource(R.string.selected_files_count, pickedRows.size, toSend.size)
                            // A new count alone does not fade, or it would flicker with every tap.
                            Fade(Triple(title, selecting, searching), key = { (text, selecting, searching) -> if (selecting) "selecting" else if (searching) "searching" else text }) { (text, _, searching) ->
                                // Equally high, so that nothing moves up or down while they fade.
                                Box(Modifier.heightIn(min = 48.dp), Alignment.Center) {
                                    if (text != null) Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    else if (searching) {
                                        val hint = if (job == null) R.string.search_recent else if (page?.files.orEmpty().any { it.artist != null }) R.string.search_artist else R.string.search_title
                                        SearchField(search.query, stringResource(hint), Modifier.focusRequester(search.field)) { ask(it) }
                                        LaunchedEffect(Unit) { if (search.typing) search.field.requestFocus(); search.typing = false }
                                    } else Choices(
                                        R.string.recent_title, listOf(true, false), (if (swiped) lists.currentPage else lists.targetPage) == 0,
                                        { stringResource(if (it) R.string.groups else R.string.files) }, modifier = Modifier.widthIn(min = 240.dp),
                                    ) { mode ->
                                        if (mode != grouped) { leadOther(); switchTo(mode) }
                                        openJob = null
                                        scope.launch { slideTo(mode) } // also back from the middle of a swipe, when nothing changed yet
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            Fade(if (selecting) R.drawable.ic_remove else if (page != null || searching) R.drawable.ic_back else null) { icon ->
                                if (icon != null) IconButton({
                                    if (selecting) selected = emptyList() else if (searching) endSearch() else if (page != null) openJob = null
                                }) {
                                    Icon(painterResource(icon), stringResource(if (icon == R.drawable.ic_back) R.string.back else R.string.stop_selecting))
                                }
                            }
                        },
                        actions = {
                            Fade(!selecting && !searching && if (page == null) !downloads.isNullOrEmpty() else share == null) { if (it) IconButton({ search.start(state) }) { Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search)) } }
                        },
                    )
                    Appear(searching && search.chips.isNotEmpty()) { search.run { Chips(chips, chosen, counts, enabled = !selecting) { ask(chips = it) } } }
                    val content: @Composable (Boolean) -> Unit = { mode ->
                        val list = whole.getValue(mode)
                        val ofPage = remember(page?.files) { page?.run { rows(files, emptyList()) } }
                        // Not in both while they still move: they would share its place.
                        val searching = searching && (page != null || mode == grouped)
                        val found = search.shown.takeIf { searching }
                        val rows = found?.rows ?: ofPage ?: list.rows
                        // Only the lists have headers.
                        val parts = found?.parts ?: ofPage?.let { mapOf(null to it.toList()) } ?: list.parts
                        val state = if (searching) search.place else if (page != null) state else if (mode) groupsState else filesState
                        val drag = rememberDragSelect(state, remember(rows) { rows.filterValues { files -> files.any { !it.retrying } }.keys.toList() }, covered = BUTTONS) { selected = it }
                        val row: @Composable LazyItemScope.(String, List<Download>, Boolean) -> Unit = { key, files, timed ->
                            val single = files.singleOrNull()
                            val failures = files.filter { it.failed != null }
                            val before = files - failures.toSet() // what is or was there
                            val left = failures.filterNot { it.retrying }
                            val again = left.retryable()
                            val offer = if (again.isNotEmpty()) stringResource(if (again.size > 1) R.string.retry_all else R.string.retry) to { onRetry(again) }
                                else left.find { it.failed!!.reason.offer == Offer.SIGN_IN }?.let { stringResource(R.string.sign_in_button) to { onSignIn(it) } }
                            /** On the page of a share the file is known, so nobody has to find it in the sheet again. */
                            fun get() = if (page != null && files.fetchable().isNotEmpty()) onRetry(files) else again(files)
                            val retry = files.singleRetry()
                            if (retry != null) {
                                val share = retries.find { it.id == retry } ?: running(retry, FetchRequest(files[0].action, files[0].choice, files[0].shared!!)).retrying(files)
                                if (single == null) RunningRow(share, moving(), { openJob = files[0].job }.takeIf { !selecting && page == null }) { onCancelRetry(files) }
                                else RunningRow(share.waiting, share.item(single) ?: RunningItem(single.item, single.title, single.thumbnail), single.title, moving()) { onCancelRetry(files) }
                            } else Entry(
                                moving(), before.ifEmpty { files }.map { it.thumbnail }, single?.title ?: groupTitle(files),
                                files[0].site, if (single?.failed != null) null else files.details(), files.count { it.retrying },
                                checked = if (selecting) key in selected else null,
                                onClick = {
                                    if (selecting) selected = if (key in selected) selected - key else selected + key
                                    else if (single == null) openJob = files[0].job
                                    else if (single.failed != null) tell(context.reason(single))
                                    else if (single.gone) get() else onOpen(single)
                                },
                                onLongClick = { drag.start(key, selected) }, onSend = { onSend(files.filter { it.location != null }) },
                                gone = files.none { it.location != null }, onAgain = { get() }.takeIf { before.isNotEmpty() && offer == null && files.link() != null },
                                // Without a title it stands in its place.
                                count = if (files[0].post != null) stringResource(R.string.items, before.size) else null,
                                marks = found?.marks(files).orEmpty(),
                                time = if (timed) context.time(files.used(), now) else null,
                                problem = if (single?.failed != null) context.reason(single) else if (left.isEmpty()) null
                                    else stringResource(if (key.startsWith(TOGETHER)) R.string.not_downloaded_count else R.string.failed_count, left.size),
                                broken = before.isEmpty(),
                                offer = offer,
                                playing = playing.takeIf { single != null && single.key == song },
                            )
                        }
                        // Without its rows it would forget its place.
                        if (downloads != null && !search.restoring) Box {
                            val flown = remember(flight, state) { flight.run { Modifier.flown(state) } } // a new one each time would lay out the list again
                            // All of the list by index, as the strip shows it.
                            val all by remember(parts, running, found == null) { lazy { buildList {
                                if (found == null && running.isNotEmpty()) { add(Unit); addAll(running) }
                                for ((_, rows) in parts) { add(rows[0].second.used()); addAll(rows) }
                            } } }
                            if (page == null) FlownRows(flight, state, { all }, now, padding) { (key, files) -> row(key, files, true) }
                            LazyColumn(flown.fillMaxSize().then(drag.follow).then(topSpring.modifier(state)), state, padding) {
                                if (page == null && found == null && running.isNotEmpty()) {
                                    stickyHeader("running") { Header(stringResource(R.string.downloading), flight.run { moving().stuck(state, "running") }) }
                                    items(running, key = { "running ${it.job}" }) { share ->
                                        RunningRow(share, moving(), { openJob = share.job }.takeIf { share.items.size > 1 && !selecting }) { onCancel(share) }
                                    }
                                }
                                if (page == null && downloads.isEmpty() && running.isEmpty()) item {
                                    Column(moving().padding(16.dp)) {
                                        Text(stringResource(R.string.no_downloads), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Steps(Modifier.padding(top = 32.dp))
                                    }
                                }
                                else if (found != null && rows.isEmpty()) item {
                                    Column(moving().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        Text(stringResource(R.string.nothing_found), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (search.chosen.isNotEmpty()) OutlinedButton({ ask(chips = emptySet()) }) { Text(stringResource(R.string.clear_filters)) }
                                    }
                                }
                                // Anew when the time zone or the 12 or 24 hours changed.
                                // These speak of the whole share.
                                val all = page?.files.takeIf { share == null && found == null }.orEmpty()
                                if (all.isNotEmpty()) item { key(now) { Dates(all, moving()) } }
                                all.filter { it.failed != null && !it.retrying }.let { failures ->
                                    if (failures.size > 1) item("failures") {
                                        AllHeader(stringResource(R.string.not_downloaded_count, failures.size), MaterialTheme.colorScheme.error, stringResource(R.string.retry_all), moving(), { onRetry(failures.retryable()) }.takeIf { failures.retryable().size > 1 && !selecting })
                                    }
                                }
                                val missing = all.fetchable()
                                if (share != null) items(share.rows(page!!.files), key = { (item, file) -> file?.key ?: item.id }) { (item, file) ->
                                    if (file != null) row(file.key, listOf(file), false)
                                    else RunningRow(share.waiting, item, item.title.ifBlank { stringResource(R.string.item_number, share.items.indexOf(item) + 1, share.items.size) }, moving()) { onCancelItem(share, item.id) }
                                } else for ((header, rows) in parts) {
                                    if (header != null) stickyHeader(header) { Header(context.header(rows[0].second.used(), now), flight.run { moving().stuck(state, header) }) }
                                    // Below the failed ones, which come first on a page.
                                    val top = if (missing.size > 1) rows.takeWhile { (_, files) -> files[0].failed != null } else emptyList()
                                    items(top, key = { (key) -> key }) { (key, files) -> row(key, files, false) }
                                    if (missing.size > 1) item("missing") {
                                        AllHeader(stringResource(R.string.missing_files, missing.size), MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.download_all_again), moving(), { onRetry(missing) }.takeIf { !selecting })
                                    }
                                    items(if (top.isEmpty()) rows else rows.drop(top.size), key = { (key) -> key }) { (key, files) -> row(key, files, header != null) }
                                }
                                item { Spacer(Modifier.height(if (page != null) space else BUTTONS)) }
                            }
                            if (page == null) {
                                val direction = LocalLayoutDirection.current
                                val sides = Modifier.padding(start = padding.calculateStartPadding(direction), end = padding.calculateEndPadding(direction))
                                FlownHeader(flight, state, { all }, now, sides)
                                DateHandle(
                                    state, if (found == null) list.items else remember(parts) { dateItems(emptyList(), parts) }, covered = BUTTONS, flight,
                                    sides, hint, onHeld, onLeap = { leaps++ },
                                )
                            }
                        }
                    }
                    if (job != null) content(grouped)
                    // Not by its own scrolling: with that a screen reader would run on from the last group into the files.
                    else HorizontalPager(lists, Modifier.scrollable(
                        lists, Orientation.Horizontal, enabled = downloads != null && !searching && !selecting,
                        reverseDirection = ScrollableDefaults.reverseDirection(LocalLayoutDirection.current, Orientation.Horizontal, reverseScrolling = false),
                        flingBehavior = PagerDefaults.flingBehavior(lists, snapAnimationSpec = if (still) snap() else SLIDE), interactionSource = swipes,
                    ), userScrollEnabled = false) { CompositionLocalProvider(LocalPicturesWait provides { leaps > over || flight.runs }) { content(it == 0) } }
                }
            }
        }
    }
}

/** The strip of rows while the handle moves the list with this [state] too fast for that. It lies behind the list, which shows the first rows itself. [all] is what the list has, by index. */
@Composable
private fun FlownRows(flight: Flight, state: LazyListState, all: () -> List<Any>, now: Long, padding: PaddingValues, row: @Composable LazyItemScope.(Pair<String, List<Download>>) -> Unit) {
    if (flight.list !== state) return
    val strip = flight.strip
    // It loads no pictures: the list has the same rows at the end and would load them once more.
    CompositionLocalProvider(LocalPicturesWait provides { true }) {
        LazyColumn(flight.run { Modifier.strip() }.fillMaxSize(), flight.slots, padding, userScrollEnabled = false) {
            items(2 * Strip.BASE, contentType = { slot -> strip?.let { all().getOrNull(it[slot]) }?.let { it::class } }) { slot ->
                val index = strip?.get(slot) ?: Strip.NONE
                when (val it = all().getOrNull(index)) {
                    null -> Spacer(if (index == Strip.NONE) Modifier.height(with(LocalDensity.current) { (strip?.height(slot) ?: 100).toDp() }) else Modifier.height(BUTTONS))
                    is RunningShare -> RunningRow(it, Modifier, null) {}
                    is Pair<*, *> -> @Suppress("UNCHECKED_CAST") row(it as Pair<String, List<Download>>)
                    else -> FlownHeader(it, now, Modifier)
                }
            }
        }
    }
}

/** The header at the top, in front of a strip and of the list. */
@Composable
private fun FlownHeader(flight: Flight, state: LazyListState, all: () -> List<Any>, now: Long, modifier: Modifier) {
    if (flight.rests || flight.list !== state) return
    // Another finger would else reach rows of the list that nobody sees.
    Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }.clearAndSetSemantics {}) {
        all().getOrNull(flight.header)?.let { FlownHeader(it, now, modifier) }
    }
}

@Composable
private fun FlownHeader(it: Any, now: Long, modifier: Modifier) = Header(if (it is Long) LocalContext.current.header(it, now) else stringResource(R.string.downloading), modifier)

/** What the page of a share shows: its [files] and, until it ends, how far it is. */
private data class Page(val files: List<Download>, val share: RunningShare?)

/** How the lists move sideways: like [spatial], but without going too far, which the pager cannot at its ends. */
private val SLIDE = spring<Float>(stiffness = 700f)

/** Begins the key of a row for several failed downloads of a share. */
private const val TOGETHER = "together "

/** What each row stands for, by its key: one of the [files], or a whole group where those are null. With [together] the failed ones of a share are one row. */
internal fun rows(files: List<Download>?, groups: List<List<Download>>, together: Boolean = false): Map<String, List<Download>> {
    if (files == null) return groups.associateBy { "${it[0].job}" }
    val shares = if (together) files.filter { it.failed != null }.groupBy { it.job }.filterValues { it.size > 1 } else emptyMap()
    return files.associate { file ->
        val share = if (file.failed != null) shares[file.job] else null
        if (share == null) file.key to listOf(file) else "$TOGETHER${file.job}" to share.sortedBy { it.place }
    }
}

/** A list of single [files] or, if these are null, of [groups], below the shares that are [running]. Slow the first time when there are thousands. */
private class Whole(files: List<Download>?, groups: List<List<Download>>, running: List<Int>, now: Long) {
    val rows by lazy { rows(files, groups, together = true) }
    val parts by lazy { rows.parts(now) }
    val items by lazy { dateItems(running, parts) }
}

/** The key of a row, and how many pixels below the top of the list it begins. */
private typealias Place = Pair<String, Int>

/** What shows, from the topmost row that the sticky header does not hide. */
private fun LazyListState.shown(): List<Place> {
    val visible = layoutInfo.visibleItemsInfo
    // Of a list that is scrolled into the rows of a header, that one has a smaller index than they, but still shows.
    val header = visible.minByOrNull { it.index } ?: return emptyList()
    return visible.filter { it.index >= firstVisibleItemIndex }.sortedBy { it.index }.mapNotNull { item ->
        // The sticky header says where it is, not where it belongs.
        val y = if (item.index == firstVisibleItemIndex) -firstVisibleItemScrollOffset else item.offset
        (item.key as? String)?.to(y)?.takeIf { y >= 0 || y + item.size > header.offset + header.size }
    }
}

/** So many screens down are far, and fewer if it was far [before]: near the limit a button would else come and go. */
private fun farScreens(before: Boolean) = if (before) 3.5f else 4f

/** Whether the list is scrolled down by more than [farScreens]. */
private fun LazyListState.far(before: Boolean): Boolean {
    // Estimated from the highest row on the screen: headers are lower, and what has no key of its own is the space at the end. Nothing is there yet when a page opens.
    val row = layoutInfo.visibleItemsInfo.ifEmpty { return before }.maxOf { if (it.key is String) it.size else 0 }
    return firstVisibleItemIndex * row + firstVisibleItemScrollOffset > farScreens(before) * layoutInfo.viewportSize.height
}

/** The key of the first of the [others], the rows of the other list, that belongs to the same share as the row [key] of these [rows]. A header or a running share has the same one there. */
internal fun counterpart(key: String, rows: Map<String, List<Download>>, others: Map<String, List<Download>>): String? {
    val job = (rows[key] ?: return key)[0].job
    return others.entries.find { (_, files) -> files[0].job == job }?.key
}

/** The one job that tries all of these again. */
private fun List<Download>.singleRetry(): UUID? = map { it.retry }.distinct().singleOrNull()

/** Why this [download] failed. */
private fun Context.reason(download: Download): String = getString(download.failed!!.reason.text, Site.of(download.shared.orEmpty())?.label ?: download.site)

/** Above several items on the page of their share: what is wrong with them, and a [button] to get them all. */
@Composable
private fun AllHeader(text: String, color: Color, button: String, modifier: Modifier, onAll: (() -> Unit)?) = Row(
    modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Text(
        text, Modifier.weight(1f).semantics { heading() },
        style = MaterialTheme.typography.titleSmall, color = color,
    )
    if (onAll != null) TextButton(onAll) { Text(button) }
}

/** The rows below each header, by its key. */
internal fun Map<String, List<Download>>.parts(now: Long) = toList().groupBy { (_, files) -> headerKey(files.used(), now) }

/** What the list of the [running] shares, given as their jobs, and of the [parts] consists of. */
private fun dateItems(running: List<Int>, parts: Map<out String?, List<Pair<String, List<Download>>>>) = buildList {
    if (running.isNotEmpty()) add(DateItem("running", ItemKind.HEADER))
    for (job in running) add(DateItem("running $job", ItemKind.RUNNING))
    for ((header, rows) in parts) {
        add(DateItem(header!!, ItemKind.HEADER))
        for ((key, files) in rows) add(DateItem(key, if (files.singleRetry() != null) ItemKind.RUNNING else ItemKind.ROW, files.used()))
    }
}

/** The time when the list was last opened, or the day, the clock or the time zone changed. */
@Composable
private fun now(clock: () -> Long): Long {
    var now by remember { mutableLongStateOf(clock()) }
    val context = LocalContext.current
    LifecycleStartEffect(Unit) {
        now = clock()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { now = clock() }
        }
        val changes = IntentFilter(Intent.ACTION_DATE_CHANGED)
        changes.addAction(Intent.ACTION_TIME_CHANGED) // also when the user switches between 12 and 24 hours
        changes.addAction(Intent.ACTION_TIMEZONE_CHANGED)
        ContextCompat.registerReceiver(context, receiver, changes, ContextCompat.RECEIVER_NOT_EXPORTED)
        onStopOrDispose { context.unregisterReceiver(receiver) }
    }
    return now
}

/** With the background of the list, as rows pass below it. */
@Composable
private fun Header(text: String, modifier: Modifier) = Text(
    text,
    modifier.fillMaxWidth().semantics { heading() }.background(MaterialTheme.colorScheme.background).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
)

/** When a share was last used, and the day it was first downloaded if that was another one and is known of all its [files]. */
@Composable
private fun Dates(files: List<Download>, modifier: Modifier) = Column(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
    val context = LocalContext.current
    val there = files.filter { it.failed == null }
    val first = if (there.isEmpty() || there.any { it.first == null }) null else there.minOf { it.first!! }
    for (text in listOfNotNull(context.fullDate(files.used()), context.firstDay(first, files.used())?.let { stringResource(R.string.first_downloaded, it) }))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** The space that the buttons take at the bottom. */
private val BUTTONS = 88.dp

@Composable
private fun groupTitle(group: List<Download>) = group[0].post ?: group.singleOrNull()?.title ?: stringResource(R.string.items, group.size)

/**
 * [checked] is null unless the user is selecting. A group has the [thumbnails] of all its files. The logo of the [site] stands on them. One that is [gone] is grey and has
 * [onAgain], where that is possible, in place of [onSend]. A screen reader hears [count] for the number on the pictures. A search found the [marks] in the title. Beside both lines stands the [time].
 * The song that is [playing] is marked, also while it is paused, for false.
 * The [problem] and how many are [retrying] stand before the [details]. Where nothing but failures are, the row is [broken] and has a button with the [offer] in place of the others.
 */
@Composable
fun Entry(
    modifier: Modifier, thumbnails: List<String?>, title: String, site: String, details: Details?, retrying: Int = 0, checked: Boolean? = null,
    onClick: () -> Unit, onLongClick: (() -> Unit)? = null, onSend: () -> Unit, gone: Boolean = false, onAgain: (() -> Unit)? = null,
    count: String? = null, marks: List<IntRange> = emptyList(), time: String? = null,
    problem: String? = null, broken: Boolean = false, offer: Pair<String, () -> Unit>? = null, playing: Boolean? = null,
) {
    val button = if (gone) onAgain ?: offer?.second else onSend
    val said = playing?.let { stringResource(if (it) R.string.now_playing else R.string.now_paused) }
    val end by animateDpAsState(if (checked == null) 4.dp else 16.dp, spatial(), label = "end")
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .selectable(checked, onLongClick, onClick)
            .semantics { if (said != null) stateDescription = said }
            .padding(start = 16.dp, end = end),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(checked != null, enter = expandHorizontally(spatial()) + fadeIn(effects()), exit = shrinkHorizontally(spatial()) + fadeOut(fastEffects())) {
            Checkbox(checked == true, onCheckedChange = null, Modifier.padding(end = 16.dp))
        }
        Box {
            Pictures(thumbnails, gone, count, broken, SupportedApp.of(site))
            if (playing != null) Icon(
                painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play), null,
                Modifier.size(40.dp).background(Color.Black.copy(alpha = 0.5f), MaterialTheme.shapes.small).padding(8.dp), Color.White,
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(marked(title, marks), color = if (playing != null) MaterialTheme.colorScheme.primary else if (gone && !broken) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            DetailsLine(problem, listOfNotNull(details?.site, if (retrying == 0) null else stringResource(R.string.retrying_count, retrying)), details)
        }
        if (time != null) Text(time, Modifier.padding(start = 8.dp), MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        AnimatedVisibility(checked == null, enter = expandHorizontally(spatial()) + fadeIn(effects()), exit = shrinkHorizontally(spatial()) + fadeOut(fastEffects())) {
            if (button == null) Spacer(Modifier.width(48.dp)) // as wide as the buttons, so that all times end at one place
            else if (offer != null && gone && onAgain == null) TextButton(button) { Text(offer.first) }
            else IconButton(button) {
                if (gone) Icon(painterResource(R.drawable.ic_download), stringResource(R.string.download_again))
                else Icon(painterResource(R.drawable.ic_send), stringResource(R.string.action_send))
            }
        }
    }
}

/** The [problem], then the [texts], then the [details]. */
@Composable
private fun DetailsLine(problem: String?, texts: List<String>, details: Details?) {
    val resources = LocalResources.current
    val error = SpanStyle(MaterialTheme.colorScheme.error)
    val icons = mutableMapOf<String, InlineTextContent>()
    val line = buildAnnotatedString {
        /** The icon [id], for which a screen reader reads [said]. The dot before it is left out between two types. */
        fun icon(id: String, @DrawableRes icon: Int, said: String = "", dot: Boolean = true) {
            val gap = if (length > 0) 1 else 0 // the icons themselves have some space around
            val before = if (length == 0) "" else if (dot) " " else ", "
            if (length > 0 && dot) append(" ·")
            icons[id] = InlineTextContent(Placeholder((gap + 16).sp, 14.sp, PlaceholderVerticalAlign.TextCenter)) {
                with(LocalDensity.current) { // its size and gaps grow with the text
                    Icon(painterResource(icon), null, Modifier.padding(start = gap.sp.toDp()).size(14.sp.toDp()).testTag(id))
                }
            }
            appendInlineContent(id, (before + said).ifEmpty { "\u200B" }) // it must not be empty
        }
        if (problem != null) withStyle(error) { append(problem) }
        for (text in texts) append(if (length > 0) " · $text" else text)
        if (details == null) return@buildAnnotatedString
        details.types.forEachIndexed { i, type ->
            val name = typeLabel(resources, type)
            val choice = details.choice?.takeIf { type != MediaType.PHOTO }
            val alone = details.choice != null && choice == null
            icon(type.name.lowercase(), type.icon, if (choice != null) "$name · " else if (alone) "" else name, dot = i == 0)
            if (choice != null) append(qualityAndFormat(resources, choice)) else if (alone) append(name)
        }
        when (details.fate) {
            Fate.SAVED -> { icon("saved", R.drawable.ic_download); append(details.count?.let { resources.getString(R.string.saved_count, it) } ?: resources.getString(R.string.saved)) }
            Fate.CLEANED -> { icon("cleaned", R.drawable.ic_cleaning); append(details.count?.let { resources.getString(R.string.cleaned_up_count, it) } ?: resources.getString(R.string.cleaned_up)) }
            Fate.MISSING -> { icon("deleted", R.drawable.ic_delete); append(details.count?.let { resources.getString(R.string.missing_count, it) } ?: resources.getString(R.string.file_missing)) }
            Fate.SENT -> { // only a screen reader says it
                icons["sent"] = InlineTextContent(Placeholder(0.sp, 1.sp, PlaceholderVerticalAlign.TextCenter)) {}
                appendInlineContent("sent", " · ${resources.getString(R.string.filter_sent)}")
            }
            null -> {}
        }
    }
    Text(line, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, inlineContent = icons)
}

/** One picture or several, which are [count]; [pale] where there is no file, and with a sign for what is [broken]. The logo of the [app] is on them. */
@Composable
internal fun Pictures(thumbnails: List<String?>, pale: Boolean, count: String? = null, broken: Boolean = false, app: SupportedApp? = null) = Box {
    val colors = MaterialTheme.colorScheme
    if (thumbnails.size == 1) Thumbnail(thumbnails[0], pale) else Stack(thumbnails, pale)
    if (app != null) Logo(app, pale, Modifier.align(Alignment.BottomStart).offset((-5).dp, 3.dp))
    if (thumbnails.size > 1 && !broken) Badge(Modifier.align(Alignment.BottomEnd).offset(4.dp, 2.dp).testTag("count").clearAndSetSemantics { if (count != null) contentDescription = count },
        if (pale) colors.surfaceVariant else colors.primary, if (pale) colors.onSurfaceVariant else colors.onPrimary) { Text("${thumbnails.size}") }
    // The edge sets it off from the picture.
    if (broken) Icon(
        painterResource(R.drawable.ic_error), stringResource(R.string.not_downloaded),
        Modifier.align(Alignment.BottomEnd).offset(4.dp, 2.dp).size(18.dp).background(MaterialTheme.colorScheme.background, CircleShape), MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun Thumbnail(url: String?, gone: Boolean, modifier: Modifier = Modifier.size(40.dp)) =
    Box(modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Picture(url?.let { rememberThumbnail(it) }, Modifier.matchParentSize())
        // Not by its own alpha: in a group the picture behind would shine through.
        if (gone) Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f)))
    }

/** The logo of an [app] in its colour. The edge sets it off from the picture, in the colour of the [background] around both. */
@Composable
internal fun Logo(app: SupportedApp, pale: Boolean, modifier: Modifier, background: Color = MaterialTheme.colorScheme.background) = Box(modifier.testTag("logo").size(21.dp).background(background, CircleShape).padding(1.5.dp)) {
    // Not a veil over it: Reddit's logo is not quite round and would stick out of a round one.
    val (color, white) = listOf(app.color, Color.White).map { if (pale) lerp(it, background, 0.62f) else it }
    // White shows through the holes of a logo that is a disc. It is a bit smaller, so that its edge does not show.
    Box(Modifier.matchParentSize().padding(if (app.disc) 0.5.dp else 0.dp).background(if (app.disc) white else color, CircleShape))
    Icon(painterResource(app.icon), app.label, Modifier.matchParentSize().padding(if (app.disc) 0.dp else 3.5.dp), if (app.disc) color else white)
}

/** The first picture over the second. As big as a single one, so that all rows line up. */
@Composable
private fun Stack(thumbnails: List<String?>, gone: Boolean) = Box(Modifier.size(40.dp)) {
    val colors = MaterialTheme.colorScheme
    Thumbnail(thumbnails[1], gone, Modifier.size(32.dp).align(Alignment.TopEnd))
    // The edge keeps two similar pictures apart.
    Thumbnail(thumbnails[0], gone, Modifier.align(Alignment.BottomStart).size(34.dp).background(colors.background, MaterialTheme.shapes.small).padding(top = 2.dp, end = 2.dp))
}

private val previewDownloads = listOf(
    Download("a", "The insurance claim will be interesting", "reddit.com", null, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4), ShareAction.SEND, 0, "a.mp4", "video/mp4", 1),
    Download("b", "Video by natgeo", "instagram.com", null, Choice(MediaType.VIDEO, Quality.Best, Format.MP4), ShareAction.SEND, 0, "b.mp4", "video/mp4", 2, "Post by natgeo", 0),
    Download("c", "Photo by natgeo", "instagram.com", null, Options.PHOTO, ShareAction.SEND, 0, "c.jpg", "image/jpeg", 2, "Post by natgeo", 1),
    Download("e", "Three weeks of rain", "youtube.com", null, Choice(MediaType.VIDEO, Quality.Best, Format.MP4), ShareAction.SEND, 0, null, "video/mp4", 4, link = "https://youtu.be/e"),
    Download("d", "Never Gonna Give You Up", "open.spotify.com", null, Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3), ShareAction.SAVE, 0, "content://d", "audio/mpeg", 3),
)

@Preview(widthDp = 360, heightDp = 400) @Composable private fun GroupedPreview() = FerryTheme { RecentScreen(previewDownloads, true, {}, {}, {}, { _, _ -> }) }

@Preview(widthDp = 360, heightDp = 400) @Composable private fun FilesPreview() = FerryTheme { RecentScreen(previewDownloads, false, {}, {}, {}, { _, _ -> }) }

@Preview(widthDp = 360, heightDp = 400) @Composable private fun EmptyPreview() = FerryTheme { RecentScreen(emptyList(), true, {}, {}, {}, { _, _ -> }) }
