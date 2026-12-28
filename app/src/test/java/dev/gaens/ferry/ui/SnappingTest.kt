package dev.gaens.ferry.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SnappingTest {
    @get:Rule val compose = createComposeRule()

    /** How `mockup.html` moves the plate in one frame. */
    private class Spring(var x: Float) {
        var v = 0f
        fun swing(to: Float) = repeat(4) { v += ((to - x) * 420 - v * 26) * 0.004f; x += v * 0.004f }
    }

    /** The finger is pulled in by so many dp in each frame, and then held still. */
    private fun pull(each: Float) {
        var goal by mutableFloatStateOf(78f)
        lateinit var plate: Animatable<Float, *>
        compose.mainClock.autoAdvance = false
        compose.setContent { plate = snapping(78f, goal) }
        val spring = Spring(78f)
        var scale = Scale(0, 300f, 5000f, 100f, 600f, 100_000f)
        val off = (1..60).map { frame ->
            val inwards = (frame * each).coerceAtMost(100f)
            scale = scale.pulled(inwards, 300f)
            goal = plateEdge(scale.size, inwards)
            compose.mainClock.advanceTimeByFrame()
            spring.swing(goal)
            abs(plate.value - spring.x)
        }
        assertTrue("$off", off.max() < 8) // one frame late at its fastest
    }

    @Test fun `the plate moves like the mock-up while the finger is pulled in fast`() = pull(4f)

    @Test fun `the plate moves like the mock-up while the finger is pulled in slowly`() = pull(1.5f)
}
