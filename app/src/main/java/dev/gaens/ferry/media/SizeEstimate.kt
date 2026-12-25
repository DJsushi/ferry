package dev.gaens.ferry.media

/** About how large the file for a choice will be. */
object SizeEstimate {
    /** `--audio-quality 0` varies with the sound: 139 to 285 on four real files (see design.md). */
    private const val MP3_BEST_KBPS = 220

    /** Bytes, or null when the item gives too little to tell. */
    fun of(info: MediaInfo, choice: Choice): Long? {
        if (info.photo) return info.streams.firstOrNull()?.size
        val duration = duration(info)
        if (choice.format == Format.MP3) {
            val kbps = (choice.quality as? Quality.Bitrate)?.kbps ?: MP3_BEST_KBPS
            return duration?.let { (it * kbps * 1000 / 8).toLong() }
        }
        val picked = picks(info, choice).ifEmpty { return null }
        // Only the sound of a stream with a picture is kept, and its share of the size is unknown.
        if (choice.type == MediaType.AUDIO && picked.any { it.hasVideo }) return null
        return picked.sumOf { it.size ?: it.bytes(duration) ?: return null }
    }

    /** The streams whose size has to be asked for, so that every offered choice gets an estimate. */
    fun unknown(info: MediaInfo): List<Stream> {
        if (info.photo) return info.streams.filter { it.size == null }
        val offer = Options.offer(info)
        return offer.types
            .flatMap { type -> offer.qualities(type).flatMap { q -> offer.formats(type).map { Choice(type, q, it) } } }
            .filter { of(info, it) == null }
            .flatMap { picks(info, it) }
            .distinct()
            .filter { it.size == null }
    }

    /** The site's duration, or the one that a stream's size and bitrate give. */
    private fun duration(info: MediaInfo): Double? = info.duration?.toDouble()
        ?: info.streams.firstOrNull { it.size != null && it.kbps > 0 }?.let { it.size!! * 8.0 / 1000 / it.kbps }

    private fun Stream.bytes(duration: Double?): Long? =
        if (duration != null && kbps > 0) (duration * kbps * 1000 / 8).toLong() else null

    /** Predicts yt-dlp's pick for `EngineArgs`: `bv*+ba/b` or `ba/b`, with their `-S` options. */
    private fun picks(info: MediaInfo, choice: Choice): List<Stream> {
        val sound = info.streams.filter { it.hasAudio && !it.hasVideo }
        val mp4 = choice.format == Format.MP4
        if (choice.type == MediaType.AUDIO) {
            val limit = (choice.quality as? Quality.Bitrate)?.kbps?.toDouble()
            val all = sound.ifEmpty { info.streams }
            return listOfNotNull(if (limit == null) all.lastOrNull() else all.best(nearest(limit) { it.exactKbps(info.duration) }))
        }
        val limit = (choice.quality as? Quality.Height)?.px?.toDouble() ?: Double.MAX_VALUE
        val pictures = info.streams.filter { it.hasVideo }
        val picture = when {
            mp4 -> pictures.best(nearest(limit) { it.res?.toDouble() }.thenBy { videoRank(it.videoCodec) })
            choice.quality == Quality.Best -> pictures.lastOrNull()
            else -> pictures.best(nearest(limit) { it.res?.toDouble() })
        } ?: return emptyList()
        if (picture.hasAudio) return listOf(picture)
        return listOfNotNull(picture, if (mp4) sound.best(compareBy { it.audioCodec.orEmpty().startsWith("mp4a") }) else sound.lastOrNull())
    }

    /** Between equals yt-dlp takes the one it lists last. */
    private fun List<Stream>.best(order: Comparator<Stream>) = asReversed().maxWithOrNull(order)

    /** yt-dlp's `field:limit`: the highest value within the limit, else the lowest above it. */
    private fun nearest(limit: Double, value: (Stream) -> Double?): Comparator<Stream> =
        compareBy({ (value(it) ?: Double.MAX_VALUE) <= limit }, { s -> value(s)?.let { if (it <= limit) it else -it } ?: -Double.MAX_VALUE })

    /** The engine library cuts bitrates to whole numbers, and 128.9 must not count as within 128. */
    private fun Stream.exactKbps(duration: Int?): Double? =
        if (size != null && duration != null) size * 8.0 / 1000 / duration else kbps.toDouble().takeIf { it > 0 }

    // `vcodec:h264` puts H.264 first and then the codecs closest to it: H.265 (hev1, hvc1), VP9 (vp9, vp09).
    private val VIDEO_PREFERENCE = listOf("av01", "vp", "h")
    private fun videoRank(codec: String?) = when {
        codec.orEmpty().startsWith("avc") -> VIDEO_PREFERENCE.size
        else -> VIDEO_PREFERENCE.indexOfFirst { codec.orEmpty().startsWith(it) }
    }
}
