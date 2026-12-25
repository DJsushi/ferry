package dev.gaens.ferry.share

import android.text.format.DateUtils
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.ui.Fade
import dev.gaens.ferry.ui.effects

/** From this many on, swiping through the strip is tedious. */
private const val LIST_FROM = 7

/** The items of a link that holds several, as a strip of thumbnails or, with [showAll], as a list. */
@Composable
fun Picker(items: List<MediaItem>, picked: List<MediaItem>, showAll: Boolean, onShowAll: (Boolean) -> Unit, onToggle: (id: String) -> Unit) {
    val ids = picked.map { it.id }.toSet()
    // On Instagram all items of a post share a title, "Photo by" or "Video by" someone.
    val named = items.map { it.info.title.replaceFirst("Photo by", "Video by") }.distinct().size > 1
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Fade(showAll, resize = true) { all ->
            if (all) LazyColumn(Modifier.heightIn(max = 320.dp)) {
                itemsIndexed(items, key = { _, it -> it.id }) { i, item -> ListRow(item, name(item, named, i, items.size), item.id in ids) { onToggle(item.id) } }
            } else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(items, key = { _, it -> it.id }) { i, item -> Tile(item, name(item, named, i, items.size), item.id in ids) { onToggle(item.id) } }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(items[0].post ?: items[0].info.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(R.string.picked_count, items[0].info.site, picked.size, items.size),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (items.size >= LIST_FROM) {
                TextButton(onClick = { onShowAll(!showAll) }) { Text(stringResource(if (showAll) R.string.show_less else R.string.show_all)) }
            }
        }
    }
}

@Composable
private fun name(item: MediaItem, named: Boolean, i: Int, count: Int) =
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
    val spoken = "$name, ${kind(item)}"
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

@Composable
private fun ListRow(item: MediaItem, name: String, picked: Boolean, onToggle: () -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(value = picked, role = Role.Checkbox, onValueChange = { onToggle() }).padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Checkbox(checked = picked, onCheckedChange = null)
    Thumbnail(item, Modifier.size(56.dp).clip(MaterialTheme.shapes.small))
    Column(Modifier.weight(1f)) {
        Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(kind(item), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Thumbnail(item: MediaItem, modifier: Modifier) = Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
    Picture(item.info.thumbnail?.let { rememberThumbnail(it) }, Modifier.fillMaxSize())
}
