package dev.gaens.ferry.resolve

import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.mapper.VideoInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The extractors and ids are what yt-dlp gave for real links on 2026-12-25. */
class ItemIdTest {
    private fun id(url: String, extractor: String, id: String) =
        Resolver.itemId(url, YoutubeDL.objectMapper.readValue("""{"extractor":"$extractor","id":"$id"}""", VideoInfo::class.java))

    @Test fun `two forms of a youtube link are one item`() =
        assertEquals(id("https://youtu.be/dQw4w9WgXcQ", "youtube", "dQw4w9WgXcQ"), id("https://www.youtube.com/watch?v=dQw4w9WgXcQ", "youtube", "dQw4w9WgXcQ"))

    @Test fun `two reddit videos are two items though yt-dlp names them alike`() =
        assertNotEquals(id("https://v.redd.it/a/DASHPlaylist.mpd", "generic", "DASHPlaylist"), id("https://v.redd.it/b/DASHPlaylist.mpd", "generic", "DASHPlaylist"))
}
