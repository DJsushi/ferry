package dev.gaens.ferry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineVersionTest {
    @Test fun `the newest version is where GitHub's link to it leads`() {
        assertEquals("2026.12.12", Engine.versionIn("https://github.com/yt-dlp/yt-dlp/releases/tag/2026.12.12"))
        assertNull(Engine.versionIn("https://github.com/login"))
        assertNull(Engine.versionIn(null))
    }

    @Test fun `versions are dates, some with a number for the day`() {
        assertTrue(Engine.isNewer("2026.12.12", "2026.11.30"))
        assertTrue(Engine.isNewer("2026.12.12.1", "2026.12.12"))
        assertFalse(Engine.isNewer("2026.12.12", "2026.12.12"))
        assertFalse(Engine.isNewer("2026.12.12", "2026.12.20.233005")) // a nightly build
    }
}
