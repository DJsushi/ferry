package dev.gaens.ferry.recent

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SupportedApp
import dev.gaens.ferry.share.typeLabel
import dev.gaens.ferry.ui.effects
import dev.gaens.ferry.ui.fastEffects
import dev.gaens.ferry.ui.spatial

/** One chip with a menu for each kind of [chips]. Behind each choice stands how many files it [counts]. */
@Composable
internal fun Chips(chips: List<Chip>, chosen: Set<Chip>, counts: Map<Chip, Int>, enabled: Boolean, onChoose: (Set<Chip>) -> Unit) = Row(
    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    for ((kind, choices) in chips.menus()) key(kind) { MenuChip(kind, choices, chosen, counts, enabled, onChoose) }
    AnimatedVisibility(chosen.isNotEmpty(), enter = fadeIn(effects()), exit = fadeOut(fastEffects())) {
        TextButton({ onChoose(emptySet()) }, enabled = enabled, contentPadding = PaddingValues(horizontal = 12.dp)) { // no higher than the chips, also with large text
            Text(stringResource(R.string.clear_all))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuChip(kind: Kind, choices: List<Chip>, chosen: Set<Chip>, counts: Map<Chip, Int>, enabled: Boolean, onChoose: (Set<Chip>) -> Unit) = Box {
    /** The choices when the menu opened, while it is open. */
    var held by remember { mutableStateOf<List<Chip>?>(null) }
    val open = held != null
    val shown = choices.after(held)
    val names = shown.filter { it in chosen }.map { label(it) }
    val name = stringResource(when (kind) { Kind.SITE -> R.string.chip_app; Kind.TYPE -> R.string.choice_type; Kind.ACTION -> R.string.chip_action; Kind.FILE -> R.string.chip_state })
    val state = if (names.isEmpty()) null else stringResource(R.string.chosen, names.joinToString())
    val turned by animateFloatAsState(if (open) 180f else 0f, effects(), label = "arrow")
    val focus = LocalFocusManager.current
    FilterChip(
        names.isNotEmpty(), { focus.clearFocus(); held = choices }, // the keyboard would take the room of the menu
        { Text(said(names) ?: name, Modifier.animateContentSize(spatial()).widthIn(max = 200.dp), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        Modifier.semantics { role = Role.DropdownList; contentDescription = name; if (state != null) stateDescription = state }, enabled,
        trailingIcon = { Icon(painterResource(R.drawable.ic_drop_down), null, Modifier.size(FilterChipDefaults.IconSize).rotate(turned)) },
    )
    // Where the keyboard still takes the room, Android 9 places the menu over its chip and moves it with the first tick.
    val keyboard = WindowInsets.imeAnimationTarget.getBottom(LocalDensity.current) > 0
    DropdownMenu(open && !keyboard, { held = null }, shape = MaterialTheme.shapes.large) {
        for (chip in shown) key(chip) { Choice(chip, chip in chosen, counts[chip] ?: 0) { onChoose(if (chip in chosen) chosen - chip else chosen + chip) } }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        // Also there without a choice, or a menu that fills the screen would grow with the first one and move all others.
        DropdownMenuItem(
            { Text(stringResource(R.string.clear)) }, { onChoose(chosen.filterTo(HashSet()) { it.kind != kind }) }, enabled = names.isNotEmpty(),
            colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun Choice(chip: Chip, on: Boolean, count: Int, onClick: () -> Unit) {
    val name = label(chip)
    val files = pluralStringResource(R.plurals.files, count, count)
    val pale = Modifier.alpha(if (count == 0) 0.5f else 1f)
    DropdownMenuItem(
        { Text(name, pale, maxLines = 1, overflow = TextOverflow.Ellipsis) }, onClick,
        Modifier.semantics { role = Role.Checkbox; toggleableState = ToggleableState(on); contentDescription = "$name, $files" },
        leadingIcon = {
            Row(Modifier.clearAndSetSemantics {}, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Checkbox(on, onCheckedChange = null)
                if (chip.kind == Kind.TYPE) Icon(painterResource(MediaType.valueOf(chip.value).icon), null, pale.testTag("icon"))
                if (chip.kind == Kind.SITE) SupportedApp.entries.find { it.label == chip.value }.let {
                    if (it != null) Logo(it, count == 0, Modifier, MenuDefaults.containerColor) else Spacer(Modifier.size(21.dp))
                }
            }
        },
        trailingIcon = { Text("$count", pale.widthIn(min = 24.dp).clearAndSetSemantics {}, textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium) },
    )
}

/** The icon of a type. */
@get:DrawableRes
internal val MediaType.icon get() = when (this) { MediaType.VIDEO -> R.drawable.ic_video; MediaType.AUDIO -> R.drawable.ic_audio; MediaType.PHOTO -> R.drawable.ic_photo }

@Composable
private fun label(chip: Chip) = when (chip.kind) {
    Kind.TYPE -> typeLabel(MediaType.valueOf(chip.value))
    Kind.ACTION -> stringResource(if (chip.value == ShareAction.SAVE.name) R.string.saved else R.string.filter_sent)
    Kind.FILE -> stringResource(when (chip) { MISSING -> R.string.file_missing; CLEANED -> R.string.cleaned_up; else -> R.string.filter_failed })
    Kind.SITE -> chip.value
}
