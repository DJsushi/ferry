package dev.gaens.ferry.resolve.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YtMusicTest {
    private fun response(name: String) = javaClass.getResource("/ytmusic/$name.json")!!.readText()

    @Test fun `songs parsed from a search response`() {
        val songs = YtMusic.parse(response("rick"))
        assertTrue(songs.size >= 5)
        assertEquals(
            YtMusicSong("lYBUbBu4W08", "Never Gonna Give You Up", listOf("Rick Astley"), "Whenever You Need Somebody", 214),
            songs.first(),
        )
    }

    @Test fun `several artists`() {
        assertEquals(
            YtMusicSong("FXovf5dsRTw", "Despacito", listOf("Luis Fonsi", "Daddy Yankee"), "Despacito", 229),
            YtMusic.parse(response("despacito")).first(),
        )
    }

    @Test fun `every song has an id and a duration`() {
        for (name in listOf("rick", "despacito")) {
            YtMusic.parse(response(name)).forEach {
                assertTrue(it.videoId.isNotEmpty())
                assertTrue(it.durationSeconds > 0)
            }
        }
    }

    @Test fun `response without songs gives none`() {
        assertEquals(emptyList<YtMusicSong>(), YtMusic.parse("""{"contents":{}}"""))
    }
}
