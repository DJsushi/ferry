package dev.gaens.ferry

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

enum class ShareAction { SAVE, SEND }

/**
 * Share target behind the "Ferry Save" and "Ferry Send" aliases. The alias the user picked
 * fixes the action; the activity floats over the sharing app and shows the sheet.
 */
class ShareActivity : ComponentActivity() {
    private val model: ShareViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = if (intent.component?.className?.endsWith(".ShareSend") == true) ShareAction.SEND else ShareAction.SAVE
        val link = SharedLink.parse(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        Log.i(TAG, "action=$action link=$link")
        when (link?.kind) {
            null -> return close(R.string.no_link_found)
            SharedLink.Kind.SpotifyCollection -> return close(R.string.collections_not_supported)
            else -> model.start(link)
        }
        setContent {
            val state by model.state.collectAsState()
            val failure by model.failure.collectAsState()
            LaunchedEffect(failure) { failure?.let(::close) }
            FerryTheme {
                ShareSheet(
                    action = action,
                    state = state,
                    onConfirm = { choice, remember ->
                        // shortcut: only logs; the fetch job (task 6.2) and site defaults (8.x) start here
                        Log.i(TAG, "confirm $choice remember=$remember")
                        finish()
                    },
                    onDismiss = ::finish,
                )
            }
        }
    }

    private fun close(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    private companion object {
        const val TAG = "FerryShare"
    }
}

/** Resolves the shared link once, surviving rotation. */
class ShareViewModel(app: Application) : AndroidViewModel(app) {
    val state = MutableStateFlow<SheetState>(SheetState.Loading)
    /** The message to show before closing, when the link cannot go on. */
    val failure = MutableStateFlow<Int?>(null)
    private var started = false

    fun start(link: SharedLink) {
        if (started) return
        started = true
        viewModelScope.launch {
            try {
                val item = Resolver.resolve(getApplication(), link).single() // v1: one item per share
                state.value = SheetState.Ready(item, Options.offer(item.info))
            } catch (e: CancellationException) {
                throw e
            } catch (e: ShareFailure) {
                failure.value = e.messageRes
            } catch (e: Exception) {
                Log.w("FerryShare", "resolve failed", e)
                failure.value = R.string.link_unreadable // shortcut: one message until error kinds (task 6.5)
            }
        }
    }
}
