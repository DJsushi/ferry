package dev.gaens.ferry.recent

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Fate.CLEANED
import dev.gaens.ferry.recent.Fate.MISSING
import dev.gaens.ferry.recent.Fate.SAVED
import dev.gaens.ferry.recent.Fate.SENT
import dev.gaens.ferry.share.ShareAction
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the second line of a row says. */
class DetailsTest {
    private val mp4 = Choice(MediaType.VIDEO, Quality.Height(1080), Format.MP4)
    private val mp3 = Choice(MediaType.AUDIO, Quality.Bitrate(320), Format.MP3)
    private fun file(choice: Choice = mp4, action: ShareAction = ShareAction.SEND, site: String = "reddit.com") = Download("a", "A", site, null, choice, action, 1, "a", "video/mp4", 1)
    private fun Download.gone() = copy(location = null)
    private fun Download.failed() = copy(location = null, failed = Failed(Reason.NO_ANSWER))
    private val sent = file()
    private val saved = file(action = ShareAction.SAVE)

    @Test fun `a single file has its choice and what became of it`() {
        assertEquals(Details(listOf(MediaType.VIDEO), mp4, SAVED), listOf(saved).details())
        assertEquals(Details(listOf(MediaType.AUDIO), mp3, SENT), listOf(file(mp3)).details())
        assertEquals(Details(listOf(MediaType.PHOTO), Options.PHOTO, SENT), listOf(file(Options.PHOTO)).details())
    }

    @Test fun `deleted stands in place of saved and sent`() {
        for ((file, fate) in listOf(sent to CLEANED, saved to MISSING)) assertEquals(Details(listOf(MediaType.VIDEO), mp4, fate), listOf(file.gone()).details())
        assertEquals(Details(listOf(MediaType.VIDEO), mp4, MISSING, 2), (List(7) { saved } + List(2) { saved.gone() }).details())
        assertEquals(MISSING to null, List(3) { saved.gone() }.details().run { fate to count })
    }

    @Test fun `what Ferry cleaned up of a share is counted, unless it is all`() {
        assertEquals(CLEANED to 3, (List(6) { sent } + List(3) { sent.gone() }).details().run { fate to count })
        assertEquals("with saved ones that are there", CLEANED to 1, listOf(sent, saved, sent.gone()).details().run { fate to count })
        assertEquals(CLEANED to null, List(3) { sent.gone() }.details().run { fate to count })
    }

    @Test fun `cleaned up and deleted elsewhere in one share are missing together`() {
        val gone = listOf(sent.gone(), saved.gone(), sent.gone())
        assertEquals(MISSING to 3, (gone + sent + saved).details().run { fate to count })
        assertEquals("nothing is left", MISSING to 3, gone.details().run { fate to count })
    }

    @Test fun `failed ones are not counted among those cleaned up or missing`() {
        assertEquals(CLEANED to 1, listOf(sent.failed(), sent, sent.gone()).details().run { fate to count })
        assertEquals("all others", CLEANED to null, listOf(sent.failed(), sent.gone()).details().run { fate to count })
        assertEquals("a failed save", CLEANED to null, listOf(saved.failed(), sent.gone()).details().run { fate to count })
        assertEquals(MISSING to 2, listOf(sent.failed(), sent.gone(), saved.gone()).details().run { fate to count })
    }

    @Test fun `files of one choice share it, of others each type is named once`() {
        assertEquals(Details(listOf(MediaType.VIDEO), mp4, SENT), listOf(sent, sent).details())
        assertEquals(Details(listOf(MediaType.VIDEO), null, SENT), listOf(sent, file(mp4.copy(quality = Quality.Best))).details())
        assertEquals(Details(listOf(MediaType.VIDEO, MediaType.PHOTO), null, SENT), listOf(file(Options.PHOTO), sent, file(Options.PHOTO)).details())
        assertEquals(listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.PHOTO), listOf(file(Options.PHOTO), file(mp3), sent).details().types) // as the filters of the search
    }

    @Test fun `only some saved are counted`() {
        assertEquals(SAVED to 2, listOf(sent, saved, sent, saved, sent).details().run { fate to count })
        assertEquals(SAVED to null, listOf(saved, saved).details().run { fate to count })
    }

    @Test fun `what failed was neither saved nor deleted`() {
        assertEquals(Details(listOf(MediaType.VIDEO), mp4, SAVED), listOf(saved, saved.failed()).details())
        assertEquals(MISSING to null, listOf(saved.gone(), saved.failed()).details().run { fate to count })
        assertEquals(Details(listOf(MediaType.VIDEO), mp4, null), List(3) { saved.failed() }.details())
    }

    @Test fun `only a site without a logo is named`() {
        assertEquals(null, listOf(file(site = "music.youtube.com")).details().site)
        assertEquals("vimeo.com", listOf(file(site = "vimeo.com")).details().site)
    }
}
