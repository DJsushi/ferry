package dev.gaens.ferry.ui

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** One pixel is one dp here. */
class DateScrollTest {
    private val zone = TimeZone.getDefault()

    @Before fun prague() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Prague"))

    @After fun back() = TimeZone.setDefault(zone)

    private fun at(day: String) = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).parse("$day 12:00")!!.time
    private fun text(time: Long?, pattern: String = "yyyy-MM-dd") = time?.let { SimpleDateFormat(pattern, Locale.ROOT).format(it) }

    /** A header for each month, and a row for each of the [days], which are its key and its date. */
    private fun items(days: List<String>) = days.groupBy { it.take(7) }.flatMap { (month, days) -> listOf(DateItem(month, ItemKind.HEADER)) + days.map { DateItem(it, ItemKind.ROW, at(it)) } }
    private fun items(vararg days: String) = items(days.asList())
    private fun places(items: List<DateItem>, running: Int = ROW) = Places(items, HEADER, ROW, running)
    /** The last [count] days before 2027, or each so many days one. */
    private fun days(count: Int, each: Int = 1) = List(count) { text(at("2026-12-31") - it * each * 86_400_000L)!! }

    // Places

    /** Headers at 0, 3 and 5 with 2, 1 and 3 rows. */
    private val few = places(items("2026-12-02", "2026-12-01", "2026-11-05", "2026-09-03", "2026-09-02", "2026-09-01"))

    @Test fun `each row has its place, and each place its row`() {
        assertEquals(listOf(0, 34, 90, 146, 180, 236, 270, 326, 382), (0..8).map { few.of(it, 0) })
        for (index in 0..8) assertEquals(index to 0, few.at(few.of(index, 0)))
        for (place in 0 until few.height) few.at(place).let { (index, offset) -> assertEquals(place, few.of(index, offset)) }
    }

    @Test fun `the list starts with its first header and ends with its last row`() {
        assertEquals(438, few.height)
        assertEquals(0 to 0, few.at(0))
        assertEquals(8 to 55, few.at(437))
        // What follows the rows.
        assertEquals(9 to 5, few.at(443))
        assertEquals(443, few.of(9, 5))
    }

    @Test fun `running rows count with their own height`() {
        val places = places(listOf(DateItem("running", ItemKind.HEADER), DateItem("a", ItemKind.RUNNING), DateItem("b", ItemKind.RUNNING)) + items("2026-12-02"), running = 64)
        assertEquals(listOf(0, 34, 98, 162, 196), (0..4).map { places.of(it, 0) })
        assertEquals(2 to 63, places.at(161))
    }

    @Test fun `the time is that of the topmost row below the header`() {
        assertEquals("2026-12-02", text(few.time(0)))
        assertEquals("2026-12-02", text(few.time(55)))
        assertEquals("2026-12-01", text(few.time(56)))
        assertEquals("2026-11-05", text(few.time(146)))
        assertEquals("2026-09-01", text(few.time(9999)))
    }

    @Test fun `rows without a date have that of the first row with one`() {
        val running = listOf(DateItem("running", ItemKind.HEADER), DateItem("a", ItemKind.RUNNING))
        assertEquals("2026-12-02", text(places(running + items("2026-12-02")).time(0)))
        assertNull(places(running).time(0))
    }

    @Test fun `rows that come or go leave the topmost one where it is`() {
        val before = places(items(days(100)))
        val place = before.of(60, 13)
        val after = places(listOf(DateItem("running", ItemKind.HEADER), DateItem("a", ItemKind.RUNNING)) + items(days(100)))
        assertEquals(place + HEADER + ROW, before.moved(place, after))
        assertEquals(place, after.moved(place + HEADER + ROW, before))
        assertEquals(after.height + 7, before.moved(before.height + 7, after))
    }

    @Test fun `without the topmost row the next one takes its place`() {
        val after = places(items("2026-12-02", "2026-09-02", "2026-09-01"))
        assertEquals(after.of(2, 0), few.moved(few.of(4, 20), after)) // its header went too, so that of September comes next
        assertEquals(after.of(3, 0), few.moved(few.of(6, 20), after))
        assertEquals(places(items("2026-12-02")).height, few.moved(few.of(8, 0), places(items("2026-12-02"))))
    }

    // Scales

    private fun scale(size: Int, y: Float, place: Float, end: Float = END) = Scale(size, y, place, TOP, BOTTOM, end)

    @Test fun `at the small scale the height of a row moves the list by three rows`() {
        val scale = scale(0, y = 300f, place = 5000f)
        assertEquals(5000f + 3 * ROW, scale.place(300f + ROW), 0.01f)
        assertEquals(5000f - 3 * ROW, scale.place(300f - ROW), 0.01f)
    }

    @Test fun `at the large scale both ends can be reached from anywhere`() {
        for (y in listOf(100.5f, 101f, 300f, 599f, 599.5f)) scale(2, y, 5000f).let {
            assertEquals(0f, it.place(TOP), 1f)
            assertEquals(END, it.place(BOTTOM), 1f)
        }
        // Little is left: the large scale is no slower than the small one.
        assertEquals(END, scale(2, 110f, END - 10).place(BOTTOM), 0f)
    }

    @Test fun `the medium scale is the middle of the other two, as a ratio`() {
        val moved = (0..2).map { scale(it, 300f, 50_000f).place(301f) - 50_000f }
        assertEquals(moved[0] * moved[2], moved[1] * moved[1], 1f)
        assertTrue("$moved", moved[0] < moved[1] && moved[1] < moved[2])
    }

    @Test fun `the list never goes past its ends, and a finger beyond them counts as there`() {
        for (size in 0..2) {
            val scale = scale(size, 300f, 5000f)
            assertEquals(scale.place(BOTTOM), scale.place(900f), 0f)
            assertEquals(scale.place(TOP), scale.place(-200f), 0f)
        }
        assertEquals(END, scale(0, 300f, END).place(500f), 0f)
        assertEquals(0f, scale(0, 300f, 0f).place(200f), 0f)
    }

    @Test fun `each height stands for one place, there and back`() {
        for (size in 0..2) for (y in listOf(TOP, 101f, 300f, BOTTOM)) {
            val scale = scale(size, y, 50_000f)
            assertEquals(50_000f, scale.place(y), 0f)
            for (place in listOf(scale.place(TOP), scale.place(200f), scale.place(450f), scale.place(BOTTOM)))
                if (place > 0 && place < END) assertEquals(place, scale.place(scale.height(place)), 0.5f)
        }
    }

    @Test fun `pulling inwards goes through the scales and back`() {
        assertEquals(listOf(0, 0, 1, 1, 2, 2), sizes(0f, 50f, 51f, 94f, 95f, 300f))
        assertEquals(listOf(2, 2, 1, 1, 0, 0), sizes(300f, 71f, 70f, 27f, 26f, 0f))
        assertEquals(listOf(2, 0), sizes(100f, 0f)) // in one step
    }

    @Test fun `a finger that drifts sideways does not switch back and forth`() {
        assertEquals(listOf(1, 1, 1, 1), sizes(52f, 40f, 52f, 28f))
        assertEquals(listOf(2, 2, 2, 2), sizes(96f, 80f, 96f, 72f))
        assertEquals(listOf(0, 0, 0), sizes(50f, 28f, 50f))
    }

    private fun sizes(vararg inwards: Float) = inwards.asList().runningFold(scale(0, 300f, 5000f)) { scale, it -> scale.pulled(it, 300f) }.drop(1).map { it.size }

    @Test fun `moving only sideways does not scroll, whatever the scale`() {
        var scale = scale(0, 300f, 5000f)
        for (inwards in (0..200) + (200 downTo 0)) {
            scale = scale.pulled(inwards.toFloat(), 300f)
            assertEquals(5000f, scale.place(300f), 0f)
        }
    }

    @Test fun `a new scale goes on from where the list is`() {
        val small = scale(0, 300f, 5000f)
        val large = small.pulled(100f, 340f)
        assertEquals(small.place(340f), large.place(340f), 0f)
        val back = large.pulled(0f, 900f) // below the end of the handle's way
        assertEquals(large.place(BOTTOM), back.place(BOTTOM), 0f)
        assertEquals(large.place(BOTTOM) - 3 * ROW, back.place(BOTTOM - ROW), 0.01f)
    }

    @Test fun `rows added while the handle is held do not move the list`() {
        val before = places(items(days(2000)))
        val after = places(listOf(DateItem("running", ItemKind.HEADER), DateItem("a", ItemKind.RUNNING)) + items(days(2000)))
        val scale = scale(2, 300f, before.of(900, 20).toFloat(), end = before.height - 700f)
        val place = before.moved(scale.place(300f).toInt(), after)
        val anew = scale.copy(y = 300f, place = place.toFloat(), end = after.height - 700f)
        assertEquals(after.items.indexOfFirst { it.key == before.items[900].key } to 20, after.at(anew.place(300f).toInt()))
        assertEquals(2, anew.size)
        assertEquals(after.height - 700f, anew.place(BOTTOM), 1f)
    }

    // Labels

    /** What the labels say at a scale that begins in the middle of the handle's way and of the list. */
    private fun labels(places: Places, size: Int, place: Float = (places.height - 700) / 2f): List<Label> {
        val labels = places.labels(scale(size, 350f, place, places.height - 700f), GAP)
        for ((a, b) in labels.sortedBy { it.y }.zipWithNext()) assertTrue("$a $b", b.y - a.y >= GAP)
        for (label in labels) assertTrue("$label", label.y in TOP - 1..BOTTOM + 1)
        return labels.sortedBy { it.y }
    }

    @Test fun `a list of years shows days, then months, then years`() {
        val places = places(items(days(1800))) // one a day, almost five years
        assertEquals(listOf(Period.DAY, Period.MONTH, Period.YEAR), (0..2).map { labels(places, it).map { label -> label.start.period }.distinct().single() })
        assertEquals(listOf("2026", "2025", "2024", "2023", "2022"), labels(places, 2).map { text(it.start.time, "yyyy") })
    }

    @Test fun `a label is true`() {
        val places = places(items(days(1800)))
        for (size in 0..2) {
            val scale = scale(size, 350f, 40_000f, places.height - 700f)
            for (label in places.labels(scale, GAP)) assertEquals(text(label.start.time), text(places.time(scale.place(label.y).toInt() + 1)))
        }
    }

    @Test fun `each day, month and year begins with its topmost row`() {
        val (days, months, years) = places(items("2026-12-02", "2026-12-01", "2026-11-05", "2025-12-03", "2025-12-02", "2025-01-01")).starts
        assertEquals(listOf("2026-12-02", "2026-12-01", "2026-11-05", "2025-12-03", "2025-12-02", "2025-01-01"), days.map { text(it.time) })
        assertEquals(listOf("2026-12-02", "2026-11-05", "2025-12-03", "2025-01-01"), months.map { text(it.time) })
        assertEquals(listOf(true, false, true, false), months.map { it.newYear })
        assertEquals(listOf("2026-12-02", "2025-12-03"), years.map { text(it.time) })
        assertEquals(listOf(0, 236), years.map { it.place }) // at the top is the header of the month
    }

    @Test fun `rows without a date have no label`() {
        val places = places(listOf(DateItem("running", ItemKind.HEADER), DateItem("a", ItemKind.RUNNING)) + items("2026-12-02", "2026-11-05"))
        assertEquals(listOf(HEADER + ROW, 2 * HEADER + 2 * ROW), places.starts[1].map { it.place })
    }

    @Test fun `a list of one year shows months at the large scale, that with the year for sure`() {
        val places = places(items(days(330)))
        val labels = labels(places, 2)
        assertEquals(setOf(Period.MONTH), labels.map { it.start.period }.toSet())
        assertTrue("$labels", labels.size >= 4)
        assertTrue(labels.any { it.start.newYear })
    }

    @Test fun `where months have no room for all, the first of each year stays`() {
        val labels = labels(places(items(days(1000).drop(80))), 2) // from October on; three years are too few to be shown alone
        assertEquals(setOf(Period.MONTH), labels.map { it.start.period }.toSet())
        assertEquals(listOf("2026-10", "2025-12", "2024-12"), labels.filter { it.start.newYear }.map { text(it.start.time, "yyyy-MM") })
    }

    @Test fun `a list of one month shows days at each scale`() {
        val places = places(items(List(60) { "2026-12-${31 - it / 2}" }))
        for (size in 0..2) assertEquals(setOf(Period.DAY), labels(places, size).map { it.start.period }.toSet())
    }

    @Test fun `what the finger cannot reach at this scale has no label`() {
        val places = places(items(days(1800)))
        val end = places.height - 700f
        // At the upper end of its way, but in the middle of the list: only what is below can be reached.
        val labels = places.labels(scale(2, TOP, end / 2, end), GAP)
        assertTrue("$labels", labels.isNotEmpty() && labels.all { it.start.place >= end / 2 - 1 })
    }

    @Test fun `without dates there are no labels`() = assertEquals(emptyList<Label>(), places(listOf(DateItem("running", ItemKind.HEADER), DateItem("a", ItemKind.RUNNING))).labels(scale(0, 300f, 0f, 0f), GAP))

    // Plate

    @Test fun `the plate has one place for each scale and gives way a little between them`() {
        assertEquals(listOf(78f, 124f, 170f), listOf(plateEdge(0, 0f), plateEdge(1, 51f), plateEdge(2, 95f)))
        assertEquals(78 + 14 * (1 - Math.exp(-0.5)).toFloat(), plateEdge(0, 20f), 0.01f)
        assertTrue(plateEdge(0, 50f) < 124 && plateEdge(1, 94f) < 170)
    }

    @Test fun `the plate never comes closer to the edge than its place`() {
        assertEquals(78f, plateEdge(0, -30f), 0f)
        assertEquals(124f, plateEdge(1, 28f), 0f)
    }

    @Test fun `the plate is never further in than 14 dp past its last place`() {
        for (inwards in 0..1000) assertTrue(plateEdge(sizes(inwards.toFloat()).single(), inwards.toFloat()) <= 184f)
        assertTrue(abs(184 - plateEdge(2, 1000f)) < 0.1f)
    }

    private companion object {
        const val HEADER = 34
        const val ROW = 56
        const val TOP = 100f
        const val BOTTOM = 600f
        const val END = 100_000f
        const val GAP = 34f
    }
}
