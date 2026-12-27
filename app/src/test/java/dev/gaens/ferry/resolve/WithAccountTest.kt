package dev.gaens.ferry.resolve

import android.app.Application
import android.webkit.CookieManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.R
import dev.gaens.ferry.account.Accounts
import dev.gaens.ferry.account.Site
import dev.gaens.ferry.engine.EngineError
import dev.gaens.ferry.resolve.instagram.InstagramPage.Seen
import dev.gaens.ferry.share.SharedLink
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Reading with the account, with pages from the fixtures instead of Instagram's. */
@RunWith(AndroidJUnit4::class)
class WithAccountTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val accounts = Accounts.of(app)
    private val opened = CopyOnWriteArrayList<String>()
    private val post = "https://www.instagram.com/p/DhTIvitkavQ/"

    @Before fun setUp() {
        accounts.signOut(Site.INSTAGRAM)
        CookieManager.getInstance().setCookie("https://www.instagram.com/", "sessionid=1")
    }

    private fun page(name: String, path: String? = null, signedIn: Boolean = true): Seen {
        val page = ObjectMapper().readTree(javaClass.getResource("/instagram/$name.json")!!)
        return Seen(path ?: page["path"].asText(), page["scripts"].map { it.asText() }, signedIn)
    }

    private fun read(url: String = post, page: Seen = page("mixed-signed-in")): Result<List<MediaItem>> = runBlocking {
        runCatching { Resolver.withAccount(app, SharedLink.parse(url)!!, { opens, _ -> opened += opens; page }) }
    }

    private fun assertFails(message: Int, loginNeeded: Boolean, result: Result<List<MediaItem>>) {
        val failure = result.exceptionOrNull() as ShareFailure
        assertEquals(app.getString(message), app.getString(failure.messageRes))
        assertEquals(loginNeeded, failure is LoginNeeded)
    }

    @Test fun `what yt-dlp says about a private post offers the account, but only where Ferry can use one`() {
        fun failure(url: String, said: String) = ShareFailure(EngineError.from(said).messageRes, Exception(said)).at(url)
        val said = "ERROR: [Instagram] DZzZzZzZzZz: Instagram sent an empty media response. Check if this post is accessible in your browser " +
            "without being logged-in. If it is not, then use --cookies-from-browser or --cookies for the authentication."
        assertTrue(failure(post, said) is LoginNeeded)
        assertFalse(failure("https://www.instagram.com/stories/natgeo/1/", said) is LoginNeeded)
        assertFalse(failure("https://www.youtube.com/watch?v=x", "ERROR: [youtube] x: Private video. Sign in") is LoginNeeded)
        assertFalse(failure(post, "ERROR: Unable to download webpage: Network is unreachable") is LoginNeeded)
    }

    @Test fun `one page gives all items, marked, and what a download needs`() {
        val items = read().getOrThrow()
        assertEquals(listOf(post), opened)
        assertEquals(3, items.size)
        assertTrue(items.all { it.account })
        assertNotNull(Readings.of(app).get(post, 1))
        assertNotNull(Readings.of(app).get(post, 3))
    }

    @Test fun `no page for another site, a story or a profile`() {
        for (url in listOf("https://www.youtube.com/watch?v=x", "https://www.instagram.com/stories/natgeo/1/", "https://www.instagram.com/natgeo/")) {
            assertFails(R.string.login_required, false, read(url))
        }
        assertEquals(emptyList<String>(), opened)
    }

    @Test fun `no page while signed out or paused`() {
        accounts.pause(Site.INSTAGRAM)
        assertFails(R.string.site_wants_you, true, read())
        accounts.signOut(Site.INSTAGRAM)
        assertFails(R.string.needs_sign_in, true, read())
        assertEquals(emptyList<String>(), opened)
    }

    @Test fun `an unknown page pauses the account and brings the warning back`() {
        accounts.setAsks(Site.INSTAGRAM, false)
        assertFails(R.string.site_wants_you, true, read(page = page("profile", "/challenge/")))
        assertTrue(accounts.paused(Site.INSTAGRAM))
        assertTrue(accounts.asks(Site.INSTAGRAM))
    }

    @Test fun `the login page deletes the login`() {
        assertFails(R.string.signed_out_of, true, read(page = page("profile", "/accounts/login/")))
        assertFalse(accounts.signedIn(Site.INSTAGRAM))
    }

    @Test fun `the owner's profile or a changed page says why and leaves the account as it is`() {
        accounts.setAsks(Site.INSTAGRAM, false)
        assertFails(R.string.account_cannot_see, false, read(page = page("profile")))
        assertFails(R.string.page_unreadable, false, read(page = page("profile", "/p/DhTIvitkavQ/")))
        assertTrue(accounts.signedIn(Site.INSTAGRAM))
        assertFalse(accounts.paused(Site.INSTAGRAM))
        assertFalse(accounts.asks(Site.INSTAGRAM))
    }

    @Test fun `one page at a time, and none after one that found trouble`() = runBlocking {
        var open = 0
        var most = 0
        val results = (1..3).map { n ->
            async {
                runCatching {
                    Resolver.withAccount(app, SharedLink.parse(post)!!, { url, _ ->
                        opened += url
                        most = maxOf(most, ++open)
                        delay(50)
                        open--
                        if (opened.size == 2) page("profile", "/challenge/") else page("mixed-signed-in")
                    })
                }
            }
        }.awaitAll()
        assertEquals(1, most)
        assertEquals(2, opened.size)
        assertEquals(1, results.count { it.isSuccess })
    }
}
