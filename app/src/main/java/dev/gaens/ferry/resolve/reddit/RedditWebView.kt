package dev.gaens.ferry.resolve.reddit

import android.annotation.SuppressLint
import android.content.Context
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
    private const val READ = """(() => {
        const m = document.documentElement.outerHTML.match(/https:\/\/v\.redd\.it\/([a-z0-9]+)\//);
        if (!m) return null;
        const meta = n => document.querySelector('meta[property="' + n + '"]')?.content || null;
        const h1 = document.querySelector('h1')?.textContent?.trim() || null;
        return { id: m[1], title: h1 || meta('og:title'), thumbnail: meta('og:image') };
    })()"""

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun video(context: Context, url: String): Reddit.Video? = withContext(Dispatchers.Main) {
        val web = WebView(context.applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = WebViewClient() // keep redirects and the challenge reload inside this view
            loadUrl(url)
        }
        try {
            withTimeoutOrNull(TIMEOUT_MS) {
                var found: Reddit.Video? = null
                while (found == null) {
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
