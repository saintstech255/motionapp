package com.pulse.tracker.domain.usecase

import com.pulse.tracker.domain.health.HealthScore
import com.pulse.tracker.domain.health.HealthScoreCalculator
import com.pulse.tracker.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveHealthScoreUseCase @Inject constructor(
    private val repository: WorkoutRepository
) {
    operator fun invoke(): Flow<HealthScore> =
        repository.observeCompletedWorkouts().map { HealthScoreCalculator.calculate(it) }
}
