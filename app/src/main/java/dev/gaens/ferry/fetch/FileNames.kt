package dev.gaens.ferry.fetch

/** File names for fetched items: readable, valid on every Android storage, never overwriting. */
object FileNames {
    /** Most Android file systems limit a name to 255 bytes. */
    private const val MAX_BYTES = 255
    private val NOT_ALLOWED = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

    /**
     * "Artist - Title.ext" when an artist is given and the title doesn't already start with it,
     * else "Title.ext"; " (2)", " (3)"… are added while [taken] says the name exists.
     */
    fun of(title: String, artist: String?, extension: String, taken: (String) -> Boolean): String {
        val t = clean(title)
        val a = artist?.let(::clean)?.ifEmpty { null }
        val base = when {
            t.isEmpty() -> a ?: "Ferry"
            a == null || t.startsWith(a, ignoreCase = true) -> t
            else -> "$a - $t"
        }
        var n = 1
        while (true) {
            val suffix = (if (n == 1) "" else " ($n)") + ".$extension"
            val name = cut(base, MAX_BYTES - suffix.toByteArray().size).trimEnd(' ', '.') + suffix
            if (!taken(name)) return name
            n++
        }
    }

    private fun clean(s: String) = NOT_ALLOWED.replace(s.trim(), "_").trim().trimEnd(' ', '.')

    /** The longest prefix of [s] that fits in [maxBytes] of UTF-8, whole characters only. */
    private fun cut(s: String, maxBytes: Int): String {
        var bytes = 0
        var end = 0
        while (end < s.length) {
            val next = s.offsetByCodePoints(end, 1)
            bytes += s.substring(end, next).toByteArray().size
            if (bytes > maxBytes) break
            end = next
        }
        return s.substring(0, end)
    }
}
