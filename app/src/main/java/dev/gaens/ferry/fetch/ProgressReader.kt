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

/** The share of all [count] items that is done when item number [item] (from 0) is at [percent]; null while there is nothing to count. */
fun overallPercent(item: Int, percent: Int?, count: Int): Int? = if (count == 1) percent else (item * 100 + (percent ?: 0)) / count

/**
 * That share, which never goes back: while an item is looked up or converted, or tried again, it stays where it was. The user may
 * cancel some of the [count] items at the start, so each call tells how many are left.
 */
class OverallProgress(private val count: Int) {
    private var highest = 0
    fun percent(item: Int, percent: Int?, left: Int = count): Int? =
        overallPercent(item, if (count == 1) percent else percent ?: 0, left)?.let { maxOf(it, highest) }?.also { highest = it }
}
