package dev.gaens.ferry.resolve.reddit

import dev.gaens.ferry.resolve.reddit.Reddit.Link
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RedditTest {
    private val post = Link.Post("Unexpected", "1cl9h0u")

    @Test fun `post url shapes`() {
        for (url in listOf(
            "https://www.reddit.com/r/Unexpected/comments/1cl9h0u/the_insurance_claim_will_be_interesting/",
            "https://reddit.com/r/Unexpected/comments/1cl9h0u/",
            "https://old.reddit.com/r/Unexpected/comments/1cl9h0u/the_insurance_claim/",
            "https://m.reddit.com/r/Unexpected/comments/1cl9h0u",
            "https://www.reddit.com/r/Unexpected/comments/1cl9h0u/the_insurance_claim/?utm_source=share&utm_medium=android_app",
            "https://sh.reddit.com/r/Unexpected/comments/1cl9h0u/x/",
        )) assertEquals(url, post, Reddit.classify(url))
    }

    @Test fun `share link from the reddit app`() {
        val url = "https://www.reddit.com/r/Unexpected/s/AbCdEf1234"
        assertEquals(Link.Share(url), Reddit.classify(url))
    }

    @Test fun `direct video link`() {
        assertEquals(Link.Video("a2mdj5d57qyc1"), Reddit.classify("https://v.redd.it/a2mdj5d57qyc1"))
    }

    @Test fun `non-post reddit pages and other sites`() {
        assertNull(Reddit.classify("https://www.reddit.com/r/Unexpected/"))
        assertNull(Reddit.classify("https://www.reddit.com/"))
        assertNull(Reddit.classify("https://www.youtube.com/watch?v=x"))
    }

    @Test fun `embed and manifest urls`() {
        assertEquals("https://embed.reddit.com/r/Unexpected/comments/1cl9h0u/", Reddit.embedUrl(post))
        assertEquals("https://v.redd.it/a2mdj5d57qyc1/DASHPlaylist.mpd", Reddit.manifestUrl("a2mdj5d57qyc1"))
    }

    private fun embed(name: String) = javaClass.getResource("/reddit/$name.embed.html")!!.readText()

    @Test fun `embed page gives video, title and thumbnail`() {
        val video = Reddit.parseEmbed(embed("unexpected"))!!
        assertEquals("a2mdj5d57qyc1", video.videoId)
        assertEquals("The insurance claim will be interesting", video.title)
        assertEquals(true, video.thumbnail?.startsWith("https://external-preview.redd.it/the-insurance-claim"))
        assertEquals(false, video.thumbnail?.contains("&amp;"))
    }

    @Test fun `second embed page`() {
        val video = Reddit.parseEmbed(embed("aww"))!!
        assertEquals("gyh95hiqc0b11", video.videoId)
        assertEquals("Heat index was 110 degrees so we offered him a cold drink. He went for a full body soak instead", video.title)
    }

    @Test fun `page without a reddit video gives none`() {
        assertNull(Reddit.parseEmbed(embed("deleted")))
        assertNull(Reddit.parseEmbed("<html>Blocked</html>"))
    }

    @Test fun `posts and share links on a user's profile`() {
        assertEquals(Reddit.Link.Post("u_Voodoo_io", "1yfntnu"), Reddit.classify("https://www.reddit.com/user/Voodoo_io/comments/1yfntnu/a_game/"))
        assertEquals(Reddit.Link.Post("u_Voodoo_io", "1yfntnu"), Reddit.classify("https://www.reddit.com/u/Voodoo_io/comments/1yfntnu/"))
        val share = "https://www.reddit.com/u/Voodoo_io/s/Ph2cstFgPG"
        assertEquals(Reddit.Link.Share(share), Reddit.classify(share))
        assertEquals(null, Reddit.classify("https://www.reddit.com/user/Voodoo_io/"))
    }

    @Test fun `a post's own address leads back to the post`() {
        for (post in listOf(Reddit.Link.Post("Unexpected", "1cl9h0u"), Reddit.Link.Post("u_Voodoo_io", "1yfntnu")))
            assertEquals(post, Reddit.classify(Reddit.postUrl(post)))
    }
}
