package com.fosskit.calendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fosskit.calendar.receiver.ReminderScheduler
import com.fosskit.calendar.ui.CalendarViewModel
import com.fosskit.calendar.ui.navigation.FosskitNavGraph
import com.fosskit.calendar.ui.theme.FosskitCalendarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.createNotificationChannel(applicationContext)
        setContent {
            val calendarViewModel: CalendarViewModel = viewModel()
            val prefs by calendarViewModel.preferences.collectAsState()

            FosskitCalendarTheme(
                themeMode = prefs.themeMode,
                accent = prefs.accent
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FosskitNavGraph(viewModel = calendarViewModel)
                }
            }
        }
    }
}