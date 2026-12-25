package dev.gaens.ferry.recent

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.ShareAction.SAVE
import dev.gaens.ferry.share.ShareAction.SEND
import java.io.File
import java.io.RandomAccessFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RecentDownloadsTest {
    @get:Rule val folder = TemporaryFolder()
    private val day = 24 * 3_600_000L
    private val now = 1_800_000_000_000L
    private val p720 = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
    private val p1080 = p720.copy(quality = Quality.Height(1080))
    private val sent by lazy { folder.newFolder("sent") }
    /** Saved files that still exist, by URI. */
    private val saved = mutableSetOf<String>()
    private val cancelled = mutableListOf<Int>()

    /** A freshly opened store on the same file, as after an app restart. */
    private fun <T> reopened(block: suspend (RecentDownloads) -> T): T = runBlocking {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { File(folder.root, "r.preferences_pb") }
        try { block(RecentDownloads(store, sent, { it in saved }, { cancelled += it })) } finally { job.cancelAndJoin() }
    }

    /** A record whose file exists; a sent one takes [mb] megabytes. */
    private fun download(item: String, daysAgo: Int = 0, action: ShareAction = SEND, choice: Choice = p720, mb: Int = 0): Download {
        val location = if (action == SEND) "$item ${choice.quality}.mp4" else "content://media/$item"
        if (action == SEND) File(sent, location).let { f -> RandomAccessFile(f, "rw").use { it.setLength(mb * 1_000_000L) } } else saved += location
        return Download(item, "Title of $item", "youtube.com", "https://i.ytimg.com/$item", choice, action, now - daysAgo * day, location, "video/mp4", job = item.hashCode())
    }

    private suspend fun RecentDownloads.items() = all.first().map { it.item }
    private fun files() = sent.list()!!.map { it.substringBefore(' ') }.toSet()

    @Test fun `records survive a reload, last used first`() {
        val video = download("youtube a", daysAgo = 2)
        val song = download("spotify b", daysAgo = 1, action = SAVE, choice = Choice(MediaType.AUDIO, Quality.Best, Format.MP3)).copy(thumbnail = null)
        reopened { it.add(video, now); it.add(song, now) }
        assertEquals(listOf(song, video), reopened { it.all.first() })
    }

    @Test fun `only the same item with the same choice matches`() = reopened {
        it.add(download("a"), now)
        assertEquals("a", it.reuse("a", p720, SEND, null, now)?.item)
        assertNull(it.reuse("a", p1080, SEND, null, now))
        assertNull(it.reuse("a", p720.copy(format = Format.ORIGINAL), SEND, null, now))
        assertNull(it.reuse("b", p720, SEND, null, now))
        assertEquals(setOf(p720), it.choices("a"))
        assertEquals(emptySet<Choice>(), it.choices("b"))
    }

    @Test fun `save and send can use each other's file, their own first`() = reopened {
        it.add(download("a", action = SEND), now)
        assertEquals(SEND, it.reuse("a", p720, SAVE, null, now)?.action)
        it.add(download("a", action = SAVE), now)
        assertEquals(SAVE, it.reuse("a", p720, SAVE, null, now)?.action)
        assertEquals(SEND, it.reuse("a", p720, SEND, null, now)?.action)
    }

    @Test fun `a file that is gone is not reused and its entry goes`() = reopened {
        it.add(download("sent"), now)
        it.add(download("saved", action = SAVE), now)
        sent.listFiles()!!.forEach { f -> f.delete() }
        saved.clear()
        assertNull(it.reuse("sent", p720, SEND, null, now))
        assertNull(it.reuse("saved", p720, SAVE, null, now))
        it.clean(now)
        assertEquals(emptyList<String>(), it.items())
    }

    @Test fun `next day, sent files are still there`() = reopened {
        it.add(download("a", daysAgo = 1), now)
        it.clean(now)
        assertEquals(setOf("a"), files())
    }

    @Test fun `after the period a sent file goes with its notification, a saved one stays`() = reopened {
        it.add(download("new"), now)
        it.add(download("sent", daysAgo = 8).copy(used = now), now)
        it.add(download("saved", action = SAVE), now)
        it.clean(now + 7 * day)
        assertEquals(3, it.items().size)
        it.clean(now + 7 * day + 1)
        assertEquals(emptyList<String>(), it.items())
        assertEquals(emptySet<String>(), files())
        assertEquals(setOf("content://media/saved"), saved)
        assertEquals(setOf("new".hashCode(), "sent".hashCode()), cancelled.toSet())
    }

    @Test fun `sending again restarts the period`() = reopened {
        it.add(download("a", daysAgo = 6), now)
        it.add(download("b", daysAgo = 6), now)
        it.reuse("a", p720, SEND, 42, now)
        assertEquals(listOf("a", "b"), it.items())
        it.clean(now + 2 * day)
        assertEquals(setOf("a"), files())
        // The notification that now offers the file is the new job's.
        it.clean(now + 8 * day)
        assertEquals(listOf("b".hashCode(), 42), cancelled)
    }

    @Test fun `over the space the longest unused sent files go first`() = reopened {
        it.setLimits(Limits(days = 7, megabytes = 500), now)
        it.add(download("old", daysAgo = 3, mb = 200), now)
        it.add(download("mid", daysAgo = 2, mb = 200), now)
        it.add(download("saved", daysAgo = 4, action = SAVE), now)
        assertEquals(setOf("old", "mid"), files())
        it.add(download("new", mb = 200), now)
        assertEquals(setOf("mid", "new"), files())
        assertEquals(listOf("new", "mid", "saved"), it.items())
    }

    @Test fun `a file larger than the space is kept, all others go`() = reopened {
        it.setLimits(Limits(days = 7, megabytes = 500), now)
        it.add(download("small", daysAgo = 1, mb = 1), now)
        it.add(download("huge", mb = 600), now)
        assertEquals(setOf("huge"), files())
    }

    @Test fun `lower limits apply at once and survive a reload`() {
        reopened {
            assertEquals(Limits(days = 7, megabytes = 2000), it.limits.first())
            it.add(download("a", daysAgo = 5, mb = 500), now)
            it.add(download("b", daysAgo = 2, mb = 500), now)
            it.add(download("c", daysAgo = 0, mb = 500), now)
            it.setLimits(Limits(days = 7, megabytes = 1000), now)
            assertEquals(setOf("b", "c"), files())
            it.setLimits(Limits(days = 1, megabytes = 1000), now)
            assertEquals(setOf("c"), files())
        }
        assertEquals(Limits(days = 1, megabytes = 1000), reopened { it.limits.first() })
    }

    @Test fun `removing deletes the private copy but never a saved file`() = reopened {
        val video = download("a")
        val song = download("b", action = SAVE)
        it.add(video, now); it.add(song, now)
        it.remove(video); it.remove(song)
        assertEquals(emptyList<String>(), it.items())
        assertEquals(emptySet<String>(), files())
        assertEquals(setOf("content://media/b"), saved)
        assertNull(it.reuse("a", p720, SEND, null, now))
    }

    @Test fun `a file nobody remembers goes after the period`() = reopened {
        File(sent, "lost.mp4").apply { writeText("x"); setLastModified(now - 8 * day) }
        File(sent, "arriving.mp4").apply { writeText("x"); setLastModified(now) } // its record is about to be written
        it.clean(now)
        assertEquals(setOf("arriving.mp4"), files())
    }

    @Test fun `files sent together do not push each other out`() = reopened {
        it.setLimits(Limits(7, 500), now)
        it.add(download("old", daysAgo = 1, mb = 100), now)
        val batch = listOf("a", "b", "c").mapIndexed { i, name -> download(name, mb = 400).copy(job = 7, used = now - i) }
        it.add(batch, now)
        assertEquals(listOf("a", "b", "c"), it.items())
        assertEquals(setOf("a", "b", "c"), files())
        assertEquals(batch, it.handedOver(7))
    }
}
