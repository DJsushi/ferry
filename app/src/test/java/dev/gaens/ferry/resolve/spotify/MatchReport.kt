package dev.gaens.ferry.resolve.spotify

import java.io.File
import org.junit.Test

/** Not a check: writes every tuning track's candidates and scores to build/match-report.txt. */
class MatchReport {
    @Test fun report() {
        val names = javaClass.getResource("/matching/tracks.txt")!!.readText().lines().filter { it.isNotBlank() }.map { it.split(" ")[0] }
        val out = StringBuilder()
        for (name in names) {
            val track = SpotifyTrack.parse(javaClass.getResource("/matching/$name.spotify.html")!!.readText())!!
            val songs = YtMusic.parse(javaClass.getResource("/matching/$name.ytmusic.json")!!.readText())
            out.appendLine("== $name: ${track.artists} - ${track.title} (${track.durationSeconds} s) -> picks ${Match.best(track, songs)?.videoId}")
            songs.take(8).forEach { out.appendLine("  ${Match.score(track, it).toString().padStart(3)}  ${it.videoId}  ${it.durationSeconds}s  ${it.artists} - ${it.title} [${it.album}]") }
        }
        File("build/match-report.txt").writeText(out.toString())
    }
}
