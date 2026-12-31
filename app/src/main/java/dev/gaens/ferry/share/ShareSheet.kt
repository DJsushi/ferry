package dev.gaens.ferry.share

import android.content.Context
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.text.format.Formatter
import android.util.LruCache
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.fetch.MAX_PICKS
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Offer
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.media.SizeEstimate
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.SignedInPage
import dev.gaens.ferry.resolve.instagram.InstagramPage
import dev.gaens.ferry.resolve.x.XPage
import dev.gaens.ferry.ui.Appear
import dev.gaens.ferry.ui.Fade
import dev.gaens.ferry.ui.Sheet
import dev.gaens.ferry.ui.spatial
import dev.gaens.ferry.ui.theme.FerryTheme
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the sheet shows: still reading the link, the item with its offer, or a send under way. */
sealed interface SheetState {
    data object Loading : SheetState
    /**
     * [downloaded] are the choices whose file Ferry already has, for each `MediaItem.id`. [done] are those it lists as downloaded for this action, also
     * without a file, and [hopeless] the ids of those that failed for good; only a list that does not fit into one download needs these two. While [loading], more [items] come in at the end.
     * [shared] is the id of the one that the link points at, where it tells.
     */
    data class Ready(
        val items: List<MediaItem>, val offer: Offer, val downloaded: Map<String, Set<Choice>> = emptyMap(), val loading: Boolean = false,
        val done: Map<String, Set<Choice>> = emptyMap(), val hopeless: Set<String> = emptySet(),
        val shared: String? = null,
    ) : SheetState {
        val item get() = items.find { it.id == shared } ?: items.first()
    }
    /**
     * No choices, only progress and cancel. [item] is null while a send with a site default still
     * reads the link, and the first of [count]; a null [percent] means it cannot be counted. While [waiting] the connection is gone.
     */
    data class Fetching(val item: MediaItem?, val percent: Int?, val count: Int = 1, val waiting: Boolean = false) : SheetState
    /** The post needs an account, and the user decides whether Ferry may use it. */
    data class Login(val ask: Ask, val site: Site) : SheetState
    data object Closed : SheetState
}

/** What Ferry asks before it uses an account. */
enum class Ask { SIGN_IN, /** The site has ended the login. */ SIGNED_OUT, TRY, /** The site showed something that the user should see. */ PAUSED }

private val SheetState.item: MediaItem?
    get() = when (this) {
        is SheetState.Ready -> item
        is SheetState.Fetching -> item
        SheetState.Loading, is SheetState.Login, SheetState.Closed -> null
    }

/** Slides away when [state] turns to closed. Before the user loses choices it asks. [onScreen] hears when it is there and when it is gone. */
@Composable
fun ShareSheet(
    action: ShareAction,
    state: SheetState,
    onConfirm: (picked: List<MediaItem>, Choice, remember: Boolean) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onScreen: (Boolean) -> Unit = {},
    onSignIn: () -> Unit = {},
    onTry: (dontAsk: Boolean) -> Unit = {},
) {
    var changed by rememberSaveable { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf(false) }
    val losing = changed && state is SheetState.Ready
    Sheet(state.takeIf { it != SheetState.Closed }, onDismiss, onRefuse = { asking = true }.takeIf { losing }) {
        DisposableEffect(Unit) {
            onScreen(true)
            onDispose { onScreen(false) }
        }
        Fade(it, key = { state -> state is SheetState.Login }, resize = true) { state ->
            if (state is SheetState.Login) LoginContent(state.ask, state.site, onSignIn, onTry, onDismiss)
            else SheetContent(action, state, onConfirm, onCancel, onChange = { changed = true })
        }
    }
    if (asking && losing) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(if (action == ShareAction.SEND) R.string.leave_sending else R.string.leave_saving)) },
        text = { Text(stringResource(R.string.leave_choices)) },
        confirmButton = { TextButton({ asking = false; changed = false; onDismiss() }) { Text(stringResource(R.string.leave)) } },
        dismissButton = { TextButton({ asking = false }) { Text(stringResource(R.string.stay)) } },
    )
}

