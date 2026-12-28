package dev.gaens.ferry.ui

import androidx.compose.runtime.mutableIntStateOf
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.random.Random

/** So many seconds the last screen takes at most to come in. */
private const val BRAKE = 0.15f
/** How much of a frame may be used on the UI thread. */
private const val BUDGET = 0.8f

/**
 * Rows of a list that run past while the finger is too fast for the list itself: groups of rows that follow each other, with those between
 * the groups left out. It begins with what a screen of the height [span] shows at a [place] in the list, for a finger with this [speed],
 * in pixels per second. What follows the last item is as high as [tail]. Each row is in a slot of its own, and these are numbered downwards.
 */
class Strip(private val places: Places, private val span: Int, private val tail: Int, private var place: Float, private var speed: Float, private val random: Random = Random) {
    /** By slot. Only a state so that a slot that is on the screen already shows its new row. */
    private val ring = Array(SIZE) { mutableIntStateOf(NONE) }
    /** The indexes of the rows that are on the screen, or at most two pixels beyond. */
    private val rows = ArrayDeque<Int>()
    /** That of the first row. */
    var slot = BASE
        private set
    /** Where the first row begins. */
    private var top = 0f
    /** 1 if rows come in below, and -1 above. */
    private var way = if (speed < 0) -1 else 1
    /** How many rows the newest group has, and how many it gets. */
    private var group = 0
    private var size = 0
    /** Whether the next row has to begin a group. */
    private var anew = false
    /** The slots with rows that the list still shows itself. */
    private var own = IntRange.EMPTY
    private val begin: Int
    private val start = place.roundToInt()
    /** How far all of it has moved down. */
    var moved = 0f
        private set

    init {
        lay(place)
        begin = rows.first()
        // The list has cut off what was beyond its edges, so rows that lie across these are not its own.
        own = (if (top < 0) slot + 1 else slot)..(if (bottom() > span) slot + rows.lastIndex - 1 else slot + rows.lastIndex)
        for (i in rows.indices) if (slot + i !in own) ring[slot + i and SIZE - 1].intValue = rows[i]
    }

    /** Between which heights the rows are that the list still shows itself, as it was at the beginning. */
    val edges get() = if (joined) places.of(begin + own.first - BASE, 0) - start to places.of(begin + own.last - BASE, 0) + high(begin + own.last - BASE) - start else 0 to 0

    /** The index of what a [slot] shows, or [NONE] where the list shows it itself. */
    operator fun get(slot: Int) = ring[slot and SIZE - 1].intValue

    /** The height of a [slot] that shows nothing. */
    fun height(slot: Int) = high((begin + slot - BASE).coerceIn(0, places.items.size))

    /** How far the screen begins below the top of the first slot. */
    val offset get() = -top.roundToInt()

    /** Whether some rows are still those that the list shows itself. */
    val joined get() = !own.isEmpty()

    /** The index and the top of each row on the screen, by slot. */
    fun shown(): Map<Int, Pair<Int, Int>> {
        var y = -offset
        return rows.withIndex().associate { (i, index) -> (slot + i to (index to y)).also { y += high(index) } }.filterValues { (index, y) -> y + high(index) > 0 && y < span }
    }

    private fun high(index: Int) = if (index == places.items.size) tail else places.of(index + 1, 0) - places.of(index, 0)
    private fun bottom() = top + rows.sumOf { high(it) }

    /** Where the list would be with the newest row where it is. */
    private fun lead() = if (way > 0) places.of(rows.last(), 0) - bottom() + high(rows.last()) else places.of(rows.first(), 0) - top

    /** Whether the rows on the screen follow each other, as in the list. What is less than a pixel of one does not count. */
    private fun whole(): Boolean {
        var y = top
        var last: Int? = null
        for (index in rows) {
            if (y + high(index) >= 1 && y <= span - 1) {
                if (last != null && index != last + 1) return false
                last = index
            }
            y += high(index)
        }
        return true
    }

    /** Fills the screen with the rows of the list at a [place]. If those before followed each other, the ones that stay keep their slots. */
    private fun lay(place: Float) {
        val (first, offset) = places.at(place.roundToInt())
        if (rows.isNotEmpty()) slot += first - rows.first()
        rows.clear()
        top = -offset.toFloat()
        var y = top
        for (index in first..places.items.size) {
            if (y >= span) break
            rows += index
            y += high(index)
        }
    }

    /** Shows what the list does at a [place], once it is there. */
    fun show(place: Float) {
        lay(place)
        for ((i, index) in rows.withIndex()) ring[slot + i and SIZE - 1].intValue = index
    }

