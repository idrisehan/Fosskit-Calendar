package com.fosskit.calendar.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object IcsHelper {

    private val utcFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private val localFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val dateOnlyFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun exportToIcs(events: List<EventEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Fosskit//Fosskit Calendar//EN")
        sb.appendLine("CALSCALE:GREGORIAN")

        for (event in events) {
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:fosskit-${event.id}@fosskit.local")
            sb.appendLine("SUMMARY:${escapeText(event.title)}")

            if (event.isAllDay) {
                val startDate = RecurrenceHelper.millisToLocalDateTime(event.startEpochMillis).toLocalDate()
                val endDate = RecurrenceHelper.millisToLocalDateTime(event.endEpochMillis).toLocalDate().plusDays(1)
                sb.appendLine("DTSTART;VALUE=DATE:${startDate.format(dateOnlyFormatter)}")
                sb.appendLine("DTEND;VALUE=DATE:${endDate.format(dateOnlyFormatter)}")
            } else {
                val startUtc = Instant.ofEpochMilli(event.startEpochMillis).atZone(ZoneOffset.UTC)
                val endUtc = Instant.ofEpochMilli(event.endEpochMillis).atZone(ZoneOffset.UTC)
                sb.appendLine("DTSTART:${startUtc.format(utcFormatter)}")
                sb.appendLine("DTEND:${endUtc.format(utcFormatter)}")
            }

            if (event.location.isNotBlank()) {
                sb.appendLine("LOCATION:${escapeText(event.location)}")
            }
            if (event.notes.isNotBlank()) {
                sb.appendLine("DESCRIPTION:${escapeText(event.notes)}")
            }

            val rule = RecurrenceRule.fromName(event.recurrence)
            if (rule != RecurrenceRule.NONE) {
                sb.appendLine("RRULE:FREQ=${rule.name}")
            }

            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    fun importFromIcs(icsContent: String): List<EventEntity> {
        // Unfold RFC 5545 folded lines (CRLF + space/tab)
        val unfolded = icsContent
            .replace("\r\n ", "")
            .replace("\r\n\t", "")
            .replace("\n ", "")
            .replace("\n\t", "")

        val lines = unfolded.lines()
        val imported = mutableListOf<EventEntity>()

        var inEvent = false
        var title = ""
        var startMillis = 0L
        var endMillis = 0L
        var isAllDay = false
        var location = ""
        var notes = ""
        var recurrence = RecurrenceRule.NONE

        for (rawLine in lines) {
            val line = rawLine.trim()
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true
                    title = ""
                    startMillis = 0L
                    endMillis = 0L
                    isAllDay = false
                    location = ""
                    notes = ""
                    recurrence = RecurrenceRule.NONE
                }
                line == "END:VEVENT" && inEvent -> {
                    inEvent = false
                    if (title.isNotBlank() && startMillis > 0L) {
                        val safeEnd = if (endMillis > startMillis) endMillis else startMillis + 3_600_000L
                        imported.add(
                            EventEntity(
                                title = title,
                                startEpochMillis = startMillis,
                                endEpochMillis = safeEnd,
                                isAllDay = isAllDay,
                                recurrence = recurrence.name,
                                location = location,
                                notes = notes
                            )
                        )
                    }
                }
                inEvent -> {
                    val colonIndex = line.indexOf(':')
                    if (colonIndex <= 0) continue
                    val key = line.substring(0, colonIndex).uppercase()
                    val value = line.substring(colonIndex + 1)

                    when {
                        key == "SUMMARY" -> title = unescapeText(value)
                        key == "LOCATION" -> location = unescapeText(value)
                        key == "DESCRIPTION" -> notes = unescapeText(value)
                        key.startsWith("DTSTART") -> {
                            val parsed = parseIcsDateTime(key, value)
                            if (parsed != null) {
                                startMillis = parsed.first
                                isAllDay = parsed.second
                            }
                        }
                        key.startsWith("DTEND") -> {
                            val parsed = parseIcsDateTime(key, value)
                            if (parsed != null) {
                                endMillis = if (parsed.second) {
                                    // ICS all-day DTEND is exclusive; subtract 1 minute
                                    (parsed.first - 60_000L).coerceAtLeast(startMillis)
                                } else {
                                    parsed.first
                                }
                            }
                        }
                        key == "RRULE" -> {
                            recurrence = when {
                                value.contains("FREQ=DAILY", ignoreCase = true) -> RecurrenceRule.DAILY
                                value.contains("FREQ=WEEKLY", ignoreCase = true) -> RecurrenceRule.WEEKLY
                                value.contains("FREQ=MONTHLY", ignoreCase = true) -> RecurrenceRule.MONTHLY
                                value.contains("FREQ=YEARLY", ignoreCase = true) -> RecurrenceRule.YEARLY
                                else -> RecurrenceRule.NONE
                            }
                        }
                    }
                }
            }
        }

        return imported
    }

    private fun parseIcsDateTime(key: String, value: String): Pair<Long, Boolean>? {
        return runCatching {
            val zone = ZoneId.systemDefault()
            when {
                key.contains("VALUE=DATE") || value.length == 8 -> {
                    val date = LocalDate.parse(value.take(8), dateOnlyFormatter)
                    val millis = LocalDateTime.of(date, LocalTime.MIDNIGHT)
                        .atZone(zone).toInstant().toEpochMilli()
                    millis to true
                }
                value.endsWith("Z") -> {
                    val dt = LocalDateTime.parse(value, utcFormatter)
                    dt.toInstant(ZoneOffset.UTC).toEpochMilli() to false
                }
                else -> {
                    val dt = LocalDateTime.parse(value.take(15), localFormatter)
                    dt.atZone(zone).toInstant().toEpochMilli() to false
                }
            }
        }.getOrNull()
    }

    private fun escapeText(text: String): String = text
        .replace("\\", "\\\\")
        .replace("\n", "\\n")
        .replace(",", "\\,")
        .replace(";", "\\;")

    private fun unescapeText(text: String): String = text
        .replace("\\n", "\n")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace("\\\\", "\\")
}