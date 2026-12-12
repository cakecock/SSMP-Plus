package by.brest103.ssmpplus

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper\nimport android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.nio.charset.StandardCharsets



data class PatientSummary(
    val fio: String,
    val birthDate: String,
    val callCount: Int,
    val lastTimestamp: Long,
    val lastReason: String
)

data class CardHistoryItem(
    val id: Long,
    val timestamp: Long,
    val score: Int,
    val jsonData: String,
    val isBuiltin: Boolean
)

data class BestCardSample(
    val id: Long,
    val title: String,
    val diagnosis: String,
    val mkb: String,
    val jsonData: String,
    val isCustom: Boolean = false
)

data class MedPresetSample(
    val id: Long,
    val title: String,
    val itemsSummary: String,
    val jsonData: String,
    val isCustom: Boolean = false
)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, "ssmp_plus.db", null, 3) {
    // ==========================================
    // Загрузка встроенных шаблонов из assets/templates_builtin.json
    // ==========================================
    private fun loadBuiltinTemplatesFromAssets(): List<BestCardSample> {
        val templates = mutableListOf<BestCardSample>()
        try {
            val inputStream: InputStream? = context.assets.open("templates_builtin.json")
            if (inputStream != null) {
                val jsonText = inputStream.readBytes().decodeToString(StandardCharsets.UTF_8)
                inputStream.close()
                val arr = JSONArray(jsonText)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val clinical = ClinicalTemplate.fromJsonObject(obj)
                    templates.add(BestCardSample(
                        id = clinical.id,
                        title = clinical.title,
                        diagnosis = clinical.diagnosis,
                        mkb = clinical.mkb,
                        jsonData = clinical.toJsonObject().toString(),
                        isCustom = false
                    ))
                }
                Log.d("SSMP", "Loaded ${templates.size} builtin templates from JSON")
            }
        } catch (e: Exception) {
            Log.e("SSMP", "Failed to load builtin templates from JSON", e)
        }
        return templates
    }


    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE cards (id INTEGER PRIMARY KEY AUTOINCREMENT, fio TEXT NOT NULL, birth_date TEXT, timestamp INTEGER NOT NULL, score INTEGER NOT NULL, json_data TEXT NOT NULL, is_builtin INTEGER DEFAULT 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            try { db.execSQL("ALTER TABLE cards ADD COLUMN is_builtin INTEGER DEFAULT 0") } catch (_: Exception) {}
        }
        if (oldVersion < 3) {
            // Схема v3: структура таблицы cards не изменялась (резервная ветка миграции)
        }
    }

    fun saveOrUpdateCard(fio: String, birthDate: String, score: Int, jsonData: String, isBuiltin: Boolean = false) {
        val db = writableDatabase
        val cleanFio = fio.trim().lowercase()
        val now = System.currentTimeMillis()
        val sixHoursAgo = now - (6 * 60 * 60 * 1000)
        val cursor = db.rawQuery("SELECT id FROM cards WHERE fio = ? AND timestamp > ? AND is_builtin = 0 ORDER BY timestamp DESC LIMIT 1", arrayOf(cleanFio, sixHoursAgo.toString()))
        val existingId = if (cursor.moveToFirst()) cursor.getLong(0) else null
        cursor.close()

        val values = ContentValues().apply {
            put("fio", cleanFio); put("birth_date", birthDate); put("timestamp", now)
            put("score", score); put("json_data", jsonData); put("is_builtin", if (isBuiltin) 1 else 0)
        }
        if (existingId != null) db.update("cards", values, "id = ?", arrayOf(existingId.toString()))
        else db.insert("cards", null, values)
    }

    private fun cleanTemplateJson(rawJsonData: String): String = try {
        JSONObject(rawJsonData).apply {
            listOf(
                "fio", "birthDate", "age", "ageUnit", "gender",
                "citizenship", "settlement", "street", "building", "flat",
                "clarificationAddress", "address", "apo", "callReason"
            ).forEach { remove(it) }
        }.toString()
    } catch (_: Exception) { rawJsonData }

    fun saveCustomTemplate(title: String, rawJsonData: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val values = ContentValues().apply {
            put("fio", cleanTitle); put("birth_date", ""); put("timestamp", System.currentTimeMillis())
            put("score", 100); put("json_data", cleanTemplateJson(rawJsonData)); put("is_builtin", 2)
        }
        writableDatabase.insert("cards", null, values)
    }

    fun updateCustomTemplate(templateId: Long, title: String, rawJsonData: String): Boolean {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return false
        val values = ContentValues().apply {
            put("fio", cleanTitle)
            put("timestamp", System.currentTimeMillis())
            put("json_data", cleanTemplateJson(rawJsonData))
        }
        return writableDatabase.update("cards", values, "id = ? AND is_builtin = 2", arrayOf(templateId.toString())) > 0
    }

    fun deleteCustomTemplate(templateId: Long): Boolean =
        writableDatabase.delete("cards", "id = ? AND is_builtin = 2", arrayOf(templateId.toString())) > 0

    // ==========================================
    // ШАБЛОНЫ ПРЕПАРАТОВ И РАСХОДНИКОВ (is_builtin = 3)
    // ==========================================
    fun saveMedPreset(title: String, jsonData: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val values = ContentValues().apply {
            put("fio", cleanTitle); put("birth_date", ""); put("timestamp", System.currentTimeMillis())
            put("score", 100); put("json_data", jsonData); put("is_builtin", 3)
        }
        writableDatabase.insert("cards", null, values)
    }

    fun updateMedPreset(presetId: Long, title: String, jsonData: String): Boolean {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return false
        val values = ContentValues().apply {
            put("fio", cleanTitle)
            put("timestamp", System.currentTimeMillis())
            put("json_data", jsonData)
        }
        return writableDatabase.update("cards", values, "id = ? AND is_builtin = 3", arrayOf(presetId.toString())) > 0
    }

    fun deleteMedPreset(presetId: Long): Boolean =
        writableDatabase.delete("cards", "id = ? AND is_builtin = 3", arrayOf(presetId.toString())) > 0

    private fun summarizeMedPresetJson(jsonStr: String): String = try {
        val arr = JSONObject(jsonStr).optJSONArray("items") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val n = o.optString("name").trim()
            val q = o.optString("qty").trim()
            if (n.isEmpty()) null else if (q.isNotEmpty()) "$n ($q)" else n
        }.joinToString(", ")
    } catch (_: Exception) { "" }

    fun searchMedPresets(query: String): List<MedPresetSample> {
        val q = query.trim().lowercase()
        val combined = mutableListOf<MedPresetSample>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, fio, json_data FROM cards WHERE is_builtin = 3 ORDER BY timestamp DESC",
            null
        )
        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val title = cursor.getString(1) ?: ""
            val jd = cursor.getString(2) ?: "{\"items\":[]}"
            val summary = summarizeMedPresetJson(jd)
            if (q.isEmpty() || title.lowercase().contains(q) || summary.lowercase().contains(q)) {
                combined.add(MedPresetSample(id, title, summary, jd, isCustom = true))
            }
        }
        cursor.close()
        combined.addAll(builtInMedPresets.filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.itemsSummary.lowercase().contains(q)
        })
        return combined
    }

    private fun makeMedPreset(id: Long, title: String, vararg items: Triple<String, String, String>): MedPresetSample {
        val arr = JSONArray()
        items.forEach { (name, qty, route) ->
            arr.put(JSONObject().apply {
                put("name", name)
                put("qty", qty)
                put("route", route)
                put("note", "")
            })
        }
        val jd = JSONObject().apply { put("items", arr) }.toString()
        return MedPresetSample(id, title, summarizeMedPresetJson(jd), jd, isCustom = false)
    }

    private val builtInMedPresets: List<MedPresetSample> = emptyList()

    fun deleteCard(cardId: Long): Boolean =
        writableDatabase.delete("cards", "id = ? AND is_builtin = 0", arrayOf(cardId.toString())) > 0

    // Клиническая безопасность: автоподстановка ТОЛЬКО при 100% точном совпадении ФИО
    fun getBestCardForPatient(fio: String): String? {
        val cleanFio = fio.trim().lowercase()
        if (cleanFio.length < 3) return null
        val cursor = readableDatabase.rawQuery(
            "SELECT id, score, json_data FROM cards WHERE is_builtin = 0 AND fio = ? ORDER BY timestamp DESC LIMIT 5",
            arrayOf(cleanFio)
        )
        val list = mutableListOf<Pair<Int, String>>()
        while (cursor.moveToNext()) list.add(cursor.getInt(1) to cursor.getString(2))
        cursor.close()
        if (list.isEmpty()) return null

        val bestScored = list.maxByOrNull { it.first }
        return if (bestScored != null && bestScored.first >= 60) bestScored.second else list[0].second
    }

    fun searchPatientSummaries(query: String): List<PatientSummary> {
        val q = query.trim().lowercase()
        val groups = LinkedHashMap<String, MutableList<Triple<String, Long, String>>>()
        val cursor = readableDatabase.rawQuery(
            "SELECT fio, birth_date, timestamp, json_data FROM cards WHERE is_builtin = 0 ORDER BY timestamp DESC",
            null
        )
        while (cursor.moveToNext()) {
            val fio = (cursor.getString(0) ?: "").trim().lowercase()
            if (fio.isEmpty()) continue
            val bDate = cursor.getString(1) ?: ""
            val ts = cursor.getLong(2)
            val jd = cursor.getString(3) ?: "{}"
            groups.getOrPut(fio) { mutableListOf() }.add(Triple(bDate, ts, jd))
        }
        cursor.close()

        val results = mutableListOf<PatientSummary>()
        for ((fio, items) in groups) {
            val matches = q.isEmpty() || fio.contains(q) || items.any { it.third.lowercase().contains(q) }
            if (!matches) continue
            val latest = items[0]
            val j = try { JSONObject(latest.third) } catch (_: Exception) { JSONObject() }
            results.add(
                PatientSummary(
                    fio = fio,
                    birthDate = latest.first,
                    callCount = items.size,
                    lastTimestamp = latest.second,
                    lastReason = j.optString("diagnosis").ifEmpty { j.optString("callReason") }
                )
            )
            if (results.size >= 40) break
        }
        return results
    }

    fun getPatientHistory(fio: String): List<CardHistoryItem> {
        val list = mutableListOf<CardHistoryItem>()
        val cursor = readableDatabase.query("cards", arrayOf("id", "timestamp", "score", "json_data", "is_builtin"), "fio = ? AND is_builtin = 0", arrayOf(fio.trim().lowercase()), null, null, "timestamp DESC", "15")
        while (cursor.moveToNext()) list.add(CardHistoryItem(cursor.getLong(0), cursor.getLong(1), cursor.getInt(2), cursor.getString(3), cursor.getInt(4) == 1))
        cursor.close()
        return list
    }

    fun exportDatabaseToJson(): String {
        val cursor = readableDatabase.rawQuery("SELECT fio, birth_date, timestamp, score, json_data, is_builtin FROM cards WHERE is_builtin IN (0, 2, 3)", null)
        val arr = JSONArray()
        while (cursor.moveToNext()) {
            arr.put(JSONObject().apply {
                put("fio", cursor.getString(0)); put("birth_date", cursor.getString(1))
                put("timestamp", cursor.getLong(2)); put("score", cursor.getInt(3))
                put("json_data", cursor.getString(4)); put("is_builtin", cursor.getInt(5))
            })
        }
        cursor.close()
        return arr.toString()
    }

    // Импорт с проверкой на дубликаты (архив, личные шаблоны и наборы препаратов)
    fun importDatabaseFromJson(jsonStr: String): Int {
        val arr = JSONArray(jsonStr)
        val db = writableDatabase
        var count = 0

        val existingKeys = HashSet<String>()
        val cur = db.rawQuery("SELECT fio, timestamp, is_builtin FROM cards WHERE is_builtin IN (0, 2, 3)", null)
        while (cur.moveToNext()) {
            val efio = cur.getString(0).trim().lowercase()
            val ets = cur.getLong(1)
            val eisb = cur.getInt(2)
            existingKeys.add(when (eisb) {
                2 -> "tpl_$efio"
                3 -> "med_$efio"
                else -> "card_${efio}_$ets"
            })
        }
        cur.close()

        db.beginTransaction()
        try {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rawB = obj.optInt("is_builtin", 0)
                val isB = when (rawB) { 2 -> 2; 3 -> 3; else -> 0 }
                val fio = if (isB == 2 || isB == 3) obj.optString("fio").trim() else obj.optString("fio").trim().lowercase()
                val jd = obj.optString("json_data").trim()
                val ts = obj.optLong("timestamp", System.currentTimeMillis())

                if (fio.isNotEmpty() && jd.isNotEmpty()) {
                    val key = when (isB) {
                        2 -> "tpl_${fio.lowercase()}"
                        3 -> "med_${fio.lowercase()}"
                        else -> "card_${fio}_$ts"
                    }
                    if (!existingKeys.contains(key)) {
                        existingKeys.add(key)
                        db.insert("cards", null, ContentValues().apply {
                            put("fio", fio)
                            put("birth_date", obj.optString("birth_date"))
                            put("timestamp", ts)
                            put("score", obj.optInt("score", 80))
                            put("json_data", jd)
                            put("is_builtin", isB)
                        })
                        count++
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
        return count
    }

    fun getBuiltinTemplateCountOnly(): Int = builtInTemplates.size

    fun searchBuiltInTemplates(query: String): List<BestCardSample> {
        val q = query.trim().lowercase()
        val combined = mutableListOf<BestCardSample>()
        val cursor = readableDatabase.rawQuery(
            "SELECT id, fio, json_data FROM cards WHERE is_builtin = 2 ORDER BY timestamp DESC",
            null
        )
        while (cursor.moveToNext()) {
            val id = cursor.getLong(0)
            val title = cursor.getString(1) ?: ""
            val jd = cursor.getString(2) ?: "{}"
            val j = try { JSONObject(jd) } catch (_: Exception) { JSONObject() }
            val diag = j.optString("diagnosis")
            val mkb = j.optString("mkb").ifEmpty { diag }
            if (q.isEmpty() || title.lowercase().contains(q) || diag.lowercase().contains(q) || mkb.lowercase().contains(q) || jd.lowercase().contains(q)) {
                combined.add(BestCardSample(id, title, diag, mkb, jd, isCustom = true))
            }
        }
        cursor.close()
        combined.addAll(builtInTemplates.filter {
            q.isEmpty() || it.title.lowercase().contains(q) || it.diagnosis.lowercase().contains(q) || it.mkb.lowercase().contains(q)
        })
        return combined
    }

    

    private val builtInTemplates: List<BestCardSample> by lazy {
        return@lazy loadBuiltinTemplatesFromAssets()
    }
}