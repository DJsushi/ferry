package dev.gaens.ferry.help

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import dev.gaens.ferry.R
import dev.gaens.ferry.fetch.Quiet
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.recent.Details
import dev.gaens.ferry.recent.Entry
import dev.gaens.ferry.recent.Fate
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.share.LocalExamplePictures
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SheetContent
import dev.gaens.ferry.share.SheetState
import dev.gaens.ferry.share.SupportedApp
import dev.gaens.ferry.ui.theme.FerryTheme

/**
 * What Ferry is for and how to use it. Without [quiet] there is no row about Do Not Disturb; without [onTile] the user has to add the tile by hand.
 * [onDone] is for the first start, when there is nothing to go back to.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(quiet: Quiet?, onQuiet: () -> Unit, onBack: () -> Unit, onTile: (() -> Unit)? = null, onDone: (() -> Unit)? = null) = Scaffold(topBar = {
    CenterAlignedTopAppBar(
        title = { Text(stringResource(R.string.help_title)) },
        navigationIcon = { if (onDone == null) IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back)) } },
    )
}, bottomBar = {
    if (onDone != null) Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Box(Modifier.fillMaxWidth().windowInsetsPadding(BottomAppBarDefaults.windowInsets).padding(horizontal = 16.dp, vertical = 12.dp), Alignment.Center) {
            Button(onDone, Modifier.widthIn(max = 528.dp).fillMaxWidth()) { Text(stringResource(R.string.got_it)) }
        }
    }
}) { padding ->
    Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(padding), Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.help_intro), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(40.dp)) {
                Step(1, R.string.step_share, R.string.step_share_how) { ShareMenuExample() }
                Step(2, R.string.step_choose, R.string.step_choose_how) { SheetExample() }
                Step(3, R.string.step_get, R.string.step_get_how) { ListExample() }
            }
            Section(R.string.supported_apps)
            for (app in SupportedApp.entries) AppRow(app)
            Text(
                stringResource(R.string.not_connected), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Section(R.string.good_to_know)
            if (onTile == null) Fact(R.string.tile_title, R.string.tile_by_hand) else ListItem(
                headlineContent = { Text(stringResource(R.string.tile_title)) },
                supportingContent = { Text(stringResource(R.string.tile_tap)) },
                trailingContent = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                modifier = Modifier.clickable(onClickLabel = stringResource(R.string.tile_add), onClick = onTile),
            )
            if (quiet != null) ListItem(
                headlineContent = { Text(stringResource(R.string.quiet_title)) },
                supportingContent = {
                    Text(stringResource(if (quiet.blocksAll) R.string.quiet_blocks_all else if (quiet.override) R.string.quiet_pops_up else R.string.quiet_held))
                },
                trailingContent = { Icon(painterResource(R.drawable.ic_open), contentDescription = null) },
                modifier = Modifier.clickable(onClickLabel = stringResource(R.string.open_settings), onClick = onQuiet),
            )
            Fact(R.string.private_title, R.string.private_text)
        }
    }
}

/** The three steps in words only, for a list that is still empty. */
@Composable
fun Steps(modifier: Modifier = Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
    Step(1, R.string.step_share, R.string.step_share_how)
    Step(2, R.string.step_choose, R.string.step_choose_how)
    Step(3, R.string.step_get, R.string.step_get_how)
}

