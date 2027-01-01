package com.hisndhikr.app.data.yawmiyati

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisndhikr.app.widgets.HisnWidgets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

private val Context.yawmiyatiDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "hisn_yawmiyati")

@Serializable
data class YawmiyatiData(
    val days: Map<String, Map<String, String>> = emptyMap(),
    val customItems: List<YawmiyatiCustomItem> = emptyList(),
    /** date -> total masbaha count that day (filled by the masbaha). */
    val masbahaTotals: Map<String, Int> = emptyMap(),
    val reminderEnabled: Boolean = true,
    val reminderTime: String = "21:00"
)

class YawmiyatiRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val DATA = stringPreferencesKey("yawmiyati_data_json")
    }

    val dataFlow: Flow<YawmiyatiData> = context.yawmiyatiDataStore.data.map { prefs ->
        prefs[Keys.DATA]
            ?.let { runCatching { json.decodeFromString<YawmiyatiData>(it) }.getOrNull() }
            ?: YawmiyatiData()
    }

    suspend fun data(): YawmiyatiData = dataFlow.first()

    suspend fun save(data: YawmiyatiData) {
        context.yawmiyatiDataStore.edit { prefs ->
            prefs[Keys.DATA] = json.encodeToString(YawmiyatiData.serializer(), data)
        }
        runCatching { HisnWidgets.refresh(context) }
    }

    suspend fun update(transform: (YawmiyatiData) -> YawmiyatiData) {
        save(transform(data()))
    }

    /** Answer one item for one date; late prayers stamp/clear their time. */
    suspend fun answer(dateKey: String, itemKey: String, value: String, nowTime: String) {
        update { data ->
            val day = (data.days[dateKey] ?: emptyMap()).toMutableMap()
            day[itemKey] = value
            val isPrayer = YawmiyatiCatalog.prayers.any { it.key == itemKey }
            if (isPrayer) {
                if (value == "late") {
                    if (day["${itemKey}_at"].isNullOrBlank()) day["${itemKey}_at"] = nowTime
                } else {
                    day.remove("${itemKey}_at")
                }
            }
            data.copy(days = data.days + (dateKey to day))
        }
    }

    /** Remove one answer (used by the prayers widget cycle back to blank). */
    suspend fun clearAnswer(dateKey: String, itemKey: String) {
        update { data ->
            val day = (data.days[dateKey] ?: emptyMap()).toMutableMap()
            day.remove(itemKey)
            day.remove("${itemKey}_at")
            data.copy(days = data.days + (dateKey to day))
        }
    }

    suspend fun setPrayerLateTime(dateKey: String, itemKey: String, time: String) {
        update { data ->
            val day = (data.days[dateKey] ?: emptyMap()).toMutableMap()
            day["${itemKey}_at"] = time
            data.copy(days = data.days + (dateKey to day))
        }
    }

    suspend fun addCustomItem(name: String) {
        val trimmed = name.trim().take(60)
        if (trimmed.isEmpty()) return
        update { data ->
            data.copy(
                customItems = data.customItems + YawmiyatiCustomItem(
                    k = "c_${System.currentTimeMillis()}",
                    name = trimmed
                )
            )
        }
    }

    suspend fun archiveCustomItem(key: String) {
        update { data ->
            data.copy(
                customItems = data.customItems.map {
                    if (it.k == key) it.copy(archived = true) else it
                }
            )
        }
    }

    suspend fun addMasbahaCount(dateKey: String, delta: Int) {
        if (delta == 0) return
        update { data ->
            val total = (data.masbahaTotals[dateKey] ?: 0) + delta
            data.copy(masbahaTotals = data.masbahaTotals + (dateKey to total.coerceAtLeast(0)))
        }
    }

    // --- Feedback pools ---------------------------------------------------

    @Volatile
    private var cachedPools: Map<String, List<FeedbackEntry>>? = null

    fun feedbackPools(): Map<String, List<FeedbackEntry>> {
        cachedPools?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open("yawmiyati_feedback.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<Map<String, List<FeedbackEntry>>>(raw)
        }.getOrElse { emptyMap() }
        cachedPools = loaded
        return loaded
    }

    // --- Backup -----------------------------------------------------------

    /**
     * Export in the original yawmiyati backup shape ({data, custom}) so the
     * text stays portable, plus masbaha totals under their own key.
     */
    fun exportBackup(data: YawmiyatiData): String {
        val payload = JsonObject(
            mapOf(
                "data" to json.encodeToJsonElement(
                    kotlinx.serialization.serializer<Map<String, Map<String, String>>>(),
                    data.days
                ),
                "custom" to json.encodeToJsonElement(
                    kotlinx.serialization.serializer<List<YawmiyatiCustomItem>>(),
                    data.customItems
                ),
                "masbaha" to json.encodeToJsonElement(
                    kotlinx.serialization.serializer<Map<String, Int>>(),
                    data.masbahaTotals
                )
            )
        )
        return payload.toString()
    }

    /**
     * Import a backup in the original {data, custom} shape (old yawmiyati
     * backups included: lunch/dinner are mapped to the combined food item).
     * Returns null when the text is not a valid backup. Replaces current
     * days/custom items, like the original; reminder settings are kept.
     */
    fun parseBackup(text: String, current: YawmiyatiData): YawmiyatiData? {
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            ?: return null
        val dataElement = root["data"] ?: return null
        val days = runCatching {
            json.decodeFromJsonElement<Map<String, Map<String, String>>>(dataElement)
        }.getOrNull() ?: return null
        val custom = root["custom"]?.let {
            runCatching {
                json.decodeFromJsonElement<List<YawmiyatiCustomItem>>(it)
            }.getOrNull()
        } ?: emptyList()
        val masbaha = root["masbaha"]?.let {
            runCatching {
                json.decodeFromJsonElement<Map<String, Int>>(it)
            }.getOrNull()
        } ?: emptyMap()
        return current.copy(
            days = YawmiyatiLogic.sanitizeDays(days),
            customItems = custom.filter { it.k.isNotBlank() && it.name.isNotBlank() },
            masbahaTotals = masbaha.filterValues { it >= 0 }
        )
    }
}
