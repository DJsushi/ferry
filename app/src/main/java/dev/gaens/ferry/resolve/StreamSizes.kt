package dev.gaens.ferry.resolve

import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.SizeEstimate
import dev.gaens.ferry.media.Stream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

/** Asks the server for the sizes that the site's metadata leaves out. */
object StreamSizes {
    /** The same item, with the sizes that could be found. */
    suspend fun ask(info: MediaInfo, agent: String = "Mozilla/5.0"): MediaInfo = withContext(Dispatchers.IO) {
        val sizes = SizeEstimate.unknown(info).map { async { it to head(it, agent) } }.awaitAll().toMap()
        if (sizes.isEmpty()) info else info.copy(streams = info.streams.map { it.copy(size = it.size ?: sizes[it]) })
    }

    private fun head(stream: Stream, agent: String): Long? = runCatching {
        val conn = (URL(stream.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "HEAD"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("User-Agent", agent)
            // Otherwise Android asks for gzip and hides the length.
            setRequestProperty("Accept-Encoding", "identity")
        }
        try {
            conn.contentLengthLong.takeIf { conn.responseCode == 200 && it > 0 && isMedia(conn.contentType) }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    /** False for a playlist or manifest, whose length says nothing about the video's. */
    internal fun isMedia(type: String?) =
        type != null && (type.startsWith("video/") || type.startsWith("audio/") || type.startsWith("image/")) && "mpegurl" !in type.lowercase()
}
