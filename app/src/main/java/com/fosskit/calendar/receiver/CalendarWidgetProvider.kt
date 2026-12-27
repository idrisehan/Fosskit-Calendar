package com.fosskit.calendar.receiver

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.fosskit.calendar.MainActivity
import com.fosskit.calendar.R
import com.fosskit.calendar.data.CalendarDatabase
import com.fosskit.calendar.data.PreferencesManager
import com.fosskit.calendar.data.RecurrenceHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class CalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val eventViewIds = intArrayOf(
            R.id.widget_event_1,
            R.id.widget_event_2,
            R.id.widget_event_3,
            R.id.widget_event_4
        )

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, CalendarWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, manager, ids)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val today = LocalDate.now()
            val prefs = PreferencesManager(context).preferencesFlow.first()
            val allEvents = CalendarDatabase.getInstance(context).eventDao().getAllEventsSync()
            val upcoming = RecurrenceHelper.expandEventsForRange(
                events = allEvents,
                rangeStart = today,
                rangeEnd = today.plusDays(14)
            ).take(4)

            val headerFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
            val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d")
            val timeFormatter = DateTimeFormatter.ofPattern(
                if (prefs.use24HourFormat) "HH:mm" else "h:mm a"
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_calendar)
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                views.setTextViewText(R.id.widget_date_header, today.format(headerFormatter))

                if (upcoming.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    eventViewIds.forEach { views.setViewVisibility(it, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    eventViewIds.forEachIndexed { index, viewId ->
                        val occ = upcoming.getOrNull(index)
                        if (occ == null) {
                            views.setViewVisibility(viewId, View.GONE)
                        } else {
                            val occDate = occ.startDateTime.toLocalDate()
                            val dayPrefix = if (occDate == today) {
                                "Today"
                            } else {
                                occDate.format(shortDateFormatter)
                            }
                            val timePart = if (occ.event.isAllDay) {
                                "All day"
                            } else {
                                occ.startDateTime.format(timeFormatter)
                            }
                            views.setTextViewText(
                                viewId,
                                "$dayPrefix • $timePart — ${occ.event.title}"
                            )
                            views.setViewVisibility(viewId, View.VISIBLE)
                        }
                    }
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}