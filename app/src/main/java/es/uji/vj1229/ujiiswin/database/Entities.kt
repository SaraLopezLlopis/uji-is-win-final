package es.uji.vj1229.ujiiswin.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "levels")
data class DBLevel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rows: Int,
    val cols: Int,
)

@Entity(
    tableName = "characters",
    foreignKeys = [ForeignKey(
        entity = DBLevel::class,
        parentColumns = ["id"],
        childColumns = ["levelId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("levelId")],
)
data class DBCharacter(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val levelId: Long,
    val name: String,
    val row: Int,
    val col: Int,
)

@Entity(
    tableName = "words",
    foreignKeys = [ForeignKey(
        entity = DBLevel::class,
        parentColumns = ["id"],
        childColumns = ["levelId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("levelId")],
)
data class DBWord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val levelId: Long,
    val name: String,
    val row: Int,
    val col: Int,
)
