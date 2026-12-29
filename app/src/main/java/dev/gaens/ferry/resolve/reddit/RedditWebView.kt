package dev.gaens.ferry.resolve.reddit

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.webkit.WebView
import android.webkit.WebViewClient
import com.fasterxml.jackson.databind.ObjectMapper
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Fallback when the embed route fails: a hidden WebView runs real Chrome, so Reddit's TLS
 * check and JS challenge pass on their own, and the rendered post page names the media.
 */
object RedditWebView {
    private val mapper = ObjectMapper()
    private const val TIMEOUT_MS = 25_000L
    private const val POLL_MS = 500L
    /** Time without a new load that ends the search; Reddit's bot check reloads the page about 0.2 s after a load. */
    private const val SETTLED_MS = 3_000L
    // Only the shared post's data and element: the rest of the page can hold ads and other posts. A promoted post has no
    // shreddit-post element, and a crosspost shows the first post's media only inside that element.
    private const val READ = """(() => {
        if (document.readyState == "loading") return null;
        const html = name => document.querySelector(name)?.outerHTML || "";
        return html("shreddit-screenview-data") + html("shreddit-post");
    })()"""

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun page(context: Context, url: String): Reddit.Page? = withContext(Dispatchers.Main) {
        var loadedAt: Long? = null // null while a page loads
        val web = WebView(context.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            // Having a client also keeps redirects and the challenge reload inside this view.
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { loadedAt = null }
                override fun onPageFinished(view: WebView, url: String) { loadedAt = SystemClock.elapsedRealtime() }
            }
            loadUrl(url)
        }
        try {
            var found: Reddit.Page? = null
            withTimeoutOrNull(TIMEOUT_MS) {
                while (found?.media.isNullOrEmpty() && loadedAt.let { it == null || SystemClock.elapsedRealtime() - it < SETTLED_MS }) {
                    delay(POLL_MS)
                    found = mapper.readTree(web.evaluate(READ)).textValue()?.let(Reddit::parse) ?: found
                }
            }
            found
        } finally {
            web.destroy()
        }
    }

    private suspend fun WebView.evaluate(script: String): String =
        suspendCancellableCoroutine { cont -> evaluateJavascript(script) { cont.resume(it ?: "null") } }
}
