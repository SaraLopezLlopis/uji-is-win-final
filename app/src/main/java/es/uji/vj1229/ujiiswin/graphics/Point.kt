package es.uji.vj1229.ujiban.graphics

data class Point(val x: Int, val y: Int) {
    operator fun plus(other: Point) = Point(x + other.x, y + other.y)
    operator fun minus(other: Point) = Point(x - other.x, y - other.y)
}

infix fun Int.pt(y: Int) = Point(this, y)
