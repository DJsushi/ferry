package dev.gaens.ferry.share

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Offer
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.media.SizeEstimate
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.ui.theme.FerryTheme
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the sheet shows: still reading the link, the item with its offer, or a send under way. */
sealed interface SheetState {
    data object Loading : SheetState
    /** [downloaded] are the choices whose file Ferry already has. */
    data class Ready(val item: MediaItem, val offer: Offer, val downloaded: Set<Choice> = emptySet()) : SheetState
    /**
     * No choices, only progress and cancel. [item] is null while a send with a site default still
     * reads the link; a null [percent] means it cannot be counted.
     */
    data class Fetching(val item: MediaItem?, val percent: Int?) : SheetState
    data object Closed : SheetState
}

private val SheetState.item: MediaItem?
    get() = when (this) {
        is SheetState.Ready -> item
        is SheetState.Fetching -> item
        SheetState.Loading, SheetState.Closed -> null
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(
    action: ShareAction,
    state: SheetState,
    onConfirm: (Choice, remember: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    // Fully open: the one action sits at the bottom, and a half-open sheet would hide it on small phones.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        SheetContent(action, state, onConfirm, onDismiss)
    }
}

/** The sheet's body, apart from the sheet itself so that previews and tests can show it. */
@Composable
fun SheetContent(
    action: ShareAction,
    state: SheetState,
    onConfirm: (Choice, remember: Boolean) -> Unit,
    onCancel: () -> Unit,
    thumbnail: Bitmap? = state.item?.info?.thumbnail?.let { rememberThumbnail(it) },
) {
    val ready = state as? SheetState.Ready
    // Keyed on the item, so a rotation keeps the choice but a new item starts from its offer.
    var choice by rememberSaveable(ready?.item?.url, saver = ChoiceSaver) { mutableStateOf(ready?.offer?.initial) }
    var remember by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Preview(state.item, thumbnail)
        if (state is SheetState.Fetching) {
            val bar = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            if (state.percent == null) LinearProgressIndicator(bar)
            else LinearProgressIndicator(progress = { state.percent / 100f }, bar)
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            return@Column
        }
        if (ready == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp))
        } else {
            val current = choice ?: ready.offer.initial
            Spacer(Modifier.height(8.dp))
            ChoiceRows(ready.offer, current) { choice = it }
            val notice = when {
                current in ready.downloaded -> R.string.already_downloaded
                Options.losesQuality(ready.item.info, current) -> R.string.quality_loss_mp3
                else -> null
            }
            if (notice != null) {
                Text(
                    stringResource(notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .toggleable(value = remember, role = Role.Checkbox, onValueChange = { remember = it }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = remember, onCheckedChange = null)
                Text(stringResource(R.string.remember_for_site), Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Button(
            onClick = { ready?.let { onConfirm(choice ?: it.offer.initial, remember) } },
            enabled = ready != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val label = stringResource(if (action == ShareAction.SEND) R.string.action_send else R.string.action_download)
            val size = ready?.let { SizeEstimate.of(it.item.info, choice ?: it.offer.initial) }
                ?.let { Formatter.formatShortFileSize(LocalContext.current, it) }
            Text(if (size == null) label else stringResource(R.string.action_with_size, label, size))
        }
    }
}

@Composable
private fun Preview(item: MediaItem?, thumbnail: Bitmap?) {
    val info = item?.info
    Row(verticalAlignment = Alignment.CenterVertically) {
        val shape = MaterialTheme.shapes.small
        val ratio = thumbnail?.let { (it.width.toFloat() / it.height).coerceIn(1f, 16f / 9) } ?: (16f / 9)
        val placeholder = MaterialTheme.colorScheme.surfaceVariant
        // While the link is read a band of light sweeps across the empty box (a shimmer skeleton).
        val sweep = if (info == null) {
            rememberInfiniteTransition(label = "shimmer").animateFloat(
                initialValue = 0f, targetValue = 1f, label = "sweep",
                animationSpec = infiniteRepeatable(tween(1300, delayMillis = 300, easing = LinearEasing)),
            )
        } else null
        val light = Color.White.copy(alpha = if (placeholder.luminance() > 0.5f) 0.6f else 0.1f)
        Box(
            Modifier.height(56.dp).aspectRatio(ratio).clip(shape).background(placeholder)
                .drawWithContent {
                    drawContent()
                    val progress = sweep?.value ?: return@drawWithContent
                    val band = size.width / 2
                    val x = -band + progress * (size.width + 2 * band)
                    drawRect(Brush.linearGradient(listOf(Color.Transparent, light, Color.Transparent), Offset(x - band, 0f), Offset(x + band, size.height)))
                },
        ) {
            if (thumbnail != null) {
                Image(thumbnail.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            }
        }
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(
                info?.title ?: stringResource(R.string.reading_link),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (info != null) {
                // A Spotify track shows the song that will actually be fetched, and where it comes from.
                val source = item.match?.let { stringResource(R.string.matched_song, it.artists.joinToString(", ")) } ?: info.site
                Text(source, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Type, quality and format; also how the settings edit a stored default. */
@Composable
fun ChoiceRows(offer: Offer, choice: Choice, onChange: (Choice) -> Unit) {
    if (offer.types.size > 1) {
        Choices(R.string.choice_type, offer.types, choice.type, ::typeLabel) { onChange(Options.defaultFor(it)) }
    }
    Choices(R.string.choice_quality, offer.qualities(choice.type), choice.quality, ::qualityLabel, ::qualityDescription) {
        onChange(choice.copy(quality = it))
    }
    Choices(R.string.choice_format, offer.formats(choice.type), choice.format, ::formatLabel) { onChange(choice.copy(format = it)) }
}

/** "Video · 720p · MP4" */
@Composable
fun choiceSummary(choice: Choice) = listOf(typeLabel(choice.type), qualityLabel(choice.quality), formatLabel(choice.format)).joinToString(" · ")

@Composable
private fun <T> Choices(
    @StringRes name: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    describe: @Composable (T) -> String = label,
    onSelect: (T) -> Unit,
) {
    val description = stringResource(name)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().semantics { contentDescription = description }) {
        options.forEachIndexed { i, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
            ) {
                val spoken = describe(option)
                Text(label(option), Modifier.semantics { contentDescription = spoken }, maxLines = 1)
            }
        }
    }
}

@Composable
private fun typeLabel(type: MediaType) = stringResource(if (type == MediaType.AUDIO) R.string.type_audio else R.string.type_video)

@Composable
private fun formatLabel(format: Format) = when (format) {
    Format.MP3 -> "MP3"
    Format.MP4 -> "MP4"
    Format.ORIGINAL -> stringResource(R.string.format_original)
}

@Composable
private fun qualityLabel(quality: Quality) = when (quality) {
    Quality.Best -> stringResource(R.string.quality_best)
    is Quality.Height -> stringResource(R.string.quality_height, quality.px)
    is Quality.Bitrate -> stringResource(R.string.quality_bitrate, quality.kbps)
}

@Composable
private fun qualityDescription(quality: Quality) =
    if (quality is Quality.Bitrate) stringResource(R.string.quality_bitrate_spoken, quality.kbps) else qualityLabel(quality)

val ChoiceSaver = androidx.compose.runtime.saveable.Saver<androidx.compose.runtime.MutableState<Choice?>, String>(
    save = { it.value?.encode().orEmpty() },
    restore = { mutableStateOf(Choice.decode(it)) },
)

/** Null until loaded, and on any failure: the preview then keeps its plain placeholder. */
@Composable
fun rememberThumbnail(url: String): Bitmap? = produceState<Bitmap?>(null, url) {
    value = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 10_000 }
            try { conn.inputStream.use(BitmapFactory::decodeStream) } finally { conn.disconnect() }
        }.getOrNull()
    }
}.value

private fun previewItem(site: String, title: String, hasVideo: Boolean, audioCodec: String?) = MediaInfo(
    title = title, thumbnail = null, site = site, hasVideo = hasVideo,
    heights = if (hasVideo) setOf(360, 720, 1080) else emptySet(), audioCodec = audioCodec, videoCodec = null,
).let { SheetState.Ready(MediaItem("https://example.com", it), Options.offer(it)) }

@Composable
private fun SheetPreview(action: ShareAction, state: SheetState) = FerryTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) { SheetContent(action, state, { _, _ -> }, {}, thumbnail = null) }
}

@Preview(widthDp = 360) @Composable private fun LoadingPreview() = SheetPreview(ShareAction.SAVE, SheetState.Loading)

@Preview(widthDp = 360) @Composable private fun VideoPreview() =
    SheetPreview(ShareAction.SAVE, previewItem("reddit.com", "The insurance claim will be interesting", true, "mp4a.40.2"))

@Preview(widthDp = 360) @Composable private fun AudioPreview() =
    SheetPreview(ShareAction.SEND, previewItem("music.youtube.com", "Never Gonna Give You Up", true, "opus"))

@Preview(widthDp = 360) @Composable private fun AudioOnlyPreview() =
    SheetPreview(ShareAction.SAVE, previewItem("soundcloud.com", "A very long track title that goes on and on until it needs two lines or more", false, "mp3"))

@Preview(widthDp = 360) @Composable private fun FetchingPreview() =
    SheetPreview(ShareAction.SEND, SheetState.Fetching(previewItem("reddit.com", "The insurance claim will be interesting", true, null).item, 42))

@Preview(widthDp = 360, uiMode = UI_MODE_NIGHT_YES) @Composable private fun VideoDarkPreview() = VideoPreview()

@Preview(widthDp = 360, uiMode = UI_MODE_NIGHT_YES) @Composable private fun AudioDarkPreview() = AudioPreview()
