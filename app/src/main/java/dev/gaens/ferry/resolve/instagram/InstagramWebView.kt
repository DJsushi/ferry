package dev.gaens.ferry.resolve.instagram

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.ShareFailure
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Opens a page as a visitor of the site would, only not on the screen, with the login that the sign-in page left. Ferry asks
 * for nothing but the page: what the page itself loads is the site's doing.
 */
object InstagramWebView {
    private val json = ObjectMapper()
    private const val TIMEOUT_MS = 25_000L
    private const val POLL_MS = 300L
    /** Time without a new load after which a page without the post is the last one. */
    private const val SETTLED_MS = 3_000L
    private const val LOOK = """({ path: location.pathname, there: [...document.querySelectorAll('script[type="application/json"]')].some(s => s.textContent.includes('"image_versions2"')) })"""
    private const val READ = """({ path: location.pathname, scripts: [...document.querySelectorAll('script[type="application/json"]')].map(s => s.textContent) })"""

    /** The user agent that every WebView of this app sends. */
    fun agent(context: Context): String = WebSettings.getDefaultUserAgent(context)

    /** [signedIn] tells, once the page is there, whether the site still has the login. */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun open(context: Context, url: String, signedIn: () -> Boolean): InstagramPage.Seen = withContext(Dispatchers.Main) {
        var loadedAt: Long? = null // null while a page loads
        var status = 200
        var failed = false
        val web = WebView(context.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.url.scheme != "https"
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { loadedAt = null }
                override fun onPageFinished(view: WebView, url: String) { loadedAt = SystemClock.elapsedRealtime() }
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) failed = true
                }
                override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                    if (request.isForMainFrame) status = response.statusCode
                }
            }
            sizeOfScreen()
        }
        try {
            web.loadUrl(url)
            val seen = withTimeoutOrNull(TIMEOUT_MS) {
                while (true) {
                    delay(POLL_MS)
                    if (failed) throw ShareFailure(R.string.no_network)
                    val loaded = loadedAt ?: continue
                    if (json.readTree(web.evaluate(LOOK)).path("there").asBoolean() || SystemClock.elapsedRealtime() - loaded > SETTLED_MS) break
                }
                json.readTree(web.evaluate(READ))
            } ?: throw ShareFailure(R.string.page_too_slow)
            InstagramPage.Seen(seen.path("path").asText(), seen.path("scripts").map { it.asText() }, withContext(Dispatchers.IO) { signedIn() }, status)
        } finally {
            web.destroy()
        }
    }

    /** Without a size the page would see a window of 0 by 0, which no visitor has. */
    private fun WebView.sizeOfScreen() {
        val screen = resources.displayMetrics
        layoutParams = ViewGroup.LayoutParams(screen.widthPixels, screen.heightPixels)
        visibility = View.VISIBLE
        measure(MeasureSpec.makeMeasureSpec(screen.widthPixels, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(screen.heightPixels, MeasureSpec.EXACTLY))
        layout(0, 0, screen.widthPixels, screen.heightPixels)
    }

    private suspend fun WebView.evaluate(script: String): String =
        suspendCancellableCoroutine { cont -> evaluateJavascript(script) { cont.resume(it ?: "null") } }
}
