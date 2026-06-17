package es.uji.vj1229.ujiiswin.play

import es.uji.vj1229.ujiban.graphics.Position
import kotlin.math.max


class Board(val rows: Int, val cols: Int) {
    enum class CellInfo {
        EMPTY, PUSH, STOP, YOU;
        operator fun plus(info: CellInfo) = CellInfo.entries[max(this.ordinal, info.ordinal)]
    }
    val cells: List<List<CellInfo>>
        get() = _cells
    val _cells: ArrayList<ArrayList<CellInfo>> = kotlin.collections.ArrayList(
        (0 until rows).map {
            kotlin.collections.ArrayList((0 until cols).map { CellInfo.EMPTY })
        }
    )

    operator fun get(row: Int, col: Int) = cells[row][col]
    operator fun get(position: Position) = get(position.row, position.col)

    operator fun set(row: Int, col: Int, info: CellInfo) {
        _cells[row][col] = _cells[row][col] + info
    }
    operator fun set(position: Position, info: CellInfo) {
        _cells[position.row][position.col] = _cells[position.row][position.col] + info
    }
}
