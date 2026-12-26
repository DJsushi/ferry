package dev.gaens.ferry.fetch

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.share.ShareAction
import java.io.File
import java.net.ServerSocket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric

/** Whole jobs with photos, which need no engine: the link was read before, and the pictures come from a small server. */
@RunWith(AndroidJUnit4::class)
class FetchWorkerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val post = UUID.randomUUID().toString() // the store of the list outlives a test
    private val link = "https://x.com/someone/status/$post"
    private val server = Pictures()
    private val media by lazy { Robolectric.setupContentProvider(Media::class.java, MediaStore.AUTHORITY) }
    private val recent = RecentDownloads.of(app)

    /** Android's shared media, as far as Ferry uses it. */
    class Media : ContentProvider() {
        val names = linkedMapOf<Uri, String>()
        private fun file(uri: Uri) = File(context!!.cacheDir, "media-${uri.lastPathSegment}")
        override fun onCreate() = true
        override fun getType(uri: Uri) = "image/jpeg"
        override fun insert(uri: Uri, values: ContentValues?): Uri =
            Uri.withAppendedPath(uri, "${names.size + 1}").also { names[it] = values!!.getAsString(MediaStore.MediaColumns.DISPLAY_NAME) }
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

        init {
            thread(isDaemon = true) {
                while (true) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) {
                        runCatching {
                            client.use {
                                val lines = it.getInputStream().bufferedReader()
                                val name = lines.readLine().split(' ')[1].removePrefix("/")
                                while (lines.readLine().isNotEmpty()) Unit
                                asked += name
                                before(name)
                                it.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Type: image/jpeg\r\nContent-Length: 3\r\nConnection: close\r\n\r\nabc".toByteArray())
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

    private suspend fun listed(): List<Download> = recent.all.first().filter { it.item.startsWith(post) }

    @Before fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        media.names.clear()
        ReadLinks.of(app).put(link, items)
    }

    @After fun tearDown() = server.close()

    @Test fun `all items of a save are in the gallery and in the list, in the post's order`() = runBlocking {
        assertEquals(Result.success(), worker(ShareAction.SAVE).doWork())
        assertEquals(listOf("Photo 1.jpg", "Photo 2.jpg", "Photo 3.jpg"), media.names.values.toList())
        assertEquals(listOf("Photo 1", "Photo 2", "Photo 3"), listed().map { it.title })
        assertEquals(listOf(0, 1, 2), listed().map { it.place })
        assertEquals(1, listed().map { it.job }.toSet().size)
    }
}
