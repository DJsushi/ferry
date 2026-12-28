package dev.gaens.ferry.engine

import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.ShareFailure
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FastYouTubeTest {
    /** The options of each run when every run fails with [message]. */
    private fun runs(url: String, message: Int): List<List<String>> {
        val runs = mutableListOf<List<String>>()
        runCatching { runBlocking { fastYouTube(url) { runs += it; throw ShareFailure(message) } } }
        return runs
    }

    private val fast = listOf("--extractor-args", "youtube:player_client=visionos")

    @Test fun `one run when the fast client works`() {
        val runs = mutableListOf<List<String>>()
        assertEquals("ok", runBlocking { fastYouTube("https://youtu.be/x") { runs += it; "ok" } })
        assertEquals(listOf(fast), runs)
    }

    @Test fun `youtube falls back to yt-dlp's own clients once`() {
        for (url in listOf("https://www.youtube.com/watch?v=x", "https://music.youtube.com/watch?v=x", "https://youtu.be/x"))
            assertEquals(url, listOf(fast, emptyList()), runs(url, R.string.fetch_failed))
    }

    @Test fun `no second run without a network, after a refusal or for another site`() {
        assertEquals(1, runs("https://youtu.be/x", R.string.no_network).size)
        assertEquals("a refusal", 1, runs("https://youtu.be/x", R.string.refused).size)
        assertEquals(1, runs("https://www.instagram.com/p/x/?u=youtube.com/", R.string.fetch_failed).size)
        assertEquals(1, runs("https://notyoutube.com/x", R.string.fetch_failed).size)
    }
}
