package dev.gaens.ferry.resolve.instagram

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.media.SizeEstimate
import dev.gaens.ferry.resolve.Answer
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.Seen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The fixtures come from public posts of 2026-12-27, shortened and without the tokens in their addresses. Those named
 * "signed-in" hold the same content in the form that a signed-in visitor gets, so that nothing private is in them.
 */
class InstagramPageTest {
    private val json = ObjectMapper()

    private fun page(name: String): JsonNode = json.readTree(javaClass.getResource("/instagram/$name.json")!!)

    private fun read(name: String, url: String, path: String? = null, signedIn: Boolean = true, status: Int = 200): Answer {
        val page = page(name)
        return InstagramPage.read(url, Seen(path ?: page["path"].asText(), page["scripts"].map { it.asText() }, signedIn, status), "Agent")
    }

    private fun lines(name: String, url: String) = (read(name, url) as Answer.Post).lines
    private fun items(name: String, url: String): List<MediaItem> = Listing.parse(lines(name, url), url, "instagram.com")

    @Test fun `only posts, reels and stories can be read with the account`() {
        for (url in listOf(
            "https://www.instagram.com/p/DhTIvitkavQ/", "https://instagram.com/reel/DhTIvitkavQ?igsh=x", "https://www.instagram.com/natgeo/p/DhTIvitkavQ/",
            "https://www.instagram.com/reels/DhTIvitkavQ/", "https://www.instagram.com/tv/DhTIvitkavQ/", "https://instagr.am/p/DhTIvitkavQ/",
            "https://www.instagram.com/stories/some_.one/4000000000000000001?utm_source=ig_story_item_share&cnvx=a", "https://instagram.com/stories/natgeo/123/",
        )) assertTrue(url, InstagramPage.covers(url))
        for (url in listOf(
            "https://www.instagram.com/stories/highlights/18090946048123978/", "https://www.instagram.com/stories/natgeo/", "https://www.instagram.com/natgeo/", "https://www.instagram.com/share/p/abc/",
            "https://www.youtube.com/watch?v=x", "https://evil.example/?u=https://www.instagram.com/p/DhTIvitkavQ/", "https://notinstagram.com/p/DhTIvitkavQ/",
        )) assertFalse(url, InstagramPage.covers(url))
    }

    @Test fun `only Instagram's file servers get the browser's user agent`() {
        assertTrue(InstagramPage.serves("https://instagram.fbts12-1.fna.fbcdn.net/v/t51/1.jpg?x=1"))
        assertTrue(InstagramPage.serves("https://scontent.cdninstagram.com/v/1.jpg"))
        for (url in listOf("https://i.ytimg.com/vi/x/fbcdn.net/1.jpg", "https://evil-fbcdn.net/1.jpg", "https://x.com/?a=.fbcdn.net/")) assertFalse(url, InstagramPage.serves(url))
    }

    @Test fun `the page opened is the post's own, without tracking`() {
        assertEquals("https://www.instagram.com/p/DhTIvitkavQ/", InstagramPage.address("https://instagram.com/natgeo/p/DhTIvitkavQ?igsh=x"))
        assertEquals("https://www.instagram.com/reel/DhTIvitkavQ/", InstagramPage.address("https://www.instagram.com/reels/DhTIvitkavQ/"))
    }

    @Test fun `one photo`() {
        val url = "https://www.instagram.com/p/DhTIjpyIJES/"
        val item = items("photo-signed-in", url).single()
        assertEquals("Instagram DhTIjpyIJES", item.id)
        assertTrue(item.info.photo)
        assertEquals("Photo by natgeo", item.info.title)
        assertTrue(item.url, item.url.endsWith(".jpg"))
    }

