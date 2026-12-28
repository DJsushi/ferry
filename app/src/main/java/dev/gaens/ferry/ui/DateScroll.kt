package dev.gaens.ferry.ui

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/** At the small scale the list moves so many times the finger's way. */
private const val SMALL = 3f
/** How far inwards the finger is, in dp, when the medium and the large scale begin. */
private val BEGINS = listOf(51f, 95f)
/** They end further out, so that a finger that drifts sideways while it scrolls does not switch back and forth. */
private val ENDS = BEGINS.map { it - 24 }
/** How far from the edge the plate ends at each scale, in dp. */
private val PLATE = listOf(78f, 124f, 170f)

enum class ItemKind { HEADER, ROW, RUNNING }

/** A header or a row of a list that is scrolled by date. Rows without a date have no [time], nor do headers. */
class DateItem(val key: String, val kind: ItemKind, val time: Long? = null)

enum class Period { DAY, MONTH, YEAR }

/** Where a [period] begins in the list, with the [time] of its topmost row. With [newYear] it is the topmost one of its year. */
data class Start(val period: Period, val place: Int, val time: Long, val newYear: Boolean)

/** A [start] at the height [y] of the finger. */
data class Label(val start: Start, val y: Float)

/** Where the [items] of a list are, in pixels. All of one kind are equally high. */
class Places(val items: List<DateItem>, private val header: Int, private val row: Int, private val running: Int = row) {
    /** The place of each item, and of what follows the last one. */
    private val tops = items.runningFold(0) { top, item -> top + when (item.kind) { ItemKind.HEADER -> header; ItemKind.ROW -> row; ItemKind.RUNNING -> running } }.toIntArray()
    private val indexes by lazy { items.withIndex().associate { (index, item) -> item.key to index } }
    /** The date of each item: its own, or that of the next one that has any. */
    private val times = arrayOfNulls<Long>(items.size).also { times ->
        for (index in items.indices.reversed()) times[index] = items[index].time ?: times.getOrNull(index + 1)
    }

    val height = tops.last()

    /** The place of what is [offset] below the top of the item [index]. */
    fun of(index: Int, offset: Int) = tops[index.coerceAtMost(items.size)] + offset

    /** The item at a [place], and how far below its top that is. */
    fun at(place: Int): Pair<Int, Int> {
        val found = tops.binarySearch(place.coerceAtLeast(0))
        val index = if (found < 0) -found - 2 else found
        return index to place - tops[index]
    }

    /** The index of the header above the item [index], or of that itself. */
    fun header(index: Int) = (index.coerceAtMost(items.lastIndex) downTo 0).find { items[it].kind == ItemKind.HEADER } ?: 0

    /** The date of the topmost row when the list is at a [place], where a header covers the top. */
    fun time(place: Int) = times.getOrNull(at(place + header).first.coerceAtMost(items.lastIndex))

    /** Where a list at this [place] has to be when it changes to [others], so that its topmost row stays, or the next one if that is gone. */
    fun moved(place: Int, others: Places): Int {
        val (index, offset) = at(place)
        if (index == items.size) return others.height + offset
        others.indexes[items[index].key]?.let { return others.of(it, offset) }
        return others.of(items.drop(index).firstNotNullOfOrNull { others.indexes[it.key] } ?: others.items.size, 0)
    }

    /** Where each day, each month and each year begins. */
    val starts: List<List<Start>> by lazy {
        val starts = Period.entries.map { mutableListOf<Start>() }
        val last = arrayOfNulls<Int>(starts.size)
        val calendar = Calendar.getInstance()
        for ((index, item) in items.withIndex()) {
            val time = item.time ?: continue
            calendar.timeInMillis = time
            val year = calendar[Calendar.YEAR]
            val now = listOf(year * 1000 + calendar[Calendar.DAY_OF_YEAR], year * 100 + calendar[Calendar.MONTH], year)
            val newYear = last[Period.YEAR.ordinal] != year
            for (period in Period.entries) if (last[period.ordinal] != now[period.ordinal]) {
                starts[period.ordinal] += Start(period, tops[index] - header, time, newYear)
                last[period.ordinal] = now[period.ordinal]
            }
        }
        starts
    }

    /** The labels at a [scale], at least [gap] apart: of the finest period of which most find room. */
    fun labels(scale: Scale, gap: Float): List<Label> {
        val reach = scale.place(Float.NEGATIVE_INFINITY) - 0.5f..scale.place(Float.POSITIVE_INFINITY) + 0.5f
        val near = starts.map { all -> all.map { it to it.place.toFloat().coerceAtMost(scale.end) }.filter { (_, place) -> place in reach }.map { (start, place) -> Label(start, scale.height(place)) } }
        val fitting = near.map { all ->
            // The first of each year goes before the others.
            all.sortedByDescending { it.start.newYear }.fold(emptyList<Label>()) { kept, label -> if (kept.all { abs(it.y - label.y) >= gap }) kept + label else kept }
        }
        val best = near.indices.find { fitting[it].size >= 4 && fitting[it].size >= 0.6f * near[it].size }
        return fitting[best ?: if (near[Period.MONTH.ordinal].size >= 4) Period.MONTH.ordinal else Period.DAY.ordinal]
    }
}

/**
 * Leads from the height of the finger, between [top] and [bottom], to the place of the list, of at most [end]. It is laid through the height [y]
 * and the [place] where it begins and then stays, so each height stands for one place. Its [size] is 0 for small steps, 1 or 2.
 */
data class Scale(val size: Int, private val y: Float, private val place: Float, private val top: Float, private val bottom: Float, val end: Float) {
    private val above = factor(place, y - top)
    private val below = factor(end - place, bottom - y)

    /** How many times the finger's [way] the list moves, if it has [left] to go until its end. */
    private fun factor(left: Float, way: Float) = SMALL * (maxOf(left / maxOf(way, 0.001f), SMALL) / SMALL).pow(size / 2f)

    fun place(y: Float) = (y.coerceIn(top, bottom) - this.y).let { (place + it * if (it < 0) above else below).coerceIn(0f, end) }

    fun height(place: Float) = (place - this.place).let { y + it / if (it < 0) above else below }

    /** The scale for a finger at the height [y] that is so many dp further [inwards] than where it came down. */
    fun pulled(inwards: Float, y: Float): Scale {
        var size = size
        while (size < 2 && inwards >= BEGINS[size]) size++
        while (size > 0 && inwards < ENDS[size - 1]) size--
        return if (size == this.size) this else copy(size = size, y = y.coerceIn(top, bottom), place = place(y))
    }
}

/** How far from the edge the plate ends, in dp. Towards the next scale it gives way like a rubber band. */
fun plateEdge(size: Int, inwards: Float) = PLATE[size] + 14 * (1 - exp(-maxOf(0f, inwards - if (size == 0) 0f else BEGINS[size - 1]) / 40))
