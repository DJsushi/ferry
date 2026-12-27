package dev.gaens.ferry.resolve.x

import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.Answer
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.Seen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The fixtures are what Ferry's script got on 2026-12-27 from X's page of public posts, without a login. The one named "protected" says only
 * why there was no post. For signed-in people the script reads another store of the page, and gives the same form.
 */
class XPageTest {
    private val mixed = "https://x.com/GopherFootball/status/1950259395432239395"
    private val videos = "https://x.com/UltimaShadowX/status/1577719286659006464"

    private fun page(name: String) = ObjectMapper().readTree(javaClass.getResource("/x/$name.json")!!)

    private fun seen(name: String, path: String? = null, signedIn: Boolean = true, status: Int = 200) =
        page(name).let { Seen(path ?: it["path"].asText(), it["scripts"].map { s -> s.asText() }, signedIn, status) }

    private fun read(url: String, seen: Seen) = XPage.read(url, seen, "Agent")
    private fun items(url: String, seen: Seen): List<MediaItem> = Listing.parse((read(url, seen) as Answer.Post).lines, url, "x.com")

    /** What the script finds where the page holds [data]. */
    private fun found(vararg data: String) = Seen("/NASA/status/1", data.toList(), signedIn = true)

    @Test fun `only X's file servers get the browser's user agent`() {
        for (url in listOf("https://pbs.twimg.com/media/A.jpg?name=small", "https://video.twimg.com/a.mp4")) assertTrue(url, XPage.serves(url))
        for (url in listOf("https://x.com/a", "https://eviltwimg.com/a", "https://twimg.com.example.org/", "https://example.org/?a=.twimg.com/")) assertFalse(url, XPage.serves(url))
    }

    @Test fun `a video and two photos, in the post's order`() {
        val items = items(mixed, seen("mixed"))
        assertEquals(listOf("twitter 1950259269766385664", "twitter 1950259269766348800", "twitter 1950259269728641024"), items.map { it.id })
        assertEquals(listOf(false, true, true), items.map { it.info.photo })
        assertEquals("https://pbs.twimg.com/media/GxC2eRJWAAAH_NM.jpg?name=orig", items[1].url)
        assertEquals("https://pbs.twimg.com/media/GxC2eRJWAAAH_NM.jpg?name=small", items[1].info.thumbnail)
        assertEquals(setOf(320, 480, 720, 1080), items[0].info.heights)
        assertTrue(items[0].info.thumbnail!!.startsWith("https://pbs.twimg.com/amplify_video_thumb/"))
        val name = "Minnesota Football - Kicked off training camp with some fuel from @bucadibeppo 🍝 🙌 #RTB #SkiUMah #Gophers"
        assertEquals(List(3) { name }, items.map { it.info.title })
        assertEquals(List(3) { name }, items.map { it.post })
    }

    @Test fun `several videos, each with its place in the post`() {
        val items = items(videos, seen("videos"))
        // The same as ListingTest expects of what yt-dlp prints for this post.
        assertEquals(listOf("twitter 1577719236209922048", "twitter 1577719236201414657"), items.take(2).map { it.id })
        assertEquals(listOf(1, 2, 3, 4), items.map { it.index })
        assertEquals(4, items[0].info.duration)
        assertEquals(List(4) { setOf(270, 360, 720) }, items.map { it.info.heights })
    }

    @Test fun `only whole files are offered, worst first, and asked for as by the browser`() {
        val first = ObjectMapper().readTree((read(videos, seen("videos")) as Answer.Post).lines.lines().first())
        assertEquals(listOf(270, 360, 720), first["formats"].map { it["height"].asInt() })
        assertTrue(first["formats"].all { ".mp4" in it["url"].asText() })
        assertEquals("Agent", first["http_headers"]["User-Agent"].asText())
        assertEquals(videos, first["webpage_url"].asText())
    }

    // Seen on 2026-12-27, signed in: one file with bitrate 0, and no size in its address. The numbers and addresses are made up.
    @Test fun `a GIF has the size that the post tells`() {
        val gif = """{"name":"A","text":"https://t.co/x","media":[{"id_str":"5","type":"animated_gif","media_url_https":"https://pbs.twimg.com/tweet_video_thumb/a.jpg",
            "original_info":{"width":498,"height":276},"video_info":{"variants":[{"bitrate":0,"content_type":"video/mp4","url":"https://video.twimg.com/tweet_video/a.mp4"}]}}]}"""
        val item = items("https://x.com/NASA/status/1", found(gif)).single()
        assertEquals("twitter 5", item.id)
        assertEquals("A", item.info.title)
        assertTrue(item.info.hasVideo)
        assertEquals(setOf(276), item.info.heights)
    }

    @Test fun `a post without photos and videos is no trouble`() {
        assertEquals(Answer.Post(""), read("https://x.com/NASA/status/1", found("""{"name":"A","text":"hello","media":[]}""")))
    }

    @Test fun `a post is known by its number, whatever name its address has`() {
        assertEquals(3, items("https://x.com/i/status/1950259395432239395", seen("mixed")).size)
    }

    @Test fun `the account cannot see a protected post`() {
        assertEquals(Answer.CannotSee, read("https://x.com/someone/status/1", seen("protected")))
        assertEquals(Answer.CannotSee, read("https://x.com/NASA/status/1", found("""{"code":179}""")))
    }

    @Test fun `the login is gone`() {
        assertEquals(Answer.SignedOut, read(mixed, seen("mixed", signedIn = false)))
        assertEquals(Answer.SignedOut, read(mixed, Seen("/i/flow/login", emptyList(), signedIn = true)))
        assertEquals(Answer.SignedOut, read(mixed, Seen("/login", emptyList(), signedIn = true)))
    }

    @Test fun `anything else is trouble`() {
        assertEquals("the post's address without the post", Answer.Trouble, read(mixed, seen("mixed").copy(scripts = emptyList())))
        assertEquals("another error", Answer.Trouble, read("https://x.com/NASA/status/1", found("""{"code":326}""")))
        assertEquals("an error without a number", Answer.Trouble, read("https://x.com/NASA/status/1", found("{}")))
        assertEquals("another reason", Answer.Trouble, read("https://x.com/NASA/status/1", found("""{"reason":"Suspended"}""")))
        for (path in listOf("/account/access", "/home", "/", "/GopherFootball/status/19502593954322393951", "/GopherFootball")) {
            assertEquals(path, Answer.Trouble, read(mixed, seen("mixed", path = path)))
        }
        assertEquals(Answer.Trouble, read(mixed, seen("mixed", status = 429)))
        assertEquals("no data", Answer.Trouble, read("https://x.com/NASA/status/1", found("""{"name":""")))
    }

    @Test fun `the script looks for the post of the link`() {
        val script = XPage.scripts("https://twitter.com/NASA/status/123?s=20").look
        assertTrue("const id = \"123\"" in script)
    }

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
