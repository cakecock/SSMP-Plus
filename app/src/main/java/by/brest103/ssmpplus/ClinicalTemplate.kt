package by.brest103.ssmpplus

import org.json.JSONObject

/**
 * Клинический шаблон СМП — типизированная замена JSONObject.
 * Все поля соответствуют ключам в templates_builtin.json -> jsonData.
 * Пустые строки допускаются (означают «не заполнять/очистить поле»).
 */
data class ClinicalTemplate(
    val id: Long,
    val title: String,
    val diagnosis: String,
    val mkb: String,
    val complaints: String = "",
    val anamnesis: String = "",
    val pastDiseases: String = "ИБС, АГ",
    val allergy: String = "НЕТ",
    val generalState: String = "Удовлетворительное",
    val consciousness: String = "Ясное",
    val position: String = "АКТИВНОЕ",
    val positionDescription: String = "",
    val behavior: String = "СПОКОЙНОЕ",
    val glasgowScore: String = "15",
    val bp: String = "130/80",
    val bpAdapted: String = "120/80",
    val pulse: String = "78",
    val pulseExists: String = "ДА",
    val rr: String = "16",
    val temp: String = "36.6",
    val saturation: String = "98",
    val glucose: String = "5.4",
    val heartSounds: String = "Ритмичные, Ясные",
    val lungs: String = "Свободное, Везикулярное",
    val percussion: String = "Ясный легочный звук",
    val abdomen: String = "Участвует в акте дыхания, Мягкий, Безболезненный",
    val skin: String = "Теплая, Сухая, Нормальная",
    val tongue: String = "Чистые",
    val mucous: String = "Бледно-розовые",
    val pupils: String = "",
    val lightReaction: String = "ДА",
    val speech: String = "СОХРАНЕНА",
    val face: String = "СИММЕТРИЧНОЕ",
    val gait: String = "СВОБОДНАЯ",
    val nystagmus: String = "НЕТ",
    val muscleTone: String = "Нормальный",
    val pathologicalReflexes: String = "Отрицательные",
    val meningealSymptoms: String = "Отрицательные",
    val plegia: String = "Нет",
    val rash: String = "НЕТ",
    val ascites: String = "НЕТ",
    val edema: String = "НЕТ",
    val edemaDescription: String = "",
    val alcohol: String = "НЕТ",
    val acetone: String = "НЕТ",
    val peritoneal: String = "НЕТ",
    val liver: String = "НЕ УВЕЛИЧЕНА",
    val urination: String = "НЕ НАРУШЕНО",
    val stool: String = "НЕ НАРУШЕН",
    val localStatus: String = "",
    val ecgBefore: String = "Ритм синусовый, правильный, ЧСС 78 в мин. Острой очаговой патологии нет.",
    val ecgAfter: String = "Без динамики.",
    val attack: String = "КУПИРОВАН",
    val therapyEffect: String = "УЛУЧШЕНИЕ",
    val callResult: String = "ОСТАВЛЕН НА МЕСТЕ",
    val recommendedTherapy: String = "",
    val remarks: String = ""
) {
    /**
     * Создаёт ClinicalTemplate из JSONObject (парсинг из JSON-ассета).
     */
    companion object {
        fun fromJsonObject(obj: JSONObject): ClinicalTemplate {
            val jsonDataStr = obj.getString("jsonData")
            val data = JSONObject(jsonDataStr)
            
            fun get(key: String): String = data.optString(key, "")
            
            return ClinicalTemplate(
                id = obj.getLong("id"),
                title = obj.getString("title"),
                diagnosis = obj.getString("diagnosis"),
                mkb = obj.getString("mkb"),
                complaints = get("complaints"),
                anamnesis = get("anamnesis"),
                pastDiseases = get("pastDiseases").ifEmpty { "ИБС, АГ" },
                allergy = get("allergy").ifEmpty { "НЕТ" },
                generalState = get("generalState").ifEmpty { "Удовлетворительное" },
                consciousness = get("consciousness").ifEmpty { "Ясное" },
                position = get("position").ifEmpty { "АКТИВНОЕ" },
                positionDescription = get("positionDescription"),
                behavior = get("behavior").ifEmpty { "СПОКОЙНОЕ" },
                glasgowScore = get("glasgowScore").ifEmpty { "15" },
                bp = get("bp").ifEmpty { "130/80" },
                bpAdapted = get("bpAdapted").ifEmpty { "120/80" },
                pulse = get("pulse").ifEmpty { "78" },
                pulseExists = get("pulseExists").ifEmpty { "ДА" },
                rr = get("rr").ifEmpty { "16" },
                temp = get("temp").ifEmpty { "36.6" },
                saturation = get("saturation").ifEmpty { "98" },
                glucose = get("glucose").ifEmpty { "5.4" },
                heartSounds = get("heartSounds").ifEmpty { "Ритмичные, Ясные" },
                lungs = get("lungs").ifEmpty { "Свободное, Везикулярное" },
                percussion = get("percussion").ifEmpty { "Ясный легочный звук" },
                abdomen = get("abdomen").ifEmpty { "Участвует в акте дыхания, Мягкий, Безболезненный" },
                skin = get("skin").ifEmpty { "Теплая, Сухая, Нормальная" },
                tongue = get("tongue").ifEmpty { "Чистые" },
                mucous = get("mucous").ifEmpty { "Бледно-розовые" },
                pupils = get("pupils"),
                lightReaction = get("lightReaction").ifEmpty { "ДА" },
                speech = get("speech").ifEmpty { "СОХРАНЕНА" },
                face = get("face").ifEmpty { "СИММЕТРИЧНОЕ" },
                gait = get("gait").ifEmpty { "СВОБОДНАЯ" },
                nystagmus = get("nystagmus").ifEmpty { "НЕТ" },
                muscleTone = get("muscleTone").ifEmpty { "Нормальный" },
                pathologicalReflexes = get("pathologicalReflexes").ifEmpty { "Отрицательные" },
                meningealSymptoms = get("meningealSymptoms").ifEmpty { "Отрицательные" },
                plegia = get("plegia").ifEmpty { "Нет" },
                rash = get("rash").ifEmpty { "НЕТ" },
                ascites = get("ascites").ifEmpty { "НЕТ" },
                edema = get("edema").ifEmpty { "НЕТ" },
                edemaDescription = get("edemaDescription"),
                alcohol = get("alcohol").ifEmpty { "НЕТ" },
                acetone = get("acetone").ifEmpty { "НЕТ" },
                peritoneal = get("peritoneal").ifEmpty { "НЕТ" },
                liver = get("liver").ifEmpty { "НЕ УВЕЛИЧЕНА" },
                urination = get("urination").ifEmpty { "НЕ НАРУШЕНО" },
                stool = get("stool").ifEmpty { "НЕ НАРУШЕН" },
                localStatus = get("localStatus"),
                ecgBefore = get("ecgBefore").ifEmpty { "Ритм синусовый, правильный, ЧСС 78 в мин. Острой очаговой патологии нет." },
                ecgAfter = get("ecgAfter").ifEmpty { "Без динамики." },
                attack = get("attack").ifEmpty { "КУПИРОВАН" },
                therapyEffect = get("therapyEffect").ifEmpty { "УЛУЧШЕНИЕ" },
                callResult = get("callResult").ifEmpty { "ОСТАВЛЕН НА МЕСТЕ" },
                recommendedTherapy = get("recommendedTherapy"),
                remarks = get("remarks")
            )
        }
    }

    /**
     * Преобразует в JSONObject для сохранения в JSON (jsonData).
     */
    fun toJsonObject(): JSONObject {
        return JSONObject().apply {
            put("diagnosis", diagnosis)
            put("mkb", mkb)
            put("complaints", complaints)
            put("anamnesis", anamnesis)
            put("pastDiseases", pastDiseases)
            put("allergy", allergy)
            put("generalState", generalState)
            put("consciousness", consciousness)
            put("position", position)
            if (positionDescription.isNotEmpty()) put("positionDescription", positionDescription)
            put("behavior", behavior)
            put("glasgowScore", glasgowScore)
            put("bp", bp)
            put("bpAdapted", bpAdapted)
            put("pulse", pulse)
            put("pulseExists", pulseExists)
            put("rr", rr)
            put("temp", temp.replace(',', '.'))
            put("saturation", saturation)
            put("glucose", glucose.replace(',', '.'))
            put("heartSounds", heartSounds)
            put("lungs", lungs)
            put("percussion", percussion)
            put("abdomen", abdomen)
            put("skin", skin)
            put("tongue", tongue)
            put("mucous", mucous)
            put("pupils", pupils)
            put("lightReaction", lightReaction)
            put("speech", speech)
            put("face", face)
            put("gait", gait)
            put("nystagmus", nystagmus)
            put("muscleTone", muscleTone)
            put("pathologicalReflexes", pathologicalReflexes)
            put("meningealSymptoms", meningealSymptoms)
            put("plegia", plegia)
            put("rash", rash)
            put("ascites", ascites)
            put("edema", edema)
            if (edemaDescription.isNotEmpty()) put("edemaDescription", edemaDescription)
            put("alcohol", alcohol)
            put("acetone", acetone)
            put("peritoneal", peritoneal)
            put("liver", liver)
            put("urination", urination)
            put("stool", stool)
            put("localStatus", localStatus)
            put("ecgBefore", ecgBefore)
            put("ecgAfter", ecgAfter)
            put("attack", attack)
            put("therapyEffect", therapyEffect)
            put("callResult", callResult)
            if (recommendedTherapy.isNotEmpty()) put("recommendedTherapy", recommendedTherapy)
            if (remarks.isNotEmpty()) put("remarks", remarks)
        }
    }

    /**
     * Преобразует в Map для удобства работы в автозаполнении (data[key] = value).
     * Пустые строки включаются, чтобы автозаполнитель мог их обработать через getDataVal.
     */
    fun toDataMap(): Map<String, String> {
        return mapOf(
            "diagnosis" to diagnosis,
            "mkb" to mkb,
            "complaints" to complaints,
            "anamnesis" to anamnesis,
            "pastDiseases" to pastDiseases,
            "allergy" to allergy,
            "generalState" to generalState,
            "consciousness" to consciousness,
            "position" to position,
            "positionDescription" to positionDescription,
            "behavior" to behavior,
            "glasgowScore" to glasgowScore,
            "bp" to bp,
            "bpAdapted" to bpAdapted,
            "pulse" to pulse,
            "pulseExists" to pulseExists,
            "rr" to rr,
            "temp" to temp,
            "saturation" to saturation,
            "glucose" to glucose,
            "heartSounds" to heartSounds,
            "lungs" to lungs,
            "percussion" to percussion,
            "abdomen" to abdomen,
            "skin" to skin,
            "tongue" to tongue,
            "mucous" to mucous,
            "pupils" to pupils,
            "lightReaction" to lightReaction,
            "speech" to speech,
            "face" to face,
            "gait" to gait,
            "nystagmus" to nystagmus,
            "muscleTone" to muscleTone,
            "pathologicalReflexes" to pathologicalReflexes,
            "meningealSymptoms" to meningealSymptoms,
            "plegia" to plegia,
            "rash" to rash,
            "ascites" to ascites,
            "edema" to edema,
            "edemaDescription" to edemaDescription,
            "alcohol" to alcohol,
            "acetone" to acetone,
            "peritoneal" to peritoneal,
            "liver" to liver,
            "urination" to urination,
            "stool" to stool,
            "localStatus" to localStatus,
            "ecgBefore" to ecgBefore,
            "ecgAfter" to ecgAfter,
            "attack" to attack,
            "therapyEffect" to therapyEffect,
            "callResult" to callResult,
            "recommendedTherapy" to recommendedTherapy,
            "remarks" to remarks
        )
    }
}