package dev.gaens.ferry.share

import dev.gaens.ferry.resolve.instagram.InstagramPage
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.x.XPage
import java.net.URI

/** A link taken from shared text: the URL, its site (for site defaults) and what kind it is. */
data class SharedLink(val url: String, val site: String, val kind: Kind) {
    sealed interface Kind {
        data class SpotifyTrack(val id: String) : Kind
        /** Spotify album, playlist, artist or show: not supported in v1. */
        data object SpotifyCollection : Kind
        data object Other : Kind
    }

    /** Ferry reads no other site, also where yt-dlp could. */
    val supported: Boolean
        get() = SITES.any { site == it || site.endsWith(".$it") }

    /** True for links known to hold one item, so that a save with a site default need not look first. */
    val holdsOne: Boolean
        get() = kind is Kind.SpotifyTrack || site == "youtu.be" || HOLDS_ONE.containsMatchIn(url)

    fun withoutTracking(): SharedLink {
        // Its app adds a parameter with another name at every share, so no list of names helps.
        if (InstagramPage.covers(url)) return copy(url = InstagramPage.address(url))
        if (XPage.covers(url)) return copy(url = XPage.address(url))
        val (page, fragment) = url.substringBefore('#') to url.substringAfter('#', "")
        val query = page.substringAfter('?', "").split('&').filterNot { it.isEmpty() || TRACKING.matches(it.substringBefore('=')) }.joinToString("&")
        return copy(url = page.substringBefore('?') + (if (query.isEmpty()) "" else "?$query") + if (fragment.isEmpty()) "" else "#$fragment")
    }

    companion object {
        /** Each with its subdomains. The README names them too. */
        private val SITES = listOf(
            "youtube.com", "youtu.be", "instagram.com", "instagr.am", "x.com", "twitter.com", "reddit.com", "redd.it", "spotify.com",
            "tiktok.com", "facebook.com", "fb.watch", "soundcloud.com",
        )
        private val HOLDS_ONE = Regex(
            """^https?://([a-z0-9-]+\.)*(reddit\.com/|redd\.it/|tiktok\.com/(?!@[^/]+/?([?#]|$))|instagram\.com/([^/]+/)?(reels?|tv)/|youtube\.com/(shorts/|live/|watch\?(.*&)?v=))""",
            RegexOption.IGNORE_CASE,
        )
        private val TRACKING = Regex("si|igsh|igshid|feature|utm_.*")
        private val LINK = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
        private val SPOTIFY_PATH =
            Regex("""^/(?:intl-[a-z-]+/)?(track|album|playlist|artist|show)/([A-Za-z0-9]+)""")

        /** The first http or https link in [text], or null when there is none. */
        fun parse(text: String): SharedLink? {
            for (match in LINK.findAll(text)) {
                // "see https://x.com/a." -- sentence punctuation is not part of the link.
                val url = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '"', '\'', '>')
                val uri = runCatching { URI(url) }.getOrNull() ?: continue
                val host = uri.host?.lowercase() ?: continue
                return SharedLink(url, siteOf(host), kindOf(host, uri.path.orEmpty()))
            }
            return null
        }

        /** Lower-case host without a leading `www.` or `m.`, so app and browser links match. */
        fun siteOf(host: String): String = host.lowercase().removePrefix("www.").removePrefix("m.")

        private fun kindOf(host: String, path: String): Kind {
            if (host != "open.spotify.com") return Kind.Other
            val (type, id) = SPOTIFY_PATH.find(path)?.destructured ?: return Kind.Other
            return if (type == "track") Kind.SpotifyTrack(id) else Kind.SpotifyCollection
        }
    }
}
