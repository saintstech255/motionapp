package com.pulse.tracker.domain.model

enum class AvatarType(val label: String) {
    MALE("Male"),
    FEMALE("Female")
}

/** The selectable UI styles. Colors live in ui/theme/Theme.kt (MotionPalettes). */
enum class AppStyle(val label: String, val tagline: String) {
    BURGUNDY_GLOW("Burgundy Glow", "Warm, soft and cinematic"),
    MIDNIGHT_NEON("Midnight Neon", "Pure black with electric green"),
    OCEAN_GLASS("Ocean Glass", "Cool teal and violet"),
    GRAPHITE_GOLD("Graphite Gold", "Premium warm graphite")
}

data class UserProfile(
    val displayName: String = "",
    val avatar: AvatarType = AvatarType.MALE,
    val style: AppStyle = AppStyle.BURGUNDY_GLOW,
    val onboardingDone: Boolean = false
)
