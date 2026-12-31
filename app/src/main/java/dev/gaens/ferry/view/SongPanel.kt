package dev.gaens.ferry.view

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Pictures
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.ui.Appear
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/** The song in the panel, which goes on while the phone is turned. */
class SongModel(private val app: Application) : AndroidViewModel(app) {
    val player = Player(app)
    /** Null while there is no panel. */
    var song by mutableStateOf<Download?>(null)
        private set
    private var watch: Job? = null

    /** Plays the [download], or pauses it and lets it go on if it is the one in the panel. */
    fun tap(download: Download) {
        if (download.key == song?.key && !player.failed) return player.toggle()
        song = download
        player.open(download.uri(app), false)
        watch?.cancel()
        watch = viewModelScope.launch {
            RecentDownloads.of(app).all.flowOn(Dispatchers.Default).collect { files ->
                // One that was sent has another key once it is saved.
                song = files.find { it.key == song?.key } ?: files.find { it.item == song?.item && it.choice == song?.choice } ?: return@collect close()
            }
        }
    }

    fun close() {
        watch?.cancel()
        player.close()
        song = null
    }

    override fun onCleared() = player.close()
}

/** What the [player] plays of the [song], above the bottom bar; nothing without one. */
@Composable
fun SongPanel(song: Download?, player: Player, onElsewhere: (Download) -> Unit, onClose: () -> Unit) {
    // Still there while it folds up.
    var shown by remember { mutableStateOf(song) }
    if (song != null) shown = song
    Appear(song != null) {
        val it = shown ?: return@Appear
        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(top = 8.dp)) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Pictures(listOf(it.thumbnail), false)
                    Text(it.title, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!player.failed) PlayButton(player)
                    IconButton({ onElsewhere(it) }) { Icon(painterResource(R.drawable.ic_open), stringResource(R.string.open_elsewhere)) }
                    IconButton(onClose) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close)) }
                }
                if (player.failed) Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.cannot_play), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                } else SeekBar(player, Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}
