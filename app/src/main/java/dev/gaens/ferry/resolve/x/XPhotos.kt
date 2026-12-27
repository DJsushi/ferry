package dev.gaens.ferry.resolve.x

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.resolve.Listing
import dev.gaens.ferry.resolve.MediaItem
import kotlin.io.encoding.Base64

/**
 * The photos of an X post. yt-dlp leaves them out, but with [OPTIONS] it also prints the pages it
 * reads, in Base64, and the post's own data is one of them.
 */
object XPhotos {
    val OPTIONS = listOf("--no-quiet", "--dump-pages")
    val SITES = setOf("x.com", "twitter.com")
    private val JSON = ObjectMapper()

    /** The post's photos and videos in its own order; [items] as they are when it has no photos. */
    fun add(out: String, items: List<MediaItem>, site: String): List<MediaItem> {
        val post = post(out) ?: return items
        val media = post.at("/legacy/extended_entities/media").toList()
        if (media.none { it.isPhoto() }) return items
        val author = post.at("/core/user_results/result/legacy/name").asText().ifEmpty { post.at("/core/user_results/result/core/name").asText() }
        val title = title(author, post.at("/legacy/full_text").asText(), site)
        // Without a video in the post yt-dlp follows a link in its text, which is not what was shared.
        val videos = items.filter { it.id.startsWith("twitter ") }
            .map { it.copy(info = it.info.copy(title = title), post = title) }.toMutableList() // yt-dlp's own title differs a little
        return media.mapNotNull { m ->
            val id = "twitter ${m["id_str"]?.asText()}"
            val address = m["media_url_https"]?.asText()
            when {
                !m.isPhoto() -> (videos.find { it.id == id } ?: videos.firstOrNull())?.also { videos.remove(it) }
                address == null -> null
                else -> Listing.photo(id, "$address?name=orig", "$address?name=small", title, site, title)
            }
        } + videos
    }

    /** Without the links to its photos, with which the text of a post ends. */
    internal fun title(author: String, text: String, site: String) =
        listOf(author, text.replace(LINK, "").replace(SPACE, " ").trim()).filter { it.isNotEmpty() }.joinToString(" - ").ifEmpty { site }

    /** Whether X keeps the post from visitors without a login because of its content. yt-dlp takes it for a post without a video. */
    fun hidden(out: String) = results(out).any { it["__typename"]?.asText() == "TweetTombstone" }

    private fun results(out: String): Sequence<JsonNode> = out.lineSequence()
        .filter { it.isNotEmpty() && it[0] != '[' && it[0] != '{' }
        .mapNotNull { runCatching { JSON.readTree(Base64.decode(it.trim())) }.getOrNull() }
        .map { it.at("/data/tweetResult/result") }

    private fun post(out: String): JsonNode? = results(out)
        .map { if (it.has("tweet")) it["tweet"] else it } // posts with a visibility notice are wrapped once more
        .firstOrNull { it.at("/legacy/extended_entities/media").size() > 0 }

    private fun JsonNode.isPhoto() = get("type")?.asText() == "photo"
    private val LINK = Regex("""https://t\.co/\S+""")
    private val SPACE = Regex("""\s+""")
}
