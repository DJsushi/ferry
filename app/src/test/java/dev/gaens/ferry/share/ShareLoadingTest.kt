package dev.gaens.ferry.share

import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.R
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.ShareFailure
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** A playlist whose items come in while the sheet is open. */
@RunWith(AndroidJUnit4::class)
class ShareLoadingTest {
    @get:Rule val folder = TemporaryFolder()
    private val defaults by lazy {
        SiteDefaults(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.Unconfined)) { File(folder.root, "d.preferences_pb") })
    }
    private val links by lazy { ReadLinks(File(folder.root, "links")) }
    private val link = SharedLink.parse("https://www.youtube.com/playlist?list=PL")!!
    private val mp3 = Choice(MediaType.AUDIO, Quality.Best, Format.MP3)

    private fun items(numbers: IntRange, total: Int? = null) = numbers.map {
        MediaItem("https://youtu.be/$it", MediaInfo("Part $it", null, "youtube.com", true, setOf(720), null, null), id = "youtube $it", listed = true, total = total)
    }

    /** What the reading tells, one after the other, and how it ends. */
    private val parts = Channel<List<MediaItem>>(Channel.UNLIMITED)
    private val result = CompletableDeferred<List<MediaItem>>()
    private var known: List<MediaItem>? = null
    /** For which items the files and the entries of the list were asked for. */
    private val asked = mutableListOf<Set<String>>()
    private val done = mutableListOf<Pair<Int, ShareAction>>()
    private val model by lazy { ShareViewModel(defaults, downloaded = { ids -> asked += ids; mapOf("youtube 1" to setOf(mp3)) }, done = { ids, action -> done += ids.size to action; mapOf("youtube 2" to setOf(mp3)) }, links = links, resolver = object : LinkResolver {
        override suspend fun resolve(link: SharedLink) = error("asked without parts")
        override suspend fun resolve(link: SharedLink, known: List<MediaItem>, onPart: suspend (List<MediaItem>) -> Unit): List<MediaItem> {
            this@ShareLoadingTest.known = known
            for (part in parts) onPart(part)
            return result.await()
        }
    }) }
    private fun end(items: List<MediaItem>) { parts.close(); result.complete(items) }
    private fun breakOff() { parts.close(); result.completeExceptionally(ShareFailure(R.string.no_network)) }

    private val ready get() = model.state.value as? SheetState.Ready
    private val count get() = ready?.items?.size
    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(5) }
    private fun await(what: String, condition: () -> Boolean) {
        val end = System.nanoTime() + 5_000_000_000
        while (!condition() && System.nanoTime() < end) idle()
        assertTrue("$what, not $count of ${ready?.items?.get(0)?.total}, loading ${ready?.loading}", condition())
    }
    private fun start() = model.start(link, ShareAction.SAVE)

    @Test fun `the sheet opens with the first part and grows`() {
        start()
        assertEquals(SheetState.Loading, model.state.value)
        parts.trySend(items(1..100, 250))
        await("the first part") { count == 100 }
        assertTrue(ready!!.loading)
        parts.trySend(items(1..200, 250))
        await("the second part") { count == 200 }
        end(items(1..250))
        await("the end") { count == 250 && !ready!!.loading }
        assertNull(ready!!.item.total)
        await("stored") { links.get(link.url)?.size == 250 }
        assertEquals(emptyList<MediaItem>(), known)
    }

    @Test fun `a default for the site does not start a download of a playlist`() {
        runBlocking { defaults.set(SiteDefault("youtube.com", ShareAction.SAVE, mp3)) }
        start()
        parts.trySend(items(1..100, 250))
        await("the first part") { count == 100 }
        assertEquals(mp3, ready!!.offer.initial)
        end(items(1..250))
        await("the end") { count == 250 }
        assertNull(model.end.value)
    }

    @Test fun `a list known whole does not shrink while it is read again`() {
        links.put(link.url, items(1..250))
        start()
        await("the known items") { count == 250 }
        assertFalse(ready!!.loading)
        parts.trySend(items(0..99, 251))
        idle()
        assertEquals(250, count)
        assertFalse(ready!!.loading)
        end(items(0..250))
        await("the new item") { count == 251 }
        assertEquals(items(1..250), known)
    }

    @Test fun `a known list stays when reading it again breaks off, whether that fails or tells a part`() {
        links.put(link.url, items(1..250))
        start()
        await("the known items") { count == 250 }
        parts.trySend(items(0..99, 251))
        end(items(0..120, 251))
        idle()
        assertEquals(items(1..250), ready!!.items)
        assertEquals(items(1..250), links.get(link.url))
    }

    @Test fun `a list of which only a part is known goes on from there`() {
        links.put(link.url, items(1..200, 400))
        start()
        await("the known items") { count == 200 }
        assertTrue(ready!!.loading)
        parts.trySend(items(1..100, 400))
        idle()
        assertEquals(200, count)
        parts.trySend(items(1..300, 400))
        await("more than was known") { count == 300 }
        end(items(1..400))
        await("the end") { count == 400 && !ready!!.loading }
    }

    @Test fun `a reading that breaks off keeps what came`() {
        start()
        parts.trySend(items(1..100, 400))
        await("the first part") { count == 100 }
        breakOff()
        await("the end") { !ready!!.loading }
        assertEquals(100, count)
        assertEquals(400, ready!!.item.total)
        assertNull(model.end.value)
        await("stored") { links.get(link.url)?.size == 100 }
    }

    @Test fun `when it breaks off, what is there of a list known in part stays too`() {
        links.put(link.url, items(1..200, 400))
        start()
        await("the known items") { count == 200 }
        breakOff()
        await("the end") { !ready!!.loading }
        assertEquals(200, count)
    }

    @Test fun `a list that ends at 10,000 is not loading when it is known`() {
        links.put(link.url, items(1..Listing.MAX_ITEMS, 12_000))
        start()
        await("the known items") { count == Listing.MAX_ITEMS }
        assertFalse(ready!!.loading)
    }

    @Test fun `a download stops the loading, and its job finds the picks`() {
        start()
        parts.trySend(items(1..200, 400))
        await("the first part") { count == 200 }
        val picked = ready!!.items.slice(listOf(3, 150))
        model.confirm(picked, mp3, remember = false)
        parts.trySend(items(1..300, 400))
        await("the job") { model.end.value != null }
        assertEquals(SheetState.Closed, model.state.value)
        val request: FetchRequest = (model.end.value as ShareEnd.Save).request
        assertEquals(picked.map { it.id.hashCode() }, request.picks)
        assertTrue(links.get(link.url)!!.map { it.id }.containsAll(picked.map { it.id })) // before the job starts
    }

    @Test fun `what is downloaded of a long list is there when the sheet opens, and whether the files are there soon after`() {
        links.put(link.url, items(1..250))
        start()
        await("the known items") { count == 250 }
        assertEquals(mapOf("youtube 2" to setOf(mp3)), ready!!.done)
        assertEquals(listOf(250 to ShareAction.SAVE), done)
        await("the files") { ready!!.downloaded.isNotEmpty() }
        assertEquals(listOf(250), asked.map { it.size })
    }
}
