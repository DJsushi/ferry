package dev.gaens.ferry.resolve

import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Stream
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.spotify.YtMusicSong
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReadLinksTest {
    @get:Rule val folder = TemporaryFolder()
    private val dir by lazy { File(folder.root, "links") }
    private val item = MediaItem(
        "https://music.youtube.com/watch?v=a",
        MediaInfo("T", null, "open.spotify.com", true, setOf(720, 1080), "opus", null, 214, listOf(Stream(false, true, null, "none", "opus", 128, 5L, null))),
        SpotifyTrack("T", listOf("A", "B"), null, "1987", 214, null), YtMusicSong("a", "T", listOf("A"), null, 214), id = "spotify x",
    )

    @Test fun `a reading comes back whole, for its own link only`() {
        ReadLinks(dir).put("https://a.com/1", listOf(item, item.copy(id = "other")))
        assertEquals(listOf(item, item.copy(id = "other")), ReadLinks(dir).get("https://a.com/1"))
        assertNull(ReadLinks(dir).get("https://a.com/2"))
    }

    @Test fun `a reading that cannot be understood counts as none`() {
        ReadLinks(dir).put("https://a.com/1", listOf(item))
        dir.listFiles()!!.single().writeText("from another version")
        assertNull(ReadLinks(dir).get("https://a.com/1"))
    }

    @Test fun `old readings go`() {
        val links = ReadLinks(dir)
        links.put("https://a.com/old", listOf(item))
        dir.listFiles()!!.single().setLastModified(1_000)
        links.put("https://a.com/new", listOf(item))
        links.deleteOlderThan(2_000)
        assertNull(links.get("https://a.com/old"))
        assertEquals(listOf(item), links.get("https://a.com/new"))
    }
}
