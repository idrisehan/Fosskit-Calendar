package com.fosskit.calendar.receiver

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.fosskit.calendar.data.EventEntity
import com.fosskit.calendar.data.RecurrenceHelper
import com.fosskit.calendar.data.RecurrenceRule
import com.fosskit.calendar.data.ReminderOption
import java.time.LocalDateTime

object ReminderScheduler {

    const val CHANNEL_ID = "fosskit_calendar_reminders"
    const val EXTRA_EVENT_ID = "extra_event_id"
    const val EXTRA_EVENT_TITLE = "extra_event_title"
    const val EXTRA_EVENT_LOCATION = "extra_event_location"
    const val EXTRA_EVENT_RECURRENCE = "extra_event_recurrence"

    fun createNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Event Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications for upcoming calendar events"
        }
        manager.createNotificationChannel(channel)
    }

    fun scheduleReminder(context: Context, event: EventEntity) {
        if (event.reminderMinutesBefore == ReminderOption.NONE.minutesBefore || event.id <= 0L) {
            cancelReminder(context, event.id)
            return
        }

        val triggerMillis = calculateNextTriggerMillis(event) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildPendingIntent(context, event)

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context, eventId: Long) {
        if (eventId <= 0L) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun calculateNextTriggerMillis(event: EventEntity): Long? {
        val now = System.currentTimeMillis()
        val offsetMillis = event.reminderMinutesBefore * 60_000L
        val rule = RecurrenceRule.fromName(event.recurrence)

        if (rule == RecurrenceRule.NONE) {
            val trigger = event.startEpochMillis - offsetMillis
            return if (trigger > now) trigger else null
        }

        var startDt = RecurrenceHelper.millisToLocalDateTime(event.startEpochMillis)
        var iterations = 0
        while (iterations < 500) {
            val trigger = RecurrenceHelper.localDateTimeToMillis(startDt) - offsetMillis
            if (trigger > now) return trigger
            startDt = advance(startDt, rule)
            iterations++
        }
        return null
    }

    private fun advance(dt: LocalDateTime, rule: RecurrenceRule): LocalDateTime = when (rule) {
        RecurrenceRule.NONE -> dt
        RecurrenceRule.DAILY -> dt.plusDays(1)
        RecurrenceRule.WEEKLY -> dt.plusWeeks(1)
        RecurrenceRule.MONTHLY -> dt.plusMonths(1)
        RecurrenceRule.YEARLY -> dt.plusYears(1)
    }

    private fun buildPendingIntent(context: Context, event: EventEntity): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, event.id)
            putExtra(EXTRA_EVENT_TITLE, event.title)
            putExtra(EXTRA_EVENT_LOCATION, event.location)
            putExtra(EXTRA_EVENT_RECURRENCE, event.recurrence)
        }
        return PendingIntent.getBroadcast(
            context,
            event.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}