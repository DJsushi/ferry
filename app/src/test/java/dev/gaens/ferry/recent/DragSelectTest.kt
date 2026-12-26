package dev.gaens.ferry.recent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DragSelectTest {
    private val rows = listOf("1", "2", "3", "4", "5", "6")
    private fun drag(to: String, before: List<String> = emptyList(), rows: List<String> = this.rows) = dragged(rows, before, "3", to)?.sorted()

    @Test fun `dragging down selects all rows to the finger`() = assertEquals(listOf("3", "4", "5"), drag("5"))

    @Test fun `dragging back takes rows out again`() = assertEquals(listOf("3", "4"), drag("4"))

    @Test fun `dragging past the start selects the other way`() = assertEquals(listOf("2", "3"), drag("2"))

    @Test fun `at the start only that row is selected`() = assertEquals(listOf("3"), drag("3"))

    @Test fun `rows selected before stay selected, and only once`() {
        assertEquals(listOf("3", "4", "5", "6"), drag("6", before = listOf("5")))
        assertEquals(listOf("3", "5"), drag("3", before = listOf("5")))
    }

    @Test fun `a new row on top does not move the start`() = assertEquals(listOf("3", "4"), drag("4", rows = listOf("0") + rows))

    @Test fun `without the first row nothing changes any more`() = assertNull(drag("5", rows = rows - "3"))
}
