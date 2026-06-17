package es.uji.vj1229.ujiiswin.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DBLevel::class, DBCharacter::class, DBWord::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun levelDao(): LevelDao

    companion object {
        const val USE_IN_MEMORY: Boolean = false
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: build(context).also { instance = it }
            }
        }

        private fun build(context: Context): AppDatabase {
            val ctx = context.applicationContext
            return if (USE_IN_MEMORY) {
                Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).build()
            } else {
                Room.databaseBuilder(ctx, AppDatabase::class.java, "uji-is-win.db").build()
            }
        }
    }
}