    private fun next(pace: Float): Boolean {
        val next = (if (way > 0) rows.last() else rows.first()) + way
        // With this row there is just one screen left to the place of the finger.
        val aim = places.at((if (way > 0) place else place + span - 1).roundToInt()).first
        val leap = anew || (aim - next) * way > 0 && (group >= size || abs(speed) < pace)
        if (!leap && next !in 0..places.items.size) return false
        if (leap) {
            anew = false
            group = 0
            size = group(abs(speed) / pace, random)
        }
        group++
        val index = if (leap) aim else next
        if (way > 0) rows.addLast(index) else { rows.addFirst(index); top -= high(index); slot-- }
        ring[(if (way > 0) slot + rows.lastIndex else slot) and SIZE - 1].intValue = index
        return true
    }

    /**
     * Runs on for so many seconds [dt] towards the [place] where the finger is now, at most with this [pace] in pixels per second. In full
     * flight it makes up for no more than [most] seconds, or the frame after a long one would take even longer. Returns whether it is
     * there: then it shows what the list does.
     */
    fun step(place: Float, dt: Float, pace: Float, most: Float = dt): Boolean {
        speed += ((place - this.place) / dt - speed) * (1 - exp(-dt / 0.03f))
        this.place = place
        val slow = abs(speed) < pace
        val apart = place - lead()
        if (whole()) { if (abs(apart) >= 1 && sign(apart) != way.toFloat()) way = -way }
        else if (speed * way < -0.5f * pace) { way = -way; anew = true }
        else if (apart * way < -1) anew = true

        val left = if (anew) span.toFloat() else maxOf(0f, (place - lead()) * way)
        // Slows down evenly over the last screen, and then goes along with the finger. On a slow phone that has to be faster than its pace.
        val brake = maxOf(pace, 2 * span / BRAKE)
        var far = minOf(left, minOf(if (slow) brake else pace, maxOf(0f, speed * way) + brake * sqrt(left / span)) * if (slow) dt else minOf(dt, most))
        // A pixel more, as the place on the screen is rounded.
        if (way > 0) { while (bottom() < span + far + 1 && next(pace)) {}; far = minOf(far, maxOf(0f, bottom() - span)) }
        else { while (top > -far - 1 && next(pace)) {}; far = minOf(far, maxOf(0f, -top)) }
        top -= far * way
        moved -= far * way
        while (top + high(rows.first()) <= -2) { top += high(rows.removeFirst()); slot++ }
        while (bottom() - high(rows.last()) >= span + 2) rows.removeLast()
        own = maxOf(own.first, slot)..minOf(own.last, slot + rows.lastIndex)

        val there = abs(speed) < pace && whole() && abs(place - lead()) < 1
        if (there && !joined) show(place)
        return there
    }

    companion object {
        /** The first slot. */
        const val BASE = 1_000_000
        const val NONE = -1
        /** More than there are rows on any screen. */
        private const val SIZE = 128

        /** How many rows a group gets when the finger is so many times faster than the strip: never quite the same, or a beat would show. */
        fun group(ratio: Float, random: Random) = (10 - 7 * ((ratio - 1.2f) / 2.8f).coerceIn(0f, 1f)).roundToInt() + random.nextInt(-2, 3)
    }
}

/** How fast this phone can build rows, as measured while a [Strip] runs. All times are in milliseconds. */
class Pace {
    /** Of the UI thread for a frame, and what of it was for building [rows]. */
    private var all = 5f
    private var building = 4f
    private var rows = 1.4f
    /** How many rows can be built in a frame. */
    private var fits = 1.4f

    /** A frame took the UI thread so many [ms]. */
    fun drawn(ms: Float) { all += (ms - all) * 0.05f }

    /** So many [rows] took so long, where a frame has the [frame] in seconds. */
    fun built(rows: Float, took: Float, frame: Float) {
        building += (took - building) * 0.05f
        this.rows += (rows - this.rows) * 0.05f
        val budget = BUDGET * frame * 1000
        val rest = (all - building).coerceIn(0f, budget)
        fits += (((budget - rest) / (building / this.rows)).coerceIn(0.2f, 8f) - fits) * 0.03f
    }

    /** In pixels per second, for rows that are so high. */
    fun speed(row: Int, frame: Float) = even(fits) * row / frame

    companion object {
        /** As many [rows] for a frame, or almost: with about a whole or a half one more in each they would seem to stand still or to run backwards. */
        fun even(rows: Float): Float {
            val whole = floor(rows)
            val part = rows - whole
            return if (rows < 0.45f) rows else if (part < 0.2f) whole + 0.2f else if (part <= 0.45f) rows else if (whole == 0f && part > 0.8f) 1.2f else whole + 0.45f
        }
    }
}
