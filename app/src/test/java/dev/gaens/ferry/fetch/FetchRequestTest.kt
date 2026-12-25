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
import org.junit.Test

class FetchRequestTest {
    private val choice = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val items = (1..Listing.MAX_ITEMS).map {
        MediaItem("https://example.com/${"x".repeat(200)}/$it", MediaInfo("Title $it", null, "example.com", true, setOf(720), null, null), id = "site $it")
    }

    @Test fun `a job's input holds a whole playlist`() {
        val request = FetchRequest.of(ShareAction.SAVE, choice, "https://example.com/list", items, items)
        assertEquals(Listing.MAX_ITEMS, request.picks.toSet().size)
        assertEquals(request, FetchRequest.from(request.toData())) // WorkManager throws above 10 KB
    }

    @Test fun `the only item of a link goes along`() {
        val request = FetchRequest.of(ShareAction.SEND, choice, "https://example.com/a", items.take(1), items.take(1))
        assertEquals("site 1", request.target?.id)
        assertEquals(request, FetchRequest.from(request.toData()))
    }
}
