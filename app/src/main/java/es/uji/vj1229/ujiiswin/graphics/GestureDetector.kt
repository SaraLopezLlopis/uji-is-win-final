package es.uji.vj1229.ujiiswin.graphics

import es.uji.vj1229.ujiban.graphics.Direction
import es.uji.vj1229.ujiban.graphics.Point
import kotlin.math.abs

/**
 * Touch-up classifier: total displacement decides between Click, Swipe (with the
 * dominant axis as direction) or None. Lenient on perpendicular drift so finger
 * wobble doesn't cancel legitimate swipes.
 */
class GestureDetector {
    sealed class Gesture {
        data class Swipe(val direction: Direction): Gesture() {
            override fun toString() = "Swipe ($direction)"
        }
        data class Click(val point: Point): Gesture() {
            override fun toString() = "Click ($point)"
        }
        object None: Gesture() {
            override fun toString() = "None"
        }
    }

    private var origin: Point? = null

    fun onTouchDown(point: Point) {
        origin = point
    }

    fun onDragged(@Suppress("UNUSED_PARAMETER") point: Point) {
        // No-op: classification happens at touch-up using total displacement.
    }

    fun onTouchUp(point: Point): Gesture {
        val start = origin ?: return Gesture.None
        origin = null
        val dx = point.x - start.x
        val dy = point.y - start.y
        val absDx = abs(dx)
        val absDy = abs(dy)
        if (absDx < CLICK_THRESHOLD && absDy < CLICK_THRESHOLD) {
            return Gesture.Click(point)
        }
        if (absDx < SWIPE_THRESHOLD && absDy < SWIPE_THRESHOLD) {
            return Gesture.None
        }
        return if (absDx >= absDy) {
            if (dx > 0) Gesture.Swipe(Direction.RIGHT) else Gesture.Swipe(Direction.LEFT)
        } else {
            if (dy > 0) Gesture.Swipe(Direction.DOWN) else Gesture.Swipe(Direction.UP)
        }
    }

    companion object {
        private const val CLICK_THRESHOLD = 30
        private const val SWIPE_THRESHOLD = 50
    }
}
