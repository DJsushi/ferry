package dev.gaens.ferry.resolve.instagram

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.Answer
import dev.gaens.ferry.resolve.PageScripts
import dev.gaens.ferry.resolve.Seen
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/** Reads the photos and videos of a post or a story from the data that Instagram's own page holds. */
object InstagramPage {
    /** The page's data comes with its source. */
    val SCRIPTS = PageScripts(
        look = """({ path: location.pathname, there: [...document.querySelectorAll('script[type="application/json"]')].some(s => s.textContent.includes('"image_versions2"')) })""",
        read = """({ path: location.pathname, scripts: [...document.querySelectorAll('script[type="application/json"]')].map(s => s.textContent) })""",
        settledMs = 3_000,
    )

    private val JSON = ObjectMapper()
    private val POST = Regex("""^https?://(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/(?:(?!share/)[^/?#]+/)?(p|tv|reels?)/([A-Za-z0-9_-]+)(?=[/?#]|$)""", RegexOption.IGNORE_CASE)
    /** A part of someone's story. "highlights" stands where the name does in links to those, which are something else. */
    private val STORY = Regex("""^https?://(?:www\.|m\.)?(?:instagram\.com|instagr\.am)/stories/(?!highlights/)([A-Za-z0-9._]+)/(\d+)(?=[/?#]|$)""", RegexOption.IGNORE_CASE)
    private val POST_PATH = Regex("""^/(?:[^/]+/)?(?:p|tv|reels?)/([A-Za-z0-9_-]+)/?$""")
    private val PROFILE_PATH = Regex("""^/([A-Za-z0-9._]+)/?$""")
    private val FILES = Regex("""^https://[^/?#]+\.(?:cdninstagram\.com|fbcdn\.net)/""")
    private const val ID_LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    /** True for a post, a reel or a story, the only links that Ferry reads with the account. */
    fun covers(url: String) = POST.containsMatchIn(url) || STORY.containsMatchIn(url)

    /** The `MediaItem.id` of the part of a story that [url] points at; null for other links. */
    fun part(url: String): String? = STORY.find(url)?.let { "Instagram ${idOf(it.groupValues[2])}" }

    /** True for an address on Instagram's file servers. */
    fun serves(url: String) = FILES.containsMatchIn(url)

    /** The page of the post or story; [url] is one that [covers] accepts. */
    fun address(url: String): String {
        STORY.find(url)?.destructured?.let { (name, number) -> return "https://www.instagram.com/stories/$name/$number/" }
        val (kind, code) = POST.find(url)!!.destructured
        return "https://www.instagram.com/${kind.lowercase().replace("reels", "reel")}/$code/"
    }

    /** [agent] is the user agent that got the page; the files are asked for with the same one. */
    fun read(url: String, seen: Seen, agent: String): Answer {
        val story = STORY.find(url)?.groupValues?.get(2)
        val id = if (story != null) idOf(story)!! else short(POST.find(url)!!.groupValues[2])
        val profile = PROFILE_PATH.find(seen.path)?.groupValues?.get(1)
        val stories = if (story != null) seen.scripts.mapNotNull(::stories) else emptyList()
        return when {
            seen.status == 429 -> Answer.Trouble
            seen.path.startsWith("/accounts/login") || !seen.signedIn -> Answer.SignedOut
            // Wherever the page is by now: it leaves a story that has ended.
            stories.isNotEmpty() -> stories.flatten().find { it["items"]?.any { part -> idOf(part.text("pk")) == id } == true }
                ?.let { Answer.Post(lines(it["items"].toList(), it, "Story", url, id, agent)) } ?: Answer.Gone
            if (story != null) seen.path.trimEnd('/').endsWith("/$story") else POST_PATH.find(seen.path)?.let { short(it.groupValues[1]) } == id ->
                seen.scripts.firstNotNullOfOrNull { media(it, id) }?.let { post ->
                    val items = post["carousel_media"]?.takeIf { it.size() > 0 }?.toList()
                    Answer.Post(lines(items ?: listOf(post), post, "Post", url, id, agent))
                } ?: Answer.Unreadable
            // Instagram leads to the owner's profile where the account cannot see the post. Only the page's own data tells a profile from a warning at an address of one word.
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

    /** The people whose stories the page holds, each with the parts as `items`; null when it says nothing of stories. */
    private fun stories(script: String): List<JsonNode>? {
        if ("reels_media" !in script) return null
        return runCatching { JSON.readTree(script) }.getOrNull()?.findValue("reels_media")?.takeIf { it.isArray }?.toList()
    }

    /** What [post] holds, which is a "Post" or a "Story" as [kind] says. */
    private fun lines(items: List<JsonNode>, post: JsonNode, kind: String, url: String, id: String, agent: String): String {
        val owner = post["user"]?.text("username")
        val several = items.size > 1 || post["carousel_media"]?.isEmpty == false
        return items.mapIndexed { i, item ->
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
                put("timestamp", post["taken_at"] ?: item["taken_at"])
                if (several) {
                    put("playlist_title", "$kind by $owner")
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
