package dev.gaens.ferry.fetch

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.MatrixCursor
import android.net.Uri
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.webkit.CookieManager
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.CoroutineWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.MainActivity
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.engine.EngineError
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Failed
import dev.gaens.ferry.recent.Reason
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.LoginNeeded
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.Readings
import dev.gaens.ferry.resolve.Resolver
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.resolve.SignedInPage
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.running.ItemState
import dev.gaens.ferry.running.ItemState.DONE
import dev.gaens.ferry.running.ItemState.FAILED
import dev.gaens.ferry.running.ItemState.FETCHING
import dev.gaens.ferry.running.ItemState.WAITING
import dev.gaens.ferry.running.Running
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.Ask
import dev.gaens.ferry.resolve.instagram.InstagramPage
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.ShareEnd
import dev.gaens.ferry.share.ShareViewModel
import dev.gaens.ferry.share.SharedLink
import dev.gaens.ferry.share.SheetState
import java.io.File
import java.io.IOException
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import kotlin.concurrent.thread
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

/** Whole jobs without the engine: the link was read before, photos come from a small server, and videos from a stand-in for yt-dlp. */
@RunWith(AndroidJUnit4::class)
class FetchWorkerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val post = UUID.randomUUID().toString() // the store of the list outlives a test
    private val link = "https://x.com/someone/status/$post"
    private val server = Pictures()
    private val media by lazy { Robolectric.setupContentProvider(Media::class.java, MediaStore.AUTHORITY) }
    private val recent = RecentDownloads.of(app)
    private val accounts = Accounts.of(app)

    /** Android's shared media, as far as Ferry uses it. */
    class Media : ContentProvider() {
        val names = linkedMapOf<Uri, String>()
        /** Runs before a file is put there. */
        var before: () -> Unit = {}
        private fun file(uri: Uri) = File(context!!.cacheDir, "media-${uri.lastPathSegment}")
        override fun onCreate() = true
        override fun getType(uri: Uri) = "image/jpeg"
        override fun insert(uri: Uri, values: ContentValues?): Uri =
            Uri.withAppendedPath(uri, "${names.size + 1}").also { before(); names[it] = values!!.getAsString(MediaStore.MediaColumns.DISPLAY_NAME) }
        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.parseMode(mode))
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?) = 1
        override fun delete(uri: Uri, selection: String?, args: Array<String>?) = if (names.remove(uri) != null) 1 else 0
        /** One column at a time: the size, or whether it is in the bin. */
        override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?) =
            MatrixCursor(projection!!).apply { if (uri in names) addRow(arrayOf(if (projection[0] == MediaStore.MediaColumns.SIZE) file(uri).length() else 0L)) }
    }

    /** Answers every request with a few bytes. */
    private class Pictures {
        private val socket = ServerSocket(0)
        val asked = CopyOnWriteArrayList<String>()
        val address = "http://127.0.0.1:${socket.localPort}"
        /** Runs before a picture is sent. */
        @Volatile var before: (name: String) -> Unit = {}
        /** Pictures whose address has expired. */
        val expired = CopyOnWriteArrayList<String>()
        val agents = CopyOnWriteArrayList<String>()

        init {
            thread(isDaemon = true) {
                while (true) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) {
                        runCatching {
                            client.use {
                                val lines = it.getInputStream().bufferedReader()
                                val name = lines.readLine().split(' ')[1].removePrefix("/")
                                generateSequence { lines.readLine() }.takeWhile { line -> line.isNotEmpty() }
                                    .forEach { line -> if (line.startsWith("User-Agent: ")) agents += line.substringAfter(": ") }
                                asked += name
                                before(name)
                                it.getOutputStream().write("HTTP/1.1 ${if (name in expired) "403 Forbidden" else "200 OK"}\r\nContent-Type: image/jpeg\r\nContent-Length: 3\r\nConnection: close\r\n\r\nabc".toByteArray())
                            }
                        }
                    }
                }
            }
        }

        fun close() = socket.close()
    }

    private val items: List<MediaItem> = (1..3).map { Listing.photo("$post $it", "${server.address}/$it", null, "Photo $it", "x.com", "Post") }

    private fun worker(action: ShareAction, id: UUID = UUID.randomUUID()): FetchWorker {
        val request = FetchRequest(action, Options.PHOTO, link, picks = items.map { it.id.hashCode() })
        return TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).build()
    }

    private suspend fun listed(): List<Download> = recent.all.first().filter { post in it.item }

    /** `FileProvider` remembers the folder of the first test that used it. */
    private fun forgetFolders() = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.let { (it.get(null) as MutableMap<*, *>).clear() }

    /** Runs a job and cancels it while its picture [name] is on the way. */
    private fun cancelDuring(name: String, worker: FetchWorker) = runBlocking {
        val asked = CompletableDeferred<Unit>()
        val cancelled = CountDownLatch(1)
        server.before = { if (it == name) { asked.complete(Unit); cancelled.await() } }
        val job = launch(Dispatchers.Default) { worker.doWork() }
        asked.await()
        job.cancel()
        cancelled.countDown()
        job.join()
        server.before = {}
    }

    /** The first lines of the notifications that tell how a job ended. */
    private fun told() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.map { it.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString() }

    private fun cached(id: UUID) = File(app.cacheDir, "fetch/$id")

    @Before fun setUp() {
        forgetFolders()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        media.names.clear()
        media.before = {}
        ReadLinks.of(app).put(link, items)
        Site.entries.forEach(accounts::signOut)
        FetchWorker.online = { online }
    }

    private var online = true
    private val network = FetchWorker.online
    private val patience = FetchWorker.patience
    private val engine = FetchWorker.ytDlp
    private val resolver = FetchWorker.resolve
    private val account = FetchWorker.withAccount
    private val item = FetchWorker.item

    @After fun tearDown() {
        FetchWorker.ytDlp = engine
        FetchWorker.resolve = resolver
        FetchWorker.withAccount = account
        FetchWorker.item = item
        FetchWorker.online = network
        FetchWorker.patience = patience
        server.close()
        forgetFolders()
    }

    @Test fun `all items of a save are in the gallery and in the list, in the post's order`() = runBlocking {
        assertEquals(Result.success(), worker(ShareAction.SAVE).doWork())
        assertEquals(listOf("Photo 1.jpg", "Photo 2.jpg", "Photo 3.jpg"), media.names.values.toList())
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), listed().map { it.title })
        assertEquals(listOf(0, 1, 2), listed().map { it.place })
        assertEquals(1, listed().map { it.job }.toSet().size)
    }

    @Test fun `while the third item is fetched, the first two are already saved and out of the cache`() = runBlocking {
        val id = UUID.randomUUID()
        var saved = emptyList<String>()
        var inList = emptyList<String>()
        var folders = emptyList<String>()
        server.before = {
            if (it == "3") {
                saved = media.names.values.toList()
                inList = runBlocking { listed().map { item -> item.title } }
                folders = cached(id).list()!!.toList()
            }
        }
        worker(ShareAction.SAVE, id).doWork()
        assertEquals(listOf("Photo 1.jpg", "Photo 2.jpg"), saved)
        assertEquals(listOf("Photo 1", "Photo 2"), inList)
        assertEquals(listOf("2"), folders) // counted from 0
    }

    @Test fun `a send hands nothing on before the last item is there`() = runBlocking {
        var early: List<Download>? = null
        server.before = { if (it == "3") early = runBlocking { listed() } }
        assertEquals(Result.success().javaClass, worker(ShareAction.SEND).doWork().javaClass)
        assertEquals(emptyList<Download>(), early)
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), listed().map { it.title })
        assertEquals(emptyList<String>(), media.names.values.toList())
    }

    @Test fun `a cancelled save keeps the finished items and nothing of the others`() = runBlocking {
        val id = UUID.randomUUID()
        cancelDuring("2", worker(ShareAction.SAVE, id))
        assertEquals(listOf("Photo 1.jpg"), media.names.values.toList())
        assertEquals(listOf("Photo 1"), listed().map { it.title })
        assertFalse(cached(id).exists())
    }

    @Test fun `a cancelled send leaves nothing`() = runBlocking {
        val id = UUID.randomUUID()
        cancelDuring("2", worker(ShareAction.SEND, id))
        assertEquals(emptyList<Download>(), listed())
        assertEquals(emptyList<String>(), SentFiles.dir(app).list().orEmpty().toList())
        assertFalse(cached(id).exists())
    }

    @Test fun `a job that runs again fetches only what is missing`() = goesOn(UUID.randomUUID()) { it }

    @Test fun `the same share after a cancel fetches only what is missing`() = goesOn(UUID.randomUUID()) { UUID.randomUUID() }

    private fun goesOn(first: UUID, second: (UUID) -> UUID) = runBlocking {
        cancelDuring("2", worker(ShareAction.SAVE, first))
        server.asked.clear()
        assertEquals(Result.success(), worker(ShareAction.SAVE, second(first)).doWork())
        assertEquals(listOf("2", "3"), server.asked.toList())
        assertEquals(listOf("Photo 1.jpg", "Photo 2.jpg", "Photo 3.jpg"), media.names.values.toList())
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), listed().map { it.title })
        assertEquals(1, listed().map { it.job }.toSet().size)
    }

    @Test fun `an item that fails does not stop the others`() = runBlocking {
        server.before = { if (it == "2") throw IOException("gone") }
        assertEquals(Result.success(), worker(ShareAction.SAVE).doWork())
        assertEquals(listOf("Photo 1.jpg", "Photo 3.jpg"), media.names.values.toList())
    }

    @Test fun `a cancelled save tells what is there, until the job runs again`() = runBlocking {
        val id = UUID.randomUUID()
        cancelDuring("2", worker(ShareAction.SAVE, id))
        assertEquals(listOf("Stopped · 1 of 3 saved"), told())
        var during = emptyList<String>()
        server.before = { if (it == "3") during = told() }
        worker(ShareAction.SAVE, id).doWork()
        assertFalse(during.toString(), during.any { "Stopped" in it })
        assertEquals(listOf("Saved · 3 photos · 9 B"), told())
    }

    @Test fun `no notification after a cancel with nothing saved, or of a send`() {
        cancelDuring("1", worker(ShareAction.SAVE))
        cancelDuring("2", worker(ShareAction.SEND))
        assertEquals(emptyList<String>(), told())
    }

    private val video = MediaItem(link, MediaInfo("Video", null, "x.com", true, setOf(720), null, null), id = "$post v", index = 2)

    /** Runs a save of [video] with [ytDlp], which gets the info JSON of each call and writes the file when it returns. */
    private fun saveVideo(ytDlp: suspend (JsonNode) -> Unit): CoroutineWorker {
        FetchWorker.ytDlp = { _, args, _ ->
            val info = File(args[args.indexOf("--load-info-json") + 1])
            ytDlp(ObjectMapper().readTree(info))
            File(info.parentFile, "media.mp4").writeText("abc")
        }
        val request = FetchRequest(ShareAction.SAVE, Choice(MediaType.VIDEO, Quality.Best, Format.MP4), link, FetchTarget.of(video))
        return TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build()
    }

    private fun keepReading() = Readings.of(app).put(link, """{"_type": "video", "playlist_index": 2, "formats": [{"url": "https://media"}]}""")

    @Test fun `a video is downloaded from what the sheet read`() = runBlocking {
        keepReading()
        val calls = mutableListOf<JsonNode>()
        assertEquals(Result.success(), saveVideo { info -> calls.add(info) }.doWork())
        assertEquals(listOf("https://media"), calls.map { it.at("/formats/0/url").asText() })
        assertEquals("Video", calls.single()["title"].asText())
    }

    @Test fun `when that no longer works, the link is read again`() = runBlocking {
        keepReading()
        val calls = mutableListOf<String>()
        assertEquals(Result.success(), saveVideo { calls += it["_type"].asText(); if (calls.size == 1) throw ShareFailure(R.string.fetch_failed) }.doWork())
        assertEquals(listOf("video", "url_transparent"), calls)
        assertEquals(listOf("Video"), listed().map { it.title })
    }

    @Test fun `without an earlier reading the link is read once`() = runBlocking {
        val calls = mutableListOf<String>()
        saveVideo { calls += it["_type"].asText() }.doWork()
        assertEquals(listOf("url_transparent"), calls)
    }

    @Test fun `a cancel is no reason to read the link again`() = runBlocking {
        keepReading()
        var calls = 0
        val begun = CompletableDeferred<Unit>()
        val worker = saveVideo { calls++; begun.complete(Unit); awaitCancellation() }
        val job = launch(Dispatchers.Default) { worker.doWork() }
        begun.await()
        job.cancelAndJoin()
        assertEquals(1, calls)
        assertEquals(emptyList<Download>(), listed())
    }

    // Songs of a Spotify album: listed, and each matched when it is its turn

    private val album = "https://open.spotify.com/album/${post.replace("-", "")}"
    private val mp3 = Choice(MediaType.AUDIO, Quality.Best, Format.MP3)
    private fun song(n: Int) = MediaItem(
        "https://open.spotify.com/track/$n", MediaInfo("Song $n", null, "open.spotify.com", false, emptySet(), null, null, 200, artist = "Band"),
        id = "spotify $post $n", post = "Album", listed = true, cover = "https://i.scdn.co/album",
    )
    private val songs = (1..10).map(::song)
    private val matched = mutableListOf<String>()

    /** Saves or sends [picked]; song 4 has no match. */
    private fun fetchSongs(picked: List<MediaItem> = songs, action: ShareAction = ShareAction.SAVE): CoroutineWorker {
        ReadLinks.of(app).put(album, songs)
        FetchWorker.item = { _, url, site ->
            matched += url
            val n = url.substringAfterLast('/').toInt()
            if (n == 4) throw ShareFailure(R.string.no_matching_song)
            song(n).copy(
                url = "https://music.youtube.com/watch?v=$n", listed = false,
                info = MediaInfo("Video $n", null, site, true, setOf(720), "opus", null),
                spotify = SpotifyTrack("Song $n", listOf("Band"), "Album", "1973", 200, null, number = n),
            )
        }
        FetchWorker.ytDlp = { _, args, _ -> File(File(args[args.indexOf("--load-info-json") + 1]).parentFile, "media.mp3").writeText("abc") }
        val request = FetchRequest(action, mp3, album, picks = picked.map { it.id.hashCode() })
        return TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build()
    }

    @Test fun `a song without a match does not stop the album, and is named`() = runBlocking {
        assertEquals(Result.success(), fetchSongs().doWork())
        assertEquals((1..10).filter { it != 4 }.map { "Song $it" }, listed().map { it.title })
        assertEquals("Album", listed().first().post)
        val lines = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single().extras.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT).toString().lines()
        assertEquals("1 of 10 couldn't be downloaded. No matching song found on YouTube Music", lines[0])
        assertEquals("Missing: Song 4", lines[1])
    }

    @Test fun `a song fetched before is neither matched nor downloaded again`() = runBlocking {
        fetchSongs(listOf(songs[1])).doWork()
        assertEquals(listOf("https://open.spotify.com/track/2"), matched)
        matched.clear()
        assertEquals(Result.success(), fetchSongs(songs.take(3)).doWork())
        assertEquals(listOf("https://open.spotify.com/track/1", "https://open.spotify.com/track/3"), matched)
        assertEquals(listOf("Song 1", "Song 2", "Song 3"), listed().map { it.title })
    }

    @Test fun `a send tells the sheet which songs are missing`() = runBlocking {
        val result = fetchSongs(songs.take(5), ShareAction.SEND).doWork()
        assertEquals(listOf("Song 4"), result.outputData.getStringArray(FetchWorker.MISSING)!!.toList())
    }

    // A site that refuses

    /** YouTube refuses the songs with these [numbers]. */
    private fun refuse(numbers: Iterable<Int>) {
        val works = FetchWorker.item
        FetchWorker.item = { context, url, site ->
            if (url.substringAfterLast('/').toInt() in numbers) { matched += url; throw ShareFailure(R.string.refused) }
            works(context, url, site)
        }
    }
    private fun numbers() = matched.map { it.substringAfterLast('/').toInt() }

    @Test fun `after five refusals in a row the job asks for nothing more`() = runBlocking {
        val worker = fetchSongs()
        refuse(3..10)
        assertEquals(Result.success(), worker.doWork())
        assertEquals((1..7).toList(), numbers())
        assertEquals(listOf("Song 1", "Song 2"), listed().map { it.title })
        assertEquals(listOf("8 of 10 couldn't be downloaded. YouTube refuses downloads for now. Try again later."), told())
    }

    @Test fun `refusals now and then do not stop the job, a download starts the count anew`() = runBlocking {
        val worker = fetchSongs()
        refuse(setOf(1, 2, 3, 5, 7, 8, 9, 10)) // and song 4 has no match
        worker.doWork()
        assertEquals((1..10).toList(), numbers())
        assertEquals(listOf("Song 6"), listed().map { it.title })
    }

    @Test fun `what Ferry has already is still saved and sent after a stop`() = runBlocking {
        for (action in ShareAction.entries) {
            fetchSongs(listOf(songs[8]), action).doWork()
            matched.clear()
            val worker = fetchSongs(action = action)
            refuse(1..10)
            assertEquals(Result.success().javaClass, worker.doWork().javaClass)
            assertEquals((1..5).toList(), numbers())
            assertEquals(listOf("Song 9"), recent.handedOver(worker.id.hashCode()).map { it.title })
            recent.remove(listed())
        }
    }

    @Test fun `a send keeps the places of what arrived`() = runBlocking {
        server.before = { if (it == "2") throw IOException("gone") }
        worker(ShareAction.SEND).doWork()
        assertEquals(listOf("Photo 1" to 0, "Photo 3" to 2), listed().map { it.title to it.place })
    }

    // Waiting for the connection

    /** The connection drops when the picture 2 is asked for, and comes back when [back] says so. */
    private fun dropsAt2(back: () -> Boolean) {
        FetchWorker.resolve = { _, _ -> throw ShareFailure(R.string.no_network) }
        var dropped = false
        server.before = {
            if (it == "2" && !dropped) { dropped = true; online = false }
            if (!online) throw IOException("gone") // Java asks once more by itself
        }
        FetchWorker.online = { online = online || back(); online }
    }

    @Test fun `once the connection is back the job goes on with the same item, and says that it waits`() = runBlocking {
        for (action in ShareAction.entries) {
            val id = UUID.randomUUID()
            var texts = emptyList<String>()
            dropsAt2 { texts = told(); "Waiting for connection" in texts && Running.find(id)!!.run { waiting && percent == 33 } }
            assertEquals(Result.success().javaClass, withTimeout(10_000) { worker(action, id).doWork() }.javaClass)
            assertEquals(3, recent.handedOver(id.hashCode()).size)
            assertEquals(listOf("Waiting for connection"), texts)
            recent.remove(listed())
            app.getSystemService(NotificationManager::class.java).cancelAll()
        }
    }

    @Test fun `when it stays away the items that are left have failed, and none is tried`() = runBlocking {
        FetchWorker.patience = 100
        dropsAt2 { false }
        assertEquals(Result.success(), worker(ShareAction.SAVE).doWork())
        assertEquals(setOf("1", "2"), server.asked.toSet())
        assertEquals(listOf("Photo 1"), listed().map { it.title })
        assertEquals(listOf("2 of 3 couldn't be downloaded. No internet connection"), told())
    }

    @Test fun `a cancel while it waits ends the job as any other`() = runBlocking {
        val id = UUID.randomUUID()
        val waits = CompletableDeferred<Unit>()
        dropsAt2 { if (Running.find(id)?.waiting == true) waits.complete(Unit); false }
        val job = launch(Dispatchers.Default) { worker(ShareAction.SAVE, id).doWork() }
        withTimeout(5_000) { waits.await(); job.cancelAndJoin() }
        assertEquals(listOf("Stopped · 1 of 3 saved"), told())
        assertNull(Running.find(id))
    }

    @Test fun `an item cancelled while it waits lets the next one wait`() = runBlocking {
        val id = UUID.randomUUID()
        dropsAt2 {
            val waits = Running.find(id)?.waiting == true
            if (waits) Running.cancel(id, items[1].id)
            waits && Running.find(id)!!.items[2].state == FETCHING
        }
        withTimeout(10_000) { worker(ShareAction.SAVE, id).doWork() }
        assertEquals(listOf("Photo 1", "Photo 3"), listed().map { it.title })
        assertEquals(listOf("Saved · 2 photos · 6 B"), told())
    }

    @Test fun `a link that cannot be read without a connection waits too`() = runBlocking {
        val new = "https://x.com/someone/status/new$post"
        FetchWorker.resolve = { _, _ -> if (online) items.take(1) else throw ShareFailure(R.string.no_network) }
        val states = CopyOnWriteArrayList<FetchState>()
        FetchWorker.online = { online = online || "Waiting for connection" in told() && FetchState.Running(0, waiting = true) in states; online }
        online = false
        val id = UUID.randomUUID()
        val request = FetchRequest(ShareAction.SEND, Options.PHOTO, new)
        withTimeout(10_000) { Fetches.send(app, id, request).first { states += it; it is FetchState.Done } }
        assertEquals(listOf("Photo 1"), listed().map { it.title })
    }

    // What failed, and another try

    private suspend fun failures() = recent.entriesWith(Running.shares).first().first.filter { it.failed != null && post in it.item }.sortedBy { it.place }
    private suspend fun reasons() = failures().map { it.title to it.failed!!.reason }
    private suspend fun retry(items: List<Download>, page: Boolean = false) = Fetches.retry(app, items.map { it.key }, page)
    private suspend fun ended(id: UUID) = WorkManager.getInstance(app).getWorkInfoByIdFlow(id).first { it?.state?.isFinished == true }!!.state
    /** Tries these again and waits for the end. */
    private suspend fun retried(items: List<Download>, page: Boolean = false) = withTimeout(10_000) {
        retry(items, page)
        ended(failures().firstNotNullOfOrNull { it.failed!!.retry } ?: return@withTimeout)
    }
    private fun breaks(vararg names: String) { server.before = { if (it in names) throw IOException("gone") } }

    @Test fun `what failed is listed at the end of the job, with its place, link and choice`() = runBlocking {
        for (action in ShareAction.entries) {
            var early: List<Download>? = null
            server.before = {
                if (it == "2") throw IOException("gone")
                if (it == "3") early = runBlocking { failures() }
            }
            val worker = worker(action)
            worker.doWork()
            assertEquals(emptyList<Download>(), early)
            val failure = failures().single { it.action == action }
            assertEquals(listOf("Photo 2", "Post", 1, worker.id.hashCode(), link, link, "x.com"), failure.run { listOf(title, post, place, job, shared, this.link, site) })
            assertEquals(Failed(Reason.FAILED), failure.failed)
            assertTrue(failure.used < listed().first { it.title == "Photo 1" }.used)
            recent.remove(listed() + failures())
        }
    }

    @Test fun `a job with nothing but failures lists them all, and the tap opens Ferry`() = runBlocking {
        breaks("1", "2", "3")
        val worker = worker(ShareAction.SAVE)
        assertEquals(Result.failure().javaClass, worker.doWork().javaClass)
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), failures().map { it.title })
        val tap = shadowOf(shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single().contentIntent).savedIntent
        assertEquals(worker.id.hashCode(), MainActivity.job(tap))
    }

    @Test fun `a link that could not be read is listed under its address`() = runBlocking {
        val new = "https://x.com/someone/status/new$post"
        FetchWorker.resolve = { _, _ -> throw ShareFailure(R.string.no_answer) }
        val request = FetchRequest(ShareAction.SAVE, Options.PHOTO, "$new?utm_source=x")
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        assertEquals(listOf(new to Reason.NO_ANSWER), reasons())
        FetchWorker.resolve = { _, _ -> items.take(1) }
        retried(failures())
        assertEquals(emptyList<Any>(), reasons())
        assertEquals(listOf("Photo 1"), listed().map { it.title })
    }

    @Test fun `after a cancel nothing is listed as failed`() {
        breaks("1")
        val asked = CompletableDeferred<Unit>()
        runBlocking {
            server.before = { if (it == "1") throw IOException("gone"); asked.complete(Unit); Thread.sleep(200) }
            val job = launch(Dispatchers.Default) { worker(ShareAction.SAVE).doWork() }
            asked.await()
            job.cancelAndJoin()
            assertEquals(emptyList<Any>(), reasons())
        }
    }

    @Test fun `a login that the sheet asks for is no failure, and without a sheet it is`() = runBlocking {
        for (onScreen in listOf(true, false)) {
            val id = UUID.randomUUID()
            if (onScreen) Fetches.onScreen += id
            FetchWorker.resolve = { _, _ -> throw LoginNeeded() }
            val request = FetchRequest(ShareAction.SEND, Options.PHOTO, "https://www.instagram.com/p/$post/")
            TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).build().doWork()
            assertEquals(if (onScreen) emptyList() else listOf(Reason.NEEDS_SIGN_IN), failures().map { it.failed!!.reason })
            Fetches.onScreen -= id
        }
    }

    @Test fun `one of many is tried again alone, and comes back into its share and place`() = runBlocking {
        breaks("2")
        val worker = worker(ShareAction.SAVE)
        worker.doWork()
        server.before = {}
        server.asked.clear()
        retried(failures())
        assertEquals(listOf("2"), server.asked.toList())
        assertEquals(emptyList<Any>(), reasons())
        val share = recent.handedOver(worker.id.hashCode())
        assertEquals(listOf("Photo 1" to 0, "Photo 2" to 1, "Photo 3" to 2), share.map { it.title to it.place }.sortedBy { it.second })
        assertEquals("the share goes to the top", "Photo 2", share.first().title)
        assertEquals("the end of the first try is gone", listOf("Saved · 1 photo · 3 B"), told())
    }

    @Test fun `all are tried again but those that no try would change`() = runBlocking {
        val worker = fetchSongs(songs.take(5))
        val works = FetchWorker.item
        refuse(2..3)
        worker.doWork()
        assertEquals(listOf("Song 2" to Reason.REFUSED, "Song 3" to Reason.REFUSED, "Song 4" to Reason.NO_MATCH), reasons())
        assertEquals(listOf("Band" to "https://open.spotify.com/track/2"), failures().take(1).map { it.artist to it.link })
        matched.clear()
        FetchWorker.item = works
        retried(failures())
        assertEquals(listOf(2, 3), numbers())
        assertEquals(listOf("Song 4" to Reason.NO_MATCH), reasons())
        assertEquals(listOf(0, 1, 2, 4), recent.handedOver(worker.id.hashCode()).map { it.place }.sorted())
    }

    @Test fun `an item that fails again has the new reason and is told once more`() = runBlocking {
        breaks("2")
        worker(ShareAction.SAVE).doWork()
        ReadLinks.of(app).put(link, listOf(items[0], items[2])) // the photo was deleted
        FetchWorker.resolve = { _, _ -> listOf(items[0], items[2]) }
        retried(failures())
        assertEquals(listOf("Photo 2" to Reason.UNAVAILABLE), reasons())
        assertEquals(1 to null, failures().single().run { place to failed!!.retry })
        assertEquals(1, told().size)
    }

    @Test fun `what is missing in a list known only in part is looked for`() = runBlocking {
        breaks("1", "3")
        worker(ShareAction.SAVE).doWork()
        server.before = {}
        ReadLinks.of(app).put(link, items.take(2).map { it.copy(total = 3) })
        FetchWorker.resolve = { _, _ -> items }
        retried(failures())
        assertEquals(emptyList<Any>(), reasons())
        assertEquals(3, listed().size)
    }

    @Test fun `when the link cannot be read any more, each item of the retry has that reason`() = runBlocking {
        breaks("1", "3")
        worker(ShareAction.SAVE).doWork()
        ReadLinks.of(app).put(link, items.take(1).map { it.copy(total = 3) })
        FetchWorker.resolve = { _, _ -> throw ShareFailure(R.string.no_answer) }
        retried(failures())
        assertEquals(listOf("Photo 1" to Reason.NO_ANSWER, "Photo 3" to Reason.NO_ANSWER), reasons())
    }

    @Test fun `a send that is tried again opens nothing and waits in the list`() = runBlocking {
        breaks("2")
        val worker = worker(ShareAction.SEND)
        worker.doWork()
        server.before = {}
        retried(failures())
        assertEquals(listOf(0, 1, 2), recent.handedOver(worker.id.hashCode()).map { it.place }.sorted())
        assertEquals(listOf("Ready to send · 1 photo · 3 B"), told())
        val shown = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
        assertEquals(worker.id.hashCode(), MainActivity.job(shadowOf(shown.contentIntent).savedIntent))
        assertEquals("result", shown.channelId) // which does not pop up
    }

    @Test fun `with the list on screen the end is told there only`() = runBlocking {
        breaks("2")
        worker(ShareAction.SAVE).doWork()
        Fetches.listOnScreen = true
        try {
            retried(failures())
            assertEquals(listOf(Reason.FAILED), failures().map { it.failed!!.reason })
            server.before = {}
            retried(failures())
            assertEquals(3, listed().size)
            assertEquals(emptyList<String>(), told())
        } finally {
            Fetches.listOnScreen = false
        }
    }

    @Test fun `one of a retry is cancelled, and the others go on`() = runBlocking {
        breaks("1", "2", "3")
        worker(ShareAction.SAVE).doWork()
        val asked = CompletableDeferred<Unit>()
        val go = CountDownLatch(1)
        server.before = { if (it == "1") { asked.complete(Unit); go.await() } }
        retry(failures())
        withTimeout(10_000) { asked.await() }
        val running = failures()
        val id = running[0].failed!!.retry!!
        assertEquals(listOf(id, id, id), running.map { it.failed!!.retry })
        assertTrue(Running.find(id)!!.retry)
        retry(running) // pressed twice
        assertEquals(1, Running.shares.value.size)
        Fetches.cancelRetry(app, listOf(running[1]))
        assertEquals("at once", listOf(id, null, id), failures().map { it.failed!!.retry })
        go.countDown()
        withTimeout(10_000) { ended(id) }
        assertEquals(listOf("Photo 2" to Reason.FAILED), reasons())
        assertEquals(listOf("Photo 1", "Photo 3"), listed().map { it.title })
    }

    @Test fun `with all of a retry cancelled it ends without a word`() = runBlocking {
        breaks("2")
        worker(ShareAction.SAVE).doWork()
        val asked = CompletableDeferred<Unit>()
        val go = CountDownLatch(1)
        server.before = { asked.complete(Unit); go.await() }
        retry(failures())
        withTimeout(10_000) { asked.await() }
        val running = failures().single()
        Fetches.cancelRetry(app, listOf(running))
        go.countDown()
        withTimeout(10_000) { ended(running.failed!!.retry!!); Running.shares.first { it.isEmpty() } }
        assertEquals(listOf("Photo 2" to Reason.FAILED), reasons())
        assertNull(failures().single().failed!!.retry)
        assertEquals(emptyList<String>(), told())
    }

    @Test fun `a retry that Android runs again goes on with what is left`() = runBlocking {
        breaks("1", "2", "3")
        val first = worker(ShareAction.SAVE)
        first.doWork()
        server.before = {}
        val id = UUID.randomUUID()
        val tried = recent.retry(failures().map { it.key }, id)
        recent.endRetry(setOf(id), listOf(tried[0].item)) // the user cancelled it before
        val request = FetchRequest(ShareAction.SAVE, Options.PHOTO, link, picks = tried.map { it.item.hashCode() }, retryOf = tried[0].job)
        TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).setRunAttemptCount(1).build().doWork()
        assertEquals(listOf("Photo 2", "Photo 3"), listed().map { it.title })
        assertEquals(listOf("Photo 1" to Reason.FAILED), reasons())
        assertEquals(listOf(first.id.hashCode()), listed().map { it.job }.distinct())
    }

    @Test fun `a retry whose job is gone can be started again`() = runBlocking {
        breaks("2")
        worker(ShareAction.SAVE).doWork()
        recent.retry(failures().map { it.key }, UUID.randomUUID())
        Fetches.endLostRetries(app)
        assertNull(failures().single().failed!!.retry)
        val asked = CompletableDeferred<Unit>()
        val go = CountDownLatch(1)
        server.before = { asked.complete(Unit); go.await() }
        retry(failures())
        withTimeout(10_000) { asked.await() }
        Fetches.endLostRetries(app)
        val id = failures().single().failed!!.retry!! // that one is no lost one
        go.countDown()
        withTimeout(10_000) { ended(id) }
        Unit
    }

    // Files that are gone, and all of them again

    private suspend fun gone() = recent.entriesWith(Running.shares).first().first.filter { it.gone && post in it.item }.sortedBy { it.place }
    private suspend fun lose(files: List<Download>) {
        for (it in files) if (it.action == ShareAction.SEND) File(SentFiles.dir(app), it.location!!).delete() else media.names.remove(Uri.parse(it.location))
        recent.clean()
    }
    /** Tries these again and waits for the end. */
    private suspend fun again(items: List<Download>, page: Boolean = false) = withTimeout(10_000) {
        retry(items, page)
        Running.shares.first { it.isEmpty() }
    }
    /** Begins to download these again and stops at the first request, until [go]. */
    private suspend fun begin(items: List<Download>, go: CountDownLatch): UUID {
        val asked = CompletableDeferred<Unit>()
        server.before = { asked.complete(Unit); go.await() }
        retry(items)
        withTimeout(10_000) { asked.await() }
        return Running.shares.value.single().id
    }
    private suspend fun titles() = listed().sortedBy { it.place }.map { it.title }

    @Test fun `three of nine are downloaded again, each back in its place, and no other`() = runBlocking {
        val nine = (1..9).map { Listing.photo("$post $it", "${server.address}/$it", null, "Photo $it", "x.com", "Post") }
        ReadLinks.of(app).put(link, nine)
        for (action in ShareAction.entries) {
            val request = FetchRequest(action, Options.PHOTO, link, picks = nine.map { it.id.hashCode() })
            val worker = TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build()
            worker.doWork()
            val before = listed()
            lose(before.filter { it.place in 6..8 })
            assertEquals(listOf("Photo 7", "Photo 8", "Photo 9"), gone().map { it.title })
            server.asked.clear()
            app.getSystemService(NotificationManager::class.java).cancelAll() // of the first downloads
            again(gone())
            assertEquals(listOf("7", "8", "9"), server.asked.toList())
            assertEquals(emptyList<Any>(), gone() + failures())
            assertEquals(nine.map { it.info.title }, titles())
            assertEquals(listOf(Triple(worker.id.hashCode(), action, "Post")), listed().map { Triple(it.job, it.action, it.post) }.distinct())
            assertEquals("the others are as they were", before.filter { it.place < 6 }, listed().filter { it.place < 6 })
            assertEquals(listOf(if (action == ShareAction.SEND) "Ready to send · 3 photos · 9 B" else "Saved · 3 photos · 9 B"), told())
            assertNull("no share menu", shadowOf(app).nextStartedActivity)
            recent.remove(listed())
        }
    }

    @Test fun `one of them is downloaded alone, also while another one is, and can be cancelled`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val (first, second, third) = gone()
        val go = CountDownLatch(1)
        val id = begin(listOf(first), go)
        assertEquals("Photo 1" to listOf("Photo 1"), Running.find(id)!!.run { title to this.items.map { it.title } })
        retry(listOf(first)) // a second press starts nothing
        retry(listOf(second))
        retry(listOf(third))
        assertEquals(3, gone().map { it.retry }.distinct().size)
        assertEquals(3, Running.shares.value.size)
        Fetches.cancelRetry(app, listOf(gone()[2]))
        go.countDown()
        withTimeout(10_000) { Running.shares.first { it.isEmpty() } }
        assertEquals(listOf("Photo 1" to 0, "Photo 2" to 1), listed().map { it.title to it.place }.sortedBy { it.second })
        assertEquals(1, (listed() + gone()).map { it.job }.distinct().size)
        assertEquals(listOf(third), gone())
        assertEquals(emptyList<Any>(), failures())
    }

    @Test fun `one that was removed from the site becomes a failed one, the others are back`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        ReadLinks.of(app).put(link, listOf(items[0], items[2]))
        FetchWorker.resolve = { _, _ -> listOf(items[0], items[2]) }
        again(gone())
        assertEquals(listOf("Photo 1", "Photo 3"), titles())
        assertEquals(listOf("Photo 2" to Reason.UNAVAILABLE), reasons())
        assertEquals(1 to null, failures().single().run { place to retry })
        assertEquals(emptyList<Any>(), gone())
    }

    @Test fun `when the link cannot be read, all that were tried have failed`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed().drop(1))
        ReadLinks.of(app).put(link, items.take(1).map { it.copy(total = 3) })
        FetchWorker.resolve = { _, _ -> throw ShareFailure(R.string.no_answer) }
        again(gone())
        assertEquals(listOf("Photo 2" to Reason.NO_ANSWER, "Photo 3" to Reason.NO_ANSWER), reasons())
        assertEquals(listOf("Photo 1"), titles())
        again(failures()) // which are now failed ones like others
        assertEquals(2, failures().size)
    }

    @Test fun `what was sent and what was saved before are again so, in one job`() = runBlocking {
        val request = FetchRequest(ShareAction.SAVE, Options.PHOTO, link, picks = items.drop(1).map { it.id.hashCode() })
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        worker(ShareAction.SEND).doWork()
        val before = listed().sortedBy { it.place }.map { Triple(it.title, it.action, it.job) }
        assertEquals(listOf(ShareAction.SEND, ShareAction.SAVE, ShareAction.SAVE), before.map { it.second })
        assertEquals(1, before.map { it.third }.distinct().size)
        lose(listed())
        assertEquals(emptyList<String>(), media.names.values.toList())
        assertEquals(3, gone().size)
        app.getSystemService(NotificationManager::class.java).cancelAll() // of the first downloads
        again(gone())
        assertEquals(before, listed().sortedBy { it.place }.map { Triple(it.title, it.action, it.job) })
        assertEquals(listOf("Photo 2.jpg", "Photo 3.jpg"), media.names.values.toList())
        assertEquals(1, told().size)
        // One of each fails, and each keeps what it was.
        lose(listed())
        breaks("1", "3")
        again(gone())
        assertEquals(listOf("Photo 1" to ShareAction.SEND, "Photo 3" to ShareAction.SAVE), failures().map { it.title to it.action })
        assertEquals(listOf("Photo 2" to ShareAction.SAVE), listed().map { it.title to it.action })
        server.before = {}
        again(failures())
        assertEquals(before, listed().sortedBy { it.place }.map { Triple(it.title, it.action, it.job) })
    }

    @Test fun `each has the type, quality and format from before`() = runBlocking {
        fun video(n: Int, vararg heights: Int) = MediaItem(link, MediaInfo("Video $n", null, "x.com", true, heights.toSet(), null, null), id = "$post v$n", index = n)
        fun choice(height: Int) = Choice(MediaType.VIDEO, Quality.Height(height), Format.MP4)
        val all = listOf(video(1, 1080, 720), video(2, 720), video(3, 1080, 720), items[0], video(5, 1080, 720))
        // What was asked for, where it had to be another one, and what came out.
        val choices = listOf(null to choice(1080), choice(1080) to choice(720), null to choice(720), choice(1080) to Options.PHOTO, null to mp3)
        ReadLinks.of(app).put(link, all)
        val files = all.zip(choices).mapIndexed { i, (item, choice) ->
            Download(item.id, item.info.title, "x.com", null, choice.second, ShareAction.SEND, 9L - i, "none $i", "", 77, "Post", i, link = link, shared = link, asked = choice.first)
        }
        FetchWorker.ytDlp = { _, args, _ -> File(File(args[args.indexOf("--load-info-json") + 1]).parentFile, if ("mp3" in args) "media.mp3" else "media.mp4").writeText("abc") }
        recent.add(files)
        again(gone())
        assertEquals(choices, listed().sortedBy { it.place }.map { it.asked to it.choice })
        assertEquals(emptyList<Any>(), gone() + failures())
        // Also where they fail.
        lose(listed())
        FetchWorker.ytDlp = { _, _, _ -> throw ShareFailure(R.string.fetch_failed) }
        breaks("1")
        again(gone())
        assertEquals(choices, failures().map { it.asked to it.choice })
    }

    @Test fun `one that is cancelled is gone as before, and a second press starts nothing`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val before = gone()
        val go = CountDownLatch(1)
        val id = begin(before, go)
        assertEquals(listOf(id, id, id), gone().map { it.retry })
        assertEquals("Post" to listOf("Photo 1", "Photo 2", "Photo 3"), Running.find(id)!!.run { title to this.items.map { it.title } })
        retry(before)
        retry(gone())
        assertEquals(1, Running.shares.value.size)
        Fetches.endLostRetries(app)
        Fetches.cancelRetry(app, listOf(gone()[1]))
        assertEquals("at once", listOf(id, null, id), gone().map { it.retry })
        go.countDown()
        withTimeout(10_000) { ended(id) }
        assertEquals(listOf("Photo 1", "Photo 3"), titles())
        assertEquals(before.subList(1, 2), gone())
        assertEquals(emptyList<Any>(), failures())
    }

    @Test fun `with all cancelled, or the job itself, they are gone as before`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val before = gone()
        for (cancel in listOf<suspend (UUID) -> Unit>({ Fetches.cancelRetry(app, gone()) }, { Fetches.cancel(app, it) })) {
            val go = CountDownLatch(1)
            val id = begin(before, go)
            cancel(id)
            go.countDown()
            withTimeout(10_000) { while (gone() != before) delay(20) }
            assertEquals(emptyList<Any>(), failures() + listed())
            assertEquals(emptyList<String>(), told())
        }
    }

    @Test fun `one cancelled before the link could be read did not fail`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val before = gone()
        val asked = CompletableDeferred<Unit>()
        val go = CompletableDeferred<Unit>()
        ReadLinks.of(app).put(link, emptyList())
        FetchWorker.resolve = { _, _ -> asked.complete(Unit); go.await(); throw ShareFailure(R.string.no_answer) }
        retry(before)
        withTimeout(10_000) { asked.await() }
        Fetches.cancelRetry(app, listOf(gone()[1]))
        go.complete(Unit)
        withTimeout(10_000) { Running.shares.first { it.isEmpty() } }
        assertEquals(listOf("Photo 1", "Photo 3"), failures().map { it.title })
        assertEquals(before.subList(1, 2), gone())
    }

    @Test fun `when the job is lost they are gone as before`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val before = gone()
        recent.retry(before.map { it.key }, UUID.randomUUID())
        assertEquals(3, gone().count { it.retrying })
        Fetches.endLostRetries(app)
        assertEquals(before, gone())
    }

    @Test fun `a job that Android runs again goes on with what is still gone`() = runBlocking {
        val first = worker(ShareAction.SEND)
        first.doWork()
        lose(listed())
        val id = UUID.randomUUID()
        val tried = recent.retry(gone().map { it.key }, id)
        recent.endRetry(setOf(id), listOf(tried[0].item)) // the user cancelled it before
        val request = FetchRequest(ShareAction.SEND, Options.PHOTO, link, picks = tried.map { it.item.hashCode() }, retryOf = tried[0].job)
        TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).setRunAttemptCount(1).build().doWork()
        assertEquals(listOf("Photo 2", "Photo 3"), titles())
        assertEquals(listOf("Photo 1" to null), gone().map { it.title to it.retry })
        assertEquals(listOf(first.id.hashCode()), listed().map { it.job }.distinct())
    }

    @Test fun `files that another share has saved since stay in that share, and the missing ones are downloaded`() = runBlocking {
        val sent = worker(ShareAction.SEND)
        sent.doWork()
        lose(listed().filter { it.place > 0 })
        val saves = worker(ShareAction.SAVE)
        saves.doWork()
        val saved = recent.handedOver(saves.id.hashCode())
        assertEquals(3, saved.size)
        server.asked.clear()
        again(gone())
        assertEquals(listOf("2", "3"), server.asked.toList())
        assertEquals(saved, recent.handedOver(saves.id.hashCode()))
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3").map { it to ShareAction.SEND }, recent.handedOver(sent.id.hashCode()).sortedBy { it.place }.map { it.title to it.action })
        assertEquals(emptyList<Any>(), gone())
    }

    @Test fun `a cancel leaves the files of another share alone too`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val before = gone()
        val request = FetchRequest(ShareAction.SAVE, Options.PHOTO, link, picks = items.take(2).map { it.id.hashCode() })
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        val saved = listed()
        val asked = CompletableDeferred<Unit>()
        val go = CountDownLatch(1)
        server.before = { if (it == "3") { asked.complete(Unit); go.await() } }
        retry(before)
        withTimeout(10_000) { asked.await() }
        Fetches.cancel(app, Running.shares.value.single().id)
        go.countDown()
        withTimeout(10_000) { while (gone() != before) delay(20) }
        assertEquals(saved, listed())
    }

    @Test fun `the other edition of a missing song stays in its share`() = runBlocking {
        for (action in ShareAction.entries) {
            val first = fetchEditions(1, action = action)
            first.doWork()
            lose(listed())
            val other = fetchEditions(11, action = action)
            other.doWork()
            val before = listed()
            assertEquals(ids(11), before.map { it.item })
            ReadLinks.of(app).put(bestOf, listOf(song(1)))
            again(gone())
            assertEquals(before, listed().filter { it.job == other.id.hashCode() })
            assertEquals(ids(1), listed().filter { it.job == first.id.hashCode() }.map { it.item })
            recent.remove(listed())
        }
    }

    @Test fun `a missing saved file is copied from one that was sent, which stays as it is`() = runBlocking {
        val saves = worker(ShareAction.SAVE)
        saves.doWork()
        lose(listed())
        worker(ShareAction.SEND).doWork()
        val sent = listed()
        server.asked.clear()
        again(gone())
        assertEquals(emptyList<String>(), server.asked.toList())
        assertEquals(sent, listed().filter { it.action == ShareAction.SEND })
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), recent.handedOver(saves.id.hashCode()).sortedBy { it.place }.map { it.title })
        assertEquals(listOf("Photo 1.jpg", "Photo 2.jpg", "Photo 3.jpg"), media.names.values.toList())
    }

    @Test fun `one that another share brings meanwhile is not fetched and stays there`() = runBlocking {
        worker(ShareAction.SEND).doWork()
        lose(listed())
        val missing = gone()
        val go = CountDownLatch(1)
        val id = begin(missing, go)
        File(SentFiles.dir(app), "other $post.jpg").writeText("abc")
        val other = missing[1].copy(location = "other $post.jpg", job = 999, place = 7, used = System.currentTimeMillis())
        recent.add(other)
        val there = listed().single()
        server.asked.clear()
        go.countDown()
        withTimeout(10_000) { ended(id) }
        assertEquals(listOf("3"), server.asked.toList())
        assertEquals(there, listed().single { it.title == "Photo 2" })
        assertEquals(3 to emptyList<Any>(), listed().size to gone() + failures())
    }

    @Test fun `cancelling one while another is not in the post any more leaves it as it was`() = runBlocking {
        val two = items.take(2).map { it.id }
        /** Tries the first two again and cancels the first, while the second is no longer there. */
        suspend fun tryBoth(both: List<Download>) {
            ReadLinks.of(app).put(link, listOf(items[0], items[2]))
            FetchWorker.resolve = { _, _ -> listOf(items[0], items[2]) }
            val go = CountDownLatch(1)
            begin(both, go)
            Fetches.cancelRetry(app, both.take(1).map { old -> (gone() + failures()).single { it.item == old.item } })
            go.countDown()
            withTimeout(10_000) { Running.shares.first { it.isEmpty() } }
            server.before = {}
        }
        worker(ShareAction.SEND).doWork()
        lose(listed().filter { it.item in two })
        val missing = gone()
        tryBoth(missing)
        assertEquals(missing.take(1), gone())
        assertEquals(listOf("Photo 2" to Reason.UNAVAILABLE), reasons())
        recent.remove(gone() + failures() + listed())
        // The same for failed ones.
        ReadLinks.of(app).put(link, items)
        breaks("1", "2")
        worker(ShareAction.SEND).doWork()
        val failed = failures()
        tryBoth(failed)
        assertEquals(failed.take(1), failures().take(1))
        assertEquals(listOf("Photo 1" to Reason.FAILED, "Photo 2" to Reason.UNAVAILABLE), reasons())
    }

    /** A share whose first photo was sent and whose others were saved before; all are gone. */
    private suspend fun loseMixed(): List<Download> {
        val request = FetchRequest(ShareAction.SAVE, Options.PHOTO, link, picks = items.drop(1).map { it.id.hashCode() })
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        worker(ShareAction.SEND).doWork()
        lose(listed())
        app.getSystemService(NotificationManager::class.java).cancelAll()
        return gone().also { assertEquals(listOf(ShareAction.SEND, ShareAction.SAVE, ShareAction.SAVE), it.map { file -> file.action }) }
    }
    private fun toldInFull() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.map { it.extras.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT).toString() }

    @Test fun `the end tells apart what was saved and what can be sent`() = runBlocking {
        val missing = loseMixed()
        again(missing)
        assertEquals(listOf("Saved · 2 photos · 6 B\nReady to send · 1 photo · 3 B"), toldInFull())
        lose(listed())
        breaks("1")
        again(gone())
        assertEquals(listOf("1 of 3 couldn't be downloaded.\nMissing: Photo 1\nSaved · 2 photos · 6 B"), toldInFull())
    }

    @Test fun `a cancelled job of sent and saved ones says what is saved, and the rest is gone as before`() = runBlocking {
        val missing = loseMixed()
        val asked = CompletableDeferred<Unit>()
        val go = CountDownLatch(1)
        server.before = { if (it == "3") { asked.complete(Unit); go.await() } }
        retry(missing)
        withTimeout(10_000) { asked.await() }
        Fetches.cancel(app, Running.shares.value.single().id)
        go.countDown()
        withTimeout(10_000) { while (gone() != missing - missing[1] || told().isEmpty()) delay(20) }
        assertEquals(listOf("Stopped · 1 of 3 saved"), told())
        assertEquals(listOf(Triple("Photo 2", ShareAction.SAVE, 1)), listed().map { Triple(it.title, it.action, it.place) })
        assertEquals(listOf("Photo 2.jpg"), media.names.values.toList())
        assertEquals(emptyList<Any>(), failures())
    }

    @Test fun `a job of sent and saved ones that Android runs again fetches the rest, each as before`() = runBlocking {
        val missing = loseMixed()
        val id = UUID.randomUUID()
        recent.retry(missing.map { it.key }, id)
        val request = FetchRequest(ShareAction.SEND, Options.PHOTO, link, picks = missing.map { it.item.hashCode() }, retryOf = missing[0].job)
        fun run(attempt: Int) = TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).setRunAttemptCount(attempt).build()
        cancelDuring("3", run(0))
        recent.retry(gone().map { it.key }, id) // which stays noted when Android stops the job
        assertEquals(listOf("Photo 2"), titles())
        server.asked.clear()
        run(1).doWork()
        assertEquals(listOf("1", "3"), server.asked.toList())
        assertEquals(missing.map { Triple(it.title, it.action, it.job) }, listed().sortedBy { it.place }.map { Triple(it.title, it.action, it.job) })
        assertEquals(listOf("Photo 2.jpg", "Photo 3.jpg"), media.names.values.toList())
        assertEquals(emptyList<Any>(), gone() + failures())
    }

    // Where each came from

    /** Its own link and the one it was shared with. */
    private suspend fun links() = listed().map { it.link to it.shared }

    @Test fun `a video of a playlist that has only 720p remembers that 1080p was asked for`() = runBlocking {
        val list = "https://www.youtube.com/playlist?list=$post"
        val listed = video.copy(info = video.info.copy(site = "youtube.com", heights = setOf(1080, 720, 480)), listed = true)
        ReadLinks.of(app).put(list, listOf(listed, listed.copy(id = "other")))
        saveVideo {}
        FetchWorker.item = { _, _, _ -> video }
        fun choice(height: Int) = Choice(MediaType.VIDEO, Quality.Height(height), Format.MP4)
        for ((asked, kept) in listOf(1080 to choice(1080), 720 to choice(1080))) {
            val request = FetchRequest(ShareAction.SAVE, choice(asked), list, picks = listOf(video.id.hashCode()))
            assertEquals(Result.success(), TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork())
            assertEquals(listOf(choice(720) to kept), listed().map { it.choice to it.asked })
        }
    }

    @Test fun `a video keeps the link it was shared with, without tracking parameters`() = runBlocking {
        val before = System.currentTimeMillis()
        saveVideo {}
        val shared = "https://www.youtube.com/watch?v=$post"
        val request = FetchRequest(ShareAction.SAVE, Choice(MediaType.VIDEO, Quality.Best, Format.MP4), "$shared&si=me", FetchTarget.of(video))
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        assertEquals(listOf<Pair<String?, String?>>(shared to shared), links())
        assertTrue(listed().single().first!! in before..System.currentTimeMillis())
    }

    @Test fun `a photo keeps the post's link and not its own address, which expires`() = runBlocking {
        for (action in listOf(ShareAction.SEND, ShareAction.SAVE)) { // the other way round, the send would use the saved files
            worker(action).doWork()
            assertEquals(List(3) { link to link }, listed().filter { it.action == action }.map { it.link to it.shared })
        }
    }

    @Test fun `a song keeps its own page, the playlist's link and its artist`() = runBlocking {
        fetchSongs(songs.take(2)).doWork()
        assertEquals((1..2).map { "https://open.spotify.com/track/$it" to album }, links())
        assertEquals(listOf("Band", "Band"), listed().map { it.artist })
    }

    @Test fun `a song that is there already keeps its own page and takes the link of the new share`() = runBlocking {
        fetchSongs(listOf(songs[0])).doWork()
        val first = listed().single().first
        fetchEditions(1).doWork()
        assertEquals(listOf<Pair<String?, String?>>("https://open.spotify.com/track/1" to bestOf), links())
        assertEquals(first, listed().single().first)
    }

    @Test fun `the artist that yt-dlp tells is kept, and none where it tells none`() = runBlocking {
        for ((n, told) in listOf("Band" to "Band\n", null to "\n").withIndex().map { it.index to it.value }) {
            val (artist, line) = told
            FetchWorker.ytDlp = { _, args, _ ->
                val dir = File(args[args.indexOf("--load-info-json") + 1]).parentFile
                File(dir, "artist").writeText(line)
                File(dir, "media.mp3").writeText("abc")
            }
            val request = FetchRequest(ShareAction.SAVE, mp3, "https://soundcloud.com/a/b$n", FetchTarget("https://soundcloud.com/a/b$n", "Song", id = "$post $n"))
            TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
            assertEquals(artist, listed().single { it.item == "$post $n" }.artist)
        }
    }

    @Test fun `a video from Reddit keeps the share link and not the address of its file`() = runBlocking {
        saveVideo {}
        val shared = "https://www.reddit.com/r/videos/s/abc"
        val target = FetchTarget("https://v.redd.it/$post/DASHPlaylist.mpd", "Video")
        val request = FetchRequest(ShareAction.SAVE, Choice(MediaType.VIDEO, Quality.Best, Format.MP4), "$shared?utm_source=share", target)
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        assertEquals(listOf<Pair<String?, String?>>(shared to shared), links())
    }

    @Test fun `a file from before Ferry kept links gets them when it is used again`() = runBlocking {
        val old = File(SentFiles.dir(app).apply { mkdirs() }, "$post.jpg").apply { writeText("abc") }
        recent.add(Download(items[0].id, "Photo 1", "x.com", null, Options.PHOTO, ShareAction.SEND, System.currentTimeMillis(), old.name, "image/jpeg", 1))
        for (action in listOf(ShareAction.SEND, ShareAction.SAVE)) {
            val request = FetchRequest(action, Options.PHOTO, link, picks = listOf(items[0].id.hashCode()))
            TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build().doWork()
        }
        assertEquals(emptyList<String>(), server.asked.toList())
        assertEquals(List(2) { link to link }, links())
        assertEquals(listOf(null, null), listed().map { it.first })
    }

    // The same song under two Spotify ids

    private val bestOf = "https://open.spotify.com/playlist/${post.replace("-", "")}"

    /**
     * Saves or sends the songs with these numbers from a playlist: 1 and 11 are one song in two editions of its album, as are 2 and 12;
     * 21 is song 1 on another album.
     */
    private fun fetchEditions(vararg picked: Int, action: ShareAction = ShareAction.SAVE, choice: Choice = mp3): CoroutineWorker {
        val listed = picked.map(::song)
        ReadLinks.of(app).put(bestOf, listed)
        FetchWorker.item = { _, url, site ->
            matched += url
            val id = url.substringAfterLast('/').toInt()
            val n = id % 10
            song(id).copy(
                url = "https://music.youtube.com/watch?v=$n", listed = false,
                info = MediaInfo("Video $n", null, site, true, setOf(720), "opus", null),
                spotify = SpotifyTrack("Song $n", listOf("Band"), if (id > 20) "Best of" else "Album", if (id > 10) "1974" else "1973", 200, null, number = n),
            )
        }
        FetchWorker.ytDlp = { _, args, _ ->
            downloads++
            File(File(args[args.indexOf("--load-info-json") + 1]).parentFile, "media.mp3").writeText("abc")
        }
        val request = FetchRequest(action, choice, bestOf, picks = listed.map { it.id.hashCode() })
        return TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).build()
    }
    private var downloads = 0
    private fun ids(vararg numbers: Int) = numbers.map { "spotify $post $it" }

    @Test fun `the other edition of a saved song is not downloaded, and not even matched the next time`() = runBlocking {
        fetchEditions(1).doWork()
        assertEquals(Result.success(), fetchEditions(11, 12).doWork())
        assertEquals(2, downloads)
        assertEquals(listOf("Song 1.mp3", "Song 2.mp3"), media.names.values.map { it.substringAfter(" - ") })
        assertEquals(listOf(ids(1, 11), ids(12)), listed().map { it.ids })
        matched.clear()
        assertEquals(Result.success(), fetchEditions(11, 12).doWork())
        assertEquals(emptyList<String>(), matched)
        assertEquals(2, downloads)
    }

    @Test fun `a song on another album or in another format is downloaded`() = runBlocking {
        fetchEditions(1).doWork()
        fetchEditions(21).doWork()
        assertEquals(2, downloads)
        fetchEditions(11, choice = mp3.copy(format = Format.ORIGINAL)).doWork()
        assertEquals(3, downloads)
        assertEquals(3, listed().size)
    }

    @Test fun `both editions in one save give one file, in its place in the list`() = runBlocking {
        assertEquals(Result.success(), fetchEditions(1, 2, 11).doWork())
        assertEquals(2, downloads)
        assertEquals(2, media.names.size)
        assertEquals(listOf(ids(1, 11), ids(2)), listed().map { it.ids })
        assertEquals(listOf(0, 1), listed().map { it.place })
        assertEquals(listOf("Saved · 2 photos · 6 B"), told()) // the stand-in for the gallery calls everything a photo
        assertEquals(Result.success(), fetchEditions(1, 2, 11).doWork()) // now known by both ids
        assertEquals(listOf(ids(1, 11), ids(2)), listed().map { it.ids })
        assertEquals(2, media.names.size)
    }

    @Test fun `both editions in one send give one file and no failure`() = runBlocking {
        val worker = fetchEditions(1, 2, 11, action = ShareAction.SEND)
        val result = worker.doWork()
        assertEquals(0, result.outputData.getInt(FetchWorker.FAILED, -1))
        assertEquals(emptyList<String>(), result.outputData.getStringArray(FetchWorker.MISSING)!!.toList())
        assertEquals(2, downloads)
        assertEquals(listOf(ids(1, 11), ids(2)), recent.handedOver(worker.id.hashCode()).map { it.ids })
    }

    @Test fun `a sent song saved from its other edition is in the library once, whichever id is saved next`() = runBlocking {
        fetchEditions(1, action = ShareAction.SEND).doWork()
        fetchEditions(11).doWork()
        fetchEditions(1).doWork()
        fetchEditions(11).doWork()
        assertEquals(1, downloads)
        assertEquals(1, media.names.size)
        assertEquals(setOf(ShareAction.SAVE to ids(1, 11), ShareAction.SEND to ids(1, 11)), listed().map { it.action to it.ids }.toSet())
    }

    // Posts read with the account

    private val privatePost = "https://www.instagram.com/p/${post.take(8)}/"
    /** Two videos and a photo, as the page tells them. The photo's address depends on when the page was opened. */
    private fun privateItems(photo: String) = listOf(1, 2).map {
        MediaItem(privatePost, MediaInfo("Clip $it", null, "instagram.com", true, setOf(720), null, null), id = "$post $it", index = it, account = true)
    } + Listing.photo("$post 3", "${server.address}/$photo", null, "Clip 3", "instagram.com", "Post").copy(index = 3, account = true)
    private val best = Choice(MediaType.VIDEO, Quality.Best, Format.MP4)

    private fun keepPrivate(address: String) = Readings.of(app).put(
        privatePost, listOf(1, 2).joinToString("\n") { """{"_type": "video", "playlist_index": $it, "formats": [{"url": "https://$address/$it"}]}""" },
    )

    /** How often the post was read without and with the account, and what yt-dlp got: a video's address, or the post's to read it again. */
    private var reads = 0
    private var pages = 0
    private val calls = CopyOnWriteArrayList<String>()
    /** What yt-dlp says about the address of a video, or nothing. */
    private var refuses: (String) -> String? = { if ("old" in it) "ERROR: unable to download video data: HTTP Error 403: Forbidden" else null }
    private var page: () -> List<MediaItem> = { keepPrivate("new"); privateItems("new") }

    private fun privateJob(request: FetchRequest, attempt: Int = 0): CoroutineWorker {
        FetchWorker.resolve = { _, _ -> reads++; throw LoginNeeded() }
        FetchWorker.withAccount = { _, link -> assertEquals(privatePost, link.url); pages++; page() }
        FetchWorker.ytDlp = { _, args, _ ->
            val info = File(args[args.indexOf("--load-info-json") + 1])
            val json = ObjectMapper().readTree(info)
            val address = json.at("/formats/0/url").asText().ifEmpty { json["url"].asText() }
            calls += address
            refuses(address)?.let { throw ShareFailure(EngineError.from(it).messageRes, Exception(it)) }
            File(info.parentFile, "media.mp4").writeText("abc")
        }
        return TestListenableWorkerBuilder<FetchWorker>(app).setInputData(request.toData()).setRunAttemptCount(attempt).build()
    }

    private fun all(page: Boolean, action: ShareAction = ShareAction.SAVE) =
        FetchRequest(action, best, privatePost, picks = privateItems("").map { it.id.hashCode() }, page = page)
    private fun one(page: Boolean) = FetchRequest(ShareAction.SAVE, best, privatePost, FetchTarget.of(privateItems("")[0]), page = page)
    private fun sheetless(page: Boolean, action: ShareAction = ShareAction.SAVE) = FetchRequest(action, best, privatePost, page = page)

    private fun failure(reason: Int, loginNeeded: Boolean) = Result.failure(workDataOf(FetchWorker.ERROR to reason, FetchWorker.LOGIN_NEEDED to loginNeeded))

    @Test fun `after the sheet used the page, all items come from what it read`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("new"))
        keepPrivate("new")
        assertEquals(Result.success(), privateJob(all(page = false)).doWork())
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), listed().map { it.title })
        assertEquals(listOf("https://new/1", "https://new/2"), calls.toList())
        assertEquals(listOf(SignedInPage.agent(app)), server.agents.toList())
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `expired addresses cost one page for all items`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("old"))
        keepPrivate("old")
        server.expired += "old"
        assertEquals(Result.success(), privateJob(all(page = true)).doWork())
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), listed().map { it.title })
        assertEquals(listOf("https://old/1", "https://new/1", "https://new/2"), calls.toList())
        assertEquals(0 to 1, reads to pages)
    }

    @Test fun `read days ago, the job opens the page once`() = runBlocking {
        assertEquals(Result.success(), privateJob(one(page = true)).doWork())
        assertEquals(listOf("https://new/1"), calls.toList())
        assertEquals(0 to 1, reads to pages)
    }

    @Test fun `without a page left, or in a job that runs again, the link has to be shared again`() = runBlocking {
        assertEquals(failure(R.string.share_again, false), privateJob(one(page = false)).doWork())
        assertEquals(failure(R.string.share_again, false), privateJob(one(page = true), attempt = 1).doWork())
        assertEquals(emptyList<String>(), calls.toList())
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `a failure that new addresses cannot mend opens no page`() = runBlocking {
        keepPrivate("new")
        refuses = { "ERROR: unable to download video data: Network is unreachable" }
        assertEquals(failure(R.string.no_network, false), privateJob(one(page = true)).doWork())
        refuses = { "ERROR: unable to write data: No space left on device" }
        assertEquals(failure(R.string.fetch_failed, false), privateJob(one(page = true)).doWork())
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `files that Ferry still has need no page`() = runBlocking {
        keepPrivate("new")
        privateJob(one(page = false)).doWork()
        Readings.of(app).put(privatePost, """{"_type": "video", "playlist_index": 1, "formats": [{"url": "https://old/1"}]}""")
        assertEquals(Result.success(), privateJob(one(page = true)).doWork())
        assertEquals(listOf("https://new/1"), calls.toList())
        assertEquals(0, pages)
    }

    @Test fun `with the warning on, a job without a sheet uses no account, and its notification asks`() = runBlocking {
        for ((action, entry) in listOf(ShareAction.SAVE to "ShareSave", ShareAction.SEND to "ShareSend")) {
            assertEquals(failure(R.string.needs_sign_in, true), privateJob(sheetless(page = false, action)).doWork())
            val told = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
            assertEquals("Ferry can't read this post without signing in", told.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString())
            val tap = shadowOf(told.contentIntent).savedIntent
            assertEquals("dev.gaens.ferry.$entry", tap.component!!.className)
            assertEquals(privatePost, tap.getStringExtra(Intent.EXTRA_TEXT))
            assertTrue(tap.getBooleanExtra("ask", false))
            app.getSystemService(NotificationManager::class.java).cancelAll()
        }
        assertEquals(2 to 0, reads to pages)
        assertEquals(emptyList<String>(), calls.toList())
    }

    @Test fun `a post known to need the account is not tried without it`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("").take(1))
        assertEquals(failure(R.string.needs_sign_in, true), privateJob(sheetless(page = false)).doWork())
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `with the warning off, a job without a sheet tries without the account and then opens one page`() = runBlocking {
        page = { keepPrivate("new"); privateItems("new").take(1) }
        assertEquals(Result.success(), privateJob(sheetless(page = true)).doWork())
        assertEquals(listOf("Clip 1"), listed().map { it.title })
        assertEquals(1 to 1, reads to pages)
    }

    @Test fun `a job without picks takes the part of a story that was shared`() = runBlocking {
        val story = "https://www.instagram.com/stories/someone/4000000000000000002/"
        val parts = (1..3).map { Listing.photo("Instagram ${InstagramPage.idOf("400000000000000000$it")}", "${server.address}/$it", null, "Part $it", "instagram.com", "Story").copy(index = it, account = true) }
        val job = privateJob(FetchRequest(ShareAction.SAVE, best, "$story?x=a", page = true))
        FetchWorker.withAccount = { _, link -> assertEquals(story, link.url); pages++; parts }
        assertEquals(Result.success(), job.doWork())
        assertEquals(listOf("Part 2"), recent.all.first().map { it.title })
        assertEquals(1, pages)
    }

    @Test fun `a job that runs again goes on with what its page told`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("").take(1))
        keepPrivate("new")
        assertEquals(Result.success(), privateJob(sheetless(page = true), attempt = 1).doWork())
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `trouble ends the job after one page and says so`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("old"))
        server.expired += "old"
        page = { throw LoginNeeded(R.string.site_wants_you) }
        assertEquals(failure(R.string.site_wants_you, true), privateJob(all(page = true)).doWork())
        assertEquals(1, pages)
        assertEquals(emptyList<String>(), calls.toList())
    }

    @Test fun `a public post that needs a login by now asks too`() = runBlocking {
        refuses = { "ERROR: [Instagram] login required" }
        val request = one(page = false).let { it.copy(target = it.target!!.copy(account = false)) }
        assertEquals(failure(R.string.needs_sign_in, true), privateJob(request).doWork())
        assertEquals(listOf(privatePost), calls.toList())
        assertEquals(0, pages)
    }

    @Test fun `trouble on X is told with X's name, and a tap shares the post again`() = runBlocking {
        val link = "https://x.com/NASA/status/1"
        FetchWorker.resolve = { _, _ -> throw LoginNeeded() }
        FetchWorker.withAccount = { _, _ -> throw LoginNeeded(R.string.site_wants_you) }
        TestListenableWorkerBuilder<FetchWorker>(app).setInputData(FetchRequest(ShareAction.SAVE, best, link, page = true).toData()).setRunAttemptCount(0).build().doWork()
        val told = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.single()
        assertEquals("X wants your attention", told.extras.getCharSequence(NotificationCompat.EXTRA_TEXT).toString())
        assertEquals(link, shadowOf(told.contentIntent).savedIntent.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test fun `another try of a post read with the account opens its page once for all of them`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("old"))
        keepPrivate("old")
        server.expired += "old"
        privateJob(all(page = false)).doWork()
        assertEquals(listOf(Reason.ADDRESS_EXPIRED), failures().map { it.failed!!.reason }.distinct())
        assertEquals(3 to 0, failures().size to pages)
        val other = failures().map { it.copy(failed = Failed(Reason.FAILED)) }
        assertTrue("its items were read with it", Fetches.needsAccount(app, other))
        assertFalse(Fetches.needsAccount(app, other.map { it.copy(shared = link) }))
        val unread = other.map { it.copy(shared = "https://www.instagram.com/p/unread/") }
        assertFalse(Fetches.needsAccount(app, unread))
        assertTrue("its page did not load", Fetches.needsAccount(app, unread.map { it.copy(failed = Failed(Reason.PAGE_TOO_SLOW)) }))
        retried(failures(), page = true)
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), listed().map { it.title })
        assertEquals(0 to 1, reads to pages)
    }

    @Test fun `without a yes another try uses no account`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("old"))
        keepPrivate("old")
        server.expired += "old"
        privateJob(all(page = false)).doWork()
        retried(failures())
        assertEquals(3 to 0, failures().size to pages)
    }

    @Test fun `files of a post read with the account are asked about and cost one page`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("new"))
        keepPrivate("new")
        privateJob(all(page = false, ShareAction.SEND)).doWork()
        assertEquals(3, listed().size)
        lose(listed())
        ReadLinks.of(app).put(privatePost, privateItems("old"))
        keepPrivate("old")
        server.expired += "old"
        assertTrue(Fetches.needsAccount(app, gone()))
        assertFalse(Fetches.needsAccount(app, gone().map { it.copy(shared = "https://www.instagram.com/p/unread/") }))
        again(gone(), page = true)
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), titles())
        assertEquals(0 to 1, reads to pages)
    }

    @Test fun `without a yes the account is not used for them, and they say what is missing`() = runBlocking {
        ReadLinks.of(app).put(privatePost, privateItems("new"))
        keepPrivate("new")
        privateJob(all(page = false, ShareAction.SEND)).doWork()
        lose(listed())
        ReadLinks.of(app).put(privatePost, emptyList()) // Ferry forgot that it needs the account
        again(gone())
        assertEquals(1 to 0, reads to pages)
        assertEquals(List(3) { Reason.NEEDS_SIGN_IN }, failures().map { it.failed!!.reason })
    }

    // The same after Ferry forgot what it read, which it does after as many days as it deletes the files

    private fun signIn() = CookieManager.getInstance().setCookie("https://www.instagram.com/", "sessionid=1")

    /** The missing files of a post that was read with the account, or [public] without it, and that has not been read lately. */
    private suspend fun forgotten(public: Boolean = false): List<Download> {
        ReadLinks.of(app).put(privatePost, privateItems("new").map { it.copy(account = !public) })
        keepPrivate("new")
        privateJob(all(page = false, ShareAction.SEND)).doWork()
        lose(listed())
        ReadLinks.of(app).deleteOlderThan(Long.MAX_VALUE)
        calls.clear()
        return gone()
    }

    @Test fun `files of a post not read lately are asked about while signed in, and cost one page`() = runBlocking {
        signIn()
        val files = forgotten()
        assertEquals(3, files.size)
        assertTrue(Fetches.needsAccount(app, files))
        again(files, page = true)
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), titles())
        assertEquals("first without the account", 1 to 1, reads to pages)
    }

    @Test fun `signed out they are tried without a question and without the account`() = runBlocking {
        val files = forgotten()
        assertFalse(Fetches.needsAccount(app, files))
        again(files)
        assertEquals(1 to 0, reads to pages)
        assertEquals(List(3) { Reason.NEEDS_SIGN_IN }, failures().map { it.failed!!.reason })
    }

    /** The sheet with the question, for the files of [forgotten]. */
    private fun question() = ShareViewModel(SiteDefaults.of(app), links = ReadLinks.of(app), accounts = accounts) { throw AssertionError("only the job reads") }
        .apply { start(SharedLink.parse(privatePost)!!, ShareAction.SEND, retry = true) }

    private fun await(condition: () -> Boolean) {
        val end = System.nanoTime() + 5_000_000_000
        while (!condition() && System.nanoTime() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(5) }
        assertTrue(condition())
    }

    @Test fun `with the question turned off they come without one`() = runBlocking {
        signIn()
        accounts.setAsks(Site.INSTAGRAM, false)
        val files = forgotten()
        assertTrue("only the sheet knows whether it may use the account", Fetches.needsAccount(app, files))
        val sheet = question()
        await { sheet.end.value == ShareEnd.Retry }
        again(files, page = true)
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), titles())
        assertEquals(1, pages)
    }

    @Test fun `cancel leaves them as they were and requests nothing`() = runBlocking {
        signIn()
        val files = forgotten()
        assertTrue(Fetches.needsAccount(app, files))
        val sheet = question()
        await { sheet.state.value == SheetState.Login(Ask.TRY, Site.INSTAGRAM) }
        assertNull(sheet.close())
        assertNull(sheet.end.value)
        assertEquals(files, gone())
        assertEquals(emptyList<RunningShare>(), Running.shares.value)
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `a paused account opens no page for them, not even with a yes`() = runBlocking {
        signIn()
        accounts.pause(Site.INSTAGRAM)
        val files = forgotten()
        assertTrue("the sheet says why", Fetches.needsAccount(app, files))
        FetchWorker.withAccount = { context, link -> Resolver.withAccount(context, link) { _, _ -> pages++; throw IOException() } }
        again(files, page = true)
        assertEquals(1 to 0, reads to pages)
        assertEquals(3, failures().size)
    }

    @Test fun `a post whose reading is still there and needed no account is not asked about`() = runBlocking {
        signIn()
        val files = forgotten(public = true)
        ReadLinks.of(app).put(privatePost, privateItems("new").map { it.copy(account = false) })
        assertFalse(Fetches.needsAccount(app, files))
    }

    @Test fun `a public post opens no page with the account, also after a yes`() = runBlocking {
        signIn()
        val files = forgotten(public = true)
        assertTrue(Fetches.needsAccount(app, files))
        FetchWorker.resolve = { _, _ -> reads++; privateItems("new").map { it.copy(account = false) } }
        again(files, page = true)
        assertEquals(listOf("Clip 1", "Clip 2", "Clip 3"), titles())
        assertEquals(1 to 0, reads to pages)
    }

    @Test fun `only missing files are asked about for that reason, and only on a site with an account`() = runBlocking {
        signIn()
        val files = forgotten()
        val failed = files.map { it.copy(failed = Failed(Reason.FAILED)) }
        assertFalse(Fetches.needsAccount(app, failed))
        assertTrue(Fetches.needsAccount(app, failed.take(1) + files.drop(1)))
        assertFalse(Fetches.needsAccount(app, files.map { it.copy(shared = "https://www.youtube.com/watch?v=1") }))
        assertFalse("signed in elsewhere", Fetches.needsAccount(app, files.map { it.copy(shared = "https://x.com/a/status/1") }))
    }

    // What the app sees of a job, and cancelling single items

    private fun states(id: UUID): List<ItemState>? = Running.find(id)?.items?.map { it.state }

    /** Runs [step] once, while the picture [name] is on the way. */
    private fun during(name: String, step: () -> Unit) {
        var done = false
        server.before = { if (it == name && !done) { done = true; step() } }
    }

    /** What the app saw while the picture [name] was on the way. */
    private fun seen(name: String, id: UUID): () -> RunningShare? {
        var seen: RunningShare? = null
        during(name) { seen = Running.find(id) }
        return { seen }
    }

    @Test fun `a save and a send tell their items and how far they are, until the end`() = runBlocking {
        for (action in ShareAction.entries.reversed()) {
            val id = UUID.randomUUID()
            val seen = seen("2", id)
            worker(action, id).doWork()
            val share = seen()!!
            assertEquals(listOf(DONE, FETCHING, WAITING), share.items.map { it.state })
            assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), share.items.map { it.title })
            assertEquals(items.map { it.id }, share.items.map { it.id })
            assertEquals(listOf("Post", 2, 3, action), listOf(share.title, share.number, share.left.size, share.action))
            assertNull(Running.find(id))
            ReadLinks.of(app).put(link, items)
            recent.remove(listed())
        }
    }

    @Test fun `a share is there as soon as it is started, with its site while the link is read, and can be cancelled then`() = runBlocking {
        val id = UUID.randomUUID()
        val reading = CompletableDeferred<RunningShare?>()
        FetchWorker.resolve = { _, _ -> reading.complete(Running.find(id)); awaitCancellation() }
        Fetches.start(app, id, FetchRequest(ShareAction.SAVE, Options.PHOTO, "https://x.com/someone/status/new$post"))
        val share = withTimeout(5_000) { reading.await() }!!
        assertEquals(listOf("x.com", 0, null), listOf(share.title, share.items.size, share.percent))
        Fetches.cancel(app, id)
        assertNull(Running.find(id))
    }

    @Test fun `a job cancelled before its items are known runs into no error until it is stopped`() = runBlocking {
        val id = UUID.randomUUID()
        val worker = worker(ShareAction.SAVE, id)
        ReadLinks.of(app).put(link, emptyList())
        FetchWorker.resolve = { _, _ -> Running.end(id); items }
        during("1") { assertNull(Running.find(id)) }
        assertEquals(Result.success(), worker.doWork())
    }

    @Test fun `cancelling a waiting item moves the bar at once`() = runBlocking {
        val id = UUID.randomUUID()
        var before: Int? = null
        var after: Int? = null
        during("2") {
            fun until(percent: Int) = generateSequence { Thread.sleep(20); Running.find(id)?.percent }.take(150).firstOrNull { it == percent }
            before = until(33)
            Running.cancel(id, items[2].id)
            after = until(50)
        }
        worker(ShareAction.SAVE, id).doWork()
        assertEquals(33 to 50, before to after)
    }

    @Test fun `a failed item says so while the others go on`() = runBlocking {
        val id = UUID.randomUUID()
        var seen: List<ItemState>? = null
        server.before = { if (it == "2") throw IOException("gone"); if (it == "3") seen = states(id) }
        worker(ShareAction.SAVE, id).doWork()
        assertEquals(listOf(DONE, FAILED, FETCHING), seen)
    }

    @Test fun `a job that runs again tells its items anew`() = runBlocking {
        val id = UUID.randomUUID()
        cancelDuring("2", worker(ShareAction.SAVE, id))
        assertNull(Running.find(id))
        val seen = seen("3", id)
        worker(ShareAction.SAVE, id).doWork()
        assertEquals(listOf(DONE, DONE, FETCHING), seen()!!.items.map { it.state })
    }

    @Test fun `nothing is left in the app after a cancel or a crash`() = runBlocking {
        val id = UUID.randomUUID()
        cancelDuring("2", worker(ShareAction.SEND, id))
        assertNull(Running.find(id))
        FetchWorker.resolve = { _, _ -> throw IllegalStateException("crash") }
        val request = FetchRequest(ShareAction.SAVE, Options.PHOTO, "https://x.com/someone/status/new$post")
        TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).build().doWork()
        assertNull(Running.find(id))
    }

    @Test fun `a cancelled item that waits is left out and not counted, nor told as failed`() = runBlocking {
        val id = UUID.randomUUID()
        var seen: RunningShare? = null
        server.before = {
            if (it == "1") Running.cancel(id, items[1].id)
            if (it == "3") seen = Running.find(id)
        }
        assertEquals(Result.success(), worker(ShareAction.SAVE, id).doWork())
        assertEquals(listOf("1", "3"), server.asked.toList())
        assertEquals(2 to 2, seen!!.run { number to left.size })
        assertEquals(listOf("Photo 1", "Photo 3"), listed().map { it.title })
        assertEquals(listOf("Saved · 2 photos · 6 B"), told())
    }

    /** Starts to save the first [count] songs. Song 2 leaves half a file and then hangs. */
    private fun hangingSongs(id: UUID, count: Int = 3, hangs: CompletableDeferred<Unit>): CoroutineWorker {
        fetchSongs()
        val works = FetchWorker.ytDlp
        FetchWorker.ytDlp = { context, args, onLine ->
            val info = File(args[args.indexOf("--load-info-json") + 1])
            onLine("[download] Destination: x")
            if (ObjectMapper().readTree(info)["title"].asText() == "Song 2") {
                onLine("[download]  90.0% of 1MiB")
                File(info.parentFile, "media.mp3.part").writeText("a")
                hangs.complete(Unit)
                awaitCancellation()
            }
            works(context, args, onLine)
        }
        val request = FetchRequest(ShareAction.SAVE, mp3, album, picks = songs.take(count).map { it.id.hashCode() })
        return TestListenableWorkerBuilder<FetchWorker>(app).setId(id).setInputData(request.toData()).build()
    }

    @Test fun `an item that is being fetched stops, the next one starts, and nothing half done is left`() = runBlocking {
        val id = UUID.randomUUID()
        val hangs = CompletableDeferred<Unit>()
        val worker = hangingSongs(id, hangs = hangs)
        var folders = emptyList<String>()
        val works = FetchWorker.ytDlp
        FetchWorker.ytDlp = { context, args, onLine -> folders = cached(id).list()!!.toList(); works(context, args, onLine) }
        val job = launch(Dispatchers.Default) { worker.doWork() }
        hangs.await()
        Running.cancel(id, songs[1].id)
        withTimeout(5_000) { job.join() }
        assertEquals(listOf("Song 1", "Song 3"), listed().map { it.title })
        assertEquals(listOf("2"), folders)
        assertEquals(listOf("Saved · 2 photos · 6 B"), told()) // the stand-in for the gallery calls everything a photo
        assertFalse(cached(id).exists())
    }

    @Test fun `the bar never goes back when an item is cancelled that was nearly there`() = runBlocking {
        val id = UUID.randomUUID()
        val hangs = CompletableDeferred<Unit>()
        val worker = hangingSongs(id, 6, hangs)
        val bar = CopyOnWriteArrayList<Int?>()
        val watch = launch(Dispatchers.Unconfined) { Running.shares.collect { shares -> shares.find { it.id == id }?.takeIf { it.items.isNotEmpty() }?.let { bar += it.percent } } }
        val job = launch(Dispatchers.Default) { worker.doWork() }
        hangs.await()
        withTimeout(5_000) { Running.shares.first { shares -> shares.find { it.id == id }?.percent == 31 } } // 1.9 of 6
        assertEquals(90, Running.find(id)!!.items[1].percent)
        Running.cancel(id, songs[1].id)
        withTimeout(5_000) { job.join() }
        watch.cancel()
        assertEquals(bar.filterNotNull().sorted(), bar.filterNotNull())
    }

    @Test fun `a send without one item hands over the others and tells of no failure, also when it was the last`() = runBlocking {
        for ((hangs, cancelled) in listOf("1" to 1, "3" to 2)) {
            recent.remove(listed())
            val worker = worker(ShareAction.SEND)
            during(hangs) { Running.cancel(worker.id, items[cancelled].id) }
            val result = worker.doWork()
            assertEquals(Result.success().javaClass, result.javaClass)
            assertEquals(0, result.outputData.getInt(FetchWorker.FAILED, -1))
            assertEquals(items.map { it.id } - items[cancelled].id, recent.handedOver(worker.id.hashCode()).map { it.item })
        }
    }

    /** Starts a real job, runs [step] while its picture 2 is on the way, and waits for the end. */
    private suspend fun runs(action: ShareAction, step: (UUID) -> Unit): WorkInfo.State {
        val id = UUID.randomUUID()
        during("2") { step(id) }
        Fetches.start(app, id, FetchRequest(action, Options.PHOTO, link, picks = items.map { it.id.hashCode() }))
        return withTimeout(10_000) {
            Running.shares.first { shares -> shares.none { it.id == id } }
            WorkManager.getInstance(app).getWorkInfoByIdFlow(id).first { it!!.state.isFinished }!!.state
        }
    }

    @Test fun `with the last item cancelled a save ends as after a cancel`() = runBlocking {
        assertEquals(WorkInfo.State.CANCELLED, runs(ShareAction.SAVE) { id -> Running.cancel(id, items[2].id); Running.cancel(id, items[1].id) })
        assertEquals(listOf("Photo 1"), listed().map { it.title })
        assertEquals(listOf("Stopped · 1 of 3 saved"), told())
    }

    @Test fun `with all items cancelled a send ends without a word`() = runBlocking {
        assertEquals(WorkInfo.State.CANCELLED, runs(ShareAction.SEND) { id -> Fetches.cancel(app, id) })
        val id = UUID.randomUUID()
        during("1") { items.reversed().forEach { Running.cancel(id, it.id) } }
        Fetches.start(app, id, FetchRequest(ShareAction.SEND, Options.PHOTO, link, picks = items.map { it.id.hashCode() }))
        withTimeout(10_000) { Running.shares.first { shares -> shares.none { it.id == id } } }
        assertEquals(emptyList<Download>(), listed())
        assertEquals(emptyList<String>(), told())
    }

    private val notes = File(app.noBackupFilesDir, "cancelled")

    @Test fun `a job that Android stops and runs again leaves out what the user cancelled`() = runBlocking {
        val id = UUID.randomUUID()
        val worker = worker(ShareAction.SAVE, id)
        val reached = CompletableDeferred<Unit>()
        val stopped = CountDownLatch(1)
        during("1") {
            Running.cancel(id, items[1].id)
            reached.complete(Unit)
            stopped.await()
        }
        val job = launch(Dispatchers.Default) { worker.doWork() }
        reached.await()
        withTimeout(5_000) { while (!File(notes, "$id").exists()) delay(10) }
        worker.stop(WorkInfo.STOP_REASON_TIMEOUT)
        job.cancel()
        stopped.countDown()
        job.join()
        server.asked.clear()
        assertEquals(Result.success(), worker(ShareAction.SAVE, id).doWork())
        assertEquals(listOf("1", "3"), server.asked.toList())
        assertEquals(listOf("Photo 1", "Photo 3"), listed().map { it.title })
        assertFalse(File(notes, "$id").exists())
    }

    @Test fun `an item cancelled in the moment it is finished stays whole and counts`() = runBlocking {
        val id = UUID.randomUUID()
        media.before = { if (media.names.size == 1) Running.cancel(id, items[1].id) }
        val seen = seen("3", id)
        assertEquals(Result.success(), worker(ShareAction.SAVE, id).doWork())
        assertEquals(listOf(DONE, DONE, FETCHING), seen()!!.items.map { it.state })
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), listed().map { it.title })
        assertEquals(listOf("Saved · 3 photos · 9 B"), told())
        assertFalse(File(notes, "$id").exists())
        Running.cancel(id, items[0].id) // and nothing happens after the end
    }

    @Test fun `the last item cancelled too late ends the save as usual`() = runBlocking {
        val id = UUID.randomUUID()
        media.before = { if (media.names.size == 2) Running.cancel(id, items[2].id) }
        assertEquals(Result.success(), withTimeout(5_000) { worker(ShareAction.SAVE, id).doWork() })
        assertEquals(listOf("Saved · 3 photos · 9 B"), told())
    }
}
