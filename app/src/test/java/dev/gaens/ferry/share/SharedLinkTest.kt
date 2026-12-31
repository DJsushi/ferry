package dev.gaens.ferry.share

import dev.gaens.ferry.share.SharedLink.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SharedLinkTest {
    private fun parse(text: String) = SharedLink.parse(text)!!

    @Test fun `link wrapped in a sentence`() {
        val link = parse("Check out this song https://open.spotify.com/track/abc?si=x")
        assertEquals("https://open.spotify.com/track/abc?si=x", link.url)
    }

    @Test fun `first of several links wins`() {
        assertEquals("https://a.com/1", parse("https://a.com/1 and http://b.com/2").url)
    }

    @Test fun `trailing sentence punctuation dropped`() {
        assertEquals("https://x.com/a", parse("look (https://x.com/a).").url)
    }

    @Test fun `text without a link`() {
        assertNull(SharedLink.parse("just words, ftp://nope.com and www.example.com"))
        assertNull(SharedLink.parse(""))
    }

    @Test fun `mobile and desktop links share a site`() {
        assertEquals("reddit.com", parse("https://m.reddit.com/r/x/comments/1").site)
        assertEquals("reddit.com", parse("https://www.reddit.com/r/x/comments/1").site)
        assertEquals("reddit.com", parse("HTTPS://WWW.Reddit.COM/r/x").site)
    }

    @Test fun `youtube music kept apart from youtube`() {
        assertEquals("music.youtube.com", parse("https://music.youtube.com/watch?v=x").site)
        assertEquals("youtube.com", parse("https://m.youtube.com/watch?v=x").site)
    }

    @Test fun `spotify track with and without si`() {
        assertEquals(Kind.SpotifyTrack("4uLU6hMCjMI75M1A2tKUQC"),
            parse("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=abc123").kind)
        assertEquals(Kind.SpotifyTrack("4uLU6hMCjMI75M1A2tKUQC"),
            parse("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC").kind)
        assertEquals(Kind.SpotifyTrack("4uLU6hMCjMI75M1A2tKUQC"),
            parse("https://open.spotify.com/intl-de/track/4uLU6hMCjMI75M1A2tKUQC?si=x").kind)
    }

    @Test fun `spotify albums, playlists and artists, however they are shared`() {
        for (type in listOf("album", "playlist", "artist")) for (address in listOf("$type/37i9dQZF1DX", "intl-de/$type/37i9dQZF1DX", "intl-pt-br/$type/37i9dQZF1DX?si=x")) {
            val link = parse("https://open.spotify.com/$address")
            assertEquals(address, Kind.SpotifyList(type, "37i9dQZF1DX"), link.kind)
            assertFalse(address, link.holdsOne) // or a save with a default would skip the picker
        }
    }

    @Test fun `spotify podcasts are told apart from songs`() {
        for (address in listOf("show/4rOoJ6Egrf8K2IrywzwOMk", "episode/4IzES2K6QVEEjWDU8bkwim?si=x", "intl-de/episode/4IzES2K6QVEEjWDU8bkwim")) {
            assertEquals(address, Kind.SpotifyPodcast, parse("https://open.spotify.com/$address").kind)
        }
    }

    @Test fun `only the named sites are supported`() {
        for (host in listOf(
            "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be", "www.instagram.com", "instagr.am",
            "x.com", "mobile.twitter.com", "old.reddit.com", "redd.it", "v.redd.it", "open.spotify.com", "www.tiktok.com", "vm.tiktok.com",
            "vt.tiktok.com", "m.facebook.com", "web.facebook.com", "fb.watch", "soundcloud.com", "m.soundcloud.com", "on.soundcloud.com",
            "WWW.TikTok.COM", "youtube.com:443",
        )) assertTrue(host, parse("https://$host/a").supported)
        for (host in listOf(
            "example.com", "vimeo.com", "notreddit.com", "reddit.com.example.org", "netflix.com", "x.com.co", "youtube.co", "reddit.com@example.org",
        )) assertFalse(host, parse("https://$host/a").supported)
    }

    @Test fun `every supported link belongs to an app`() {
        fun app(host: String) = parse("https://$host/a").app
        assertEquals(SupportedApp.YOUTUBE, app("m.youtube.com"))
        assertEquals(SupportedApp.YOUTUBE, app("youtu.be"))
        assertEquals(SupportedApp.YOUTUBE_MUSIC, app("music.youtube.com"))
        assertEquals(SupportedApp.INSTAGRAM, app("instagr.am"))
        assertEquals(SupportedApp.X, app("mobile.twitter.com"))
        assertEquals(SupportedApp.REDDIT, app("v.redd.it"))
        assertEquals(SupportedApp.TIKTOK, app("vm.tiktok.com"))
        assertEquals(SupportedApp.FACEBOOK, app("fb.watch"))
        assertEquals(SupportedApp.SOUNDCLOUD, app("on.soundcloud.com"))
        assertEquals(SupportedApp.SPOTIFY, app("open.spotify.com"))
        assertNull(app("vimeo.com"))
    }

    @Test fun `the README shows the same apps`() {
        val shown = Regex("""<img src="(docs/sites/[^"]+)"[^>]*> \| ([^|]+)""").findAll(File("../README.md").readText()).toList()
        assertEquals(SupportedApp.entries.map { it.label }, shown.map { it.groupValues[2].replace("&nbsp;", " ").trim() })
        for (icon in shown) assertTrue(icon.groupValues[1], File("../${icon.groupValues[1]}").exists())
    }

    @Test fun `other links`() {
        assertEquals(Kind.Other, parse("https://www.instagram.com/p/abc/").kind)
        assertEquals(Kind.Other, parse("https://open.spotify.com/").kind)
        assertEquals(Kind.Other, parse("https://spotify.com/track/abc").kind)
    }

    @Test fun `tracking parameters are no part of what a link means`() {
        fun clean(url: String) = parse(url).withoutTracking().url
        assertEquals("https://youtu.be/abc", clean("https://youtu.be/abc?si=x1"))
        assertEquals("https://youtu.be/abc?t=10", clean("https://youtu.be/abc?si=x1&t=10"))
        assertEquals("https://www.youtube.com/watch?v=abc", clean("https://www.youtube.com/watch?v=abc&feature=shared"))
        assertEquals("https://www.instagram.com/reel/A/", clean("https://www.instagram.com/reel/A/?igsh=MWQ1&utm_source=ig_web_copy_link"))
        assertEquals("https://x.com/a?size=2&side=1#top", clean("https://x.com/a?size=2&side=1#top"))
    }

    // Seen on 2026-12-27: Instagram's app adds a parameter with another name and value at every share.
    @Test fun `an Instagram post is the same link at every share`() {
        fun clean(url: String) = parse(url).withoutTracking()
        for (url in listOf("https://www.instagram.com/p/A_-1/?hvrq=MWQ1", "https://www.instagram.com/p/A_-1/?cnvx=ZDNl", "https://www.instagram.com/p/A_-1?img_index=2")) {
            assertEquals("https://www.instagram.com/p/A_-1/", clean(url).url)
            assertEquals("instagram.com", clean(url).site)
        }
        assertEquals("https://www.instagram.com/stories/a_.b/12/", clean("https://www.instagram.com/stories/a_.b/12?utm_source=ig_story_item_share&cnvx=ZDNl").url)
        assertEquals("https://www.instagram.com/s/abc?story_media_id=1", clean("https://www.instagram.com/s/abc?story_media_id=1").url)
    }

    // X's app adds these two at every share, with another value of t each time.
    @Test fun `an X post is the same link at every share`() {
        for (url in listOf("https://x.com/NASA/status/1?s=46&t=aB_-1", "https://x.com/NASA/status/1?s=46&t=zZ9", "https://twitter.com/NASA/status/1/photo/1")) {
            assertEquals("https://x.com/NASA/status/1", parse(url).withoutTracking().url)
        }
        assertEquals("https://x.com/i/spaces/1?s=20", parse("https://x.com/i/spaces/1?s=20").withoutTracking().url)
    }

    // Seen on 2026-12-30: the app adds parameters whose values change at every share.
    @Test fun `a YouTube post is the same link at every share, and may hold several photos`() {
        for (url in listOf("https://youtube.com/post/Ugkx_-1?surface=shorts&data=a&is=b", "https://youtube.com/post/Ugkx_-1?is=c")) {
            assertEquals("https://www.youtube.com/post/Ugkx_-1", parse(url).withoutTracking().url)
            assertEquals("youtube.com", parse(url).withoutTracking().site)
            assertFalse(parse(url).holdsOne)
        }
    }

    @Test fun `links known to hold one item`() {
        for (url in listOf(
            "https://www.youtube.com/watch?v=a&list=b", "https://youtu.be/a", "https://m.youtube.com/watch?app=x&v=a", "https://youtube.com/shorts/a",
            "https://www.instagram.com/reel/a/", "https://www.instagram.com/someone/reel/a/", "https://v.redd.it/a", "https://i.redd.it/a.png", "https://vm.tiktok.com/a", "https://vm.tiktok.com/a/?_r=1",
            "https://www.tiktok.com/@a.b/video/1", "https://www.tiktok.com/@a.b/video/1?_r=1", "https://www.tiktok.com/t/a/",
            "https://open.spotify.com/track/abc",
        )) assertTrue(url, parse(url).holdsOne)
        for (url in listOf(
            "https://www.youtube.com/playlist?list=b", "https://www.instagram.com/p/a/", "https://x.com/a/status/1", "https://soundcloud.com/a/sets/b",
            "https://www.reddit.com/r/x/s/a", "https://www.reddit.com/r/x/comments/1/", "https://redd.it/1",
            "https://notreddit.com/a", "https://www.tiktok.com/@a.b", "https://www.tiktok.com/@a.b/?_r=1",
        )) assertFalse(url, parse(url).holdsOne)
    }
}
