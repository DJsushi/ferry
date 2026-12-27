package dev.gaens.ferry.resolve.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpotifyPageTest {
    private fun page(name: String) = javaClass.getResource("/spotify/$name.html")!!.readText()

    @Test fun `public track page`() {
        assertEquals(
            SpotifyTrack(
                title = "Never Gonna Give You Up",
                artists = listOf("Rick Astley"),
                album = "Whenever You Need Somebody",
                releaseDate = "1987-11-12",
                durationSeconds = 214,
                coverUrl = "https://i.scdn.co/image/ab67616d0000b273255e131abc1410833be95673",
                number = 1,
            ),
            SpotifyTrack.parse(page("rick")),
        )
    }

    @Test fun `several artists`() {
        val track = SpotifyTrack.parse(page("despacito"))!!
        assertEquals(listOf("Luis Fonsi", "Daddy Yankee"), track.artists)
        assertEquals("VIDA", track.album)
        assertEquals(2019, track.year)
    }

    @Test fun `one artist whose name has a comma stays whole`() {
        val html = page("rick").replace("content=\"Rick Astley\"", "content=\"Tyler, The Creator\"")
        assertEquals(listOf("Tyler, The Creator"), SpotifyTrack.parse(html)!!.artists)
    }

    @Test fun `html entities decoded`() {
        val html = page("rick").replace("content=\"Never Gonna Give You Up\"", "content=\"Don&#x27;t Stop &amp; Go\"")
        assertEquals("Don't Stop & Go", SpotifyTrack.parse(html)!!.title)
    }

    @Test fun `page missing title cannot be read`() =
        assertNull(SpotifyTrack.parse(page("rick").replace(Regex("""<meta property="og:title"[^>]*>"""), "")))

    @Test fun `page missing duration cannot be read`() =
        assertNull(SpotifyTrack.parse(page("rick").replace(Regex("""<meta name="music:duration"[^>]*>"""), "")))

    @Test fun `the track number may be missing`() {
        assertEquals(9, SpotifyTrack.parse(page("despacito"))!!.number)
        assertNull(SpotifyTrack.parse(page("rick").replace("music:album:track", "x"))!!.number)
    }

    @Test fun `unrelated page cannot be read`() = assertNull(SpotifyTrack.parse("<html>Page not found</html>"))
}
