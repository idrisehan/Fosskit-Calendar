package com.fosskit.calendar.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

enum class RecurrenceRule(val label: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly");

    companion object {
        fun fromName(name: String): RecurrenceRule =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class ReminderOption(val label: String, val minutesBefore: Int) {
    NONE("No reminder", -1),
    AT_TIME("At time of event", 0),
    MIN_10("10 minutes before", 10),
    MIN_30("30 minutes before", 30),
    HOUR_1("1 hour before", 60),
    DAY_1("1 day before", 1440);

    companion object {
        fun fromMinutes(minutes: Int): ReminderOption =
            entries.firstOrNull { it.minutesBefore == minutes } ?: NONE
    }
}

enum class EventColor(val label: String, val hex: Long) {
    WHITE("Monochrome", 0xFFFFFFFF),
    BLUE("Ocean Blue", 0xFF3B82F6),
    EMERALD("Emerald", 0xFF10B981),
    VIOLET("Violet", 0xFF8B5CF6),
    AMBER("Amber", 0xFFF59E0B),
    CRIMSON("Crimson", 0xFFEF4444)
}

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val isAllDay: Boolean = false,
    val recurrence: String = RecurrenceRule.NONE.name,
    val colorHex: Long = EventColor.BLUE.hex,
    val location: String = "",
    val notes: String = "",
    val reminderMinutesBefore: Int = ReminderOption.MIN_10.minutesBefore,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * A concrete occurrence of an EventEntity on a specific date/time.
 * Used by Month, Week, Day, and Agenda views so recurring events
 * don't need duplicate rows in the database.
 */
data class EventOccurrence(
    val event: EventEntity,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime
)