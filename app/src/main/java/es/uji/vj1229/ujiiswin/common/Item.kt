package es.uji.vj1229.ujiiswin.common

import es.uji.vj1229.ujiban.graphics.Direction
import es.uji.vj1229.ujiban.graphics.Position

sealed interface Item {
    var name: Word
    var position: Position
    var moving: Boolean
    var direction: Direction
}

class WordBlock(
    override var name: Word,
    override var position: Position,
    override var moving: Boolean = false,
    override var direction: Direction = Direction.DOWN
) : Item

class Character(
    override var name: Word,
    override var position: Position,
    override var moving: Boolean = false,
    override var direction: Direction = Direction.DOWN
) : Item
