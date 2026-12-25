package dev.gaens.ferry.share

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
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.FetchTarget
import dev.gaens.ferry.fetch.FetchWorker
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.R
import dev.gaens.ferry.ui.theme.FerryTheme

enum class ShareAction { SAVE, SEND }

/**
 * Share target behind the "Ferry Save" and "Ferry Send" aliases. The alias the user picked
 * fixes the action; the activity floats over the sharing app and shows the sheet.
 */
class ShareActivity : ComponentActivity() {
    private val model: ShareViewModel by viewModels {
        viewModelFactory { initializer { ShareViewModel { Resolver.resolve(applicationContext, it) } } }
    }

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
                        Log.i(TAG, "confirm $choice remember=$remember")
                        val item = (state as SheetState.Ready).item
                        val request = FetchRequest(action, choice, FetchTarget.of(item))
                        WorkManager.getInstance(this).enqueue(OneTimeWorkRequestBuilder<FetchWorker>().setInputData(request.toData()).build())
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
