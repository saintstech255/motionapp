package com.pulse.tracker.tracking

import com.pulse.tracker.domain.model.LiveWorkoutState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-wide bridge between LocationService (producer) and ViewModels (consumers).
 * The service keeps running even when no Activity exists, so state lives in a singleton
 * rather than in a ViewModel.
 */
@Singleton
class TrackingStateHolder @Inject constructor() {

    private val _state = MutableStateFlow(LiveWorkoutState())
    val state: StateFlow<LiveWorkoutState> = _state.asStateFlow()

    fun update(transform: (LiveWorkoutState) -> LiveWorkoutState) = _state.update(transform)

    fun reset() {
        _state.value = LiveWorkoutState()
    }

    fun consumeFinished() = _state.update { it.copy(finishedSessionId = null) }
}
