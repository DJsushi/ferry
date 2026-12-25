package dev.gaens.ferry.delivery

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SentFilesTest {
    @get:Rule val folder = TemporaryFolder()
    private val hour = 3_600_000L
    private val now = 1_800_000_000_000L

    private fun file(name: String, ageHours: Long) =
        folder.newFile(name).apply { setLastModified(now - ageHours * hour) }

    @Test fun `only files older than 24 hours are deleted`() {
        file("new.mp4", 0); file("yesterday.mp4", 23); file("old.mp4", 25); file("ancient.mp3", 24 * 30)
        SentFiles.deleteOld(folder.root, now)
        assertEquals(setOf("new.mp4", "yesterday.mp4"), folder.root.list()!!.toSet())
    }

    @Test fun `a missing folder is fine`() = SentFiles.deleteOld(File(folder.root, "none"), now)

    @Test fun `a sent file counts from when it was sent, not from its source's date`() {
        val fetched = folder.newFile("media.mp4").apply { setLastModified(now - 1000 * hour) }
        val sent = SentFiles.add(File(folder.root, "sent"), fetched, now) { "Clip.mp4" }
        SentFiles.deleteOld(sent.parentFile!!, now)
        assertTrue(sent.exists())
        assertEquals("Clip.mp4", sent.name)
    }
}
