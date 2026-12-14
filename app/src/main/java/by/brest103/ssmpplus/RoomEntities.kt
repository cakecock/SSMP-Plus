package by.brest103.ssmpplus

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for the cards table.
 * Replaces the raw SQLite schema in the legacy DatabaseHelper.
 *
 * Column names are kept in the old snake_case form so the existing
 * database file can be migrated without renaming columns.
 */
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fio: String,
    @ColumnInfo(name = "birth_date")
    val birthDate: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val score: Int = 80,
    @ColumnInfo(name = "json_data")
    val jsonData: String,
    @ColumnInfo(name = "is_builtin")
    val isBuiltin: Int = 0  // 0 = user card, 2 = custom template, 3 = med preset
)