    @Test fun `one video, with the qualities of the page and of its manifest`() {
        val url = "https://www.instagram.com/reel/DhTIp-GvB4L/"
        val item = items("video-signed-in", url).single()
        assertEquals("Instagram DhTIp-GvB4L", item.id)
        assertEquals(url, item.url)
        assertEquals("Video by natgeo", item.info.title)
        assertEquals(setOf(360, 720), item.info.heights)
        assertEquals("mp4a.40.5", item.info.audioCodec)
        assertEquals("avc1.64001f", item.info.videoCodec)
        // The manifest tells the sizes: picture in 720p and sound.
        assertEquals(7_298_518L + 283_453, SizeEstimate.of(item.info, Choice(MediaType.VIDEO, Quality.Best, Format.MP4)))
    }

    @Test fun `several items keep the post's order and have the ids that yt-dlp gives them`() {
        val url = "https://www.instagram.com/p/DhTIvitkavQ/"
        val items = items("mixed-signed-in", url)
        assertEquals(listOf("Instagram DhTIp-GvB4L", "Instagram DhTIjpyIJES", "Instagram DhTIj6co2zY"), items.map { it.id })
        assertEquals(listOf(false, true, false), items.map { it.info.photo })
        assertEquals(listOf(1, 3), items.filterNot { it.info.photo }.map { it.index })
        assertEquals(setOf("natgeo - Monkeys & humans, humans & monkeys. Both doing what they do best."), items.map { it.post }.toSet())
    }

    @Test fun `a stranger's page holds the same under another name`() {
        val url = "https://www.instagram.com/p/DhTIvitkavQ/"
        assertEquals(items("mixed-signed-in", url).map { it.id }, items("mixed-stranger", url).map { it.id })
        assertEquals(3, items("photos-stranger", "https://www.instagram.com/p/Dgf-7IPEmVl/").size)
    }

    @Test fun `downloads send the agent that got the addresses`() {
        for (line in lines("mixed-signed-in", "https://www.instagram.com/p/DhTIvitkavQ/").lines()) {
            assertEquals("Agent", json.readTree(line)["http_headers"]["User-Agent"].asText())
        }
    }

    @Test fun `the long link of a private post leads to the same post`() {
        val long = "https://www.instagram.com/p/DhTIvitkavQ" + "a".repeat(28) + "/"
        assertTrue(read("mixed-signed-in", long) is Answer.Post)
        assertTrue(read("mixed-signed-in", long, path = "/p/DhTIvitkavQ" + "a".repeat(28) + "/") is Answer.Post)
    }

    @Test fun `another post on the page does not count`() {
        assertEquals(Answer.Unreadable, read("mixed-signed-in", "https://www.instagram.com/p/Dgf-7IPEmVl/", path = "/p/Dgf-7IPEmVl/"))
    }

    @Test fun `the login page or a missing login means signed out`() {
        val url = "https://www.instagram.com/p/DhTIvitkavQ/"
        assertEquals(Answer.SignedOut, read("profile", url, path = "/accounts/login/"))
        assertEquals(Answer.SignedOut, read("profile", url, path = "/p/DhTIvitkavQ/", signedIn = false))
    }

    @Test fun `the owner's profile means that the account cannot see the post`() {
        assertEquals(Answer.CannotSee, read("profile", "https://www.instagram.com/p/DhTIvitkavQ/"))
    }

    @Test fun `any other page is trouble, also one with a single word that is no profile`() {
        for (path in listOf("/challenge/", "/challenge/action/x/", "/accounts/suspended/", "/", "/consent/", "/natgeo/reels/")) {
            assertEquals(path, Answer.Trouble, read("profile", "https://www.instagram.com/p/DhTIvitkavQ/", path = path))
        }
    }

    @Test fun `an answer that says too many requests is trouble, whatever the page`() {
        assertEquals(Answer.Trouble, read("mixed-signed-in", "https://www.instagram.com/p/DhTIvitkavQ/", status = 429))
    }

