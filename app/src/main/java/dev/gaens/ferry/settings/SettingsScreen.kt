package dev.gaens.ferry.settings

import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Limits
import dev.gaens.ferry.recent.Loss
import dev.gaens.ferry.recent.NO_LIMIT
import dev.gaens.ferry.recent.Space
import dev.gaens.ferry.share.ChoiceRows
import dev.gaens.ferry.share.ChoiceSaver
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.choiceSummary
import dev.gaens.ferry.ui.Sheet
import dev.gaens.ferry.ui.moving
import dev.gaens.ferry.ui.rememberListSpring
import dev.gaens.ferry.ui.spatial
import dev.gaens.ferry.ui.theme.FerryTheme

/** The engine row: its version once known, whether there is a newer one, and how the last "Update now" went. */
data class EngineStatus(val version: String? = null, val newer: Boolean = false, val updating: Boolean = false, val message: Int? = null)

/** Ferry's login on [site], and whether it [asks] before using it. */
data class AccountStatus(val site: Site, val signedIn: Boolean, val asks: Boolean = true, val paused: Boolean = false)

/** A null [defaults] means they are still being read, and so with the [accounts]. [onLower] tells which files lower limits would delete, null for none. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    defaults: List<SiteDefault>?,
    engine: EngineStatus,
    limits: Limits,
    onChange: (SiteDefault) -> Unit,
    onRemove: (SiteDefault) -> Unit,
    onUpdate: () -> Unit,
    onLimits: (Limits) -> Unit,
    animations: Boolean,
    onAnimations: (Boolean) -> Unit,
    space: Space? = null,
    accounts: List<AccountStatus>? = null,
    onSignIn: (Site) -> Unit = {},
    onSignOut: (Site) -> Unit = {},
    onAsks: (Site, Boolean) -> Unit = { _, _ -> },
    onHelp: () -> Unit = {},
    onLower: suspend (Limits) -> Loss? = { null },
) {
    // The key of the default being edited, so a rotation keeps the sheet open.
    var editing by rememberSaveable { mutableStateOf<Pair<String, ShareAction>?>(null) }
    var leaving by rememberSaveable { mutableStateOf<Site?>(null) }
    // The lower limits the user chose, until it is clear that they delete nothing or the question is answered.
    var lower by rememberSaveable { mutableStateOf<Limits?>(null) }
    var loss by remember { mutableStateOf<Loss?>(null) }
    // Not saved: a question that comes back, as from the other tab, was not answered, also when there is nothing left to ask.
    var chosen by remember { mutableStateOf(false) }
    LaunchedEffect(lower) {
        loss = lower?.let { onLower(it) }
        if (loss == null) lower?.let { lower = null; if (chosen) onLimits(it) }
    }
    val choose = { new: Limits -> if (new.days < limits.days || new.megabytes < limits.megabytes) { chosen = true; lower = new } else onLimits(new) }
    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { Text(stringResource(R.string.tab_settings)) },
            actions = { IconButton(onHelp) { Icon(painterResource(R.drawable.ic_help), stringResource(R.string.help_title)) } },
        )
    }) { padding ->
        val state = rememberLazyListState()
        LazyColumn(rememberListSpring().modifier(state), state, padding) {
            if (defaults?.isEmpty() == true) item {
                Text(
                    stringResource(R.string.no_defaults),
                    moving().padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            defaults.orEmpty().groupBy { it.site }.forEach { (site, rows) ->
                item(key = site) { Header(site, moving()) }
                items(rows, key = { "${it.action} $site" }) { row ->
                    ListItem(
                        headlineContent = { Text(stringResource(if (row.action == ShareAction.SAVE) R.string.default_save else R.string.default_send)) },
                        supportingContent = { Text(choiceSummary(row.choice)) },
                        modifier = moving().clickable { editing = row.site to row.action },
                    )
                }
            }
            item(key = "recent") { Column(moving()) {
                Header(stringResource(R.string.recent_title))
                Limit(R.string.keep_for, Limits.DAYS, limits.days, ::period) { choose(limits.copy(days = it)) }
                Limit(R.string.space, Limits.MEGABYTES, limits.megabytes, ::space, space?.let { details(it) }) { choose(limits.copy(megabytes = it)) }
            } }
            if (accounts != null) item(key = "accounts") { Column(moving()) {
                Header(stringResource(R.string.accounts))
                accounts.forEach { account ->
                    val site = account.site
                    ListItem(
                        headlineContent = { Text(site.label) },
                        supportingContent = {
                            Text(when {
                                !account.signedIn -> stringResource(R.string.signed_out_how)
                                account.paused -> stringResource(R.string.account_paused, site.label)
                                else -> stringResource(R.string.signed_in)
                            })
                        },
                        trailingContent = if (account.signedIn) { { TextButton({ leaving = site }) { Text(stringResource(R.string.sign_out)) } } } else null,
                        modifier = if (account.signedIn && !account.paused) Modifier
                        else Modifier.clickable(onClickLabel = stringResource(if (account.signedIn) R.string.look_at_it else R.string.sign_in)) { onSignIn(site) },
                    )
                    if (account.signedIn) ListItem(
                        headlineContent = { Text(stringResource(R.string.ask_first)) },
                        trailingContent = { Switch(account.asks, onCheckedChange = null) },
                        modifier = Modifier.toggleable(account.asks, role = Role.Switch) { onAsks(site, it) },
                    )
                }
            } }
            item(key = "look") { Column(moving()) {
                Header(stringResource(R.string.appearance))
                ListItem(
                    headlineContent = { Text(stringResource(R.string.animations)) },
                    trailingContent = { Switch(animations, onCheckedChange = null) },
                    modifier = Modifier.toggleable(animations, role = Role.Switch, onValueChange = onAnimations),
                )
            } }
            item(key = "engine") { Column(moving()) {
                Header(stringResource(R.string.engine))
                ListItem(
                    headlineContent = { Text(stringResource(R.string.engine_version, engine.version ?: "…")) },
                    supportingContent = engine.message?.let { { Text(stringResource(it)) } },
                    trailingContent = {
                        TextButton(onClick = onUpdate, enabled = engine.newer && !engine.updating) {
                            Text(stringResource(if (engine.updating) R.string.updating else R.string.update_now))
                        }
                    },
                    modifier = Modifier.animateContentSize(spatial()),
                )
            } }
        }
    }
    leaving?.let { site ->
        AlertDialog(
            onDismissRequest = { leaving = null },
            title = { Text(stringResource(R.string.sign_out_title, site.label)) },
            text = { Text(stringResource(R.string.sign_out_text, site.label)) },
            confirmButton = { TextButton({ leaving = null; onSignOut(site) }) { Text(stringResource(R.string.sign_out)) } },
            dismissButton = { TextButton({ leaving = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    loss?.let { (files, bytes) ->
        AlertDialog(
            onDismissRequest = { lower = null },
            title = { Text(pluralStringResource(R.plurals.delete_sent_title, files, files)) },
            text = { Text(pluralStringResource(R.plurals.delete_sent_text, files, Formatter.formatShortFileSize(LocalContext.current, bytes))) },
            confirmButton = { TextButton({ lower?.let(onLimits); lower = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ lower = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    Sheet(defaults?.firstOrNull { it.site to it.action == editing }, onDismiss = { editing = null }) { row ->
        Editor(row, onDone = { onChange(row.copy(choice = it)); editing = null }, onRemove = { onRemove(row); editing = null })
    }
}

/** A row with the current value and maybe [details]; tapping it opens the choices. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Limit(@StringRes name: Int, options: List<Int>, selected: Int, label: @Composable (Int) -> String, details: String? = null, onSelect: (Int) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(stringResource(name)) },
        supportingContent = {
            Column {
                Text(label(selected))
                if (details != null) Text(details)
            }
        },
        modifier = Modifier.clickable { open = true },
    )
    Sheet(Unit.takeIf { open }, onDismiss = { open = false }) {
        Column(Modifier.selectableGroup().padding(bottom = 16.dp)) {
            Text(stringResource(name), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
            options.forEach {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = it == selected, role = Role.RadioButton) { onSelect(it); open = false }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = it == selected, onClick = null)
                    Text(label(it), Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun period(days: Int) = when (days) {
    1 -> stringResource(R.string.one_day)
    7 -> stringResource(R.string.one_week)
    14 -> stringResource(R.string.two_weeks)
    30 -> stringResource(R.string.one_month)
    NO_LIMIT -> stringResource(R.string.no_limit)
    else -> stringResource(R.string.days, days)
}

@Composable
private fun space(megabytes: Int) = when {
    megabytes == NO_LIMIT -> stringResource(R.string.no_limit)
    megabytes < 1000 -> stringResource(R.string.size_mb, megabytes)
    else -> stringResource(R.string.size_gb, megabytes / 1000)
}

@Composable
private fun details(space: Space): String {
    val context = LocalContext.current
    return stringResource(R.string.space_taken, Formatter.formatShortFileSize(context, space.taken), Formatter.formatShortFileSize(context, space.free))
}

@Composable
private fun Header(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

/** The body of the edit sheet, with the choices the share sheet offers. */
@Composable
private fun Editor(row: SiteDefault, onDone: (Choice) -> Unit, onRemove: () -> Unit) {
    var choice by rememberSaveable(saver = ChoiceSaver) { mutableStateOf(row.choice) }
    val current = choice ?: row.choice
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(row.site, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleMedium)
        ChoiceRows(Options.offer(row.site), current) { choice = it }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.remove)) }
            Button(onClick = { onDone(current) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.done)) }
        }
    }
}

