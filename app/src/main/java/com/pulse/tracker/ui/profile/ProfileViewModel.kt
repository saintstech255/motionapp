package com.pulse.tracker.ui.profile

import androidx.lifecycle.ViewModel
import com.pulse.tracker.data.prefs.UserPreferencesRepository
import com.pulse.tracker.domain.model.AppStyle
import com.pulse.tracker.domain.model.AvatarType
import com.pulse.tracker.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository
) : ViewModel() {

    val profile: StateFlow<UserProfile> = preferences.profile

    fun setName(name: String) = preferences.setDisplayName(name)
    fun selectAvatar(avatar: AvatarType) = preferences.setAvatar(avatar)

    /** Applied immediately: MotionTheme in MainActivity observes the profile and re-themes the app. */
    fun selectStyle(style: AppStyle) = preferences.setStyle(style)

    fun finish() = preferences.completeOnboarding()
}
