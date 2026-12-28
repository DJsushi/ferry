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

    @Test fun `youtube taking Ferry for a bot, or for asking too often, refuses for now`() {
        assertEquals(EngineError.Refused, EngineError.from(captured("youtube-refused")))
        assertEquals(EngineError.Refused, EngineError.from(captured("youtube-refused").replace('’', '\'')))
        assertEquals(EngineError.Refused, EngineError.from(captured("youtube-too-many"))) // the engine's own words, not seen on a phone yet
        assertEquals(EngineError.Refused, EngineError.from("ERROR: [youtube] x: Unable to download API page: HTTP Error 429: Too Many Requests"))
    }

    @Test fun `an age check is still a login, and too many requests elsewhere are not YouTube's`() {
        assertEquals(EngineError.LoginRequired, EngineError.from("ERROR: [youtube] x: Sign in to confirm your age. This video may be inappropriate for some users."))
        assertNotEquals(EngineError.Refused, EngineError.from("ERROR: [soundcloud] x: Unable to download JSON metadata: HTTP Error 429: Too Many Requests"))
    }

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
