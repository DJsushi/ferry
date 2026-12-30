package dev.gaens.ferry.share

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.SignInActivity
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.Fetches
import dev.gaens.ferry.fetch.Notifications
import dev.gaens.ferry.fetch.Quiet
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.resolve.SignedInPage
import dev.gaens.ferry.resolve.StreamSizes
import dev.gaens.ferry.ui.Motion
import dev.gaens.ferry.ui.setContent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

enum class ShareAction { SAVE, SEND }

/**
 * Share target behind the "Ferry Save" and "Ferry Send" aliases. The alias the user picked
 * fixes the action; the activity floats over the sharing app and shows the sheet.
 */
class ShareActivity : ComponentActivity() {
    private val model: ShareViewModel by viewModels {
        viewModelFactory {
            initializer {
                ShareViewModel(
                    SiteDefaults.of(applicationContext), { id, request -> Fetches.send(applicationContext, id, request) },
                    // The addresses of a post read with the account go to no other browser.
                    { if (it.account) StreamSizes.ask(it.info, SignedInPage.agent(applicationContext)) else StreamSizes.ask(it.info) },
                    { RecentDownloads.of(applicationContext).choices(it) }, RecentDownloads.of(applicationContext)::done, RecentDownloads.of(applicationContext)::hopeless, ReadLinks.of(applicationContext), Resolver::canonical,
                    Accounts.of(applicationContext), { Resolver.withAccount(applicationContext, it) },
                    resolver = Resolver.of(applicationContext),
                )
            }
        }
    }

    private var action = ShareAction.SAVE
    /** The failed or missing downloads to try again. Only Ferry itself can start this activity by its own name, other apps start an alias. */
    private val retry get() = if (intent.component?.className == ShareActivity::class.java.name) intent.getStringArrayListExtra(RETRY) else null
    /**
     * Tells the end of a share whose sheet the user left, for as long as Android keeps the sheet; the
     * job itself tells it too. This one covers an end before the job, or just as the user leaves.
     */
    private var background: Job? = null

    /** Whether the sheet is on the screen; it still is while it slides away. */
    private val sheet = MutableStateFlow(false)
    private var leaving by mutableStateOf(false)

    /** After "Download" the sheet is already closed, so any answer ends the activity; a send goes on. */
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val waiting = model.pendingSave
        when {
            waiting == null -> if (action == ShareAction.SAVE) slideAway()
            granted -> { Fetches.start(this, model.id, waiting); slideAway() }
            else -> close(R.string.storage_needed)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        action = if (intent.component?.className?.endsWith(".ShareSend") == true) ShareAction.SEND else ShareAction.SAVE
        val link = SharedLink.parse(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        Log.i(TAG, "action=$action link=$link")
        when {
            link == null -> return close(R.string.no_link_found)
            !link.supported -> return close(R.string.link_not_supported)
            link.kind == SharedLink.Kind.SpotifyPodcast -> return close(R.string.podcasts_not_supported)
            else -> model.start(link, action, ask = intent.getBooleanExtra(ASK, false), retry = retry != null)
        }
        lifecycleScope.launch {
            // Only in front: Android ignores a share menu opened from the background, and the
            // permission dialog should be answered before one covers it.
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                model.end.filterNotNull().collect {
                    model.end.value = null // once only, though a new activity after a rotation collects again
                    if (!leaving) end(it)
                }
            }
        }
        if (action == ShareAction.SEND) lifecycleScope.launch {
            // The user may leave while it runs, and then only a notification leads back to the file.
            model.state.first { it is SheetState.Fetching }
            askForNotifications()
        }
        setContent(Motion(this)) {
            val state by model.state.collectAsState()
            ShareSheet(
                action = action,
                state = if (leaving) SheetState.Closed else state,
                onScreen = { sheet.value = it },
                onSignIn = { (model.state.value as? SheetState.Login)?.let { SignInActivity.open(this, it.site) } },
                onTry = model::useAccount,
                onConfirm = { picked, choice, remember ->
                    if (model.state.value !is SheetState.Ready) return@ShareSheet // a second tap while the sheet slides away
                    Log.i(TAG, "confirm ${picked.size} $choice remember=$remember")
                    model.confirm(picked, choice, remember)
                },
                onCancel = {
                    Fetches.cancel(this, model.id)
                    slideAway()
                },
                onDismiss = {
                    // Already sliding away after "Download", which must still get to start.
                    if (model.state.value == SheetState.Closed) return@ShareSheet
                    // At once: Android may stop a finished activity only seconds later.
                    Fetches.onScreen -= model.id
                    if (model.state.value is SheetState.Fetching) {
                        val message = when {
                            !NotificationManagerCompat.from(this).areNotificationsEnabled() -> R.string.goes_on_list
                            Quiet.now(this).holdsBack -> R.string.goes_on_quiet
                            else -> R.string.goes_on_notice
                        }
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                    }
                    model.close()?.let { Fetches.start(this, model.id, it) }
                    slideAway()
                },
            )
        }
    }

