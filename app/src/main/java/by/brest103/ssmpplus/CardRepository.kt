package by.brest103.ssmpplus

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * Repository class that provides a clean API over the Room database.
 * Replaces the legacy SQLiteOpenHelper implementation while keeping the
 * same user-visible behaviour (user cards, templates, medication presets).
 */
class CardRepository(
    private val dao: CardDao,
    private val appContext: Context
) {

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

        // Clinical safety: use only the most recent five cards for the exact same FIO.
        val cards = dao.getUserCardsByFio(cleanFio).take(5)
        if (cards.isEmpty()) return@withContext null

        val bestScored = cards.maxByOrNull { it.score }
        if (bestScored != null && bestScored.score >= 60) bestScored.jsonData else cards.first().jsonData
    }

    suspend fun getRecentUserCards(limit: Int = 50): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getRecentUserCards(limit)
    }

    suspend fun getPatientHistory(fio: String, limit: Int = 15): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getPatientHistory(fio.trim().lowercase(), limit)
    }

    suspend fun deleteCard(cardId: Long): Boolean = withContext(Dispatchers.IO) {
        dao.deleteUserCard(cardId) > 0
    }

    suspend fun deleteUserCard(cardId: Long): Boolean = deleteCard(cardId)

    suspend fun searchPatientSummaries(query: String, limit: Int = 40): List<PatientSummary> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        val groups = LinkedHashMap<String, MutableList<CardEntity>>()

        // getAllUserCards() is ordered by timestamp DESC, so the first item is the latest call.
        for (card in dao.getAllUserCards()) {
            val fio = card.fio.trim().lowercase()
            if (fio.isEmpty()) continue
            groups.getOrPut(fio) { mutableListOf() }.add(card)
        }

        val results = mutableListOf<PatientSummary>()
        for ((fio, items) in groups) {
            val matches = q.isEmpty() ||
                fio.contains(q) ||
                items.any { it.jsonData.lowercase().contains(q) }
            if (!matches) continue

            val latest = items.first()
            val j = try { JSONObject(latest.jsonData) } catch (_: Exception) { JSONObject() }
            results.add(
                PatientSummary(
                    fio = fio,
                    birthDate = latest.birthDate,
                    callCount = items.size,
                    lastTimestamp = latest.timestamp,
                    lastReason = j.optString("diagnosis").ifEmpty { j.optString("callReason") }
                )
            )
            if (results.size >= limit) break
        }
        results
    }

    suspend fun getPatientSummaries(limit: Int = 40): List<PatientSummary> =
        searchPatientSummaries("", limit)

    // ===== Custom templates (is_builtin = 2) =====

    suspend fun saveCustomTemplate(title: String, jsonData: String): Long = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@withContext -1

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
        if (cleanTitle.isEmpty()) return@withContext false

        val card = dao.getCardById(templateId)
        if (card == null || card.isBuiltin != 2) return@withContext false

        val updated = card.copy(
            fio = cleanTitle,
            timestamp = System.currentTimeMillis(),
            jsonData = cleanTemplateJson(jsonData)
        )
        dao.update(updated) > 0
    }

    suspend fun deleteCustomTemplate(templateId: Long): Boolean = withContext(Dispatchers.IO) {
        dao.deleteBuiltin(templateId, 2) > 0
    }

    suspend fun getCustomTemplates(): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getCustomTemplates()
    }

    /**
     * Returns both user-created templates and built-in templates bundled in assets.
     * Kept under the old name so UI code does not need changes.
     */
    suspend fun searchCustomTemplates(query: String): List<BestCardSample> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        val combined = mutableListOf<BestCardSample>()

        for (card in dao.getCustomTemplates()) {
            val j = try { JSONObject(card.jsonData) } catch (_: Exception) { JSONObject() }
            val diag = j.optString("diagnosis")
            val mkb = j.optString("mkb").ifEmpty { diag }
            if (q.isEmpty() ||
                card.fio.lowercase().contains(q) ||
                diag.lowercase().contains(q) ||
                mkb.lowercase().contains(q) ||
                card.jsonData.lowercase().contains(q)
            ) {
                combined.add(BestCardSample(card.id, card.fio, diag, mkb, card.jsonData, isCustom = true))
            }
        }

        combined.addAll(builtinTemplates.filter {
            q.isEmpty() ||
                it.title.lowercase().contains(q) ||
                it.diagnosis.lowercase().contains(q) ||
                it.mkb.lowercase().contains(q)
        })
        combined
    }

    suspend fun searchBuiltInTemplates(query: String): List<BestCardSample> = searchCustomTemplates(query)

    // ===== Med Presets (is_builtin = 3) =====

    suspend fun saveMedPreset(title: String, jsonData: String): Long = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@withContext -1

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
        if (cleanTitle.isEmpty()) return@withContext false

        val card = dao.getCardById(presetId)
        if (card == null || card.isBuiltin != 3) return@withContext false

        val updated = card.copy(
            fio = cleanTitle,
            timestamp = System.currentTimeMillis(),
            jsonData = jsonData
        )
        dao.update(updated) > 0
    }

    suspend fun deleteMedPreset(presetId: Long): Boolean = withContext(Dispatchers.IO) {
        dao.deleteBuiltin(presetId, 3) > 0
    }

    suspend fun getMedPresets(): List<CardEntity> = withContext(Dispatchers.IO) {
        dao.getMedPresets()
    }

    suspend fun searchMedPresets(query: String): List<MedPresetSample> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        val combined = mutableListOf<MedPresetSample>()

        for (card in dao.getMedPresets()) {
            val summary = summarizeMedPresetJson(card.jsonData)
            if (q.isEmpty() || card.fio.lowercase().contains(q) || summary.lowercase().contains(q)) {
                combined.add(MedPresetSample(card.id, card.fio, summary, card.jsonData, isCustom = true))
            }
        }

        combined.addAll(builtinMedPresets.filter {
            q.isEmpty() ||
                it.title.lowercase().contains(q) ||
                it.itemsSummary.lowercase().contains(q)
        })
        combined
    }

    // ===== Export/Import =====

    suspend fun exportDatabase(): String = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (card in dao.exportAll()) {
            arr.put(JSONObject().apply {
                put("fio", card.fio)
                put("birth_date", card.birthDate)
                put("timestamp", card.timestamp)
                put("score", card.score)
                put("json_data", card.jsonData)
                put("is_builtin", card.isBuiltin)
            })
        }
        arr.toString()
    }

    suspend fun importDatabase(jsonStr: String): Int = withContext(Dispatchers.IO) {
        val arr = JSONArray(jsonStr)
        val existingKeys = HashSet<String>()

        for (card in dao.exportAll()) {
            existingKeys.add(importKey(card.fio, card.timestamp, card.isBuiltin))
        }

        var count = 0
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val isBuiltin = when (obj.optInt("is_builtin", 0)) {
                2 -> 2
                3 -> 3
                else -> 0
            }
            val rawFio = obj.optString("fio").trim()
            val fio = if (isBuiltin == 2 || isBuiltin == 3) rawFio else rawFio.lowercase()
            val jsonData = obj.optString("json_data").trim()
            val timestamp = obj.optLong("timestamp", System.currentTimeMillis())

            if (fio.isEmpty() || jsonData.isEmpty()) continue

            val key = importKey(fio, timestamp, isBuiltin)
            if (existingKeys.add(key)) {
                dao.insert(
                    CardEntity(
                        fio = fio,
                        birthDate = obj.optString("birth_date"),
                        timestamp = timestamp,
                        score = obj.optInt("score", 80),
                        jsonData = jsonData,
                        isBuiltin = isBuiltin
                    )
                )
                count++
            }
        }
        count
    }

    private fun importKey(fio: String, timestamp: Long, isBuiltin: Int): String {
        val cleanFio = fio.trim().lowercase()
        return when (isBuiltin) {
            2 -> "tpl_$cleanFio"
            3 -> "med_$cleanFio"
            else -> "card_${cleanFio}_$timestamp"
        }
    }

    // ===== Stats =====

    /** Number of clinical templates bundled with the app (assets). */
    fun getBuiltinTemplateCountOnly(): Int = builtinTemplates.size

    // ===== Built-in data =====

    private val builtinMedPresets: List<MedPresetSample> = emptyList()

    private val builtinTemplates: List<BestCardSample> by lazy { loadBuiltinTemplatesFromAssets() }

    private fun loadBuiltinTemplatesFromAssets(): List<BestCardSample> {
        val templates = mutableListOf<BestCardSample>()
        try {
            appContext.assets.open("templates_builtin.json").use { input ->
                // Strip an optional UTF-8 BOM: JSONArray() would reject it otherwise.
                val jsonText = String(input.readBytes(), StandardCharsets.UTF_8).removePrefix("\uFEFF")
                val arr = JSONArray(jsonText)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    // Pass jsonData through verbatim so the web layer receives exactly the
                    // same field set as the iOS userscript (including peristalsis and
                    // deliberately empty values). Do not re-serialise through a model.
                    templates.add(
                        BestCardSample(
                            id = obj.getLong("id"),
                            title = obj.getString("title"),
                            diagnosis = obj.optString("diagnosis"),
                            mkb = obj.optString("mkb"),
                            jsonData = obj.optString("jsonData"),
                            isCustom = false
                        )
                    )
                }
            }
            Log.d("SSMP", "Loaded ${templates.size} builtin templates from JSON")
        } catch (e: Exception) {
            Log.e("SSMP", "Failed to load builtin templates from JSON", e)
        }
        return templates
    }

    // ===== Helpers =====

    private fun summarizeMedPresetJson(jsonStr: String): String = try {
        val arr = JSONObject(jsonStr).optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val n = o.optString("name").trim()
            val q = o.optString("qty").trim()
            if (n.isEmpty()) null else if (q.isNotEmpty()) "$n ($q)" else n
        }.joinToString(", ")
    } catch (_: Exception) { "" }

    private fun cleanTemplateJson(rawJsonData: String): String = try {
        JSONObject(rawJsonData).apply {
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
            return CardRepository(db.cardDao(), context.applicationContext)
        }
    }
}
