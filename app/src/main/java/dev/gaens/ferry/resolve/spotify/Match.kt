package dev.gaens.ferry.resolve.spotify

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Picks the YouTube Music song that is the Spotify track, the way spotDL scores results. */
object Match {
    // Starting values from design.md; tuned against real tracks in task 4.4.
    const val MIN_SCORE = 70
    private const val TOLERANCE_SECONDS = 7.0
    private const val TOLERANCE_SHARE = 0.05
    private const val TITLE_WEIGHT = 0.5
    private const val ARTIST_WEIGHT = 0.3
    private const val DURATION_WEIGHT = 0.2
    private const val SAME_ARTIST = 0.85

    /**
     * The highest-scoring result within the duration tolerance and by at least one of the
     * track's artists, or null below [MIN_SCORE].
     */
    fun best(track: SpotifyTrack, results: List<YtMusicSong>): YtMusicSong? =
        results.filter { abs(it.durationSeconds - track.durationSeconds) <= tolerance(track) }
            .filter { artistShare(track, it) > 0 }
            .map { it to score(track, it) }
            .filter { it.second >= MIN_SCORE }
            .maxByOrNull { it.second }?.first

    /** What Ferry searches YouTube Music for: the track's artists, then its title. */
    fun query(track: SpotifyTrack) = (track.artists + track.title).joinToString(" ")

    /** 0..100: title similarity, share of the track's artists found, closeness of duration. */
    fun score(track: SpotifyTrack, song: YtMusicSong): Int {
        val title = titleSimilarity(track.title, song.title)
        val artists = artistShare(track, song)
        val duration = (1 - abs(song.durationSeconds - track.durationSeconds) / tolerance(track)).coerceAtLeast(0.0)
        return (100 * (TITLE_WEIGHT * title + ARTIST_WEIGHT * artists + DURATION_WEIGHT * duration)).roundToInt()
    }

    /** Share of the track's artists found among the song's, allowing "Eagles" in "The Eagles". */
    private fun artistShare(track: SpotifyTrack, song: YtMusicSong): Double {
        val songArtists = song.artists.map(::normalize)
        return track.artists.map(::normalize).count { a ->
            songArtists.any { s -> similarity(a, s) >= SAME_ARTIST || " $s ".contains(" $a ") }
        }.toDouble() / max(track.artists.size, 1)
    }

    // A different recording or arrangement: never the same song, however close the words.
    private val VERSION_WORDS = setOf("live", "remix", "mix", "acoustic", "instrumental", "karaoke", "cover", "sped", "slowed", "nightcore")
    private val BRACKETS = Regex("""\s*[(\[][^)\]]*[)\]]""")

    /**
     * Best similarity between the titles' forms (whole, without brackets, the parts around
     * " - "), so "紅蓮華 - Gurenge" matches "紅蓮華" and "Hotel California - Live On MTV" matches
     * "Hotel California (Live)". 0 when only one title names a version such as live or remix.
     */
    private fun titleSimilarity(trackTitle: String, songTitle: String): Double {
        fun words(t: String) = normalize(t).split(" ").filter { it in VERSION_WORDS }.toSet()
        if (words(trackTitle) != words(songTitle)) return 0.0
        fun forms(t: String, allParts: Boolean): Set<String> {
            val parts = t.split(" - ").let { if (allParts) it else it.take(1) }
            return (listOf(t) + parts).flatMap { listOf(normalize(it), normalize(BRACKETS.replace(it, ""))) }
                .filter { it.isNotEmpty() }.toSet()
        }
        // Only the song's side may match on a later part: Spotify's later parts are version notes.
        return forms(trackTitle, allParts = false).maxOf { a -> forms(songTitle, allParts = true).maxOf { b -> similarity(a, b) } }
    }

    private fun tolerance(track: SpotifyTrack) = max(TOLERANCE_SECONDS, TOLERANCE_SHARE * track.durationSeconds)

    private val FEATURING = Regex("""\s*[(\[]\s*(feat\.?|ft\.?|featuring|with)\s[^)\]]*[)\]]|\s+(feat\.?|ft\.?|featuring)\s.*$""", RegexOption.IGNORE_CASE)
    private val MARKS = Regex("""\p{Mn}+""")
    private val NOT_WORD = Regex("""[^\p{L}\p{N}]+""")

    /** Lower case, no accents, no "(feat. X)" (the artists cover it), punctuation as spaces. */
    fun normalize(s: String): String {
        val plain = MARKS.replace(Normalizer.normalize(FEATURING.replace(s, ""), Normalizer.Form.NFKD), "")
        return NOT_WORD.replace(plain.lowercase(), " ").trim()
    }

    /** 1 - Levenshtein distance / longer length. */
    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var prev = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val cur = IntArray(b.length + 1).also { it[0] = i + 1 }
            for (j in b.indices) cur[j + 1] = minOf(prev[j + 1] + 1, cur[j] + 1, prev[j] + if (a[i] == b[j]) 0 else 1)
            prev = cur
        }
        return 1 - prev[b.length].toDouble() / max(a.length, b.length)
    }
}
