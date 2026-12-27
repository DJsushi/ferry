package dev.gaens.ferry.share

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Looper
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.Data
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.Worker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(AndroidJUnit4::class)
class ShareActivityTest {
    private fun share(text: String, alias: String = "ShareSave"): Intent =
        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
            .setComponent(ComponentName(ApplicationProvider.getApplicationContext(), "dev.gaens.ferry.$alias"))

    private fun assertClosesWith(text: String, message: String) {
        ActivityScenario.launch<ShareActivity>(share(text)).use { scenario ->
            assertEquals(message, ShadowToast.getTextOfLatestToast())
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
        }
    }

    @Test fun `text without a link closes with no link found`() =
        assertClosesWith("just some words", "No link found")

    @Test fun `spotify podcasts close with their own message`() {
        for (type in listOf("show", "episode")) assertClosesWith("https://open.spotify.com/$type/4rOoJ6Egrf8K2IrywzwOMk?si=x", "Podcasts aren't supported")
    }

    @Test fun `another site closes with not supported, also with a default for it, and nothing is read`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        val stored = Choice(MediaType.VIDEO, Quality.Best, Format.MP4)
        runBlocking { for (action in ShareAction.entries) SiteDefaults.of(app).set(SiteDefault("vimeo.com", action, stored)) }
        for (alias in listOf("ShareSave", "ShareSend")) {
            ShadowToast.reset()
            ActivityScenario.launch<ShareActivity>(share("https://vimeo.com/76979871", alias)).use { scenario ->
                assertEquals("This link isn't supported", ShadowToast.getTextOfLatestToast())
                assertEquals(Lifecycle.State.DESTROYED, scenario.state)
            }
        }
        // Only the sheet's model reads links, and it never came to be.
        assertTrue(WorkManager.getInstance(app).getWorkInfos(WorkQuery.fromStates(WorkInfo.State.entries)).get().isEmpty())
    }

    @Test fun `a save default starts the job with the stored choice and closes, no sheet`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // Every job only records its input.
        val inputs = mutableListOf<Data>()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(
            object : WorkerFactory() {
                override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters) =
                    object : Worker(appContext, workerParameters) {
                        override fun doWork() = Result.success().also { inputs += workerParameters.inputData }
                    }
            },
        ).build())
        val stored = Choice(MediaType.VIDEO, Quality.Height(720), Format.MP4)
        runBlocking { SiteDefaults.of(app).set(SiteDefault("reddit.com", ShareAction.SAVE, stored)) }

        val url = "https://www.reddit.com/r/x/comments/1/"
        ActivityScenario.launch<ShareActivity>(share(url)).use { scenario ->
            // Robolectric leaves a finished activity undestroyed, so ask the activity itself.
            fun finishing(): Boolean { var f = false; scenario.onActivity { f = it.isFinishing }; return f }
            val end = System.nanoTime() + 5_000_000_000
            while (!finishing() && System.nanoTime() < end) {
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10) // the defaults are read on DataStore's own thread
            }
            assertTrue(finishing())
        }
        assertEquals(listOf(FetchRequest(ShareAction.SAVE, stored, url)), inputs.map(FetchRequest::from))
    }
}
