package dev.gaens.ferry

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** A Spotify track as its public page describes it; no account or API key needed. */
data class SpotifyTrack(
    val title: String,
    val artists: List<String>,
    val album: String?,
    val releaseDate: String?,
    val durationSeconds: Int,
    val coverUrl: String?,
) {
    val year: Int? get() = releaseDate?.take(4)?.toIntOrNull()

    companion object {
        private val META = Regex("""<meta\s[^>]*>""")
        private fun attr(tag: String, name: String) =
            Regex("""\b$name="([^"]*)"""").find(tag)?.groupValues?.get(1)?.let(::unescapeHtml)

        /** Null when the page lacks the title or the duration: "could not read the Spotify track". */
        fun parse(html: String): SpotifyTrack? {
            val meta = META.findAll(html).mapNotNull { m ->
                val key = attr(m.value, "property") ?: attr(m.value, "name") ?: return@mapNotNull null
                attr(m.value, "content")?.let { key to it }
            }.toList()
            fun one(key: String) = meta.firstOrNull { it.first == key }?.second

            val title = one("og:title")?.takeIf { it.isNotBlank() } ?: return null
            val duration = one("music:duration")?.toIntOrNull() ?: return null
            // "Artist, Artist · Album · Song · 1987"; the album may itself contain " · ".
            val parts = one("og:description")?.split(" · ").orEmpty()
            val artistText = one("music:musician_description") ?: parts.firstOrNull().orEmpty()
            // Names are comma-joined, but one music:musician tag exists per artist.
            val artistCount = meta.count { it.first == "music:musician" }
            val split = artistText.split(", ")
            return SpotifyTrack(
                title = title,
                artists = if (split.size == artistCount) split else listOf(artistText).filter { it.isNotBlank() },
                album = if (parts.size >= 4) parts.subList(1, parts.size - 2).joinToString(" · ") else null,
                releaseDate = one("music:release_date"),
                durationSeconds = duration,
                coverUrl = one("og:image"),
            )
        }

        /** Blocking; call off the main thread. */
        fun fetch(id: String): SpotifyTrack {
            val conn = URL("https://open.spotify.com/track/$id").openConnection() as HttpURLConnection
            try {
                conn.connectTimeout = 15_000
                conn.readTimeout = 15_000
                if (conn.responseCode != 200) throw IOException("Spotify answered ${conn.responseCode}")
                return parse(conn.inputStream.bufferedReader().readText())
                    ?: throw IOException("Spotify track page lacks title or duration")
            } finally {
                conn.disconnect()
            }
        }

    }
}

/** The entities that show up in the attribute and text values Ferry reads from web pages. */
internal fun unescapeHtml(s: String) = s.replace("&quot;", "\"").replace("&#x27;", "'").replace("&#39;", "'")
    .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
