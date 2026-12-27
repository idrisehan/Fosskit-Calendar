package com.fosskit.calendar.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fosskit.calendar.ui.theme.AppAccent
import com.fosskit.calendar.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fosskit_calendar_prefs"
)

enum class CalendarViewMode(val label: String) {
    MONTH("Month"),
    WEEK("Week"),
    DAY("Day"),
    AGENDA("Agenda")
}

data class CalendarPreferences(
    val themeMode: AppThemeMode = AppThemeMode.OLED,
    val accent: AppAccent = AppAccent.MONOCHROME,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    val use24HourFormat: Boolean = false,
    val showWeekNumbers: Boolean = false,
    val defaultReminderMinutes: Int = ReminderOption.MIN_10.minutesBefore,
    val defaultView: CalendarViewMode = CalendarViewMode.MONTH
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_WEEK_NUMBERS = booleanPreferencesKey("show_week_numbers")
        val DEFAULT_REMINDER = intPreferencesKey("default_reminder_minutes")
        val DEFAULT_VIEW = stringPreferencesKey("default_view")
    }

    val preferencesFlow: Flow<CalendarPreferences> = context.dataStore.data.map { prefs ->
        CalendarPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
                ?: AppThemeMode.OLED,
            accent = prefs[Keys.ACCENT]
                ?.let { name -> AppAccent.entries.firstOrNull { it.name == name } }
                ?: AppAccent.MONOCHROME,
            firstDayOfWeek = prefs[Keys.FIRST_DAY_OF_WEEK]
                ?.let { name -> runCatching { DayOfWeek.valueOf(name) }.getOrNull() }
                ?: DayOfWeek.SUNDAY,
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            showWeekNumbers = prefs[Keys.SHOW_WEEK_NUMBERS] ?: false,
            defaultReminderMinutes = prefs[Keys.DEFAULT_REMINDER]
                ?: ReminderOption.MIN_10.minutesBefore,
            defaultView = prefs[Keys.DEFAULT_VIEW]
                ?.let { name -> CalendarViewMode.entries.firstOrNull { it.name == name } }
                ?: CalendarViewMode.MONTH
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccent(accent: AppAccent) {
        context.dataStore.edit { it[Keys.ACCENT] = accent.name }
    }

    suspend fun setFirstDayOfWeek(day: DayOfWeek) {
        context.dataStore.edit { it[Keys.FIRST_DAY_OF_WEEK] = day.name }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setShowWeekNumbers(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_WEEK_NUMBERS] = enabled }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REMINDER] = minutes }
    }

    suspend fun setDefaultView(view: CalendarViewMode) {
        context.dataStore.edit { it[Keys.DEFAULT_VIEW] = view.name }
    }
}