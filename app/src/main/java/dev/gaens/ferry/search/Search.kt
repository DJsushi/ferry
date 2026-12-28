package dev.gaens.ferry.search

import java.text.Normalizer

/** Finds [items], each of them so many texts, by what the user types. What was prepared [before] for some of them is not prepared again. */
class Search(items: List<List<String>>, before: Search? = null) {
    /** Many items share a site, a post or an artist. */
    private val texts: Map<String, Text> = items.flatten().toSet().associateWith { before?.texts?.get(it) ?: Text(it) }
    private val items = items.map { it.map(texts::getValue) }

    /** The found items by their index, in their order, with the matched parts of each text. Those with typos only when nothing matches exactly. */
    fun find(query: String): Map<Int, List<List<IntRange>>> {
        val words = Text(query).words.map { it.letters }
        return find(words, Text::exact).ifEmpty { find(words) { exact(it).ifEmpty { close(it) } } }
    }

    /** Each word may stand in another text. */
    private fun find(words: List<String>, look: Text.(String) -> List<IntRange>): Map<Int, List<List<IntRange>>> = buildMap {
        items.forEachIndexed { i, texts ->
            val hits = words.map { word -> texts.map { it.look(word) } }
            if (hits.all { hit -> hit.any { it.isNotEmpty() } }) put(i, texts.indices.map { text -> hits.flatMap { it[text] } })
        }
    }

    private class Word {
        var letters = ""
        /** Where each of the [letters] stands in the text; an "é" may take two chars there. */
        val places = mutableListOf<IntRange>()
        fun part(from: Int, until: Int) = places[from].first..places[until - 1].last
    }

    /** A text without case, accents and punctuation. */
    private class Text(text: String) {
        val words = mutableListOf<Word>()

        init {
            var word: Word? = null
            var at = 0
            while (at < text.length) {
                val end = text.offsetByCodePoints(at, 1)
                val char = text.substring(at, end)
                // These have no accents, and there may be thousands of texts.
                val ascii = text[at] < '\u0080'
                val letters = if (ascii) char.lowercase() else Normalizer.normalize(char, Normalizer.Form.NFKD).lowercase().replace(MARKS, "")
                when {
                    letters.isEmpty() -> word?.places?.let { if (it.isNotEmpty()) it[it.lastIndex] = it.last().first until end }
                    letters in APOSTROPHES -> {}
                    if (ascii) !text[at].isLetterOrDigit() else NOT_WORD.containsMatchIn(letters) -> word = null
                    else -> {
                        if (word == null) word = Word().also { words += it }
                        word.letters += letters
                        repeat(letters.length) { word.places += at until end }
                    }
                }
                at = end
            }
        }

        /** Where [typed] stands inside words. */
        fun exact(typed: String): List<IntRange> = words.mapNotNull { word ->
            word.letters.indexOf(typed).takeIf { it >= 0 }?.let { word.part(it, it + typed.length) }
        }

        /** The beginnings of words that are [typed] with a typo or two. */
        fun close(typed: String): List<IntRange> {
            val allowed = if (typed.length >= 8) 2 else if (typed.length >= 4) 1 else return emptyList()
            return words.mapNotNull { word ->
                val typos = typos(typed, word.letters)
                val best = (1..word.letters.length).minByOrNull { typos[it] * 100 - it } ?: return@mapNotNull null // the longest of equally good ones
                if (typos[best] <= allowed) word.part(0, best) else null
            }
        }
    }

    private companion object {
        val MARKS = Regex("""\p{Mn}+""")
        val NOT_WORD = Regex("""[^\p{L}\p{N}]""")
        val APOSTROPHES = setOf("'", "’")

        /** How many wrong, missing, extra or swapped letters lie between [typed] and each beginning of [word], by its length. */
        fun typos(typed: String, word: String): IntArray {
            val rows = Array(typed.length + 1) { IntArray(word.length + 1) }
            for (i in 0..typed.length) for (j in 0..word.length) rows[i][j] = when {
                i == 0 || j == 0 -> i + j
                typed[i - 1] == word[j - 1] -> rows[i - 1][j - 1]
                i > 1 && j > 1 && typed[i - 1] == word[j - 2] && typed[i - 2] == word[j - 1] -> 1 + minOf(rows[i - 1][j], rows[i][j - 1], minOf(rows[i - 1][j - 1], rows[i - 2][j - 2]))
                else -> 1 + minOf(rows[i - 1][j], rows[i][j - 1], rows[i - 1][j - 1])
            }
            return rows[typed.length]
        }
    }
}
