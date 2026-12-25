package dev.gaens.ferry.media

enum class MediaType { AUDIO, VIDEO, PHOTO }

/** "Original" keeps the source's own container and codec without converting. */
enum class Format { MP3, MP4, ORIGINAL }

sealed interface Quality {
    data object Best : Quality
    /** Video, counted on the smaller side as yt-dlp's `res` does. */
    data class Height(val px: Int) : Quality
    /** Audio, kbit/s. */
    data class Bitrate(val kbps: Int) : Quality
}

data class Choice(val type: MediaType, val quality: Quality, val format: Format) {
    /** One line for saved state, job input and site defaults, e.g. "VIDEO 720 MP4"; 0 is "Best". */
    fun encode(): String {
        val q = when (quality) { Quality.Best -> 0; is Quality.Height -> quality.px; is Quality.Bitrate -> quality.kbps }
        return "$type $q $format"
    }

    companion object {
        /** Null when [text] is not an encoded choice. */
        fun decode(text: String): Choice? = runCatching {
            val (type, q, format) = text.split(" ")
            val mediaType = MediaType.valueOf(type)
            val quality = when (val n = q.toInt()) {
                0 -> Quality.Best
                else -> if (mediaType == MediaType.VIDEO) Quality.Height(n) else Quality.Bitrate(n)
            }
            Choice(mediaType, quality, Format.valueOf(format))
        }.getOrNull()
    }
}

/** What the sheet offers for one item, and what it preselects. */
data class Offer(val types: List<MediaType>, val initial: Choice, private val heights: List<Int>) {
    fun qualities(type: MediaType): List<Quality> = listOf(Quality.Best) + when (type) {
        MediaType.VIDEO -> heights.map { Quality.Height(it) }
        MediaType.AUDIO -> Options.BITRATES.map { Quality.Bitrate(it) }
        MediaType.PHOTO -> emptyList()
    }

    fun formats(type: MediaType): List<Format> = when (type) {
        MediaType.AUDIO -> listOf(Format.MP3, Format.ORIGINAL)
        MediaType.VIDEO -> listOf(Format.MP4, Format.ORIGINAL)
        MediaType.PHOTO -> listOf(Format.ORIGINAL)
    }
}

object Options {
    val HEIGHTS = listOf(1080, 720, 480)
    val BITRATES = listOf(320, 192, 128)

    /** Spotify audio comes from a matched song, so video makes no sense there. */
    private const val SPOTIFY = "open.spotify.com"
    private val MUSIC_SITES = setOf(SPOTIFY, "music.youtube.com")

    /** Photos are fetched as they are. */
    val PHOTO = Choice(MediaType.PHOTO, Quality.Best, Format.ORIGINAL)

    /** What one choice for all of [infos] can be; photos only count when there is nothing else. */
    fun offer(infos: List<MediaInfo>): Offer {
        val media = infos.filterNot { it.photo }.ifEmpty { return Offer(listOf(MediaType.PHOTO), PHOTO, emptyList()) }
        return offer(media.first().copy(hasVideo = media.any { it.hasVideo }, heights = media.flatMap { it.heights }.toSet()))
    }

    fun offer(info: MediaInfo): Offer {
        if (info.photo) return offer(listOf(info))
        val videoOffered = info.hasVideo && info.site != SPOTIFY
        val preferred = if (info.site in MUSIC_SITES || !videoOffered) MediaType.AUDIO else MediaType.VIDEO
        val types = if (videoOffered) listOf(preferred, if (preferred == MediaType.VIDEO) MediaType.AUDIO else MediaType.VIDEO) else listOf(MediaType.AUDIO)
        val top = info.heights.maxOrNull() ?: 0
        return Offer(types, defaultFor(preferred), HEIGHTS.filter { it <= top })
    }

    /** Everything the sheet could offer for a site, for editing a default without an item at hand. */
    fun offer(site: String): Offer =
        offer(MediaInfo(title = "", thumbnail = null, site = site, hasVideo = true, heights = HEIGHTS.toSet(), audioCodec = null, videoCodec = null))

    /**
     * A stored choice made to fit an item: the nearest lower quality it offers, and audio at its
     * best when it has no video.
     */
    fun fit(stored: Choice, info: MediaInfo): Choice {
        if (info.photo) return PHOTO
        val offer = offer(info)
        if (stored.type !in offer.types) {
            return defaultFor(MediaType.AUDIO).let { if (stored.format == Format.ORIGINAL) it.copy(format = Format.ORIGINAL) else it }
        }
        val height = (stored.quality as? Quality.Height)?.px ?: return stored
        // Highest first. None at all means the item is smaller than every height on offer: "Best" is its only one.
        val quality = offer.qualities(MediaType.VIDEO).filterIsInstance<Quality.Height>().firstOrNull { it.px <= height }
        return stored.copy(quality = quality ?: Quality.Best)
    }

    private val LOSSLESS = listOf("flac", "alac", "wav", "pcm")

    /**
     * True when the choice converts a lossy source again (MP3 from Opus, AAC or MP3). MP4 is a
     * remux (`--merge-output-format`), so it never re-encodes; an unknown codec gets no notice.
     */
    fun losesQuality(info: MediaInfo, choice: Choice): Boolean {
        if (choice.format != Format.MP3) return false
        val codec = info.audioCodec ?: return false
        return LOSSLESS.none { codec.startsWith(it) }
    }

    fun defaultFor(type: MediaType) =
        Choice(type, Quality.Best, if (type == MediaType.AUDIO) Format.MP3 else Format.MP4)
}
