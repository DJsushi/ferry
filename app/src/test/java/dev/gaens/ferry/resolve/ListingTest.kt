package dev.gaens.ferry.resolve

import com.fasterxml.jackson.databind.node.ObjectNode
import com.yausername.youtubedl_android.YoutubeDL
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.resolve.x.XPhotos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** On what yt-dlp 2026.12.12 printed for real posts, shortened. */
class ListingTest {
    private fun out(name: String) = javaClass.getResource("/items/$name.txt")!!.readText()

    private fun x(name: String, out: String = out(name)) = XPhotos.add(out, Listing.parse(out, POST, "x.com"), "x.com")

    @Test fun `instagram videos keep the post's address and their place in it`() {
        val items = Listing.parse(out("instagram_videos"), POST, "instagram.com")
        assertEquals(listOf("Instagram BQ0dSaohpPW", "Instagram BQ0dTpOhuHT", "Instagram BQ0dT7RBFeF"), items.map { it.id })
        assertEquals(listOf(1, 2, 3), items.map { it.index })
        assertEquals(setOf(POST), items.map { it.url }.toSet())
        assertEquals("Post by instagram", items[0].post)
        assertTrue(items.all { it.info.hasVideo && !it.info.photo && !it.listed && it.info.thumbnail != null })
    }

    @Test fun `instagram photos are the last picture of each item`() {
        val items = Listing.parse(out("instagram_photos"), POST, "instagram.com")
        assertEquals(3, items.size)
        assertTrue(items.all { it.info.photo && !it.info.hasVideo && it.url.startsWith("https://instagram.") && it.url.endsWith(".jpg") })
        assertEquals(3, items.map { it.url }.toSet().size)
        assertEquals("Photo by natgeo", items[0].info.title)
    }

    @Test fun `an instagram post is named by its account and caption, without the credit in front`() {
        val out = out("instagram_caption")
        assertEquals(setOf("natgeo - Monkeys & humans, humans & monkeys. Both doing what they do best."), Listing.parse(out, POST, "instagram.com").map { it.post }.toSet())
        fun name(caption: String?): String? {
            val item = YoutubeDL.objectMapper.readTree(out.lines()[0]) as ObjectNode
            return Listing.parse(item.put("description", caption).toString(), POST, "instagram.com")[0].post
        }
        assertEquals("natgeo - A walk by @someone", name("\n A walk by @someone \nand more"))
        assertEquals("natgeo - Monkeys", name("Photos by @one and @two | Monkeys"))
        assertEquals("natgeo - Photos by @someone", name("Photos by @someone")) // nothing else to say
        assertEquals("Post by natgeo", name(" \n"))
        assertEquals("Post by natgeo", name(null))
    }

    @Test fun `a playlist gives titles, lengths and each video's own address`() {
        val items = Listing.parse(out("youtube_playlist"), "https://www.youtube.com/playlist?list=PL", "youtube.com")
        assertEquals(11, items.size)
        assertTrue(items.all { it.listed && it.info.hasVideo && it.info.thumbnail != null })
        assertEquals("https://www.youtube.com/watch?v=8GIbOJtUw8w", items[1].url)
        assertEquals("youtube 8GIbOJtUw8w", items[1].id) // as when the video is shared by itself
        assertEquals(848, items[1].info.duration)
        assertEquals("Data Analysis with Dr Mike Pound", items[1].post)
        assertEquals(1, items[1].index)
    }

    @Test fun `a facebook video whose codecs are unknown is a video`() {
        val info = Listing.parse(out("facebook_no_codecs"), POST, "fb.watch").single().info
        assertTrue(info.hasVideo)
        assertTrue(info.streams.all { it.hasVideo && it.hasAudio })
    }

    @Test fun `a soundcloud preview is known by its formats, not by its length`() {
        fun preview(out: String) = Listing.parse(out, POST, "soundcloud.com").single().info.preview
        assertTrue(preview(out("soundcloud_preview")))
        assertFalse(preview(out("soundcloud_track")))
        assertFalse(preview((YoutubeDL.objectMapper.readTree(out("soundcloud_track")) as ObjectNode).put("duration", 30.0).toString()))
        assertFalse(preview((YoutubeDL.objectMapper.readTree(out("soundcloud_preview")) as ObjectNode).put("extractor", "other").toString()))
    }

    @Test fun `a facebook title comes without the numbers in front`() {
        assertTrue(Listing.parse(out("facebook_reel"), POST, "facebook.com")[0].info.title.startsWith("When your trying to help"))
        fun title(title: String, extractor: String = "facebook"): String {
            val item = YoutubeDL.objectMapper.readTree(out("facebook_reel")) as ObjectNode
            return Listing.parse(item.put("title", title).put("extractor", extractor).toString(), POST, "facebook.com")[0].info.title
        }
        assertEquals("Cats | Dogs", title("1.2M views · 30K reactions | Cats | Dogs"))
        assertEquals("Cats", title("12 reactions | Cats"))
        assertEquals("Cats", title("1 view | Cats"))
        assertEquals("Best views | Alps", title("Best views | Alps"))
        assertEquals("9 views | ", title("9 views | ")) // nothing else to show
        assertEquals("9 views | Rome", title("9 views | Rome", "youtube"))
    }