/** The question before an account is used, in place of the choices. */
@Composable
fun LoginContent(ask: Ask, site: Site, onSignIn: () -> Unit, onTry: (dontAsk: Boolean) -> Unit, onCancel: () -> Unit) {
    var dontAsk by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        // With large text this part scrolls, and the buttons stay in reach.
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                when (ask) {
                    Ask.SIGN_IN -> stringResource(R.string.needs_sign_in)
                    Ask.SIGNED_OUT -> stringResource(R.string.signed_out_of, site.label)
                    Ask.TRY -> stringResource(R.string.try_title, site.label)
                    Ask.PAUSED -> stringResource(R.string.site_wants_you, site.label)
                },
                Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite }, // it may take the place of the progress bar
                style = MaterialTheme.typography.titleLarge,
            )
            val texts = when (ask) {
                Ask.SIGN_IN -> listOf(R.string.sign_in_text)
                Ask.SIGNED_OUT -> listOf(R.string.sign_in_again_text)
                Ask.TRY -> listOf(R.string.try_text, if (site == Site.X) R.string.try_risk_x else R.string.try_risk)
                Ask.PAUSED -> listOf(R.string.paused_text)
            }
            texts.forEach { Text(stringResource(it, site.label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (ask == Ask.TRY) Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = dontAsk, role = Role.Checkbox, onValueChange = { dontAsk = it }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = dontAsk, onCheckedChange = null)
                Text(stringResource(R.string.dont_ask_again, site.label), Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onCancel, Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
            Button({ if (ask == Ask.TRY) onTry(dontAsk) else onSignIn() }, Modifier.weight(1f)) {
                Text(when (ask) {
                    Ask.TRY -> stringResource(R.string.try_it)
                    Ask.PAUSED -> stringResource(R.string.open_site, site.label)
                    Ask.SIGN_IN, Ask.SIGNED_OUT -> stringResource(R.string.sign_in_button)
                })
            }
        }
    }
}

@Preview(widthDp = 360) @Composable private fun TryPreview() = FerryTheme { LoginContent(Ask.TRY, Site.X, {}, {}, {}) }

@Preview(widthDp = 360, fontScale = 2f) @Composable private fun SignInPreview() = FerryTheme { LoginContent(Ask.SIGN_IN, Site.INSTAGRAM, {}, {}, {}) }

