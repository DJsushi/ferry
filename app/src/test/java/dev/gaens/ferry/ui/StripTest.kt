package dev.gaens.ferry.ui

import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The strip on a screen that is 800 pixels high, with 120 frames a second. */
class StripTest {
    /** Ten rows below each header. */
    private val places = Places(List(5500) { if (it % 11 == 0) DateItem("$it", ItemKind.HEADER) else DateItem("$it", ItemKind.ROW, 0) }, 34, 56)
    private val end = (places.height + TAIL - SPAN).toFloat()

    private fun strip(place: Float, speed: Float, seed: Int = 1) = Strip(places, SPAN, TAIL, place, speed, Random(seed))

    /** What the list shows at a [place]: the index of each row and where its top is. */
    private fun list(place: Float) = places.at(place.toInt()).let { (first, offset) ->
        generateSequence(first to -offset) { (i, y) -> if (i < places.items.size) i + 1 to y + places.of(i + 1, 0) - places.of(i, 0) else null }.takeWhile { (_, y) -> y < SPAN }.toList()
    }
    private fun List<Pair<Int, Int>>.gaps() = zipWithNext().count { (a, b) -> abs(b.first - a.first) != 1 }

    /** Lets the finger go to each of the [stops], as fast as given, and checks in each frame that the rows run on without a break. Returns all screens. */
    private fun Strip.fly(from: Float, vararg stops: Pair<Float, Float>, pace: Float = PACE): List<List<Pair<Int, Int>>> {
        var place = from
        val screens = mutableListOf(rows())
        var slots = shown()
        for ((to, speed) in stops) while (place != to) {
            place = if (to > place) minOf(to, place + speed * FRAME) else maxOf(to, place - speed * FRAME)
            step(place, FRAME, pace)
            val now = shown()
            // Each row that stays has moved as far as all others.
            val ways = now.keys.intersect(slots.keys).map { slot -> assertEquals(slots[slot]!!.first, now[slot]!!.first); now[slot]!!.second - slots[slot]!!.second }
            assertTrue("$ways", ways.isNotEmpty() && ways.max() - ways.min() <= 1 && ways.all { abs(it) <= maxOf(pace, FASTEST) * FRAME + 1 })
            rows().let { rows ->
                assertTrue("$rows", rows.first().second <= 0)
                rows.zipWithNext { (a, y), (_, next) -> assertEquals(y + if (a == places.items.size) TAIL else if (a % 11 == 0) 34 else 56, next) }
                assertTrue("$rows", rows.last().let { (i, y) -> y + (if (i == places.items.size) TAIL else if (i % 11 == 0) 34 else 56) >= SPAN })
            }
            slots = now
            screens += rows()
        }
        return screens
    }
    private fun Strip.rows() = shown().values.toList()

    /** Lets the finger rest and returns after how many seconds the strip shows what the list does. */
    private fun Strip.land(place: Float, pace: Float = PACE): Float {
        for (frame in 1..200) if (step(place, FRAME, pace)) {
            assertEquals(list(place), rows())
            return frame * FRAME
        }
        throw AssertionError("still at ${rows()}, not at $place")
    }

    @Test fun `it begins with the rows of the list, which that goes on drawing itself`() {
        for (place in listOf(0f, 5000f, 5033f, end)) for (speed in listOf(1f, -1f)) strip(place, speed).let { strip ->
            assertEquals(list(place), strip.rows())
            assertTrue(strip.joined)
            strip.shown().forEach { (slot, row) ->
                // One that lies across an edge is cut off there in the list.
                val bottom = row.second + strip.height(slot)
                assertEquals(if (row.second < 0 || bottom > SPAN) row.first else Strip.NONE, strip[slot])
                assertEquals(if (row.first == places.items.size) TAIL else if (row.first % 11 == 0) 34 else 56, strip.height(slot))
            }
        }
    }

    @Test fun `it says where the rows are that the list still draws itself, also when it turns round at once`() {
        for (seed in 1..20) {
            val strip = strip(5010f, 1f, seed)
            val before = strip.shown()
            var place = 5010f
            for (way in List(4) { 1 } + List(8) { -1 }) {
                place += way * 3 * PACE * FRAME
                strip.step(place, FRAME, PACE)
                if (!strip.joined) continue
                val (top, bottom) = strip.edges
                val own = strip.shown().filterKeys { strip[it] == Strip.NONE }
                assertEquals(before.getValue(own.keys.min()).second, top)
                assertEquals(before.getValue(own.keys.max()).second + strip.height(own.keys.max()), bottom)
                assertEquals(own.keys.max() - own.keys.min() + 1, own.size)
            }
        }
    }

