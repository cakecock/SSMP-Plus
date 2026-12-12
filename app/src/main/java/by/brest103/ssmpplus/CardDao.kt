package by.brest103.ssmpplus

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO for cards table operations.
 */
@Dao
interface CardDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(card: CardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cards: List<CardEntity>): List<Long>

    @Update
    suspend fun update(card: CardEntity): Int

    @Delete
    suspend fun delete(card: CardEntity): Int

    @Query("DELETE FROM cards WHERE id = :id AND is_builtin = 0")
    suspend fun deleteUserCard(cardId: Long): Int

    @Query("DELETE FROM cards WHERE id = :id AND is_builtin = :type")
    suspend fun deleteBuiltin(cardId: Long, type: Int): Int

    // ===== Queries =====

    @Query("SELECT * FROM cards WHERE is_builtin = 0 ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentUserCards(limit: Int): List<CardEntity>

    @Query("SELECT * FROM cards WHERE fio = :fio AND is_builtin = 0 ORDER BY timestamp DESC")
    suspend fun getUserCardsByFio(fio: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE fio = :fio AND is_builtin = 0 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestUserCard(fio: String): CardEntity?

    @Query("SELECT * FROM cards WHERE fio = :fio AND timestamp > :timeAgo AND is_builtin = 0 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getRecentCardForPatient(fio: String, timeAgo: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE id = :id")
    suspend fun getCardById(id: Long): CardEntity?

    @Query("SELECT * FROM cards WHERE is_builtin = 0 ORDER BY timestamp DESC")
    suspend fun getAllUserCards(): List<CardEntity>

    // Built-in templates (is_builtin = 2)
    @Query("SELECT * FROM cards WHERE is_builtin = 2 ORDER BY timestamp DESC")
    suspend fun getCustomTemplates(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE is_builtin = 2 AND fio = :title")
    suspend fun getCustomTemplateByTitle(title: String): CardEntity?

    @Query("SELECT * FROM cards WHERE is_builtin = 3 ORDER BY timestamp DESC")
    suspend fun getMedPresets(): List<CardEntity>

    @Query("SELECT * FROM cards WHERE is_builtin = 3 AND fio = :title")
    suspend fun getMedPresetByTitle(title: String): CardEntity?

    // Patient summaries (for history)
    @Query("""
        SELECT fio, birth_date, COUNT(*) as callCount, MAX(timestamp) as lastTimestamp,
               (SELECT json_extract(json_data, '$.diagnosis') FROM cards c2 
                WHERE c2.fio = cards.fio AND c2.is_builtin = 0 
                ORDER BY c2.timestamp DESC LIMIT 1) as lastReason
        FROM cards 
        WHERE is_builtin = 0 
        GROUP BY fio, birth_date
        ORDER BY lastTimestamp DESC
        LIMIT :limit
    """)
    suspend fun searchPatientSummaries(query: String, limit: Int = 40): List<PatientSummaryEntity>

    @Query("""
        SELECT fio, birth_date, COUNT(*) as callCount, MAX(timestamp) as lastTimestamp,
               (SELECT json_extract(json_data, '$.diagnosis') FROM cards c2 
                WHERE c2.fio = cards.fio AND c2.is_builtin = 0 
                ORDER BY c2.timestamp DESC LIMIT 1) as lastReason
        FROM cards 
        WHERE is_builtin = 0 
        GROUP BY fio, birth_date
        ORDER BY lastTimestamp DESC
        LIMIT :limit
    """)
    suspend fun getPatientSummaries(limit: Int = 40): List<PatientSummaryEntity>

    // Patient history
    @Query("SELECT * FROM cards WHERE fio = :fio AND is_builtin = 0 ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getPatientHistory(fio: String, limit: Int = 15): List<CardEntity>

    // Search templates
    @Query("SELECT * FROM cards WHERE is_builtin = 2 AND (fio LIKE :query OR json_data LIKE :query) ORDER BY timestamp DESC")
    suspend fun searchCustomTemplates(query: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE is_builtin = 3 AND (fio LIKE :query OR json_data LIKE :query) ORDER BY timestamp DESC")
    suspend fun searchMedPresets(query: String): List<CardEntity>

    // Export/Import
    @Query("SELECT fio, birth_date, timestamp, score, json_data, is_builtin FROM cards WHERE is_builtin IN (0, 2, 3)")
    suspend fun exportAll(): List<CardEntity>

    // Stats
    @Query("SELECT COUNT(*) FROM cards WHERE is_builtin = 0")
    suspend fun countUserCards(): Int

    @Query("SELECT COUNT(*) FROM cards WHERE is_builtin = 2")
    suspend fun countCustomTemplates(): Int

    @Query("SELECT COUNT(*) FROM cards WHERE is_builtin = 3")
    suspend fun countMedPresets(): Int
}