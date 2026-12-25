package dev.gaens.ferry.media

import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo

/**
 * What the sheet needs to know about one item, read from yt-dlp's `--dump-json`.
 *
 * [heights] are the video's smaller dimension, as yt-dlp's `res` sort key counts it, so a
 * 720x1280 reel is 720p. The codecs are those of the best audio and video streams: what
 * "Original" would keep and what a conversion would start from.
 */
data class MediaInfo(
    val title: String,
    val thumbnail: String?,
    val site: String,
    val hasVideo: Boolean,
    val heights: Set<Int>,
    val audioCodec: String?,
    val videoCodec: String?,
) {
    companion object {
        fun from(info: VideoInfo, site: String): MediaInfo {
            val formats = info.formats.orEmpty()
            val video = formats.filter { it.hasVideo() }
            val audio = formats.filter { it.acodec.isCodec() }
            return MediaInfo(
                title = info.title ?: info.fulltitle ?: info.id.orEmpty(),
                thumbnail = info.thumbnail,
                site = site,
                hasVideo = video.isNotEmpty() || info.height > 0,
                heights = video.mapNotNull { it.res() }.toSet(),
                // Audio-only streams first: the best muxed stream's audio is usually worse.
                audioCodec = (audio.filterNot { it.vcodec.isCodec() }.ifEmpty { audio })
                    .maxWithOrNull(compareBy({ audioRank(it.acodec) }, { it.abr }))?.acodec,
                videoCodec = video.filter { it.vcodec.isCodec() }
                    .maxWithOrNull(compareBy({ it.res() ?: 0 }, { it.tbr }))?.vcodec,
            )
        }

        // yt-dlp's default acodec preference, which ranks above bitrate when it picks `ba`.
        private val AUDIO_PREFERENCE = listOf("flac", "alac", "wav", "opus", "vorbis", "aac", "mp4a", "mp3")
        private fun audioRank(codec: String?): Int =
            AUDIO_PREFERENCE.indexOfFirst { codec.orEmpty().startsWith(it) }.let { if (it < 0) -99 else -it }

        private fun String?.isCodec() = this != null && this != "none"

        // Instagram's progressive formats have vcodec null but still carry video.
        private fun VideoFormat.hasVideo() = vcodec.isCodec() || (vcodec == null && height > 0)

        private fun VideoFormat.res(): Int? = when {
            width > 0 && height > 0 -> minOf(width, height)
            height > 0 -> height
            else -> null
        }
    }
}
