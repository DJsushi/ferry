package dev.gaens.ferry.media

import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.mapper.VideoInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaInfoTest {
    private fun fixture(name: String, site: String): MediaInfo {
        val json = javaClass.getResource("/metadata/$name.json")!!.readText()
        return MediaInfo.from(YoutubeDL.objectMapper.readValue(json, VideoInfo::class.java), site)
    }

    @Test fun youtube() {
        val info = fixture("youtube", "youtube.com")
        assertEquals("Rick Astley - Never Gonna Give You Up (Official Video) (4K Remaster)", info.title)
        assertTrue(info.thumbnail!!.startsWith("https://i.ytimg.com/"))
        assertEquals("youtube.com", info.site)
        assertTrue(info.hasVideo)
        assertTrue(info.heights.containsAll(setOf(480, 720, 1080, 2160)))
        assertEquals("opus", info.audioCodec)
        assertEquals("vp09.00.50.08", info.videoCodec) // highest-bitrate 2160p stream
    }

    @Test fun `instagram portrait reel counts its short side`() {
        val info = fixture("instagram", "instagram.com")
        assertTrue(info.hasVideo)
        assertEquals(720, info.heights.max())
        assertEquals("mp4a.40.5", info.audioCodec)
        assertTrue(info.videoCodec!!.startsWith("avc1"))
    }

    @Test fun `reddit dash manifest has separate video and audio`() {
        val info = fixture("reddit", "reddit.com")
        assertTrue(info.hasVideo)
        assertEquals(setOf(220, 270, 360, 480, 720), info.heights)
        assertEquals("mp4a.40.2", info.audioCodec)
        assertEquals("avc1.4d401f", info.videoCodec)
    }
}
