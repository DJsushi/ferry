package dev.gaens.ferry.resolve

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamSizesTest {
    @Test fun `a playlist's own length is no media size`() {
        assertTrue(StreamSizes.isMedia("video/mp4"))
        assertTrue(StreamSizes.isMedia("audio/mp4"))
        for (type in listOf("application/vnd.apple.mpegurl", "audio/x-mpegURL", "application/dash+xml", "text/html", null))
            assertFalse(StreamSizes.isMedia(type))
    }
}
