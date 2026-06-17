package es.uji.vj1229.ujiban.graphics

import kotlin.math.floor
import kotlin.math.roundToInt

data class Position(val row: Int, val col: Int)
data class PositionF(val row: Float, val col: Float) {
    constructor(row: Int, col: Int) : this(row.toFloat(), col.toFloat())
    constructor(position: Position) : this(position.row, position.col)
}

fun Position.toFloat() = PositionF(row.toFloat(), col.toFloat())
fun PositionF.roundToInt() = Position(row.roundToInt(), col.roundToInt())
fun PositionF.toInt() = Position(floor(row).toInt(), floor(col).toInt())

infix fun Int.pos(col: Int) = Position(this, col)
infix fun Float.pos(col: Float) = PositionF(this, col)

operator fun Position.plus(other: Position) = Position(row + other.row, col + other.col)
operator fun Position.plus(direction: Direction) = when (direction) {
    Direction.UP -> this.copy(row = row - 1)
    Direction.DOWN -> this.copy(row = row + 1)
    Direction.LEFT -> this.copy(col = col - 1)
    Direction.RIGHT -> this.copy(col = col + 1)
}
operator fun PositionF.plus(other: PositionF) = PositionF(row + other.row, col + other.col)
operator fun PositionF.plus(direction: Direction) = when (direction) {
    Direction.UP -> this.copy(row = row - 1)
    Direction.DOWN -> this.copy(row = row + 1)
    Direction.LEFT -> this.copy(col = col - 1)
    Direction.RIGHT -> this.copy(col = col + 1)
}

operator fun Position.minus(other: Position) = Position(row - other.row, col - other.col)
operator fun PositionF.minus(other: PositionF) = PositionF(row - other.row, col - other.col)

operator fun Position.times(other: Int) = Position(row * other, col * other)
operator fun PositionF.times(other: Float) = PositionF(row * other, col * other)
