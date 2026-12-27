package com.fosskit.calendar.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.fosskit.calendar.BuildConfig
import com.fosskit.calendar.data.ReminderOption
import com.fosskit.calendar.ui.CalendarViewModel
import com.fosskit.calendar.ui.theme.AppAccent
import com.fosskit.calendar.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek

// -------------------------------------------------------------------------
// Main Categorized Settings Screen
// -------------------------------------------------------------------------
@Composable
fun SettingsScreen(
    onOpenAppearance: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenAbout: () -> Unit,
    onNavigateBack: () -> Unit
) {
    SettingsScaffold(title = "Settings", onNavigateBack = onNavigateBack) {
        SettingsCategoryRow(
            icon = Icons.Outlined.Palette,
            title = "Appearance",
            subtitle = "Theme mode and accent palette",
            onClick = onOpenAppearance
        )
        SettingsCategoryRow(
            icon = Icons.Outlined.CalendarMonth,
            title = "Calendar Display",
            subtitle = "First day of week, time format, week numbers",
            onClick = onOpenDisplay
        )
        SettingsCategoryRow(
            icon = Icons.Outlined.Notifications,
            title = "Notifications & Reminders",
            subtitle = "Default reminder timing and permissions",
            onClick = onOpenNotifications
        )
        SettingsCategoryRow(
            icon = Icons.Outlined.Backup,
            title = "Backup & Restore",
            subtitle = "Export or import .ics and .json backups",
            onClick = onOpenBackup
        )
        SettingsCategoryRow(
            icon = Icons.Outlined.Info,
            title = "About",
            subtitle = "Version, GPL-3.0 license, offline privacy",
            onClick = onOpenAbout
        )
    }
}

