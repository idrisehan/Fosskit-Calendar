package com.fosskit.calendar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fosskit.calendar.data.EventEntity
import com.fosskit.calendar.data.RecurrenceHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

@Composable
fun MonthView(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    events: List<EventEntity>,
    firstDayOfWeek: DayOfWeek,
    showWeekNumbers: Boolean,
    use24HourFormat: Boolean,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }

    // Ordered 7 days of the week based on user preference (Sunday or Monday)
    val daysOfWeek = remember(firstDayOfWeek) {
        (0..6).map { firstDayOfWeek.plus(it.toLong()) }
    }

    // Build 6x7 (42 cells) grid covering the displayed month
    val calendarDates = remember(displayedMonth, firstDayOfWeek) {
        val firstOfMonth = displayedMonth.atDay(1)
        val shift = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val gridStart = firstOfMonth.minusDays(shift.toLong())
        (0 until 42).map { gridStart.plusDays(it.toLong()) }
    }

    // Expand all occurrences for the visible 42-day grid
    val gridOccurrences = remember(events, calendarDates) {
        RecurrenceHelper.expandEventsForRange(
            events = events,
            rangeStart = calendarDates.first(),
            rangeEnd = calendarDates.last()
        )
    }

    // Map each date to its event dot colors (max 3 dots shown)
    val dotsByDate = remember(gridOccurrences) {
        val map = mutableMapOf<LocalDate, MutableList<Long>>()
        for (occ in gridOccurrences) {
            var d = occ.startDateTime.toLocalDate()
            val end = occ.endDateTime.toLocalDate()
            while (!d.isAfter(end)) {
                map.getOrPut(d) { mutableListOf() }.add(occ.event.colorHex)
                d = d.plusDays(1)
            }
        }
        map
    }

    // Events for the currently selected day
    val selectedDayEvents = remember(gridOccurrences, selectedDate) {
        gridOccurrences.filter { occ ->
            !selectedDate.isBefore(occ.startDateTime.toLocalDate()) &&
                    !selectedDate.isAfter(occ.endDateTime.toLocalDate())
        }
    }

    val weekFields = remember(firstDayOfWeek) { WeekFields.of(firstDayOfWeek, 4) }

    Column(modifier = modifier.fillMaxSize()) {
        // Day-of-week header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showWeekNumbers) {
                Text(
                    text = "W",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(28.dp)
                )
            }
            daysOfWeek.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6-row month grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        ) {
            calendarDates.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showWeekNumbers) {
                        val weekNum = week.first().get(weekFields.weekOfWeekBasedYear())
                        Text(
                            text = weekNum.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(28.dp)
                        )
                    }

                    week.forEach { date ->
                        val isCurrentMonth = YearMonth.from(date) == displayedMonth
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val dotColors = dotsByDate[date]?.distinct()?.take(3).orEmpty()

                        DayCell(
                            date = date,
                            isCurrentMonth = isCurrentMonth,
                            isSelected = isSelected,
                            isToday = isToday,
                            dotColors = dotColors,
                            onClick = { onSelectDate(date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Selected day header
        val headerFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMM d") }
        Text(
            text = selectedDate.format(headerFormatter),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // Selected day agenda list
        if (selectedDayEvents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No events scheduled",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = selectedDayEvents,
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

@Composable
private fun DayCell(
    date: LocalDate,
    isCurrentMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    dotColors: List<Long>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isCurrentMonth -> MaterialTheme.colorScheme.onBackground
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    }

    Column(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .then(
                    when {
                        isSelected -> Modifier.background(MaterialTheme.colorScheme.primary)
                        isToday -> Modifier.border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape
                        )
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(5.dp)
        ) {
            dotColors.forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                )
            }
        }
    }
}