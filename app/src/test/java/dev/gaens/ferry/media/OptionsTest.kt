package dev.gaens.ferry.media

import dev.gaens.ferry.media.Format.MP3
import dev.gaens.ferry.media.Format.MP4
import dev.gaens.ferry.media.Format.ORIGINAL
import dev.gaens.ferry.media.MediaType.AUDIO
import dev.gaens.ferry.media.MediaType.VIDEO
import org.junit.Assert.assertEquals
import org.junit.Test

class OptionsTest {
    private fun info(site: String, hasVideo: Boolean = true, heights: Set<Int> = setOf(360, 480, 720, 1080)) =
        MediaInfo("t", null, site, hasVideo, if (hasVideo) heights else emptySet(), "opus", null)

    @Test fun `instagram video post preselects video and offers audio`() {
        val offer = Options.offer(info("instagram.com"))
        assertEquals(listOf(VIDEO, AUDIO), offer.types)
        assertEquals(Choice(VIDEO, Quality.Best, MP4), offer.initial)
    }

    @Test fun `spotify track selects audio and offers no video`() {
        val offer = Options.offer(info("open.spotify.com", hasVideo = true))
        assertEquals(listOf(AUDIO), offer.types)
        assertEquals(Choice(AUDIO, Quality.Best, MP3), offer.initial)
    }

    @Test fun `youtube music preselects audio but offers video when there is one`() {
        val offer = Options.offer(info("music.youtube.com"))
        assertEquals(listOf(AUDIO, VIDEO), offer.types)
        assertEquals(AUDIO, offer.initial.type)
    }

    @Test fun `item without video offers audio only`() {
        val offer = Options.offer(info("soundcloud.com", hasVideo = false))
        assertEquals(listOf(AUDIO), offer.types)
        assertEquals(AUDIO, offer.initial.type)
    }

    @Test fun `low-resolution source offers best, 720p and 480p, not 1080p`() {
        val offer = Options.offer(info("youtube.com", heights = setOf(240, 360, 480, 720)))
        assertEquals(listOf(Quality.Best, Quality.Height(720), Quality.Height(480)), offer.qualities(VIDEO))
    }

    @Test fun `full-resolution source offers all three heights`() {
        val offer = Options.offer(info("youtube.com", heights = setOf(480, 720, 1080, 2160)))
        assertEquals(listOf(Quality.Best, Quality.Height(1080), Quality.Height(720), Quality.Height(480)),
            offer.qualities(VIDEO))
    }

    @Test fun `tiny source offers only best`() {
        assertEquals(listOf(Quality.Best), Options.offer(info("x.com", heights = setOf(240, 360))).qualities(VIDEO))
    }

    @Test fun `audio offers best and three bitrates`() {
        assertEquals(listOf(Quality.Best, Quality.Bitrate(320), Quality.Bitrate(192), Quality.Bitrate(128)),
            Options.offer(info("youtube.com")).qualities(AUDIO))
    }

    @Test fun `formats per type with converted format first`() {
        val offer = Options.offer(info("youtube.com"))
        assertEquals(listOf(MP3, ORIGINAL), offer.formats(AUDIO))
        assertEquals(listOf(MP4, ORIGINAL), offer.formats(VIDEO))
    }

    @Test fun `switching type resets to that type's defaults`() {
        assertEquals(Choice(AUDIO, Quality.Best, MP3), Options.defaultFor(AUDIO))
        assertEquals(Choice(VIDEO, Quality.Best, MP4), Options.defaultFor(VIDEO))
    }
}
