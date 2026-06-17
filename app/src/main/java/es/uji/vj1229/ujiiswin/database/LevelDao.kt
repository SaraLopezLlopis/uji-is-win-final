package es.uji.vj1229.ujiiswin.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface LevelDao {

    @Query("SELECT COUNT(1) FROM levels")
    fun getNumLevels(): Int

    @Query("SELECT * FROM levels ORDER BY id ASC")
    fun getAllLevels(): List<DBLevel>

    @Query("SELECT * FROM levels ORDER BY id ASC LIMIT 1 OFFSET :index")
    fun getLevelByIndex(index: Int): DBLevel?

    @Query("SELECT * FROM characters WHERE levelId = :levelId")
    fun getCharactersForLevel(levelId: Long): List<DBCharacter>

    @Query("SELECT * FROM words WHERE levelId = :levelId")
    fun getWordsForLevel(levelId: Long): List<DBWord>

    @Insert
    fun insertLevel(level: DBLevel): Long

    @Insert
    fun insertCharacters(items: List<DBCharacter>)

    @Insert
    fun insertWords(items: List<DBWord>)

    @Query("DELETE FROM characters WHERE levelId = :levelId")
    fun deleteCharactersForLevel(levelId: Long)

    @Query("DELETE FROM words WHERE levelId = :levelId")
    fun deleteWordsForLevel(levelId: Long)

    @Transaction
    fun replaceItems(levelId: Long, characters: List<DBCharacter>, words: List<DBWord>) {
        deleteCharactersForLevel(levelId)
        deleteWordsForLevel(levelId)
        insertCharacters(characters)
        insertWords(words)
    }

    @Transaction
    fun insertFullLevel(level: DBLevel, characters: List<DBCharacter>, words: List<DBWord>): Long {
        val id = insertLevel(level)
        insertCharacters(characters.map { it.copy(levelId = id) })
        insertWords(words.map { it.copy(levelId = id) })
        return id
    }
}
