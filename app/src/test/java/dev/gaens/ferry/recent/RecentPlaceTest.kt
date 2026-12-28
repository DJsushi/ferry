package dev.gaens.ferry.recent

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The spot that "Groups" and "Files" have in common. */
@RunWith(AndroidJUnit4::class)
class RecentPlaceTest {
    private var time = 1_800_000_000_000
    /** Each older than the one before. */
    private fun file(title: String, job: Int, failed: Boolean = false) = Download(
        title, title, "soundcloud.com", null, Choice(MediaType.AUDIO, Quality.Best, Format.MP3), ShareAction.SAVE, time--, if (failed) null else "content://$title", "audio/mpeg", job, "Set $job",
        failed = if (failed) Failed(Reason.NO_ANSWER) else null,
    )

    // The row that belongs to another

    private val songs = (1..9).map { file("Song $it", 7) }
    private val half = listOf(file("Lost 1", 8, failed = true), file("Lost 2", 8, failed = true), file("Kept", 8))
    private val lost = listOf(file("Gone 1", 9, failed = true), file("Gone 2", 9, failed = true))
    private val files = rows(songs + half + lost, emptyList(), together = true)
    private val groups = rows(null, (songs + half + lost).groups())
    private fun toFiles(key: String) = counterpart(key, groups, files)
    private fun toGroups(key: String) = counterpart(key, files, groups)

    @Test fun `a group leads to its first file`() = assertEquals(songs[0].key, toFiles("7"))

    @Test fun `each file leads to its group`() {
        for (song in songs) assertEquals("7", toGroups(song.key))
        assertEquals("8", toGroups(half[2].key))
    }

    @Test fun `the failures of a share, which are one row, lead to its group and back`() {
        for (job in listOf("8", "9")) {
            assertEquals("together $job", toFiles(job))
            assertEquals(job, toGroups("together $job"))
        }
    }

    @Test fun `a header and a running share lead to the same one`() {
        for (key in listOf("day 20816", "month 2026 2", "running", "running 7")) {
            assertEquals(key, toFiles(key))
            assertEquals(key, toGroups(key))
        }
    }
}
