package dev.gaens.ferry.resolve.youtube

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.BadAnswer
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.resolve.ShareFailure
import dev.gaens.ferry.resolve.askTwice
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Posts on YouTube, which hold photos or a video. yt-dlp does not know them, so Ferry reads their page. */
object YouTubePost {
    private val JSON = ObjectMapper()
    private val POST = Regex("""^https?://(?:www\.|m\.)?youtube\.com/post/([\w-]+)""", RegexOption.IGNORE_CASE)
    private const val DATA = "ytInitialData = "

    fun covers(url: String) = POST.containsMatchIn(url)

    /** The same for every share of the post at [url], without what the app adds. */
    fun address(url: String) = "https://www.youtube.com/post/${id(url)}"

    private fun id(url: String) = POST.find(url)!!.groupValues[1]

    /** The items of the post at [url]. [page] gives the page at an address, or null when there is none, and [video] reads the link to a video. */
    suspend fun read(url: String, site: String, page: (address: String) -> String?, video: suspend (url: String) -> MediaItem): List<MediaItem> {
        val html = try {
            askTwice { page(address(url)) }
        } catch (e: BadAnswer) {
            throw ShareFailure(R.string.page_unreadable, e)
        } ?: throw ShareFailure(R.string.content_unavailable)
        val post = post(html, id(url)) ?: throw ShareFailure(R.string.page_unreadable)
        val held = post["backstageAttachment"]
        held?.path("videoRenderer")?.get("videoId")?.let { return listOf(video("https://www.youtube.com/watch?v=${it.asText()}")) }
        val pictures = held?.findValues("backstageImageRenderer").orEmpty().mapNotNull { it.findValue("url")?.asText() }
        if (pictures.isEmpty()) throw ShareFailure(R.string.link_not_supported)
        val title = text(post["contentText"]).lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.take(200) ?: text(post["authorText"])
        return pictures.map {
            val picture = it.substringBefore('=') // what follows is the size and how it is cropped
            Listing.photo(picture, "$picture=s0", "$picture=s512", title, site, title.takeIf { pictures.size > 1 })
        }
    }

    /** The post with this [id] in its page. Null when it is not there, as when YouTube asks something first. */
    private fun post(html: String, id: String): JsonNode? {
        val start = html.indexOf(DATA).takeIf { it >= 0 } ?: return null
        // Jackson stops at the end of the object and does not mind the page after it.
        val data = runCatching { JSON.readTree(html.substring(start + DATA.length)) }.getOrNull() ?: return null
        return data.findValues("backstagePostRenderer").find { it["postId"]?.asText() == id }
    }

    private fun text(node: JsonNode?) = node?.get("runs")?.joinToString("") { it["text"]?.asText().orEmpty() }.orEmpty()

    /** Blocking. Null when there is no page at [address]. */
    fun fetch(address: String): String? {
        val conn = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            // A phone gets another page, and is asked for consent to cookies first. The cookie refuses them.
            setRequestProperty("User-Agent", "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
            setRequestProperty("Cookie", "SOCS=CAI")
        }
        try {
            return when (val code = conn.responseCode) {
                200 -> conn.inputStream.bufferedReader().readText()
                404, 410 -> null
                403, 429 -> throw ShareFailure(R.string.refused)
                in 400..499 -> throw BadAnswer("YouTube's post answered $code")
                else -> throw IOException("YouTube's post answered $code")
            }
        } finally {
            conn.disconnect()
        }
    }
}
