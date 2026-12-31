package dev.gaens.ferry

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.lifecycleScope
import dev.gaens.ferry.account.SignInActivity
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.delivery.commonMimeType
import dev.gaens.ferry.delivery.viewFile
import dev.gaens.ferry.fetch.Fetches
import dev.gaens.ferry.help.FirstStart
import dev.gaens.ferry.help.HelpActivity
import dev.gaens.ferry.paste.PasteActivity
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.KeepWorker
import dev.gaens.ferry.recent.Limits
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.recent.RecentScreen
import dev.gaens.ferry.running.Running
import dev.gaens.ferry.settings.SettingsScreen
import dev.gaens.ferry.settings.SettingsViewModel
import dev.gaens.ferry.share.ShareActivity
import dev.gaens.ferry.ui.Motion
import dev.gaens.ferry.ui.fadeThrough
import dev.gaens.ferry.ui.setContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch

/** Ferry from the launcher: the recent downloads and the settings. */
class MainActivity : ComponentActivity() {
    private val model: SettingsViewModel by viewModels()
    private val motion by lazy { Motion(this) }
    private val recent by lazy { RecentDownloads.of(this) }
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save(model.toSave) else Toast.makeText(this, R.string.storage_needed, Toast.LENGTH_LONG).show()
    }
    /** The job of the share whose page a notification asked for, until it was answered. */
    internal var asked by mutableStateOf<Int?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (helpFirst(intent)) return
        // The same intent comes again when the screen is turned or Ferry is opened from the recent apps.
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) asked = job(intent)
        enableEdgeToEdge()
        setContent(motion) {
            val downloads by remember { recent.entriesWith(Running.shares) }.collectAsState(null)
            val grouped by recent.grouped.collectAsState(null)
            val limits by recent.limits.collectAsState(Limits())
            val hint by recent.hint.collectAsState(false)
            val defaults by model.defaults.collectAsState(null)
            val engine by model.engine.collectAsState()
            Tabs(
                recent = { taps ->
                    LifecycleStartEffect(Unit) {
                        Fetches.listOnScreen = true
                        onStopOrDispose { Fetches.listOnScreen = false }
                    }
                    RecentScreen(
                        downloads?.first.takeIf { grouped != null }, grouped ?: true,
                        onGrouped = { lifecycleScope.launch { recent.setGrouped(it) } },
                        onOpen = ::open,
                        onSend = ::send,
                        onRemove = { files, undone -> lifecycleScope.launch { recent.remove(files, undone) } },
                        onSave = ::save,
                        onPaste = { startActivity(Intent(this, PasteActivity::class.java)) },
                        onAgain = { link, action -> startActivity(ShareActivity.share(this, link, action)) },
                        asked = asked, onAsked = { asked = null },
                        running = downloads?.second.orEmpty(), onCancel = { Fetches.cancel(this, it.id) }, onCancelItem = { share, item -> Running.cancel(share.id, item) },
                        onRetry = ::retry,
                        onSignIn = { startActivity(ShareActivity.ask(this, it.shared!!, it.action)) },
                        onCancelRetry = { lifecycleScope.launch { Fetches.cancelRetry(this@MainActivity, it) } },
                        hint = hint, onHeld = { lifecycleScope.launch { recent.held(it) } }, taps = taps,
                    )
                },
                settings = {
                    LaunchedEffect(Unit) { model.checkEngine() }
                    // Also after coming back from the sign-in page.
                    LifecycleStartEffect(Unit) { model.checkAccount(); onStopOrDispose {} }
                    val space by recent.space.collectAsState(null)
                    val accounts by model.accountStatus.collectAsState()
                    SettingsScreen(
                        defaults, engine, limits, model::change, model::remove, model::updateEngine,
                        onLimits = { lifecycleScope.launch { recent.setLimits(it) } },
                        animations = motion.enabled, onAnimations = { motion.enabled = it }, space = space,
                        accounts = accounts, onSignIn = { SignInActivity.open(this, it) }, onSignOut = model::signOut, onAsks = model::setAsks,
                        onHelp = { HelpActivity.open(this, motion) }, onLower = { recent.loss(it) },
                    )
                },
                asked = asked,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!helpFirst(intent)) asked = job(intent)
    }

    /** Goes to the help in place of the list, unless a notification asked for a share. */
    private fun helpFirst(intent: Intent): Boolean {
        val first = FirstStart(this).due && job(intent) == null
        if (first) {
            HelpActivity.openFirst(this)
            finish()
        }
        return first
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { recent.clean() } // a saved file may have been deleted in the gallery
        lifecycleScope.launch { Fetches.endLostRetries(this@MainActivity) }
    }

    /** Tries these failed or missing [downloads] of one share again, after the question about the account where that is needed. */
    private fun retry(downloads: List<Download>) {
        lifecycleScope.launch {
            // One link, unless a cancelled send brought files of several together.
            for ((link, files) in downloads.groupBy { it.shared!! }) {
                val keys = files.map { it.key }
                if (Fetches.needsAccount(this@MainActivity, files)) startActivity(ShareActivity.retry(this@MainActivity, link, keys))
                else Fetches.retry(this@MainActivity, keys)
            }
        }
    }

    private fun open(download: Download) = try {
        startActivity(viewFile(download.uri(this), download.mimeType))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app_opens, Toast.LENGTH_SHORT).show()
    }

    /** Before Android 10 only after Android's question, whose answer finds the files in [SettingsViewModel.toSave]. */
    private fun save(downloads: List<Download>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            model.toSave = downloads
            permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else lifecycleScope.launch { KeepWorker.start(applicationContext, downloads) }
    }

    private fun send(downloads: List<Download>) {
        lifecycleScope.launch {
            val now = System.currentTimeMillis()
            // The first counts as used last, so that the list keeps their order.
            val files = downloads.mapIndexedNotNull { i, it -> recent.reuse(it.item, it.choice, it.action, null, now - i) }.distinct()
            val gone = downloads.size - files.size
            if (gone > 0) { // since the list was read
                recent.clean()
                Toast.makeText(this@MainActivity, resources.getQuantityString(R.plurals.files_gone, gone, gone), Toast.LENGTH_LONG).show()
            }
            if (files.isNotEmpty()) {
                startActivity(SentFiles.shareMenu(this@MainActivity, files.map { it.uri(this@MainActivity) }, commonMimeType(files.map { it.mimeType })))
            }
        }
    }

    companion object {
        private const val JOB = "job"

        /** Like the launcher's, or Android would open a second list from there. With [job] it asks for the page of that job's share, in a Ferry that is already open too. */
        fun intent(context: Context, job: Int? = null): Intent = Intent.makeMainActivity(ComponentName(context, MainActivity::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).apply { if (job != null) putExtra(JOB, job) }

        fun job(intent: Intent): Int? = if (intent.hasExtra(JOB)) intent.getIntExtra(JOB, 0) else null
    }
}