/** The sheet's body, apart from the sheet itself so that previews and tests can show it. [onChange] hears of picks and changed choices. */
@Composable
fun SheetContent(
    action: ShareAction,
    state: SheetState,
    onConfirm: (picked: List<MediaItem>, Choice, remember: Boolean) -> Unit,
    onCancel: () -> Unit,
    thumbnail: Bitmap? = state.item?.info?.thumbnail?.let { rememberThumbnail(it) },
    onChange: () -> Unit = {},
) {
    // Kept while its choices fade out for the progress.
    var last by remember { mutableStateOf<SheetState.Ready?>(null) }
    if (state is SheetState.Ready) last = state
    val ready = last
    // They begin with the first items that come and stay when others do, also when a new one is on top now.
    var picks by rememberSaveable(ready == null) { mutableStateOf(if (ready == null || hasList(ready.items) && ready.shared == null) emptyList() else listOf(ready.item.id)) }
    val picked = remember(ready?.items, picks) { val ids = picks.toSet(); ready?.items?.filter { it.id in ids }.orEmpty() }
    LaunchedEffect(ready?.items) {
        // An item may have left the list. What changes the picks takes them as they are at that moment: the next tap may come before this is drawn again.
        val ids = ready?.items?.mapTo(HashSet()) { it.id } ?: return@LaunchedEffect
        if (!ids.containsAll(picks)) picks = picks.filter { it in ids }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    /** All that picks something comes through here. Of too many the first ones are taken, and with [tell] the user hears why. */
    fun change(new: List<String>, tell: Boolean = true): Boolean {
        val fitting = new.take(MAX_PICKS)
        if (fitting.size < new.size && tell) scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(resources.getString(R.string.most_at_a_time, MAX_PICKS), duration = SnackbarDuration.Short)
        }
        if (fitting.toSet() == picks.toSet()) return false
        picks = fitting
        onChange()
        return true
    }
    fun byHand(new: List<String>, tell: Boolean = true) {
        // "Undo" would wipe out these picks.
        if (change(new, tell)) snackbar.currentSnackbarData?.let { if (it.visuals.actionLabel != null) it.dismiss() }
    }
    val toggle = { id: String -> byHand(if (id in picks) picks - id else picks + id) }
    var told by remember { mutableStateOf(false) }
    val drag = { new: List<String>, starts: Boolean ->
        if (starts) told = false
        byHand(new, tell = !told)
        if (new.size > MAX_PICKS) told = true
    }
    val pick = { ids: List<String>, on: Boolean ->
        val before = picks
        change(if (on) (picks + ids).distinct() else picks - ids.toSet())
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val message = resources.getString(if (on) R.string.picked_these else R.string.unpicked_these, ids.size)
            if (snackbar.showSnackbar(message, resources.getString(R.string.undo), duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) picks = before
        }
        Unit
    }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val several = ready != null && ready.items.size > 1
    var choice by rememberSaveable(ready == null, saver = ChoiceSaver) { mutableStateOf(ready?.offer?.initial) }
    var rememberChoice by rememberSaveable { mutableStateOf(false) }
    val done = remember(ready?.done, ready?.hopeless, choice) {
        { item: MediaItem -> item.id in ready?.hopeless.orEmpty() || ready?.done?.get(item.id)?.let { had -> (choice ?: ready.offer.initial).let { it in had || Options.fit(it, item.info) in had } } == true }
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        // On a small screen this part scrolls, and the button stays in reach.
        Box(Modifier.weight(1f, fill = false)) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Fade(several && state is SheetState.Ready, resize = true) { picking ->
                    if (picking && ready != null) Picker(ready.items, ready.loading, picks, done, toggle, pick, onShowAll = { showAll = true })
                    else Preview(state.item, thumbnail, (state as? SheetState.Fetching)?.count ?: 1)
                }
                Appear(state == SheetState.Loading) { LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)) }
                if (ready != null) {
                    val current = choice ?: ready.offer.initial
                    // Photos are fetched as they are.
                    val hasChoices = ready.offer.initial != Options.PHOTO && (picked.isEmpty() || picked.any { !it.info.photo })
                    val choosing = state is SheetState.Ready
                    Appear(choosing && hasChoices) {
                        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { ChoiceRows(ready.offer, current) { if (it != current) onChange(); choice = it } }
                    }
                    val previews = picked.count { it.info.preview }
                    val notice = when {
                        picked.isNotEmpty() && picked.all { Options.fit(current, it.info) in ready.downloaded[it.id].orEmpty() } -> R.string.already_downloaded
                        previews > 0 -> if (picked.size == 1) R.string.preview_only else R.string.preview_some
                        picked.any { !it.info.photo && Options.losesQuality(it.info, current) } -> R.string.quality_loss_mp3
                        else -> null
                    }
                    var lastNotice by remember { mutableIntStateOf(R.string.already_downloaded) }
                    if (notice != null) lastNotice = notice
                    Appear(choosing && notice != null) {
                        Text(
                            stringResource(lastNotice, previews, picked.size),
                            Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Appear(choosing && hasChoices) {
                        Row(
                            Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp)
                                .toggleable(value = rememberChoice, role = Role.Checkbox, onValueChange = { rememberChoice = it; onChange() }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = rememberChoice, onCheckedChange = null)
                            Text(stringResource(R.string.remember_for_site), Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            if (!showAll) SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        Fade(state is SheetState.Fetching, Modifier.padding(top = 8.dp), resize = true) { fetching ->
            if (fetching) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Appear((state as? SheetState.Fetching)?.waiting == true) {
                    Text(
                        stringResource(R.string.waiting_for_connection), Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val bar = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                val percent = (state as? SheetState.Fetching)?.percent
                // Progress arrives in steps; Material's own spring lets the bar glide between them.
                val progress by animateFloatAsState((percent ?: 0) / 100f, ProgressIndicatorDefaults.ProgressAnimationSpec, label = "progress")
                if (percent == null) LinearProgressIndicator(bar) else LinearProgressIndicator(progress = { progress }, bar)
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            } else Button(
                onClick = { ready?.let { onConfirm(picked, choice ?: it.offer.initial, rememberChoice && picked.any { item -> !item.info.photo }) } },
                enabled = picked.isNotEmpty() && state is SheetState.Ready,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val name = stringResource(if (action == ShareAction.SEND) R.string.action_send else R.string.action_download)
                val label = if (several && picked.isNotEmpty()) stringResource(R.string.action_count, name, picked.size) else name
                val sizes = picked.map { SizeEstimate.of(it.info, Options.fit(choice ?: ready!!.offer.initial, it.info)) }
                // Only when all are known: the total of some would mislead.
                val size = sizes.takeIf { it.isNotEmpty() && null !in it }?.sumOf { it!! }
                    ?.let { Formatter.formatShortFileSize(LocalContext.current, it) }
                Text(if (size == null) label else stringResource(R.string.action_with_size, label, size))
            }
        }
    }
    if (ready != null && several) ItemList(showAll && state is SheetState.Ready, ready.items, ready.loading, picks, done, snackbar, toggle, drag, pick, onClose = { showAll = false })
}

@Composable
private fun Preview(item: MediaItem?, thumbnail: Bitmap?, count: Int) {
    val info = item?.info
    Row(Modifier.animateContentSize(spatial()), verticalAlignment = Alignment.CenterVertically) {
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
            Picture(thumbnail, Modifier.matchParentSize())
        }
        Column(Modifier.padding(start = 16.dp).weight(1f)) {
            Text(
                if (count > 1) stringResource(R.string.items, count) else info?.title ?: stringResource(R.string.reading_link),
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
fun choiceSummary(choice: Choice) = choiceSummary(LocalResources.current, choice)

fun choiceSummary(resources: Resources, choice: Choice): String {
    val type = typeLabel(resources, choice.type)
    return if (choice.type == MediaType.PHOTO) type
    else "$type · ${qualityAndFormat(resources, choice)}"
}

/** "720p · MP4" */
fun qualityAndFormat(resources: Resources, choice: Choice) = "${qualityLabel(resources, choice.quality)} · ${formatLabel(resources, choice.format)}"

@Composable
fun <T> Choices(
    @StringRes name: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    describe: @Composable (T) -> String = label,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onSelect: (T) -> Unit,
) {
    val description = stringResource(name)
    SingleChoiceSegmentedButtonRow(modifier.semantics { contentDescription = description }) {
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

@Composable internal fun typeLabel(type: MediaType) = typeLabel(LocalResources.current, type)
@Composable private fun formatLabel(format: Format) = formatLabel(LocalResources.current, format)
@Composable private fun qualityLabel(quality: Quality) = qualityLabel(LocalResources.current, quality)

internal fun typeLabel(resources: Resources, type: MediaType) = resources.getString(when (type) {
    MediaType.AUDIO -> R.string.type_audio
    MediaType.VIDEO -> R.string.type_video
    MediaType.PHOTO -> R.string.type_photo
})

private fun formatLabel(resources: Resources, format: Format) = when (format) {
    Format.MP3 -> "MP3"
    Format.MP4 -> "MP4"
    Format.ORIGINAL -> resources.getString(R.string.format_original)
}

private fun qualityLabel(resources: Resources, quality: Quality) = when (quality) {
    Quality.Best -> resources.getString(R.string.quality_best)
    is Quality.Height -> resources.getString(R.string.quality_height, quality.px)
    is Quality.Bitrate -> resources.getString(R.string.quality_bitrate, quality.kbps)
}

@Composable
private fun qualityDescription(quality: Quality) =
    if (quality is Quality.Bitrate) stringResource(R.string.quality_bitrate_spoken, quality.kbps) else qualityLabel(quality)

val ChoiceSaver = androidx.compose.runtime.saveable.Saver<androidx.compose.runtime.MutableState<Choice?>, String>(
    save = { it.value?.encode().orEmpty() },
    restore = { mutableStateOf(Choice.decode(it)) },
)

/** A thumbnail that fades in once it is loaded. */
@Composable
fun Picture(bitmap: Bitmap?, modifier: Modifier) = Fade(bitmap, modifier) {
    if (it != null) Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
}

/** Pictures by address for examples, which must not need the network. */
val LocalExamplePictures = staticCompositionLocalOf { emptyMap<String, Bitmap>() }

/** Whether pictures that are not in memory have to wait, as they only fly past. */
val LocalPicturesWait = staticCompositionLocalOf { { false } }

/** Null until loaded, and on any failure: the preview then keeps its plain placeholder. */
@Composable
fun rememberThumbnail(url: String): Bitmap? {
    val context = LocalContext.current.applicationContext
    val wait = LocalPicturesWait.current
    return LocalExamplePictures.current[url] ?: produceState(thumbnails[url], url) {
        if (value != null) return@produceState
        snapshotFlow(wait).first { !it }
        value = loadThumbnail(context, url)
    }.value
}

/** Null on any failure. A caller that stops waiting leaves the load running, for whoever asks next. */
suspend fun loadThumbnail(context: Context, url: String): Bitmap? =
    thumbnails[url] ?: loading.async { runCatching { fetchThumbnail(context.applicationContext, url) }.getOrNull()?.also { thumbnails.put(url, it) } }.await()

private val loading = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/** So that scrolling back in a list does not load them again. */
private val thumbnails = object : LruCache<String, Bitmap>(16_000_000) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount
}

/** Scaled down while decoding: a full-size photo takes 12 MB of memory, and a list shows many. */
private fun fetchThumbnail(context: Context, url: String): Bitmap? {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 10_000 }
    // The address may come from a page that the account opened, and should not seem to move to another browser.
    if (InstagramPage.serves(url) || XPage.serves(url)) conn.setRequestProperty("User-Agent", SignedInPage.agent(context))
    val bytes = try { conn.inputStream.use { it.readBytes() } } finally { conn.disconnect() }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = maxOf(1, minOf(options.outWidth, options.outHeight) / 300)
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}

private fun previewItem(site: String, title: String, hasVideo: Boolean, audioCodec: String?) = MediaInfo(
    title = title, thumbnail = null, site = site, hasVideo = hasVideo,
    heights = if (hasVideo) setOf(360, 720, 1080) else emptySet(), audioCodec = audioCodec, videoCodec = null,
).let { SheetState.Ready(listOf(MediaItem("https://example.com", it)), Options.offer(it)) }

@Composable
private fun SheetPreview(action: ShareAction, state: SheetState) = FerryTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) { SheetContent(action, state, { _, _, _ -> }, {}, thumbnail = null) }
}

@Preview(widthDp = 360) @Composable private fun LoadingPreview() = SheetPreview(ShareAction.SAVE, SheetState.Loading)

@Preview(widthDp = 360) @Composable private fun VideoPreview() =
    SheetPreview(ShareAction.SAVE, previewItem("reddit.com", "The insurance claim will be interesting", true, "mp4a.40.2"))

@Preview(widthDp = 360) @Composable private fun AudioPreview() =
    SheetPreview(ShareAction.SEND, previewItem("music.youtube.com", "Never Gonna Give You Up", true, "opus"))

@Preview(widthDp = 360) @Composable private fun AudioOnlyPreview() =
    SheetPreview(ShareAction.SAVE, previewItem("soundcloud.com", "A very long track title that goes on and on until it needs two lines or more", false, "mp3"))

private fun previewItems(count: Int, title: (Int) -> String) = (1..count).map {
    val photo = it % 3 == 0
    MediaItem("https://example.com/$it", MediaInfo(title(it), null, "instagram.com", !photo, if (photo) emptySet() else setOf(720), null, null, if (photo) null else 61 * it, photo = photo), post = "Post by someone")
}.let { items -> SheetState.Ready(items, Options.offer(items.map { it.info })) }

@Preview(widthDp = 360) @Composable private fun PickerPreview() = SheetPreview(ShareAction.SEND, previewItems(5) { "Video by someone" })

@Preview(widthDp = 360, uiMode = UI_MODE_NIGHT_YES) @Composable private fun PickerDarkPreview() = PickerPreview()

@Preview(widthDp = 360) @Composable private fun PickerListPreview() =
    SheetPreview(ShareAction.SAVE, previewItems(9) { "Part $it of a series with quite a long title that needs two lines" })

@Preview(widthDp = 360) @Composable private fun FetchingPreview() =
    SheetPreview(ShareAction.SEND, SheetState.Fetching(previewItem("reddit.com", "The insurance claim will be interesting", true, null).item, 42))

@Preview(widthDp = 360, uiMode = UI_MODE_NIGHT_YES) @Composable private fun VideoDarkPreview() = VideoPreview()

@Preview(widthDp = 360, uiMode = UI_MODE_NIGHT_YES) @Composable private fun AudioDarkPreview() = AudioPreview()
