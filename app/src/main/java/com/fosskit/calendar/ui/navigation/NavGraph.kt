package com.fosskit.calendar.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.fosskit.calendar.ui.CalendarViewModel
import com.fosskit.calendar.ui.screens.CalendarHomeScreen
import com.fosskit.calendar.ui.screens.EventEditorScreen
import com.fosskit.calendar.ui.screens.SearchScreen
import com.fosskit.calendar.ui.screens.SettingsAboutScreen
import com.fosskit.calendar.ui.screens.SettingsAppearanceScreen
import com.fosskit.calendar.ui.screens.SettingsBackupScreen
import com.fosskit.calendar.ui.screens.SettingsDisplayScreen
import com.fosskit.calendar.ui.screens.SettingsNotificationsScreen
import com.fosskit.calendar.ui.screens.SettingsScreen

object Routes {
    const val CALENDAR_HOME = "calendar_home"
    const val EVENT_EDITOR = "event_editor"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val SETTINGS_APPEARANCE = "settings_appearance"
    const val SETTINGS_DISPLAY = "settings_display"
    const val SETTINGS_NOTIFICATIONS = "settings_notifications"
    const val SETTINGS_BACKUP = "settings_backup"
    const val SETTINGS_ABOUT = "settings_about"
}

@Composable
fun FosskitNavGraph(
    viewModel: CalendarViewModel,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.CALENDAR_HOME,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable(Routes.CALENDAR_HOME) {
            CalendarHomeScreen(
                viewModel = viewModel,
                onCreateEvent = { hour ->
                    navController.navigate("${Routes.EVENT_EDITOR}?eventId=-1&hour=$hour")
                },
                onEditEvent = { id ->
                    navController.navigate("${Routes.EVENT_EDITOR}?eventId=$id&hour=-1")
                },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }
        composable(
            route = "${Routes.EVENT_EDITOR}?eventId={eventId}&hour={hour}",
            arguments = listOf(
                navArgument("eventId") {
                    type = NavType.LongType
                    defaultValue = -1L
                },
                navArgument("hour") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val eventId = backStackEntry.arguments?.getLong("eventId") ?: -1L
            val initialHour = backStackEntry.arguments?.getInt("hour") ?: -1
            EventEditorScreen(
                viewModel = viewModel,
                eventId = eventId,
                initialHour = initialHour,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SEARCH) {
            SearchScreen(
                viewModel = viewModel,
                onEventClick = { id -> navController.navigate("${Routes.EVENT_EDITOR}?eventId=$id") },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onOpenAppearance = { navController.navigate(Routes.SETTINGS_APPEARANCE) },
                onOpenDisplay = { navController.navigate(Routes.SETTINGS_DISPLAY) },
                onOpenNotifications = { navController.navigate(Routes.SETTINGS_NOTIFICATIONS) },
                onOpenBackup = { navController.navigate(Routes.SETTINGS_BACKUP) },
                onOpenAbout = { navController.navigate(Routes.SETTINGS_ABOUT) },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS_APPEARANCE) {
            SettingsAppearanceScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS_DISPLAY) {
            SettingsDisplayScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS_NOTIFICATIONS) {
            SettingsNotificationsScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS_BACKUP) {
            SettingsBackupScreen(
                viewModel = viewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SETTINGS_ABOUT) {
            SettingsAboutScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}