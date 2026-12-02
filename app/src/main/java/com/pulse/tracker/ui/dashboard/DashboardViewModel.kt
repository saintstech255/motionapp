package com.pulse.tracker.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pulse.tracker.data.prefs.UserPreferencesRepository
import com.pulse.tracker.domain.health.HealthScore
import com.pulse.tracker.domain.model.LiveWorkoutState
import com.pulse.tracker.domain.model.UserProfile
import com.pulse.tracker.domain.usecase.ObserveHealthScoreUseCase
import com.pulse.tracker.tracking.TrackingStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/** Pre-workout switches chosen on the dashboard and passed to the service on start. */
data class DashboardOptions(
    val ghostMode: Boolean = false,
    val audioCoach: Boolean = true
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val stateHolder: TrackingStateHolder,
    preferences: UserPreferencesRepository,
    observeHealthScore: ObserveHealthScoreUseCase
) : ViewModel() {

    /** Live metrics pushed by LocationService. */
    val liveState: StateFlow<LiveWorkoutState> = stateHolder.state

    /** Name + avatar (+ style) of the current user. */
    val profile: StateFlow<UserProfile> = preferences.profile

    /** Weekly health score for the ring and metric cards. */
    val healthScore: StateFlow<HealthScore> = observeHealthScore()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HealthScore())

    private val _options = MutableStateFlow(DashboardOptions())
    val options: StateFlow<DashboardOptions> = _options.asStateFlow()

    fun toggleGhostMode() = _options.update { it.copy(ghostMode = !it.ghostMode) }
    fun toggleAudioCoach() = _options.update { it.copy(audioCoach = !it.audioCoach) }

    /** Call after navigating to the summary so the event is not delivered twice. */
    fun onFinishedHandled() = stateHolder.consumeFinished()
}
