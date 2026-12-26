package dev.gaens.ferry.recent

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.help.Steps
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.Choices
import dev.gaens.ferry.share.Picture
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.choiceSummary
import dev.gaens.ferry.share.rememberThumbnail
import dev.gaens.ferry.ui.Fade
import dev.gaens.ferry.ui.effects
import dev.gaens.ferry.ui.fadeThrough
import dev.gaens.ferry.ui.fastEffects
import dev.gaens.ferry.ui.moving
import dev.gaens.ferry.ui.spatial
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * What Ferry downloaded lately, one row per share or per file. A null [downloads] means it is still
 * being read. [onRemove] gets a function that waits until the user took the removal back or let it stand.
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
    onHelp: () -> Unit = {},
    onPaste: () -> Unit = {},
) {
    val groups = remember(downloads) { downloads.orEmpty().groups() }
    /** The job of the group whose page is open. */
    var openJob by rememberSaveable { mutableStateOf<Int?>(null) }
    val open = groups.find { it[0].job == openJob }
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val pickedRows = rows(open ?: downloads.orEmpty().takeIf { !grouped }, groups).filterKeys { it in selected }.values
    val picked = pickedRows.flatten()
    val selecting = picked.isNotEmpty()
    val back = { if (selecting) selected = emptyList() else openJob = null }
    BackHandler(selecting, back)
    val pages = remember { SeekableTransitionState(open?.get(0)?.job) }
    val swipe = backSwipe(pages, open?.get(0)?.job, enabled = open != null && !selecting) { openJob = null }

    val buttons = remember { MutableTransitionState(false) }
    buttons.targetState = selecting
    val snackbar = remember { SnackbarHostState() }
    // Without this screen nobody can undo any more.
    DisposableEffect(Unit) { onDispose { snackbar.currentSnackbarData?.dismiss() } }
    val resources = LocalResources.current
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
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        floatingActionButton = {
            // While the buttons leave nothing is picked any more, but they keep their count.
            var count by remember { mutableIntStateOf(0) }
            if (selecting) count = picked.size
            val enter = scaleIn(spatial()) + fadeIn(effects())
            val exit = scaleOut(spatial()) + fadeOut(fastEffects())
            Box(contentAlignment = Alignment.BottomEnd) {
                val paste = stringResource(R.string.paste_link)
                AnimatedVisibility(!selecting && open == null, enter = enter, exit = exit) {
                    ExtendedFloatingActionButton(text = { Text(paste) }, icon = { Icon(painterResource(R.drawable.ic_paste), paste) }, onClick = onPaste)
                }
                AnimatedVisibility(buttons, enter = enter, exit = exit) { Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val colors = MaterialTheme.colorScheme
                    SmallFloatingActionButton({ if (selecting) remove() }, containerColor = colors.surfaceContainerHigh, contentColor = colors.onSurfaceVariant) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.remove))
                    }
                    val send = stringResource(R.string.action_count, stringResource(R.string.action_send), count)
                    ExtendedFloatingActionButton(
                        text = { Text(send) },
                        icon = { Icon(painterResource(R.drawable.ic_send), send) }, // the button hides its text from screen readers
                        onClick = { if (selecting) { onSend(picked); selected = emptyList() } },
                    )
                } }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Kept while a group's page is open, so that going back leads to the same place.
        val groupsState = rememberLazyListState()
        val filesState = rememberLazyListState()
        // The buttons must not cover the last row. Only a group's page is sometimes without any.
        val space by animateDpAsState(if (selecting) BUTTONS else 0.dp, spatial(), label = "space")
        rememberTransition(pages, label = "page").AnimatedContent(transitionSpec = {
            val forward = if (targetState != null) 1 else -1
            if (swipe.on) ContentTransform(
                fadeIn(whole(), initialAlpha = 0.5f),
                // Letting go plays the second half, in which the page fades.
                scaleOut(whole(), 0.8f) + slideOutHorizontally(whole()) { swipe.direction * it / 10 } + fadeOut(tween(SWIPE / 2, SWIPE / 2)),
                targetContentZIndex = -1f, sizeTransform = null,
            ) else ContentTransform(
                slideInHorizontally(spatial()) { forward * it / 10 } + fadeIn(effects()),
                slideOutHorizontally(spatial()) { -forward * it / 10 } + fadeOut(fastEffects()),
                targetContentZIndex = forward.toFloat(), sizeTransform = null,
            )
        }) { job ->
            // On its way out a page keeps its own rows, also when they were just removed.
            var group by remember { mutableStateOf<List<Download>?>(null) }
            if (job != null) groups.find { it[0].job == job }?.let { group = it }
            val selecting = selecting && job == openJob
            val corner by transition.animateDp({ whole() }, label = "corner") { if (it == EnterExitState.PostExit && swipe.on) 56.dp else 0.dp }
            Surface(Modifier.fillMaxSize(), RoundedCornerShape(corner), MaterialTheme.colorScheme.background, shadowElevation = corner / 5) {
                Column {
                    CenterAlignedTopAppBar(
                        title = {
                            // Null for the list, which has the switch there.
                            val title = if (!selecting) group?.let { groupTitle(it) }
                            else if (picked.size == pickedRows.size) stringResource(R.string.selected_count, picked.size)
                            else stringResource(R.string.selected_files_count, pickedRows.size, picked.size)
                            // A new count alone does not fade, or it would flicker with every tap.
                            Fade(title to selecting, key = { (text, selecting) -> if (selecting) "selecting" else text }) { (text) ->
                                // Equally high, so that nothing moves up or down while they fade.
                                Box(Modifier.heightIn(min = 48.dp), Alignment.Center) {
                                    if (text != null) Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    else Choices(
                                        R.string.recent_title, listOf(true, false), grouped,
                                        { stringResource(if (it) R.string.groups else R.string.files) }, modifier = Modifier.widthIn(min = 240.dp),
                                    ) { openJob = null; onGrouped(it) }
                                }
                            }
                        },
                        navigationIcon = {
                            Fade(if (selecting) R.drawable.ic_remove else if (group != null) R.drawable.ic_back else null) { icon ->
                                if (icon != null) IconButton(back) {
                                    Icon(painterResource(icon), stringResource(if (icon == R.drawable.ic_back) R.string.back else R.string.stop_selecting))
                                }
                            }
                        },
                        actions = {
                            Fade(!selecting && group == null) { if (it) IconButton(onHelp) { Icon(painterResource(R.drawable.ic_help), stringResource(R.string.help_title)) } }
                        },
                    )
                    AnimatedContent(grouped, transitionSpec = { fadeThrough() }, label = "mode") { grouped ->
                        val rows = rows(group ?: downloads.orEmpty().takeIf { !grouped }, groups)
                        val state = if (group != null) rememberLazyListState() else if (grouped) groupsState else filesState
                        val drag = remember(state) { DragSelect(state) }
                        drag.rows = rows.keys.toList()
                        drag.onSelect = { selected = it }
                        val density = LocalDensity.current
                        LaunchedEffect(drag, density) { drag.scroll(density, covered = BUTTONS) }
                        LazyColumn(Modifier.fillMaxSize().pointerInput(drag) { with(drag) { follow() } }, state, padding) {
                            if (downloads?.isEmpty() == true) item {
                                Column(moving().padding(16.dp)) {
                                    Text(stringResource(R.string.no_downloads), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Steps(Modifier.padding(top = 32.dp))
                                }
                            }
                            items(rows.toList(), key = { (key) -> key }) { (key, files) ->
                                val single = files.singleOrNull()
                                Entry(
                                    moving(), files.map { it.thumbnail }, single?.title ?: groupTitle(files),
                                    if (single != null) "${source(single)} · ${choiceSummary(single.choice)}" else groupDetails(files),
                                    checked = if (selecting) key in selected else null,
                                    onClick = {
                                        if (selecting) selected = if (key in selected) selected - key else selected + key
                                        else if (single != null) onOpen(single) else openJob = files[0].job
                                    },
                                    onLongClick = { drag.start(key, selected) }, onSend = { onSend(files) },
                                )
                            }
                            item { Spacer(Modifier.height(if (group != null) space else BUTTONS)) }
                        }
                    }
                }
            }
        }
    }
}

