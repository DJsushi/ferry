package dev.gaens.ferry.view

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import kotlinx.coroutines.delay

/** Leads to any point of what the [player] plays, between the time played and the length. */
@Composable
fun SeekBar(player: Player, modifier: Modifier = Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    /** Where the finger is, while there is one. */
    var finger by remember { mutableStateOf<Int?>(null) }
    var played by remember { mutableIntStateOf(player.position) }
    LaunchedEffect(player.playing, player.over, player.length) {
        do {
            played = player.position
            delay(100)
        } while (player.playing)
    }
    val shown = finger ?: played
    val (at, length) = time(shown) to time(player.length)
    val said = stringResource(R.string.time_of, at, length)
    val name = stringResource(R.string.position)
    Time(at)
    Slider(
        shown.toFloat(), { finger = it.toInt(); player.drag(it.toInt()) },
        Modifier.weight(1f).padding(horizontal = 12.dp).semantics { contentDescription = name; stateDescription = said },
        enabled = player.length > 0, valueRange = 0f..maxOf(1, player.length).toFloat(),
        onValueChangeFinished = {
            finger?.let { played = it; player.jumpTo(it) }
            finger = null
        },
    )
    Time(length)
}

/** The bar says it to a screen reader. Its digits are equally wide, so that the bar stays where it is. */
@Composable
private fun Time(text: String) = Text(text, Modifier.clearAndSetSemantics {}, maxLines = 1, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"))

/** "3:07", or "1:02:07" from an hour on. */
internal fun time(ms: Int): String {
    val seconds = ms / 1000
    val rest = "%02d".format(seconds % 60)
    return if (seconds < 3600) "${seconds / 60}:$rest" else "${seconds / 3600}:${"%02d".format(seconds / 60 % 60)}:$rest"
}
