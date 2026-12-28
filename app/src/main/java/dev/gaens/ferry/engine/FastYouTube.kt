package dev.gaens.ferry.engine

import dev.gaens.ferry.R
import dev.gaens.ferry.resolve.ShareFailure

/** A YouTube client that needs no script puzzle, which takes a phone about 30 s in the engine's small JavaScript runtime. */
private val FAST_CLIENT = listOf("--extractor-args", "youtube:player_client=visionos")
private val YOUTUBE = Regex("""^https?://([a-z0-9-]+\.)*(youtube\.com|youtu\.be)/""", RegexOption.IGNORE_CASE)

/**
 * Runs [block] with the yt-dlp options for the fast YouTube client, and once more without them when
 * that fails, so yt-dlp's own slower clients get their turn, but not to get around a refusal. Other sites ignore the options.
 */
suspend fun <T> fastYouTube(url: String, block: suspend (options: List<String>) -> T): T = try {
    block(FAST_CLIENT)
} catch (e: ShareFailure) {
    if (!YOUTUBE.containsMatchIn(url) || e.messageRes in listOf(R.string.no_network, R.string.refused)) throw e
    block(emptyList())
}
