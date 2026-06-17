package es.uji.vj1229.ujiiswin.repository

import android.content.Context
import es.uji.vj1229.ujiiswin.common.Character
import es.uji.vj1229.ujiiswin.common.Level
import es.uji.vj1229.ujiiswin.common.Word
import es.uji.vj1229.ujiiswin.common.WordBlock
import es.uji.vj1229.ujiiswin.database.AppDatabase
import es.uji.vj1229.ujiiswin.database.DBCharacter
import es.uji.vj1229.ujiiswin.database.DBLevel
import es.uji.vj1229.ujiiswin.database.DBWord
import es.uji.vj1229.ujiban.graphics.Position
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LevelRepository {

    private var database: AppDatabase? = null
    private var numLevels: Int = -1

    /** Completes when initial seeding (if any) is finished. */
    private val seedingDone = CompletableDeferred<Unit>()

    fun init(context: Context) {
        if (database == null) database = AppDatabase.get(context)
    }

    fun markSeedingDone() {
        if (!seedingDone.isCompleted) seedingDone.complete(Unit)
    }

    private fun dao() = database!!.levelDao()

    suspend fun getNumLevels(): Int = withContext(Dispatchers.IO) {
        seedingDone.await()
        if (numLevels >= 0) return@withContext numLevels
        numLevels = dao().getNumLevels()
        numLevels
    }

    suspend fun getLevel(index: Int): Level = withContext(Dispatchers.IO) {
        seedingDone.await()
        val dbLevel = dao().getLevelByIndex(index) ?: error("No level at index $index")
        val chars = dao().getCharactersForLevel(dbLevel.id).map {
            Character(Word.valueOf(it.name), Position(it.row, it.col))
        }
        val words = dao().getWordsForLevel(dbLevel.id).map {
            WordBlock(Word.valueOf(it.name), Position(it.row, it.col))
        }
        Level(dbLevel.rows, dbLevel.cols, chars, words, dbLevel.id)
    }

    suspend fun addLevel(level: Level): Long = withContext(Dispatchers.IO) {
        val id = dao().insertFullLevel(
            DBLevel(rows = level.rows, cols = level.cols),
            level.characters.map { DBCharacter(levelId = 0, name = it.name.name, row = it.position.row, col = it.position.col) },
            level.words.map { DBWord(levelId = 0, name = it.name.name, row = it.position.row, col = it.position.col) },
        )
        if (numLevels < 0) numLevels = dao().getNumLevels() else numLevels++
        id
    }

    suspend fun replaceLevel(level: Level): Long = withContext(Dispatchers.IO) {
        if (level.id <= 0) return@withContext addLevel(level)
        dao().replaceItems(
            level.id,
            level.characters.map { DBCharacter(levelId = level.id, name = it.name.name, row = it.position.row, col = it.position.col) },
            level.words.map { DBWord(levelId = level.id, name = it.name.name, row = it.position.row, col = it.position.col) },
        )
        level.id
    }

    /** Internal use during initial seeding (avoids the seedingDone gate). */
    suspend fun isEmptyForSeed(): Boolean = withContext(Dispatchers.IO) {
        dao().getNumLevels() == 0
    }
}
