package dev.gaens.ferry.ui

import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.View
import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The strip begins when the finger moves the list so many times faster than the strip can run: the list itself could no longer keep up. */
private const val ON = 1.1f
/** Too faint to be seen, but drawn, so that showing the list costs nothing more. */
private const val HIDDEN = 0.004f

/** For the tests: the index and the top of each row that a strip shows. Screen readers find nothing of it. */
val STRIP_ROWS = SemanticsPropertyKey<() -> Collection<Pair<Int, Int>>>("StripRows")

/**
 * Lets a [Strip] stand in for a list while a finger on its handle moves it faster than this phone can build rows. At the end the list is
 * built at its new place behind the strip, a few rows in each frame, and takes over when both show the same.
 */
class Flight(private val scope: CoroutineScope, private val view: View, private val window: Window?) {
    private enum class Phase { REST, RUN, LAND }

    private var phase by mutableStateOf(Phase.REST)
    val rests get() = phase == Phase.REST
    val runs get() = phase == Phase.RUN
    /** The one whose handle is held, or was until just now. */
    var list by mutableStateOf<LazyListState?>(null)
        private set
    var strip by mutableStateOf<Strip?>(null)
        private set
    /** Of the list that draws the strip. */
    val slots = LazyListState(Strip.BASE)
    /** The index of the header above the topmost row of the strip. */
    var header by mutableIntStateOf(0)
        private set
    /** The key of the header that stays at the top of the list while its rows move away. */
    private var stuck by mutableStateOf<String?>(null)

    // The list, as its handle knows it. All in pixels.
    private var places = Places(emptyList(), 0, 0)
    private var row = 1
    private var covered = 0
    /** The height of the list, also while only a part of it is built. */
    var height by mutableIntStateOf(0)
        private set

    /** Where the finger is while the strip runs. */
    private var finger by mutableFloatStateOf(0f)
    private var last: Pair<Float, Long>? = null
    private var speed = 0f
    private var held = false

    /** The height up to which the list is built, how much of it shows, and how far below its place. */
    private var cut by mutableStateOf<Int?>(null)
    private var seen by mutableFloatStateOf(1f)
    private var off by mutableFloatStateOf(0f)
    /** While a strip runs, only the rows between these heights show. */
    private var edges by mutableStateOf(0 to 0)

    /** Seconds. */
    private var frame = 1 / 60f
    /** How far the strip ran in the last frame, and how many milliseconds its rows took. */
    private var ran = 0f
    private var took = 0f
    private val measure = Window.OnFrameMetricsAvailableListener { _, frame, _ ->
        if (runs) {
            pace.drawn(listOf(FrameMetrics.INPUT_HANDLING_DURATION, FrameMetrics.ANIMATION_DURATION, FrameMetrics.LAYOUT_MEASURE_DURATION, FrameMetrics.DRAW_DURATION).sumOf { frame.getMetric(it) } / 1e6f)
            if (ran > 0 && took > 0) pace.built(ran / row, took, this.frame)
        }
    }

    /** Where the [list] is as soon as it is built, or null while it is there. */
    fun place(list: LazyListState? = this.list): Float? = if (rests || list !== this.list) null else if (runs) finger else now()
    private fun now() = list!!.run { places.of(firstVisibleItemIndex, firstVisibleItemScrollOffset) }.toFloat()

    fun grab(list: LazyListState) {
        if (list !== this.list) end()
        this.list = list
        held = true
        last = null
        speed = 0f
    }

    fun letGo() {
        held = false
        if (rests) tidy()
    }

    /** The [list] has these [places], with rows that are so high. If they are others than before, a strip ends. */
    fun lay(list: LazyListState, places: Places, row: Int, height: Int, covered: Int) {
        if (list !== this.list || places === this.places && height == this.height && covered == this.covered) return
        place()?.let { place ->
            end()
            places.at(this.places.moved(place.roundToInt(), places)).let { (index, offset) -> list.requestScrollToItem(index, offset) }
        }
        this.places = places
        this.row = row
        this.height = height
        this.covered = covered
    }

