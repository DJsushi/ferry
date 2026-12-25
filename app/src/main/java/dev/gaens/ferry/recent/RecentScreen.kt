package dev.gaens.ferry.recent

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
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
import kotlinx.coroutines.flow.first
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
) {
    val groups = remember(downloads) { downloads.orEmpty().groups() }
    /** The job of the group whose page is open. */
    var openJob by rememberSaveable { mutableStateOf<Int?>(null) }
    val open = groups.find { it[0].job == openJob }
    /** Null where the rows are groups, which cannot be selected. */
    val files = open ?: downloads.orEmpty().takeIf { !grouped }
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val picked = files.orEmpty().filter { it.key in selected }
    val selecting = picked.isNotEmpty()
    val back = { if (selecting) selected = emptyList() else openJob = null }
    BackHandler(selecting || open != null, back)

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
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    val title = if (selecting) stringResource(R.string.selected_count, picked.size) else open?.let { groupTitle(it) } ?: stringResource(R.string.recent_title)
                    // A new count alone does not fade, or it would flicker with every tap.
                    Fade(title to selecting, key = { (text, selecting) -> if (selecting) null else text }) { (text) ->
                        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    Fade(if (selecting) R.drawable.ic_remove else if (open != null) R.drawable.ic_back else null) { icon ->
                        if (icon != null) IconButton(back) {
                            Icon(painterResource(icon), stringResource(if (icon == R.drawable.ic_back) R.string.back else R.string.stop_selecting))
                        }
                    }
                },
                actions = {
                    Fade(grouped.takeIf { !selecting && open == null }) { shown ->
                        if (shown != null) IconButton({ openJob = null; onGrouped(!shown) }) {
                            if (shown) Icon(painterResource(R.drawable.ic_files), stringResource(R.string.show_files))
                            else Icon(painterResource(R.drawable.ic_groups), stringResource(R.string.show_groups))
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            // While the buttons leave nothing is picked any more, but they keep their count.
            var count by remember { mutableIntStateOf(0) }
            if (selecting) count = picked.size
            AnimatedVisibility(buttons, enter = scaleIn(spatial()) + fadeIn(effects()), exit = scaleOut(spatial()) + fadeOut(fastEffects())) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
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
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        // Kept while a group's page is open, so that going back leads to the same place.
        val groupsState = rememberLazyListState()
        val filesState = rememberLazyListState()
        // The buttons must not cover the last row.
        val space by animateDpAsState(if (selecting) 88.dp else 0.dp, spatial(), label = "space")
        AnimatedContent(
            Page(grouped, open?.get(0)?.job), label = "page",
            transitionSpec = {
                val forward = if (targetState.job != null) 1 else -1
                if (initialState.job == targetState.job) fadeThrough()
                else (slideInHorizontally(spatial()) { forward * it / 10 } + fadeIn(effects())) togetherWith
                    (slideOutHorizontally(spatial()) { -forward * it / 10 } + fadeOut(fastEffects()))
            },
        ) { page ->
            // Of the page itself, not of where the user is by now: on its way out it still shows its own rows.
            val files = if (page.job != null) groups.find { it[0].job == page.job }.orEmpty() else downloads.orEmpty().takeIf { !page.grouped }
            val state = if (page.job != null) rememberLazyListState() else if (page.grouped) groupsState else filesState
            LazyColumn(Modifier.fillMaxSize(), state, padding) {
                if (downloads?.isEmpty() == true) item {
                    Text(
                        stringResource(R.string.no_downloads),
                        moving().padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (files == null) items(groups, key = { it[0].job }) { group ->
                    val single = group.singleOrNull()
                    if (single != null) FileRow(moving(), single, onClick = { onOpen(single) }, onSend = { onSend(group) })
                    else Entry(moving(), group[0].thumbnail, groupTitle(group), groupDetails(group), onClick = { openJob = group[0].job }, onSend = { onSend(group) })
                } else items(files, key = { it.key }) { file ->
                    val toggle = { selected = if (file.key in selected) selected - file.key else selected + file.key }
                    FileRow(
                        moving(), file, if (selecting) file in picked else null,
                        onClick = { if (selecting) toggle() else onOpen(file) }, onLongClick = toggle, onSend = { onSend(listOf(file)) },
                    )
                }
                item { Spacer(Modifier.height(space)) }
            }
        }
    }
}

/** What the list shows: groups, single files, or the files of one [job]. */
private data class Page(val grouped: Boolean, val job: Int?)

@Composable
private fun groupTitle(group: List<Download>) = group[0].post ?: stringResource(R.string.items, group.size)

@Composable
private fun groupDetails(group: List<Download>): String {
    val site = group[0].site
    // A send may include files that were saved before.
    val source = if (group.all { it.action == group[0].action }) source(group[0]) else site
    // Without a title the count stands in its place.
    return if (group[0].post == null) source else "$source · ${stringResource(R.string.items, group.size)}"
}

/** "reddit.com · Sent" */
@Composable
private fun source(file: Download) = stringResource(if (file.action == ShareAction.SAVE) R.string.recent_saved else R.string.recent_sent, file.site)

@Composable
private fun FileRow(modifier: Modifier, file: Download, checked: Boolean? = null, onClick: () -> Unit, onLongClick: (() -> Unit)? = null, onSend: () -> Unit) =
    Entry(modifier, file.thumbnail, file.title, "${source(file)} · ${choiceSummary(file.choice)}", checked, onClick, onLongClick, onSend)

/** [checked] is null unless the user is selecting. */
@Composable
private fun Entry(
    modifier: Modifier, thumbnail: String?, title: String, details: String, checked: Boolean? = null,
    onClick: () -> Unit, onLongClick: (() -> Unit)? = null, onSend: () -> Unit,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
        // One modifier for both, so that the ripple of the long press runs on while the row changes.
        .combinedClickable(role = Role.Checkbox.takeIf { checked != null }, onLongClickLabel = stringResource(R.string.select), onLongClick = onLongClick, onClick = onClick)
        .semantics { if (checked != null) toggleableState = ToggleableState(checked) }
        .padding(start = 16.dp, end = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    AnimatedVisibility(checked != null, enter = expandHorizontally(spatial()) + fadeIn(effects()), exit = shrinkHorizontally(spatial()) + fadeOut(fastEffects())) {
        Checkbox(checked == true, onCheckedChange = null, Modifier.padding(end = 16.dp))
    }
    Thumbnail(thumbnail)
    Column(Modifier.weight(1f).padding(start = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    AnimatedVisibility(checked == null, enter = expandHorizontally(spatial()) + fadeIn(effects()), exit = shrinkHorizontally(spatial()) + fadeOut(fastEffects())) {
        IconButton(onSend) { Icon(painterResource(R.drawable.ic_send), stringResource(R.string.action_send)) }
    }
}

@Composable
private fun Thumbnail(url: String?) = Box(Modifier.size(40.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)) {
    Picture(url?.let { rememberThumbnail(it) }, Modifier.matchParentSize())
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
