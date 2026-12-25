package dev.gaens.ferry.fetch

import androidx.work.Data
import androidx.work.workDataOf
import com.fasterxml.jackson.databind.ObjectMapper
import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.resolve.MediaItem
import dev.gaens.ferry.share.ShareAction

/**
 * One item to fetch: the URL yt-dlp gets, and what Ferry knows better than yt-dlp does. A null
 * [cover], [artist], [album] or [year] leaves the source's own.
 */
data class FetchTarget(
    val url: String,
    val title: String,
    val cover: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val year: Int? = null,
) {
    /**
     * Input for `--load-info-json`: yt-dlp reads the URL as usual, then lets these fields win. The
     * `meta_` fields are the ones its tagger prefers.
     */
    fun infoJson(): String = ObjectMapper().writeValueAsString(buildMap {
        put("_type", "url_transparent")
        put("url", url)
        put("title", title)
        put("meta_title", title)
        artist?.let { put("meta_artist", it) }
        album?.let { put("meta_album", it) }
        year?.let { put("meta_date", it.toString()) }
        cover?.let { put("thumbnails", listOf(mapOf("url" to it))) }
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
            )
        }
    }
}

/** A confirmed share, as the job's input. */
data class FetchRequest(val action: ShareAction, val choice: Choice, val target: FetchTarget) {
    fun toData(): Data = workDataOf(
        "action" to action.name,
        "choice" to choice.encode(),
        "url" to target.url,
        "title" to target.title,
        "cover" to target.cover,
        "artist" to target.artist,
        "album" to target.album,
        "year" to (target.year ?: 0),
    )

    companion object {
        fun from(data: Data) = FetchRequest(
            action = ShareAction.valueOf(data.getString("action")!!),
            choice = Choice.decode(data.getString("choice")!!)!!,
            target = FetchTarget(
                url = data.getString("url")!!,
                title = data.getString("title")!!,
                cover = data.getString("cover"),
                artist = data.getString("artist"),
                album = data.getString("album"),
                year = data.getInt("year", 0).takeIf { it != 0 },
            ),
        )
    }
}
