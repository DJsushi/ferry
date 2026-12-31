package dev.gaens.ferry.share

import android.text.format.DateUtils
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import dev.gaens.ferry.R
import dev.gaens.ferry.fetch.MAX_PICKS
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.spotify.SpotifyList
import dev.gaens.ferry.resolve.tellApart
import dev.gaens.ferry.search.marked
import dev.gaens.ferry.ui.effects
import dev.gaens.ferry.ui.selectable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** From this many on, swiping through the strip is tedious. */
private const val LIST_FROM = 7

/** Whether the sheet also offers [items] as a list: when there are many, and for songs, as an album's all show the same cover. */
fun hasList(items: List<MediaItem>) = items.size >= LIST_FROM || items.size > 1 && items.none { it.info.photo || it.info.hasVideo }

/** Wider by [by] on both sides, so that the words of text buttons line up with what is above and below them. */
private fun Modifier.outset(by: Dp) = layout { content, limits ->
    val row = content.measure(limits.offset(horizontal = 2 * by.roundToPx()))
    layout(row.width - 2 * by.roundToPx(), row.height) { row.place(-by.roundToPx(), 0) }
}

/** How many items the link of [items] holds, as far as that is known. */
private fun held(items: List<MediaItem>) = maxOf(items[0].total ?: Listing.UNKNOWN, items.size)

/** The items of a link that holds several, as a strip of thumbnails. [done] are downloaded. */
@Composable
fun Picker(items: List<MediaItem>, loading: Boolean, picks: List<String>, done: (MediaItem) -> Boolean, onToggle: (id: String) -> Unit, onPick: (ids: List<String>, on: Boolean) -> Unit, onShowAll: () -> Unit) {
    val named = remember(items) { tellApart(items.map { it.info.title }) }
    Column {
        Text(items[0].post ?: items[0].info.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val notes = listOfNotNull(
            if (held(items) <= MAX_PICKS) stringResource(R.string.picked_count, items[0].info.site, picks.size, items.size)
            else stringResource(R.string.picked_of_most, items[0].info.site, held(items), picks.size, MAX_PICKS),
            if (loading) loaded(items) else part(items)?.invoke(),
            if (items[0].listed && items[0].info.site == "open.spotify.com") stringResource(R.string.from_youtube_music) else null,
        )
        notes.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        FlowRow(Modifier.fillMaxWidth().outset(ButtonDefaults.TextButtonContentPadding.calculateLeftPadding(LayoutDirection.Ltr)), Arrangement.SpaceBetween) {
            PickAll(items, loading, picks, done, searching = false, onPick)
            if (hasList(items)) TextButton(onShowAll) { Text(stringResource(R.string.show_all)) }
        }
        // The one picked at first may be far down a long story. The one before it shows that there are others.
        LazyRow(state = rememberLazyListState((items.indexOfFirst { it.id in picks } - 1).coerceAtLeast(0)), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(items, key = { _, it -> it.id }) { i, item -> Tile(item, name(item, named, i, items.size), item.id in picks) { onToggle(item.id) } }
        }
    }
}

@Composable
internal fun name(item: MediaItem, named: Boolean, i: Int, count: Int) =
    if (named && item.info.title.isNotEmpty()) item.info.title else stringResource(R.string.item_number, i + 1, count)

/** "Video · 14:08" or "Photo" */
@Composable
private fun kind(item: MediaItem) = listOfNotNull(
    stringResource(if (item.info.photo) R.string.type_photo else if (item.info.hasVideo) R.string.type_video else R.string.type_audio),
    length(item),
).joinToString(" · ")

private fun length(item: MediaItem) = item.info.duration?.let { DateUtils.formatElapsedTime(it.toLong()) }

@Composable
private fun Tile(item: MediaItem, name: String, picked: Boolean, onToggle: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    val colors = MaterialTheme.colorScheme
    val spoken = listOfNotNull(name, item.info.artist, kind(item)).joinToString()
    val mark by animateFloatAsState(if (picked) 1f else 0f, effects(), label = "picked")
    Box(
        Modifier.size(96.dp).clip(shape)
            .toggleable(value = picked, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = spoken }
            .border(3.dp, colors.primary.copy(alpha = mark), shape),
    ) {
        Thumbnail(item, Modifier.matchParentSize())
        Box(
            Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp).clip(CircleShape)
                .background(lerp(Color.Black.copy(alpha = 0.4f), colors.primary, mark)).border(2.dp, lerp(Color.White, colors.primary, mark), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(16.dp).graphicsLayer { alpha = mark; scaleX = mark; scaleY = mark }, tint = colors.onPrimary)
        }
        if (!item.info.photo) Row(
            Modifier.align(Alignment.BottomStart).padding(6.dp).clip(MaterialTheme.shapes.extraSmall).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = null, Modifier.size(16.dp), tint = Color.White)
            length(item)?.let { Text(it, color = Color.White, style = MaterialTheme.typography.labelSmall) }
        }
    }
}

/** A row of the list, with what a search [found] in its title and artist. Only rows of [mixed] posts say which kind they are. */
@Composable
internal fun ListRow(item: MediaItem, name: String, found: List<List<IntRange>>, named: Boolean, mixed: Boolean, picked: Boolean, onLongClick: () -> Unit, onToggle: () -> Unit) = Row(
    Modifier.fillMaxWidth().selectable(picked, onLongClick, onToggle).padding(horizontal = 16.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked = picked, onCheckedChange = null)
    // Without names the picture is all that tells the items apart.
    Thumbnail(item, Modifier.size(if (named) 40.dp else 56.dp).clip(MaterialTheme.shapes.small))
    Column(Modifier.weight(1f)) {
        Text(marked(name, found[0]), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val artist = item.info.artist
        val details = listOfNotNull(artist, if (mixed || artist == null && item.info.duration == null) kind(item) else length(item)).joinToString(" · ")
        Text(marked(details, found[1]), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Thumbnail(item: MediaItem, modifier: Modifier) = Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
    val address = item.info.thumbnail ?: if (item.listed && item.info.site == "open.spotify.com") rememberCover(item.url) else null
    Picture(address?.let { rememberThumbnail(it) }, Modifier.fillMaxSize())
}

/** The address of a song's cover. It is asked for only when the song stays on screen, not while a long list flies by. */
@Composable
private fun rememberCover(song: String): String? = produceState(covers[song], song) {
    if (value != null) return@produceState
    delay(300)
    value = withContext(Dispatchers.IO) { SpotifyList.cover(song) }?.also { covers.put(song, it) }
}.value

private val covers = LruCache<String, String>(1000)
