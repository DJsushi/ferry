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
 * check and JS challenge pass on their own, and the rendered post page names the video.
 */
object RedditWebView {
    private val mapper = ObjectMapper()
    private const val TIMEOUT_MS = 25_000L
    private const val POLL_MS = 500L
    /** Time without a new load that ends the search; Reddit's bot check reloads the page about 0.2 s after a load. */
    private const val SETTLED_MS = 3_000L
    // Only the shared post's data and element: the rest of the page can hold ads with videos of their own.
    // A promoted post has no shreddit-post element, and a crosspost names its video only inside that element.
    private const val READ = """(() => {
        const data = document.querySelector("shreddit-screenview-data")?.getAttribute("data") || "";
        const post = document.querySelector("shreddit-post")?.outerHTML || "";
        const m = (data + post).match(/https:\/\/v\.redd\.it\/([a-z0-9]+)/);
        if (!m) return null;
        const player = document.querySelector('shreddit-player[src*="/' + m[1] + '/"]');
        const title = document.querySelector('shreddit-post')?.getAttribute('post-title') || document.title.replace(/ : (r|u)\/\S+$/, '');
        return { id: m[1], title: title || null, thumbnail: player?.getAttribute('poster') || null };
    })()"""

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun video(context: Context, url: String): Reddit.Video? = withContext(Dispatchers.Main) {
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
            withTimeoutOrNull(TIMEOUT_MS) {
                var found: Reddit.Video? = null
                while (found == null && loadedAt.let { it == null || SystemClock.elapsedRealtime() - it < SETTLED_MS }) {
                    delay(POLL_MS)
                    found = parse(web.evaluate(READ))
                }
                found
            }
        } finally {
            web.destroy()
        }
    }

    private suspend fun WebView.evaluate(script: String): String =
        suspendCancellableCoroutine { cont -> evaluateJavascript(script) { cont.resume(it ?: "null") } }

    private fun parse(json: String): Reddit.Video? {
        val node = mapper.readTree(json)
        val id = node.path("id").textValue() ?: return null
        return Reddit.Video(id, node.path("title").textValue(), node.path("thumbnail").textValue())
    }
}
