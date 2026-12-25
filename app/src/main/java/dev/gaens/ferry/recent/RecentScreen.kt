package dev.gaens.ferry.recent

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.choiceSummary
import dev.gaens.ferry.share.rememberThumbnail
import dev.gaens.ferry.ui.theme.FerryTheme

/** What Ferry downloaded lately. A null [downloads] means it is still being read. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentScreen(downloads: List<Download>?, onOpen: (Download) -> Unit, onSend: (Download) -> Unit, onRemove: (Download) -> Unit) {
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.recent_title)) }) }) { padding ->
        LazyColumn(contentPadding = padding) {
            if (downloads?.isEmpty() == true) item {
                Text(
                    stringResource(R.string.no_downloads),
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(downloads.orEmpty(), key = { "${it.action} ${it.choice.encode()} ${it.item}" }) { download ->
                ListItem(
                    leadingContent = { Thumbnail(download.thumbnail) },
                    headlineContent = { Text(download.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Column {
                            Text(stringResource(if (download.action == ShareAction.SAVE) R.string.recent_saved else R.string.recent_sent, download.site))
                            Text(choiceSummary(download.choice))
                        }
                    },
                    trailingContent = {
                        Row {
                            IconButton(onClick = { onSend(download) }) { Icon(painterResource(R.drawable.ic_send), stringResource(R.string.action_send)) }
                            IconButton(onClick = { onRemove(download) }) { Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.remove)) }
                        }
                    },
                    modifier = Modifier.clickable { onOpen(download) },
                )
            }
        }
    }
}

@Composable
private fun Thumbnail(url: String?) = Box(Modifier.size(56.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant)) {
    url?.let { rememberThumbnail(it) }?.let {
        Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    }
}

private val previewDownloads = listOf(
    Download("a", "The insurance claim will be interesting", "reddit.com", null, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4), ShareAction.SEND, 0, "a.mp4", "video/mp4", 0),
    Download("b", "Never Gonna Give You Up", "open.spotify.com", null, Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3), ShareAction.SAVE, 0, "content://b", "audio/mpeg", 0),
)

@Preview(widthDp = 360, heightDp = 400) @Composable private fun ListPreview() = FerryTheme { RecentScreen(previewDownloads, {}, {}, {}) }

@Preview(widthDp = 360, heightDp = 400) @Composable private fun EmptyPreview() = FerryTheme { RecentScreen(emptyList(), {}, {}, {}) }
