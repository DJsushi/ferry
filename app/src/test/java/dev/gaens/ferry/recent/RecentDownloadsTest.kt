package dev.gaens.ferry.recent

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.ShareAction.SAVE
import dev.gaens.ferry.share.ShareAction.SEND
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    /** Saved files that Ferry looked for. */
    private val looked = mutableListOf<String>()

    /** A freshly opened store on the same file, as after an app restart. */
    private fun <T> reopened(block: suspend (RecentDownloads) -> T): T = runBlocking {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { File(folder.root, "r.preferences_pb") }
        try { block(RecentDownloads(store, sent, { looked += it; it in saved }, { cancelled += it })) } finally { job.cancelAndJoin() }
    }

    /** A record whose file exists; a sent one takes [mb] megabytes. */
    private fun download(item: String, daysAgo: Int = 0, action: ShareAction = SEND, choice: Choice = p720, mb: Int = 0): Download {
        val location = if (action == SEND) "$item ${choice.quality}.mp4" else "content://media/$item"
        if (action == SEND) File(sent, location).let { f -> RandomAccessFile(f, "rw").use { it.setLength(mb * 1_000_000L) } } else saved += location
        return Download(item, "Title of $item", "youtube.com", "https://i.ytimg.com/$item", choice, action, now - daysAgo * day, location, "video/mp4", job = item.hashCode())
    }

    private suspend fun RecentDownloads.items() = all.first().map { it.item }
    private val RecentDownloads.entries get() = entriesWith(MutableStateFlow(Unit)).map { it.first }
    /** What the list shows, with a minus before what is grey. */
    private suspend fun RecentDownloads.rows() = entries.first().map { (if (it.gone) "-" else "") + it.item }
    private fun files() = sent.list()!!.map { it.substringBefore(' ') }.toSet()

    @Test fun `records survive a reload, last used first`() {
        val video = download("youtube a", daysAgo = 2)
        val song = download("spotify b", daysAgo = 1, action = SAVE, choice = Choice(MediaType.AUDIO, Quality.Best, Format.MP3)).copy(thumbnail = null)
        reopened { it.add(video, now); it.add(song, now) }
        assertEquals(listOf(song, video), reopened { it.all.first() })
    }

    @Test fun `items recorded one at a time are one group in the post's order`() = reopened {
        val items = listOf("a", "b", "c").mapIndexed { i, item -> download(item, action = SAVE).copy(used = now - i, job = 1, place = i) }
        items.forEachIndexed { i, item ->
            it.record(item)
            assertEquals(listOf(items.take(i + 1)), it.all.first().groups())
        }
        assertEquals(listOf("a", "b", "c"), it.items())
    }

    @Test fun `the list never misses what was recorded before the state that comes with it`() = reopened { recent ->
        val done = MutableStateFlow(0)
        val seen = CopyOnWriteArrayList<Pair<Int, Int>>()
        coroutineScope {
            val list = launch(Dispatchers.Default) { recent.entriesWith(done).collect { (entries, state) -> seen += state to entries.size } }
            for (i in 1..50) {
                recent.record(download("$i", action = SAVE))
                done.value = i
            }
            withTimeout(5_000) { while (seen.lastOrNull()?.first != 50) delay(1) }
            list.cancel()
        }
        assertTrue("$seen", seen.all { (state, entries) -> entries >= state })
        assertEquals(50 to 50, seen.last())
    }

    @Test fun `recording an item cleans nothing up`() = reopened {
        it.add(download("old", daysAgo = 7), now)
        it.record(download("new", action = SAVE).copy(used = now + 8 * day))
        assertEquals(setOf("old"), files())
        assertEquals(listOf("new", "old"), it.items())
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

    @Test fun `the choices of many items come at once, by each of their ids`() = reopened {
        it.add(download("a"), now)
        it.add(download("spotify 1", choice = p1080, action = SAVE).copy(song = "S"), now)
        it.reuse("spotify 2", p1080, SAVE, null, now, "S")
        it.add(download("c"), now)
        File(sent, it.all.first().single { d -> d.item == "c" }.location!!).delete()
        assertEquals(mapOf("a" to setOf(p720), "spotify 2" to setOf(p1080)), it.choices(setOf("a", "b", "c", "spotify 2")))
    }

    @Test fun `for a save only saved items count as done, for a send both, in the choice that came out and the one asked for`() = reopened {
        it.add(listOf(download("a"), download("b", action = SAVE).copy(asked = p1080), download("c", action = SAVE)), now)
        val asked = setOf("a", "b", "d")
        assertEquals(mapOf("b" to setOf(p720, p1080)), it.done(asked, SAVE))
        assertEquals(mapOf("a" to setOf(p720), "b" to setOf(p720, p1080)), it.done(asked, SEND))
    }

    @Test fun `an item whose file is gone is still done, and one that was removed is not`() = reopened {
        it.add(listOf(download("a", action = SAVE).copy(asked = p1080), download("b", action = SAVE)), now)
        saved.clear()
        it.clean(now)
        assertEquals(emptyMap<String, Set<Choice>>(), it.choices(setOf("a", "b")))
        assertEquals(mapOf("a" to setOf(p720, p1080), "b" to setOf(p720)), it.done(setOf("a", "b"), SAVE))
        it.remove(it.entriesWith(MutableStateFlow(0)).first().first.filter { d -> d.item == "b" })
        assertEquals(setOf("a"), it.done(setOf("a", "b"), SAVE).keys)
    }

    @Test fun `save and send can use each other's file, their own first`() = reopened {
        it.add(download("a", action = SEND), now)
        assertEquals(SEND, it.reuse("a", p720, SAVE, null, now)?.action)
        it.add(download("a", action = SAVE), now)
        assertEquals(SAVE, it.reuse("a", p720, SAVE, null, now)?.action)
        assertEquals(SEND, it.reuse("a", p720, SEND, null, now)?.action)
    }

    @Test fun `a file that is gone is not reused and its entry turns grey`() = reopened {
        it.add(download("sent"), now)
        it.add(download("saved", action = SAVE), now)
        sent.listFiles()!!.forEach { f -> f.delete() }
        saved.clear()
        assertNull(it.reuse("sent", p720, SEND, null, now))
        assertNull(it.reuse("saved", p720, SAVE, null, now))
        it.clean(now)
        assertEquals(emptyList<String>(), it.items())
        assertEquals(listOf("-sent", "-saved"), it.rows())
    }

    @Test fun `next day, sent files are still there`() = reopened {
        it.add(download("a", daysAgo = 1), now)
        it.clean(now)
        assertEquals(setOf("a"), files())
    }

    @Test fun `after the period a sent file goes with its notification and its entry turns grey, a saved one stays`() = reopened {
        it.add(download("new"), now)
        it.add(download("sent", daysAgo = 8).copy(used = now), now)
        it.add(download("saved", action = SAVE), now)
        it.clean(now + 7 * day)
        assertEquals(3, it.items().size)
        it.clean(now + 7 * day + 1)
        assertEquals(listOf("saved"), it.items())
        assertEquals(setOf("-new", "-sent", "saved"), it.rows().toSet())
        assertEquals(emptySet<String>(), files())
        assertEquals(setOf("content://media/saved"), saved)
        assertEquals(setOf("new".hashCode(), "sent".hashCode()), cancelled.toSet())
    }

    @Test fun `a saved file unused for a year is still listed`() = reopened {
        it.add(download("a", daysAgo = 365, action = SAVE), now)
        assertEquals(listOf("a"), it.rows())
        assertEquals("a", it.reuse("a", p720, SAVE, null, now)?.item)
    }

    @Test fun `an entry without a file keeps its place and all else, also after a reload, and is no file for anyone`() {
        val gone = download("spotify b", daysAgo = 1, action = SAVE).copy(
            song = "S", others = listOf("spotify c"), post = "Playlist", place = 3, job = 7, link = "https://a", shared = "https://b", artist = "Band", first = now - 3 * day,
        )
        reopened {
            it.add(listOf(download("a"), gone, download("z", daysAgo = 2)), now)
            saved.clear()
            it.clean(now)
        }
        reopened {
            assertEquals(listOf("a", "-spotify b", "z"), it.rows())
            assertEquals(gone.copy(location = null), it.entries.first()[1])
            assertEquals(emptySet<Choice>(), it.choices("spotify b"))
            assertEquals(emptySet<Choice>(), it.choices("spotify c"))
            for (action in ShareAction.entries) assertNull(it.reuse("spotify b", p720, action, null, now, "S"))
            assertEquals(emptyList<Download>(), it.handedOver(7))
        }
    }

    @Test fun `Ferry looks only once for a file that is gone, also when it comes back`() = reopened {
        it.add(download("a", action = SAVE), now)
        saved.clear()
        it.clean(now)
        looked.clear()
        saved += "content://media/a"
        it.clean(now)
        assertEquals(listOf("-a"), it.rows())
        assertEquals(emptyList<String>(), looked)
    }

    @Test fun `an entry without a file goes once the item is there again with that action, whatever the quality`() = reopened {
        it.add(listOf(SAVE, SEND).map { action -> download("a", daysAgo = 3, action = action).copy(first = now - 3 * day) }, now)
        saved.clear(); sent.listFiles()!!.forEach { f -> f.delete() }
        it.clean(now)
        assertEquals(listOf("-a", "-a"), it.rows())
        it.record(download("a", action = SAVE, choice = p1080).copy(first = now))
        assertEquals(listOf(SAVE to false, SEND to true), it.entries.first().map { row -> row.action to row.gone })
        assertEquals(now - 3 * day, it.all.first().single().first)
        // The send hands over the saved file.
        it.add(listOf(it.reuse("a", p1080, SEND, 5, now)!!), now, SEND)
        assertEquals(listOf(SAVE to false), it.entries.first().map { row -> row.action to row.gone })
    }

    @Test fun `a song that is there again keeps the other ids of its grey entry`() = reopened {
        it.add(download("spotify 1", action = SAVE).copy(others = listOf("spotify 2")), now)
        saved.clear()
        it.clean(now)
        it.record(download("spotify 2", action = SAVE))
        assertEquals(listOf("spotify 2"), it.rows())
        assertEquals(setOf(p720), it.choices("spotify 1"))
    }

    @Test fun `sending one quality again leaves the grey entry of another`() = reopened {
        it.add(listOf(p720, p1080).map { choice -> download("a", choice = choice) }, now)
        sent.listFiles()!!.first { f -> "720" in f.name }.delete()
        it.clean(now)
        it.reuse("a", p1080, SEND, null, now + 1)
        assertEquals(listOf("a", "-a"), it.rows())
    }

    @Test fun `a removed grey entry leaves nothing, and undo brings it back`() {
        reopened {
            it.add(download("a").copy(link = "https://link"), now)
            sent.listFiles()!!.forEach { f -> f.delete() }
            it.clean(now)
            val row = it.entries.first()
            it.remove(row) { assertEquals(emptyList<String>(), it.rows()); true }
            assertEquals(row, it.entries.first())
            it.remove(row)
            assertEquals(emptyList<String>(), it.rows())
        }
        assertFalse("https://link" in File(folder.root, "r.preferences_pb").readText())
    }

    @Test fun `undo does not bring back a grey entry whose item was downloaded meanwhile`() = reopened {
        it.add(download("a", action = SAVE), now)
        it.add(download("b", action = SAVE), now)
        saved.clear()
        it.clean(now)
        it.remove(it.entries.first()) { it.record(download("a", action = SAVE, choice = p1080)); true }
        assertEquals(setOf("a", "-b"), it.rows().toSet())
    }

    @Test fun `a file that goes just before its entry is removed leaves no grey one`() = reopened {
        val video = download("a")
        it.add(video, now)
        sent.listFiles()!!.forEach { f -> f.delete() }
        it.clean(now)
        it.remove(listOf(video))
        assertEquals(emptyList<String>(), it.rows())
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
        assertEquals(listOf("new", "mid", "-old", "saved"), it.rows())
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

    /** Asks what the new [limits] would delete, and sets them: exactly these [items] go, with [mb] megabytes. */
    private suspend fun RecentDownloads.assertLoss(limits: Limits, mb: Int, vararg items: String) {
        val before = files()
        val rows = rows()
        val loss = loss(limits, now)
        assertEquals("asking deletes nothing", before to rows, files() to rows())
        assertEquals(if (items.isEmpty()) null else Loss(items.size, mb * 1_000_000L), loss)
        setLimits(limits, now)
        assertEquals(items.toSet(), before - files())
    }

    @Test fun `a shorter period tells what it would delete`() = reopened {
        it.add((1..12).map { i -> download("old$i", daysAgo = 2, mb = if (i <= 4) 25 else 30) }, now)
        it.add(download("new", mb = 10), now)
        assertEquals(Loss(12, 340_000_000), it.loss(Limits(days = 1), now))
        assertEquals("the period has not changed", Limits(), it.limits.first())
        it.setLimits(Limits(days = 1), now)
        assertEquals(listOf("new"), it.items())
    }

    @Test fun `less space tells of the files unused for longest`() = reopened {
        it.add(listOf(download("a", daysAgo = 3, mb = 300), download("b", daysAgo = 2, mb = 400), download("c", daysAgo = 1, mb = 400), download("d", mb = 400)), now)
        it.assertLoss(Limits(megabytes = 1000), 700, "a", "b")
    }

    @Test fun `period and space together tell of each file once`() = reopened {
        it.add(listOf(download("old", daysAgo = 5, mb = 300), download("a", daysAgo = 2, mb = 300), download("b", mb = 400)), now)
        it.assertLoss(Limits(days = 3, megabytes = 500), 600, "old", "a")
    }

    @Test fun `what is too old takes no space from the others`() = reopened {
        it.setLimits(Limits(NO_LIMIT, NO_LIMIT), now)
        it.add(listOf(download("new", mb = 300), download("a", daysAgo = 2, mb = 200), download("old", daysAgo = 9, mb = 900)), now)
        it.assertLoss(Limits(days = 7, megabytes = 500), 900, "old")
    }

    @Test fun `no limit, or one that all files keep to, would delete nothing`() = reopened {
        it.assertLoss(Limits(days = 1, megabytes = 500), 0)
        it.setLimits(Limits(NO_LIMIT, NO_LIMIT), now)
        it.add(listOf(download("a", daysAgo = 3, mb = 700), download("b", mb = 300)), now)
        for (limits in listOf(Limits(NO_LIMIT, NO_LIMIT), Limits(3, NO_LIMIT), Limits(NO_LIMIT, 1000), Limits(3, 1000))) it.assertLoss(limits, 0)
    }

    @Test fun `saved files never count, and sent ones that are gone do not either`() = reopened {
        it.add(listOf(download("a", daysAgo = 3, mb = 5), download("b", daysAgo = 3, mb = 5), download("saved", daysAgo = 300, action = SAVE)), now)
        sent.listFiles()!!.single { f -> f.name.startsWith("b ") }.delete()
        looked.clear()
        assertEquals(Loss(1, 5_000_000), it.loss(Limits(days = 1), now))
        assertEquals(emptyList<String>(), looked)
        it.setLimits(Limits(days = 1), now)
        assertEquals(setOf("-a", "-b", "saved"), it.rows().toSet())
    }

    @Test fun `less space does not take the share that was sent last, but a shorter period does`() = reopened {
        it.add(listOf("a", "b").map { item -> download(item, daysAgo = 2, mb = 600).copy(job = 1) } + download("old", daysAgo = 3, mb = 100), now)
        it.assertLoss(Limits(megabytes = 500), 100, "old")
        it.assertLoss(Limits(days = 1), 1200, "a", "b")
    }

    @Test fun `without a limit nothing is deleted`() = reopened {
        it.setLimits(Limits(NO_LIMIT, NO_LIMIT), now)
        it.add(download("old", daysAgo = 365, mb = 1500), now)
        it.add(download("new", mb = 1500), now)
        assertEquals(setOf("old", "new"), files())
        assertEquals("old", it.reuse("old", p720, SEND, null, now)?.item)
    }

    @Test fun `with one limit only that one counts`() = reopened {
        it.setLimits(Limits(NO_LIMIT, 500), now)
        it.add(download("a", daysAgo = 365, mb = 400), now)
        assertEquals(setOf("a"), files())
        it.add(download("b", mb = 400), now)
        assertEquals(setOf("b"), files())
        it.setLimits(Limits(7, NO_LIMIT), now)
        it.add(download("c", mb = 1500), now)
        assertEquals(setOf("b", "c"), files())
        it.clean(now + 8 * day)
        assertEquals(emptySet<String>(), files())
    }

    @Test fun `what only saves time is kept for the period, but a month at most`() = reopened {
        assertEquals(7 * day, Limits().spare)
        assertEquals(30 * day, Limits(days = NO_LIMIT).spare)
        it.setLimits(Limits(NO_LIMIT, NO_LIMIT), now)
        File(sent, "lost.mp4").apply { writeText("x"); setLastModified(now - 31 * day) }
        File(sent, "last week.mp4").apply { writeText("x"); setLastModified(now - 8 * day) }
        it.clean(now)
        assertEquals(listOf("last week.mp4"), sent.list()!!.toList())
    }

    @Test fun `the space taken counts sent files and falls when a lower space deletes some`() = reopened {
        it.add(download("old", daysAgo = 1, mb = 600), now)
        it.add(download("new", mb = 300), now)
        it.add(download("saved", action = SAVE), now)
        assertEquals(900_000_000L, it.space.first().taken)
        assertTrue(it.space.first().free > 0)
        val shown = mutableListOf<Long>()
        coroutineScope {
            val settings = launch { it.space.collect { space -> shown += space.taken } }
            while (shown.isEmpty()) yield()
            it.setLimits(Limits(7, 500), now)
            while (shown.last() != 300_000_000L) yield()
            settings.cancel()
        }
    }

    @Test fun `removing deletes the private copy but never a saved file`() = reopened {
        val video = download("a")
        val song = download("b", action = SAVE)
        it.add(video, now); it.add(song, now)
        it.remove(listOf(video, song))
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

    @Test fun `files of one share form a group in the post's order, whatever was sent again since`() = reopened {
        val post = listOf("a", "b", "c").mapIndexed { i, name -> download(name, daysAgo = 2).copy(job = 7, used = now - 2 * day - i, post = "Post by natgeo", place = i) }
        it.add(post, now)
        it.add(download("single", daysAgo = 1), now)
        suspend fun groups() = it.all.first().groups().map { group -> group.map { file -> file.item } }
        assertEquals(listOf(listOf("single"), listOf("a", "b", "c")), groups())
        it.reuse("c", p720, SEND, null, now) // from the list
        assertEquals(listOf(listOf("a", "b", "c"), listOf("single")), groups())
        assertEquals("Post by natgeo", it.all.first().first().post)
    }

    @Test fun `a file handed over by a later share leaves its earlier group`() = reopened {
        it.add(listOf("a", "b").map { name -> download(name).copy(job = 7) }, now)
        it.add(listOf("c", "d").map { name -> download(name, action = SAVE).copy(job = 8) }, now)
        it.reuse("a", p720, SEND, 9, now)
        it.reuse("c", p720, SAVE, 10, now)
        assertEquals(mapOf(7 to listOf("b"), 8 to listOf("d"), 9 to listOf("a"), 10 to listOf("c")),
            it.all.first().groups().associate { group -> group[0].job to group.map { file -> file.item } })
    }

    @Test fun `a save that copies a sent file leaves that file's notification alone`() = reopened {
        it.add(download("a").copy(job = 7), now)
        assertEquals(7, it.reuse("a", p720, SAVE, 8, now)?.job)
    }

    @Test fun `a record from before groups had titles is still read`() = runBlocking {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { File(folder.root, "r.preferences_pb") }
        store.edit {
            it[stringPreferencesKey("SEND VIDEO 720 MP4 a")] = """{"item":"a","title":"A","site":"x.com","thumbnail":null,"choice":"VIDEO 720 MP4","action":"SEND","used":5,"location":"a.mp4","mimeType":"video/mp4","job":3}"""
        }
        job.cancelAndJoin()
        assertEquals(Download("a", "A", "x.com", null, p720, SEND, 5, "a.mp4", "video/mp4", 3), reopened { it.all.first().single() })
    }

    @Test fun `the choice it was asked with survives a reload, and an entry of an older version has none`() {
        reopened { it.add(listOf(download("a").copy(asked = p1080), download("b")), now) }
        assertEquals(mapOf("a" to p1080, "b" to null), reopened { it.all.first().associate { d -> d.item to d.asked } })
    }

    @Test fun `a file that is used again keeps the choice it was first asked with, a file in another quality does not`() = reopened {
        it.add(download("a").copy(asked = p1080), now)
        it.add(download("a"), now)
        assertEquals(p1080, it.all.first().single().asked)
        File(sent, it.all.first().single().location!!).delete()
        it.clean(now)
        it.add(download("a", choice = p720.copy(quality = Quality.Height(480))), now)
        assertNull(it.all.first().single().asked)
    }

    @Test fun `links, artist and first time survive a reload`() {
        val song = download("spotify 1").copy(link = "https://open.spotify.com/track/1", shared = "https://open.spotify.com/playlist/1", artist = "Band", first = now - day)
        reopened { it.add(song, now) }
        assertEquals(song, reopened { it.all.first().single() })
    }

    @Test fun `the first time survives sending again and downloading again`() = reopened {
        it.add(download("a", daysAgo = 5).copy(first = now - 5 * day), now)
        it.reuse("a", p720, SEND, null, now - day)
        assertEquals(now - day to now - 5 * day, it.all.first().single().run { used to first })
        sent.listFiles()!!.forEach { f -> f.delete() }
        it.add(download("a").copy(first = now), now)
        assertEquals(now to now - 5 * day, it.all.first().single().run { used to first })
    }

    @Test fun `the first time of an older version's entry stays unknown`() = reopened {
        it.add(download("a", daysAgo = 5), now)
        it.add(download("a").copy(first = now), now)
        assertNull(it.all.first().single().first)
    }

    @Test fun `a song is found under another id, and by both ids from then on`() {
        reopened {
            it.add(download("spotify 1", action = SAVE).copy(song = "S"), now)
            assertEquals(emptySet<Choice>(), it.choices("spotify 2"))
            assertNull(it.reuse("spotify 2", p720, SAVE, null, now))
            assertEquals("spotify 1", it.reuse("spotify 2", p720, SAVE, null, now, "S")?.item)
        }
        reopened {
            assertEquals(listOf("spotify 1"), it.items())
            for (id in listOf("spotify 1", "spotify 2")) {
                assertEquals(setOf(p720), it.choices(id))
                assertEquals("spotify 1", it.reuse(id, p720, SAVE, null, now)?.item)
            }
            assertEquals(listOf("spotify 2"), it.all.first().single().others)
        }
    }

    @Test fun `a song under a third id is noted too, each id once`() = reopened {
        it.add(download("spotify 1").copy(song = "S"), now)
        for (id in listOf("spotify 2", "spotify 3", "spotify 2", "spotify 1")) it.reuse(id, p720, SEND, null, now, "S")
        assertEquals(listOf("spotify 2", "spotify 3"), it.all.first().single().others)
    }

    @Test fun `another song, another choice or a file that is gone does not match by song`() = reopened {
        it.add(download("spotify 1").copy(song = "S"), now)
        assertNull(it.reuse("spotify 2", p720, SEND, null, now, "T"))
        assertNull(it.reuse("spotify 2", p1080, SEND, null, now, "S"))
        sent.listFiles()!!.forEach { f -> f.delete() }
        assertNull(it.reuse("spotify 2", p720, SEND, null, now, "S"))
        assertEquals(emptyList<String>(), it.all.first().single().others)
    }

    @Test fun `the id goes before the song`() = reopened {
        it.add(download("spotify 1", action = SAVE).copy(song = "S"), now)
        it.add(download("spotify 2", daysAgo = 1), now)
        assertEquals("spotify 2", it.reuse("spotify 2", p720, SAVE, null, now, "S")?.item)
    }

    @Test fun `a record without a song is read and never matches by one`() = runBlocking {
        val job = Job()
        val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { File(folder.root, "r.preferences_pb") }
        store.edit {
            it[stringPreferencesKey("SEND VIDEO 720 MP4 spotify 1")] = """{"item":"spotify 1","title":"A","site":"open.spotify.com","thumbnail":null,"choice":"VIDEO 720 MP4","action":"SEND","used":$now,"location":"a.mp4","mimeType":"video/mp4","job":3,"post":null,"place":0}"""
        }
        job.cancelAndJoin()
        File(sent, "a.mp4").writeText("x")
        reopened {
            assertNull(it.reuse("spotify 2", p720, SEND, null, now, "S"))
            assertNull(it.reuse("spotify 2", p720, SEND, null, now, null))
            assertEquals("spotify 1", it.reuse("spotify 1", p720, SEND, null, now, "S")?.item)
            assertNull(it.all.first().single().song)
        }
    }

    @Test fun `the list starts grouped and keeps the last mode`() {
        reopened { assertEquals(true, it.grouped.first()); it.setGrouped(false) }
        assertEquals(false, reopened { it.grouped.first() })
    }

    @Test fun `the hint for pulling inwards shows three times`() {
        for (time in 1..3) reopened { assertEquals("$time", true, it.hint.first()); it.held(understood = false) }
        assertEquals(false, reopened { it.hint.first() })
    }

    @Test fun `the hint never shows again once it was understood`() {
        reopened { it.held(understood = false); it.held(understood = true) }
        assertEquals(false, reopened { it.hint.first() })
        reopened { it.held(understood = false) }
        assertEquals(false, reopened { it.hint.first() })
    }

    @Test fun `a removal can be undone until its time is over`() = reopened {
        val both = listOf(download("a"), download("b"))
        it.add(both, now)
        it.remove(both) {
            assertEquals(emptyList<String>(), it.items())
            assertEquals(setOf("a", "b"), files())
            true
        }
        assertEquals(both, it.all.first())
        assertEquals(setOf("a", "b"), files())
        it.remove(both) { false }
        assertEquals(emptyList<String>(), it.items())
        assertEquals(emptySet<String>(), files())
    }

    @Test fun `leaving Ferry before the time is over removes for good`() = reopened {
        val video = download("a")
        it.add(video, now)
        coroutineScope {
            val removing = launch { it.remove(listOf(video)) { awaitCancellation() } }
            it.all.first { list -> list.isEmpty() }
            removing.cancelAndJoin()
        }
        assertEquals(emptyList<String>(), it.items())
        assertEquals(emptySet<String>(), files())
    }

    @Test fun `undo does not replace a file downloaded meanwhile`() = reopened {
        val old = download("a")
        val new = old.copy(location = "a again.mp4", job = 5)
        it.add(old, now)
        it.remove(listOf(old)) {
            File(sent, new.location).writeText("x")
            it.add(new, now)
            true
        }
        assertEquals(listOf(new), it.all.first())
        assertEquals(listOf("a again.mp4"), sent.list()!!.toList())
    }

    // What failed

    private fun failed(item: String, reason: Reason = Reason.NO_ANSWER, action: ShareAction = SAVE, daysAgo: Int = 0, link: String = "https://list") =
        Download(item, "Title of $item", "youtube.com", null, p720, action, now - daysAgo * day, null, "", job = 5, post = "List", place = 3, link = link, shared = "https://list", failed = Failed(reason))
    private suspend fun RecentDownloads.failures() = entries.first().filter { it.failed != null }

    @Test fun `a failure survives a reload and is a file for nobody`() {
        val failure = failed("a", Reason.NO_MATCH).copy(artist = "Band", asked = p1080)
        reopened { it.fail(listOf(failure)) }
        reopened {
            assertEquals(listOf(failure), it.entries.first())
            assertFalse(failure.gone)
            assertEquals(emptyList<Download>(), it.all.first())
            assertEquals(emptySet<Choice>(), it.choices("a"))
            assertEquals(emptyMap<String, Set<Choice>>(), it.done(setOf("a"), SAVE))
            assertNull(it.reuse("a", p720, SAVE, 1, now))
            assertEquals(emptyList<Download>(), it.handedOver(5))
            assertEquals(0, it.space.first().taken)
        }
    }

    @Test fun `older entries are read beside it`() {
        reopened { it.add(download("a"), now); it.add(download("b", action = SAVE), now); it.fail(listOf(failed("c"))) }
        assertEquals(setOf("a", "b", "c"), reopened { it.entries.first() }.map { it.item }.toSet())
    }

    @Test fun `a failure is still there long after the period`() = reopened {
        it.fail(listOf(failed("a", daysAgo = 400)))
        it.setLimits(Limits(days = 1, megabytes = 500), now)
        it.clean(now)
        assertEquals(listOf("a"), it.items(failed = true))
    }
    private suspend fun RecentDownloads.items(failed: Boolean) = entries.first().filter { (it.failed != null) == failed }.map { it.item }

    @Test fun `a second failure replaces the first, whatever the quality, and moves to the newer share`() = reopened {
        it.fail(listOf(failed("a", daysAgo = 1)))
        val second = failed("a", Reason.UNAVAILABLE).copy(choice = p1080, job = 6, place = 0)
        it.fail(listOf(second))
        assertEquals(listOf(second), it.failures())
        it.fail(listOf(failed("a", action = SEND)))
        assertEquals("a send is another matter", 2, it.failures().size)
    }

    @Test fun `a failure goes when the item is there with that action, also under another id`() = reopened {
        it.fail(listOf(failed("a"), failed("b"), failed("a", action = SEND)))
        it.add(download("a", action = SAVE), now)
        assertEquals(listOf(SEND to "a", SAVE to "b"), it.failures().map { d -> d.action to d.item }.sortedBy { (_, item) -> item })
        it.record(download("x", action = SAVE).copy(others = listOf("b")))
        assertEquals(listOf("a"), it.failures().map { d -> d.item })
        assertEquals("nothing of it is left behind", listOf(null, null), it.all.first().map { d -> d.first })
        // A send may hand over a saved file.
        it.add(listOf(it.all.first().first { d -> d.item == "a" }), now, SEND)
        assertEquals(emptyList<Download>(), it.failures())
    }

    @Test fun `a failure takes the place of the item's grey entry and hands on what that knew`() = reopened {
        val old = download("a", daysAgo = 9, action = SAVE).copy(first = 7L, others = listOf("z"))
        it.add(old, now)
        saved.clear()
        it.clean(now)
        assertEquals(listOf("-a"), it.rows())
        it.fail(listOf(failed("a")))
        assertEquals(listOf("a"), it.rows())
        assertEquals(7L to listOf("z"), it.failures().single().run { first to others })
        it.add(download("a", action = SAVE).copy(first = 8L), now)
        assertEquals(listOf(7L to listOf("z")), it.entries.first().map { d -> d.first to d.others })
    }

    @Test fun `a file that is there stays beside the failure in another quality`() = reopened {
        it.add(download("a", action = SAVE), now)
        it.fail(listOf(failed("a").copy(choice = p1080)))
        assertEquals(setOf(null, Reason.NO_ANSWER), it.entries.first().map { d -> d.failed?.reason }.toSet())
    }

    @Test fun `a link that could not be read is the item that Ferry knows behind it, if there is one`() = reopened {
        val unread = failed("https://list", Reason.NO_NETWORK).copy(title = "https://list", post = null)
        it.fail(listOf(unread))
        assertEquals(listOf(unread), it.failures())
        it.fail(listOf(failed("a"))) // it was read by now
        assertEquals(listOf("a"), it.failures().map { d -> d.item })
        it.fail(listOf(unread))
        assertEquals(listOf("a" to Reason.NO_NETWORK), it.failures().map { d -> d.item to d.failed!!.reason })
        it.fail(listOf(failed("b")))
        it.fail(listOf(unread)) // one of two, so nobody knows which
        assertEquals(setOf("a", "b", "https://list"), it.failures().map { d -> d.item }.toSet())
        it.add(download("c", action = SAVE).copy(shared = "https://list"), now)
        assertEquals(setOf("a", "b"), it.failures().map { d -> d.item }.toSet())
    }

    @Test fun `an unreadable link takes the place of its grey entry too`() = reopened {
        it.add(download("a", action = SAVE).copy(link = "https://list", shared = "https://list"), now)
        saved.clear()
        it.clean(now)
        it.fail(listOf(failed("https://list").copy(title = "https://list")))
        assertEquals(listOf("Title of a"), it.entries.first().map { d -> d.title })
        assertEquals(1, it.failures().size)
    }

    @Test fun `a removed failure comes back with undo, unless there is a newer one or a file`() = reopened {
        val failure = failed("a")
        it.fail(listOf(failure))
        it.remove(listOf(failure)) { assertEquals(emptyList<Download>(), it.failures()); true }
        assertEquals(listOf(failure), it.failures())
        val newer = failed("a", Reason.UNAVAILABLE)
        it.remove(listOf(failure)) { it.fail(listOf(newer)); true }
        assertEquals(listOf(newer), it.failures())
        it.remove(listOf(newer)) { it.add(download("a", action = SAVE), now); true }
        assertEquals(listOf(null), it.entries.first().map { d -> d.failed })
        it.fail(listOf(failure))
        it.remove(listOf(failure))
        assertEquals(emptyList<Download>(), it.failures())
    }

    @Test fun `a retry is noted for those it can help, once, until it ends`() {
        val job = UUID.randomUUID()
        val failures = listOf(failed("a").copy(place = 9), failed("b"), failed("c", Reason.NO_MATCH))
        reopened {
            it.fail(failures)
            assertEquals(listOf("b", "a"), it.retry(failures.map { d -> d.key }, job).map { d -> d.item })
            assertEquals("pressed twice", emptyList<Download>(), it.retry(failures.map { d -> d.key }, UUID.randomUUID()))
        }
        reopened {
            assertEquals(setOf(job), it.retries())
            it.endRetry(setOf(job), listOf("a"))
            assertEquals(listOf("b"), it.retried(job).map { d -> d.item })
            it.endRetry(setOf(job))
            assertEquals(failures.toSet(), it.failures().toSet())
            assertEquals(emptySet<UUID>(), it.retries())
        }
    }

    /** Adds these and lets their files go. */
    private suspend fun RecentDownloads.lose(files: List<Download>) {
        add(files, now)
        files.forEach { if (it.action == SEND) File(sent, it.location!!).delete() else saved -= it.location!! }
        clean(now)
    }
    private suspend fun RecentDownloads.gone() = entries.first().filter { it.gone }.sortedBy { it.place }
    private fun shared(item: String, place: Int, action: ShareAction = SEND) = download(item, action = action).copy(job = 5, place = place, link = "https://list", shared = "https://list")

    @Test fun `downloading missing files again is noted once, and until it ends they are gone as before`() {
        val job = UUID.randomUUID()
        val files = listOf(shared("a", 9), shared("b", 1, SAVE), download("old").copy(job = 5, place = 2), shared("c", 3))
        val before = reopened { it.lose(files); it.gone() }
        reopened {
            assertEquals(listOf("b", "c", "a"), it.retry(before.map { d -> d.key }, job).map { d -> d.item }) // nobody knows the link of the old one
            assertEquals("pressed twice", emptyList<Download>(), it.retry(before.map { d -> d.key }, UUID.randomUUID()))
        }
        reopened {
            assertEquals(listOf(job, null, job, job), it.gone().map { d -> d.retry })
            assertEquals(listOf("b", "c", "a"), it.retried(job).map { d -> d.item })
            assertEquals(setOf(job), it.retries())
            assertEquals(emptyList<Download>(), it.failures())
            it.endRetry(setOf(job), listOf("c"))
            assertEquals(listOf("b", "a"), it.retried(job).map { d -> d.item })
            it.endRetry(setOf(job))
            assertEquals(before, it.gone())
            assertEquals(emptySet<UUID>(), it.retries())
        }
    }

    @Test fun `a file that is there again, or failed, is not on its way any more`() = reopened {
        val job = UUID.randomUUID()
        it.lose(listOf(shared("a", 0), shared("b", 1)))
        val tried = it.retry(it.gone().map { d -> d.key }, job)
        it.add(shared("a", 0), now)
        it.fail(listOf(tried[1].copy(failed = Failed(Reason.UNAVAILABLE))))
        assertEquals(listOf("a" to null, "b" to Reason.UNAVAILABLE), it.entries.first().sortedBy { d -> d.place }.map { d -> d.item to d.failed?.reason })
        assertEquals(emptySet<UUID>(), it.retries())
    }

    @Test fun `an older version reads a missing file that is on its way as gone`() {
        reopened { it.lose(listOf(shared("a", 0))); it.retry(it.gone().map { d -> d.key }, UUID.randomUUID()) }
        val text = runBlocking {
            val job = Job()
            val store = PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job)) { File(folder.root, "r.preferences_pb") }
            store.data.first()[stringPreferencesKey("gone SEND VIDEO 720 MP4 a")].also { job.cancelAndJoin() }
        }!!
        // It takes an entry for gone without a location, and for failed with a reason.
        assertEquals(listOf(true, false, false), listOf("retry", "reason", "location").map { "\"$it\"" in text })
    }

    @Test fun `what another try would not change is known for each action`() = reopened {
        it.fail(listOf(failed("a", Reason.NO_MATCH), failed("b"), failed("c", Reason.PAUSED), failed("d", Reason.UNAVAILABLE, action = SEND)))
        val all = setOf("a", "b", "c", "d")
        assertEquals(setOf("a"), it.hopeless(all, SAVE))
        assertEquals(setOf("d"), it.hopeless(all, SEND))
        assertEquals(emptySet<String>(), it.hopeless(setOf("b"), SAVE))
    }

    /** Saves the sent file of [d] as "content://media/new". */
    private suspend fun RecentDownloads.keep(d: Download) = keep(d.key) { _, file -> "content://media/new".also { assertTrue(file.exists()); saved += it } }

    @Test fun `a kept file is a saved one in the same place, and ferry's copy goes`() = reopened {
        val (a, b, c) = listOf("a", "b", "c").mapIndexed { i, item ->
            download(item, daysAgo = 2).run { copy(used = used - i, job = 7, place = i, post = "Post", link = "https://x.com/1", shared = "https://x.com/1", others = listOf("$item 2"), first = 5, asked = p1080, song = "song $item", artist = "Someone") }
        }
        it.add(listOf(a, b, c), now)
        assertTrue(it.keep(b))
        assertEquals(listOf(a, b.copy(action = SAVE, location = "content://media/new"), c), it.entries.first())
        assertEquals(setOf("a", "c"), files())
        assertEquals("its notification could not send it any more", listOf(7), cancelled)
    }

    @Test fun `a kept file stays when the time for sent ones is over`() = reopened {
        val song = download("a", choice = Choice(MediaType.AUDIO, Quality.Best, Format.MP3))
        it.add(song, now)
        it.keep(song)
        it.clean(now + 100 * day)
        assertEquals(listOf(song.copy(action = SAVE, location = "content://media/new")), it.all.first())
    }

    @Test fun `what was saved before is not saved twice, and is listed once in the place of the sent one`() = reopened {
        val before = download("a 2", daysAgo = 3, action = SAVE).copy(others = listOf("a"), first = 3)
        val sent = download("a", daysAgo = 1).copy(first = 5)
        it.add(listOf(before, sent), now)
        assertTrue(it.keep(sent.key) { _, _ -> throw AssertionError("a second copy") })
        assertEquals(listOf(sent.copy(action = SAVE, location = before.location, others = listOf("a 2"), first = 3)), it.entries.first())
        assertEquals(emptySet<String>(), files())
    }

    @Test fun `a file is saved anew when the one saved before is gone or has another quality`() = reopened {
        val gone = download("a", daysAgo = 3, action = SAVE)
        val other = download("a", daysAgo = 2, action = SAVE, choice = p1080)
        val sent = download("a", daysAgo = 1)
        it.add(listOf(gone, other, sent), now)
        saved.clear()
        assertTrue(it.keep(sent))
        assertEquals(listOf(p720), it.all.first().filter { d -> d.location == "content://media/new" }.map { d -> d.choice })
    }

    @Test fun `without a file nothing is kept and nothing changes`() = reopened {
        val sent = download("a")
        it.add(sent, now)
        File(this.sent, sent.location!!).delete()
        assertFalse(it.keep(sent.key) { _, _ -> throw AssertionError("no file") })
        it.clean(now)
        val rows = it.entries.first()
        assertFalse(it.keep(rows[0].key) { _, _ -> throw AssertionError("no file") })
        assertEquals(rows, it.entries.first())
    }

    @Test fun `a file that cannot be saved stays a sent one`() = reopened {
        val sent = download("a")
        it.add(sent, now)
        assertTrue(runCatching { it.keep(sent.key) { _, _ -> throw IOException("no space") } }.exceptionOrNull() is IOException)
        assertEquals(listOf(sent), it.entries.first())
        assertEquals(setOf("a"), files())
        // Saved, but an old Android could not index it: Ferry would not find it again.
        assertTrue(it.keep(sent.key) { _, _ -> null })
        assertEquals(listOf(sent), it.entries.first())
        assertEquals(setOf("a"), files())
    }

    @Test fun `a file sent, cleaned up or removed while it is saved`() = reopened {
        val sent = download("a", daysAgo = 1)
        it.add(sent, now)
        it.keep(sent.key) { _, _ -> it.reuse("a", p720, SEND, 9, now); "content://media/1".also(saved::add) }
        assertEquals(listOf(sent.copy(action = SAVE, location = "content://media/1", used = now, job = 9)), it.entries.first())

        val old = download("b", daysAgo = 6)
        it.add(old, now)
        it.keep(old.key) { _, _ -> it.clean(now + 3 * day); "content://media/2".also(saved::add) }
        assertEquals(listOf("a", "b"), it.rows())

        val removed = download("c")
        it.add(removed, now)
        it.keep(removed.key) { _, _ -> it.remove(listOf(removed)) { false }; "content://media/3".also(saved::add) }
        assertEquals(listOf("a", "b"), it.rows())
    }

    @Test fun `undo of a removal while the file is saved brings back a file`() = reopened {
        val sent = download("a")
        it.add(sent, now)
        it.remove(listOf(sent)) { true.also { _ -> it.keep(sent) } }
        assertEquals(listOf(sent), it.entries.first())
        assertEquals(setOf("a"), files())
    }

    @Test fun `keeping what was kept already changes nothing`() = reopened {
        val sent = download("a")
        it.add(sent, now)
        it.keep(sent)
        val rows = it.entries.first()
        assertTrue(it.keep(sent.key) { _, _ -> throw AssertionError("a second copy") })
        assertEquals(rows, it.entries.first())
    }
}
