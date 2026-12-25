package dev.gaens.ferry.resolve.spotify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTest {
    private fun track(title: String, artists: List<String>, seconds: Int) =
        SpotifyTrack(title, artists, null, null, seconds, null)
    private fun song(id: String, title: String, artists: List<String>, seconds: Int) =
        YtMusicSong(id, title, artists, null, seconds)

    private val rick = track("Never Gonna Give You Up", listOf("Rick Astley"), 214)

    @Test fun `studio song beats a live version`() {
        val results = listOf(
            song("live", "Never Gonna Give You Up (Live)", listOf("Rick Astley"), 260),
            song("studio", "Never Gonna Give You Up", listOf("Rick Astley"), 214),
        )
        assertEquals("studio", Match.best(rick, results)?.videoId)
    }

    @Test fun `live version with a close duration still loses on its title`() {
        val results = listOf(
            song("live", "Never Gonna Give You Up (Live)", listOf("Rick Astley"), 216),
            song("studio", "Never Gonna Give You Up", listOf("Rick Astley"), 218),
        )
        assertEquals("studio", Match.best(rick, results)?.videoId)
    }

    @Test fun `result outside the duration tolerance is never picked`() {
        assertNull(Match.best(rick, listOf(song("long", "Never Gonna Give You Up", listOf("Rick Astley"), 240))))
    }

    @Test fun `tolerance grows to five percent on long tracks`() {
        val long = track("Echoes", listOf("Pink Floyd"), 1404)
        assertEquals("e", Match.best(long, listOf(song("e", "Echoes", listOf("Pink Floyd"), 1464)))?.videoId)
    }

    @Test fun `no confident match`() {
        val results = listOf(
            song("a", "Hold Me in Your Arms", listOf("Rick Astley"), 214),
            song("b", "Never Gonna Give You Up", listOf("Rick Roll"), 217),
        )
        assertNull(Match.best(rick, results))
    }

    @Test fun `featured artist in the spotify title`() {
        val t = track("Despacito (feat. Daddy Yankee)", listOf("Luis Fonsi", "Daddy Yankee"), 229)
        val results = listOf(song("d", "Despacito", listOf("Luis Fonsi", "Daddy Yankee"), 229))
        assertEquals("d", Match.best(t, results)?.videoId)
    }

    @Test fun `non-latin title`() {
        val t = track("紅蓮華", listOf("LiSA"), 239)
        val results = listOf(
            song("other", "炎", listOf("LiSA"), 239),
            song("gurenge", "紅蓮華", listOf("LiSA"), 240),
        )
        assertEquals("gurenge", Match.best(t, results)?.videoId)
    }

    @Test fun `score is between 0 and 100 and exact match scores 100`() {
        assertEquals(100, Match.score(rick, song("x", "Never Gonna Give You Up", listOf("Rick Astley"), 214)))
        val low = Match.score(rick, song("x", "Something Else", listOf("Someone"), 214))
        assertTrue(low in 0..69)
    }

    @Test fun `bilingual youtube title matches the original script`() {
        val t = track("紅蓮華", listOf("LiSA"), 238)
        assertEquals("g", Match.best(t, listOf(song("g", "紅蓮華 - Gurenge", listOf("LiSA"), 238)))?.videoId)
    }

    @Test fun `spotify version suffix matches a bracketed version`() {
        val t = track("Hotel California - Live On MTV, 1994", listOf("Eagles"), 432)
        assertEquals("h", Match.best(t, listOf(song("h", "Hotel California (Live)", listOf("The Eagles"), 440)))?.videoId)
    }

    @Test fun `live version is refused for a studio track even when alone`() {
        assertNull(Match.best(rick, listOf(song("live", "Never Gonna Give You Up (Live)", listOf("Rick Astley"), 214))))
    }

    @Test fun `original is refused for a remix track`() {
        val t = track("Te Boté - Remix", listOf("Nio Garcia", "Bad Bunny"), 418)
        assertNull(Match.best(t, listOf(song("o", "Te Boté", listOf("Nio Garcia", "Bad Bunny"), 418))))
    }

    @Test fun `cover by another artist with the same title and duration is refused`() {
        assertNull(Match.best(rick, listOf(song("c", "Never Gonna Give You Up", listOf("Some Cover Band"), 214))))
    }
}
