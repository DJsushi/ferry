package dev.gaens.ferry.resolve.spotify

import org.junit.Assert.assertEquals
import org.junit.Test

/** Task 4.4: real Spotify pages and YouTube Music responses, with the song a person would pick. */
class MatchFixturesTest {
    private val expected = mapOf(
        "rick" to "lYBUbBu4W08",
        "despacito" to "FXovf5dsRTw",
        "blinding-lights" to "J7p4bzqLvCw",
        "gurenge" to "TqyfmFaZlqw", // "紅蓮華 - Gurenge"
        "through-the-night" to "NnRjwEhFU70", // "Through the Night (밤편지)"
        "old-town-road-remix" to "TxcmdhjmnEE",
        // Same MTV 1994 concert (second night); the official Hell Freezes Over cut is not in the results.
        "hotel-california-live" to "qRpvJyBJE8M",
        "stay" to "XfEMj-z3TtA",
        "bohemian-rhapsody" to "BSTsnWoslP4",
        "te-bote-remix" to "IixzND-q9UE",
    )

    private fun text(path: String) = javaClass.getResource("/matching/$path")!!.readText()

    @Test fun `every tuning track picks the expected song`() {
        val picked = expected.keys.associateWith { name ->
            Match.best(SpotifyTrack.parse(text("$name.spotify.html"))!!, YtMusic.parse(text("$name.ytmusic.json")))?.videoId
        }
        assertEquals(expected, picked)
    }
}