    @Test fun `x videos`() {
        val items = x("x_videos")
        assertEquals(listOf(1, 2, 3, 4), items.map { it.index })
        assertEquals("Ultima - Test #1", items[0].info.title)
        assertEquals(4, items[0].info.duration)
        assertEquals(listOf("twitter 1577719236209922048", "twitter 1577719236201414657"), items.take(2).map { it.id })
    }

    @Test fun `x photos, not the page that the post links to`() {
        val items = x("x_photos_and_link")
        assertEquals(7, items.size)
        assertTrue(items.all { it.info.photo })
        assertEquals("https://pbs.twimg.com/media/HY9oPZjW8AA6ZJJ.jpg?name=orig", items[0].url)
        assertTrue(items[0].info.title, items[0].info.title.startsWith("NASA - Seven images. Hundreds of thousands"))
        assertTrue("t.co" !in items[0].info.title)
        assertEquals(1, x("x_photo").size)
    }

    @Test fun `x photos and videos keep the post's order`() {
        // No such post was at hand: the four videos of one, with a photo put between them.
        val lines = out("x_videos").lines()
        val i = lines.indexOfFirst { "TweetResultByRestId" in it } + 1
        val page = String(java.util.Base64.getDecoder().decode(lines[i]))
            .replaceFirst("""}, {"type": "video", "id_str": "1577719236201414657"""", """}, {"type": "photo", "id_str": "7", "media_url_https": "https://pbs.twimg.com/media/A.jpg"}, {"type": "video", "id_str": "1577719236201414657"""")
        val mixed = lines.toMutableList().also { it[i] = java.util.Base64.getEncoder().encodeToString(page.toByteArray()) }.joinToString("\n")
        val items = x("", mixed)
        assertEquals(listOf(false, true, false, false, false), items.map { it.info.photo })
        assertEquals(listOf(1, 1, 2, 3, 4), items.map { it.index })
    }

    // yt-dlp only says "No video could be found in this tweet", as for a post without any.
    @Test fun `x hides a sensitive post from visitors`() {
        assertTrue(XPhotos.hidden(out("x_sensitive")))
        for (name in listOf("x_removed", "x_photo", "x_videos", "x_mixed", "x_photos_and_link")) assertFalse(name, XPhotos.hidden(out(name)))
        assertFalse(XPhotos.hidden(""))
    }

    @Test fun `an x post's videos are named like its photos`() {
        val items = x("x_mixed")
        assertEquals(listOf(false, true, true), items.map { it.info.photo })
        val name = "Minnesota Football - Kicked off training camp with some fuel from @bucadibeppo 🍝 🙌 #RTB #SkiUMah #Gophers"
        assertEquals(listOf(name, name, name), items.map { it.info.title })
        assertEquals(listOf(name, name, name), items.map { it.post })
    }

    @Test fun `no items in an answer without any`() {
        assertEquals(emptyList<MediaItem>(), x("", "[twitter] Extracting URL\nnot base64!\n"))
    }

    @Test fun `only sites that list a playlist page by page are asked for a whole one`() {
        for (site in listOf("youtube.com", "youtu.be", "music.youtube.com", "soundcloud.com", "on.soundcloud.com"))
            assertEquals(site, listOf("--playlist-end", "10000", "--lazy-playlist"), Listing.limit(site))
        for (site in listOf("tiktok.com", "vm.tiktok.com", "instagram.com", "x.com", "facebook.com"))
            assertEquals(site, listOf("--playlist-end", "300"), Listing.limit(site))
    }

    @Test fun `one choice fits each item`() {
        val hd = Choice(MediaType.VIDEO, Quality.Height(1080), Format.MP4)
        val videos = Listing.parse(out("instagram_videos"), POST, "instagram.com")
        assertEquals(Quality.Height(480), Options.fit(hd, videos[0].info).quality) // 640 px on its smaller side
        val photo = Listing.parse(out("instagram_photos"), POST, "instagram.com")[0]
        assertEquals(Options.PHOTO, Options.fit(hd, photo.info))

        val offer = Options.offer(listOf(photo.info, videos[0].info, videos[1].info.copy(heights = setOf(1080))))
        assertEquals(listOf(Quality.Best, Quality.Height(1080), Quality.Height(720), Quality.Height(480)), offer.qualities(MediaType.VIDEO))
        assertEquals(listOf(MediaType.PHOTO), Options.offer(listOf(photo.info)).types)
    }

    private companion object {
        const val POST = "https://example.com/post"
    }
}
