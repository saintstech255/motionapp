package com.pulse.tracker.ui.dashboard

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.RoundCap
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.CameraMoveStartedReason
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.pulse.tracker.R
import com.pulse.tracker.domain.health.HealthScore
import com.pulse.tracker.domain.health.HealthScoreCalculator
import com.pulse.tracker.domain.model.LiveWorkoutState
import com.pulse.tracker.domain.model.TrackingStatus
import com.pulse.tracker.domain.model.UserProfile
import com.pulse.tracker.tracking.LocationService
import com.pulse.tracker.ui.components.AvatarImage
import com.pulse.tracker.ui.components.GlassCard
import com.pulse.tracker.ui.components.HealthScoreRing
import com.pulse.tracker.ui.components.MotionBackground
import com.pulse.tracker.ui.components.bouncyClick
import com.pulse.tracker.ui.theme.LocalMotionPalette
import com.pulse.tracker.util.Formatters
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dashboard with two modes that cross-fade:
 *  - Home (idle):  avatar header, health score ring, metric cards, options, START
 *  - Live (active): map card, live metrics, pause / hold-to-finish controls
 */
@Composable
fun MainDashboardScreen(
    onWorkoutFinished: (Long) -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val live by viewModel.liveState.collectAsStateWithLifecycle()
    val options by viewModel.options.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val health by viewModel.healthScore.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Open the summary once the service has saved the workout
    LaunchedEffect(live.finishedSessionId) {
        live.finishedSessionId?.let {
            onWorkoutFinished(it)
            viewModel.onFinishedHandled()
        }
    }

    // ---------------- Permissions ----------------
    var hasPermission by remember { mutableStateOf(hasFineLocation(context)) }
    var permissionDenied by remember { mutableStateOf(false) }
    var pendingStart by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = hasFineLocation(context)
        permissionDenied = !hasPermission
        if (hasPermission && pendingStart) {
            LocationService.start(context, options.ghostMode, options.audioCoach)
        }
        pendingStart = false
    }

    val onStart = {
        if (hasFineLocation(context)) {
            LocationService.start(context, options.ghostMode, options.audioCoach)
        } else {
            pendingStart = true
            permissionLauncher.launch(requiredPermissions())
        }
    }

    MotionBackground {
        AnimatedContent(
            targetState = live.status == TrackingStatus.IDLE,
            transitionSpec = { fadeIn(tween(350)) togetherWith fadeOut(tween(200)) },
            label = "dashboardMode"
        ) { idle ->
            if (idle) {
                HomeContent(
                    profile = profile,
                    health = health,
                    options = options,
                    permissionDenied = permissionDenied,
                    onToggleGhost = viewModel::toggleGhostMode,
                    onToggleCoach = viewModel::toggleAudioCoach,
                    onStart = onStart,
                    onOpenProfile = onOpenProfile
                )
            } else {
                LiveWorkoutContent(
                    live = live,
                    profile = profile,
                    hasPermission = hasPermission,
                    onPause = { LocationService.pause(context) },
                    onResume = { LocationService.resume(context) },
                    onStop = { LocationService.stop(context) }
                )
            }
        }
    }
}

// =========================================================================================
// HOME (idle)
// =========================================================================================

@Composable
private fun HomeContent(
    profile: UserProfile,
    health: HealthScore,
    options: DashboardOptions,
    permissionDenied: Boolean,
    onToggleGhost: () -> Unit,
    onToggleCoach: () -> Unit,
    onStart: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val p = LocalMotionPalette.current

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 150.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // ---- Header: greeting + avatar ----
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
                    Text(
                        profile.displayName.ifBlank { "Athlete" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.textPrimary
                    )
                }
                AvatarImage(
                    avatar = profile.avatar,
                    size = 54.dp,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenProfile)
                )
            }

            // ---- Health score ----
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("LAST 7 DAYS", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
                    HealthScoreRing(score = health.score, label = health.label, size = 230.dp)
                    Text(
                        "Goal: ${HealthScoreCalculator.WEEKLY_DISTANCE_GOAL_KM.roundToInt()} km  ·  " +
                            "${HealthScoreCalculator.WEEKLY_ACTIVE_DAYS_GOAL} active days",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.textMuted
                    )
                }
            }

            // ---- Metric cards ----
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MetricCard("🏃", "DISTANCE", Formatters.distanceKm(health.weeklyDistanceMeters), "km", Modifier.weight(1f))
                MetricCard("📅", "ACTIVE DAYS", health.activeDays.toString(), "/ ${HealthScoreCalculator.WEEKLY_ACTIVE_DAYS_GOAL}", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                MetricCard("⚡", "BEST PACE", Formatters.pace(health.bestPaceSecPerKm), "/km", Modifier.weight(1f))
                MetricCard("🔥", "CALORIES", health.weeklyCalories.toString(), "kcal", Modifier.weight(1f))
            }

            // ---- Pre-workout options ----
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OptionPill("👻  Ghost Mode", options.ghostMode, onToggleGhost)
                OptionPill("🎧  Audio Coach", options.audioCoach, onToggleCoach)
            }
            if (permissionDenied) {
                Text(
                    "Precise location permission is required to track workouts.",
                    color = p.accentAlt,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // ---- Floating START ----
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, p.backgroundBottom)))
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp)
        ) {
            StartButton(onStart)
        }
    }
}

