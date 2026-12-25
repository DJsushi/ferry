package dev.gaens.ferry.media

import org.junit.Assert.assertEquals
import org.junit.Test

class FitTest {
    private fun info(vararg heights: Int, site: String = "reddit.com") = MediaInfo(
        title = "t", thumbnail = null, site = site, hasVideo = heights.isNotEmpty(),
        heights = heights.toSet(), audioCodec = "opus", videoCodec = null,
    )
    private fun video(quality: Quality, format: Format = Format.MP4) = Choice(MediaType.VIDEO, quality, format)

    @Test fun `an available choice stays as stored`() {
        val stored = video(Quality.Height(720), Format.ORIGINAL)
        assertEquals(stored, Options.fit(stored, info(360, 720, 1080)))
        assertEquals(video(Quality.Best), Options.fit(video(Quality.Best), info(240)))
    }

    @Test fun `stored 1080p on a 720p item gives 720p`() =
        assertEquals(video(Quality.Height(720)), Options.fit(video(Quality.Height(1080)), info(360, 720)))

    @Test fun `an item below every offered height gives its only quality`() =
        assertEquals(video(Quality.Best), Options.fit(video(Quality.Height(480)), info(240)))

    @Test fun `stored video on an audio-only item gives its best audio`() {
        assertEquals(Choice(MediaType.AUDIO, Quality.Best, Format.MP3), Options.fit(video(Quality.Height(720)), info()))
        assertEquals(Choice(MediaType.AUDIO, Quality.Best, Format.ORIGINAL), Options.fit(video(Quality.Best, Format.ORIGINAL), info()))
    }

    @Test fun `stored audio always fits`() {
        val stored = Choice(MediaType.AUDIO, Quality.Bitrate(192), Format.MP3)
        assertEquals(stored, Options.fit(stored, info(720)))
        assertEquals(stored, Options.fit(stored, info()))
    }
}
