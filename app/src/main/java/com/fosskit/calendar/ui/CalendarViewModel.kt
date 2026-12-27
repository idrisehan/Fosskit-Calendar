package com.fosskit.calendar.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fosskit.calendar.data.CalendarDatabase
import com.fosskit.calendar.data.CalendarPreferences
import com.fosskit.calendar.data.CalendarViewMode
import com.fosskit.calendar.data.EventEntity
import com.fosskit.calendar.data.IcsHelper
import com.fosskit.calendar.data.JsonBackupHelper
import com.fosskit.calendar.data.PreferencesManager
import com.fosskit.calendar.receiver.CalendarWidgetProvider
import com.fosskit.calendar.receiver.ReminderScheduler
import com.fosskit.calendar.ui.theme.AppAccent
import com.fosskit.calendar.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CalendarDatabase.getInstance(application)
    val eventDao = database.eventDao()
    val preferencesManager = PreferencesManager(application)

    val preferences: StateFlow<CalendarPreferences> = preferencesManager.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarPreferences()
        )

    val allEvents: StateFlow<List<EventEntity>> = eventDao.getAllEvents()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _displayedMonth = MutableStateFlow(YearMonth.now())
    val displayedMonth: StateFlow<YearMonth> = _displayedMonth.asStateFlow()

    private val _viewMode = MutableStateFlow(CalendarViewMode.MONTH)
    val viewMode: StateFlow<CalendarViewMode> = _viewMode.asStateFlow()

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _displayedMonth.value = YearMonth.from(date)
    }

    fun selectYearMonth(yearMonth: YearMonth) {
        _displayedMonth.value = yearMonth
        val day = _selectedDate.value.dayOfMonth.coerceAtMost(yearMonth.lengthOfMonth())
        _selectedDate.value = yearMonth.atDay(day)
    }

    fun setViewMode(mode: CalendarViewMode) {
        _viewMode.value = mode
    }

    fun goToToday() {
        val today = LocalDate.now()
        _selectedDate.value = today
        _displayedMonth.value = YearMonth.from(today)
    }

    fun nextPeriod() {
        when (_viewMode.value) {
            CalendarViewMode.MONTH -> {
                val nextMonth = _displayedMonth.value.plusMonths(1)
                _displayedMonth.value = nextMonth
                _selectedDate.value = nextMonth.atDay(1)
            }
            CalendarViewMode.WEEK -> selectDate(_selectedDate.value.plusWeeks(1))
            CalendarViewMode.DAY -> selectDate(_selectedDate.value.plusDays(1))
            CalendarViewMode.AGENDA -> {
                val nextMonth = _displayedMonth.value.plusMonths(1)
                _displayedMonth.value = nextMonth
            }
        }
    }

    fun previousPeriod() {
        when (_viewMode.value) {
            CalendarViewMode.MONTH -> {
                val prevMonth = _displayedMonth.value.minusMonths(1)
                _displayedMonth.value = prevMonth
                _selectedDate.value = prevMonth.atDay(1)
            }
            CalendarViewMode.WEEK -> selectDate(_selectedDate.value.minusWeeks(1))
            CalendarViewMode.DAY -> selectDate(_selectedDate.value.minusDays(1))
            CalendarViewMode.AGENDA -> {
                val prevMonth = _displayedMonth.value.minusMonths(1)
                _displayedMonth.value = prevMonth
            }
        }
    }

    // Event CRUD with automatic reminder scheduling + widget refresh
    fun saveEvent(event: EventEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val insertedId = eventDao.insertEvent(event)
            val finalId = if (event.id != 0L) event.id else insertedId
            val savedEvent = event.copy(id = finalId)
            ReminderScheduler.scheduleReminder(getApplication(), savedEvent)
            CalendarWidgetProvider.refreshAll(getApplication())
            onSaved(finalId)
        }
    }

    fun deleteEvent(event: EventEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(getApplication(), event.id)
            eventDao.deleteEvent(event)
            CalendarWidgetProvider.refreshAll(getApplication())
            onDeleted()
        }
    }

    suspend fun exportEventsToIcs(): String {
        val events = eventDao.getAllEventsSync()
        return IcsHelper.exportToIcs(events)
    }

    fun importEventsFromIcs(icsContent: String, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val parsed = IcsHelper.importFromIcs(icsContent)
            parsed.forEach { event ->
                val id = eventDao.insertEvent(event)
                ReminderScheduler.scheduleReminder(getApplication(), event.copy(id = id))
            }
            CalendarWidgetProvider.refreshAll(getApplication())
            onComplete(parsed.size)
        }
    }

    suspend fun exportEventsToJson(): String {
        val events = eventDao.getAllEventsSync()
        return JsonBackupHelper.exportToJson(events)
    }

    fun importEventsFromJson(jsonContent: String, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val parsed = JsonBackupHelper.importFromJson(jsonContent)
            parsed.forEach { event ->
                val id = eventDao.insertEvent(event)
                ReminderScheduler.scheduleReminder(getApplication(), event.copy(id = id))
            }
            CalendarWidgetProvider.refreshAll(getApplication())
            onComplete(parsed.size)
        }
    }

    // Preference setters (used in Settings in Batch 6)
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        preferencesManager.setThemeMode(mode)
    }

    fun setAccent(accent: AppAccent) = viewModelScope.launch {
        preferencesManager.setAccent(accent)
    }

    fun setFirstDayOfWeek(day: DayOfWeek) = viewModelScope.launch {
        preferencesManager.setFirstDayOfWeek(day)
    }

    fun setUse24HourFormat(enabled: Boolean) = viewModelScope.launch {
        preferencesManager.setUse24HourFormat(enabled)
    }

    fun setShowWeekNumbers(enabled: Boolean) = viewModelScope.launch {
        preferencesManager.setShowWeekNumbers(enabled)
    }

    fun setDefaultReminderMinutes(minutes: Int) = viewModelScope.launch {
        preferencesManager.setDefaultReminderMinutes(minutes)
    }
}