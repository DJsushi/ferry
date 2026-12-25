package dev.gaens.ferry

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
                    if (BuildConfig.DEBUG) EngineVersion()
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

@Preview
@Composable
private fun FerryPlaceholderPreview() = FerryPlaceholder()