@Composable
private fun MetricCard(emoji: String, title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    val p = LocalMotionPalette.current
    GlassCard(modifier = modifier, cornerRadius = 24.dp, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.displayMedium, color = p.textPrimary)
            Text(
                unit,
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun OptionPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalMotionPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(p.accentBrush, shape)
                else Modifier.background(p.glass, shape).border(1.dp, p.glassBorder, shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            label,
            color = if (selected) p.onAccent else p.textPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Wide gradient pill with a breathing glow. */
@Composable
private fun StartButton(onClick: () -> Unit) {
    val p = LocalMotionPalette.current
    val transition = rememberInfiniteTransition(label = "startGlow")
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .shadow(24.dp, CircleShape, ambientColor = p.accent.copy(alpha = glow), spotColor = p.accent.copy(alpha = glow))
            .bouncyClick(onClick)
            .background(p.accentBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "START WORKOUT",
            color = p.onAccent,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            letterSpacing = 2.sp
        )
    }
}

// =========================================================================================
// LIVE (recording / paused)
// =========================================================================================

@Composable
private fun LiveWorkoutContent(
    live: LiveWorkoutState,
    profile: UserProfile,
    hasPermission: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit
) {
    val p = LocalMotionPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(0.0, 0.0), 2f)
    }
    var followUser by remember { mutableStateOf(true) }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            fetchCurrentLocation(context) { latLng ->
                scope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 16f)) }
            }
        }
    }

    val lastPoint = live.path.lastOrNull()
    LaunchedEffect(lastPoint, followUser) {
        if (followUser && lastPoint != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLng(LatLng(lastPoint.latitude, lastPoint.longitude)),
                800
            )
        }
    }
    LaunchedEffect(cameraPositionState.isMoving) {
        if (cameraPositionState.isMoving &&
            cameraPositionState.cameraMoveStartedReason == CameraMoveStartedReason.GESTURE
        ) followUser = false
    }

    val mapStyle = remember { MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark) }
    val pathLatLngs = remember(live.path) { live.path.map { LatLng(it.latitude, it.longitude) } }
    val mapShape = RoundedCornerShape(32.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---- Header ----
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StatusPill(live.status)
            Spacer(Modifier.weight(1f))
            GhostBanner(live)
            Spacer(Modifier.width(10.dp))
            AvatarImage(profile.avatar, 40.dp)
        }

        // ---- Map card ----
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(mapShape)
                .border(1.dp, p.glassBorder, mapShape)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(mapStyleOptions = mapStyle, isMyLocationEnabled = hasPermission),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    compassEnabled = false,
                    myLocationButtonEnabled = false,
                    mapToolbarEnabled = false
                )
            ) {
                if (pathLatLngs.size >= 2) {
                    Polyline(pathLatLngs, color = p.accent.copy(alpha = 0.28f), width = 30f, jointType = JointType.ROUND, startCap = RoundCap(), endCap = RoundCap())
                    Polyline(pathLatLngs, color = p.accent, width = 12f, jointType = JointType.ROUND, startCap = RoundCap(), endCap = RoundCap())
                }
                live.ghostPosition?.let { ghost ->
                    Circle(
                        center = LatLng(ghost.latitude, ghost.longitude),
                        radius = 6.0,
                        fillColor = p.accentAlt,
                        strokeColor = Color.White,
                        strokeWidth = 4f
                    )
                }
            }
            if (!followUser) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(p.backgroundBottom.copy(alpha = 0.85f))
                        .border(1.dp, p.glassBorder, CircleShape)
                        .clickable { followUser = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text("◎", color = p.accent, fontSize = 22.sp)
                }
            }
        }

        // ---- Live metrics ----
        GlassCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp)) {
            Text("DISTANCE", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Formatters.distanceKm(live.distanceMeters),
                    style = MaterialTheme.typography.displayLarge.copy(
                        brush = p.accentBrush,
                        fontFeatureSettings = "tnum"
                    )
                )
                Text(
                    "km",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textMuted,
                    modifier = Modifier.padding(start = 8.dp, bottom = 14.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                LiveStat("PACE", Formatters.pace(live.paceSecPerKm), "/km", Modifier.weight(1f))
                LiveStat("TIME", Formatters.duration(live.elapsedMillis), null, Modifier.weight(1f))
                LiveStat("AVG", Formatters.pace(live.avgPaceSecPerKm), "/km", Modifier.weight(1f))
            }
        }

        // ---- Controls ----
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PauseResumeButton(paused = live.status == TrackingStatus.PAUSED, onPause = onPause, onResume = onResume)
            Spacer(Modifier.width(40.dp))
            HoldToStopButton(onStop)
        }
    }
}