/** What each row stands for, by its key: one of the [files], or a whole group where those are null. */
private fun rows(files: List<Download>?, groups: List<List<Download>>): Map<String, List<Download>> =
    files?.associate { it.key to listOf(it) } ?: groups.associateBy { "${it[0].job}" }

/** The space that the buttons take at the bottom. */
private val BUTTONS = 88.dp
/** How long the whole transition of a back gesture is, in milliseconds. */
private const val SWIPE = 300
/** Material's curve for back gestures: most of the preview shows early. */
private val gestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private fun <T> whole() = tween<T>(SWIPE, easing = LinearEasing)

/** Whether the way back is, or was last, led by a gesture, and which way the page moves with it. */
private class Swipe {
    var on by mutableStateOf(false)
    var direction = 1
    var progress by mutableStateOf<Float?>(null)
}

/** Moves [pages] to [job], or along with the back gesture as far as its first half. */
@Composable
private fun backSwipe(pages: SeekableTransitionState<Int?>, job: Int?, enabled: Boolean, onBack: () -> Unit): Swipe {
    val swipe = remember { Swipe() }
    PredictiveBackHandler(enabled) { events ->
        try {
            // Nothing to preview with animations off, nor for the back button, which sends no events.
            val animated = currentCoroutineContext()[MotionDurationScale]?.scaleFactor != 0f
            events.collect {
                if (animated) {
                    swipe.on = true
                    swipe.direction = if (it.swipeEdge == BackEventCompat.EDGE_LEFT) 1 else -1
                    swipe.progress = gestureEasing.transform(it.progress)
                }
            }
            onBack()
        } finally {
            swipe.progress = null
        }
    }
    val progress = swipe.progress
    LaunchedEffect(progress, job) {
        if (progress != null) return@LaunchedEffect pages.seekTo(progress / 2, null)
        if (pages.currentState != job) pages.animateTo(job)
        else if (pages.targetState != job) { // the gesture was taken back
            animate(pages.fraction, 0f, animationSpec = spatial()) { value, _ -> launch { pages.seekTo(value.coerceIn(0f, 1f)) } }
            pages.snapTo(job)
        }
        swipe.on = false
    }
    return swipe
}

