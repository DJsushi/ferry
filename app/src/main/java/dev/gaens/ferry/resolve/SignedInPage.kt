package dev.gaens.ferry.resolve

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
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Where the page ended, the data it held, whether the login was still there, and the answer's status. */
data class Seen(val path: String, val scripts: List<String>, val signedIn: Boolean, val status: Int = 200)

/** What a site showed to the signed-in user in place of, or as, the post. */
sealed interface Answer {
    /** One line of JSON per item, as yt-dlp prints them. */
    data class Post(val lines: String) : Answer
    data object SignedOut : Answer
    data object CannotSee : Answer
    /** The page told that there is nothing any more, as with a story after its 24 hours. */
    data object Gone : Answer
    /** The post's address, but not its data: the site changed the page. */
    data object Unreadable : Answer
    /** Any other page, such as a warning. The account must rest. */
    data object Trouble : Answer
}

/**
 * How to get the data out of a site's page. [look] gives an object with the page's `path` and whether the data is `there`, and
 * runs until it is; [read] gives one with `path` and the data as a list of `scripts`. A page without the data is the last one
 * when nothing loaded for [settledMs].
 */
class PageScripts(val look: String, val read: String, val settledMs: Long)

/**
 * Opens a page as a visitor of the site would, only not on the screen, with the login that the sign-in page left. Ferry asks
 * for nothing but the page: what the page itself loads is the site's doing.
 */
object SignedInPage {
    private val json = ObjectMapper()
    private const val TIMEOUT_MS = 25_000L
    private const val POLL_MS = 300L

    /** The user agent that every WebView of this app sends. */
    fun agent(context: Context): String = WebSettings.getDefaultUserAgent(context)

    /** [signedIn] tells, once the page is there, whether the site still has the login. */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun open(context: Context, url: String, scripts: PageScripts, signedIn: () -> Boolean): Seen = withContext(Dispatchers.Main) {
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
                    if (json.readTree(web.evaluate(scripts.look)).path("there").asBoolean() || SystemClock.elapsedRealtime() - loaded > scripts.settledMs) break
                }
                json.readTree(web.evaluate(scripts.read))
            } ?: throw ShareFailure(R.string.page_too_slow)
            Seen(seen.path("path").asText(), seen.path("scripts").map { it.asText() }, withContext(Dispatchers.IO) { signedIn() }, status)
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