@Composable
private fun LiveStat(label: String, value: String, unit: String?, modifier: Modifier = Modifier) {
    val p = LocalMotionPalette.current
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = p.textPrimary
            )
            if (unit != null) {
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = p.textMuted, modifier = Modifier.padding(start = 3.dp))
            }
        }
    }
}

@Composable
private fun StatusPill(status: TrackingStatus) {
    val p = LocalMotionPalette.current
    val pulse = rememberInfiniteTransition(label = "statusPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "dotAlpha"
    )
    val (text, color) = when (status) {
        TrackingStatus.IDLE -> "READY" to p.textMuted
        TrackingStatus.RUNNING -> "RECORDING" to p.accent
        TrackingStatus.PAUSED -> "PAUSED" to p.accentAlt
    }
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(p.glass, shape)
            .border(1.dp, p.glassBorder, shape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .graphicsLayer { alpha = if (status == TrackingStatus.RUNNING) dotAlpha else 1f }
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun GhostBanner(live: LiveWorkoutState) {
    val delta = live.ghostDeltaMeters ?: return
    val p = LocalMotionPalette.current
    val ahead = delta >= 0
    val meters = abs(delta).roundToInt()
    val shape = RoundedCornerShape(50)
    Text(
        text = if (ahead) "👻 $meters m ahead" else "👻 $meters m behind",
        color = p.onAccent,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .clip(shape)
            .background(if (ahead) p.accent else p.accentAlt, shape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

// =========================================================================================
// Controls
// =========================================================================================

@Composable
private fun PauseResumeButton(paused: Boolean, onPause: () -> Unit, onResume: () -> Unit) {
    val p = LocalMotionPalette.current
    Box(
        modifier = Modifier
            .size(84.dp)
            .shadow(20.dp, CircleShape, ambientColor = p.accent, spotColor = p.accent)
            .bouncyClick(if (paused) onResume else onPause)
            .background(p.accentBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (paused) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Resume", tint = p.onAccent, modifier = Modifier.size(46.dp))
        } else {
            // Pause glyph from two rounded bars (avoids the heavy icons-extended library)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(2) {
                    Box(Modifier.size(width = 8.dp, height = 28.dp).background(p.onAccent, RoundedCornerShape(3.dp)))
                }
            }
        }
    }
}

/** Press and hold ~1 s to finish: avoids accidental stops in a pocket or with sweaty fingers. */
@Composable
private fun HoldToStopButton(onStop: () -> Unit) {
    val p = LocalMotionPalette.current
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val currentOnStop by rememberUpdatedState(onStop)

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(p.glass, CircleShape)
                .border(1.dp, p.glassBorder, CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        val job = scope.launch {
                            progress.animateTo(1f, tween(900, easing = LinearEasing))
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnStop()
                        }
                        tryAwaitRelease()
                        job.cancel()
                        scope.launch { progress.snapTo(0f) }
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                drawArc(
                    brush = Brush.linearGradient(listOf(p.accent, p.accentAlt)),
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Box(Modifier.size(26.dp).background(p.textPrimary, RoundedCornerShape(7.dp)))
        }
        Spacer(Modifier.height(8.dp))
        Text("HOLD TO FINISH", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
    }
}

// =========================================================================================
// Helpers
// =========================================================================================

private fun greeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}

private fun hasFineLocation(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

private fun requiredPermissions(): Array<String> {
    val list = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        list += Manifest.permission.POST_NOTIFICATIONS
    }
    return list.toTypedArray()
}

@SuppressLint("MissingPermission") // only called after the permission check above
private fun fetchCurrentLocation(context: Context, onResult: (LatLng) -> Unit) {
    LocationServices.getFusedLocationProviderClient(context)
        .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location ->
            location?.let { onResult(LatLng(it.latitude, it.longitude)) }
        }
}
