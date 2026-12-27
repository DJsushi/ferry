package dev.gaens.ferry.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch

/** How long the whole transition of a back gesture is, in milliseconds. */
private const val SWIPE = 300
/** Material's curve for back gestures: most of the preview shows early. */
private val gestureEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)
private fun <T> whole() = tween<T>(SWIPE, easing = LinearEasing)

/** Whether the way back is, or was last, led by a gesture, and which way the page moves with it. */
class Swipe {
    var on by mutableStateOf(false)
    var direction = 1
    var progress by mutableStateOf<Float?>(null)
}

/** Moves [pages] to [page], or along with the back gesture towards [previous] as far as its first half. */
@Composable
fun <T> backSwipe(pages: SeekableTransitionState<T>, page: T, previous: T, enabled: Boolean, onBack: () -> Unit): Swipe {
    val swipe = remember { Swipe() }
    PredictiveBackHandler(enabled) { events ->
        try {
            // Nothing to preview with animations off, nor for the back button, which sends no events.
            val animated = currentCoroutineContext()[MotionDurationScale]?.scaleFactor != 0f
            events.collect {
                if (animated) {
                    swipe.on = true
                    swipe.direction = if (it.swipeEdge == BackEventCompat.EDGE_LEFT) 1 else -1
                    swipe.progress = gestureEasing.transform(it.progress)
                }
            }
            onBack()
        } finally {
            swipe.progress = null
        }
    }
    val progress = swipe.progress
    LaunchedEffect(progress, page) {
        if (progress != null) return@LaunchedEffect pages.seekTo(progress / 2, previous)
        if (pages.currentState != page) pages.animateTo(page)
        else if (pages.targetState != page) { // the gesture was taken back
            animate(pages.fraction, 0f, animationSpec = spatial()) { value, _ -> launch { pages.seekTo(value.coerceIn(0f, 1f)) } }
            pages.snapTo(page)
        }
        swipe.on = false
    }
    return swipe
}

/** A page that opens over the one before it ([forward]) or leaves it again, by itself or led by [swipe]. */
fun pageMotion(swipe: Swipe, forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    return if (swipe.on) ContentTransform(
        fadeIn(whole(), initialAlpha = 0.5f),
        // Letting go plays the second half, in which the page fades.
        scaleOut(whole(), 0.8f) + slideOutHorizontally(whole()) { swipe.direction * it / 10 } + fadeOut(tween(SWIPE / 2, SWIPE / 2)),
        targetContentZIndex = -1f, sizeTransform = null,
    ) else ContentTransform(
        slideInHorizontally(spatial()) { sign * it / 10 } + fadeIn(effects()),
        slideOutHorizontally(spatial()) { -sign * it / 10 } + fadeOut(fastEffects()),
        targetContentZIndex = sign.toFloat(), sizeTransform = null,
    )
}

/** The corners of a page that a back gesture moves away. */
@Composable
fun AnimatedContentScope.swipeCorner(swipe: Swipe): State<Dp> =
    transition.animateDp({ whole() }, label = "corner") { if (it == EnterExitState.PostExit && swipe.on) 56.dp else 0.dp }
