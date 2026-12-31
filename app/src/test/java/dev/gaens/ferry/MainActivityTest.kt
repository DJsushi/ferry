package dev.gaens.ferry

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import android.webkit.CookieManager
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.testing.WorkManagerTestInitHelper
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.delivery.SentFiles
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.recent.Download
import dev.gaens.ferry.recent.Failed
import dev.gaens.ferry.recent.KeepWorker
import dev.gaens.ferry.recent.Reason
import dev.gaens.ferry.recent.RecentDownloads
import dev.gaens.ferry.recent.RecentScreen
import dev.gaens.ferry.running.Running
import dev.gaens.ferry.running.RunningShare
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.ShareActivity
import dev.gaens.ferry.ui.theme.FerryTheme
import dev.gaens.ferry.view.ViewerActivity
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

/** What a tap on a notification shows, and what a visit to the settings leaves as it was. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w360dp-h800dp")
class MainActivityTest {
    @get:Rule val compose = createComposeRule()
    private val tester by lazy { StateRestorationTester(compose) }

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var downloads by mutableStateOf<List<Download>?>(null)
    private var grouped by mutableStateOf(true)
    private var asked by mutableStateOf<Int?>(null)
    private var running by mutableStateOf(emptyList<RunningShare>())

    /** The first [files] files of the share with this [job]. */
    private fun share(job: Int, files: Int) = List(files) {
        Download("$job-$it", "Photo $job-$it", "instagram.com", null, Options.PHOTO, ShareAction.SAVE, job * 100L - it, "content://$job/$it", "image/jpeg", job, "Post $job", it)
    }

    private fun show() = tester.setContent {
        FerryTheme {
            Tabs(
                recent = { RecentScreen(downloads, grouped, { grouped = it }, {}, {}, { _, _ -> }, asked = asked, onAsked = { asked = null }, running = running) },
                settings = { Text("the settings") }, asked = asked,
            )
        }
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()
    private fun back() = compose.onNodeWithContentDescription("Back")
    private fun assertPage(job: Int, files: Int) {
        back().assertExists()
        compose.onNodeWithText("Post $job").assertExists()
        for (i in 0 until files) compose.onNodeWithText("Photo $job-$i").assertExists()
        assertNull("counts once", asked)
    }
    private fun assertList() {
        back().assertDoesNotExist()
        compose.onNodeWithText("Groups").assertExists()
        assertNull("counts once", asked)
    }

    @Test fun `a closed ferry opens the page once it has read the list, and back leads there`() {
        asked = 1
        show()
        assertEquals(1, asked)
        downloads = share(2, 3) + share(1, 9)
        assertPage(1, 9)
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("Post 2").assertExists()
    }

    @Test fun `the page of a running save shows what is there so far`() {
        downloads = share(1, 4)
        show()
        asked = 1
        assertPage(1, 4)
        downloads = share(1, 5)
        assertPage(1, 5)
    }

    @Test fun `a share with a failed item opens its page, and one with nothing else the list`() {
        val failed = share(1, 2)[1].copy(location = null, failed = Failed(Reason.NO_ANSWER))
        downloads = share(1, 1) + failed
        show()
        asked = 1
        assertPage(1, 2)
        Espresso.pressBack()
        downloads = listOf(failed)
        asked = 1
        assertList()
        compose.onNodeWithText("Retry").assertExists()
    }

    @Test fun `a share with one file so far opens the list, which stays when there are more`() {
        downloads = share(1, 1)
        show()
        asked = 1
        assertList()
        downloads = share(1, 2)
        assertList()
    }

    @Test fun `the page opens from the settings and leads back to the list`() {
        downloads = share(1, 2)
        show()
        click("Settings")
        compose.onNodeWithText("the settings").assertExists()
        asked = 1
        assertPage(1, 2)
        compose.onNodeWithText("the settings").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
    }

    private val long = (40 downTo 1).flatMap { share(it, 2) }
    private fun list() = compose.onNode(hasScrollToIndexAction())
    private fun top(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top
    private fun visitSettings() {
        click("Settings")
        compose.onNodeWithText("the settings").assertExists()
        compose.onNodeWithText("Groups").assertDoesNotExist()
        click("Recent")
        compose.onNodeWithText("the settings").assertDoesNotExist()
    }

    @Test fun `the settings lead back to the same place in both lists`() {
        downloads = long
        show()
        for ((mode, row) in listOf("Groups" to "Post 20", "Files" to "Photo 30-0")) {
            click(mode)
            list().performScrollToIndex(20)
            list().performTouchInput { swipeUp(centerY, centerY - 45, 1000) }
            val place = top(row)
            visitSettings()
            assertEquals(place, top(row))
            click("Settings")
            tester.emulateSavedInstanceStateRestore()
            click("Recent")
            assertEquals("turned meanwhile", place, top(row))
        }
    }

    @Test fun `the settings lead back to the page of a share, and that to the same place in the list`() {
        downloads = long
        show()
        list().performScrollToIndex(20)
        val place = top("Post 20")
        click("Post 20")
        visitSettings()
        assertPage(20, 2)
        Espresso.pressBack()
        assertList()
        assertEquals(place, top("Post 20"))
    }

    @Test fun `a share that starts over a page after the settings does not take the list to its top`() {
        downloads = long
        show()
        list().performScrollToIndex(20)
        click("Post 20")
        visitSettings()
        running = listOf(RunningShare(UUID.randomUUID(), ShareAction.SAVE, "instagram.com", "Post 50"))
        assertPage(20, 2)
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("Post 20").assertIsDisplayed()
    }

    @Test fun `a notification in the settings opens its page over another one that was left open`() {
        downloads = share(2, 2) + share(1, 2)
        show()
        click("Post 2")
        click("Settings")
        asked = 1
        assertPage(1, 2)
        compose.onNodeWithText("Photo 2-0").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
    }

    @Test fun `a selection ends`() {
        downloads = share(2, 2) + share(1, 2)
        show()
        compose.onNodeWithText("Post 2").performTouchInput { longClick() }
        compose.onNodeWithText("1 selected · 2 files").assertExists()
        asked = 1
        assertPage(1, 2)
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("1 selected · 2 files").assertDoesNotExist()
    }

    @Test fun `it takes the place of another page, also over the list of files`() {
        downloads = share(2, 2) + share(1, 2)
        show()
        click("Post 2")
        asked = 1
        assertPage(1, 2)
        compose.onNodeWithText("Photo 2-0").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
        click("Files")
        asked = 2
        assertPage(2, 2)
        compose.onNodeWithText("Photo 1-0").assertDoesNotExist()
        Espresso.pressBack()
        assertList()
        compose.onNodeWithText("Photo 1-0").assertExists()
    }

    @Test fun `a removed share opens the list at its top, also from another page`() {
        downloads = (40 downTo 1).flatMap { share(it, 2) }
        show()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(40)
        compose.onNodeWithText("Post 40").assertDoesNotExist()
        click("Post 1")
        asked = 99
        assertList()
        compose.onNodeWithText("Post 40").assertIsDisplayed()
    }

    @Test fun `turning the screen after going back keeps the list`() {
        downloads = share(1, 2)
        asked = 1
        show()
        assertPage(1, 2)
        Espresso.pressBack()
        tester.emulateSavedInstanceStateRestore()
        assertList()
    }

    @Test fun `each intent asks once`() {
        val started = mutableListOf<ActivityController<MainActivity>>()
        fun start(intent: Intent, state: Bundle? = null) = Robolectric.buildActivity(MainActivity::class.java, intent).create(state).also { started += it }
        val notification = MainActivity.intent(app, 7)
        assertEquals(7, start(notification).get().asked)
        assertNull("turned", start(notification, Bundle()).get().asked)
        val again = Intent(notification).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull("from the recent apps", start(again).get().asked)
        assertEquals("already open", 8, started[0].newIntent(MainActivity.intent(app, 8)).get().asked)
        started.forEach { it.destroy() }
        shadowOf(Looper.getMainLooper()).idle() // or Compose would not draw in later tests
    }

    @Test fun `the button for all missing files downloads them in one job for each link`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().setExecutor {}.build()) // so that no job ever begins
        val recent = RecentDownloads.of(app)
        val files = share(1, 4).map { it.copy(shared = "https://x.com/a/status/${if (it.place < 3) 1 else 2}") }
        runBlocking { recent.add(files) } // none of them is there
        val activity = Robolectric.buildActivity(MainActivity::class.java, MainActivity.intent(app, 1)).setup()
        fun until(condition: () -> Boolean) = compose.waitUntil(5000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
        until { compose.onAllNodesWithText("Download all again").fetchSemanticsNodes().isNotEmpty() }
        click("Download all again")
        until { Running.shares.value.size == 2 }
        assertEquals(setOf(listOf("1-0", "1-1", "1-2"), listOf("1-3")), Running.shares.value.map { it.items.map { item -> item.id } }.toSet())
        activity.pause().stop().destroy()
        runBlocking { recent.remove(recent.entriesWith(Running.shares).first().first) }
        Running.shares.value.forEach { Running.end(it.id) }
        shadowOf(Looper.getMainLooper()).idle() // or Compose would not draw in later tests
    }

    @Test fun `missing files of a post not read lately wait for the question about the account while signed in`() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().setExecutor {}.build()) // so that no job ever begins
        CookieManager.getInstance().setCookie("https://x.com/", "auth_token=1")
        val recent = RecentDownloads.of(app)
        fun files() = runBlocking { recent.entriesWith(Running.shares).first().first }
        runBlocking { recent.add(share(1, 3).map { it.copy(shared = "https://x.com/a/status/3") }) } // none of them is there
        val before = files()
        val activity = Robolectric.buildActivity(MainActivity::class.java, MainActivity.intent(app, 1)).setup()
        try {
            fun until(condition: () -> Boolean) = compose.waitUntil(5000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
            until { compose.onAllNodesWithText("Download all again").fetchSemanticsNodes().isNotEmpty() }
            click("Download all again")
            var sheet: Intent? = null
            until { sheet = shadowOf(app).nextStartedActivity; sheet != null }
            assertEquals(ShareActivity::class.java.name, sheet!!.component!!.className)
            assertEquals(before.map { it.key }.toSet(), sheet.getStringArrayListExtra("retry")!!.toSet())
            assertEquals(emptyList<RunningShare>(), Running.shares.value)
            assertEquals(before, files())
        } finally { // or it would spoil later tests
            activity.pause().stop().destroy()
            runBlocking { recent.remove(files()) }
            Running.shares.value.forEach { Running.end(it.id) }
            Accounts.of(app).signOut(Site.X)
            shadowOf(Looper.getMainLooper()).idle() // or Compose would not draw
        }
    }

    @Test @Config(sdk = [28]) fun `android 9 asks before a sent file is saved, and after a no everything stays`() = saving(PackageManager.PERMISSION_DENIED) { photo, jobs ->
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Ferry needs storage access to save files", ShadowToast.getTextOfLatestToast())
        assertEquals(emptyList<String>(), jobs())
        assertEquals(listOf(photo), runBlocking { RecentDownloads.of(app).all.first() })
    }

    @Test @Config(sdk = [28]) fun `android 9 saves after a yes`() = saving(PackageManager.PERMISSION_GRANTED) { photo, jobs ->
        compose.waitUntil(5000) { shadowOf(Looper.getMainLooper()).idle(); jobs() == listOf(photo.key) }
    }

    /** Presses "Save" for a photo that was sent, gives Android's question this [answer], and goes on with [then], which gets what the jobs are to save. */
    private fun saving(answer: Int, then: (Download, jobs: () -> List<String>) -> Unit) {
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().setExecutor {}.build()) // so that no job ever begins
        shadowOf(app).grantPermissions("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION") // from androidx's manifest, which Robolectric does not grant
        val recent = RecentDownloads.of(app)
        File(SentFiles.dir(app).apply { mkdirs() }, "a.jpg").writeText("a")
        val photo = share(1, 1)[0].copy(action = ShareAction.SEND, location = "a.jpg", used = System.currentTimeMillis())
        runBlocking { recent.add(photo) }
        val lists = KeepWorker.list(app, UUID.randomUUID()).parentFile!!
        val jobs = { lists.list().orEmpty().map { File(lists, it).readText() } }
        val activity = Robolectric.buildActivity(MainActivity::class.java, MainActivity.intent(app, 1)).setup() // a new installation would open the help without a share
        fun until(condition: () -> Boolean) = compose.waitUntil(5000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
        try {
            until { compose.onAllNodesWithText("Photo 1-0", substring = true).fetchSemanticsNodes().isNotEmpty() && activity.get().asked == null } // which ends any selecting
            compose.onNodeWithText("Photo 1-0", substring = true).performSemanticsAction(SemanticsActions.OnLongClick)
            until { compose.onAllNodesWithContentDescription("Save").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithContentDescription("Save").performClick()
            val asked = shadowOf(activity.get()).lastRequestedPermission
            assertEquals(listOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), asked.requestedPermissions.toList())
            assertEquals("not before the answer", emptyList<String>(), jobs())
            if (answer == PackageManager.PERMISSION_GRANTED) shadowOf(app).grantPermissions(*asked.requestedPermissions)
            @Suppress("DEPRECATION") // the way in which Android answers
            activity.get().onRequestPermissionsResult(asked.requestCode, asked.requestedPermissions, intArrayOf(answer))
            then(photo, jobs)
        } finally { // or it would spoil later tests
            activity.pause().stop().destroy()
            runBlocking { recent.remove(recent.all.first()) }
            lists.deleteRecursively()
            shadowOf(Looper.getMainLooper()).idle() // or Compose would not draw in later tests
        }
    }

    /** Puts files of these types into the list, opens Ferry with the [intent] for them, and goes on with [then]. The files are Ferry's own, so that they can be there. */
    private fun withFiles(vararg types: MediaType, intent: (List<Download>) -> Intent = { MainActivity.intent(app, 1) }, then: (MainActivity, List<Download>) -> Unit) {
        shadowOf(app).grantPermissions("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        val recent = RecentDownloads.of(app)
        val files = types.mapIndexed { i, type ->
            File(SentFiles.dir(app).apply { mkdirs() }, "$i").writeText("a")
            Download("$i", "File $i", "x.com", null, Choice(type, Quality.Best, Format.ORIGINAL), ShareAction.SEND, System.currentTimeMillis() - i, "$i", "a/b", 10 + i)
        }
        runBlocking { recent.add(files) }
        val activity = Robolectric.buildActivity(MainActivity::class.java, intent(files)).setup()
        try {
            until { compose.onAllNodesWithText("File 0", substring = true).fetchSemanticsNodes().isNotEmpty() && activity.get().asked == null }
            then(activity.get(), files)
        } finally { // or it would spoil later tests
            activity.pause().stop().destroy()
            runBlocking { recent.remove(recent.all.first()) }
            shadowOf(Looper.getMainLooper()).idle() // or Compose would not draw in later tests
        }
    }
    private fun until(condition: () -> Boolean) = compose.waitUntil(5000) { shadowOf(Looper.getMainLooper()).idle(); condition() }
    private fun tap(row: String) = compose.onAllNodesWithText(row, substring = true)[0].performClick()
    private fun viewer(): String? = generateSequence { shadowOf(app).nextStartedActivity }.toList().singleOrNull { it.component?.className == ViewerActivity::class.java.name }?.getStringExtra("key")

    @Test fun `a tap opens photos and videos full screen and pauses a song`() = withFiles(MediaType.PHOTO, MediaType.VIDEO, MediaType.AUDIO) { activity, files ->
        tap("File 2")
        until { activity.songs.song?.item == "2" }
        for (i in 0..1) {
            tap("File $i")
            var opened: String? = null
            until { opened = opened ?: viewer(); opened != null }
            assertEquals(files[i].key, opened)
            assertFalse(activity.songs.player.playing)
        }
        assertEquals("the panel stays", "2", activity.songs.song?.item)
    }

    @Test fun `a file that was deleted meanwhile does not open`() = withFiles(MediaType.PHOTO, MediaType.AUDIO) { activity, _ ->
        for (i in 0..1) {
            File(SentFiles.dir(app), "$i").delete() // one by one, as the first tap makes Ferry look for all of them
            ShadowToast.reset()
            tap("File $i")
            until { ShadowToast.shownToastCount() == 1 }
            assertEquals("1 file no longer exists", ShadowToast.getTextOfLatestToast())
        }
        assertNull(viewer())
        assertNull(activity.songs.song)
    }

    @Test fun `the notification of a song plays it, and the panel goes when the song is removed`() =
        withFiles(MediaType.AUDIO, intent = { MainActivity.play(app, 10, it[0].key) }) { activity, files ->
            until { activity.songs.song?.key == files[0].key }
            runBlocking { RecentDownloads.of(app).remove(files) }
            until { activity.songs.song == null }
        }
}
