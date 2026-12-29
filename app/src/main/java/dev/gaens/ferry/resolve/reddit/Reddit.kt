package dev.gaens.ferry.resolve.reddit

import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.unescapeHtml
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Reddit without an account: yt-dlp's Reddit extractor needs a login since Reddit closed its
 * logged-out JSON, so Ferry reads the post's embed page, fetches pictures itself and hands yt-dlp the DASH manifests.
 */
object Reddit {
    sealed interface Link {
        /** A post on a user's profile has the profile's own subreddit, `u_<name>`. */
        data class Post(val subreddit: String, val id: String) : Link
        /** `redd.it/<id>` and other addresses that do not name the subreddit. */
        data class Short(val id: String) : Link
        /** `/r/<sub>/s/<code>` or `/u/<name>/s/<code>` from the Reddit app; redirects to the post. */
        data class Share(val url: String) : Link
        data class Video(val id: String) : Link
        /** Also a GIF. */
        data class Picture(val id: String, val extension: String) : Link
    }

    /** A picture or GIF; a video when it has no [extension]. */
    data class Media(val id: String, val extension: String?, val thumbnail: String? = null)

    /**
     * What a post's page tells. [media] are in the post's order. [address] is what the post links to, or its own, and [copy] the
     * picture that Reddit shows of it. [home] is the post under its right subreddit.
     */
    data class Page(val id: String, val title: String?, val media: List<Media>, val address: String, val copy: String?, val home: Link.Post?)

