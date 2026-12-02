package com.pulse.tracker.data.prefs

import android.content.Context
import com.pulse.tracker.domain.model.AppStyle
import com.pulse.tracker.domain.model.AvatarType
import com.pulse.tracker.domain.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stores the profile (name, avatar, UI style, onboarding flag). The initial value is read
 * synchronously so the very first frame already uses the right theme (no flash of default style).
 */
@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("motion_prefs", Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(load())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    fun setDisplayName(name: String) = update { it.copy(displayName = name.take(24)) }
    fun setAvatar(avatar: AvatarType) = update { it.copy(avatar = avatar) }
    fun setStyle(style: AppStyle) = update { it.copy(style = style) }
    fun completeOnboarding() = update { it.copy(onboardingDone = true) }

    private fun update(transform: (UserProfile) -> UserProfile) {
        val next = transform(_profile.value)
        _profile.value = next
        prefs.edit()
            .putString(KEY_NAME, next.displayName)
            .putString(KEY_AVATAR, next.avatar.name)
            .putString(KEY_STYLE, next.style.name)
            .putBoolean(KEY_ONBOARDED, next.onboardingDone)
            .apply()
    }

    private fun load(): UserProfile = UserProfile(
        displayName = prefs.getString(KEY_NAME, "") ?: "",
        avatar = runCatching { AvatarType.valueOf(prefs.getString(KEY_AVATAR, "") ?: "") }
            .getOrDefault(AvatarType.MALE),
        style = runCatching { AppStyle.valueOf(prefs.getString(KEY_STYLE, "") ?: "") }
            .getOrDefault(AppStyle.BURGUNDY_GLOW),
        onboardingDone = prefs.getBoolean(KEY_ONBOARDED, false)
    )

    private companion object {
        const val KEY_NAME = "display_name"
        const val KEY_AVATAR = "avatar"
        const val KEY_STYLE = "style"
        const val KEY_ONBOARDED = "onboarded"
    }
}
