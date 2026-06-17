package es.uji.vj1229.ujiban.graphics

enum class Direction(val delta: Position) {
    UP(Position(-1, 0)),
    DOWN(Position(1, 0)),
    LEFT(Position(0, -1)),
    RIGHT(Position(0, 1));
    val deltaF = PositionF(delta)
}
