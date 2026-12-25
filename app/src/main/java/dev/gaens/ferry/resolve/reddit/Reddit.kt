package dev.gaens.ferry.resolve.reddit

import dev.gaens.ferry.resolve.unescapeHtml
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Reddit without an account: yt-dlp's Reddit extractor needs a login since Reddit closed its
 * logged-out JSON, so Ferry reads the post's embed page and hands yt-dlp the DASH manifest.
 */
object Reddit {
    sealed interface Link {
        /** A post on a user's profile has the profile's own subreddit, `u_<name>`. */
        data class Post(val subreddit: String, val id: String) : Link
        /** `/r/<sub>/s/<code>` or `/u/<name>/s/<code>` from the Reddit app; redirects to the post. */
        data class Share(val url: String) : Link
        data class Video(val id: String) : Link
    }

    data class Video(val videoId: String, val title: String?, val thumbnail: String?)

    // Without a browser User-Agent Reddit answers 403.
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private val POST = Regex("""^/(r|u|user)/([^/]+)/comments/([a-z0-9]+)""")
    private val SHARE = Regex("""^/(?:r|u|user)/[^/]+/s/[A-Za-z0-9]+""")
    private val VIDEO_ID = Regex("""^/([a-z0-9]+)/?$""")
    private val PLAYER = Regex("""<shreddit-player\b[^>]*>""")
    private val PLAYER_VIDEO = Regex("""\bsrc="https://v\.redd\.it/([a-z0-9]+)/""")
    private val POSTER = Regex("""\bposter="([^"]*)"""")
    private val H1 = Regex("""<h1\b[^>]*>([^<]*)</h1>""")

    /** Null for anything that is not a Reddit post, share link or `v.redd.it` video. */
    fun classify(url: String): Link? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path.orEmpty()
        if (host == "v.redd.it") return VIDEO_ID.find(path)?.let { Link.Video(it.groupValues[1]) }
        if (host != "reddit.com" && !host.endsWith(".reddit.com")) return null
        POST.find(path)?.let {
            val (kind, name, id) = it.destructured
            return Link.Post(if (kind == "r") name else "u_$name", id)
        }
        return if (SHARE.containsMatchIn(path)) Link.Share(url) else null
    }

    fun embedUrl(post: Link.Post) = "https://embed.reddit.com/r/${post.subreddit}/comments/${post.id}/"
    fun postUrl(post: Link.Post) = "https://www.reddit.com/r/${post.subreddit}/comments/${post.id}/"
    fun manifestUrl(videoId: String) = "https://v.redd.it/$videoId/DASHPlaylist.mpd"

    /** Null when the page holds no Reddit-hosted video ("This link isn't supported"). */
    fun parseEmbed(html: String): Video? {
        val player = PLAYER.find(html)?.value ?: return null
        val id = PLAYER_VIDEO.find(player)?.groupValues?.get(1) ?: return null
        return Video(
            videoId = id,
            title = H1.find(html)?.groupValues?.get(1)?.trim()?.let(::unescapeHtml)?.ifEmpty { null },
            thumbnail = POSTER.find(player)?.groupValues?.get(1)?.let(::unescapeHtml),
        )
    }

    /** Blocking. The share link's redirect target, if it is a post; Reddit sends no challenge here. */
    fun resolveShare(share: Link.Share): Link.Post? {
        val conn = open(share.url).apply { instanceFollowRedirects = false }
        try {
            val location = conn.getHeaderField("Location")?.takeIf { conn.responseCode in 300..399 } ?: return null
            return classify(URL(URL(share.url), location).toString()) as? Link.Post
        } finally {
            conn.disconnect()
        }
    }

    /** Blocking. Null when the embed route gives no video; the caller may try the WebView. */
    fun fetchEmbed(post: Link.Post): Video? {
        val conn = open(embedUrl(post))
        try {
            if (conn.responseCode != 200) throw IOException("Reddit embed answered ${conn.responseCode}")
            return parseEmbed(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 15_000
        setRequestProperty("User-Agent", USER_AGENT)
    }
}
