package dev.gaens.ferry.resolve

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** On the first 250 lines of what yt-dlp 2026.12.12 printed for a public YouTube playlist of 6,225 videos, shortened. */
class PlaylistTest {
    private val out = javaClass.getResource("/items/youtube_long.txt")!!.readText().trim().lines()
    private val parts = mutableListOf<List<MediaItem>>()
    private fun playlist(details: (List<MediaItem>) -> List<MediaItem> = { it }) = Playlist(LIST, "youtube.com", details) { parts += it }

    @Test fun `parts come in order, each with all before it and the total`() {
        val items = playlist().run { out.forEach(::add); end(complete = false) }
        assertEquals(listOf(100, 200), parts.map { it.size })
        assertEquals(250, items.size)
        val order = Listing.parse(out.joinToString("\n"), LIST, "youtube.com").map { it.id }
        for (part in parts + listOf(items)) assertEquals(order.take(part.size), part.map { it.id })
        assertTrue(parts.all { it[0].total == 6225 })
    }

    @Test fun `a list that is complete says nothing about a total`() {
        val items = playlist().run { out.forEach(::add); end(complete = true) }
        assertTrue(items.all { it.total == null })
    }

    @Test fun `an item listed twice is offered once, also in another part`() {
        val twice = out.take(150) + out[3] + out[3] + out.subList(150, 200)
        assertEquals(200, playlist().run { twice.forEach(::add); end(complete = true) }.map { it.id }.distinct().size)
        assertEquals(listOf(100, 200), parts.map { it.size })
    }

    @Test fun `a failure after the first part keeps what came, and the total`() {
        val items = playlist().run { out.take(130).forEach(::add); end(complete = false) }
        assertEquals(130, items.size)
        assertEquals(6225, items[0].total)
    }

    @Test fun `where the site tells no total, a list that breaks off says so all the same`() {
        val lines = out.map { it.replace("\"playlist_count\": 6225", "\"playlist_count\": null") }
        assertEquals(Listing.UNKNOWN, playlist().run { lines.forEach(::add); end(complete = false) }[0].total)
        assertNull(playlist().run { lines.forEach(::add); end(complete = true) }[0].total)
    }

    @Test fun `it ends after 10,000`() {
        val playlist = playlist()
        assertFalse(playlist.full)
        repeat(12_000) { n -> playlist.add(out[0].replace(Regex(""""id": "[^"]*""""), """"id": "$n"""").replace("6225", "12000")) }
        assertTrue(playlist.full)
        val items = playlist.end(complete = true)
        assertEquals(10_000, items.size)
        assertEquals(12_000, items[0].total)
    }

    @Test fun `each part gets its details before it is shown`() {
        val asked = mutableListOf<Int>()
        val items = playlist { part -> asked += part.size; part.map { it.copy(cover = "c") } }.run { out.forEach(::add); end(complete = true) }
        assertEquals(listOf(100, 100, 50), asked)
        assertTrue((parts.flatten() + items).all { it.cover == "c" })
    }

    @Test fun `other output and a line that is cut off do no harm`() {
        val items = playlist().run { (listOf("[youtube:tab] page 1", "", out[0].take(80)) + out.take(2)).forEach(::add); end(complete = true) }
        assertEquals(2, items.size)
    }

    @Test fun `a video by itself is no playlist`() {
        val video = javaClass.getResource("/metadata/youtube.json")!!.readText().replace("\n", "")
        val item = playlist().run { add(video); end(complete = false) }.single()
        assertFalse(item.listed)
        assertNull(item.total)
    }

    private companion object { const val LIST = "https://www.youtube.com/playlist?list=PL" }
}
