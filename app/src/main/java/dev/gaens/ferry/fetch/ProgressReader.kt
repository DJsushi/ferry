package dev.gaens.ferry.fetch

/** Turns yt-dlp's output lines into one overall percentage; null while there is nothing to count. */
class ProgressReader {
    private var streams = 1
    private var started = 0
    private var last: Int? = null

    fun percent(line: String): Int? {
        FORMATS.find(line)?.let { streams = it.groupValues[1].count { c -> c == '+' } + 1 }
        when {
            line.startsWith("[download] Destination:") -> started++
            line.startsWith("[download]") -> PERCENT.find(line)?.let {
                val done = (started - 1).coerceIn(0, streams - 1)
                last = (done * 100 + it.groupValues[1].toInt()) / streams
            }
            // Joining, converting and tagging come after the download and report no progress.
            line.startsWith("[") -> last = null
        }
        return last
    }

    private companion object {
        val FORMATS = Regex("""Downloading \d+ format\(s\): (\S+)""")
        val PERCENT = Regex("""^\[download]\s+(\d+)(?:\.\d+)?%""")
    }
}
