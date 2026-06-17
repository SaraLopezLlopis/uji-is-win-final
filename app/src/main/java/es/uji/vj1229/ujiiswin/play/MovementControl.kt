package es.uji.vj1229.ujiiswin.play

import es.uji.vj1229.ujiban.graphics.Direction
import es.uji.vj1229.ujiban.graphics.pos

class MovementControl {
    var offset = 0f pos 0f
        private set
    var direction = Direction.UP
        private set
    private var totalDistance = 0f
    var moving = false
        private set


    fun start(direction: Direction) {
        offset = 0f pos 0f
        this.direction = direction
        totalDistance = 0f
        moving = true
    }

    fun onUpdate(deltaTime: Float) {
        if (!moving)
            return
        val deltaPos = deltaTime * speed
        totalDistance += deltaPos
        if (totalDistance >= 1f)
            moving = false
        offset = when (direction) {
            Direction.UP -> offset.copy(row = offset.row - deltaPos)
            Direction.DOWN -> offset.copy(row = offset.row + deltaPos)
            Direction.LEFT -> offset.copy(col = offset.col - deltaPos)
            Direction.RIGHT -> offset.copy(col = offset.col + deltaPos)
        }
    }

    companion object {
        private const val speed = 6f // cells per second
    }
}
