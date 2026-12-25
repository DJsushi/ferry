package dev.gaens.ferry.share

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.gaens.ferry.R
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.Fetches
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.ui.theme.FerryTheme
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

enum class ShareAction { SAVE, SEND }

/**
 * Share target behind the "Ferry Save" and "Ferry Send" aliases. The alias the user picked
 * fixes the action; the activity floats over the sharing app and shows the sheet.
 */
class ShareActivity : ComponentActivity() {
    private val model: ShareViewModel by viewModels {
        viewModelFactory {
            initializer { ShareViewModel(SiteDefaults.of(applicationContext), { Fetches.send(applicationContext, it) }) { Resolver.resolve(applicationContext, it) } }
        }
    }

    /** Asked for on "Download"; the sheet is already closed, so any answer ends the activity. */
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val waiting = model.pendingSave
        when {
            waiting == null -> finish()
            granted -> { Fetches.start(this, waiting); finish() }
            else -> close(R.string.storage_needed)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = if (intent.component?.className?.endsWith(".ShareSend") == true) ShareAction.SEND else ShareAction.SAVE
        val link = SharedLink.parse(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        Log.i(TAG, "action=$action link=$link")
        when (link?.kind) {
            null -> return close(R.string.no_link_found)
            SharedLink.Kind.SpotifyCollection -> return close(R.string.collections_not_supported)
            else -> model.start(link, action)
        }
        lifecycleScope.launch {
            // Only while visible: Android ignores a share menu opened from the background.
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.end.filterNotNull().collect {
                    model.end.value = null // once only, though a new activity after a rotation collects again
                    end(it)
                }
            }
        }
        setContent {
            val state by model.state.collectAsState()
            FerryTheme {
                if (state != SheetState.Closed) ShareSheet(
                    action = action,
                    state = state,
                    onConfirm = { choice, remember ->
                        Log.i(TAG, "confirm $choice remember=$remember")
                        (state as? SheetState.Ready)?.let { model.confirm(it.item, choice, remember) }
                    },
                    onDismiss = ::finish,
                )
            }
        }
    }

    private fun save(request: FetchRequest) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !has(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            model.pendingSave = request
            return permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        Fetches.start(this, request)
        // Asked once: after a "no" Android wants a rationale first, and Ferry leaves it at that.
        val ask = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !has(Manifest.permission.POST_NOTIFICATIONS) &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (ask) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else finish()
    }

    private fun has(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun end(end: ShareEnd) = when (end) {
        is ShareEnd.Message -> close(end.res)
        is ShareEnd.Save -> save(end.request)
        is ShareEnd.Send -> {
            val uri = FileProvider.getUriForFile(this, "$packageName.sent", end.file)
            val send = Intent(Intent.ACTION_SEND).setType(end.mimeType).putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            startActivity(Intent.createChooser(send, null))
            finish()
        }
        ShareEnd.Close -> finish()
    }

    private fun close(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    private companion object {
        const val TAG = "FerryShare"
    }
}
