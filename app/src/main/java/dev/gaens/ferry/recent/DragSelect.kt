package dev.gaens.ferry.recent

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import kotlin.math.abs

/** Selects the rows of a [list] over which the finger moves after a long press. */
class DragSelect(private val list: LazyListState) {
    /** The keys of all rows, from top to bottom. */
    var rows = emptyList<String>()
    var onSelect: (List<String>) -> Unit = {}

    /** The row that was long pressed, while the finger is still down. */
    private var from: String? = null
    private var before = emptyList<String>()
    /** Where the finger is, once it moved. */
    private var finger: Float? = null

    /** The row [key] was long pressed while the rows [selected] were selected. */
    fun start(key: String, selected: List<String>) {
        from = key
        before = selected
        onSelect(selected - key + key)
    }

    suspend fun PointerInputScope.follow() = awaitEachGesture {
        // Before the rows see it: after its long press a row keeps all movement to itself.
        val down = awaitFirstDown(requireUnconsumed = false, PointerEventPass.Initial)
        from = null // a screen reader long presses without a finger
        do {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.find { it.id == down.id } ?: break
            if (from != null) {
                val y = change.position.y
                if (finger != null || abs(y - down.position.y) > viewConfiguration.touchSlop) {
                    finger = y
                    select()
                }
                change.consume()
            }
        } while (change.pressed)
        finger = null
        from = null
    }

    private fun select() {
        val y = (finger ?: return) + list.layoutInfo.viewportStartOffset
        val nearest = list.layoutInfo.visibleItemsInfo.filter { it.key in rows }.minByOrNull { maxOf(it.offset - y, y - (it.offset + it.size), 0f) } ?: return
        dragged(rows, before, from ?: return, nearest.key as String)?.let(onSelect)
    }
}

/**
 * What is selected while a finger that long pressed the row [from] is at the row [to]: all rows between them, besides
 * what was selected [before]. Null when one of the two is not among the [rows] any more.
 */
fun dragged(rows: List<String>, before: List<String>, from: String, to: String): List<String>? {
    val ends = listOf(rows.indexOf(from), rows.indexOf(to))
    return if (-1 in ends) null else (before + rows.subList(ends.min(), ends.max() + 1)).distinct()
}
