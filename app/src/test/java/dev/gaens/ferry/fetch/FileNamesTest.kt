package dev.gaens.ferry.fetch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNamesTest {
    private fun name(title: String, artist: String? = null, ext: String = "mp3", taken: Set<String> = emptySet()) =
        FileNames.of(title, artist, ext) { it in taken }

    @Test fun `slash in the title is replaced`() =
        assertEquals("AC_DC - Back In Black.mp3", name("AC/DC - Back In Black"))

    @Test fun `audio gets the artist in front`() =
        assertEquals("Rick Astley - Never Gonna Give You Up.mp3", name("Never Gonna Give You Up", "Rick Astley"))

    @Test fun `artist is not repeated when the title already starts with it`() =
        assertEquals("Rick Astley - Never Gonna Give You Up.mp3", name("Rick Astley - Never Gonna Give You Up", "Rick Astley"))

    @Test fun `duplicate title gets a number instead of replacing the file`() {
        assertEquals("Song (2).mp3", name("Song", taken = setOf("Song.mp3")))
        assertEquals("Song (3).mp3", name("Song", taken = setOf("Song.mp3", "Song (2).mp3")))
    }

    @Test fun `every character not allowed in file names is replaced`() =
        assertEquals("a_b_c_d_e_f_g_h_i_j.mp4", name("a\\b:c*d?e\"f<g>h|i\u0007j", ext = "mp4"))

    @Test fun `surrounding spaces and trailing dots are dropped`() =
        assertEquals("What.mp4", name("  What . ", ext = "mp4"))

    @Test fun `blank title falls back to Ferry`() = assertEquals("Ferry.mp4", name("   ", ext = "mp4"))

    @Test fun `long title is cut to 255 bytes without splitting a character`() {
        val result = name("紅".repeat(200), ext = "opus", taken = setOf())
        assertTrue(result.toByteArray().size <= 255)
        assertTrue(result.endsWith("紅.opus"))
    }

    @Test fun `number still fits after cutting a long title`() {
        val first = name("a".repeat(300))
        val second = name("a".repeat(300), taken = setOf(first))
        assertTrue(second.endsWith(" (2).mp3"))
        assertTrue(second.toByteArray().size <= 255)
    }

    /** yt-dlp ends the artist it writes with a line break, also when there is none. */
    @Test fun `a line break around the artist is no part of it`() {
        assertEquals("Title.mp3", FileNames.of("Title", "\n", "mp3") { false })
        assertEquals("Artist - Title.mp3", FileNames.of("Title", "Artist\n", "mp3") { false })
    }
}