    override fun onStart() {
        super.onStart()
        background?.cancel()
        model.returned()
        if (action == ShareAction.SEND) Fetches.onScreen += model.id
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        Fetches.onScreen -= model.id
        if (isFinishing) return
        model.leave()?.let {
            Fetches.start(this, model.id, it)
            return finish()
        }
        background = lifecycleScope.launch {
            val end = model.end.filterNotNull().first { it !is ShareEnd.Save }
            val notifications = Notifications(this@ShareActivity, model.id, model.url)
            when (end) {
                is ShareEnd.Send -> notifications.showResult(notifications.readyToSend(
                    end.title, end.uris, end.mimeType, end.failed, end.reasons, notifications.picture(end.thumbnail), end.missing,
                ))
                is ShareEnd.Message -> notifications.showResult(notifications.failed(
                    model.title, notifications.reason(end.res), notifications.picture(model.thumbnail),
                    tap = if (model.state.value is SheetState.Fetching) notifications.list() else null, // without a download there is nothing in the list
                ))
                ShareEnd.Retry -> retry()
                else -> {}
            }
            finish()
        }
    }

    private fun save(request: FetchRequest) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !has(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            model.pendingSave = request
            return permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
        Fetches.start(this, model.id, request)
        if (!askForNotifications()) slideAway()
    }

    /** False when there is nothing to ask. Asked once: after a "no" Android wants a rationale first, and Ferry leaves it at that. */
    private fun askForNotifications(): Boolean {
        val ask = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !has(Manifest.permission.POST_NOTIFICATIONS) &&
            !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        if (ask) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        return ask
    }

    private fun has(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun end(end: ShareEnd) = when (end) {
        is ShareEnd.Message -> close(end.res, Site.of(model.url)?.label.orEmpty())
        is ShareEnd.Save -> save(end.request)
        is ShareEnd.Send -> {
            if (end.failed > 0) Toast.makeText(this, getString(R.string.some_failed, end.failed, end.uris.size + end.failed), Toast.LENGTH_LONG).show()
            startActivity(SentFiles.shareMenu(this, end.uris, end.mimeType))
            slideAway()
        }
        ShareEnd.Retry -> {
            retry()
            slideAway()
        }
        ShareEnd.Close -> slideAway()
    }

    private fun retry() {
        lifecycleScope.launch { Fetches.retry(this@ShareActivity, retry.orEmpty(), page = true) }
    }

    /** Ends the activity once the sheet is gone. */
    private fun slideAway() {
        leaving = true
        lifecycleScope.launch {
            // Animations stand still in a window that is not visible.
            withTimeoutOrNull(1000) { sheet.first { !it } }
            finish()
        }
    }

    /** Some messages name the [site]. */
    private fun close(message: Int, site: String = "") {
        Toast.makeText(this, getString(message, site), Toast.LENGTH_SHORT).show()
        slideAway()
    }

    companion object {
        private const val TAG = "FerryShare"
        private const val ASK = "ask"
        private const val RETRY = "retry"

        /** Hands [link] to "Ferry Save" or "Ferry Send" as if another app had shared it. */
        fun share(context: Context, link: String, action: ShareAction): Intent = Intent(Intent.ACTION_SEND).setType("text/plain")
            .setComponent(ComponentName(context, "dev.gaens.ferry.${if (action == ShareAction.SAVE) "ShareSave" else "ShareSend"}"))
            .putExtra(Intent.EXTRA_TEXT, link)

        /** Shares [link] once more, but begins with the question about the account. Any app can send this, so it must never answer it. */
        fun ask(context: Context, link: String, action: ShareAction): Intent = share(context, link, action).putExtra(ASK, true)

        /** Asks about the account and then tries the failed or missing downloads with these [keys] again, all from [link]. */
        fun retry(context: Context, link: String, keys: List<String>): Intent =
            Intent(context, ShareActivity::class.java).putExtra(Intent.EXTRA_TEXT, link).putStringArrayListExtra(RETRY, ArrayList(keys))
    }
}
