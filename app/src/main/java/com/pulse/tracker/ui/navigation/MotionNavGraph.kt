package com.pulse.tracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pulse.tracker.ui.dashboard.MainDashboardScreen
import com.pulse.tracker.ui.profile.ProfileSettingsScreen
import com.pulse.tracker.ui.summary.WorkoutSummaryScreen

private const val ROUTE_ONBOARDING = "onboarding"
private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_PROFILE = "profile"
private const val ARG_SESSION_ID = "sessionId"
private const val ROUTE_SUMMARY = "summary/{$ARG_SESSION_ID}"

@Composable
fun MotionNavGraph(startOnboarding: Boolean) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = if (startOnboarding) ROUTE_ONBOARDING else ROUTE_DASHBOARD
    ) {
        composable(ROUTE_ONBOARDING) {
            ProfileSettingsScreen(
                isOnboarding = true,
                onFinished = {
                    navController.navigate(ROUTE_DASHBOARD) {
                        popUpTo(ROUTE_ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
        composable(ROUTE_DASHBOARD) {
            MainDashboardScreen(
                onWorkoutFinished = { sessionId -> navController.navigate("summary/$sessionId") },
                onOpenProfile = { navController.navigate(ROUTE_PROFILE) }
            )
        }
        composable(ROUTE_PROFILE) {
            ProfileSettingsScreen(isOnboarding = false, onFinished = { navController.popBackStack() })
        }
        composable(
            route = ROUTE_SUMMARY,
            arguments = listOf(navArgument(ARG_SESSION_ID) { type = NavType.LongType })
        ) {
            WorkoutSummaryScreen(onDone = { navController.popBackStack() })
        }
    }
}
