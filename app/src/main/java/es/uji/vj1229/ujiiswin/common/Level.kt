package es.uji.vj1229.ujiiswin.common

import es.uji.vj1229.ujiban.graphics.Position
import es.uji.vj1229.ujiban.graphics.pos

class Level(
    val rows: Int,
    val cols: Int,
    val characters: List<Character>,
    val words: List<WordBlock>,
    var id: Long = 0L,
) {

    class Builder(private val rows: Int, private val cols: Int) {
        private val characters: MutableList<Character> = ArrayList()
        private val words: MutableList<WordBlock> = ArrayList()

        fun addCharacter(name: Word, position: Position): Builder {
            characters.add(Character(name, position))
            return this
        }

        fun addWord(name: Word, position: Position): Builder {
            words.add(WordBlock(name, position))
            return this
        }

        fun addRuleH(position: Position, subject: Word, predicate: Word): Builder {
            words.add(WordBlock(subject, position))
            words.add(WordBlock(Word.IS, position.row pos position.col + 1))
            words.add(WordBlock(predicate, position.row pos position.col + 2))
            return this
        }

        fun addRuleV(position: Position, subject: Word, predicate: Word): Builder {
            words.add(WordBlock(subject, position))
            words.add(WordBlock(Word.IS, position.row + 1 pos position.col))
            words.add(WordBlock(predicate, position.row + 2 pos position.col))
            return this
        }

        fun segmentH(position: Position, length: Int, name: Word): Builder {
            for (i in 0 until length) {
                characters.add(Character(name, position.row pos position.col + i))
            }
            return this
        }

        fun segmentV(position: Position, length: Int, name: Word): Builder {
            for (i in 0 until length) {
                characters.add(Character(name, position.row + i pos position.col))
            }
            return this
        }

        fun build(): Level = Level(rows, cols, characters.toList(), words.toList())

        fun <R> run(block: Builder.() -> R): R = block()
    }
}
