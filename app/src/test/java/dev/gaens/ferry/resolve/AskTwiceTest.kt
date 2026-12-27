package dev.gaens.ferry.resolve

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.R
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AskTwiceTest {
    private var asked = 0

    /** Fails with each of [failures] in turn, and then answers. */
    private fun ask(vararg failures: IOException): String = runBlocking {
        askTwice { failures.getOrNull(asked++)?.let { throw it } ?: "song" }
    }

    private fun reason(vararg failures: IOException) = assertThrows(ShareFailure::class.java) { ask(*failures) }.messageRes

    @Test fun `an answer is asked for once`() {
        assertEquals("song", ask())
        assertEquals(1, asked)
    }

    @Test fun `the second try may work`() {
        assertEquals("song", ask(SocketTimeoutException("timeout")))
        assertEquals(2, asked)
        asked = 0
        assertEquals("song", ask(SocketException("Connection reset")))
        // Android's own words for a connection that ended early, in no class of its own.
        asked = 0
        assertEquals("song", ask(IOException("unexpected end of stream")))
    }

    @Test fun `without an answer twice it says so`() {
        assertEquals(R.string.no_answer, reason(SocketTimeoutException(), SocketTimeoutException(), SocketTimeoutException()))
        assertEquals(2, asked)
    }

    @Test fun `no network is no slow answer`() {
        assertEquals(R.string.no_network, reason(UnknownHostException()))
        assertEquals(1, asked)
        asked = 0
        assertEquals(R.string.no_network, reason(SocketTimeoutException(), UnknownHostException()))
    }

    @Test fun `an answer that cannot be used is not asked for again`() {
        assertThrows(BadAnswer::class.java) { ask(BadAnswer("Spotify answered 404")) }
        assertEquals(1, asked)
        val broken = assertThrows(IOException::class.java) { ObjectMapper().readTree("{") }
        asked = 0
        assertEquals(broken, assertThrows(IOException::class.java) { ask(broken) })
        assertEquals(1, asked)
    }
}
