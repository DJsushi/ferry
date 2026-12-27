package dev.gaens.ferry.resolve.spotify

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.BadAnswer
import java.io.Serializable
import java.net.HttpURLConnection
import java.net.URL

data class YtMusicSong(
    val videoId: String,
    val title: String,
    val artists: List<String>,
    val album: String?,
    val durationSeconds: Int,
) : Serializable

/** YouTube Music song search through its own InnerTube API, as ytmusicapi does. No account. */
object YtMusic {
    private val mapper = ObjectMapper()
    private const val SONGS_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA=="
    // The API accepts any recent web client version; bump if searches start failing.
    private const val CLIENT_VERSION = "1.20251215.01.00"
    private val DURATION = Regex("""^(\d+):(\d{2})(?::(\d{2}))?$""")

    /** Blocking; call off the main thread. */
    fun search(query: String): List<YtMusicSong> {
        val body = mapper.writeValueAsString(mapOf(
            "context" to mapOf("client" to mapOf("clientName" to "WEB_REMIX", "clientVersion" to CLIENT_VERSION, "hl" to "en")),
            "query" to query,
            "params" to SONGS_FILTER,
        ))
        val conn = URL("https://music.youtube.com/youtubei/v1/search?prettyPrint=false").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Origin", "https://music.youtube.com")
            conn.outputStream.use { it.write(body.toByteArray()) }
            if (conn.responseCode != 200) throw BadAnswer("YouTube Music search answered ${conn.responseCode}")
            return parse(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    fun parse(json: String): List<YtMusicSong> =
        mapper.readTree(json).findValues("musicResponsiveListItemRenderer").mapNotNull(::song)

    private fun song(item: JsonNode): YtMusicSong? {
        val videoId = item.at("/playlistItemData/videoId").textValue() ?: return null
        val columns = item.path("flexColumns").map { it.at("/musicResponsiveListItemFlexColumnRenderer/text/runs") }
        val title = columns.getOrNull(0)?.joinToString("") { it.path("text").asText() } ?: return null
        val runs = columns.getOrNull(1)?.toList().orEmpty()
        fun pageType(run: JsonNode) = run.at("/navigationEndpoint/browseEndpoint/browseEndpointContextSupportedConfigs/browseEndpointContextMusicConfig/pageType").asText()
        val duration = runs.lastOrNull()?.path("text")?.asText()?.let(::seconds) ?: return null
        // Linked artists carry their page type; unlinked ones are only text before the first " • ".
        val artists = runs.filter { pageType(it) == "MUSIC_PAGE_TYPE_ARTIST" }.map { it.path("text").asText() }
            .ifEmpty {
                runs.takeWhile { it.path("text").asText() != " • " }.joinToString("") { it.path("text").asText() }
                    .split(" & ", ", ").filter { it.isNotBlank() }
            }
        val album = runs.firstOrNull { pageType(it) == "MUSIC_PAGE_TYPE_ALBUM" }?.path("text")?.asText()
        return YtMusicSong(videoId, title, artists, album, duration)
    }

    private fun seconds(text: String): Int? {
        val (a, b, c) = DURATION.find(text)?.destructured ?: return null
        return if (c.isEmpty()) a.toInt() * 60 + b.toInt() else a.toInt() * 3600 + b.toInt() * 60 + c.toInt()
    }
}
