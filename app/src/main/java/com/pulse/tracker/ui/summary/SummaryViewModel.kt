package com.pulse.tracker.ui.summary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pulse.tracker.data.prefs.UserPreferencesRepository
import com.pulse.tracker.domain.model.UserProfile
import com.pulse.tracker.domain.model.WorkoutSummary
import com.pulse.tracker.domain.usecase.GetWorkoutSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SummaryUiState {
    data object Loading : SummaryUiState
    data object NotFound : SummaryUiState
    data class Success(val summary: WorkoutSummary) : SummaryUiState
}

@HiltViewModel
class SummaryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    preferences: UserPreferencesRepository,
    private val getSummary: GetWorkoutSummaryUseCase
) : ViewModel() {

    private val sessionId: Long = checkNotNull(savedStateHandle["sessionId"])

    /** Avatar + name shown on the summary and baked into the share card. */
    val profile: StateFlow<UserProfile> = preferences.profile

    private val _uiState = MutableStateFlow<SummaryUiState>(SummaryUiState.Loading)
    val uiState: StateFlow<SummaryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val summary = getSummary(sessionId)
            _uiState.value = if (summary != null) SummaryUiState.Success(summary) else SummaryUiState.NotFound
        }
    }
}
