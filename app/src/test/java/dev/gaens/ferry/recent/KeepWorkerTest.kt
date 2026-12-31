package dev.gaens.ferry.recent

import android.app.Application
import android.os.Looper
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.fetch.FetchWorkerTest
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.share.ShareAction
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

/** Saving what was sent, into a stand-in for Android's shared media. */
@RunWith(AndroidJUnit4::class)
class KeepWorkerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val recent = RecentDownloads.of(app)
    private val media by lazy { Robolectric.setupContentProvider(FetchWorkerTest.Media::class.java, MediaStore.AUTHORITY) }

    /** The store of the list outlives a test. */
    private fun forget() = runBlocking { recent.remove(recent.all.first()) }

    @Before fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        media.names.clear()
        media.before = {}
        forget()
        ShadowToast.reset()
    }

    @After fun tearDown() = forget()

    /** Photos that were sent, last used first. */
    private fun sent(count: Int): List<Download> = runBlocking {
        val now = System.currentTimeMillis()
        SentFiles.dir(app).mkdirs()
        val files = List(count) {
            File(SentFiles.dir(app), "Photo $it.jpg").writeText("photo $it")
            Download("$it", "Photo $it", "x.com", null, Options.PHOTO, ShareAction.SEND, now - it, "Photo $it.jpg", "image/jpeg", 5, "Post", it)
        }
        files.also { recent.add(it, now) }
    }

    private fun worker(keys: List<String>, id: UUID = UUID.randomUUID()): KeepWorker {
        KeepWorker.list(app, id).run { parentFile!!.mkdirs(); writeText(keys.joinToString("\n")) }
        return TestListenableWorkerBuilder<KeepWorker>(app).setId(id).build()
    }

    private fun told(): String? {
        shadowOf(Looper.getMainLooper()).idle()
        return ShadowToast.getTextOfLatestToast()
    }

    private fun actions() = runBlocking { recent.all.first().map { it.action } }
    private val save = ShareAction.SAVE
    private val send = ShareAction.SEND

    @Test fun `the selected files go to the gallery under their names`() = runBlocking {
        val files = sent(3)
        val id = UUID.randomUUID()
        assertEquals(ListenableWorker.Result.success(), worker(files.take(2).map { it.key }, id).doWork())
        assertEquals(listOf("Photo 0.jpg", "Photo 1.jpg"), media.names.values.toList())
        assertEquals("photo 1", app.contentResolver.openInputStream(recent.all.first()[1].location!!.toUri())!!.reader().readText())
        assertEquals(listOf(save, save, send), actions())
        assertEquals(files.map { it.used }, recent.all.first().map { it.used })
        assertEquals(listOf("Photo 2.jpg"), SentFiles.dir(app).list()!!.toList())
        assertEquals("2 saved", told())
        assertFalse(KeepWorker.list(app, id).exists())
    }

    @Test fun `when the space ends the others stay sent ones`() = runBlocking {
        val files = sent(5)
        media.before = { if (media.names.size >= 2) throw IOException("no space left") }
        worker(files.map { it.key }).doWork()
        assertEquals(listOf(save, save, send, send, send), actions())
        assertEquals(3, SentFiles.dir(app).list()!!.size)
        assertEquals("2 saved · 3 couldn't be saved", told())
    }

    @Test fun `when nothing can be saved ferry says only that`() = runBlocking {
        val files = sent(1)
        media.before = { throw IOException("no space left") }
        worker(files.map { it.key }).doWork()
        assertEquals(listOf(send), actions())
        assertEquals("1 couldn't be saved", told())
    }

    @Test fun `a job that android stops goes on later with the rest`() = runBlocking {
        val files = sent(3)
        val id = UUID.randomUUID()
        val second = CompletableDeferred<Unit>()
        val stopped = CompletableDeferred<Unit>()
        media.before = { if (media.names.size == 1) { second.complete(Unit); runBlocking { stopped.await() } } }
        val job = launch(Dispatchers.Default) { worker(files.map { it.key }, id).doWork() }
        withTimeout(10_000) { second.await() }
        job.cancel()
        stopped.complete(Unit)
        job.join()
        assertEquals("a file that was begun is finished", listOf(save, save, send), actions())
        assertEquals(null, told())

        media.before = {}
        TestListenableWorkerBuilder<KeepWorker>(app).setId(id).build().doWork()
        assertEquals(listOf(save, save, save), actions())
        assertEquals("none twice", 3, media.names.size)
        assertEquals("3 saved", told())
    }

    @Test fun `the button starts a job, which needs no screen`() = runBlocking {
        val files = sent(2)
        KeepWorker.start(app, files)
        withTimeout(10_000) { WorkManager.getInstance(app).getWorkInfosForUniqueWorkFlow("keep").first { it.singleOrNull()?.state == WorkInfo.State.SUCCEEDED } }
        assertEquals(listOf(save, save), actions())
    }
}
