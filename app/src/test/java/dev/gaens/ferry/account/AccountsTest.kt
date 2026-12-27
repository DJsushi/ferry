package dev.gaens.ferry.account

import android.app.Application
import android.webkit.CookieManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.gaens.ferry.account.Site.INSTAGRAM
import dev.gaens.ferry.account.Site.X
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountsTest {
    private val accounts = Accounts.of(ApplicationProvider.getApplicationContext<Application>())
    private val cookies = CookieManager.getInstance()

    @Before fun setUp() {
        cookies.removeAllCookies(null)
        Site.entries.forEach(accounts::signOut)
    }

    private fun signIn() = cookies.setCookie("https://www.instagram.com/", "sessionid=1%3Aabc; Domain=.instagram.com; Path=/; Secure")

    /** Robolectric's store empties a cookie where the real one deletes it. */
    private fun left(url: String) = cookies.getCookie(url).orEmpty().split("; ").filterNot { it.endsWith("=") || it.isEmpty() }

    @Test fun `signed in means that the session is there`() {
        assertFalse(accounts.signedIn(INSTAGRAM))
        cookies.setCookie("https://www.instagram.com/", "csrftoken=x")
        assertFalse(accounts.signedIn(INSTAGRAM))
        signIn()
        assertTrue(accounts.signedIn(INSTAGRAM))
    }

    @Test fun `an emptied session is none`() {
        for (value in listOf("", "\"\"")) {
            cookies.setCookie("https://www.instagram.com/", "sessionid=$value")
            assertFalse(value, accounts.signedIn(INSTAGRAM))
        }
    }

    @Test fun `signing out deletes the site's cookies and leaves other sites alone`() {
        signIn()
        cookies.setCookie("https://www.instagram.com/", "ds_user_id=1")
        cookies.setCookie("https://www.facebook.com/", "c_user=1")
        cookies.setCookie("https://www.reddit.com/", "token=1")
        accounts.signOut(INSTAGRAM)
        assertFalse(accounts.signedIn(INSTAGRAM))
        assertEquals(emptyList<String>(), left("https://www.instagram.com/"))
        assertEquals(emptyList<String>(), left("https://www.facebook.com/"))
        assertEquals(listOf("token=1"), left("https://www.reddit.com/"))
    }

    @Test fun `signing out turns the warning back on and ends a pause`() {
        assertTrue(accounts.asks(INSTAGRAM))
        accounts.setAsks(INSTAGRAM, false)
        assertFalse(accounts.asks(INSTAGRAM))
        accounts.signOut(INSTAGRAM)
        assertTrue(accounts.asks(INSTAGRAM))
        accounts.pause(INSTAGRAM)
        accounts.signOut(INSTAGRAM)
        assertFalse(accounts.paused(INSTAGRAM))
    }

    @Test fun `a pause turns the warning back on, also after it ended`() {
        accounts.setAsks(INSTAGRAM, false)
        accounts.pause(INSTAGRAM)
        assertTrue(accounts.paused(INSTAGRAM))
        assertTrue(accounts.asks(INSTAGRAM))
        accounts.resume(INSTAGRAM)
        assertFalse(accounts.paused(INSTAGRAM))
        assertTrue(accounts.asks(INSTAGRAM))
    }

    @Test fun `a new login starts with the warning, also where an old setting came back from a backup`() {
        accounts.setAsks(INSTAGRAM, false)
        accounts.startOver(INSTAGRAM)
        assertTrue(accounts.asks(INSTAGRAM))
    }

    @Test fun `signing out of one site leaves the other signed in`() {
        signIn()
        cookies.setCookie("https://x.com/", "auth_token=1; Domain=.x.com; Path=/; Secure")
        assertTrue(accounts.signedIn(X))
        accounts.signOut(X)
        assertFalse(accounts.signedIn(X))
        assertEquals(emptyList<String>(), left("https://x.com/"))
        assertTrue(accounts.signedIn(INSTAGRAM))
    }

    @Test fun `a visitor's cookies are no login on X`() {
        cookies.setCookie("https://x.com/", "guest_id=v1; Domain=.x.com; Path=/; Secure")
        assertFalse(accounts.signedIn(X))
    }

    @Test fun `a pause and the tick box count for one site only`() {
        accounts.setAsks(INSTAGRAM, false)
        accounts.setAsks(X, false)
        accounts.pause(X)
        assertTrue(accounts.asks(X))
        assertFalse(accounts.asks(INSTAGRAM))
        assertFalse(accounts.paused(INSTAGRAM))
        accounts.startOver(INSTAGRAM)
        assertTrue(accounts.paused(X))
    }
}
