package dev.gaens.ferry.media

import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo
import java.io.Serializable

/** One stream yt-dlp could fetch. [kbps] is 0 and [size] (bytes) null when unknown. */
data class Stream(
    val hasVideo: Boolean,
    val hasAudio: Boolean,
    val res: Int?,
    val videoCodec: String?,
    val audioCodec: String?,
    val kbps: Int,
    val size: Long?,
    val url: String?,
) : Serializable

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
    /** Seconds; null when the site does not say. */
    val duration: Int? = null,
    /** In yt-dlp's order, worst first. */
    val streams: List<Stream> = emptyList(),
    /** A photo; its only stream is the picture. */
    val photo: Boolean = false,
    /** Only a part of a SoundCloud track, which it keeps for its own subscribers. */
    val preview: Boolean = false,
    /** Where a list tells it. */
    val artist: String? = null,
) : Serializable {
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
                duration = info.duration.takeIf { it > 0 },
                streams = formats.map {
                    Stream(
                        hasVideo = it.hasVideo(),
                        // A null codec is unknown, not absent: only "none" says there is no sound.
                        hasAudio = it.acodec != "none",
                        res = it.res(),
                        videoCodec = it.vcodec,
                        audioCodec = it.acodec,
                        kbps = it.tbr,
                        size = it.fileSize.takeIf { n -> n > 0 } ?: it.fileSizeApproximate.takeIf { n -> n > 0 },
                        url = it.url,
                    )
                },
                preview = info.extractor == "soundcloud" && formats.isNotEmpty() && formats.all { it.formatId?.endsWith("_preview") == true },
            )
        }

        // yt-dlp's default acodec preference, which ranks above bitrate when it picks `ba`.
        private val AUDIO_PREFERENCE = listOf("flac", "alac", "wav", "opus", "vorbis", "aac", "mp4a", "mp3")
        private fun audioRank(codec: String?): Int =
            AUDIO_PREFERENCE.indexOfFirst { codec.orEmpty().startsWith(it) }.let { if (it < 0) -99 else -it }

        private fun String?.isCodec() = this != null && this != "none"

        // A null vcodec is unknown too: Instagram's progressive formats have one, and some of Facebook's, which do not even tell a height.
        private fun VideoFormat.hasVideo() = vcodec.isCodec() || (vcodec == null && (height > 0 || ext == "mp4"))

        private fun VideoFormat.res(): Int? = when {
            width > 0 && height > 0 -> minOf(width, height)
            height > 0 -> height
            else -> null
        }
    }
}
