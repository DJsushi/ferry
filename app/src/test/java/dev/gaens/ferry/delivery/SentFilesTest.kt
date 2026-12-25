package dev.gaens.ferry.delivery

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentFilesTest {
    @get:Rule val folder = TemporaryFolder()

    /** A file without a record is deleted by its date, so that must not be the source's. */
    @Test fun `a sent file is dated when it was sent and gets its name`() {
        val now = 1_800_000_000_000L
        val fetched = folder.newFile("media.mp4").apply { setLastModified(now - 1000 * 3_600_000L) }
        val sent = SentFiles.add(File(folder.root, "sent"), fetched, now) { "Clip.mp4" }
        assertEquals(now, sent.lastModified())
        assertEquals("Clip.mp4", sent.name)
    }
}
