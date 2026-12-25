package dev.gaens.ferry.share

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gaens.ferry.R
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.ShareFailure
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Resolves the shared link once, surviving rotation. */
class ShareViewModel(private val resolver: LinkResolver) : ViewModel() {
    val state = MutableStateFlow<SheetState>(SheetState.Loading)
    /** The message to show before closing, when the link cannot go on. */
    val failure = MutableStateFlow<Int?>(null)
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
            } catch (e: ShareFailure) {
                failure.value = e.messageRes
            } catch (e: Exception) {
                Log.w("FerryShare", "resolve failed", e)
                failure.value = R.string.link_unreadable // shortcut: one message; the error kinds (EngineError) reach the user with the fetch errors in task 6.2
            }
        }
    }
}
