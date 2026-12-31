package dev.gaens.ferry.share

import android.app.Application
import android.os.Looper
import android.webkit.CookieManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.defaults.SiteDefault
import dev.gaens.ferry.defaults.SiteDefaults
import dev.gaens.ferry.fetch.FetchRequest
import dev.gaens.ferry.fetch.FetchState
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality
import dev.gaens.ferry.resolve.LinkResolver
import dev.gaens.ferry.resolve.LoginNeeded
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ReadLinks
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.resolve.instagram.InstagramPage
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** When a share may use the account, and what it asks before that. */
@RunWith(AndroidJUnit4::class)
class ShareAccountTest {
    @get:Rule val folder = TemporaryFolder()
    private val accounts = Accounts.of(ApplicationProvider.getApplicationContext<Application>())
    private val defaults by lazy {
        SiteDefaults(PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.Unconfined)) { File(folder.root, "d.preferences_pb") })
    }
    private val links by lazy { ReadLinks(File(folder.root, "links")) }
    private val link = SharedLink.parse("https://www.instagram.com/p/DhTIvitkavQ/")!!
    private val reel = SharedLink.parse("https://www.instagram.com/reel/DhTIvitkavQ/")!!
    private val stored = Choice(MediaType.VIDEO, Quality.Best, Format.MP4)

    private fun item(n: Int) = MediaItem(
        link.url, MediaInfo("Video $n", null, "instagram.com", true, setOf(720), "mp4a", "avc1"), id = "Instagram $n", index = n, account = true,
    )
    private val item = item(1)

    /** How often the link was read without and with the account, and what the jobs got. */
    private var reads = 0
    private var pages = 0
    private val sent = mutableListOf<FetchRequest>()
    private val jobs = mutableListOf<UUID>()
    private var job: FetchState = FetchState.Running(null)
    private var page: () -> List<MediaItem> = { listOf(item) }

    private fun model(resolver: LinkResolver = LinkResolver { throw LoginNeeded() }) = ShareViewModel(
        defaults, { id, request -> jobs += id; sent += request; flowOf(job) }, links = links,
        accounts = accounts, withAccount = { pages++; page() },
    ) { reads++; resolver.resolve(it) }

    private fun signIn() = CookieManager.getInstance().setCookie("https://www.instagram.com/", "sessionid=1")

    @Before fun setUp() {
        Site.entries.forEach(accounts::signOut)
        signIn()
    }

    private fun default(action: ShareAction) = runBlocking { defaults.set(SiteDefault("instagram.com", action, stored)) }

    private fun idle() = repeat(5) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(5) }

    private fun await(what: String, condition: () -> Boolean) {
        val end = System.nanoTime() + 5_000_000_000
        while (!condition() && System.nanoTime() < end) idle()
        assertTrue(what, condition())
    }

    private fun ShareViewModel.awaitAsk(ask: Ask) = await("$ask, not ${state.value} or ${end.value}") { state.value == SheetState.Login(ask, Site.INSTAGRAM) }
    private fun ShareViewModel.awaitReady() = await("ready, not ${state.value} or ${end.value}") { state.value is SheetState.Ready }
    private fun ShareViewModel.awaitEnd(expected: ShareEnd) = await("$expected, not ${end.value}") { end.value == expected }

    // First without the account

    @Test fun `a public post is read without the account and without a question`() {
        val model = model { listOf(item.copy(account = false)) }.apply { start(link, ShareAction.SAVE) }
        model.awaitReady()
        assertEquals(1 to 0, reads to pages)
    }

    @Test fun `no network does not offer the account`() {
        val model = model { throw ShareFailure(R.string.no_network) }.apply { start(link, ShareAction.SAVE) }
        model.awaitEnd(ShareEnd.Message(R.string.no_network))
        assertEquals(0, pages)
    }

    @Test fun `a highlight that needs a login says so as before`() {
        val highlight = SharedLink.parse("https://www.instagram.com/stories/highlights/18090946048123978/")!!
        val model = model { throw ShareFailure(R.string.login_required) }.apply { start(highlight, ShareAction.SAVE) }
        model.awaitEnd(ShareEnd.Message(R.string.login_required))
        assertEquals(0, pages)
    }

    @Test fun `a story opens with the shared part, also with a default`() {
        val story = SharedLink.parse("https://www.instagram.com/stories/someone/4000000000000000002/?x=a")!!
        val parts = (1..3).map { item(it).copy(id = "Instagram ${InstagramPage.idOf("400000000000000000$it")}") }
        page = { parts }
        default(ShareAction.SAVE)
        val model = model().apply { start(story, ShareAction.SAVE) }
        model.awaitAsk(Ask.TRY)
        model.useAccount(dontAsk = false)
        model.awaitReady()
        assertEquals(parts[1], (model.state.value as SheetState.Ready).item)
        assertEquals(1, pages)
    }

    // Offer to sign in

    @Test fun `signing in during a share leads to the warning, also where it was turned off`() {
        accounts.signOut(Site.INSTAGRAM)
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.SIGN_IN)
        model.returned() // without a login
        idle()
        model.awaitAsk(Ask.SIGN_IN)
        signIn()
        accounts.setAsks(Site.INSTAGRAM, false)
        model.returned()
        model.awaitAsk(Ask.TRY)
        assertEquals(1 to 0, reads to pages)
    }

    @Test fun `a login that ran out while the warning was off brings the warning back after a new one`() {
        accounts.signOut(Site.INSTAGRAM)
        accounts.setAsks(Site.INSTAGRAM, false)
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.SIGN_IN)
        signIn()
        model.returned()
        model.awaitAsk(Ask.TRY)
        assertEquals(0, pages)
    }

    // Warning before the account is used

    @Test fun `yes shows the post, and the download asks nothing more and opens no page`() {
        page = { listOf(item(1), item(2)) }
        val model = model().apply { start(link, ShareAction.SEND) }
        model.awaitAsk(Ask.TRY)
        assertEquals(0, pages)
        model.useAccount(dontAsk = false)
        model.awaitReady()
        model.confirm(listOf(item(2)), stored, remember = false)
        await("sent") { sent.isNotEmpty() }
        assertEquals(1, pages)
        assertFalse(sent.single().page)
        assertTrue(accounts.asks(Site.INSTAGRAM))
    }

    @Test fun `a second yes changes nothing`() {
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.TRY)
        repeat(2) { model.useAccount(dontAsk = false) }
        model.awaitReady()
        model.useAccount(dontAsk = false)
        idle()
        assertEquals(1, pages)
    }

    @Test fun `closing the question ends the share without a page`() {
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.TRY)
        assertNull(model.close())
        assertNull(model.leave())
        idle()
        assertEquals(0, pages)
    }

    @Test fun `the next post asks again`() {
        val first = model().apply { start(link, ShareAction.SAVE) }
        first.awaitAsk(Ask.TRY)
        first.useAccount(dontAsk = false)
        first.awaitReady()
        model().apply { start(SharedLink.parse("https://www.instagram.com/p/Dgf-7IPEmVl/")!!, ShareAction.SAVE) }.awaitAsk(Ask.TRY)
        assertEquals(1, pages)
    }

    // Turn the warning off

    @Test fun `ticked with yes, the next post uses the account without asking, after trying without`() {
        val first = model().apply { start(link, ShareAction.SAVE) }
        first.awaitAsk(Ask.TRY)
        first.useAccount(dontAsk = true)
        first.awaitReady()
        assertFalse(accounts.asks(Site.INSTAGRAM))
        val next = model().apply { start(SharedLink.parse("https://www.instagram.com/p/Dgf-7IPEmVl/")!!, ShareAction.SAVE) }
        next.awaitReady()
        assertEquals(2 to 2, reads to pages)
    }

    // Stop at the first sign of trouble

    @Test fun `trouble shows that the account rests, and nothing is downloaded`() {
        page = { accounts.pause(Site.INSTAGRAM); throw LoginNeeded(R.string.site_wants_you) }
        default(ShareAction.SEND)
        val model = model().apply { start(link, ShareAction.SEND) }
        model.awaitAsk(Ask.TRY)
        model.useAccount(dontAsk = false)
        model.awaitAsk(Ask.PAUSED)
        assertEquals(1, pages)
        assertEquals(emptyList<FetchRequest>(), sent)
    }

    @Test fun `while paused no page is opened, and after a look at the site the warning comes`() {
        accounts.setAsks(Site.INSTAGRAM, false)
        accounts.pause(Site.INSTAGRAM)
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.PAUSED)
        model.useAccount(dontAsk = false) // cannot be reached from there
        idle()
        assertEquals(0, pages)
        accounts.resume(Site.INSTAGRAM)
        model.returned()
        model.awaitAsk(Ask.TRY)
    }

    // Account cannot help

    @Test fun `an expired login offers to sign in again and says why`() {
        page = { accounts.signOut(Site.INSTAGRAM); throw LoginNeeded(R.string.signed_out_of) }
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.TRY)
        model.useAccount(dontAsk = false)
        model.awaitAsk(Ask.SIGNED_OUT)
    }

    @Test fun `a post that the account cannot see ends with the reason`() {
        page = { throw ShareFailure(R.string.account_cannot_see) }
        val model = model().apply { start(link, ShareAction.SAVE) }
        model.awaitAsk(Ask.TRY)
        model.useAccount(dontAsk = false)
        model.awaitEnd(ShareEnd.Message(R.string.account_cannot_see))
        assertEquals(1, pages)
    }

    // Read with the account before

    @Test fun `a post read with the account before asks at once, and then shows it without a page`() {
        links.put(link.url, listOf(item(1), item(2)))
        val model = model().apply { start(link, ShareAction.SEND) }
        model.awaitAsk(Ask.TRY)
        model.useAccount(dontAsk = false)
        model.awaitReady()
        idle()
        assertEquals(0 to 0, reads to pages)
        model.confirm(listOf(item(2)), stored, remember = false)
        await("sent") { sent.isNotEmpty() }
        assertTrue("the job may get new addresses", sent.single().page)
    }

    // Background jobs

    @Test fun `a save default for a reel lets the job open a page only with the warning off`() {
        default(ShareAction.SAVE)
        for (asks in listOf(true, false)) {
            accounts.setAsks(Site.INSTAGRAM, asks)
            model().apply { start(reel, ShareAction.SAVE) }.awaitEnd(ShareEnd.Save(FetchRequest(ShareAction.SAVE, stored, reel.url, page = !asks)))
        }
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `opened from the notification it asks at once, also with the warning off, and then uses the default`() {
        default(ShareAction.SAVE)
        accounts.setAsks(Site.INSTAGRAM, false)
        val model = model().apply { start(reel, ShareAction.SAVE, ask = true) }
        model.awaitAsk(Ask.TRY)
        assertEquals(0 to 0, reads to pages)
        model.useAccount(dontAsk = false)
        await("saved") { model.end.value is ShareEnd.Save }
        val request = (model.end.value as ShareEnd.Save).request
        assertEquals(stored, request.choice)
        assertTrue(request.target!!.account)
        assertFalse(request.page)
        assertEquals(1, pages)
    }

    @Test fun `a job that needs the account while its sheet is open shows the question, and yes starts a new job`() {
        default(ShareAction.SEND)
        job = FetchState.Failed(R.string.needs_sign_in, loginNeeded = true)
        val model = model { kotlinx.coroutines.awaitCancellation() }.apply { start(link, ShareAction.SEND) }
        await("reading") { reads == 1 }
        model.leave() // the job takes over
        model.awaitAsk(Ask.TRY)
        job = FetchState.Running(5)
        model.useAccount(dontAsk = false)
        await("second job") { jobs.size == 2 }
        assertNotEquals(jobs[0], jobs[1])
        assertEquals(jobs[1], model.id)
        assertEquals(1, pages)
    }

    // Another try of failed downloads

    private fun retry() = model().apply { start(link, ShareAction.SAVE, retry = true) }

    @Test fun `another try asks before it uses the account, and after a yes only the job opens the page`() {
        default(ShareAction.SAVE)
        val model = retry()
        model.awaitAsk(Ask.TRY)
        idle()
        assertNull(model.end.value)
        model.useAccount(dontAsk = false)
        model.awaitEnd(ShareEnd.Retry)
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `a no to another try starts nothing`() {
        val model = retry()
        model.awaitAsk(Ask.TRY)
        assertNull(model.close())
        assertNull(model.leave())
        idle()
        assertNull(model.end.value)
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `with the warning off another try starts without a question`() {
        accounts.setAsks(Site.INSTAGRAM, false)
        retry().awaitEnd(ShareEnd.Retry)
        assertEquals(0 to 0, reads to pages)
    }

    @Test fun `a paused account is not used for another try, also with the warning off`() {
        accounts.setAsks(Site.INSTAGRAM, false)
        accounts.pause(Site.INSTAGRAM)
        val model = retry()
        model.awaitAsk(Ask.PAUSED)
        model.useAccount(dontAsk = false)
        idle()
        assertNull(model.end.value)
    }

    // On X, beside Instagram

    private val xLink = SharedLink.parse("https://x.com/NASA/status/1")!!
    private fun signInToX() = CookieManager.getInstance().setCookie("https://x.com/", "auth_token=1")
    private fun ShareViewModel.awaitAskForX(ask: Ask) = await("$ask, not ${state.value} or ${end.value}") { state.value == SheetState.Login(ask, Site.X) }

    @Test fun `a post on X asks for the login of X, although Ferry is signed in to Instagram`() {
        val model = model().apply { start(xLink, ShareAction.SAVE) }
        model.awaitAskForX(Ask.SIGN_IN)
        signInToX()
        model.returned()
        model.awaitAskForX(Ask.TRY)
        assertEquals(0, pages)
        model.useAccount(dontAsk = false)
        model.awaitReady()
        assertEquals(1, pages)
    }

    @Test fun `the box ticked for X does not turn Instagram's warning off`() {
        signInToX()
        val model = model().apply { start(xLink, ShareAction.SAVE) }
        model.awaitAskForX(Ask.TRY)
        model.useAccount(dontAsk = true)
        model.awaitReady()
        assertFalse(accounts.asks(Site.X))
        model().apply { start(link, ShareAction.SAVE) }.awaitAsk(Ask.TRY)
        model().apply { start(SharedLink.parse("https://x.com/NASA/status/2")!!, ShareAction.SAVE) }.awaitReady()
        assertEquals(2, pages)
    }

    @Test fun `with X paused, Instagram still asks whether to try`() {
        signInToX()
        accounts.pause(Site.X)
        model().apply { start(xLink, ShareAction.SAVE) }.awaitAskForX(Ask.PAUSED)
        model().apply { start(link, ShareAction.SAVE) }.awaitAsk(Ask.TRY)
        assertEquals(0, pages)
    }

    @Test fun `X links that are no post, and a refusal for a moment, do not offer the account`() {
        signInToX()
        for ((url, message) in listOf("https://x.com/i/spaces/1" to R.string.login_required, xLink.url to R.string.fetch_failed)) {
            model { throw ShareFailure(message) }.apply { start(SharedLink.parse(url)!!, ShareAction.SAVE) }.awaitEnd(ShareEnd.Message(message))
        }
        assertEquals(0, pages)
    }
}
