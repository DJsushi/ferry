package dev.gaens.ferry.fetch

import androidx.work.Data
import androidx.work.workDataOf
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Options
import dev.gaens.ferry.media.SizeEstimate
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.share.ShareAction

/** How many items one share can fetch: 100 songs take a phone about 40 minutes, and Android lets a job run for six hours a day. */
const val MAX_PICKS = 100

/**
 * One item to fetch: the URL yt-dlp gets, and what Ferry knows better than yt-dlp does. A null
 * [cover], [artist], [album], [year] or [number] leaves the source's own.
 */
data class FetchTarget(
    val url: String,
    val title: String,
    val cover: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val year: Int? = null,
    /** `MediaItem.id` */
    val id: String = url,
    /** For Ferry's own list. */
    val thumbnail: String? = null,
    /** `MediaItem.index` */
    val index: Int = 1,
    /** `MediaItem.account` */
    val account: Boolean = false,
    /** Its place in the [album]. */
    val number: Int? = null,
) {
    /** Which song a Spotify link led to: the same for two ids whose files would come out the same. Null for all other links. */
    val song: String? get() = if (id.startsWith("spotify ")) listOf(url, title, artist, album, number).joinToString("\n") else null

    /**
     * Input for `--load-info-json`. With [kept], what yt-dlp told when it read the item, it downloads
     * from that; otherwise it reads the URL as usual. Either way these fields win. The `meta_` fields
     * are the ones its tagger prefers.
     */
    fun infoJson(kept: JsonNode? = null): String = ObjectMapper().writeValueAsString(buildMap {
        if (kept == null) {
            put("_type", "url_transparent")
            put("url", url)
        } else {
            kept.fields().forEach { (name, value) -> put(name, value) }
            // With this address yt-dlp would read the page again by itself after a failure, without the title and tags below.
            (remove("webpage_url") as JsonNode?)?.let { put("meta_purl", it); put("meta_comment", it) }
        }
        put("title", title)
        put("meta_title", title)
        artist?.let { put("meta_artist", it) }
        album?.let { put("meta_album", it) }
        year?.let { put("meta_date", it.toString()) }
        number?.let { put("meta_track", it.toString()) }
        cover?.let { put("thumbnails", listOf(mapOf("url" to it, "http_headers" to mapOf("Accept" to "image/*")))) }
    })

    companion object {
        fun of(item: MediaItem): FetchTarget {
            val track = item.spotify
            return FetchTarget(
                url = item.url,
                title = track?.title ?: item.info.title,
                cover = track?.coverUrl ?: item.cover,
                artist = track?.artists?.joinToString(", ")?.ifEmpty { null },
                album = track?.album,
                year = track?.year,
                id = item.id,
                thumbnail = track?.coverUrl ?: item.info.thumbnail ?: item.cover,
                index = item.index,
                account = item.account,
                number = track?.number,
            )
        }
    }
}

/**
 * One share, as the job's input. [target] is null when a site default skipped the sheet: the job
 * then reads [link] itself and fits [choice] to what it finds. So it does with [picks], the hashes
 * of the picked `MediaItem.id`s where a link holds several: a job's input is limited to 10 KB.
 */
data class FetchRequest(
    val action: ShareAction,
    val choice: Choice,
    val link: String,
    val target: FetchTarget? = null,
    val picks: List<Int> = emptyList(),
    /** About how many bytes [target] will take, where that is known. */
    val size: Long? = null,
    /** The user agreed to use the account for this share, and its one page is not used yet. */
    val page: Boolean = false,
    /** For another try of failed or missing downloads, which are [picks] or the whole [link]: the `Download.job` of their share. Each keeps its own action and choice. */
    val retryOf: Int? = null,
) {
    fun toData(): Data = workDataOf(
        "action" to action.name,
        "choice" to choice.encode(),
        "link" to link,
        "url" to target?.url,
        "title" to target?.title,
        "cover" to target?.cover,
        "artist" to target?.artist,
        "album" to target?.album,
        "year" to (target?.year ?: 0),
        "id" to target?.id,
        "thumbnail" to target?.thumbnail,
        "index" to (target?.index ?: 1),
        "account" to (target?.account ?: false),
        "number" to (target?.number ?: 0),
        "picks" to picks.toIntArray(),
        "size" to (size ?: 0L),
        "page" to page,
        "retryOf" to retryOf,
    )

    companion object {
        /** [items] are all of the link's; the choice is fitted to each picked one. */
        fun of(action: ShareAction, choice: Choice, link: String, items: List<MediaItem>, picked: List<MediaItem>, page: Boolean = false) =
            if (items.size == 1) Options.fit(choice, items[0].info).let { FetchRequest(action, it, link, FetchTarget.of(items[0]), size = SizeEstimate.of(items[0].info, it), page = page) }
            else FetchRequest(action, choice, link, picks = picked.map { it.id.hashCode() }, page = page)

        fun from(data: Data) = FetchRequest(
            action = ShareAction.valueOf(data.getString("action")!!),
            choice = Choice.decode(data.getString("choice")!!)!!,
            link = data.getString("link")!!,
            target = data.getString("url")?.let { url ->
                FetchTarget(
                    url = url,
                    title = data.getString("title")!!,
                    cover = data.getString("cover"),
                    artist = data.getString("artist"),
                    album = data.getString("album"),
                    year = data.getInt("year", 0).takeIf { it != 0 },
                    id = data.getString("id") ?: url,
                    thumbnail = data.getString("thumbnail"),
                    index = data.getInt("index", 1),
                    account = data.getBoolean("account", false),
                    number = data.getInt("number", 0).takeIf { it != 0 },
                )
            },
            picks = data.getIntArray("picks")?.toList().orEmpty(),
            size = data.getLong("size", 0).takeIf { it > 0 },
            page = data.getBoolean("page", false),
            retryOf = data.keyValueMap["retryOf"] as Int?,
        )
    }
}
