package dev.gaens.ferry.share

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.FetchState
import dev.gaens.ferry.fetch.FetchTarget
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

/** How a share ends in the activity: the sheet closes and this happens. */
sealed interface ShareEnd {
    data class Message(val res: Int) : ShareEnd
    /** Hand the file to the Android share menu. */
    data class Send(val file: File, val mimeType: String) : ShareEnd
    data object Close : ShareEnd
}

/**
 * One share: resolves its link once and runs a send, surviving rotation. When the activity goes
 * for good, a running send goes with it.
 */
class ShareViewModel(
    private val send: (FetchRequest) -> Flow<FetchState> = { emptyFlow() },
    private val resolver: LinkResolver,
) : ViewModel() {
    val state = MutableStateFlow<SheetState>(SheetState.Loading)
    val end = MutableStateFlow<ShareEnd?>(null)
    /** A confirmed save that waits for the storage permission (Android 9 and older). */
    var pendingSave: FetchRequest? = null
    private var started = false

    fun start(link: SharedLink) {
        if (started) return
        started = true
        viewModelScope.launch {
            try {
                val item = resolver.resolve(link).single() // v1: one item per share
                state.value = SheetState.Ready(item, Options.offer(item.info))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("FerryShare", "resolve failed", e)
                end.value = ShareEnd.Message((e as? ShareFailure)?.messageRes ?: R.string.link_unreadable)
            }
        }
    }

    fun send(item: MediaItem, choice: Choice) {
        state.value = SheetState.Fetching(item, null)
        viewModelScope.launch {
            send(FetchRequest(ShareAction.SEND, choice, FetchTarget.of(item))).collect {
                when (it) {
                    is FetchState.Running -> state.value = SheetState.Fetching(item, it.percent)
                    is FetchState.Done -> end.value = ShareEnd.Send(it.file, it.mimeType)
                    is FetchState.Failed -> end.value = ShareEnd.Message(it.messageRes)
                    FetchState.Cancelled -> end.value = ShareEnd.Close
                }
            }
        }
    }
}
