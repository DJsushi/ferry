package dev.gaens.ferry.fetch

import dev.gaens.ferry.media.Choice
import dev.gaens.ferry.media.Format
import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.media.Quality

/** The yt-dlp options for a sheet choice: format selection, conversion and tagging. */
object EngineArgs {
    fun of(choice: Choice): List<String> = when (choice.type) {
        MediaType.VIDEO -> video(choice)
        MediaType.AUDIO -> audio(choice)
        MediaType.PHOTO -> error("photos are fetched without the engine")
    }

    private fun video(choice: Choice): List<String> {
        val res = (choice.quality as? Quality.Height)?.let { "res:${it.px}" }
        return listOf("-f", "bv*+ba/b") + when (choice.format) {
            // H.264 + AAC first, so joining the streams is a remux and the file plays everywhere.
            Format.MP4 -> listOf("-S", "${res ?: "res"},vcodec:h264,acodec:m4a", "--merge-output-format", "mp4", "--remux-video", "mp4")
            else -> res?.let { listOf("-S", it) }.orEmpty()
        }
    }

    private fun audio(choice: Choice): List<String> {
        val kbps = (choice.quality as? Quality.Bitrate)?.kbps
        val convert = when (choice.format) {
            // 0 is yt-dlp's best VBR setting.
            Format.MP3 -> listOf("-x", "--audio-format", "mp3", "--audio-quality", kbps?.let { "${it}K" } ?: "0")
            // No conversion: the bitrate picks the source stream closest at or below it.
            else -> kbps?.let { listOf("-S", "abr:$it") }.orEmpty() + "-x"
        }
        return listOf("-f", "ba/b") + convert + listOf("--embed-metadata", "--embed-thumbnail")
    }
}
