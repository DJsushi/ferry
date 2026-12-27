package dev.gaens.ferry.resolve.instagram

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** Reads the photos and videos of a post from the data that Instagram's own page holds. */
object InstagramPage {
    /** Where the page ended, its data scripts, whether the login was still there, and the answer's status. */
    data class Seen(val path: String, val scripts: List<String>, val signedIn: Boolean, val status: Int = 200)

    sealed interface Answer {
        /** One line of JSON per item, as yt-dlp prints them. */
        data class Post(val lines: String) : Answer
        data object SignedOut : Answer
        /** Instagram leads to the owner's profile instead. */
        data object CannotSee : Answer
        /** The post's address, but not its data: Instagram changed the page. */
        data object Unreadable : Answer
        /** Any other page, such as a warning. The account must rest. */
        data object Trouble : Answer
    }

    private val JSON = ObjectMapper()
    private val POST = Regex("""^https?://(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/(?:(?!share/)[^/?#]+/)?(p|tv|reels?)/([A-Za-z0-9_-]+)(?=[/?#]|$)""", RegexOption.IGNORE_CASE)
    private val POST_PATH = Regex("""^/(?:[^/]+/)?(?:p|tv|reels?)/([A-Za-z0-9_-]+)/?$""")
    private val PROFILE_PATH = Regex("""^/([A-Za-z0-9._]+)/?$""")
    private val FILES = Regex("""^https://[^/?#]+\.(?:cdninstagram\.com|fbcdn\.net)/""")
    private const val ID_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    /** True for a post or reel, the only links that Ferry reads with the account. */
    fun covers(url: String) = POST.containsMatchIn(url)

    /** True for an address on Instagram's file servers. */
    fun serves(url: String) = FILES.containsMatchIn(url)

    /** The post's page; [url] is one that [covers] accepts. */
    fun address(url: String): String {
        val (kind, code) = POST.find(url)!!.destructured
        return "https://www.instagram.com/${kind.lowercase().replace("reels", "reel")}/$code/"
    }

    /** [agent] is the user agent that got the page; the files are asked for with the same one. */
    fun read(url: String, seen: Seen, agent: String): Answer {
        val id = short(POST.find(url)!!.groupValues[2])
        val profile = PROFILE_PATH.find(seen.path)?.groupValues?.get(1)
        return when {
            seen.status == 429 -> Answer.Trouble
            seen.path.startsWith("/accounts/login") || !seen.signedIn -> Answer.SignedOut
            POST_PATH.find(seen.path)?.let { short(it.groupValues[1]) } == id ->
                seen.scripts.firstNotNullOfOrNull { media(it, id) }?.let { Answer.Post(lines(it, url, id, agent)) } ?: Answer.Unreadable
            // Only the page's own data tells a profile from a warning at an address of one word.
            profile != null && seen.scripts.any { "\"username\":\"$profile\"" in it.replace("\": \"", "\":\"") } -> Answer.CannotSee
            else -> Answer.Trouble
        }
    }

    /** Links of private posts may have 28 letters more. */
    private fun short(code: String) = if (code.length > 28) code.dropLast(28) else code

    /** The letters in a post's address, from Instagram's number for it. */
    internal fun idOf(pk: String?): String? {
        var n = pk?.substringBefore('_')?.toBigIntegerOrNull() ?: return null
        val base = ID_LETTERS.length.toBigInteger()
        return buildString {
            while (n.signum() > 0) {
                append(ID_LETTERS[n.mod(base).toInt()])
                n /= base
            }
        }.reversed()
    }

    private fun media(script: String, id: String): JsonNode? {
        if ("image_versions2" !in script) return null
        val root = runCatching { JSON.readTree(script) }.getOrNull() ?: return null
        return root.findParents("image_versions2").firstOrNull { idOf(it.text("pk")) == id }
    }

    private fun lines(post: JsonNode, url: String, id: String, agent: String): String {
        val owner = post["user"]?.text("username")
        val items = post["carousel_media"]?.takeIf { it.size() > 0 }?.toList()
        return (items ?: listOf(post)).mapIndexed { i, item ->
            val pictures = item["image_versions2"]?.get("candidates")?.mapNotNull { it.text("url") }.orEmpty().reversed()
            JSON.writeValueAsString(buildMap {
                put("_type", "video")
                put("id", idOf(item.text("pk")) ?: "$id $i")
                put("extractor", "Instagram")
                put("extractor_key", "Instagram")
                put("webpage_url", url)
                put("title", "Video by $owner")
                put("channel", owner)
                put("uploader", post["user"]?.text("full_name"))
                put("description", post["caption"]?.text("text"))
                put("timestamp", post["taken_at"])
                if (items != null) {
                    put("playlist_title", "Post by $owner")
                    put("playlist_index", i + 1)
                    put("n_entries", items.size)
                }
                put("thumbnail", pictures.lastOrNull())
                put("thumbnails", pictures.map { mapOf("url" to it) })
                put("formats", formats(item))
                put("http_headers", mapOf("User-Agent" to agent, "Referer" to "https://www.instagram.com/"))
            })
        }.joinToString("\n")
    }

    /** Worst first, as yt-dlp lists them. */
    private fun formats(item: JsonNode): List<Map<String, Any?>> {
        val (sound, pictures) = item.text("video_dash_manifest")?.let(::streams).orEmpty().partition { it["vcodec"] == "none" }
        val whole = item["video_versions"]?.mapIndexedNotNull { i, it ->
            it.text("url")?.let { url ->
                mapOf("format_id" to "$i", "url" to url, "ext" to "mp4", "protocol" to "https", "width" to it["width"]?.intValue(), "height" to it["height"]?.intValue())
            }
        }.orEmpty()
        return sound + whole + pictures.sortedWith(compareBy({ minOf(it["width"] as Int, it["height"] as Int) }, { it["tbr"] as Double }))
    }

    /** The streams of a DASH manifest, each of them one file. */
    private fun streams(manifest: String): List<Map<String, Any?>> = runCatching {
        val all = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(manifest.trim().byteInputStream()).getElementsByTagName("Representation")
        (0 until all.length).map { all.item(it) as Element }.map {
            val picture = it.getAttribute("mimeType").startsWith("video/")
            val codecs = it.getAttribute("codecs")
            mapOf(
                "format_id" to "dash-${it.getAttribute("id")}",
                "url" to it.getElementsByTagName("BaseURL").item(0).textContent.trim(),
                "ext" to if (picture) "mp4" else "m4a",
                "container" to if (picture) "mp4_dash" else "m4a_dash",
                "protocol" to "https",
                "vcodec" to if (picture) codecs else "none",
                "acodec" to if (picture) "none" else codecs,
                "width" to it.getAttribute("width").toIntOrNull(),
                "height" to it.getAttribute("height").toIntOrNull(),
                "tbr" to it.getAttribute("bandwidth").toDouble() / 1000,
                "filesize" to it.getAttribute("FBContentLength").toLongOrNull(),
            )
        }.filter { it["vcodec"] == "none" || it["width"] != null && it["height"] != null }
    }.getOrDefault(emptyList()) // the whole files are still there

    private fun JsonNode.text(name: String) = get(name)?.takeUnless { it.isNull }?.asText()
}