@Composable
private fun groupTitle(group: List<Download>) = group[0].post ?: group.singleOrNull()?.title ?: stringResource(R.string.items, group.size)

@Composable
private fun groupDetails(group: List<Download>): String {
    val site = group[0].site
    // A send may include files that were saved before.
    val source = if (group.all { it.action == group[0].action }) source(group[0]) else site
    // Without a title the count stands in its place.
    return if (group[0].post == null) source else "${stringResource(R.string.items, group.size)} · $source"
}

/** "reddit.com · Sent" */
@Composable
private fun source(file: Download) = stringResource(if (file.action == ShareAction.SAVE) R.string.recent_saved else R.string.recent_sent, file.site)

/** [checked] is null unless the user is selecting. A group has the [thumbnails] of all its files. */
@Composable
fun Entry(
    modifier: Modifier, thumbnails: List<String?>, title: String, details: String, checked: Boolean? = null,
    onClick: () -> Unit, onLongClick: (() -> Unit)? = null, onSend: () -> Unit,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
        // One modifier for both, so that the ripple of the long press runs on while the row changes.
        .combinedClickable(role = Role.Checkbox.takeIf { checked != null }, onLongClickLabel = stringResource(if (checked == true) R.string.deselect else R.string.select), onLongClick = onLongClick, onClick = onClick)
        .semantics { if (checked != null) toggleableState = ToggleableState(checked) }
        .padding(start = 16.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    AnimatedVisibility(checked != null, enter = expandHorizontally(spatial()) + fadeIn(effects()), exit = shrinkHorizontally(spatial()) + fadeOut(fastEffects())) {
        Checkbox(checked == true, onCheckedChange = null, Modifier.padding(end = 16.dp))
    }
    if (thumbnails.size == 1) Thumbnail(thumbnails[0]) else Stack(thumbnails)
    Column(Modifier.weight(1f).padding(start = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    AnimatedVisibility(checked == null, enter = expandHorizontally(spatial()) + fadeIn(effects()), exit = shrinkHorizontally(spatial()) + fadeOut(fastEffects())) {
        IconButton(onSend) { Icon(painterResource(R.drawable.ic_send), stringResource(R.string.action_send)) }
    }
}

@Composable
private fun Thumbnail(url: String?, modifier: Modifier = Modifier.size(40.dp)) =
    Box(modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Picture(url?.let { rememberThumbnail(it) }, Modifier.matchParentSize())
    }

/** The first picture over the second, with how many there are. As big as a single one, so that all rows line up. */
@Composable
private fun Stack(thumbnails: List<String?>) = Box(Modifier.size(40.dp)) {
    val colors = MaterialTheme.colorScheme
    Thumbnail(thumbnails[1], Modifier.size(32.dp).align(Alignment.TopEnd))
    // The edge keeps two similar pictures apart.
    Thumbnail(thumbnails[0], Modifier.align(Alignment.BottomStart).size(34.dp).background(colors.background, MaterialTheme.shapes.small).padding(top = 2.dp, end = 2.dp))
    // The second line says it already.
    Badge(Modifier.align(Alignment.BottomEnd).offset(4.dp, 2.dp).testTag("count").clearAndSetSemantics {}, colors.primary, colors.onPrimary) { Text("${thumbnails.size}") }
}

private val previewDownloads = listOf(
    Download("a", "The insurance claim will be interesting", "reddit.com", null, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4), ShareAction.SEND, 0, "a.mp4", "video/mp4", 1),
    Download("b", "Video by natgeo", "instagram.com", null, Choice(MediaType.VIDEO, Quality.Best, Format.MP4), ShareAction.SEND, 0, "b.mp4", "video/mp4", 2, "Post by natgeo", 0),
    Download("c", "Photo by natgeo", "instagram.com", null, Options.PHOTO, ShareAction.SEND, 0, "c.jpg", "image/jpeg", 2, "Post by natgeo", 1),
    Download("d", "Never Gonna Give You Up", "open.spotify.com", null, Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3), ShareAction.SAVE, 0, "content://d", "audio/mpeg", 3),
)

@Preview(widthDp = 360, heightDp = 400) @Composable private fun GroupedPreview() = FerryTheme { RecentScreen(previewDownloads, true, {}, {}, {}, { _, _ -> }) }

@Preview(widthDp = 360, heightDp = 400) @Composable private fun FilesPreview() = FerryTheme { RecentScreen(previewDownloads, false, {}, {}, {}, { _, _ -> }) }

@Preview(widthDp = 360, heightDp = 400) @Composable private fun EmptyPreview() = FerryTheme { RecentScreen(emptyList(), true, {}, {}, {}, { _, _ -> }) }
