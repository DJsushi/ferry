package dev.gaens.ferry.running

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.fetch.progressText
import dev.gaens.ferry.recent.Pictures

/** A whole [share] in the list. */
@Composable
fun RunningRow(share: RunningShare, modifier: Modifier, onClick: (() -> Unit)?, onCancel: () -> Unit) {
    val context = LocalContext.current
    val details = if (share.waiting) stringResource(R.string.waiting_for_connection) else context.progressText(share.number, share.left.size, share.size) ?: if (share.items.isEmpty()) stringResource(R.string.reading_link) else share.site
    Running(modifier, share.left.map { it.thumbnail }.ifEmpty { listOf(share.thumbnail) }, share.name(context), details, share.percent, bar = true, onClick = onClick, onCancel = onCancel)
}

/** An [item] called [title], as long as there is no file to show. Paler until it is its turn. With [noNetwork] its job waits for the connection. */
@Composable
fun RunningRow(noNetwork: Boolean, item: RunningItem, title: String, modifier: Modifier, onCancel: () -> Unit) {
    val state = when (item.state) {
        ItemState.WAITING -> R.string.waiting
        ItemState.FETCHING -> if (noNetwork) R.string.waiting_for_connection else R.string.downloading
        ItemState.DONE -> R.string.done
        ItemState.FAILED, ItemState.CANCELLED -> R.string.fetch_failed // a cancelled one has no row
    }
    Running(
        modifier, listOf(item.thumbnail), title, stringResource(state), item.percent, bar = item.state == ItemState.FETCHING,
        pale = item.state == ItemState.WAITING, failed = item.state == ItemState.FAILED, onCancel = onCancel.takeIf { item.open },
    )
}

@Composable
private fun Running(
    modifier: Modifier, thumbnails: List<String?>, title: String, details: String, percent: Int?, bar: Boolean,
    pale: Boolean = false, failed: Boolean = false, onClick: (() -> Unit)? = null, onCancel: (() -> Unit)?,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier.semantics(mergeDescendants = true) {})
        .padding(start = 16.dp, end = if (onCancel != null) 4.dp else 16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val colors = MaterialTheme.colorScheme
    Pictures(thumbnails, pale)
    Column(Modifier.weight(1f).padding(start = 12.dp)) {
        Line(title, MaterialTheme.typography.bodyLarge, if (pale) colors.onSurfaceVariant else Color.Unspecified)
        Line(details, MaterialTheme.typography.bodySmall, if (failed) colors.error else colors.onSurfaceVariant)
        if (bar) {
            val said = percent?.let { stringResource(R.string.percent, it) }
            // As a text: a screen reader would announce each step of a progress bar.
            val style = Modifier.fillMaxWidth().padding(top = 4.dp).clearAndSetSemantics { if (said != null) contentDescription = said }
            // Progress arrives in steps; Material's own spring lets the bar glide between them.
            val progress by animateFloatAsState((percent ?: 0) / 100f, ProgressIndicatorDefaults.ProgressAnimationSpec, label = "progress")
            if (percent == null) LinearProgressIndicator(style) else LinearProgressIndicator(progress = { progress }, style)
        }
    }
    if (onCancel != null) IconButton(onCancel) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.cancel_item, title)) }
}

@Composable
private fun Line(text: String, style: TextStyle, color: Color) = Text(text, color = color, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
