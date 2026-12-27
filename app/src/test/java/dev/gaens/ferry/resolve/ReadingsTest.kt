package dev.gaens.ferry.resolve

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReadingsTest {
    @get:Rule val folder = TemporaryFolder()
    private var now = 1_000_000_000_000L
    private val readings by lazy { Readings(folder.root) { now } }

    @Test fun `a fresh reading is kept for an hour`() {
        readings.put(URL, """{"_type": "video", "id": "1"}""")
        now += 59 * 60_000
        assertEquals("1", readings.get(URL, 1)!!["id"].asText())
        now += 2 * 60_000
        assertNull(readings.get(URL, 1))
    }

    @Test fun `each video of a post has its own, among other lines`() {
        readings.put(URL, "[x] Dumping\nQUJD\n" + """{"id": "a", "playlist_index": 1}""" + "\n" + """{"id": "b", "playlist_index": 2}""")
        assertEquals("a", readings.get(URL, 1)!!["id"].asText())
        assertEquals("b", readings.get(URL, 2)!!["id"].asText())
        assertNull(readings.get(URL, 3))
        assertNull(readings.get("https://x.com/other", 1))
    }

    @Test fun `an item that a playlist only lists has none`() {
        for (type in listOf("url", "url_transparent")) readings.put(URL, """{"_type": "$type", "id": "1"}""")
        assertNull(readings.get(URL, 1))
    }

    @Test fun `a file that is no json counts as none`() {
        readings.put(URL, """{"id": "1"}""")
        folder.root.listFiles()!!.single().writeText("{")
        assertNull(readings.get(URL, 1))
    }

    @Test fun `old ones are deleted`() {
        readings.put(URL, """{"id": "1"}""")
        now += 61 * 60_000
        readings.put("https://x.com/new", """{"id": "2"}""")
        readings.deleteOld()
        assertEquals(1, folder.root.list()!!.size)
    }

    private companion object { const val URL = "https://x.com/a/status/1" }
}
