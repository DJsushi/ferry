package dev.gaens.ferry.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {
    private val songs = listOf(
        "Midnight Parade" to "Paper Lanterns", "Golden Tide" to "Mira Holt", "Slow Rivers" to "Mira Holt", "Halo" to "Beyoncé",
        "Love Letters" to "Otto & June", "Live Forever" to "Beyond Blue", "Don't Go" to "The Night Ferries", "Glo\u0301ria (Ao Vivo)" to null,
    )

    /** The found titles, with the matched parts of title and artist in brackets. */
    private fun find(query: String, items: List<Pair<String, String?>> = songs): List<String> = Search(items.map { (title, artist) -> listOf(title, artist.orEmpty()) }).find(query).map { (i, parts) ->
        fun mark(text: String, parts: List<IntRange>) = text.indices.joinToString("") { at ->
            (if (parts.any { it.first == at }) "[" else "") + text[at] + if (parts.any { it.last == at }) "]" else ""
        }
        listOfNotNull(mark(items[i].first, parts[0]), items[i].second?.let { mark(it, parts[1]) }).joinToString(" / ")
    }

    @Test fun `case and accents do not matter`() {
        assertEquals(listOf("Halo / [Beyoncé]"), find("beyonce"))
        assertEquals(listOf("Halo / [Beyoncé]"), find("BEYONCÉ"))
        assertEquals(listOf("[Glo\u0301ria] (Ao Vivo)"), find("gloria"))
    }

    @Test fun `each word in the title or the artist`() {
        assertEquals(listOf("Golden [Tide] / [Mira] Holt"), find("tide mira"))
        assertEquals(listOf("Golden Tide / [Mira] Holt", "Slow Rivers / [Mira] Holt"), find("mira"))
    }

    @Test fun `inside a word`() = assertEquals(listOf("Mid[night] Parade / Paper Lanterns", "Don't Go / The [Night] Ferries"), find("night"))

    @Test fun `punctuation does not matter`() {
        assertEquals(listOf("[Don't] Go / The Night Ferries"), find("dont"))
        assertEquals(listOf("[Don't] Go / The Night Ferries"), find("don’t"))
        assertEquals(listOf("Love Letters / [Otto] & [June]"), find("otto, june"))
    }

    @Test fun `small typos are forgiven`() {
        for (typed in listOf("midnigth", "midnght", "midnoght", "middnight", "midngiht")) assertEquals(typed, listOf("[Midnight] Parade / Paper Lanterns"), find(typed))
        assertEquals("two from eight letters on", listOf("Midnight Parade / Paper [Lanterns]"), find("lamterms"))
        assertEquals("while still typing", listOf("Midnight Parade / Paper [Lante]rns"), find("lamte"))
    }

    @Test fun `more typos are not`() {
        assertEquals("two in six letters", emptyList<String>(), find("goldmm"))
        assertEquals("three in eight", emptyList<String>(), find("mxdnxgxt"))
        assertEquals("one in three", emptyList<String>(), find("hxl"))
        assertEquals("only at the start of a word", emptyList<String>(), find("rxde"))
    }

    @Test fun `typos count only when nothing matches exactly`() {
        assertEquals(listOf("[Love] Letters / Otto & June"), find("love"))
        assertEquals(listOf("[Live] Forever / Beyond Blue"), find("love", songs.filter { "Love" !in it.first }))
    }

    @Test fun `nothing typed keeps everything, unmarked`() {
        for (typed in listOf("", "  ", "!")) assertEquals(songs.size, find(typed).size)
        assertEquals("Halo / Beyoncé", find("")[3])
    }

    @Test fun `no find`() = assertEquals(emptyList<String>(), find("zebra"))

    @Test fun `letters that take two chars keep the places right`() =
        assertEquals(listOf("🎵🎵 [Halo] 𝐇ey"), find("halo", listOf("🎵🎵 Halo 𝐇ey" to null)))

    /** Title, artist, title of the post and site. */
    private val entries = listOf(
        listOf("Boats at dawn", "", "Harbour towns by natgeo", "instagram.com", "Instagram"),
        listOf("Harbour Lights", "Mira Holt", "Songs for the ferry", "open.spotify.com", "Spotify"),
        listOf("Rain", "", "", "reddit.com", "Reddit"),
    )
    private fun entries(query: String) = Search(entries).find(query)

    @Test fun `the words may stand in different texts, in any order`() {
        assertEquals(setOf(0), entries("natgeo boats").keys)
        assertEquals(setOf(0), entries("instagram natgeo").keys)
        assertEquals(setOf(1), entries("spotify harbour ferry holt").keys)
        assertEquals(setOf(0, 1), entries("harbour").keys)
        assertEquals(setOf(2), entries("reddit.com").keys)
        assertEquals("each word must be somewhere", emptySet<Int>(), entries("natgeo spotify").keys)
    }

    @Test fun `each text gets its own marks`() = assertEquals(
        mapOf(1 to listOf(listOf(0..6), listOf(5..8), emptyList(), listOf(5..11), listOf(0..6))), entries("holt spotify harbour"),
    )

    @Test fun `a typo in one text is forgiven, but not beside an exact find elsewhere`() {
        assertEquals(setOf(0, 1), entries("harbor").keys)
        assertEquals(setOf(0), entries("natgeo harbor").keys)
        assertEquals(setOf(2), Search(entries + listOf(listOf("Harbor", "", "", "", ""))).find("rain").keys)
        assertEquals(setOf(3), Search(entries + listOf(listOf("Harbor", "", "", "", ""))).find("harbor").keys)
    }

    @Test fun `a search made from an earlier one finds the same, also in what is new`() {
        val new = entries + listOf(listOf("Harbor", "", "", "", ""))
        assertEquals(Search(new).find("rain"), Search(new, Search(entries)).find("rain"))
        assertEquals(setOf(3), Search(new, Search(entries)).find("harbor").keys)
    }
}
