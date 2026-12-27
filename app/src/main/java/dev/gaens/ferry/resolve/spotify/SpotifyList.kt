package dev.gaens.ferry.resolve.spotify

import android.util.Log
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.R
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.share.SharedLink
import java.io.IOException
import java.math.BigInteger
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * The songs of a public Spotify album, playlist or artist, without an account: from the page that Spotify makes for other
 * websites to show. It ends after 100 songs. For the others Ferry asks the addresses of Spotify's own player, with the
 * anonymous token of that page. They are not documented, so without them the first 100 have to do.
 */
object SpotifyList {
    private const val SITE = "open.spotify.com"
    /** Where the page ends. */
    private const val PAGE = 100
    private const val PLAYER = "https://spclient.wg.spotify.com"
    private const val AT_ONCE = 8
    private val JSON = ObjectMapper()
    private val DATA = Regex("""<script id="__NEXT_DATA__"[^>]*>(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
    private val COUNT = Regex("""<meta\s[^>]*"music:song_count"\s[^>]*content="(\d+)"""")

    private class Song(val id: String, val title: String, val artist: String, val seconds: Int)
    private class Rest(val songs: List<Song>, val complete: Boolean, val total: Int?)

    /** [ask] gets an address and the token for it, if it needs one, and answers null for what does not exist. */
    suspend fun read(kind: SharedLink.Kind.SpotifyList, ask: (address: String, token: String?) -> String? = ::get): List<MediaItem> {
        val page = try {
            ask("https://$SITE/embed/${kind.type}/${kind.id}", null)?.let { html -> DATA.find(html)?.let { JSON.readTree(it.groupValues[1]) } ?: throw IOException("no data in Spotify's page") }
        } catch (e: UnknownHostException) {
            throw ShareFailure(R.string.no_network, e)
        } catch (e: IOException) {
            throw ShareFailure(R.string.link_unreadable, e)
        }
        // Answered with 200 all the same, and "status 404" inside.
        val state = page?.at("/props/pageProps/state")?.takeUnless { it.isMissingNode } ?: throw ShareFailure(R.string.spotify_private)
        val list = state.at("/data/entity")
        val listed = list.path("trackList")
        val rest = if (kind.type == "playlist" && listed.size() >= PAGE) rest(kind.id, state.at("/settings/session/accessToken").textValue(), ask) else null
        val songs = (listed.mapNotNull(::song) + rest?.songs.orEmpty()).distinctBy { it.id }
        if (songs.isEmpty()) throw ShareFailure(R.string.spotify_private)
        val cover = list.at("/visualIdentity/image").filter { it.path("maxWidth").asInt() >= 300 }.minByOrNull { it["maxWidth"].asInt() }?.path("url")?.textValue()
        val total = rest?.total?.takeIf { !rest.complete && it > songs.size }
        return songs.map { song ->
            MediaItem(
                "https://$SITE/track/${song.id}",
                MediaInfo(
                    song.title, cover.takeIf { kind.type == "album" }, SITE, hasVideo = false, heights = emptySet(), audioCodec = null, videoCodec = null,
                    duration = song.seconds.takeIf { it > 0 }, artist = song.artist,
                ),
                cover = cover, id = "spotify ${song.id}", post = list.path("name").asText(), listed = true, total = total, top = kind.type == "artist",
            )
        }
    }

    /** The address of the cover of a [song], from what Spotify makes for link previews. Null on any failure: a cover is not worth a message. */
    fun cover(song: String, ask: (address: String, token: String?) -> String? = ::get): String? = try {
        ask("https://$SITE/oembed?url=$song", null)?.let { JSON.readTree(it).path("thumbnail_url").textValue() }
    } catch (e: IOException) {
        Log.i("FerrySpotify", "no cover for $song: $e")
        null
    }

    /** Null for an episode or a file from someone's computer. */
    private fun song(json: JsonNode): Song? {
        val id = trackId(json) ?: return null
        val title = json.path("title").asText().ifBlank { return null }
        return Song(id, title, artists(json.path("subtitle").asText()).joinToString(", "), json.path("duration").asInt() / 1000)
    }

    private fun trackId(json: JsonNode) = json.path("uri").asText().substringAfter("spotify:track:", "").ifEmpty { null }

    /** Between two names stands a space that does not break; "Tyler, The Creator" has a plain one. */
    internal fun artists(subtitle: String) = subtitle.split(",\u00a0").map { it.trim() }.filter { it.isNotEmpty() }

    /** The songs after the first [PAGE], up to the first that cannot be read: "the first 120 of 150" has to be true. */
    private suspend fun rest(id: String, token: String?, ask: (String, String?) -> String?): Rest {
        val answer = quietly { ask("$PLAYER/playlist/v2/playlist/$id?from=$PAGE&length=${Listing.MAX_ITEMS - PAGE}", token)?.let(JSON::readTree) }
        val length = answer?.path("length")?.asInt() ?: return Rest(emptyList(), false, quietly { ask("https://$SITE/playlist/$id", null) }?.let { COUNT.find(it) }?.groupValues?.get(1)?.toInt())
        val permits = Semaphore(AT_ONCE)
        // A list for what is not there any more, and null for a failure.
        val songs = coroutineScope {
            answer.at("/contents/items").mapNotNull(::trackId).map { async(Dispatchers.IO) { permits.withPermit { details(it, token, ask) } } }.awaitAll()
        }
        val read = songs.takeWhile { it != null }.flatMap { it!! }
        return Rest(read, complete = null !in songs && length <= Listing.MAX_ITEMS, length)
    }

    private fun details(id: String, token: String?, ask: (String, String?) -> String?): List<Song>? {
        val address = "$PLAYER/metadata/4/track/${hex(id)}?market=from_token"
        fun read() = quietly {
            val json = ask(address, token)?.let(JSON::readTree) ?: return@quietly emptyList<Song>()
            listOf(Song(id, json.path("name").asText(), json.path("artist").joinToString(", ") { it.path("name").asText() }, json.path("duration").asInt() / 1000))
                .filter { it.title.isNotBlank() }
        }
        return read() ?: read()
    }

    /** The player's form of an id: the same number, written with 16 instead of 62 digits. */
    internal fun hex(id: String): String {
        val digits = ('0'..'9') + ('a'..'z') + ('A'..'Z')
        return id.fold(BigInteger.ZERO) { number, digit -> number * BigInteger.valueOf(62) + BigInteger.valueOf(digits.indexOf(digit).toLong()) }.toString(16).padStart(32, '0')
    }

    private fun <T> quietly(read: () -> T): T? = try {
        read()
    } catch (e: IOException) { // Jackson's for a broken answer is one too
        Log.w("FerryShare", "Spotify told only a part", e)
        null
    }

    private fun get(address: String, token: String?): String? {
        val conn = URL(address).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            if (token != null) {
                conn.setRequestProperty("Authorization", "Bearer $token")
                conn.setRequestProperty("Accept", "application/json")
            }
            return when (conn.responseCode) {
                200 -> conn.inputStream.bufferedReader().readText()
                404 -> null
                else -> throw IOException("Spotify answered ${conn.responseCode}")
            }
        } finally {
            conn.disconnect()
        }
    }
}
