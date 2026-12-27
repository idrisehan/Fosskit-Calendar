package com.fosskit.calendar.receiver

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fosskit.calendar.MainActivity
import com.fosskit.calendar.data.CalendarDatabase
import com.fosskit.calendar.data.RecurrenceRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_EVENT_TITLE) ?: "Upcoming Event"
        val location = intent.getStringExtra(ReminderScheduler.EXTRA_EVENT_LOCATION).orEmpty()
        val recurrence = intent.getStringExtra(ReminderScheduler.EXTRA_EVENT_RECURRENCE)
            ?: RecurrenceRule.NONE.name

        ReminderScheduler.createNotificationChannel(context)

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (canNotify) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                eventId.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val contentText = if (location.isNotBlank()) location else "Calendar reminder"

            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
                .setContentTitle(title)
                .setContentText(contentText)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(eventId.toInt(), notification)
        }

        // If recurring, schedule the next occurrence's reminder
        if (eventId > 0L && RecurrenceRule.fromName(recurrence) != RecurrenceRule.NONE) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val event = CalendarDatabase.getInstance(context).eventDao().getEventById(eventId)
                    if (event != null) {
                        ReminderScheduler.scheduleReminder(context, event)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}