    private val JSON = ObjectMapper()
    // Without a browser User-Agent Reddit answers 403.
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private val POST = Regex("""^/(r|u|user)/([^/]+)/comments/([a-z0-9]+)""")
    private val SHORT = Regex("""^/(?:gallery|comments)/([a-z0-9]+)""")
    private val SHARE = Regex("""^/(?:r|u|user)/[^/]+/s/[A-Za-z0-9]+""")
    private val ID = Regex("""^/([a-z0-9]+)/?$""")
    /** On `i.redd.it` the name is the id, on `preview.redd.it` the title may stand before it. */
    private val PICTURE = Regex("""^https?://(?:[a-z]+\.)?(?:i|preview)\.redd\.it/(?:[^/?#]*-v0-)?([a-z0-9]+)\.(jpe?g|png|gif|webp)(?:[?#]|$)""")
    /** The second form is that of videos within a text. */
    private val VIDEO = Regex("""^https://(?:[a-z]+\.)?v\.redd\.it/(?:link/[^/]+/asset/)?([a-z0-9]+)(?:/|$)""")
    private val COPY = Regex("""^https://(?:[a-z]+\.)?external-preview\.redd\.it/""")
    private val DATA = Regex("""<shreddit-screenview-data\b[^>]*\bdata="([^"]*)"""")
    private val SRC = Regex("""\s(?:data-lazy-)?src="([^"]*)"""")
    private val POSTER = Regex("""\sposter="([^"]*)"""")
    /** The first is in the post's own page, the others in the embed page. */
    private val TITLES = listOf(Regex("""\spost-title="([^"]*)""""), Regex("""<h1\b[^>]*>([^<]*)</h1>"""), Regex("""<shreddit-embed-title\b[^>]*>([^<]*)<"""))
    private val PERMALINK = Regex("""/(?:r|user)/[^/"?]+/comments/[a-z0-9]+""")

    /** Null for anything that is not a Reddit post, share link, video or picture. */
    fun classify(url: String): Link? {
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path.orEmpty()
        if (host == "v.redd.it") return ID.find(path)?.let { Link.Video(it.groupValues[1]) }
        if (host == "redd.it") return ID.find(path)?.let { Link.Short(it.groupValues[1]) }
        if (host.endsWith(".redd.it")) return picture(url)
        if (host != "reddit.com" && !host.endsWith(".reddit.com")) return null
        if (path == "/media") return uri.query?.substringAfter("url=", "")?.let(::picture)
        POST.find(path)?.let {
            val (kind, name, id) = it.destructured
            return Link.Post(if (kind == "r") name else "u_$name", id)
        }
        SHORT.find(path)?.let { return Link.Short(it.groupValues[1]) }
        return if (SHARE.containsMatchIn(path)) Link.Share(url) else null
    }

    private fun picture(url: String) = PICTURE.find(url)?.destructured?.let { (id, extension) -> Link.Picture(id, extension) }

    fun embedUrl(post: Link.Post) = "https://embed.reddit.com/r/${post.subreddit}/comments/${post.id}/"
    fun postUrl(post: Link.Post) = "https://www.reddit.com/r/${post.subreddit}/comments/${post.id}/"
    fun manifestUrl(videoId: String) = "https://v.redd.it/$videoId/DASHPlaylist.mpd"
    /** The picture as it was uploaded; the addresses in the pages are of smaller copies. */
    fun pictureUrl(id: String, extension: String) = "https://i.redd.it/$id.$extension"

    /** Reads the embed page, or the post's own as [RedditWebView] gives it. Null when it does not name the post, as when Reddit blocks. */
    fun parse(html: String): Page? {
        val post = DATA.find(html)?.let { runCatching { JSON.readTree(unescapeHtml(it.groupValues[1]))["post"] }.getOrNull() } ?: return null
        val id = post["id"]?.asText()?.removePrefix("t3_") ?: return null
        val address = post["url"]?.asText().orEmpty()
        if (address.isEmpty() || !post.has("type")) return null
        val sources = SRC.findAll(html).map { it.range.first to unescapeHtml(it.groupValues[1]) }.toList()
        val copy = sources.firstOrNull { (_, url) -> COPY.containsMatchIn(url) }?.second
        // A video's preview picture has the video's id and comes after it.
        val media = sources.mapNotNull { (at, url) ->
            val video = VIDEO.find(url)?.groupValues?.get(1)
            if (video != null) Media(video, null, POSTER.find(html.substring(at, html.indexOf('<', at).takeIf { it > 0 } ?: html.length))?.groupValues?.get(1)?.let(::unescapeHtml))
            else picture(url)?.let { Media(it.id, it.extension, url) }
        }.distinctBy { it.id }
        return Page(
            id = id,
            title = TITLES.firstNotNullOfOrNull { it.find(html) }?.groupValues?.get(1)?.trim()?.let(::unescapeHtml)?.ifEmpty { null },
            media = media.ifEmpty { listOfNotNull(classify(address)?.let { media(it, copy) }) },
            address = address,
            copy = copy,
            home = PERMALINK.findAll(html).firstNotNullOfOrNull { link -> (classify("https://www.reddit.com${link.value}") as? Link.Post)?.takeIf { it.id == id } },
        )
    }

    /** Null for a link to a post. */
    fun media(link: Link, thumbnail: String? = null): Media? = when (link) {
        is Link.Video -> Media(link.id, null, thumbnail)
        is Link.Picture -> Media(link.id, link.extension, thumbnail)
        else -> null
    }

    /** Blocking. The post that [link] leads to; null when it leads to none. */
    fun post(link: Link): Link.Post? = when (link) {
        is Link.Post -> link
        is Link.Share -> resolveShare(link)
        // Reddit shows a post only under its subreddit, but under any other it still tells the right one.
        is Link.Short -> fetchEmbed(Link.Post("x", link.id))?.home
        is Link.Video, is Link.Picture -> null
    }

    /** The share link's redirect target, if it is a post; Reddit sends no challenge here. */
    private fun resolveShare(share: Link.Share): Link.Post? {
        val conn = open(share.url).apply { instanceFollowRedirects = false }
        try {
            val location = conn.getHeaderField("Location")?.takeIf { conn.responseCode in 300..399 } ?: return null
            return classify(URL(URL(share.url), location).toString()) as? Link.Post
        } finally {
            conn.disconnect()
        }
    }

    /** Blocking. Null when the page does not name the post; the caller may try the WebView. */
    fun fetchEmbed(post: Link.Post): Page? {
        val conn = open(embedUrl(post))
        try {
            if (conn.responseCode != 200) throw IOException("Reddit embed answered ${conn.responseCode}")
            return parse(conn.inputStream.bufferedReader().readText())
        } finally {
            conn.disconnect()
        }
    }

    /** Blocking. Whether another server still has the picture at [url]. */
    fun isThere(url: String): Boolean = runCatching {
        // Asks as `Photos` does later, so that both get the same answer.
        val conn = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 10_000 }
        try {
            // Imgur sends a picture that says so in place of one that is gone.
            conn.responseCode == 200 && conn.contentType.orEmpty().startsWith("image/") && !conn.url.path.endsWith("/removed.png")
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 15_000
        setRequestProperty("User-Agent", USER_AGENT)
    }
}
