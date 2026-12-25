package dev.gaens.ferry.media

import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.mapper.VideoInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The expected picks and sizes come from yt-dlp's own `--simulate` on the same items (2026-12-25). */
class SizeEstimateTest {
    private fun fixture(name: String): MediaInfo {
        val json = javaClass.getResource("/metadata/$name.json")!!.readText()
        return MediaInfo.from(YoutubeDL.objectMapper.readValue(json, VideoInfo::class.java), "$name.com")
    }

    private fun MediaInfo.video(quality: Quality, format: Format = Format.MP4) = SizeEstimate.of(this, Choice(MediaType.VIDEO, quality, format))
    private fun MediaInfo.audio(quality: Quality, format: Format) = SizeEstimate.of(this, Choice(MediaType.AUDIO, quality, format))

    /** The item as it is once the server was asked for the size of each stream, by bitrate. */
    private fun MediaInfo.sized(vararg sizes: Pair<Int, Long>) =
        copy(streams = streams.map { s -> s.copy(size = sizes.toMap()[s.kbps]) })

    @Test fun `mp4 takes h264 and aac streams at the chosen height`() {
        val info = fixture("youtube")
        assertEquals(80_911_999L + 3_449_447, info.video(Quality.Height(1080)))
        assertEquals(26_455_880L + 3_449_447, info.video(Quality.Height(720)))
        assertEquals(14_103_519L + 3_449_447, info.video(Quality.Height(480)))
    }

    @Test fun `mp4 at best goes for the height, then for vp9 before av1`() =
        assertEquals(358_608_461L + 3_449_447, fixture("youtube").video(Quality.Best))

    @Test fun `original takes yt-dlp's best streams of any codec`() {
        val info = fixture("youtube")
        assertEquals(240_334_643L + 3_433_755, info.video(Quality.Best, Format.ORIGINAL))
        assertEquals(9_874_826L + 3_433_755, info.video(Quality.Height(480), Format.ORIGINAL))
    }

    @Test fun `original audio takes the stream at or below the bitrate`() {
        val info = fixture("youtube")
        assertEquals(3_433_755L, info.audio(Quality.Best, Format.ORIGINAL))
        assertEquals(1_628_559L, info.audio(Quality.Bitrate(128), Format.ORIGINAL)) // the best one is 128.9 kbit/s
    }

    @Test fun `mp3 is its bitrate times the duration`() {
        val info = fixture("youtube")
        assertEquals(213L * 320_000 / 8, info.audio(Quality.Bitrate(320), Format.MP3))
        assertEquals(213L * 128_000 / 8, info.audio(Quality.Bitrate(128), Format.MP3))
    }

    @Test fun `without sizes the streams' bitrates and the duration count`() {
        val info = fixture("reddit").copy(duration = 54)
        assertEquals((1955L + 133) * 1000 / 8 * 54, info.video(Quality.Height(720)))
    }

    @Test fun `sizes from the server also give the missing duration`() {
        val reddit = fixture("reddit").sized(1955 to 11_125_483, 1117 to 6_520_025, 133 to 884_488)
        assertEquals(11_125_483L + 884_488, reddit.video(Quality.Best))
        assertEquals(6_520_025L + 884_488, reddit.video(Quality.Height(480)))
        // 54 seconds long
        assertEquals(54.0 * 128_000 / 8, reddit.audio(Quality.Bitrate(128), Format.MP3)!!.toDouble(), 30_000.0)
    }

    @Test fun `nothing known gives no estimate`() {
        val info = fixture("instagram")
        assertNull(info.video(Quality.Best))
        assertNull(info.audio(Quality.Bitrate(192), Format.MP3))
        assertNull(info.copy(streams = emptyList(), duration = 60).video(Quality.Best))
    }

    @Test fun `only the streams that an offered choice needs are asked for`() {
        assertEquals(emptyList<Stream>(), SizeEstimate.unknown(fixture("youtube")))
        assertEquals(setOf(1955, 1117, 133, 67), SizeEstimate.unknown(fixture("reddit")).map { it.kbps }.toSet())
    }
}
