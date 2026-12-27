package dev.gaens.ferry.resolve

import com.fasterxml.jackson.databind.JsonNode
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.mapper.VideoInfo
import dev.gaens.ferry.media.MediaInfo
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.Stream

/** Reads what yt-dlp prints about a link with [OPTIONS]: one line of JSON per item. */
object Listing {
    /** Playlist videos come without formats, because reading each would take seconds. */
    val OPTIONS = listOf("--dump-json", "--flat-playlist", "--no-playlist", "--ignore-errors")
    // shortcut: a longer playlist ends here, load more on demand when someone needs it
    const val MAX_ITEMS = 300

    private val JSON = YoutubeDL.objectMapper
    /** Sites with sound only, for items whose formats are not known yet. */
    private val AUDIO_SITES = listOf("Soundcloud", "Bandcamp", "Audiomack", "Mixcloud")

    private val PHOTO_SITES = listOf("Instagram", "twitter")

    /** "Videos by @someone | " before what a caption is about. */
    private val CREDIT = Regex("""^\w+ by @[^|]*\|\s*(?=\S)""")

    /** "9.9K views · 339 reactions | " before a Facebook video's own title. */
    private val COUNTS = Regex("""^[\d.,]+[KMB]? (views?|reactions?)( · [\d.,]+[KMB]? reactions?)? \|\s*(?=\S)""")

    fun parse(out: String, url: String, site: String): List<MediaItem> = out.lineSequence()
        .filter { it.startsWith("{") }
        .map { item(JSON.readTree(it), url, site) }
        .distinctBy { it.id } // a playlist may hold a video twice
        .toList()

    private fun item(json: JsonNode, url: String, site: String): MediaItem {
        val pictures = json["thumbnails"]?.mapNotNull { it.text("url") }.orEmpty()
        val index = json["playlist_index"]?.asInt(1) ?: 1
        if (json.text("_type") in listOf("url", "url_transparent")) {
            val key = json.text("ie_key").orEmpty()
            val own = json.text("url") ?: url
            val info = MediaInfo(
                // SoundCloud's sets come without titles, but a track's address holds its name.
                title = json.text("title") ?: own.substringBefore('?').substringAfterLast('/').replace('-', ' ').takeIf { key == "Soundcloud" }.orEmpty(),
                thumbnail = json.text("thumbnail") ?: pictures.lastOrNull(), site = site,
                hasVideo = AUDIO_SITES.none { key.startsWith(it) }, heights = Options.HEIGHTS.toSet(), audioCodec = null, videoCodec = null,
                duration = json["duration"]?.asInt()?.takeIf { it > 0 },
            )
            return MediaItem(own, info, id = json.text("id")?.let { "${key.lowercase()} $it" } ?: own, post = json.text("playlist_title"), listed = true)
        }
        val video = JSON.treeToValue(json, VideoInfo::class.java)
        val id = itemId(url, video).let { if (it == url && index > 1) "$url $index" else it }
        val info = MediaInfo.from(video, site).let { if (video.extractor == "facebook") it.copy(title = it.title.replace(COUNTS, "")) else it }
        val post = postName(json)
        // Photos come as videos without formats, on Instagram and from X's page; the last picture is the photo itself.
        if (video.extractor in PHOTO_SITES && info.streams.isEmpty() && pictures.isNotEmpty()) {
            val title = if (video.extractor == "Instagram") info.title.replaceFirst("Video by", "Photo by") else info.title
            return photo(id, pictures.last(), info.thumbnail, title, site, post)
        }
        return MediaItem(url, info, id = id, index = index, post = post)
    }

    fun photo(id: String, url: String, thumbnail: String?, title: String, site: String, post: String?) = MediaItem(
        url,
        MediaInfo(title, thumbnail, site, hasVideo = false, heights = emptySet(), audioCodec = null, videoCodec = null, photo = true,
            streams = listOf(Stream(false, false, null, null, null, 0, null, url))),
        id = id, post = post,
    )

    /** On Instagram "account - caption", because the title there only says whose post it is. */
    private fun postName(json: JsonNode): String? {
        val title = json.text("playlist_title")
        if (title == null || json.text("extractor") != "Instagram") return title
        val account = json.text("channel") ?: return title
        val caption = json.text("description")?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() } ?: return title
        // Cut, because a job's data has little room and a caption may have thousands of letters.
        return "$account - ${caption.replace(CREDIT, "")}".take(200)
    }

    /** The generic extractor takes the id from the URL's end, which is the same for every Reddit video. */
    internal fun itemId(url: String, info: VideoInfo) =
        if (info.extractor == null || info.extractor == "generic" || info.id == null) url else "${info.extractor} ${info.id}"

    private fun JsonNode.text(name: String) = get(name)?.takeUnless { it.isNull }?.asText()
}
