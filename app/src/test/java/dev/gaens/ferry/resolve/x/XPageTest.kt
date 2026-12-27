package dev.gaens.ferry.resolve.x

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XPageTest {
    @Test fun `only single posts are read with the account`() {
        for (url in listOf(
            "https://x.com/NASA/status/2040059740848283920", "https://twitter.com/NASA/status/2040059740848283920?s=20&t=a_-B", "https://mobile.twitter.com/NASA/status/1",
            "https://www.x.com/NASA/status/1/photo/1", "http://m.twitter.com/NASA/statuses/1", "HTTPS://X.com/i/status/1", "https://x.com/i/web/status/1#a",
        )) assertTrue(url, XPage.covers(url))
        for (url in listOf(
            "https://x.com/NASA", "https://x.com/NASA/status/", "https://x.com/NASA/status/1a", "https://x.com/i/spaces/1", "https://x.com/i/broadcasts/1", "https://x.com/i/events/1",
            "https://x.com/home", "https://notx.com/NASA/status/1", "https://x.com.example.org/NASA/status/1", "https://example.org/?u=https://x.com/NASA/status/1",
        )) assertFalse(url, XPage.covers(url))
    }

    @Test fun `the address has only the name and the number of the post`() {
        for (url in listOf(
            "https://x.com/NASA/status/1?s=46&t=a_-B", "https://twitter.com/NASA/status/1", "https://mobile.twitter.com/NASA/status/1?s=20", "https://x.com/NASA/status/1/photo/2",
            "https://x.com/NASA/status/1/video/1?s=20", "http://www.twitter.com/NASA/statuses/1/#top",
        )) assertEquals(url, "https://x.com/NASA/status/1", XPage.address(url))
        assertEquals("https://x.com/i/status/1", XPage.address("https://x.com/i/status/1?s=46"))
        assertEquals("https://x.com/i/status/1", XPage.address("https://twitter.com/i/web/status/1"))
    }
}
