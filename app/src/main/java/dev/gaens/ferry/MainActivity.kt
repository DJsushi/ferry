package dev.gaens.ferry

import dev.gaens.ferry.resolve.ShareFailure
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import dev.gaens.ferry.engine.Engine
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.resolve.reddit.RedditWebView
import dev.gaens.ferry.share.SharedLink

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FerryPlaceholder() }
    }
}

@Composable
fun FerryPlaceholder() {
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ferry")
                    if (BuildConfig.DEBUG) {
                        EngineVersion()
                        ResolverCheck()
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineVersion() {
    val context = LocalContext.current
    val version by produceState("loading…") {
        value = runCatching { Engine.version(context) }.getOrElse { "failed: ${it.message}" }
    }
    Text("engine: yt-dlp $version", style = MaterialTheme.typography.bodySmall)
}

/** Debug check of the whole resolve step for a Reddit post and a Spotify track, from the device. */
@Composable
private fun ResolverCheck() {
    val context = LocalContext.current
    val result by produceState("resolving…") {
        value = listOf(
            "https://www.reddit.com/r/Unexpected/comments/1cl9h0u/the_insurance_claim_will_be_interesting/",
            "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=x",
        ).map { url ->
            runCatching {
                val item = Resolver.resolve(context, SharedLink.parse(url)!!).single()
                "${item.info.site}: ${item.info.title} | ${item.info.heights.maxOrNull()}p ${item.info.audioCodec} | ${item.url}"
            }.getOrElse { "${url.take(30)}: failed: ${(it as? ShareFailure)?.let { f -> context.getString(f.messageRes) } ?: it.message}" }
        }.plus(
            // The embed route forced off: the WebView fallback alone.
            runCatching {
                RedditWebView.video(context, "https://www.reddit.com/r/aww/comments/90bu6w/")?.let { "webview: ${it.videoId} | ${it.title?.take(40)}" } ?: "webview: no video"
            }.getOrElse { "webview: failed: ${it.message}" }
        ).joinToString("\n")
    }
    Text("resolve:\n$result", style = MaterialTheme.typography.bodySmall)
}

@Preview
@Composable
private fun FerryPlaceholderPreview() = FerryPlaceholder()
