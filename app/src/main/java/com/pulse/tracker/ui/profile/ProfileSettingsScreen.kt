package com.pulse.tracker.ui.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.tracker.domain.model.AppStyle
import com.pulse.tracker.domain.model.AvatarType
import com.pulse.tracker.ui.components.AvatarImage
import com.pulse.tracker.ui.components.GlassCard
import com.pulse.tracker.ui.components.MotionBackground
import com.pulse.tracker.ui.components.bouncyClick
import com.pulse.tracker.ui.theme.LocalMotionPalette
import com.pulse.tracker.ui.theme.MotionPalettes

/**
 * Used twice:
 *  - isOnboarding = true  : first launch ("Welcome to Motion"), button reads "Continue"
 *  - isOnboarding = false : opened from the dashboard avatar, button reads "Done"
 * Avatar and style changes apply instantly, so the user sees the new look while choosing.
 */
@Composable
fun ProfileSettingsScreen(
    isOnboarding: Boolean,
    onFinished: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val p = LocalMotionPalette.current
    var name by remember { mutableStateOf(profile.displayName) }

    MotionBackground {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (isOnboarding) "Welcome to Motion" else "Profile & Style",
                style = MaterialTheme.typography.headlineMedium,
                color = p.textPrimary
            )
            Text(
                if (isOnboarding) "Pick your avatar and the look you like. You can change both later."
                else "Choose how Motion looks and who appears on your dashboard.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )

            // ---------------- Avatar ----------------
            SectionLabel("YOUR AVATAR")
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AvatarType.values().forEach { type ->
                    AvatarChoiceCard(
                        type = type,
                        selected = profile.avatar == type,
                        onClick = { viewModel.selectAvatar(type) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---------------- Name ----------------
            SectionLabel("YOUR NAME")
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(24)
                    viewModel.setName(name)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Athlete", color = p.textMuted) },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = p.textPrimary,
                    unfocusedTextColor = p.textPrimary,
                    cursorColor = p.accent,
                    focusedBorderColor = p.accent,
                    unfocusedBorderColor = p.glassBorder,
                    focusedContainerColor = p.glass,
                    unfocusedContainerColor = p.glass
                )
            )

            // ---------------- UI style ----------------
            SectionLabel("APP STYLE")
            AppStyle.values().forEach { style ->
                StyleCard(
                    style = style,
                    selected = profile.style == style,
                    onClick = { viewModel.selectStyle(style) }
                )
            }

            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .bouncyClick {
                        if (isOnboarding) viewModel.finish()
                        onFinished()
                    }
                    .background(p.accentBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (isOnboarding) "CONTINUE" else "DONE",
                    color = p.onAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 2.sp
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = LocalMotionPalette.current.textMuted,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun AvatarChoiceCard(
    type: AvatarType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMotionPalette.current
    val scale by animateFloatAsState(if (selected) 1.04f else 0.97f, label = "avatarScale")
    val shape = RoundedCornerShape(28.dp)

    GlassCard(
        modifier = modifier
            .scale(scale)
            .then(if (selected) Modifier.border(2.dp, p.accentBrush, shape) else Modifier)
            .clickable(onClick = onClick),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp, horizontal = 12.dp)
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AvatarImage(type, 92.dp, showRing = selected)
            Spacer(Modifier.height(10.dp))
            Text(
                type.label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) p.accent else p.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StyleCard(style: AppStyle, selected: Boolean, onClick: () -> Unit) {
    val current = LocalMotionPalette.current
    val swatch = MotionPalettes.forStyle(style)
    val shape = RoundedCornerShape(24.dp)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.border(2.dp, current.accentBrush, shape) else Modifier)
            .clickable(onClick = onClick),
        cornerRadius = 24.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Mini preview of the style: its background gradient with an accent dot pair
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(swatch.backgroundTop, swatch.backgroundBottom)))
                    .border(1.dp, swatch.glassBorder, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(14.dp).background(swatch.accent, CircleShape))
                    Box(Modifier.size(14.dp).background(swatch.accentAlt, CircleShape))
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(style.label, style = MaterialTheme.typography.titleMedium, color = current.textPrimary, fontWeight = FontWeight.SemiBold)
                Text(style.tagline, style = MaterialTheme.typography.bodyMedium, color = current.textMuted)
            }
            if (selected) {
                Box(
                    Modifier.size(26.dp).background(current.accentBrush, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("✓", color = current.onAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
            }
        }
    }
}
