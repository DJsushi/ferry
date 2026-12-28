package dev.gaens.ferry.resolve.spotify

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.share.SharedLink
import java.io.File
import java.io.IOException
import java.net.UnknownHostException
import java.util.Collections
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpotifyListTest {
    private fun file(name: String) = File("src/test/resources/spotify/$name").readText()
    private val parts = mutableListOf<List<MediaItem>>()
    private val asked = Collections.synchronizedList(mutableListOf<String>())

    /** Reads a list from saved answers; [rest] and [song] stand in for Spotify's player addresses. */
    private fun read(
        type: String, page: String?, rest: () -> String? = { throw IOException("429") }, song: (String) -> String? = { file("song.json") },
        public: () -> String? = { """<meta name="music:song_count" content="150"/>""" }, known: List<MediaItem> = emptyList(),
    ): List<MediaItem> = runBlocking {
        SpotifyList.read(SharedLink.Kind.SpotifyList(type, "abc"), known, { parts += it }) { address, token ->
            asked += address
            when {
                address == "https://open.spotify.com/embed/$type/abc" -> page
                address == "https://open.spotify.com/playlist/abc" -> public()
                token != "TOKEN" -> throw AssertionError("no token for $address")
                "/playlist/v2/" in address -> rest()
                else -> song(address)
            }
        }
    }

    private fun failure(work: () -> Unit) = assertThrows(ShareFailure::class.java) { work() }.messageRes

    @Test fun `an album has its songs in order, all with its cover`() {
        val items = read("album", file("album.embed.html"))
        assertEquals(10, items.size)
        val first = items[0]
        assertEquals("https://open.spotify.com/track/574y1r7o2tRA009FW0LE7v", first.url)
        assertEquals("spotify 574y1r7o2tRA009FW0LE7v", first.id) // the same as of the song shared by itself
        assertEquals("Speak to Me", first.info.title)
        assertEquals("Pink Floyd", first.info.artist)
        assertEquals(64, first.info.duration)
        assertEquals("open.spotify.com", first.info.site)
        assertEquals("The Dark Side of the Moon", first.post)
        assertTrue(first.listed)
        assertTrue(items.all { it.info.thumbnail == "https://image-cdn-fa.spotifycdn.com/image/ab67616d00001e02db216ca805faf5fe35df4ee6" })
        assertTrue(items.none { it.info.hasVideo || it.top || it.total != null })
        assertEquals("Eclipse", items.last().info.title.substringBefore(" -"))
    }

    @Test fun `songs of an artist are the most played ones, without a cover of their own`() {
        val items = read("artist", file("artist.embed.html"))
        assertEquals(10, items.size)
        assertEquals("Rick Astley", items[0].post)
        assertTrue(items.all { it.top && it.info.thumbnail == null })
        assertEquals("https://image-cdn-fa.spotifycdn.com/image/ab67616100005174854861dff9a24a1ed3dfdc7d", items[0].cover)
    }

    @Test fun `an artist with a comma stays one`() {
        val artists = read("artist", file("tyler.embed.html")).map { it.info.artist }
        assertTrue("$artists", "Tyler, The Creator" in artists)
        assertTrue("$artists", "Tyler, The Creator, Kali Uchis" in artists)
        assertEquals(listOf("Tyler, The Creator", "Kali Uchis"), SpotifyList.artists("Tyler, The Creator,\u00a0Kali Uchis"))
    }

    @Test fun `a missing playlist or a personal mix may be private`() {
        assertEquals(R.string.spotify_private, failure { read("playlist", file("missing.embed.html")) })
        assertEquals(R.string.spotify_private, failure { read("playlist", null) })
        assertEquals(R.string.link_unreadable, failure { read("playlist", "<html></html>") })
    }

    @Test fun `without network it says so`() {
        val failure = failure { runBlocking { SpotifyList.read(SharedLink.Kind.SpotifyList("album", "abc")) { _, _ -> throw UnknownHostException() } } }
        assertEquals(R.string.no_network, failure)
        assertEquals(R.string.link_unreadable, failure { runBlocking { SpotifyList.read(SharedLink.Kind.SpotifyList("album", "abc")) { _, _ -> throw IOException("500") } } })
    }

    /** As many answers as asked for, in the form of a saved one. */
    private fun songNumbered(address: String) = file("song.json").replace("Never Tear Us Apart", "Song ${address.substringAfterLast('/')}")

    @Test fun `songs past the 100th are read too`() {
        val items = read("playlist", file("playlist.embed.html"), { file("playlist.rest.json") }, ::songNumbered)
        assertEquals(150, items.size)
        assertEquals("spotify 1GjbTNFImFrjFsNdleDe78", items[100].id)
        assertEquals("Song 37475d78948248ca81061c864f7e92ba?market=from_token", items[100].info.title)
        assertEquals("INXS", items[100].info.artist)
        assertEquals(184, items[100].info.duration)
        assertEquals("All Out 80s", items[149].post)
        assertTrue(items.all { it.total == null })
        assertTrue(asked.any { it.endsWith("/playlist/v2/playlist/abc?from=100&length=9900") })
        assertTrue("https://open.spotify.com/playlist/abc" !in asked)
    }

    @Test fun `a playlist of up to 99 songs needs one request`() {
        val page = file("playlist.embed.html")
        val short = page.replaceFirst("spotify:track:", "spotify:episode:")
        read("album", file("album.embed.html"))
        assertEquals(1, asked.size)
        assertEquals("an episode is no song", 99, read("playlist", short, { """{"length": 100, "contents": {}}""" }).size)
    }

    @Test fun `when the rest cannot be read the first 100 are offered and the total is told`() {
        val items = read("playlist", file("playlist.embed.html"))
        assertEquals(100, items.size)
        assertTrue(items.all { it.total == 150 })
    }

    @Test fun `without the total the first 100 are offered all the same`() {
        val items = read("playlist", file("playlist.embed.html"), public = { throw IOException("500") })
        assertEquals(100, items.size)
        assertNull(items[0].total)
    }

    @Test fun `a song that fails twice ends the list there`() {
        val failing = songAddress(120)
        val items = read("playlist", file("playlist.embed.html"), { file("playlist.rest.json") }, { if (failing in it) throw IOException("429") else songNumbered(it) })
        assertEquals(120, items.size)
        assertEquals(150, items[0].total)
        assertEquals(2, asked.count { failing in it })
    }

    @Test fun `a song that Spotify no longer has is left out`() {
        val gone = songAddress(120)
        val items = read("playlist", file("playlist.embed.html"), { file("playlist.rest.json") }, { if (gone in it) null else songNumbered(it) })
        assertEquals(149, items.size)
        assertNull(items[0].total)
    }

    /** What Spotify tells about a playlist of [length] songs after the first 100. */
    private fun rest(length: Int) =
        (100 until minOf(length, 10_000)).joinToString(",", """{"length": $length, "contents": {"items": [""", "]}}") { """{"uri": "spotify:track:${id(it)}"}""" }
    private fun id(n: Int) = "%022d".format(n)
    private val song = file("song.json")
    private fun long(length: Int, known: List<MediaItem> = emptyList(), song: (String) -> String? = { this.song }) =
        read("playlist", file("playlist.embed.html"), { rest(length) }, song, known = known)
    private fun details() = asked.filter { "/metadata/" in it }

    @Test fun `a playlist with 500 songs comes in parts, in Spotify's order`() {
        val items = long(500)
        assertEquals(500, items.size)
        assertEquals((100 until 500).map { "spotify ${id(it)}" }, items.drop(100).map { it.id })
        assertTrue(items.all { it.total == null })
        assertEquals(listOf(100, 200, 300, 400), parts.map { it.size })
        for (part in parts) assertEquals(items.take(part.size).map { it.id }, part.map { it.id })
        assertTrue(parts.all { it[0].total == 500 })
        assertEquals(1, asked.count { "/playlist/v2/" in it })
    }

    @Test fun `no more than 10,000 songs, and the total is told`() {
        val items = long(11_000)
        assertEquals(10_000, items.size)
        assertEquals(11_000, items[0].total)
    }

    @Test fun `when Spotify refuses at song 700 the ones before it stay, and it is asked no more`() {
        val from = SpotifyList.hex(id(700))
        val items = long(2000) { address -> if (address.substringAfterLast('/').substringBefore('?') >= from) throw IOException("429") else song }
        assertEquals(700, items.size)
        assertEquals(2000, items[0].total)
        val refused = details().count { it.substringAfterLast('/').substringBefore('?') >= from }
        assertTrue("$refused", refused <= 2 * 8 + 8) // each twice, of those that were under way
    }

    @Test fun `only new songs are asked for`() {
        val known = long(500)
        asked.clear()
        parts.clear()
        val items = long(502, known)
        assertEquals(502, items.size)
        assertEquals(listOf(500, 501).map { SpotifyList.hex(id(it)) }, details().map { it.substringAfterLast('/').substringBefore('?') }.sorted())
        assertEquals(known, items.take(500))
    }

    @Test fun `a song listed twice is offered once`() {
        val page = file("album.embed.html").replace("spotify:track:2ctvdKmETyOzPb2GiJJT53", "spotify:track:574y1r7o2tRA009FW0LE7v")
        val ids = read("album", page).map { it.id }
        assertEquals(9, ids.distinct().size)
        assertEquals(9, ids.size)
    }

    /** The song at place [n], counted from 0, in Spotify's player address. */
    private fun songAddress(n: Int): String {
        val id = Regex("spotify:track:(\\w+)").findAll(file("playlist.rest.json")).elementAt(n - 100).groupValues[1]
        return SpotifyList.hex(id)
    }

    @Test fun `a song's cover comes from its link preview`() {
        val song = "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC"
        val cover = SpotifyList.cover(song) { address, _ -> file("song.oembed.json").takeIf { address == "https://open.spotify.com/oembed?url=$song" } }
        assertEquals("https://image-cdn-fa.spotifycdn.com/image/ab67616d00001e02255e131abc1410833be95673", cover)
    }

    @Test fun `a cover that cannot be had is none`() {
        assertNull(SpotifyList.cover("x") { _, _ -> null })
        assertNull(SpotifyList.cover("x") { _, _ -> throw IOException("429") })
        assertNull(SpotifyList.cover("x") { _, _ -> "<html>" })
        assertNull(SpotifyList.cover("x") { _, _ -> "{}" })
    }
}
