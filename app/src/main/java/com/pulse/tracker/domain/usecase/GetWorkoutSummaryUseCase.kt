package com.pulse.tracker.domain.usecase

import com.pulse.tracker.domain.badges.BadgeEngine
import com.pulse.tracker.domain.model.WorkoutSummary
import com.pulse.tracker.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Loads a workout with its route and the badges it earned versus earlier workouts. */
class GetWorkoutSummaryUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(sessionId: Long): WorkoutSummary? {
        val workout = repository.getWorkout(sessionId) ?: return null
        val points = repository.getPoints(sessionId)
        val previous = repository.getCompletedWorkouts()
            .filter { it.id != sessionId && it.startTime < workout.startTime }
        return WorkoutSummary(workout, points, BadgeEngine.evaluate(workout, previous))
    }
}
