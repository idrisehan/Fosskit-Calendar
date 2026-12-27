package com.fosskit.calendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fosskit.calendar.data.CalendarViewMode
import com.fosskit.calendar.ui.CalendarViewModel
import com.fosskit.calendar.ui.components.AgendaView
import com.fosskit.calendar.ui.components.DayTimelineView
import com.fosskit.calendar.ui.components.MonthView
import com.fosskit.calendar.ui.components.WeekView
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarHomeScreen(
    viewModel: CalendarViewModel,
    onCreateEvent: (Int) -> Unit,
    onEditEvent: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()
    val events by viewModel.allEvents.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val displayedMonth by viewModel.displayedMonth.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()

    var showViewMenu by remember { mutableStateOf(false) }
    var showMonthYearDialog by remember { mutableStateOf(false) }

    val monthYearFormatter = remember { DateTimeFormatter.ofPattern("MMM yyyy") }
    val titleText = displayedMonth.format(monthYearFormatter)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.previousPeriod() }) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous")
                        }
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showMonthYearDialog = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                        IconButton(onClick = { viewModel.nextPeriod() }) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.goToToday() }) {
                        Icon(Icons.Outlined.Today, contentDescription = "Today")
                    }
                    Box {
                        IconButton(onClick = { showViewMenu = true }) {
                            Icon(Icons.Outlined.CalendarViewMonth, contentDescription = "Switch View")
                        }
                        DropdownMenu(
                            expanded = showViewMenu,
                            onDismissRequest = { showViewMenu = false },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            CalendarViewMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (mode == viewMode) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        viewModel.setViewMode(mode)
                                        showViewMenu = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onCreateEvent(-1) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "New Event")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(viewMode) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                        onDragEnd = {
                            if (totalDrag > 90f) {
                                viewModel.previousPeriod()
                            } else if (totalDrag < -90f) {
                                viewModel.nextPeriod()
                            }
                        }
                    )
                }
        ) {
            when (viewMode) {
                CalendarViewMode.MONTH -> MonthView(
                    displayedMonth = displayedMonth,
                    selectedDate = selectedDate,
                    events = events,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                    showWeekNumbers = prefs.showWeekNumbers,
                    use24HourFormat = prefs.use24HourFormat,
                    onSelectDate = { viewModel.selectDate(it) },
                    onEventClick = onEditEvent
                )
                CalendarViewMode.WEEK -> WeekView(
                    selectedDate = selectedDate,
                    events = events,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                    use24HourFormat = prefs.use24HourFormat,
                    onSelectDate = { viewModel.selectDate(it) },
                    onEventClick = onEditEvent,
                    onEmptyHourClick = { date, hour ->
                        viewModel.selectDate(date)
                        onCreateEvent(hour)
                    }
                )
                CalendarViewMode.DAY -> DayTimelineView(
                    selectedDate = selectedDate,
                    events = events,
                    use24HourFormat = prefs.use24HourFormat,
                    onEventClick = onEditEvent,
                    onEmptyHourClick = { date, hour ->
                        viewModel.selectDate(date)
                        onCreateEvent(hour)
                    }
                )
                CalendarViewMode.AGENDA -> AgendaView(
                    startDate = selectedDate,
                    events = events,
                    use24HourFormat = prefs.use24HourFormat,
                    onEventClick = onEditEvent
                )
            }
        }
    }

    if (showMonthYearDialog) {
        MonthYearPickerDialog(
            initial = displayedMonth,
            onDismiss = { showMonthYearDialog = false },
            onConfirm = { picked ->
                viewModel.selectYearMonth(picked)
                showMonthYearDialog = false
            }
        )
    }
}

@Composable
private fun MonthYearPickerDialog(
    initial: YearMonth,
    onDismiss: () -> Unit,
    onConfirm: (YearMonth) -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initial.year) }
    var selectedMonth by remember { mutableStateOf(initial.month) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedYear-- }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous Year")
                }
                Text(
                    text = selectedYear.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { selectedYear++ }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next Year")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Month.entries.chunked(3).forEach { rowMonths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMonths.forEach { month ->
                            val isSelected = month == selectedMonth
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.background
                                    )
                                    .clickable { selectedMonth = month }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(YearMonth.of(selectedYear, selectedMonth)) }) {
                Text("Jump")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}