    /** Whether a strip leads to the [place], where the finger was at the [uptime], or else the list has to go there itself. Only [far] steps are for a strip. */
    fun leads(place: Float, uptime: Long, far: Boolean): Boolean {
        val before = last
        last = place to uptime
        if (runs) { finger = place; return true }
        if (before != null) {
            val dt = maxOf(uptime - before.second, 1) / 1000f
            speed += ((place - before.first) / dt - speed) * (1 - exp(-dt / 0.02f))
        }
        val frame = 1 / (view.display?.refreshRate ?: 60f)
        if (!far || abs(speed) <= ON * pace.speed(row, frame) || scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return false
        this.frame = frame
        start(place)
        return true
    }

    private fun start(place: Float) {
        finger = place
        if (rests) {
            val info = list!!.layoutInfo
            val strip = Strip(places, info.viewportEndOffset, covered + info.afterContentPadding, now(), speed)
            val (top) = places.at(now().roundToInt())
            stuck = places.header(top).takeIf { it != top }?.let { places.items[it].key }
            this.strip = strip
            seen = 1f
            off = 0f
            edges = strip.edges
            follow()
            scope.launch { run() }
        } else {
            cut = null
            seen = 0f
        }
        ran = 0f
        phase = Phase.RUN
    }

    private suspend fun run() {
        window?.addOnFrameMetricsAvailableListener(measure, Handler(Looper.getMainLooper()))
        try {
            var last = withFrameNanos { it }
            while (!rests) withFrameNanos { step((it - last) / 1e9f); last = it }
        } finally {
            runCatching { window?.removeOnFrameMetricsAvailableListener(measure) } // the window may be gone
        }
    }

    private fun step(dt: Float) {
        val strip = strip!!
        if (runs) {
            val before = strip.moved
            // After a frame that took too long the strip lags, or the next one would take even longer.
            val there = strip.step(finger, dt.coerceIn(0.001f, 1.25f * frame), pace.speed(row, frame))
            ran = abs(strip.moved - before)
            off = strip.moved.roundToInt().toFloat()
            edges = strip.edges
            if (!strip.joined) seen = 0f
            if (there) {
                places.at(finger.roundToInt()).let { (index, offset) -> list!!.requestScrollToItem(index, offset) }
                // If the strip has hardly begun, the list still has most of these rows.
                if (strip.joined) return end()
                seen = HIDDEN
                off = 0f
                cut = some()
                phase = Phase.LAND
            }
        } else {
            strip.show(now())
            if (cut!! >= list!!.layoutInfo.run { afterContentPadding + height }) return end()
            cut = cut!! + some()
        }
        follow()
    }

    /** How much of the list is built in one frame: at least a row. */
    private fun some() = maxOf(row, (pace.speed(row, frame) * frame).roundToInt())

    private fun follow() {
        val strip = strip!!
        slots.requestScrollToItem(strip.slot, strip.offset)
        header = places.header(strip.shown().values.first().first)
    }

    private fun end() {
        if (rests) return
        phase = Phase.REST
        cut = null
        if (!held) tidy()
    }

    /** Later, as taking the strip away costs a moment. */
    private fun tidy() { scope.launch {
        delay(600)
        if (!held && rests) { list = null; strip = null }
    } }

    /** For the [list] itself. */
    fun Modifier.flown(list: LazyListState) = graphicsLayer { clip = !rests && list === this@Flight.list }.layout { measurable, constraints ->
        val height = cut?.takeIf { list === this@Flight.list }?.coerceAtMost(constraints.maxHeight) ?: constraints.maxHeight
        val it = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(it.width, constraints.maxHeight) { it.place(0, 0) }
    }.graphicsLayer { if (!rests && list === this@Flight.list) {
        alpha = seen
        translationY = off
        compositingStrategy = CompositingStrategy.ModulateAlpha
    } }.drawWithContent {
        if (runs && list === this@Flight.list) clipRect(top = edges.first.toFloat(), bottom = edges.second.toFloat()) { this@drawWithContent.drawContent() } else drawContent()
    }

    /** For the header [key] of the [list]: one that stays at the top does not move with the rows, so the one in front stands for it. */
    fun Modifier.stuck(list: LazyListState, key: String) = graphicsLayer { if (!rests && list === this@Flight.list && key == stuck) alpha = 0f }

    /** For the list that draws the strip. */
    fun Modifier.strip() = clearAndSetSemantics { if (!rests) this[STRIP_ROWS] = { strip?.shown()?.values.orEmpty() } }.graphicsLayer { alpha = if (rests) 0f else 1f }.layout { measurable, constraints ->
        val begin = System.nanoTime()
        val it = measurable.measure(constraints)
        took = (System.nanoTime() - begin) / 1e6f
        layout(it.width, it.height) { it.place(0, 0) }
    }

    private companion object {
        /** Kept as long as the app runs, as it says something about the phone. */
        val pace = Pace()
    }
}

@Composable
fun rememberFlight(): Flight {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val window = LocalActivity.current?.window
    return remember(view, window) { Flight(scope, view, window) }
}