@Composable
private fun ScreenPreview(defaults: List<SiteDefault>, engine: EngineStatus) =
    FerryTheme { SettingsScreen(defaults, engine, Limits(), {}, {}, {}, {}, true, {}, Space(1_200_000_000, 14_000_000_000)) }

private val previewDefaults = listOf(
    SiteDefault("reddit.com", ShareAction.SAVE, Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)),
    SiteDefault("reddit.com", ShareAction.SEND, Choice(MediaType.VIDEO, Quality.Best, Format.MP4)),
    SiteDefault("open.spotify.com", ShareAction.SAVE, Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3)),
)

@Preview(widthDp = 360, heightDp = 640) @Composable private fun DefaultsPreview() =
    ScreenPreview(previewDefaults, EngineStatus("2026.12.12", message = R.string.update_current))

@Preview(widthDp = 360, heightDp = 800) @Composable private fun PausedPreview() =
    FerryTheme { SettingsScreen(emptyList(), EngineStatus(), Limits(), {}, {}, {}, {}, true, {}, null, listOf(AccountStatus(Site.INSTAGRAM, signedIn = true, paused = true), AccountStatus(Site.X, signedIn = false))) }

@Preview(widthDp = 360, heightDp = 400) @Composable private fun EmptyPreview() = ScreenPreview(emptyList(), EngineStatus())

@Preview(widthDp = 360, heightDp = 400) @Composable private fun NewerPreview() =
    ScreenPreview(emptyList(), EngineStatus("2025.11.12", newer = true))

@Preview(widthDp = 360, heightDp = 400) @Composable private fun UpdatingPreview() =
    ScreenPreview(emptyList(), EngineStatus("2025.11.12", updating = true))

@Preview(widthDp = 360) @Composable private fun EditorPreview() = FerryTheme { Editor(previewDefaults[0], {}, {}) }
