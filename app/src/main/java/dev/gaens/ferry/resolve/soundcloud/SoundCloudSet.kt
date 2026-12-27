package dev.gaens.ferry.resolve.soundcloud

import android.util.Log
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.MediaItem
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The details of a SoundCloud set's tracks. yt-dlp lists only their addresses, and reading each takes
 * most of a second. SoundCloud's own site asks for many at once, with a client id that yt-dlp keeps
 * in its cache.
 */
object SoundCloudSet {
    /** SoundCloud answers for no more tracks at a time. */
    private const val PART = 50
    private val JSON = ObjectMapper()

    fun covers(site: String) = site == "soundcloud.com" || site.endsWith(".soundcloud.com")

    /** The one of yt-dlp's last run with [cache] as its `--cache-dir`. */
    fun clientId(cache: File): String? = runCatching { JSON.readTree(File(cache, "soundcloud/client_id.json"))["data"].textValue() }.getOrNull()

    /** Blocking. [items] with what SoundCloud tells about them; as they are where it does not. */
    fun add(client: String?, items: List<MediaItem>, ask: (address: String) -> String = ::get): List<MediaItem> {
        val ids = items.filter { it.listed }.mapNotNull { it.trackId() }
        if (ids.isEmpty() || client == null) return items
        val tracks = ids.chunked(PART).flatMap { part ->
            try {
                JSON.readTree(ask("https://api-v2.soundcloud.com/tracks?ids=${part.joinToString(",")}&client_id=$client")).filter { it.has("id") }
            } catch (e: IOException) {
                Log.w("FerryShare", "no details of a SoundCloud set", e)
                emptyList()
            }
        }.associateBy { it["id"].asText() }
        return items.map { item -> tracks[item.trackId()]?.let { item.with(it) } ?: item }
    }

    private fun MediaItem.trackId() = id.substringAfter("soundcloud ", "").ifEmpty { null }

    private fun MediaItem.with(track: JsonNode) = copy(info = info.copy(
        title = track["title"]?.textValue() ?: info.title,
        thumbnail = track["artwork_url"]?.textValue()?.replace("-large.", "-t300x300."),
        duration = track["duration"]?.asInt()?.div(1000)?.takeIf { it > 0 },
        preview = track["policy"]?.textValue() == "SNIP",
    ))

    private fun get(address: String): String {
        val conn = URL(address).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 5_000
            conn.readTimeout = 5_000
            if (conn.responseCode != 200) throw IOException("SoundCloud answered ${conn.responseCode}")
            return conn.inputStream.bufferedReader().readText()
        } finally {
            conn.disconnect()
        }
    }
}