    @Test fun `the rows that come in are its own, and soon it has no others`() {
        val strip = strip(5000f, 1f)
        strip.fly(5000f, 90_000f to 20 * PACE)
        assertTrue(!strip.joined)
        strip.shown().forEach { (slot, row) -> assertEquals(row.first, strip[slot]) }
    }

    @Test fun `it runs without a break, and each row is older than the one above it`() {
        val screens = strip(5000f, 1f).fly(5000f, end to 5 * PACE)
        assertTrue("${screens.size}", screens.size > 100)
        for (rows in screens) assertTrue("$rows", rows.zipWithNext().all { (a, b) -> b.first > a.first })
        assertTrue(screens.drop(60).all { it.gaps() > 0 })
    }

    @Test fun `upwards as well`() {
        val screens = strip(end, -1f).fly(end, 0f to 5 * PACE)
        for (rows in screens) assertTrue("$rows", rows.zipWithNext().all { (a, b) -> b.first > a.first })
        assertTrue(screens.drop(60).dropLast(20).all { it.gaps() > 0 })
    }

    @Test fun `it goes where the finger is`() {
        val strip = strip(5000f, 1f)
        strip.fly(5000f, 200_000f to 6 * PACE)
        val newest = places.of(strip.rows().last().first, 0)
        assertTrue("$newest", newest in 180_000..200_000 + 12 * 56) // a group goes on beyond it
    }

    @Test fun `no row is left out for a finger that is slower`() {
        assertEquals(0, strip(5000f, 0.9f * PACE).fly(5000f, 60_000f to 0.9f * PACE).sumOf { it.gaps() })
    }

    @Test fun `groups are the smaller the faster the finger is`() {
        fun sizes(ratio: Float) = List(200) { Strip.group(ratio, Random(it)) }.toSet()
        assertEquals((8..12).toSet(), sizes(1.2f))
        assertEquals((1..5).toSet(), sizes(4f))
        assertEquals(sizes(4f), sizes(30f))
        assertTrue(sizes(2.5f).average() in 5.5..8.0)
    }

    @Test fun `it brakes into the place where the finger stopped`() {
        for (seed in 1..40) for ((from, to) in listOf(5000f to 100_000f + seed * 7, end to 100_000f + seed * 7)) {
            val strip = strip(from, to - from, seed)
            strip.fly(from, to to 5 * PACE)
            val time = strip.land(to)
            assertTrue("$time", time <= 0.25f)
        }
    }

    @Test fun `it slows down evenly`() {
        val strip = strip(5000f, 1f)
        strip.fly(5000f, 100_000f to 5 * PACE)
        val ways = mutableListOf<Int>()
        do {
            val before = strip.shown()
            val done = strip.step(100_000f, FRAME, PACE)
            val now = strip.shown()
            ways += before.keys.intersect(now.keys).first().let { before[it]!!.second - now[it]!!.second }
        } while (!done)
        assertTrue("$ways", ways.zipWithNext().all { (a, b) -> b <= a + 1 } && ways.last() < ways.first() / 3)
    }

    @Test fun `it turns round with the finger`() {
        val strip = strip(5000f, 1f)
        val screens = strip.fly(5000f, 150_000f to 5 * PACE, 60_000f to 5 * PACE)
        val firsts = screens.map { it.first().first }
        assertTrue(firsts.last() < firsts.max() / 2)
        strip.land(60_000f)
    }

    @Test fun `it reaches both ends`() {
        val strip = strip(5000f, 1f)
        strip.fly(5000f, end to 8 * PACE)
        strip.land(end)
        assertEquals(places.items.size, strip.rows().last().first)
        strip.fly(end, 0f to 8 * PACE)
        strip.land(0f)
        assertEquals(0 to 0, strip.rows().first())
    }

    @Test fun `a finger that stops at once leaves it with the rows of the list`() {
        val strip = strip(5000f, 1f)
        strip.fly(5000f, 5080f to 2 * PACE)
        strip.land(5080f)
        assertTrue(strip.joined)
    }

