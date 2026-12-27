package com.fosskit.calendar.data

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object RecurrenceHelper {

    fun millisToLocalDateTime(millis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDateTime {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
    }

    fun localDateTimeToMillis(dateTime: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Long {
        return dateTime.atZone(zone).toInstant().toEpochMilli()
    }

    /**
     * Expands all events (single and recurring) into concrete occurrences
     * that overlap [rangeStart]..[rangeEnd].
     */
    fun expandEventsForRange(
        events: List<EventEntity>,
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<EventOccurrence> {
        val result = mutableListOf<EventOccurrence>()

        for (event in events) {
            val baseStart = millisToLocalDateTime(event.startEpochMillis, zone)
            val baseEnd = millisToLocalDateTime(event.endEpochMillis, zone)
            val duration = Duration.between(baseStart, baseEnd).coerceAtLeast(Duration.ZERO)
            val rule = RecurrenceRule.fromName(event.recurrence)

            if (rule == RecurrenceRule.NONE) {
                if (overlapsRange(baseStart.toLocalDate(), baseEnd.toLocalDate(), rangeStart, rangeEnd)) {
                    result.add(EventOccurrence(event, baseStart, baseEnd))
                }
                continue
            }

            // If the event starts after our visible range, skip it
            if (baseStart.toLocalDate().isAfter(rangeEnd)) continue

            var currentStart = fastForwardStart(baseStart, rule, rangeStart)

            // Safety cap to prevent runaway loops on huge ranges
            var iterations = 0
            while (!currentStart.toLocalDate().isAfter(rangeEnd) && iterations < 500) {
                val currentEnd = currentStart.plus(duration)
                if (overlapsRange(currentStart.toLocalDate(), currentEnd.toLocalDate(), rangeStart, rangeEnd)) {
                    result.add(EventOccurrence(event, currentStart, currentEnd))
                }
                currentStart = nextOccurrence(currentStart, rule)
                iterations++
            }
        }

        return result.sortedWith(
            compareByDescending<EventOccurrence> { it.event.isAllDay }
                .thenBy { it.startDateTime }
        )
    }

    private fun overlapsRange(
        eventStart: LocalDate,
        eventEnd: LocalDate,
        rangeStart: LocalDate,
        rangeEnd: LocalDate
    ): Boolean {
        return !eventEnd.isBefore(rangeStart) && !eventStart.isAfter(rangeEnd)
    }

    private fun fastForwardStart(
        baseStart: LocalDateTime,
        rule: RecurrenceRule,
        rangeStart: LocalDate
    ): LocalDateTime {
        if (!baseStart.toLocalDate().isBefore(rangeStart)) return baseStart

        return when (rule) {
            RecurrenceRule.NONE -> baseStart
            RecurrenceRule.DAILY -> {
                val days = ChronoUnit.DAYS.between(baseStart.toLocalDate(), rangeStart)
                baseStart.plusDays((days - 1).coerceAtLeast(0))
            }
            RecurrenceRule.WEEKLY -> {
                val weeks = ChronoUnit.WEEKS.between(baseStart.toLocalDate(), rangeStart)
                baseStart.plusWeeks((weeks - 1).coerceAtLeast(0))
            }
            RecurrenceRule.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(baseStart.toLocalDate(), rangeStart)
                baseStart.plusMonths((months - 1).coerceAtLeast(0))
            }
            RecurrenceRule.YEARLY -> {
                val years = ChronoUnit.YEARS.between(baseStart.toLocalDate(), rangeStart)
                baseStart.plusYears((years - 1).coerceAtLeast(0))
            }
        }
    }

    private fun nextOccurrence(current: LocalDateTime, rule: RecurrenceRule): LocalDateTime {
        return when (rule) {
            RecurrenceRule.NONE -> current
            RecurrenceRule.DAILY -> current.plusDays(1)
            RecurrenceRule.WEEKLY -> current.plusWeeks(1)
            RecurrenceRule.MONTHLY -> current.plusMonths(1)
            RecurrenceRule.YEARLY -> current.plusYears(1)
        }
    }
}