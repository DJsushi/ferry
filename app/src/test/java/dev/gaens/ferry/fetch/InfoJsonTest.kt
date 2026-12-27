package dev.gaens.ferry.fetch

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class InfoJsonTest {
    private fun json(target: FetchTarget) = ObjectMapper().readTree(target.infoJson())

    @Test fun `spotify tags and cover override what youtube music says`() {
        val json = json(FetchTarget(
            url = "https://music.youtube.com/watch?v=x", title = "Say \"Hi\": 100% \\ Live",
            cover = "https://i.scdn.co/image/abc", artist = "A, B", album = "Album: X", year = 1987, number = 7,
        ))
        assertEquals("7", json["meta_track"].asText())
        assertEquals("url_transparent", json["_type"].asText())
        assertEquals("https://music.youtube.com/watch?v=x", json["url"].asText())
        assertEquals("Say \"Hi\": 100% \\ Live", json["title"].asText())
        assertEquals("Say \"Hi\": 100% \\ Live", json["meta_title"].asText())
        assertEquals("A, B", json["meta_artist"].asText())
        assertEquals("Album: X", json["meta_album"].asText())
        assertEquals("1987", json["meta_date"].asText())
        assertEquals("https://i.scdn.co/image/abc", json["thumbnails"][0]["url"].asText())
    }

    @Test fun `without known tags yt-dlp keeps the source's own`() {
        val json = json(FetchTarget("https://youtu.be/x", "Title"))
        assertEquals(setOf("_type", "url", "title", "meta_title"), json.fieldNames().asSequence().toSet())
        assertFalse(json.has("thumbnails"))
    }

    /** Reddit's image server sends a web page to a client that asks for one, as yt-dlp does by default. */
    @Test fun `the cover is asked for as a picture`() {
        val json = json(FetchTarget("https://v.redd.it/x/DASHPlaylist.mpd", "Post", cover = "https://external-preview.redd.it/a.png"))
        assertEquals("image/*", json["thumbnails"][0]["http_headers"]["Accept"].asText())
    }

    private val kept = ObjectMapper().readTree("""{"_type": "video", "id": "x", "title": "Rick Astley - Never", "artist": "Rick", "webpage_url": "https://youtu.be/x",
        "url": "https://media/1", "thumbnails": [{"url": "https://own.jpg"}], "formats": [{"format_id": "1", "url": "https://media/1"}]}""") as ObjectNode

    @Test fun `a kept reading gets the title and tags, and keeps its formats`() {
        val json = ObjectMapper().readTree(FetchTarget("https://youtu.be/x", "Never", cover = "https://i.scdn.co/a", artist = "A, B", album = "C", year = 1987).infoJson(kept))
        assertEquals("video", json["_type"].asText())
        assertEquals("https://media/1", json["url"].asText())
        assertEquals("https://media/1", json["formats"][0]["url"].asText())
        assertEquals(listOf("Never", "Never", "A, B", "C", "1987"), listOf("title", "meta_title", "meta_artist", "meta_album", "meta_date").map { json[it].asText() })
        assertEquals("https://i.scdn.co/a", json["thumbnails"].single()["url"].asText())
    }

    /** With the page's address in it, yt-dlp would read that by itself after a failure, without the title and tags. */
    @Test fun `a kept reading names its page only for the tags`() {
        val json = ObjectMapper().readTree(FetchTarget("https://youtu.be/x", "Never").infoJson(kept))
        assertFalse(json.has("webpage_url"))
        assertEquals("https://youtu.be/x", json["meta_purl"].asText())
        assertEquals("https://youtu.be/x", json["meta_comment"].asText())
        assertEquals("https://own.jpg", json["thumbnails"].single()["url"].asText())
    }
}
