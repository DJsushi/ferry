package dev.gaens.ferry.account

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import androidx.core.content.edit
import dev.gaens.ferry.resolve.instagram.InstagramPage
import dev.gaens.ferry.resolve.x.XPage

/** A site that Ferry can use an account of. [login] is the path of its login page; [session] is the cookie that a login leaves; [hosts] are all that its login page may put cookies on. */
enum class Site(val label: String, val page: String, val login: String, val session: String, val hosts: List<String>) {
    INSTAGRAM("Instagram", "https://www.instagram.com/", "accounts/login/", "sessionid", listOf("www.instagram.com", "instagram.com", "www.facebook.com", "m.facebook.com", "facebook.com")),
    X("X", "https://x.com/", "i/flow/login", "auth_token", listOf("x.com", "twitter.com"));

    companion object {
        /** The site whose account can read the post at [url]; null where Ferry uses none. */
        fun of(url: String): Site? = when {
            InstagramPage.covers(url) -> INSTAGRAM
            XPage.covers(url) -> X
            else -> null
        }
    }
}

/**
 * Whether the user is signed in to a site, and whether Ferry may use that account. The login itself stays in the
 * WebView's own store: nothing here hands out a cookie.
 */
class Accounts(private val prefs: SharedPreferences) {
    /** Blocking, and the first call loads the WebView. */
    fun signedIn(site: Site): Boolean = cookies()?.getCookie(site.page).orEmpty().split("; ")
        .any { it.startsWith("${site.session}=") && it.substringAfter('=').trim('"').isNotEmpty() }

    /** False once the user ticked "Don't ask again". */
    fun asks(site: Site) = prefs.getBoolean("asks $site", true)

    fun setAsks(site: Site, asks: Boolean) = prefs.edit { putBoolean("asks $site", asks) }

    /** The site showed something else than was asked for, and the user has not looked at it yet. */
    fun paused(site: Site) = prefs.getBoolean("paused $site", false)

    fun pause(site: Site) = prefs.edit {
        putBoolean("paused $site", true)
        remove("asks $site")
    }

    fun resume(site: Site) = prefs.edit { remove("paused $site") }

    /** For a new login, which may be another account. */
    fun startOver(site: Site) = prefs.edit {
        remove("paused $site")
        remove("asks $site")
    }

    /** Deletes the login from this phone. */
    fun signOut(site: Site) {
        startOver(site)
        val cookies = cookies() ?: return
        for (host in site.hosts) {
            val names = cookies.getCookie("https://$host/").orEmpty().split("; ").map { it.substringBefore('=') }.filter { it.isNotEmpty() }
            // A cookie is only replaced by one with the same domain, which cannot be read: either this host alone, or the whole site.
            for (name in names) for (domain in listOf("", "; Domain=.${host.removePrefix("www.").removePrefix("m.")}")) {
                cookies.setCookie("https://$host/", "$name=; Max-Age=0; Path=/; Secure$domain")
            }
            WebStorage.getInstance().deleteOrigin("https://$host")
        }
        cookies.flush()
    }

    /** Null on a phone without a WebView. */
    private fun cookies(): CookieManager? = runCatching { CookieManager.getInstance() }.onFailure { Log.w("FerryAccount", "no WebView", it) }.getOrNull()

    companion object {
        fun of(context: Context) = Accounts(context.applicationContext.getSharedPreferences("accounts", Context.MODE_PRIVATE))
    }
}
