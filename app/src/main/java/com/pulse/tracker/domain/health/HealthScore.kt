package com.pulse.tracker.domain.health

import com.pulse.tracker.domain.model.Workout
import java.util.Calendar
import kotlin.math.roundToInt

/** Weekly activity summary shown on the dashboard ring and metric cards. */
data class HealthScore(
    val score: Int = 0,
    val weeklyDistanceMeters: Double = 0.0,
    val weeklyWorkouts: Int = 0,
    val activeDays: Int = 0,
    val bestPaceSecPerKm: Double = 0.0,
    val weeklyCalories: Int = 0
) {
    val label: String
        get() = when {
            score >= 85 -> "Excellent"
            score >= 60 -> "Strong"
            score >= 30 -> "Building"
            else -> "Let's get moving"
        }
}

/**
 * Score (0-100) = 60% weekly distance goal + 40% active-days goal over the last 7 days.
 * Goals are constants for now; make them user settings later.
 */
object HealthScoreCalculator {
    const val WEEKLY_DISTANCE_GOAL_KM = 15.0
    const val WEEKLY_ACTIVE_DAYS_GOAL = 4

    fun calculate(workouts: List<Workout>, now: Long = System.currentTimeMillis()): HealthScore {
        val from = now - 7L * 24 * 60 * 60 * 1000
        val week = workouts.filter { it.startTime in from..now }
        val distance = week.sumOf { it.distanceMeters }
        val days = week.map { dayKey(it.startTime) }.toSet().size

        val distancePart = (distance / 1000.0 / WEEKLY_DISTANCE_GOAL_KM).coerceIn(0.0, 1.0)
        val daysPart = (days.toDouble() / WEEKLY_ACTIVE_DAYS_GOAL).coerceIn(0.0, 1.0)

        return HealthScore(
            score = (distancePart * 60 + daysPart * 40).roundToInt(),
            weeklyDistanceMeters = distance,
            weeklyWorkouts = week.size,
            activeDays = days,
            bestPaceSecPerKm = week
                .filter { it.distanceMeters >= 1000.0 && it.avgPaceSecPerKm > 0.0 }
                .minOfOrNull { it.avgPaceSecPerKm } ?: 0.0,
            weeklyCalories = (distance / 1000.0 * 70.0).roundToInt()
        )
    }

    private fun dayKey(millis: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
    }
}
