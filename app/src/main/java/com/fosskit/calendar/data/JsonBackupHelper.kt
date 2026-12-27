package com.fosskit.calendar.data

import org.json.JSONArray
import org.json.JSONObject

object JsonBackupHelper {

    fun exportToJson(events: List<EventEntity>): String {
        val root = JSONObject()
        root.put("app", "Fosskit Calendar")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val array = JSONArray()
        for (event in events) {
            val obj = JSONObject().apply {
                put("title", event.title)
                put("startEpochMillis", event.startEpochMillis)
                put("endEpochMillis", event.endEpochMillis)
                put("isAllDay", event.isAllDay)
                put("recurrence", event.recurrence)
                put("colorHex", event.colorHex)
                put("location", event.location)
                put("notes", event.notes)
                put("reminderMinutesBefore", event.reminderMinutesBefore)
                put("createdAt", event.createdAt)
            }
            array.put(obj)
        }
        root.put("events", array)
        return root.toString(2)
    }

    fun importFromJson(jsonContent: String): List<EventEntity> {
        val result = mutableListOf<EventEntity>()
        val trimmed = jsonContent.trim()
        if (trimmed.isEmpty()) return result

        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).optJSONArray("events") ?: return result
        }

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim()
            val start = obj.optLong("startEpochMillis", 0L)
            if (title.isBlank() || start <= 0L) continue

            val end = obj.optLong("endEpochMillis", start + 3_600_000L)
            result.add(
                EventEntity(
                    title = title,
                    startEpochMillis = start,
                    endEpochMillis = if (end >= start) end else start + 3_600_000L,
                    isAllDay = obj.optBoolean("isAllDay", false),
                    recurrence = RecurrenceRule.fromName(
                        obj.optString("recurrence", RecurrenceRule.NONE.name)
                    ).name,
                    colorHex = obj.optLong("colorHex", EventColor.BLUE.hex),
                    location = obj.optString("location", ""),
                    notes = obj.optString("notes", ""),
                    reminderMinutesBefore = obj.optInt(
                        "reminderMinutesBefore",
                        ReminderOption.MIN_10.minutesBefore
                    ),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        return result
    }
}