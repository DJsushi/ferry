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

    @Test fun `from a selected row the drag deselects`() {
        assertEquals(listOf("1", "6"), drag("5", before = listOf("1", "3", "4", "6")))
        assertEquals(listOf("1", "4", "6"), drag("3", before = listOf("1", "3", "4", "6")))
        assertEquals(listOf("4", "6"), drag("1", before = listOf("1", "3", "4", "6")))
    }

    @Test fun `a new row on top does not move the start`() = assertEquals(listOf("3", "4"), drag("4", rows = listOf("0") + rows))

    @Test fun `without the first row nothing changes any more`() = assertNull(drag("5", rows = rows - "3"))

    /** For a list 1000 high, with 100 at each end in which it scrolls. */
    private fun speed(start: Float, finger: Float) = edgeSpeed(start, finger, 1000f, 100f)

    @Test fun `away from the edges the list stands still`() {
        assertEquals(0f, speed(500f, 100f), 0f)
        assertEquals(0f, speed(500f, 900f), 0f)
    }

    @Test fun `the nearer to an edge, the faster the list scrolls that way`() {
        assertEquals(0.25f, speed(500f, 925f), 0f)
        assertEquals(1f, speed(500f, 1000f), 0f)
        assertEquals(-0.25f, speed(500f, 75f), 0f)
        assertEquals(-1f, speed(500f, 0f), 0f)
    }

    @Test fun `beyond an edge it gets no faster`() {
        assertEquals(1f, speed(500f, 1300f), 0f)
        assertEquals(-1f, speed(500f, -300f), 0f)
    }

    @Test fun `a drag that starts at an edge and leads away from it does not scroll`() {
        assertEquals(0f, speed(990f, 950f), 0f)
        assertEquals(0f, speed(10f, 50f), 0f)
        assertEquals(0.5f, speed(910f, 950f), 0f)
    }
}
