package dev.gaens.ferry.recent

import dev.gaens.ferry.media.MediaType
import dev.gaens.ferry.search.Search
import dev.gaens.ferry.share.ShareAction
import dev.gaens.ferry.share.SupportedApp

/** Each has a menu, from left to right. Choices of one kind widen what is found, those of different kinds narrow it. */
enum class Kind { SITE, TYPE, ACTION, FILE }

/** A filter. Its [value] is the name of a [MediaType] or a [ShareAction], or that of an app, which for a site without one is its address. */
data class Chip(val kind: Kind, val value: String)

val MISSING = Chip(Kind.FILE, "MISSING")
val CLEANED = Chip(Kind.FILE, "CLEANED")
val FAILURE = Chip(Kind.FILE, "FAILED")

/** From top to bottom. The sites follow. */
private val CHIPS = listOf(MediaType.VIDEO, MediaType.AUDIO, MediaType.PHOTO).map { Chip(Kind.TYPE, it.name) } +
    listOf(ShareAction.SEND, ShareAction.SAVE).map { Chip(Kind.ACTION, it.name) } + MISSING + CLEANED + FAILURE

/** These choices by their menus. */
fun List<Chip>.menus(): Map<Kind, List<Chip>> = groupBy { it.kind }.toSortedMap()

/** These choices, but those that were [held] stay in their places, or somebody would tick the wrong one. */
fun List<Chip>.after(held: List<Chip>?): List<Chip> = held.orEmpty() + (this - held.orEmpty().toSet())

/** What a chip says instead of its name, once there are [choices]. */
fun said(choices: List<String>): String? = if (choices.size > 2) "${choices[0]} +${choices.size - 1}" else choices.joinToString().ifEmpty { null }

/** The matched parts of the title of a file and of that of its post. */
data class Marks(val title: List<IntRange>, val post: List<IntRange>)

/** The rows of the list that a search left, also below their headers as in [parts]. A page, where [now] is null, has no headers. */
class Results(val rows: Map<String, List<Download>>, private val marks: Map<String, Marks>, now: Long?) {
    val parts: Map<out String?, List<Pair<String, List<Download>>>> = if (now == null) mapOf(null to rows.toList()) else rows.parts(now)

    /** What to mark in the title of the row with these [files]. */
    fun marks(files: List<Download>): List<IntRange> = marks[files[0].key]?.let { if (files.size == 1) it.title else it.post }.orEmpty()
}

/** Finds [files] by text and chips, on the [page] of their share only by what may differ there. Slow to create when there are thousands. */
class RecentSearch(private val files: List<Download>, private val page: Boolean = false) {
    private val apps = files.map { SupportedApp.of(it.site)?.label }
    private val search = Search(files.mapIndexed { i, it -> if (page) listOf(it.title, "", it.artist.orEmpty()) else listOf(it.title, it.post.orEmpty(), it.artist.orEmpty(), it.site, apps[i].orEmpty()) })
    /** All that each file fits. */
    private val chips = files.mapIndexed { i, it ->
        setOfNotNull(
            Chip(Kind.TYPE, it.choice.type.name), if (it.failed != null) FAILURE else Chip(Kind.ACTION, it.action.name), // nothing was sent or saved
            when (it.fate) { Fate.MISSING -> MISSING; Fate.CLEANED -> CLEANED; else -> null }, Chip(Kind.SITE, apps[i] ?: it.site),
        )
    }
    private val counts = chips.flatten().groupingBy { it }.eachCount()
    /** What the last text found, as results and numbers both ask for it. */
    @Volatile private var last: Pair<String, Map<Int, List<List<IntRange>>>>? = null

    /** Those that fit some files but not all, and the [chosen] ones, or nobody could take them back. */
    fun chips(chosen: Set<Chip>): List<Chip> {
        val sites = (counts.keys + chosen).filter { it.kind == Kind.SITE }.sortedWith(compareBy({ -(counts[it] ?: 0) }, { it.value.lowercase() }))
        return (CHIPS + sites).filter { it in chosen || (counts[it] ?: 0) in 1 until files.size }
    }

    private fun look(query: String) = (last?.takeIf { it.first == query } ?: (query to search.find(query)).also { last = it }).second

    /** How many files fit the text, each choice and those [chosen] in the other menus. What is missing fits none. */
    fun counts(query: String, chosen: Set<Chip>): Map<Chip, Int> {
        val kinds = chosen.groupBy { it.kind }
        return look(query).keys.flatMap { i ->
            val missed = kinds.filterValues { kind -> kind.none { it in chips[i] } }.keys
            chips[i].filter { (missed - it.kind).isEmpty() }
        }.groupingBy { it }.eachCount()
    }

    /** What fits the text and all kinds of [chosen] chips, by its [Download.key]. */
    fun find(query: String, chosen: Set<Chip>): Map<String, Marks> {
        val kinds = chosen.groupBy { it.kind }.values
        return look(query).filterKeys { i -> kinds.all { kind -> kind.any { it in chips[i] } } }
            .entries.associate { (i, parts) -> files[i].key to Marks(parts[0], parts[1]) }
    }

    fun results(query: String, chosen: Set<Chip>, grouped: Boolean, now: Long): Results {
        val found = find(query, chosen)
        if (page) return Results(rows(files, emptyList()).filterKeys { it in found }, found, null)
        return Results(rows(files.takeIf { !grouped }, files.groups()).only(found.keys), found, now)
    }
}

/** What is left of these rows, given by their keys, when only some files were [found]: a share as a whole or, if not all of its files were, these as rows of their own. */
fun Map<String, List<Download>>.only(found: Set<String>): Map<String, List<Download>> = flatMap { (key, files) ->
    val left = files.filter { it.key in found }
    if (left.size == files.size) listOf(key to files) else left.map { it.key to listOf(it) }
}.sortedByDescending { (_, files) -> files.used() }.toMap()
