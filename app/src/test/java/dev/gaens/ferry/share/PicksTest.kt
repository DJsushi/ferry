package dev.gaens.ferry.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What the button of "Pick all" does, with items that are called by their number. */
class PicksTest {
    private fun ids(numbers: Iterable<Int>) = numbers.map { "$it" }
    private fun next(items: IntRange, picks: Iterable<Int> = emptyList(), done: Iterable<Int> = emptyList(), more: Boolean = false) =
        pickButton(ids(items), ids(picks), more) { it.toInt() in done.toSet() }

    private fun picks(numbers: Iterable<Int>, next: Boolean) = PickButton(ids(numbers), on = true, next)
    private fun unpicks(numbers: Iterable<Int>) = PickButton(ids(numbers), on = false, next = false)

    @Test fun `what fits is picked as a whole, downloaded or not`() {
        assertEquals(picks(1..12, next = false), next(1..12, done = 1..5))
        assertEquals(picks(1..100, next = false), next(1..100, picks = listOf(3)))
        assertEquals(picks(1..8, next = false), next(1..8, picks = 200..291))
    }

    @Test fun `when all of them are picked they are unpicked`() {
        assertEquals(unpicks(1..12), next(1..12, picks = 1..12))
        assertEquals(unpicks(1..8), next(1..8, picks = 1..100))
    }

    @Test fun `a long playlist is picked part by part`() {
        assertEquals(picks(1..100, next = true), next(1..500))
        assertEquals(picks(101..200, next = true), next(1..500, done = 1..100))
        assertEquals(picks(461..500, next = true), next(1..500, done = 1..460))
    }

    @Test fun `picks by hand are filled up`() =
        assertEquals(picks(1..88, next = true), next(1..500, picks = 301..312))

    @Test fun `of finds that do not fit the first ones are picked`() =
        assertEquals(picks(1..10, next = true), next(1..30, picks = 101..190))

    @Test fun `when nothing can be added, the picked ones among them are unpicked`() {
        assertEquals(unpicks(101..200), next(1..500, picks = 101..200))
        assertEquals(unpicks(461..500), next(1..500, picks = 461..500, done = 1..460))
        assertEquals(unpicks(listOf(5)), next(1..30, picks = listOf(5) + (101..199)))
    }

    @Test fun `with nothing to add and nothing to unpick there is no button`() {
        assertNull(next(1..500, done = 1..500))
        assertNull(next(1..30, picks = 101..200))
    }

    @Test fun `the first items of a long playlist are not all of it`() =
        assertEquals(picks(1..100, next = true), next(1..100, more = true))
}
