package es.uji.vj1229.ujiiswin.play

import es.uji.vj1229.ujiiswin.common.Level
import es.uji.vj1229.ujiiswin.common.Word
import es.uji.vj1229.ujiban.graphics.pos

object Levels {

    val level1: Level = Level.Builder(8, 12).run {
        addRuleH(0 pos 0, Word.ALICE, Word.YOU)
        addRuleH(0 pos 4, Word.WALL, Word.STOP)
        addRuleH(7 pos 0, Word.UJI, Word.WIN)
        addRuleH(7 pos 9, Word.ROCK, Word.PUSH)
        addCharacter(Word.ALICE, 4 pos 2)
        addCharacter(Word.UJI, 4 pos 9)
        segmentH(3 pos 7, 3, Word.WALL)
        segmentH(5 pos 7, 3, Word.WALL)
        segmentV(4 pos 7, 1, Word.ROCK)
        build()
    }

    val level2: Level = Level.Builder(10, 14).run {
        addRuleH(0 pos 0, Word.BOB, Word.YOU)
        addRuleH(0 pos 4, Word.UJI, Word.WIN)
        addRuleH(0 pos 8, Word.ROCK, Word.PUSH)
        addRuleV(2 pos 0, Word.WALL, Word.STOP)
        addCharacter(Word.BOB, 5 pos 3)
        addCharacter(Word.UJI, 5 pos 11)
        segmentH(4 pos 7, 1, Word.ROCK)
        segmentH(5 pos 7, 1, Word.ROCK)
        segmentH(6 pos 7, 1, Word.ROCK)
        segmentV(3 pos 6, 5, Word.WALL)
        build()
    }

    val level3: Level = Level.Builder(9, 14).run {
        addRuleH(0 pos 0, Word.ALICE, Word.YOU)
        addRuleH(0 pos 4, Word.SKULL, Word.DEFEAT)
        addRuleH(0 pos 8, Word.UJI, Word.WIN)
        addRuleH(7 pos 4, Word.SKULL, Word.DEFEAT)
        addCharacter(Word.ALICE, 5 pos 2)
        addCharacter(Word.SKULL, 5 pos 7)
        addCharacter(Word.UJI, 5 pos 12)
        build()
    }

    val all: List<Level> = listOf(level1, level2, level3)
}
