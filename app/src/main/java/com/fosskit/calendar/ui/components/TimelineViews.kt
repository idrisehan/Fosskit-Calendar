package com.fosskit.calendar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fosskit.calendar.data.EventEntity
import com.fosskit.calendar.data.RecurrenceHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WeekView(
    selectedDate: LocalDate,
    events: List<EventEntity>,
    firstDayOfWeek: DayOfWeek,
    use24HourFormat: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (Long) -> Unit,
    onEmptyHourClick: (LocalDate, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val weekDates = remember(selectedDate, firstDayOfWeek) {
        val shift = (selectedDate.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val start = selectedDate.minusDays(shift.toLong())
        (0..6).map { start.plusDays(it.toLong()) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 7-day strip header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDates.forEach { date ->
                val isSelected = date == selectedDate
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDate(date) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Reuse the 24-hour Day timeline for the selected day in the week
        DayTimelineView(
            selectedDate = selectedDate,
            events = events,
            use24HourFormat = use24HourFormat,
            onEventClick = onEventClick,
            onEmptyHourClick = onEmptyHourClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DayTimelineView(
    selectedDate: LocalDate,
    events: List<EventEntity>,
    use24HourFormat: Boolean,
    onEventClick: (Long) -> Unit,
    onEmptyHourClick: (LocalDate, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val dayOccurrences = remember(events, selectedDate) {
        RecurrenceHelper.expandEventsForRange(
            events = events,
            rangeStart = selectedDate,
            rangeEnd = selectedDate
        )
    }

    val allDayEvents = remember(dayOccurrences) { dayOccurrences.filter { it.event.isAllDay } }
    val timedEvents = remember(dayOccurrences) { dayOccurrences.filter { !it.event.isAllDay } }
    val hourFormatter = remember(use24HourFormat) {
        DateTimeFormatter.ofPattern(if (use24HourFormat) "HH:00" else "h a")
    }

    val isToday = selectedDate == LocalDate.now()
    val currentHour = LocalTime.now().hour
    val scrollState = rememberScrollState()

    // Auto-scroll to current hour (if today) or 8 AM
    LaunchedEffect(selectedDate) {
        val targetHour = if (isToday) (currentHour - 1).coerceAtLeast(0) else 8
        scrollState.scrollTo(targetHour * 115)
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (allDayEvents.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allDayEvents.forEach { occ ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(occ.event.colorHex).copy(alpha = 0.2f))
                            .clickable { onEventClick(occ.event.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(occ.event.colorHex))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${occ.event.title} (All day)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 88.dp)
        ) {
            (0..23).forEach { hour ->
                val hourEvents = timedEvents.filter { it.startDateTime.hour == hour }
                val isCurrentHour = isToday && hour == currentHour

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = LocalTime.of(hour, 0).format(hourFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrentHour) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrentHour) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .width(52.dp)
                            .padding(top = 4.dp)
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEmptyHourClick(selectedDate, hour) },
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCurrentHour) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                HorizontalDivider(
                                    thickness = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        if (hourEvents.isEmpty()) {
                            Spacer(modifier = Modifier.height(34.dp))
                        } else {
                            hourEvents.forEach { occ ->
                                EventCard(
                                    occurrence = occ,
                                    use24HourFormat = use24HourFormat,
                                    onClick = { onEventClick(occ.event.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AgendaView(
    startDate: LocalDate,
    events: List<EventEntity>,
    use24HourFormat: Boolean,
    onEventClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(events, startDate) {
        val occurrences = RecurrenceHelper.expandEventsForRange(
            events = events,
            rangeStart = startDate,
            rangeEnd = startDate.plusDays(60)
        )
        occurrences.groupBy { it.startDateTime.toLocalDate() }.toSortedMap()
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy") }

    if (grouped.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No upcoming events in the next 60 days",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            grouped.forEach { (date, occurrences) ->
                item(key = "header_$date") {
                    Text(
                        text = date.format(dateFormatter),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                items(
                    items = occurrences,
                    key = { "${it.event.id}_${it.startDateTime}" }
                ) { occ ->
                    EventCard(
                        occurrence = occ,
                        use24HourFormat = use24HourFormat,
                        onClick = { onEventClick(occ.event.id) }
                    )
                }
            }
        }
    }
}