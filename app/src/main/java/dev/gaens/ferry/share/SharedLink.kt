package dev.gaens.ferry.share

import dev.gaens.ferry.resolve.instagram.InstagramPage
import dev.gaens.ferry.resolve.spotify.SpotifyTrack
import dev.gaens.ferry.resolve.x.XPage
import dev.gaens.ferry.resolve.youtube.YouTubePost
import java.net.URI

/** A link taken from shared text: the URL, its site (for site defaults) and what kind it is. */
data class SharedLink(val url: String, val site: String, val kind: Kind) {
    sealed interface Kind {
        data class SpotifyTrack(val id: String) : Kind
        /** Several songs; [type] is "album", "playlist" or "artist", as in the address. */
        data class SpotifyList(val type: String, val id: String) : Kind
        /** A show or an episode: YouTube Music's songs do not have them. */
        data object SpotifyPodcast : Kind
        data object Other : Kind
    }

    val app: SupportedApp?
        get() = SupportedApp.of(site)

    /** Ferry reads no other site, also where yt-dlp could. */
    val supported: Boolean
        get() = app != null

    /** True for links known to hold one item, so that a save with a site default need not look first. */
    val holdsOne: Boolean
        get() = kind is Kind.SpotifyTrack || site == "youtu.be" || HOLDS_ONE.containsMatchIn(url)

    /** The `MediaItem.id` of the item that the link points at, among several. */
    val part: String?
        get() = InstagramPage.part(url)

    fun withoutTracking(): SharedLink {
        // Its app adds a parameter with another name at every share, so no list of names helps.
        if (InstagramPage.covers(url)) return copy(url = InstagramPage.address(url))
        if (XPage.covers(url)) return copy(url = XPage.address(url))
        if (YouTubePost.covers(url)) return copy(url = YouTubePost.address(url))
        val (page, fragment) = url.substringBefore('#') to url.substringAfter('#', "")
        val query = page.substringAfter('?', "").split('&').filterNot { it.isEmpty() || TRACKING.matches(it.substringBefore('=')) }.joinToString("&")
        return copy(url = page.substringBefore('?') + (if (query.isEmpty()) "" else "?$query") + if (fragment.isEmpty()) "" else "#$fragment")
    }

    companion object {
        private val HOLDS_ONE = Regex(
            """^https?://([a-z0-9-]+\.)*((v|i|preview)\.redd\.it/|tiktok\.com/(?!@[^/]+/?([?#]|$))|instagram\.com/([^/]+/)?(reels?|tv)/|youtube\.com/(shorts/|live/|watch\?(.*&)?v=))""",
            RegexOption.IGNORE_CASE,
        )
        private val TRACKING = Regex("si|igsh|igshid|feature|utm_.*")
        private val LINK = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
        private val SPOTIFY_PATH =
            Regex("""^/(?:intl-[a-z-]+/)?(track|album|playlist|artist|show|episode)/([A-Za-z0-9]+)""")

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
            return when (type) {
                "track" -> Kind.SpotifyTrack(id)
                "show", "episode" -> Kind.SpotifyPodcast
                else -> Kind.SpotifyList(type, id)
            }
        }
    }
}
