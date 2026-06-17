package es.uji.vj1229.ujiban.graphics

import kotlin.math.min
import kotlin.math.roundToInt

class Transformation(
    width: Int,
    height: Int,
    val rows: Int,
    val cols: Int,
    insetLeft: Int = 0,
    insetTop: Int = 0,
    insetRight: Int = 0,
    insetBottom: Int = 0,
) {
    companion object{
        private const val MARGIN_FRACTION = 0.04f
    }

    private val safeWidth = (width - insetLeft - insetRight).coerceAtLeast(1)
    private val safeHeight = (height - insetTop - insetBottom).coerceAtLeast(1)

    val cellSide = min(safeWidth * (1 - MARGIN_FRACTION) / cols,
        safeHeight * (1 - MARGIN_FRACTION) / rows).toInt().coerceAtLeast(1)
    val cellSideF = cellSide.toFloat()
    private val xOffset = insetLeft + (safeWidth - cellSideF * cols) / 2f
    private val yOffset = insetTop + (safeHeight - cellSideF * rows) / 2f

    fun x2Col(x: Int) = (x - xOffset) /cellSideF
    fun y2Row(y: Int) = (y - yOffset) / cellSideF

    fun col2X(col: Float) = xOffset + cellSideF * col
    fun col2X(col: Int) = xOffset + cellSideF * col
    fun row2Y(row: Float) = yOffset + cellSideF * row
    fun row2Y(row: Int) = yOffset + cellSideF * row


    fun point2PositionF(point: Point) = PositionF((point.y - yOffset) / cellSideF,
        (point.x - xOffset) / cellSideF)

    fun positionF2Point(position: PositionF) = Point((position.col * cellSideF + xOffset).roundToInt(),
        (position.row * cellSideF + yOffset).roundToInt())
}
