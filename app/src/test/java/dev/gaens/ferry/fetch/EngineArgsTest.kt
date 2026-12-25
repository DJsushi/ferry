package dev.gaens.ferry.fetch

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType.AUDIO
import dev.gaens.ferry.media.MediaType.VIDEO
import dev.gaens.ferry.media.Quality
import org.junit.Assert.assertEquals
import org.junit.Test

class EngineArgsTest {
    private val tags = listOf("--embed-metadata", "--embed-thumbnail")

    @Test fun `video 720p mp4 prefers h264 and aac so the merge is a remux`() = assertEquals(
        listOf("-f", "bv*+ba/b", "-S", "res:720,vcodec:h264,acodec:m4a", "--merge-output-format", "mp4", "--remux-video", "mp4"),
        EngineArgs.of(Choice(VIDEO, Quality.Height(720), Format.MP4)),
    )

    @Test fun `video best mp4 takes the largest picture first`() = assertEquals(
        listOf("-f", "bv*+ba/b", "-S", "res,vcodec:h264,acodec:m4a", "--merge-output-format", "mp4", "--remux-video", "mp4"),
        EngineArgs.of(Choice(VIDEO, Quality.Best, Format.MP4)),
    )

    @Test fun `video original keeps the native container`() {
        assertEquals(listOf("-f", "bv*+ba/b", "-S", "res:480"), EngineArgs.of(Choice(VIDEO, Quality.Height(480), Format.ORIGINAL)))
        assertEquals(listOf("-f", "bv*+ba/b"), EngineArgs.of(Choice(VIDEO, Quality.Best, Format.ORIGINAL)))
    }

    @Test fun `audio mp3 at a bitrate converts at that bitrate`() = assertEquals(
        listOf("-f", "ba/b", "-x", "--audio-format", "mp3", "--audio-quality", "192K") + tags,
        EngineArgs.of(Choice(AUDIO, Quality.Bitrate(192), Format.MP3)),
    )

    @Test fun `audio mp3 best uses the best vbr setting`() = assertEquals(
        listOf("-f", "ba/b", "-x", "--audio-format", "mp3", "--audio-quality", "0") + tags,
        EngineArgs.of(Choice(AUDIO, Quality.Best, Format.MP3)),
    )

    @Test fun `audio original extracts without converting`() {
        assertEquals(listOf("-f", "ba/b", "-x") + tags, EngineArgs.of(Choice(AUDIO, Quality.Best, Format.ORIGINAL)))
        assertEquals(
            listOf("-f", "ba/b", "-S", "abr:128", "-x") + tags,
            EngineArgs.of(Choice(AUDIO, Quality.Bitrate(128), Format.ORIGINAL)),
        )
    }
}
