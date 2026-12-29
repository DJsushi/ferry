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

    private fun page(name: String) = Reddit.parse(embed(name))!!
    private fun Reddit.Page.files() = media.map { it.id + (it.extension?.let { e -> ".$e" } ?: "") }

    @Test fun `embed page gives video, title and thumbnail`() {
        val page = page("unexpected")
        assertEquals(listOf("a2mdj5d57qyc1"), page.files())
        assertEquals("The insurance claim will be interesting", page.title)
        val thumbnail = page.media[0].thumbnail
        assertEquals(true, thumbnail?.startsWith("https://external-preview.redd.it/the-insurance-claim"))
        assertEquals(false, thumbnail?.contains("&amp;"))
    }

    @Test fun `second embed page`() {
        assertEquals(listOf("gyh95hiqc0b11"), page("aww").files())
        assertEquals("Heat index was 110 degrees so we offered him a cold drink. He went for a full body soak instead", page("aww").title)
    }

    @Test fun `page that does not name the post`() {
        assertNull(Reddit.parse(embed("deleted")))
        assertNull(Reddit.parse("<html>Blocked</html>"))
    }

    @Test fun `picture and gif`() {
        assertEquals(listOf("fri1k0dnim6g1.jpeg"), page("picture").files())
        assertEquals("Last known Photograph. RIP", page("picture").title)
        assertEquals(true, page("picture").media[0].thumbnail?.startsWith("https://preview.redd.it/last-known-photograph-rip-v0-fri1k0dnim6g1.jpeg?"))
        assertEquals(listOf("a31csdy1f3md1.gif"), page("gif").files())
        assertEquals("https://i.redd.it/fri1k0dnim6g1.jpeg", Reddit.pictureUrl("fri1k0dnim6g1", "jpeg"))
    }

    @Test fun `galleries in their order, each item once`() {
        assertEquals(listOf("fs12v3j0z1b51.png", "mbr8q5j0z1b51.png", "xl7jo6j0z1b51.png"), page("gallery-captions").files())
        assertEquals(listOf("saja5cm4agh51.gif", "0rvsnut7agh51.gif"), page("gallery-gifs").files())
        assertEquals(listOf("nb2kupfywtz51.jpg"), page("gallery-failed-item").files())
        assertEquals(18, page("gallery-adult").media.size)
        assertEquals("adultpicture01.jpg", page("gallery-adult").files().first())
    }

    @Test fun `pictures and videos in a text, without the videos' preview pictures`() {
        assertEquals(listOf("hyt8lnsrjhk91.jpg", "ln81tq2lyhk91", "cpvjun0zyhk91"), page("poll-mixed").files())
        assertEquals(true, page("poll-mixed").media[1].thumbnail?.startsWith("https://cf.preview.redd.it/ln81tq2lyhk91.jpg?"))
        assertEquals(listOf("8q50b220tplf1"), page("text-video").files())
        assertEquals("OSC art request timelapse/speed draw (so far)! [flash warning]", page("text-video").title)
    }

    /** Reddit answers so about once in five times. */
    @Test fun `the same page with Reddit's other servers`() {
        for (name in listOf("poll-mixed", "unexpected", "text-video", "picture", "gallery-gifs")) {
            val other = embed(name).replace(Regex("https://(v|preview|external-preview)\\.redd\\.it"), "https://cf.$1.redd.it")
            assertEquals(name, page(name).files(), Reddit.parse(other)!!.files())
        }
        val elsewhere = embed("picture-elsewhere").replace("https://external-preview", "https://cf.external-preview")
        assertEquals(true, Reddit.parse(elsewhere)!!.copy?.startsWith("https://cf.external-preview.redd.it/reventador"))
    }

    @Test fun `pages without media of their own`() {
        for (name in listOf("crosspost", "gallery-deleted", "picture-elsewhere", "link-youtube", "text", "wrong-community")) assertEquals(name, emptyList<String>(), page(name).files())
        assertEquals("https://www.reddit.com/gallery/1f69syr", page("crosspost").address)
        assertEquals("1f6awfn", page("crosspost").id)
        assertEquals("https://youtu.be/4arBraMyp0Q", page("link-youtube").address)
        assertEquals("http://i.imgur.com/AaAUCgy.jpg", page("picture-elsewhere").address)
        assertEquals(true, page("picture-elsewhere").copy?.startsWith("https://external-preview.redd.it/reventador-ecuador"))
    }

    @Test fun `a page under a wrong community tells the right one`() {
        assertEquals(Link.Post("announcements", "hrrh23"), page("wrong-community").home)
        assertEquals(Link.Post("Unexpected", "1cl9h0u"), page("unexpected").home)
    }

    /** As the post's own page in the WebView has it, with avatars and pictures that are not loaded yet. */
    @Test fun `the post's own page`() {
        val data = """{"post":{"id":"t3_1abc","url":"https://www.reddit.com/gallery/1abc","type":"gallery"}}""".replace("\"", "&quot;")
        val page = Reddit.parse("""<shreddit-screenview-data data="$data"></shreddit-screenview-data>
            <shreddit-post permalink="/r/test/comments/1abc/a/" post-title="A &amp; B" icon="https://cf.preview.redd.it/snoovatar/avatars/dd2f-headshot.png?width=64">
            <img src="https://cf.preview.redd.it/snoovatar/avatars/dd2f-headshot.png?width=64"><img src="https://styles.redditmedia.com/a/icon.png">
            <img alt="a > b" src="https://cf.preview.redd.it/a-b-v0-aaa111.png?width=640&amp;s=1"><img src="https://i.redd.it/aaa111.png">
            <img data-lazy-src="https://cf.preview.redd.it/a-b-v0-bbb222.jpg?width=640&amp;s=2"><img src="https://i.redd.it/bbb222.jpg"></shreddit-post>""")!!
        assertEquals(listOf("aaa111.png", "bbb222.jpg"), page.files())
        assertEquals("https://cf.preview.redd.it/a-b-v0-aaa111.png?width=640&s=1", page.media[0].thumbnail)
        assertEquals("A & B", page.title)
        assertEquals(Link.Post("test", "1abc"), page.home)
    }

    @Test fun `links without a community`() {
        for (url in listOf(
            "https://redd.it/hrrh23", "https://www.reddit.com/gallery/hrrh23", "https://reddit.com/comments/hrrh23/", "https://www.reddit.com/gallery/hrrh23?utm_source=share",
        )) assertEquals(url, Link.Short("hrrh23"), Reddit.classify(url))
        assertNull(Reddit.classify("https://redd.it/"))
        assertNull(Reddit.classify("https://www.reddit.com/gallery/"))
    }

    @Test fun `address of a single picture`() {
        for (url in listOf(
            "https://i.redd.it/fri1k0dnim6g1.jpeg", "https://preview.redd.it/fri1k0dnim6g1.jpeg?width=640&s=1",
            "https://preview.redd.it/last-known-photograph-rip-v0-fri1k0dnim6g1.jpeg?width=640&crop=smart&auto=webp&s=1",
            "https://www.reddit.com/media?url=https%3A%2F%2Fi.redd.it%2Ffri1k0dnim6g1.jpeg",
            "https://www.reddit.com/media?url=https%3A%2F%2Fpreview.redd.it%2Flast-known-v0-fri1k0dnim6g1.jpeg%3Fwidth%3D640%26s%3D1",
        )) assertEquals(url, Link.Picture("fri1k0dnim6g1", "jpeg"), Reddit.classify(url))
        for (url in listOf("https://www.reddit.com/media?url=https%3A%2F%2Fexample.com%2Fa.jpeg", "https://www.reddit.com/media", "https://i.redd.it/", "https://external-preview.redd.it/a-v0-abc.png"))
            assertNull(url, Reddit.classify(url))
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
