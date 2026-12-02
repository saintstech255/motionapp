package com.pulse.tracker.ui

import androidx.lifecycle.ViewModel
import com.pulse.tracker.data.prefs.UserPreferencesRepository
import com.pulse.tracker.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Activity-level state: which UI style is active and whether onboarding is needed. */
@HiltViewModel
class AppViewModel @Inject constructor(
    preferences: UserPreferencesRepository
) : ViewModel() {
    val profile: StateFlow<UserProfile> = preferences.profile
}
