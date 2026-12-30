package dev.gaens.ferry.resolve.youtube

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.R
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.resolve.BadAnswer
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The fixtures are pages of 2026-12-30, cut down to the post. */
@RunWith(AndroidJUnit4::class)
class YouTubePostTest {
    private val videos = mutableListOf<String>()

    private fun fixture(name: String) = javaClass.getResource("/youtube/$name.html")!!.readText()
    private fun read(id: String, page: (String) -> String?): List<MediaItem> = runBlocking {
        YouTubePost.read("https://youtube.com/post/$id?surface=shorts&is=x", "youtube.com", page) {
            videos += it
            MediaItem(it, MediaInfo("A video", null, "youtube.com", hasVideo = true, heights = setOf(720), audioCodec = null, videoCodec = null), id = "youtube 1")
        }
    }
    private fun failure(id: String, page: (String) -> String?) = assertThrows(ShareFailure::class.java) { read(id, page) }.messageRes

    @Test fun `a post has one address, whatever the app adds`() {
        for (url in listOf("https://youtube.com/post/Ugkx_-1?surface=shorts&data=a&is=b", "https://www.youtube.com/post/Ugkx_-1", "http://m.youtube.com/post/Ugkx_-1/#a")) {
            assertTrue(url, YouTubePost.covers(url))
            assertEquals("https://www.youtube.com/post/Ugkx_-1", YouTubePost.address(url))
        }
        for (url in listOf("https://www.youtube.com/watch?v=post", "https://youtu.be/post/1", "https://www.youtube.com/post/", "https://notyoutube.com/post/1", "https://music.youtube.com/post/1")) {
            assertTrue(url, !YouTubePost.covers(url))
        }
    }

    @Test fun `one photo, in its original size`() {
        val item = read("UgkxjUvkW27yfWhBslUpwVitXbPnGQu-4XoZ") { address ->
            assertEquals("https://www.youtube.com/post/UgkxjUvkW27yfWhBslUpwVitXbPnGQu-4XoZ", address)
            fixture("photo")
        }.single()
        assertTrue(item.info.photo)
        assertEquals("https://yt3.ggpht.com/j54hdadDEFUxvlE6QNjOXtO59YRr2-Y9QiWcJw68vt6Bcey1yRGgsor8C0ob6StLJs8r5-ofuKz9", item.id)
        assertEquals("${item.id}=s0", item.url)
        assertEquals("${item.id}=s512", item.info.thumbnail)
        assertEquals("youtube.com", item.info.site)
        assertTrue(item.info.title, item.info.title.startsWith("Boundary Creek's Dunanda Falls cuts through the forest"))
        assertEquals(null, item.post)
    }

    @Test fun `several photos, in the post's order and not cropped`() {
        val items = read("UgkxuAoPiSd2nja0cqxZ-pOPY-_xIuIFdL4D") { fixture("photos") }
        val inPage = Regex("""https://yt3\.ggpht\.com/[^"=]+""").findAll(fixture("photos")).map { it.value }.distinct().toList()
        assertEquals(5, items.size)
        assertEquals(inPage, items.map { it.id })
        assertTrue(items.all { it.url == "${it.id}=s0" && it.info.photo && it.post == it.info.title })
    }

    @Test fun `the title is the first line, or the channel without a text`() {
        assertTrue(read("UgkxuAoPiSd2nja0cqxZ-pOPY-_xIuIFdL4D") { fixture("photos") }.all { '\n' !in it.info.title && it.info.title.length in 1..200 })
        assertEquals("Linus Tech Tips", read("UgkxKEltTHuMPh3O9wcRik3GPcX_lA3qrgpK") { fixture("notext") }.single().info.title)
    }

    @Test fun `a video is read like its own link`() {
        assertEquals("youtube 1", read("UgkxUy-2XE2vT9_LNU9ITa0B6KN6SGoQxjIG") { fixture("video") }.single().id)
        assertEquals(listOf("https://www.youtube.com/watch?v=sdqmf-ZuWJ4"), videos)
    }

    @Test fun `text and polls are not supported`() {
        assertEquals(R.string.link_not_supported, failure("UgkxDuUqo2lhXbPxz5H2HAehv8DZxtTzsa8D") { fixture("text") })
        assertEquals(R.string.link_not_supported, failure("UgkxPcQ6ORtw2Hg176gSqK3ytwuhGd9y1ise") { fixture("poll") })
    }

    @Test fun `a deleted post is gone`() = assertEquals(R.string.content_unavailable, failure("1") { null })

    @Test fun `a page without the post cannot be read`() {
        assertEquals(R.string.page_unreadable, failure("1") { "<html>Before you continue</html>" })
        assertEquals(R.string.page_unreadable, failure("1") { "ytInitialData = {\"contents\":" })
        assertEquals(R.string.page_unreadable, failure("1") { fixture("photo") }) // another post
        assertEquals(R.string.page_unreadable, failure("1") { throw BadAnswer("answered 400") })
    }

    @Test fun `without an answer it asks once more`() {
        var asked = 0
        assertEquals(R.string.no_answer, failure("1") { asked++; throw IOException("timeout") })
        assertEquals(2, asked)
    }
}
