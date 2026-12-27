package dev.gaens.ferry.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class EngineErrorTest {
    private fun captured(name: String) = javaClass.getResource("/errors/$name.txt")!!.readText()

    @Test fun `unsupported url maps to unsupported link`() =
        assertEquals(EngineError.Unsupported, EngineError.from(captured("unsupported")))

    @Test fun `other errors are not unsupported`() =
        assertNotEquals(EngineError.Unsupported, EngineError.from(captured("login-required")))

    @Test fun `no address for the host is no network`() =
        assertEquals(EngineError.NoNetwork, EngineError.from(captured("no-network")))

    @Test fun `reddit account authentication is private or login`() =
        assertEquals(EngineError.LoginRequired, EngineError.from(captured("login-required")))

    @Test fun `instagram asking for cookies is private or login`() =
        assertEquals(EngineError.LoginRequired, EngineError.from(captured("instagram-login")))

    @Test fun `an x post of a protected account is private or login, a refusal for a moment is not`() {
        assertEquals(EngineError.LoginRequired, EngineError.from(captured("x-protected")))
        for (name in listOf("x-refused", "x-no-video")) assertNotEquals(EngineError.LoginRequired, EngineError.from(captured(name)))
    }

    @Test fun `private youtube video is private or login`() =
        assertEquals(EngineError.LoginRequired, EngineError.from(captured("youtube-private")))

    @Test fun `unavailable youtube video is removed or unavailable`() =
        assertEquals(EngineError.Unavailable, EngineError.from(captured("removed")))

    @Test fun `http 404 is removed or unavailable`() =
        assertEquals(EngineError.Unavailable, EngineError.from(captured("not-found")))

    @Test fun `please report this issue is a broken extractor`() =
        assertEquals(EngineError.BrokenExtractor, EngineError.from(captured("broken-extractor")))

    @Test fun `anything else keeps its last error line`() = assertEquals(
        EngineError.Other("ERROR: [TikTok] 1: Your IP address is blocked from accessing this post"),
        EngineError.from("WARNING: something\nERROR: [TikTok] 1: Your IP address is blocked from accessing this post\n"),
    )
}
