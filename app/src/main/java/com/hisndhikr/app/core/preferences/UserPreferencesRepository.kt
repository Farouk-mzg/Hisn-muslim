package com.hisndhikr.app.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisndhikr.app.data.models.CardShape
import com.hisndhikr.app.data.models.DhikrCategory
import com.hisndhikr.app.data.models.DhikrFont
import com.hisndhikr.app.data.models.OverlayColorTheme
import com.hisndhikr.app.data.models.SelectionOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hisn_dhikr_prefs")

data class UserSettings(
    val remindersEnabled: Boolean = false,
    val intervalMinutes: Int = 20,
    val displayDurationSeconds: Int = 8,
    val verticalPositionPercent: Int = 14,
    val cardWidthPercent: Int = 100,
    val cardPaddingDp: Int = 4,
    val cardFontSizeSp: Int = 17,
    val cardOpacityPercent: Int = 97,
    val colorTheme: OverlayColorTheme = OverlayColorTheme.IVORY,
    val selectionOrder: SelectionOrder = SelectionOrder.SEQUENTIAL,
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 6,
    val selectedCategories: Set<DhikrCategory> = DhikrCategory.entries
        .filterNot { it.isTimeBound }
        .toSet(),
    val lastSequenceIndex: Int = 0,
    val dhikrFont: DhikrFont = DhikrFont.AMIRI,
    val cardShape: CardShape = CardShape.BANNER
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val DISPLAY_DURATION_SECONDS = intPreferencesKey("display_duration_seconds")
        val VERTICAL_POSITION_PERCENT = intPreferencesKey("vertical_position_percent")
        val CARD_WIDTH_PERCENT = intPreferencesKey("card_width_percent")
        val CARD_PADDING_DP = intPreferencesKey("card_padding_dp")
        val CARD_FONT_SIZE_SP = intPreferencesKey("card_font_size_sp_v3")
        val CARD_OPACITY_PERCENT = intPreferencesKey("card_opacity_percent")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val SELECTION_ORDER = stringPreferencesKey("selection_order")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_HOUR = intPreferencesKey("quiet_start_hour")
        val QUIET_END_HOUR = intPreferencesKey("quiet_end_hour")
        val SELECTED_CATEGORIES = stringSetPreferencesKey("selected_categories")
        val LAST_SEQUENCE_INDEX = intPreferencesKey("last_sequence_index")
        val CARD_SHAPE = stringPreferencesKey("card_shape")
        val DHIKR_FONT = stringPreferencesKey("dhikr_font")
        val FAVORITE_ITEM_IDS = stringSetPreferencesKey("favorite_item_ids")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val default = UserSettings()
        val categories = prefs[Keys.SELECTED_CATEGORIES]
            ?.mapNotNull { name -> runCatching { DhikrCategory.valueOf(name) }.getOrNull() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: default.selectedCategories

        UserSettings(
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: default.remindersEnabled,
            intervalMinutes = (prefs[Keys.INTERVAL_MINUTES] ?: default.intervalMinutes).coerceIn(1, 240),
            displayDurationSeconds = (prefs[Keys.DISPLAY_DURATION_SECONDS] ?: default.displayDurationSeconds).coerceIn(3, 45),
            verticalPositionPercent = (prefs[Keys.VERTICAL_POSITION_PERCENT] ?: default.verticalPositionPercent).coerceIn(6, 82),
            cardWidthPercent = (prefs[Keys.CARD_WIDTH_PERCENT] ?: default.cardWidthPercent).coerceIn(50, 100),
            cardPaddingDp = (prefs[Keys.CARD_PADDING_DP] ?: default.cardPaddingDp).coerceIn(0, 14),
            cardFontSizeSp = (prefs[Keys.CARD_FONT_SIZE_SP] ?: default.cardFontSizeSp).coerceIn(12, 28),
            cardOpacityPercent = (prefs[Keys.CARD_OPACITY_PERCENT] ?: default.cardOpacityPercent).coerceIn(65, 100),
            colorTheme = prefs[Keys.COLOR_THEME]
                ?.let { runCatching { OverlayColorTheme.valueOf(it) }.getOrNull() }
                ?: default.colorTheme,
            selectionOrder = prefs[Keys.SELECTION_ORDER]
                ?.let { runCatching { SelectionOrder.valueOf(it) }.getOrNull() }
                ?: default.selectionOrder,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: default.quietHoursEnabled,
            quietStartHour = (prefs[Keys.QUIET_START_HOUR] ?: default.quietStartHour).coerceIn(0, 23),
            quietEndHour = (prefs[Keys.QUIET_END_HOUR] ?: default.quietEndHour).coerceIn(0, 23),
            selectedCategories = categories,
            cardShape = prefs[Keys.CARD_SHAPE]
                ?.let { runCatching { CardShape.valueOf(it) }.getOrNull() }
                ?: default.cardShape,
            dhikrFont = prefs[Keys.DHIKR_FONT]
                ?.let { runCatching { DhikrFont.valueOf(it) }.getOrNull() }
                ?: default.dhikrFont,
            lastSequenceIndex = prefs[Keys.LAST_SEQUENCE_INDEX] ?: 0
        )
    }

    suspend fun saveAll(settings: UserSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.INTERVAL_MINUTES] = settings.intervalMinutes.coerceIn(1, 240)
            prefs[Keys.DISPLAY_DURATION_SECONDS] = settings.displayDurationSeconds.coerceIn(3, 45)
            prefs[Keys.VERTICAL_POSITION_PERCENT] = settings.verticalPositionPercent.coerceIn(6, 82)
            prefs[Keys.CARD_WIDTH_PERCENT] = settings.cardWidthPercent.coerceIn(50, 100)
            prefs[Keys.CARD_PADDING_DP] = settings.cardPaddingDp.coerceIn(0, 14)
            prefs[Keys.CARD_FONT_SIZE_SP] = settings.cardFontSizeSp.coerceIn(12, 28)
            prefs[Keys.CARD_OPACITY_PERCENT] = settings.cardOpacityPercent.coerceIn(65, 100)
            prefs[Keys.CARD_SHAPE] = settings.cardShape.name
            prefs[Keys.DHIKR_FONT] = settings.dhikrFont.name
            prefs[Keys.COLOR_THEME] = settings.colorTheme.name
            prefs[Keys.SELECTION_ORDER] = settings.selectionOrder.name
            prefs[Keys.QUIET_HOURS_ENABLED] = settings.quietHoursEnabled
            prefs[Keys.QUIET_START_HOUR] = settings.quietStartHour.coerceIn(0, 23)
            prefs[Keys.QUIET_END_HOUR] = settings.quietEndHour.coerceIn(0, 23)
            prefs[Keys.SELECTED_CATEGORIES] = settings.selectedCategories
                .ifEmpty { UserSettings().selectedCategories }
                .map { it.name }
                .toSet()
        }
    }

    suspend fun resetToDefaults(keepRemindersEnabled: Boolean) {
        val d = UserSettings(remindersEnabled = keepRemindersEnabled)
        saveAll(d)
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setLastSequenceIndex(index: Int) {
        context.dataStore.edit { it[Keys.LAST_SEQUENCE_INDEX] = index.coerceAtLeast(0) }
    }

    /** Encyclopedia favorite item ids (e.g. "ch_027_17"). */
    val favoriteItemIdsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_ITEM_IDS] ?: emptySet()
    }

    suspend fun setFavorite(itemId: String, favorite: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_ITEM_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_ITEM_IDS] =
                if (favorite) current + itemId else current - itemId
        }
    }
}
