package dev.gaens.ferry.resolve.reddit

import dev.gaens.ferry.R
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.resolve.LoginNeeded
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.resolve.reddit.Reddit.Link
import dev.gaens.ferry.share.SharedLink
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RedditPostTest {
    private val pages = mutableMapOf<String, Reddit.Page?>()
    private val opened = mutableListOf<String>()
    private val gone = mutableSetOf<String>()
    private val broken = mutableSetOf<String>()
    private var other: suspend (SharedLink) -> List<MediaItem> = { listOf(video(it.url, "youtube 1")) }
    private val post = RedditPost(
        page = { link, _ -> id(link).let { opened += it; pages[it] } },
        video = { if (it in broken) throw ShareFailure(R.string.content_unavailable) else video(it, it) },
        there = { it !in gone },
        other = { other(it) },
    )

    private fun id(link: Link) = when (link) { is Link.Post -> link.id; is Link.Short -> link.id; else -> error("$link") }
    private fun video(url: String, id: String) = MediaItem(url, MediaInfo("DASHPlaylist", null, "reddit.com", hasVideo = true, heights = setOf(480), audioCodec = null, videoCodec = null), id = id)
    private fun fixture(name: String) = Reddit.parse(javaClass.getResource("/reddit/$name.embed.html")!!.readText())!!
    private fun read(url: String) = runBlocking { post.read(SharedLink.parse(url)!!, Reddit.classify(url)!!) }
    private fun read(page: Reddit.Page): List<MediaItem> { pages["1"] = page; return read("https://www.reddit.com/r/x/comments/1/") }
    private fun failure(read: () -> Unit) = assertThrows(ShareFailure::class.java) { read() }.messageRes

    @Test fun `a single video keeps the id it always had`() {
        val item = read(fixture("unexpected")).single()
        assertEquals("https://v.redd.it/a2mdj5d57qyc1/DASHPlaylist.mpd", item.id)
        assertEquals(item.id, item.url)
        assertEquals("The insurance claim will be interesting", item.info.title)
        assertEquals(setOf(480), item.info.heights)
        assertTrue(item.cover!!.startsWith("https://external-preview.redd.it/the-insurance-claim"))
        assertEquals(null, item.post)
    }

    @Test fun `picture and gif in full`() {
        val item = read(fixture("picture")).single()
        assertTrue(item.info.photo)
        assertEquals("https://i.redd.it/fri1k0dnim6g1.jpeg", item.url)
        assertEquals(item.url, item.id)
        assertEquals("Last known Photograph. RIP", item.info.title)
        assertEquals("https://i.redd.it/a31csdy1f3md1.gif", read(fixture("gif")).single().url)
    }

    @Test fun `pictures and videos mixed, in the post's order`() {
        val items = read(fixture("poll-mixed"))
        assertEquals(listOf("https://i.redd.it/hyt8lnsrjhk91.jpg", "https://v.redd.it/ln81tq2lyhk91/DASHPlaylist.mpd", "https://v.redd.it/cpvjun0zyhk91/DASHPlaylist.mpd"), items.map { it.id })
        assertEquals(listOf(true, false, false), items.map { it.info.photo })
        assertEquals(1, items.map { it.post }.distinct().size)
        assertTrue(items[0].post!!.startsWith("[Finale] Kamen Rider"))
    }

    @Test fun `videos are read at the same time`() = runBlocking {
        val both = CompletableDeferred<Unit>()
        var waiting = 0
        val post = RedditPost({ _, _ -> fixture("poll-mixed") }, { if (++waiting == 2) both.complete(Unit); both.await(); video(it, it) }, { true }, { emptyList() })
        assertEquals(3, withTimeout(5_000) { post.read(SharedLink.parse("https://redd.it/1")!!, Link.Short("1")) }.size)
    }

    @Test fun `one video that cannot be read stays, a single one fails`() {
        broken += "https://v.redd.it/ln81tq2lyhk91/DASHPlaylist.mpd"
        val items = read(fixture("poll-mixed"))
        assertEquals(3, items.size)
        assertTrue(items[1].info.hasVideo && items[1].info.heights.isNotEmpty())
        broken += "https://v.redd.it/a2mdj5d57qyc1/DASHPlaylist.mpd"
        assertEquals(R.string.content_unavailable, failure { read(fixture("unexpected")) })
    }

    @Test fun `a crosspost gives what the first post holds, under its own title`() {
        pages["1f69syr"] = fixture("gallery-gifs")
        val items = read(fixture("crosspost"))
        assertEquals(2, items.size)
        assertTrue(items.all { it.info.title.startsWith("[Hyprland]") })
    }

    @Test fun `posts that link to each other end`() {
        pages["2"] = Reddit.Page("2", "b", emptyList(), "https://www.reddit.com/r/x/comments/1/", null, null)
        assertEquals(R.string.link_not_supported, failure { read(Reddit.Page("1", "a", emptyList(), "https://www.reddit.com/r/x/comments/2/", null, null)) })
        assertEquals(listOf("1", "2"), opened)
    }

    @Test fun `posts without media`() {
        for (name in listOf("text", "gallery-deleted")) {
            pages[fixture(name).id] = fixture(name)
            opened.clear()
            assertEquals(name, R.string.link_not_supported, failure { read(fixture(name)) })
            assertEquals(name, listOf("1"), opened)
        }
        for (address in listOf("https://example.com/news", "https://www.reddit.com/r/pics/", "https://www.reddit.com/live/abc", ""))
            assertEquals(address, R.string.link_not_supported, failure { read(Reddit.Page("1", "a", emptyList(), address, null, null)) })
        assertEquals(R.string.link_not_supported, failure { read("https://www.reddit.com/r/x/comments/404/") })
    }

    @Test fun `picture on another server, or Reddit's copy`() {
        val item = read(fixture("picture-elsewhere")).single()
        assertEquals("https://i.imgur.com/AaAUCgy.jpg", item.url)
        assertTrue(item.info.photo && item.info.thumbnail!!.startsWith("https://external-preview.redd.it/"))
        gone += item.url
        val copy = read(fixture("picture-elsewhere")).single()
        assertTrue(copy.url.startsWith("https://external-preview.redd.it/reventador-ecuador"))
        assertEquals(item.id, copy.id)
        assertEquals(R.string.link_not_supported, failure { read(fixture("picture-elsewhere").copy(copy = null)) })
    }

    @Test fun `a link to a site that Ferry reads`() {
        val item = read(fixture("link-youtube")).single()
        assertEquals("https://youtu.be/4arBraMyp0Q", item.url)
        assertEquals("youtube 1", item.id)
    }

    /** The sign-in is offered for the shared link, and Reddit has none. */
    @Test fun `a linked post that needs an account`() {
        other = { throw LoginNeeded() }
        val failure = assertThrows(ShareFailure::class.java) { read(Reddit.Page("1", "a", emptyList(), "https://www.instagram.com/p/a/", null, null)) }
        assertTrue(failure !is LoginNeeded)
        assertEquals(R.string.login_required, failure.messageRes)
    }

    @Test fun `addresses of a video and of a picture need no page`() {
        assertEquals("https://v.redd.it/abc/DASHPlaylist.mpd", read("https://v.redd.it/abc").single().id)
        assertEquals("https://i.redd.it/abc.png", read("https://preview.redd.it/some-title-v0-abc.png?width=640&s=1").single().url)
        assertEquals(emptyList<String>(), opened)
    }
}
