package dev.gaens.ferry.account

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.gaens.ferry.R
import dev.gaens.ferry.ui.Motion
import dev.gaens.ferry.ui.setContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The site's own login page. Ferry sees nothing of what is typed there; it only looks whether a login came out of it, and
 * then closes the page. For a paused account it shows the site, until the user closes it.
 */
class SignInActivity : ComponentActivity() {
    private val accounts by lazy { Accounts.of(this) }
    private var web: WebView? = null
    private var host by mutableStateOf("")
    private var loading = true

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val site = Site.entries.find { it.name == intent.action } ?: return finish()
        val paused = accounts.paused(site)
        val web = page(onShown = { if (paused) accounts.resume(site) })
        this.web = web
        onBackPressedDispatcher.addCallback(this) { if (web.canGoBack()) web.goBack() else finish() }
        setContent(Motion(this)) {
            Scaffold(topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(if (paused) R.string.look_at else R.string.sign_in_to, site.label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            // The end of the address says whose page it is.
                            Text(host, maxLines = 1, overflow = TextOverflow.StartEllipsis, style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    navigationIcon = { IconButton(::finish) { Icon(painterResource(R.drawable.ic_close), stringResource(R.string.close)) } },
                )
            }) { padding -> AndroidView({ web }, Modifier.padding(padding).imePadding().fillMaxSize()) }
        }
        web.loadUrl(site.page + if (paused) "" else "accounts/login/")
        if (!paused) lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (loading || !accounts.signedIn(site)) delay(300)
                accounts.startOver(site)
                CookieManager.getInstance().flush() // it may be needed before the store writes by itself
                finish()
            }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun page(onShown: () -> Unit) = WebView(this).apply {
        // Compose would let it wrap its content, and then everything on a page that is as high as the window has no height.
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webViewClient = object : WebViewClient() {
            private var failed = false
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.url.scheme != "https"
            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                loading = true
                failed = false
                host = url.toUri().host.orEmpty()
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) failed = true
            }
            override fun onPageFinished(view: WebView, url: String) {
                loading = false
                if (!failed) onShown()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        web?.destroy()
    }

    companion object {
        /** Ask [Accounts] afterwards: the page is in a task of its own and has no result. */
        fun open(context: Context, site: Site) =
            // The action, because Android forgets extras when it brings a page back from the recent apps after a restart.
            context.startActivity(Intent(site.name, null, context, SignInActivity::class.java))
    }
}
