package com.pulse.tracker.domain.usecase

import com.pulse.tracker.domain.ghost.GhostRacer
import com.pulse.tracker.domain.repository.WorkoutRepository
import javax.inject.Inject

/** Finds the user's best previous workout and turns it into a [GhostRacer] opponent. */
class GetGhostRacerUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    suspend operator fun invoke(minDistanceMeters: Double = 1000.0): GhostRacer? {
        val best = repository.getBestWorkout(minDistanceMeters) ?: return null
        val racer = GhostRacer(repository.getPoints(best.id))
        return if (racer.isUsable) racer else null
    }
}
