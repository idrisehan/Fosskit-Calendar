package com.fosskit.calendar.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fosskit.calendar.data.CalendarDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val events = CalendarDatabase.getInstance(context).eventDao().getAllEventsSync()
                events.forEach { event ->
                    ReminderScheduler.scheduleReminder(context, event)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}