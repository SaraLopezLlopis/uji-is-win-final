package es.uji.vj1229.ujiiswin.design

import es.uji.vj1229.ujiiswin.common.Word
import es.uji.vj1229.ujiban.graphics.Position

sealed class DesignButton(val position: Position, var enabled: Boolean = false) {

    enum class ButtonType(val gridPos: Position) {
        PREVIOUS_LEVEL(Position(0, 0)),
        NEXT_LEVEL(Position(0, 1)),
        NEW_LEVEL(Position(0, 1)),
        CLEAR_LEVEL(Position(1, 0)),
        STORE_LEVEL(Position(1, 1)),
    }

    class NavigationButton(val type: ButtonType, position: Position) : DesignButton(position)

    class WordButton(position: Position, val name: Word, var highlighted: Boolean = false) : DesignButton(position)

    class CharacterButton(position: Position, val name: Word, var highlighted: Boolean = false) : DesignButton(position)
}
