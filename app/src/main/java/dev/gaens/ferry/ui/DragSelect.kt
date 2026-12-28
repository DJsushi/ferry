package dev.gaens.ferry.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.gaens.ferry.R
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

/** From how far off its edges a list scrolls: about one row. */
private val EDGE = 56.dp
/** The highest speed at an edge, per second: about 14 rows. */
private val SPEED = 800.dp

/**
 * Lets a drag after a long press select the [rows] of a [list], given as their keys from top to bottom. The list needs the
 * modifier [DragSelect.follow], and its rows call [DragSelect.start]. At its end the list is [covered] by buttons.
 */
@Composable
fun rememberDragSelect(list: LazyListState, rows: List<String>, covered: Dp = 0.dp, onSelect: (List<String>) -> Unit): DragSelect {
    val drag = remember(list) { DragSelect(list) }
    drag.rows = rows
    drag.onSelect = onSelect
    val density = LocalDensity.current
    LaunchedEffect(drag, density, covered) { drag.scroll(density, covered) }
    return drag
}

/** A row that a tap or a long press selects. [checked] is null while a tap does something else. */
@Composable
fun Modifier.selectable(checked: Boolean?, onLongClick: (() -> Unit)?, onClick: () -> Unit) = this
    // One modifier for both, so that the ripple of the long press runs on while the row changes.
    .combinedClickable(role = Role.Checkbox.takeIf { checked != null }, onLongClickLabel = stringResource(if (checked == true) R.string.deselect else R.string.select), onLongClick = onLongClick, onClick = onClick)
    .semantics { if (checked != null) toggleableState = ToggleableState(checked) }

/** Selects the rows of a [list] over which the finger moves after a long press, or deselects them if the first one was selected. */
class DragSelect(private val list: LazyListState) {
    var rows = emptyList<String>()
        set(value) {
            if (value !== field) keys = null
            field = value
        }
    /** [rows] to look a key up in: there may be thousands, and each movement of the finger asks for all on screen. */
    private var keys: Set<String>? = null
    var onSelect: (List<String>) -> Unit = {}

    /** The row that was long pressed, while the finger is still down. */
    private var from: String? = null
    private var before = emptyList<String>()
    /** Where the finger is, once it moved. */
    private var finger by mutableStateOf<Float?>(null)
    private var down = 0f

    /** The row [key] was long pressed while the rows [selected] were selected. */
    fun start(key: String, selected: List<String>) {
        from = key
        before = selected
        dragged(rows, selected, key, key)?.let(onSelect)
    }

    val follow = Modifier.pointerInput(this) { follow() }

    private suspend fun PointerInputScope.follow() = awaitEachGesture {
        // Before the rows see it: after its long press a row keeps all movement to itself.
        val first = awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial)
        down = first.position.y
        from = null // a screen reader long presses without a finger
        do {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.find { it.id == first.id } ?: break
            if (from != null) {
                val y = change.position.y
                if (finger != null || abs(y - down) > viewConfiguration.touchSlop) {
                    finger = y
                    select()
                }
                change.consume()
            }
        } while (change.pressed)
        finger = null
        from = null
    }

    /** Scrolls the list while the finger is near an edge. */
    suspend fun scroll(density: Density, covered: Dp) = with(density) {
        fun speed(): Float {
            val height = list.layoutInfo.run { viewportSize.height - afterContentPadding } - covered.toPx()
            val speed = edgeSpeed(down, finger ?: return 0f, height, EDGE.toPx())
            return if (if (speed < 0) list.canScrollBackward else list.canScrollForward) speed * SPEED.toPx() else 0f
        }
        snapshotFlow { speed() != 0f }.collectLatest { scrolling ->
            if (scrolling) list.scroll {
                var last = withFrameNanos { it }
                while (true) {
                    val now = withFrameNanos { it }
                    scrollBy(speed() * (now - last) / 1e9f)
                    last = now
                    select() // other rows are at the finger now
                }
            }
        }
    }

    private fun select() {
        val y = (finger ?: return) + list.layoutInfo.viewportStartOffset
        val (visible, others) = list.layoutInfo.visibleItemsInfo.partition { row -> row.key in (keys ?: rows.toHashSet().also { keys = it }) }
        // Rows below a header that stays at the top are not to be seen.
        val top = others.filter { it.offset <= list.layoutInfo.viewportStartOffset }.maxOfOrNull { it.offset + it.size } ?: Int.MIN_VALUE
        val nearest = visible.filter { it.offset + it.size > top }.minByOrNull { maxOf(it.offset - y, y - (it.offset + it.size), 0f) } ?: return
        dragged(rows, before, from ?: return, nearest.key as String)?.let(onSelect)
    }
}

/**
 * What is selected while a finger that long pressed the row [from] is at the row [to]: what was selected [before] and all
 * rows between the two, the nearest to [from] first, or without those if [from] was selected. Null when one of the two is not among the [rows] any more.
 */
fun dragged(rows: List<String>, before: List<String>, from: String, to: String): List<String>? {
    val ends = listOf(rows.indexOf(from), rows.indexOf(to))
    if (-1 in ends) return null
    val passed = rows.subList(ends.min(), ends.max() + 1).let { if (ends[0] > ends[1]) it.asReversed() else it }.toSet()
    return if (from in before) before - passed else (before + passed).distinct()
}

/**
 * How fast a list as high as [height] scrolls while a finger that came down at [start] is at [finger]: from -1 (up) to 1,
 * and 0 outside the [zone] at each end.
 */
fun edgeSpeed(start: Float, finger: Float, height: Float, zone: Float): Float = when {
    // Only on the way to an edge: else a drag up from the last row would first run down.
    finger < start -> -((zone - finger) / zone).coerceIn(0f, 1f)
    finger > start -> ((finger - (height - zone)) / zone).coerceIn(0f, 1f)
    else -> 0f
}
