package dev.gaens.ferry.engine

/** A yt-dlp failure, classified from its error output. */
sealed interface EngineError {
    /** No extractor found media: the share-intake "This link isn't supported" case. */
    data object Unsupported : EngineError
    data class Other(val message: String) : EngineError

    companion object {
        fun from(stderr: String): EngineError = when {
            "ERROR: Unsupported URL:" in stderr -> Unsupported
            else -> Other(stderr.lineSequence().lastOrNull { it.startsWith("ERROR:") } ?: stderr.trim())
        }
    }
}
