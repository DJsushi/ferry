package dev.gaens.ferry.fetch

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.share.ShareAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FetchRequestTest {
    private val choice = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val items = (1..MAX_PICKS).map {
        MediaItem("https://example.com/${"x".repeat(200)}/$it", MediaInfo("Title $it", null, "example.com", true, setOf(720), null, null), id = "site $it")
    }

    @Test fun `a job's input holds a whole playlist`() {
        val request = FetchRequest.of(ShareAction.SAVE, choice, "https://example.com/list", items, items)
        assertEquals(MAX_PICKS, request.picks.toSet().size)
        assertEquals(request, FetchRequest.from(request.toData())) // WorkManager throws above 10 KB
    }

    @Test fun `another try knows its share`() {
        val request = FetchRequest(ShareAction.SAVE, choice, "https://example.com/list", picks = listOf(1), retryOf = -5)
        assertEquals(request, FetchRequest.from(request.toData()))
        assertNull(FetchRequest.from(request.copy(retryOf = null).toData()).retryOf)
    }

    @Test fun `the only item of a link goes along`() {
        val request = FetchRequest.of(ShareAction.SEND, choice, "https://example.com/a", items.take(1), items.take(1))
        assertEquals("site 1", request.target?.id)
        assertEquals(request, FetchRequest.from(request.toData()))
        assertNull(request.size)
    }

    @Test fun `a song's tags go along`() {
        val target = FetchTarget("https://music.youtube.com/watch?v=x", "Song", artist = "A", album = "B", year = 1987, number = 7)
        val request = FetchRequest(ShareAction.SAVE, Choice(MediaType.AUDIO, Quality.Best, Format.MP3), "https://open.spotify.com/track/x", target)
        assertEquals(request, FetchRequest.from(request.toData()))
    }

    @Test fun `a song is the same under two Spotify ids when all that is compared is equal`() {
        val song = FetchTarget("https://music.youtube.com/watch?v=x", "Song", artist = "A, B", album = "C", year = 1987, id = "spotify 1", number = 7)
        assertNotNull(song.song)
        assertEquals(song.song, song.copy(id = "spotify 2", year = 1988, cover = "https://i.scdn.co/other").song)
        val others = listOf(
            song.copy(url = "https://music.youtube.com/watch?v=y"), song.copy(title = "Song (Live)"), song.copy(artist = "A"),
            song.copy(album = "Best of C"), song.copy(album = null), song.copy(number = 8), song.copy(number = null),
        )
        assertEquals(others.size + 1, (others + song).map { it.song }.toSet().size)
    }

    @Test fun `only a link from Spotify tells which song it is`() {
        assertNull(FetchTarget("https://music.youtube.com/watch?v=x", "Song", id = "youtube x").song)
        assertNull(FetchTarget("https://example.com/a", "Video").song)
    }

    @Test fun `the size goes along where it is known`() {
        val photo = Listing.photo("site 1", "https://example.com/a.jpg", null, "Photo", "example.com", null)
        val item = photo.copy(info = photo.info.copy(streams = photo.info.streams.map { it.copy(size = 5000) }))
        val request = FetchRequest.of(ShareAction.SEND, choice, "https://example.com/a", listOf(item), listOf(item))
        assertEquals(5000L, FetchRequest.from(request.toData()).size)
    }
}
