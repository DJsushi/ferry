package dev.gaens.ferry.resolve.soundcloud

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/** On what yt-dlp 2026.12.12 printed for a real set and what SoundCloud told about its tracks, shortened. */
@RunWith(AndroidJUnit4::class)
class SoundCloudSetTest {
    @get:Rule val folder = TemporaryFolder()
    private fun file(name: String) = javaClass.getResource("/items/$name")!!.readText()
    private val out = file("soundcloud_set.txt")
    private val listed = Listing.parse(out, SET, "soundcloud.com")

    @Test fun `each track has its own address and the id it has when shared by itself`() {
        assertEquals(6, listed.size)
        assertTrue(listed.all { it.listed && !it.info.hasVideo })
        assertEquals("https://soundcloud.com/the-concept-band/world-on-fire-1", listed[0].url)
        assertEquals("The Royal Concept EP", listed[0].post)
        val alone = Listing.parse(file("soundcloud_preview.txt"), listed[0].url, "soundcloud.com").single()
        assertEquals(alone.id, listed[0].id)
    }

    @Test fun `titles, covers, lengths and previews, in the set's order`() {
        val asked = mutableListOf<String>()
        val items = SoundCloudSet.add("abc123", listed) { asked += it; file("soundcloud_tracks.json") }
        assertEquals(listOf("https://api-v2.soundcloud.com/tracks?ids=75206121,47127625,47127627,30510138,47127629,47127631&client_id=abc123"), asked)
        assertEquals(
            listOf("World On Fire (Re-Mastered)", "The Royal Concept - Gimme Twice", "Goldrushed (Re-Mastered)", "D-D-Dance", "In The End", "Knocked Up"),
            items.map { it.info.title },
        )
        assertEquals(listOf(30, 205, 30, 219, 30, 221), items.map { it.info.duration })
        assertEquals(listOf(true, false, true, false, true, false), items.map { it.info.preview })
        assertEquals("https://i1.sndcdn.com/artworks-acRKqXJcJGVN-0-t300x300.jpg", items[0].info.thumbnail)
        assertEquals(listed.map { it.id to it.url }, items.map { it.id to it.url })
    }

    @Test fun `without an answer the names come from the addresses`() {
        for (items in listOf(
            SoundCloudSet.add("abc123", listed) { throw IOException("no") },
            SoundCloudSet.add("abc123", listed) { "<html>" },
            SoundCloudSet.add("abc123", listed) { """{"errors": []}""" },
            SoundCloudSet.add(null, listed) { error("no client id to ask with") },
        )) {
            assertEquals("world on fire 1", items[0].info.title)
            assertNull(items[0].info.thumbnail)
            assertEquals(6, items.size)
        }
    }

    @Test fun `a track missing in the answer keeps the name from its address`() {
        val items = SoundCloudSet.add("abc123", listed) { """[{"id": 47127625, "title": "Gimme Twice", "artwork_url": null, "duration": 205193, "policy": "ALLOW"}]""" }
        assertEquals(listOf("world on fire 1", "Gimme Twice"), items.take(2).map { it.info.title })
        assertNull(items[1].info.thumbnail)
        assertNotNull(items[1].info.duration)
    }

    @Test fun `a long set is asked for in parts, and one part that fails spoils no other`() {
        val many = (1..120).map { listed[0].copy(id = "soundcloud $it") }
        val asked = mutableListOf<Int>()
        val items = SoundCloudSet.add("abc123", many) { address ->
            val ids = address.substringAfter("ids=").substringBefore("&").split(",")
            asked += ids.size
            if (asked.size == 2) throw IOException("no")
            ids.joinToString(",", "[", "]") { """{"id": $it, "title": "T$it"}""" }
        }
        assertEquals(listOf(50, 50, 20), asked)
        assertEquals(listOf("T1", "T50", "world on fire 1", "T101", "T120"), listOf(0, 49, 50, 100, 119).map { items[it].info.title })
    }

    @Test fun `the client id is where yt-dlp keeps it`() {
        assertNull(SoundCloudSet.clientId(folder.root))
        File(folder.root, "soundcloud").mkdir()
        val file = File(folder.root, "soundcloud/client_id.json")
        file.writeText("""{"yt-dlp_version": "2026.12.12", "data": "abc123"}""")
        assertEquals("abc123", SoundCloudSet.clientId(folder.root))
        file.writeText("""{"yt-dlp_version": "2026.12.12", "data": null}""")
        assertNull(SoundCloudSet.clientId(folder.root))
        file.writeText("{")
        assertNull(SoundCloudSet.clientId(folder.root))
    }

    @Test fun `a single track asks for nothing`() {
        val track: List<MediaItem> = Listing.parse(file("soundcloud_track.txt"), "https://soundcloud.com/a/b", "soundcloud.com")
        assertEquals(track, SoundCloudSet.add("abc123", track) { error("asked") })
    }

    private companion object {
        const val SET = "https://soundcloud.com/the-concept-band/sets/the-royal-concept-ep"
    }
}
