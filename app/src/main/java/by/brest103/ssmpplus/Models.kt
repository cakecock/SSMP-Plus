package by.brest103.ssmpplus

/**
 * Модели представления для списков в UI.
 * Раньше жили в DatabaseHelper, теперь используются поверх Room.
 */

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
