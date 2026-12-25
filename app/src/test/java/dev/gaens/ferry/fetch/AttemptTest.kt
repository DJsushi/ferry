package dev.gaens.ferry.fetch

import java.io.IOException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AttemptTest {
    private fun run(vararg broken: Int): Pair<List<Int>, List<String?>> {
        val failures = mutableListOf<Exception>()
        val done = (1..3).mapNotNull { attempt(failures) { if (it in broken) throw IOException("$it") else it } }
        return done to failures.map { it.message }
    }

    @Test fun `one of three fails, the others go on`() = assertEquals(listOf(1, 3) to listOf("2"), run(2))

    @Test fun `all fail, with the first reason first`() = assertEquals(emptyList<Int>() to listOf("1", "2", "3"), run(1, 2, 3))

    @Test fun `a cancel is no failure`() {
        assertThrows(CancellationException::class.java) { attempt(mutableListOf()) { throw CancellationException() } }
    }
}