/** Shows [recent] when a share is [asked] for there. Each tab comes back as it was left. A tap on "Recent" while it is open goes to [recent] as one of its taps. */
@Composable
fun Tabs(recent: @Composable (taps: Flow<Unit>) -> Unit, settings: @Composable () -> Unit, asked: Int? = null) {
    var inSettings by rememberSaveable { mutableStateOf(false) }
    val taps = remember { MutableSharedFlow<Unit>(extraBufferCapacity = 1) }
    val kept = rememberSaveableStateHolder()
    LaunchedEffect(asked) { if (asked != null) inSettings = false }
    Scaffold(
        contentWindowInsets = WindowInsets(0), // each screen has its own top bar
        bottomBar = {
            NavigationBar {
                NavigationBarItem(!inSettings, { if (inSettings) inSettings = false else taps.tryEmit(Unit) }, { Icon(painterResource(R.drawable.ic_recent), null) }, label = { Text(stringResource(R.string.tab_recent)) })
                NavigationBarItem(inSettings, { inSettings = true }, { Icon(painterResource(R.drawable.ic_settings), null) }, label = { Text(stringResource(R.string.tab_settings)) })
            }
        },
    ) { padding ->
        AnimatedContent(inSettings, Modifier.padding(padding).consumeWindowInsets(padding), { fadeThrough() }, label = "tab") {
            kept.SaveableStateProvider(it) { if (it) settings() else recent(taps) }
        }
    }
}