    @Test fun `on a slow phone it is slower, leaves out more, and still ends in time`() {
        fun rows(pace: Float) = strip(5000f, 1f).fly(5000f, 200_000f to 90_000f, pace = pace).flatten().distinctBy { it.first }.size
        assertTrue(rows(PACE / 8) < rows(PACE) / 2)
        val strip = strip(5000f, 1f)
        strip.fly(5000f, 200_000f to 90_000f, pace = PACE / 8)
        val time = strip.land(200_000f, PACE / 8)
        assertTrue("$time", time <= 0.25f)
    }

    @Test fun `frames that take long do not hold it up when the finger stops`() {
        val strip = strip(5000f, 1f)
        var place = 5000f
        repeat(20) { place += 5 * PACE * LONG; strip.step(place, LONG, PACE, most = 1.25f * FRAME) }
        var frames = 1
        while (!strip.step(place, LONG, PACE, most = 1.25f * FRAME)) frames++
        assertTrue("$frames", frames <= 4)
        assertEquals(list(place), strip.rows())
    }

    @Test fun `in full flight frames that take long do not become even longer`() {
        val strip = strip(5000f, 1f)
        repeat(20) {
            val before = strip.moved
            strip.step(5000f + (it + 1) * 5 * PACE * LONG, LONG, PACE, most = 1.25f * FRAME)
            assertTrue(abs(strip.moved - before) <= 1.25f * FRAME * PACE + 1)
        }
    }

    @Test fun `while the list is built behind it, it goes along with that`() {
        val strip = strip(5000f, 1f)
        strip.fly(5000f, 100_000f to 5 * PACE)
        strip.land(100_000f)
        for (place in listOf(100_020f, 100_300f, 99_000f, 140_000f)) {
            strip.show(place)
            assertEquals(list(place), strip.rows())
            strip.shown().forEach { (slot, row) -> assertEquals(row.first, strip[slot]) }
        }
    }

    @Test fun `whatever the finger does, it ends at its place`() {
        repeat(300) { seed ->
            val random = Random(seed)
            val from = random.nextInt(end.toInt()).toFloat()
            val stops = Array(random.nextInt(1, 7)) { (if (random.nextInt(5) == 0) listOf(0f, end).random(random) else random.nextInt(end.toInt()).toFloat()) to (0.2f + random.nextFloat() * 12) * PACE }
            val pace = PACE * (0.1f + random.nextFloat())
            val strip = strip(from, stops[0].first - from, seed)
            strip.fly(from, *stops, pace = pace)
            strip.land(stops.last().first, pace)
        }
    }

    // Pace

    @Test fun `rows get four fifths of a frame, less what all else in it takes`() {
        val pace = Pace()
        repeat(2000) { pace.drawn(5f); pace.built(rows = 2f, took = 3f, FRAME) }
        // Of 8.33 ms that is 6.67, less 2: enough for 3.1 rows of 1.5 ms each.
        assertEquals(3.2f * 56 / FRAME, pace.speed(56, FRAME), 40f)
        repeat(2000) { pace.drawn(14f); pace.built(rows = 1f, took = 12f, FRAME) }
        assertEquals(0.39f * 56 / FRAME, pace.speed(56, FRAME), 40f)
    }

    @Test fun `a phone that is too slow for anything still gets a strip`() {
        val pace = Pace()
        repeat(2000) { pace.drawn(90f); pace.built(rows = 1f, took = 50f, FRAME) }
        assertTrue(pace.speed(56, FRAME) > 0.1f * 56 / FRAME)
    }

    @Test fun `rows never move by about a whole or half their height more in a frame`() {
        for (i in 45..800) Pace.even(i / 100f).let { rows ->
            val part = rows % 1
            assertTrue("$i: $rows", part in 0.19f..0.46f)
            assertTrue("$i: $rows", abs(rows - i / 100f) <= 0.55f)
        }
    }

    private companion object {
        const val SPAN = 800
        const val TAIL = 100
        const val FRAME = 1 / 120f
        const val LONG = 0.08f
        /** Two and a half rows a frame. */
        const val PACE = 2.45f * 56 / FRAME
        /** While it brakes on a slow phone. */
        const val FASTEST = 2 * SPAN / 0.15f
    }
}
