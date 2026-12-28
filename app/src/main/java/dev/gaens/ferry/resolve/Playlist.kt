package dev.gaens.ferry.resolve

import com.yausername.youtubedl_android.YoutubeDL

/** A playlist while yt-dlp prints it. It comes in parts: [details] completes each of them, and [report] gets it with all before it. */
class Playlist(private val url: String, private val site: String, private val details: (List<MediaItem>) -> List<MediaItem>, private val report: (List<MediaItem>) -> Unit) {
    private val ids = mutableSetOf<String>() // it may hold a video twice
    private val items = mutableListOf<MediaItem>()
    private var part = mutableListOf<MediaItem>()
    private var total = Listing.UNKNOWN
    val full get() = ids.size >= Listing.MAX_ITEMS

    /** One line of yt-dlp's output. */
    fun add(line: String) {
        if (full || !line.startsWith("{")) return
        val json = runCatching { YoutubeDL.objectMapper.readTree(line) }.getOrNull() ?: return
        total = json["playlist_count"]?.asInt() ?: Listing.UNKNOWN
        val item = Listing.item(json, url, site)
        if (!ids.add(item.id)) return
        part += if (item.listed) item.copy(total = total) else item
        if (part.size == PART) {
            complete()
            report(items.toList())
        }
    }

    /** All items, once yt-dlp has ended. If it did not come to the end of the list, they know how many there are. */
    fun end(complete: Boolean): List<MediaItem> {
        complete()
        val more = if (complete) full && (total == Listing.UNKNOWN || total > items.size) else total == Listing.UNKNOWN || total > items.size
        return if (more) items else items.map { it.copy(total = null) }
    }

    private fun complete() {
        items += details(part)
        part = mutableListOf()
    }

    private companion object {
        const val PART = 100
    }
}
