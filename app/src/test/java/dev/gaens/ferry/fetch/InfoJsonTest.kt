package dev.gaens.ferry.fetch

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class InfoJsonTest {
    private fun json(target: FetchTarget) = ObjectMapper().readTree(target.infoJson())

    @Test fun `spotify tags and cover override what youtube music says`() {
        val json = json(FetchTarget(
            url = "https://music.youtube.com/watch?v=x", title = "Say \"Hi\": 100% \\ Live",
            cover = "https://i.scdn.co/image/abc", artist = "A, B", album = "Album: X", year = 1987,
        ))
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
}