// -------------------------------------------------------------------------
// 1. Appearance Sub-Page
// -------------------------------------------------------------------------
@Composable
fun SettingsAppearanceScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()

    SettingsScaffold(title = "Appearance", onNavigateBack = onNavigateBack) {
        SectionHeader("Theme")
        AppThemeMode.entries.forEach { mode ->
            RadioOptionRow(
                label = mode.label,
                selected = prefs.themeMode == mode,
                onClick = { viewModel.setThemeMode(mode) }
            )
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        SectionHeader("Accent Palette")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppAccent.entries.forEach { accent ->
                val isSelected = prefs.accent == accent
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { viewModel.setAccent(accent) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accent.color)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = accent.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// 2. Calendar Display Sub-Page
// -------------------------------------------------------------------------
@Composable
fun SettingsDisplayScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsState()

    SettingsScaffold(title = "Calendar Display", onNavigateBack = onNavigateBack) {
        SectionHeader("First Day of Week")
        RadioOptionRow(
            label = "Sunday",
            selected = prefs.firstDayOfWeek == DayOfWeek.SUNDAY,
            onClick = { viewModel.setFirstDayOfWeek(DayOfWeek.SUNDAY) }
        )
        RadioOptionRow(
            label = "Monday",
            selected = prefs.firstDayOfWeek == DayOfWeek.MONDAY,
            onClick = { viewModel.setFirstDayOfWeek(DayOfWeek.MONDAY) }
        )

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        SectionHeader("Formatting")
        SwitchOptionRow(
            title = "Use 24-hour time",
            subtitle = if (prefs.use24HourFormat) "Example: 14:30" else "Example: 2:30 PM",
            checked = prefs.use24HourFormat,
            onCheckedChange = { viewModel.setUse24HourFormat(it) }
        )
        SwitchOptionRow(
            title = "Show week numbers",
            subtitle = "Display week numbers in Month view",
            checked = prefs.showWeekNumbers,
            onCheckedChange = { viewModel.setShowWeekNumbers(it) }
        )
    }
}

// -------------------------------------------------------------------------
// 3. Notifications & Reminders Sub-Page
// -------------------------------------------------------------------------
@Composable
fun SettingsNotificationsScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsState()

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val alarmManager = remember {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }
    val canExactAlarms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else {
        true
    }

    SettingsScaffold(title = "Notifications & Reminders", onNavigateBack = onNavigateBack) {
        SectionHeader("Default Reminder for New Events")
        ReminderOption.entries.forEach { option ->
            RadioOptionRow(
                label = option.label,
                selected = prefs.defaultReminderMinutes == option.minutesBefore,
                onClick = { viewModel.setDefaultReminderMinutes(option.minutesBefore) }
            )
        }

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        SectionHeader("Permissions")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsActionRow(
                icon = Icons.Outlined.Notifications,
                title = "Notification permission",
                subtitle = if (hasNotifPermission) "Granted" else "Tap to allow reminder notifications",
                onClick = {
                    if (!hasNotifPermission) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingsActionRow(
                icon = Icons.Outlined.Notifications,
                title = "Exact alarms",
                subtitle = if (canExactAlarms) "Allowed (precise reminder delivery)" else "Tap to enable in system settings",
                onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                }
            )
        }
    }
}

// -------------------------------------------------------------------------
// 4. Backup & Restore Sub-Page (.ics Export / Import)
// -------------------------------------------------------------------------
@Composable
fun SettingsBackupScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val icsContent = viewModel.exportEventsToIcs()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(icsContent.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "Calendar exported to .ics", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.orEmpty()
                    viewModel.importEventsFromIcs(content) { count ->
                        Toast.makeText(context, "Imported $count event(s)", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Import failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val jsonContent = viewModel.exportEventsToJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(jsonContent.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "Backup exported to .json", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.orEmpty()
                    viewModel.importEventsFromJson(content) { count ->
                        Toast.makeText(context, "Restored $count event(s)", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    SettingsScaffold(title = "Backup & Restore", onNavigateBack = onNavigateBack) {
        SectionHeader("iCalendar (.ics) — Cross-App")
        SettingsActionRow(
            icon = Icons.Outlined.Download,
            title = "Export calendar (.ics)",
            subtitle = "Save events in standard iCalendar format",
            onClick = { exportIcsLauncher.launch("fosskit_calendar_backup.ics") }
        )
        SettingsActionRow(
            icon = Icons.Outlined.UploadFile,
            title = "Import calendar (.ics)",
            subtitle = "Import events from another calendar app",
            onClick = { importIcsLauncher.launch(arrayOf("text/calendar", "text/*", "*/*")) }
        )

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        SectionHeader("Fosskit Backup (.json) — Full Fidelity")
        SettingsActionRow(
            icon = Icons.Outlined.Download,
            title = "Export backup (.json)",
            subtitle = "Preserves color tags, reminders, and recurrence",
            onClick = { exportJsonLauncher.launch("fosskit_calendar_backup.json") }
        )
        SettingsActionRow(
            icon = Icons.Outlined.UploadFile,
            title = "Restore backup (.json)",
            subtitle = "Restore events from a Fosskit JSON backup",
            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }
        )
    }
}

// -------------------------------------------------------------------------
// 5. About Sub-Page
// -------------------------------------------------------------------------
@Composable
fun SettingsAboutScreen(
    onNavigateBack: () -> Unit
) {
    SettingsScaffold(title = "About", onNavigateBack = onNavigateBack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Fosskit Calendar",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            InfoBlock(
                label = "Privacy",
                value = "100% offline. No internet permission, no ads, no analytics, and no trackers. All events stay on your device."
            )
            InfoBlock(
                label = "License",
                value = "GNU General Public License v3.0 (GPL-3.0)"
            )
            InfoBlock(
                label = "Source Code",
                value = "https://github.com/idrisehan/Fosskit-Calendar"
            )
            InfoBlock(
                label = "Part of the Fosskit Suite",
                value = "Phone • Contacts • Messages • Files • Clock • Calendar"
            )
        }
    }
}

// -------------------------------------------------------------------------
// Shared Settings Building Blocks
// -------------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScaffold(
    title: String,
    onNavigateBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun SettingsCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RadioOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun SwitchOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InfoBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}