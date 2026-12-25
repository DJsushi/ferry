package dev.gaens.ferry.engine

import dev.gaens.ferry.R

/** A yt-dlp failure, classified from its error output. */
sealed interface EngineError {
    /** What the user reads when this ends a share. */
    val messageRes: Int
        get() = when (this) {
            Unsupported -> R.string.link_not_supported
            NoNetwork -> R.string.no_network
            LoginRequired -> R.string.login_required
            Unavailable -> R.string.content_unavailable
            BrokenExtractor -> R.string.broken_extractor
            is Other -> R.string.fetch_failed
        }

    /** No extractor found media: the share-intake "This link isn't supported" case. */
    data object Unsupported : EngineError
    data object NoNetwork : EngineError
    /** Private content, or a site that wants an account or cookies. */
    data object LoginRequired : EngineError
    /** Removed, deleted or never existed. */
    data object Unavailable : EngineError
    /** yt-dlp's own "please report this issue": the site changed; an engine update may fix it. */
    data object BrokenExtractor : EngineError
    data class Other(val message: String) : EngineError

    companion object {
        private val NO_NETWORK = listOf(
            "No address associated with hostname", "Network is unreachable",
            "Temporary failure in name resolution", "Failed to establish a new connection",
        )
        private val LOGIN = listOf("--cookies", "Sign in", "authentication", "login required", "Private video", "is private")
        private val UNAVAILABLE = listOf("unavailable", "not available", "HTTP Error 404", "HTTP Error 410", "has been removed", "does not exist")

        fun from(stderr: String): EngineError {
            // The warnings above it mention retries and the outdated-version notice; only the error counts.
            val error = stderr.lineSequence().lastOrNull { it.startsWith("ERROR:") } ?: stderr.trim()
            fun has(words: List<String>) = words.any { error.contains(it, ignoreCase = true) }
            return when {
                "Unsupported URL:" in error -> Unsupported
                has(NO_NETWORK) -> NoNetwork
                // Before the broken extractor: Instagram's login error also says "please report this issue".
                has(LOGIN) -> LoginRequired
                "please report this issue" in error -> BrokenExtractor
                has(UNAVAILABLE) -> Unavailable
                else -> Other(error)
            }
        }
    }
}
