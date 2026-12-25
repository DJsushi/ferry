package dev.gaens.ferry.media

import dev.gaens.ferry.media.Format.MP3
import dev.gaens.ferry.media.Format.MP4
import dev.gaens.ferry.media.Format.ORIGINAL
import dev.gaens.ferry.media.MediaType.AUDIO
import dev.gaens.ferry.media.MediaType.VIDEO
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QualityLossTest {
    private fun info(audioCodec: String?) = MediaInfo("t", null, "youtube.com", true, setOf(720), audioCodec, "vp9")
    private fun loses(audioCodec: String?, choice: Choice) = Options.losesQuality(info(audioCodec), choice)

    @Test fun `mp3 from opus warns`() = assertTrue(loses("opus", Choice(AUDIO, Quality.Best, MP3)))
    @Test fun `mp3 from aac warns`() = assertTrue(loses("mp4a.40.2", Choice(AUDIO, Quality.Bitrate(192), MP3)))
    @Test fun `mp3 from mp3 warns`() = assertTrue(loses("mp3", Choice(AUDIO, Quality.Bitrate(128), MP3)))

    @Test fun `original never warns`() {
        for (codec in listOf("opus", "mp4a.40.2", "flac", null)) {
            assertFalse(loses(codec, Choice(AUDIO, Quality.Best, ORIGINAL)))
            assertFalse(loses(codec, Choice(VIDEO, Quality.Height(720), ORIGINAL)))
        }
    }

    @Test fun `mp3 from lossless does not warn`() {
        assertFalse(loses("flac", Choice(AUDIO, Quality.Best, MP3)))
        assertFalse(loses("alac", Choice(AUDIO, Quality.Best, MP3)))
    }

    @Test fun `unknown source does not warn`() = assertFalse(loses(null, Choice(AUDIO, Quality.Best, MP3)))

    @Test fun `mp4 is a remux and does not warn`() = assertFalse(loses("opus", Choice(VIDEO, Quality.Best, MP4)))
}
