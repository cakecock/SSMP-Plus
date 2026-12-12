package by.brest103.ssmpplus

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext\nimport org.json.JSONArray\nimport org.json.JSONObject

/**
 * Repository class that provides a clean API over Room database.
 * Gradually replaces DatabaseHelper functionality.
 */
class CardRepository(private val dao: CardDao) {

    // ===== User Cards (is_builtin = 0) =====

    suspend fun saveOrUpdateCard(
        fio: String,
        birthDate: String,
        score: Int,
        jsonData: String,
        isBuiltin: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val cleanFio = fio.trim().lowercase()
        val now = System.currentTimeMillis()
        val sixHoursAgo = now - (6 * 60 * 60 * 1000)

        val existing = dao.getRecentCardForPatient(cleanFio, sixHoursAgo)
        val card = CardEntity(
            id = existing?.id ?: 0,
            fio = cleanFio,
            birthDate = birthDate,
            timestamp = now,
            score = score,
            jsonData = jsonData,
            isBuiltin = if (isBuiltin) 1 else 0
        )

        if (existing != null) {
            dao.update(card)
            existing.id
        } else {
            dao.insert(card)
        }
    }

    suspend fun getBestCardForPatient(fio: String): String? = withContext(Dispatchers.IO) {
        val cleanFio = fio.trim().lowercase()
        if (cleanFio.length < 3) return@withContext null

        val cards = dao.getUserCardsByFio(cleanFio)
        if (cards.isEmpty()) return@withContext null

        val bestScored = cards.maxByOrNull { it.score }
        return@withContext if (bestScored != null && bestScored.score >= 60) bestScored.jsonData else cards[0].jsonData
    }

    suspend fun searchPatientSummaries(query: String, limit: Int = 40): List<PatientSummaryEntity> = withContext(Dispatchers.IO) {
        dao.searchPatientSummaries(query.trim().lowercase(), limit)
    }

    suspend fun getPatientSummaries(limit: Int = 40): List<PatientSummaryEntity> = withContext(Dispatchers.IO) {
        dao.getPatientSummaries(limit)
    }

    suspend fun getPatientHistory(fio: String, limit: Int = 15): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getPatientHistory(fio.trim().lowercase(), limit)
    }

    suspend fun getRecentUserCards(limit: Int = 50): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getRecentUserCards(limit)
    }

    suspend fun deleteUserCard(cardId: Long): Boolean = withContext(Dispatchers.IO) {
        dao.deleteUserCard(cardId) > 0
    }

    // ===== Custom Templates (is_builtin = 2) =====

    suspend fun saveCustomTemplate(title: String, jsonData: String): Long = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return -1

        val card = CardEntity(
            fio = cleanTitle,
            birthDate = "",
            timestamp = System.currentTimeMillis(),
            score = 100,
            jsonData = cleanTemplateJson(jsonData),
            isBuiltin = 2
        )
        dao.insert(card)
    }

    suspend fun updateCustomTemplate(templateId: Long, title: String, jsonData: String): Boolean = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return false

        val card = dao.getCardById(templateId)
        if (card == null || card.isBuiltin != 2) return false

        card.fio = cleanTitle.trim()
        card.timestamp = System.currentTimeMillis()
        card.jsonData = cleanTemplateJson(jsonData)
        dao.update(card) > 0
    }

    suspend fun deleteCustomTemplate(templateId: Long): Boolean = withContext(Dispatchers.IO) {
        dao.deleteBuiltin(templateId, 2) > 0
    }

    suspend fun searchCustomTemplates(query: String): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.searchCustomTemplates("%${query.trim().lowercase()}%")
    }

    suspend fun getCustomTemplates(): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getCustomTemplates()
    }

    // ===== Med Presets (is_builtin = 3) =====

    suspend fun saveMedPreset(title: String, jsonData: String): Long = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return -1

        val card = CardEntity(
            fio = cleanTitle,
            birthDate = "",
            timestamp = System.currentTimeMillis(),
            score = 100,
            jsonData = jsonData,
            isBuiltin = 3
        )
        dao.insert(card)
    }

    suspend fun updateMedPreset(presetId: Long, title: String, jsonData: String): Boolean = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return false

        val card = dao.getCardById(presetId)
        if (card == null || card.isBuiltin != 3) return false

        card.fio = cleanTitle.trim()
        card.timestamp = System.currentTimeMillis()
        card.jsonData = jsonData
        dao.update(card) > 0
    }

    suspend fun deleteMedPreset(presetId: Long): Boolean = withContext(Dispatchers.IO) {
        dao.deleteBuiltin(presetId, 3) > 0
    }

    suspend fun searchMedPresets(query: String): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.searchMedPresets("%${query.trim().lowercase()}%")
    }

    suspend fun getMedPresets(): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getMedPresets()
    }

    // ===== Export/Import =====

    suspend fun exportDatabase(): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.exportAll()
    }

    suspend fun importDatabase(cards: List<CardEntity>): Int = withContext(Dispatchers.IO) {
        var count = 0
        val existingKeys = dao.exportAll().map { it.fio }.toSet() // simplified

        for (card in cards) {
            val key = when (card.isBuiltin) {
                2 -> "tpl_${card.fio.lowercase()}"
                3 -> "med_${card.fio.lowercase()}"
                else -> "card_${card.fio}_${card.timestamp}"
            }
            if (!existingKeys.contains(key)) {
                existingKeys.add(key)
                dao.insert(card)
                count++
            }
        }
        count
    }

    // ===== Helpers =====

    private fun cleanTemplateJson(rawJsonData: String): String = try { JSONObject(rawJsonData).apply {
            listOf(
                "fio", "birthDate", "age", "ageUnit", "gender",
                "citizenship", "settlement", "street", "building", "flat",
                "clarificationAddress", "address", "apo", "callReason"
            ).forEach { remove(it) }
        }.toString()
    } catch (_: Exception) { rawJsonData }

    companion object {
        fun create(context: Context): CardRepository {
            val db = AppDatabase.getDatabase(context)
            return CardRepository(db.cardDao())
        }
    }
}