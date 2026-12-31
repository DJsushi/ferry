package dev.gaens.ferry.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Up to 24 dp too far, once visibly back beyond its place, and over after not quite half a second. */
private val SWING = spring(dampingRatio = 0.6f, stiffness = 300f, visibilityThreshold = 0.5f)
/** The speed, per second, with which [SWING] goes 24 dp far. */
private val FASTEST = 820.dp
private const val FRAME = 8_000_000L

@Composable
fun rememberListSpring(): ListSpring {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    return remember(density) { ListSpring(scope, density) }
}

/**
 * Lets a list that arrives at its top or its end by itself go a little too far there and swing back into place, the further the faster it was.
 * Whoever pulls there with a finger gets Android's own stretch instead. One for all lists of a screen, as only one of them moves at a time.
 */
class ListSpring(private val scope: CoroutineScope, density: Density) {
    private val fastest = with(density) { FASTEST.toPx() }
    /** The list that arrived last, and how far below its place it is, or above it if negative. */
    private var list by mutableStateOf<LazyListState?>(null)
    private var way by mutableFloatStateOf(0f)
    private var swing: Job? = null

    /** For the lazy list with this [state]. */
    @Composable
    fun modifier(state: LazyListState): Modifier {
        val flings = remember(state) { object : NestedScrollConnection {
            private var below = false
            private var above = false

            override suspend fun onPreFling(available: Velocity): Velocity {
                below = state.canScrollBackward
                above = state.canScrollForward
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val top = below && !state.canScrollBackward && available.y > 0
                val end = above && !state.canScrollForward && available.y < 0
                if (!top && !end) return Velocity.Zero
                arrive(state, available.y)
                return available // or the list would stretch as well
            }
        } }
        // On its way back it would else get over what is above it.
        return Modifier.clipToBounds().graphicsLayer { translationY = if (list === state) way else 0f }.nestedScroll(flings)
    }

    /** Scrolls the list with this [state], which is about one screen down, to its top. */
    suspend fun glide(state: LazyListState) {
        if (!state.canScrollBackward) return
        var speed = 0f
        state.scroll {
            var before = 0f
            // Aims beyond the top, so that the list still has speed there.
            AnimationState(0f).animateTo(-2f * state.layoutInfo.viewportSize.height, spring(stiffness = Spring.StiffnessVeryLow)) {
                val step = value - before
                before = value
                if (scrollBy(step) - step > 0.5f) {
                    speed = -velocity
                    cancelAnimation()
                }
            }
        }
        arrive(state, speed)
    }

    /** The list came to an end with this [speed], in pixels per second, which is negative at the lower one. */
    private fun arrive(state: LazyListState, speed: Float) {
        swing?.cancel()
        swing = scope.launch {
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@launch
            val from = speed.sign * fastest * (1 - exp(-abs(speed) / fastest))
            // As if it began a frame ago: an animation shows its beginning for one frame, and the list would halt.
            val begin = withFrameNanos {
                list = state
                way = from * FRAME / 1_000_000_000
                it - FRAME
            }
            AnimationState(0f, from, begin).animateTo(0f, SWING, sequentialAnimation = true) { if (lastFrameTimeNanos > begin) way = value }
        }
    }
}
