package by.brest103.ssmpplus

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for the cards table.
 * Replaces the raw SQLite schema in DatabaseHelper.
 */
@Entity(tableName = "cards")
data class CardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val fio: String,
    val birthDate: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val score: Int = 80,
    val jsonData: String,
    val isBuiltin: Int = 0  // 0 = user card, 2 = custom template, 3 = med preset
)

/**
 * Entity for patient summary (view/aggregate).
 */
data class PatientSummaryEntity(
    val fio: String,
    val birthDate: String,
    val callCount: Int,
    val lastTimestamp: Long,
    val lastReason: String
)

/**
 * Entity for card history item.
 */
data class CardHistoryEntity(
    val id: Long,
    val fio: String,
    val timestamp: Long,
    val score: Int,
    val jsonData: String,
    val isBuiltin: Boolean
)