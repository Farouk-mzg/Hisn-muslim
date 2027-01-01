package com.hisndhikr.app.data.card

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisndhikr.app.domain.card.TimedGroup
import com.hisndhikr.app.domain.card.TimedGroupState
import com.hisndhikr.app.domain.card.TimedWindow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.cardDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "hisn_card_state")

/** A short anytime dhikr for the floating card. */
@Serializable
data class CardDhikr(
    val id: String,
    val text: String,
    val source: String = ""
)

/** User configuration for the floating-card pools. */
@Serializable
data class CardSettings(
    /** One timed card per this many short cards (default 2). */
    val ratioShortPerTimed: Int = 2,
    val morningStartMinute: Int = TimedGroup.MORNING.defaultStartMinute,
    val morningEndMinute: Int = TimedGroup.MORNING.defaultEndMinute,
    val eveningStartMinute: Int = TimedGroup.EVENING.defaultStartMinute,
    val eveningEndMinute: Int = TimedGroup.EVENING.defaultEndMinute,
    val sleepStartMinute: Int = TimedGroup.SLEEP.defaultStartMinute,
    val sleepEndMinute: Int = TimedGroup.SLEEP.defaultEndMinute,
    val enabledGroups: Set<String> = TimedGroup.entries.map { it.name }.toSet(),
    val disabledShortIds: Set<String> = emptySet(),
    val customShortAdhkar: List<CardDhikr> = emptyList()
) {
    fun windowFor(group: TimedGroup): TimedWindow = when (group) {
        TimedGroup.MORNING -> TimedWindow(morningStartMinute, morningEndMinute)
        TimedGroup.EVENING -> TimedWindow(eveningStartMinute, eveningEndMinute)
        TimedGroup.SLEEP -> TimedWindow(sleepStartMinute, sleepEndMinute)
    }

    fun windows(): Map<TimedGroup, TimedWindow> =
        TimedGroup.entries.associateWith { windowFor(it) }

    fun enabledTimedGroups(): Set<TimedGroup> =
        TimedGroup.entries.filter { it.name in enabledGroups }.toSet()
}

@Serializable
data class TimedGroupStateDto(
    val date: String = "",
    val doneIds: Set<String> = emptySet(),
    val returnedIds: Set<String> = emptySet(),
    val droppedIds: Set<String> = emptySet()
) {
    fun toDomain() = TimedGroupState(date, doneIds, returnedIds, droppedIds)

    companion object {
        fun fromDomain(state: TimedGroupState) = TimedGroupStateDto(
            state.date, state.doneIds, state.returnedIds, state.droppedIds
        )
    }
}

/** Persisted floating-card progress. */
@Serializable
data class CardState(
    val bagRemainingIds: List<String> = emptyList(),
    val bagLastId: String? = null,
    val shortSinceTimed: Int = 0,
    val timedStates: Map<String, TimedGroupStateDto> = emptyMap(),
    /** group name -> yyyy-MM-dd the group was last completed (for yawmiyati). */
    val completions: Map<String, String> = emptyMap()
) {
    fun timedState(group: TimedGroup): TimedGroupState =
        timedStates[group.name]?.toDomain() ?: TimedGroupState()

    fun withTimedState(group: TimedGroup, state: TimedGroupState): CardState =
        copy(timedStates = timedStates + (group.name to TimedGroupStateDto.fromDomain(state)))
}

class CardStateRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SETTINGS = stringPreferencesKey("card_settings_json")
        val STATE = stringPreferencesKey("card_state_json")
    }

    val settingsFlow: Flow<CardSettings> = context.cardDataStore.data.map { prefs ->
        prefs[Keys.SETTINGS]
            ?.let { runCatching { json.decodeFromString<CardSettings>(it) }.getOrNull() }
            ?: CardSettings()
    }

    val stateFlow: Flow<CardState> = context.cardDataStore.data.map { prefs ->
        prefs[Keys.STATE]
            ?.let { runCatching { json.decodeFromString<CardState>(it) }.getOrNull() }
            ?: CardState()
    }

    suspend fun settings(): CardSettings = settingsFlow.first()

    suspend fun state(): CardState = stateFlow.first()

    suspend fun saveSettings(settings: CardSettings) {
        context.cardDataStore.edit { prefs ->
            prefs[Keys.SETTINGS] = json.encodeToString(CardSettings.serializer(), settings)
        }
    }

    suspend fun saveState(state: CardState) {
        context.cardDataStore.edit { prefs ->
            prefs[Keys.STATE] = json.encodeToString(CardState.serializer(), state)
        }
    }

    /** Built-in curated short adhkar from assets. */
    fun builtInShortAdhkar(): List<CardDhikr> {
        return runCatching {
            val raw = context.assets.open("card_adhkar.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<List<CardDhikr>>(raw)
        }.getOrElse { emptyList() }
    }
}