@Composable
private fun Step(number: Int, @StringRes title: Int, @StringRes how: Int, example: (@Composable () -> Unit)? = null) = Column {
    Row(Modifier.semantics(mergeDescendants = true) { heading() }) {
        Text("$number", Modifier.width(28.dp), MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
    }
    Text(
        stringResource(how), Modifier.padding(start = 28.dp, top = 4.dp),
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (example != null) Example(example)
}

@Composable
private fun Section(@StringRes title: Int) = Text(
    stringResource(title),
    Modifier.padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleLarge,
)

/** Not a [ListItem]: that centres the icon in a short row and puts it at the top of a long one. */
@Composable
private fun AppRow(app: SupportedApp) = Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(horizontal = 16.dp, vertical = 12.dp)) {
    val (name, works) = MaterialTheme.typography.bodyLarge to MaterialTheme.typography.bodyMedium
    // As high as the name and one line of the text, so that the icon stands between them in every row.
    Box(Modifier.height(with(LocalDensity.current) { name.lineHeight.toDp() + works.lineHeight.toDp() }), Alignment.Center) {
        // Black or white like the logos themselves, never in a colour of the theme.
        Icon(painterResource(app.icon), contentDescription = null, Modifier.testTag("icon"), tint = if (isSystemInDarkTheme()) Color.White else Color.Black)
    }
    Column(Modifier.padding(start = 16.dp)) {
        Text(app.label, style = name)
        Text(stringResource(app.works), style = works, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Fact(@StringRes title: Int, @StringRes text: Int) =
    ListItem(headlineContent = { Text(stringResource(title)) }, supportingContent = { Text(stringResource(text)) })

/** Real parts of Ferry, a bit smaller, that can only be looked at: not tapped, focused or read out. */
@Composable
private fun Example(content: @Composable () -> Unit) = Box(
    Modifier.padding(top = 16.dp).fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(MaterialTheme.colorScheme.surfaceContainerHighest),
) {
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val pictures = remember(colors) {
        PICTURES.zip(listOf(colors.primary, colors.tertiary, colors.secondary)) { name, color ->
            name to createBitmap(1, 1).apply { eraseColor(color.copy(alpha = 0.65f).compositeOver(colors.surface).toArgb()) }
        }.toMap()
    }
    Box(Modifier.clearAndSetSemantics {}.focusProperties { onEnter = { cancelFocusChange() } }.focusGroup()) {
        CompositionLocalProvider(LocalDensity provides Density(density.density * 0.85f, density.fontScale), LocalExamplePictures provides pictures, content = content)
    }
    Box(Modifier.matchParentSize().pointerInput(Unit) {}) // takes the taps
}

/** Ferry's two entries among those of other apps. */
@Composable
private fun ShareMenuExample() = Row(Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 8.dp)) {
    val context = LocalContext.current
    val icon = remember { context.applicationInfo.loadIcon(context.packageManager).toBitmap(192, 192).asImageBitmap() }
    val other = MaterialTheme.colorScheme.outlineVariant
    @Composable fun Target(label: @Composable () -> Unit, picture: @Composable (Modifier) -> Unit) =
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            picture(Modifier.size(56.dp))
            label()
        }
    @Composable fun Other() = Target({ Box(Modifier.padding(top = 4.dp).size(40.dp, 8.dp).background(other, CircleShape)) }) { Box(it.background(other, CircleShape)) }
    @Composable fun Ferry(@StringRes name: Int) =
        Target({ Text(stringResource(name), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }) { Image(icon, null, it) }
    Other()
    Ferry(R.string.share_save)
    Ferry(R.string.share_send)
    Other()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetExample() {
    val post = stringResource(R.string.example_post)
    val state = remember(post) {
        val items = listOf(14, null, 32, 9).mapIndexed { i, seconds ->
            val info = MediaInfo("", PICTURES[i % 3], SITE, seconds != null, if (seconds == null) emptySet() else setOf(480, 720, 1080), null, null, seconds, photo = seconds == null)
            MediaItem("$i", info, post = post)
        }
        SheetState.Ready(items, Options.offer(items.map { it.info }))
    }
    // It rises from the lower edge, as on the phone.
    Surface(Modifier.padding(start = 16.dp, end = 16.dp, top = 32.dp), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.heightIn(max = 560.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BottomSheetDefaults.DragHandle()
            SheetContent(ShareAction.SEND, state, { _, _, _ -> }, {})
        }
    }
}

@Composable
private fun ListExample() = Surface(Modifier.padding(16.dp), MaterialTheme.shapes.large, MaterialTheme.colorScheme.background) {
    Entry(
        Modifier.padding(vertical = 4.dp), PICTURES, stringResource(R.string.example_post),
        SITE, Details(listOf(MediaType.VIDEO, MediaType.PHOTO), null, Fate.SENT), onClick = {}, onSend = {},
    )
}

private const val SITE = "instagram.com"
/** Plain tiles in the colours of the theme stand in for photos. */
private val PICTURES = listOf("example 1", "example 2", "example 3")

@Preview(widthDp = 360, heightDp = 1700) @Composable private fun HelpPreview() = FerryTheme { HelpScreen(Quiet(0, false, null), {}, {}, {}) }

@Preview(widthDp = 360, heightDp = 1700, uiMode = UI_MODE_NIGHT_YES) @Composable private fun HelpDarkPreview() = HelpPreview()