    @Test fun `the post without its data means that the page has changed`() {
        assertEquals(Answer.Unreadable, read("profile", "https://www.instagram.com/p/DhTIvitkavQ/", path = "/p/DhTIvitkavQ/"))
    }

    @Test fun `data that is no json is no reason to fail`() {
        val seen = Seen("/p/DhTIvitkavQ/", listOf("{\"code\":\"DhTIvitkavQ\"", ""), true, 200)
        assertEquals(Answer.Unreadable, InstagramPage.read("https://www.instagram.com/p/DhTIvitkavQ/", seen, "Agent"))
    }

    @Test fun `ids come from the number as yt-dlp makes them`() {
        assertEquals("DhTIvitkavQ", InstagramPage.idOf("4058626140650187728"))
        assertEquals("BQ0eAlwhDrw", InstagramPage.idOf("1455920561485265648_25025320"))
        assertNull(InstagramPage.idOf("x"))
    }

    // Stories. The fixtures come from real ones of 2026-12-31; names, numbers, addresses and texts are replaced.

    private fun story(n: Int) = "https://www.instagram.com/stories/someone/400000000000000000$n/"
    private fun Seen(path: String, script: String) = Seen(path, listOf(script), true, 200)
    private val noStory = """{"xdt_api__v1__feed__reels_media": {"reels_media": []}}"""

    @Test fun `a story's page is opened at one address, whatever the app adds to the link`() {
        assertEquals(story(1), InstagramPage.address("https://instagram.com/stories/someone/4000000000000000001?utm_source=ig_story_item_share&dmpr=x"))
        assertEquals(story(1), InstagramPage.address(story(1)))
    }

    @Test fun `all parts of a story come in their order, whichever is shared`() {
        for (n in 1..2) {
            val items = items("story-parts", story(n))
            assertEquals(listOf(1, 2).map { "Instagram ${InstagramPage.idOf("400000000000000000$it")}" }, items.map { it.id })
            assertEquals(listOf(false, true), items.map { it.info.photo })
            assertEquals(listOf("Video by someone", "Photo by someone"), items.map { it.info.title })
            assertEquals(setOf("Story by someone"), items.map { it.post }.toSet())
            assertEquals(items[n - 1].id, InstagramPage.part(story(n)))
        }
        assertNull(InstagramPage.part("https://www.instagram.com/p/DhTIvitkavQ/"))
    }

    @Test fun `a video story has the qualities of its manifest, and sound`() {
        val video = items("story-parts", story(1))[0].info
        assertEquals("mp4a.40.5", video.audioCodec)
        assertEquals("avc1.64001f", video.videoCodec)
        assertTrue("${video.heights}", 720 in video.heights)
    }

    @Test fun `the account's own story has ended when the page is read, and is there all the same`() {
        val photo = items("story-own", story(1)).single()
        assertTrue(photo.info.photo)
        assertEquals("the largest", "https://scontent.cdninstagram.com/v/story-1.jpg", photo.url)
        assertNull(photo.post)
    }

    @Test fun `a story that is not among those on the page is gone`() {
        assertEquals(Answer.Gone, read("story-parts", story(3)))
        assertEquals(Answer.Gone, InstagramPage.read(story(1), Seen("/stories/someone/4000000000000000001/", noStory), "Agent"))
    }

    @Test fun `without a story the page is judged as for a post`() {
        assertEquals(Answer.SignedOut, read("story-parts", story(1), signedIn = false))
        assertEquals(Answer.SignedOut, read("profile", story(1), path = "/accounts/login/"))
        assertEquals(Answer.CannotSee, read("profile", story(1)))
        assertEquals(Answer.Unreadable, read("profile", story(1), path = "/stories/someone/4000000000000000001/"))
        for (path in listOf("/challenge/", "/", "/stories/other/1/")) assertEquals(path, Answer.Trouble, read("profile", story(1), path = path))
        assertEquals(Answer.Trouble, read("story-parts", story(1), status = 429))
    }
}
