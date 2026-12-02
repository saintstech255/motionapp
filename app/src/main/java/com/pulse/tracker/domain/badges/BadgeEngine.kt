package com.pulse.tracker.domain.badges

import com.pulse.tracker.domain.model.Badge
import com.pulse.tracker.domain.model.Workout
import java.util.Calendar

/** Pure logic that decides which badges a finished workout earns. Easy to unit-test. */
object BadgeEngine {

    fun evaluate(current: Workout, previous: List<Workout>): List<Badge> {
        val badges = mutableListOf<Badge>()
        val km = current.distanceMeters / 1000.0

        if (previous.isEmpty()) {
            badges += Badge("🏁", "First Workout", "Your journey starts here")
        }
        if (km >= 5.0) badges += Badge("🔥", "5K Finisher", "Covered 5 km or more")
        if (km >= 10.0) badges += Badge("💎", "10K Club", "Covered 10 km or more")
        if (km >= 21.0975) badges += Badge("🏆", "Half Marathon", "Covered 21.1 km or more")

        val comparable = previous.filter { it.distanceMeters >= 1000.0 && it.avgPaceSecPerKm > 0.0 }
        if (current.distanceMeters >= 1000.0 &&
            current.avgPaceSecPerKm > 0.0 &&
            comparable.isNotEmpty() &&
            current.avgPaceSecPerKm < comparable.minOf { it.avgPaceSecPerKm }
        ) {
            badges += Badge("⚡", "Personal Best Pace", "Your fastest average pace yet")
        }

        if (previous.isNotEmpty() && current.distanceMeters > previous.maxOf { it.distanceMeters }) {
            badges += Badge("🚀", "Longest Workout", "Your longest distance so far")
        }

        val hour = Calendar.getInstance().apply { timeInMillis = current.startTime }.get(Calendar.HOUR_OF_DAY)
        if (hour < 7) badges += Badge("🌅", "Early Bird", "Started before 7 AM")
        if (hour >= 21) badges += Badge("🌙", "Night Owl", "Started after 9 PM")

        return badges
    }
}
