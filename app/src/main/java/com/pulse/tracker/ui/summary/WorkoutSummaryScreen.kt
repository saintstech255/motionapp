package com.pulse.tracker.ui.summary

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.JointType
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.RoundCap
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.pulse.tracker.R
import com.pulse.tracker.domain.model.Badge
import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.WorkoutSummary
import com.pulse.tracker.ui.components.AvatarImage
import com.pulse.tracker.ui.components.GlassCard
import com.pulse.tracker.ui.components.MotionBackground
import com.pulse.tracker.ui.components.bouncyClick
import com.pulse.tracker.ui.theme.LocalMotionPalette
import com.pulse.tracker.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Post-workout screen: avatar header, route preview, totals, badges and the shareable story card. */
@Composable
fun WorkoutSummaryScreen(
    onDone: () -> Unit,
    viewModel: SummaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val p = LocalMotionPalette.current

    MotionBackground {
        when (val s = state) {
            SummaryUiState.Loading ->
                CircularProgressIndicator(Modifier.align(Alignment.Center), color = p.accent)

            SummaryUiState.NotFound ->
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Workout not found", color = p.textPrimary, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(16.dp))
                    GradientButton("BACK", onDone, Modifier.width(200.dp))
                }

            is SummaryUiState.Success -> SummaryContent(s.summary, profile, onDone)
        }
    }
}

@Composable
private fun SummaryContent(
    summary: WorkoutSummary,
    profile: com.pulse.tracker.domain.model.UserProfile,
    onDone: () -> Unit
) {
    val p = LocalMotionPalette.current
    val workout = summary.workout
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---------- Header with avatar ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarImage(profile.avatar, 56.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Text("WORKOUT COMPLETE", style = MaterialTheme.typography.labelSmall, color = p.accent)
                Text(
                    profile.displayName.ifBlank { "Athlete" },
                    style = MaterialTheme.typography.titleLarge,
                    color = p.textPrimary
                )
                Text(Formatters.date(workout.startTime), style = MaterialTheme.typography.bodyMedium, color = p.textMuted)
            }
        }

        // ---------- Route preview ----------
        RoutePreviewMap(
            points = summary.points,
            modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(28.dp))
        )

        // ---------- Hero distance ----------
        GlassCard(Modifier.fillMaxWidth()) {
            Text("TOTAL DISTANCE", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Formatters.distanceKm(workout.distanceMeters),
                    style = MaterialTheme.typography.displayLarge.copy(brush = p.accentBrush, fontFeatureSettings = "tnum")
                )
                Text(
                    "km",
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textMuted,
                    modifier = Modifier.padding(start = 8.dp, bottom = 14.dp)
                )
            }
        }

        // ---------- Stat tiles ----------
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("TIME", Formatters.duration(workout.durationMillis), Modifier.weight(1f))
            StatTile("AVG PACE", Formatters.pace(workout.avgPaceSecPerKm) + " /km", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("AVG SPEED", Formatters.speedKmh(workout.avgSpeedMps) + " km/h", Modifier.weight(1f))
            StatTile("MAX SPEED", Formatters.speedKmh(workout.maxSpeedMps) + " km/h", Modifier.weight(1f))
            StatTile("KCAL", Formatters.estimateCalories(workout.distanceMeters).toString(), Modifier.weight(1f))
        }

        // ---------- Badges ----------
        SectionLabel("BADGES EARNED")
        if (summary.badges.isEmpty()) {
            Text(
                "Keep moving - badges unlock with distance, speed and consistency.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.textMuted
            )
        } else {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                summary.badges.forEach { BadgeCard(it) }
            }
        }

        // ---------- Share card ----------
        SectionLabel("SHARE YOUR WORKOUT")
        // The card is laid out at its true 360x640 dp size, then scaled down and tilted for a 3D feel.
        Box(Modifier.fillMaxWidth().height(500.dp), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            ShareCard(
                profile = profile,
                workout = workout,
                points = summary.points,
                badges = summary.badges,
                modifier = Modifier
                    .requiredSize(ShareCardWidth, ShareCardHeight)
                    .graphicsLayer {
                        scaleX = 0.76f
                        scaleY = 0.76f
                        rotationY = -9f
                        cameraDistance = 24f * density.density
                        shadowElevation = 40f
                        shape = RoundedCornerShape(32.dp)
                        clip = false
                    }
            )
        }

        GradientButton(
            text = if (sharing) "PREPARING…" else "SHARE STORY CARD",
            onClick = {
                if (!sharing) {
                    sharing = true
                    scope.launch {
                        // Pure Android-graphics render on a background thread (no Compose capture API needed)
                        val bitmap = withContext(Dispatchers.Default) {
                            ShareCardRenderer.render(context, p, profile, workout, summary.points, summary.badges)
                        }
                        shareBitmap(context, bitmap, workout.distanceMeters)
                        sharing = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        GlassButton("DONE", onDone, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun RoutePreviewMap(points: List<TrackPoint>, modifier: Modifier = Modifier) {
    val p = LocalMotionPalette.current
    val context = LocalContext.current
    val latLngs = remember(points) { points.map { LatLng(it.latitude, it.longitude) } }
    val mapStyle = remember { MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark) }
    val cameraPositionState = rememberCameraPositionState()

    if (latLngs.isEmpty()) {
        Box(modifier.background(p.glass), contentAlignment = Alignment.Center) {
            Text("No GPS data recorded", color = p.textMuted)
        }
        return
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        properties = MapProperties(mapStyleOptions = mapStyle),
        // Static preview: all gestures off
        uiSettings = MapUiSettings(
            compassEnabled = false,
            indoorLevelPickerEnabled = false,
            mapToolbarEnabled = false,
            myLocationButtonEnabled = false,
            rotationGesturesEnabled = false,
            scrollGesturesEnabled = false,
            scrollGesturesEnabledDuringRotateOrZoom = false,
            tiltGesturesEnabled = false,
            zoomControlsEnabled = false,
            zoomGesturesEnabled = false
        ),
        onMapLoaded = {
            val bounds = LatLngBounds.builder().apply { latLngs.forEach { include(it) } }.build()
            cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, 100))
        }
    ) {
        if (latLngs.size >= 2) {
            Polyline(latLngs, color = p.accent.copy(alpha = 0.28f), width = 30f, jointType = JointType.ROUND, startCap = RoundCap(), endCap = RoundCap())
            Polyline(latLngs, color = p.accent, width = 12f, jointType = JointType.ROUND, startCap = RoundCap(), endCap = RoundCap())
        }
        Circle(center = latLngs.first(), radius = 8.0, fillColor = Color.White, strokeColor = p.accent, strokeWidth = 4f)
        Circle(center = latLngs.last(), radius = 8.0, fillColor = p.accentAlt, strokeColor = Color.White, strokeWidth = 4f)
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
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalMotionPalette.current
    GlassCard(modifier = modifier, cornerRadius = 22.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.textMuted)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = p.textPrimary, maxLines = 1)
    }
}

@Composable
private fun BadgeCard(badge: Badge) {
    val p = LocalMotionPalette.current
    GlassCard(Modifier.width(150.dp), cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(badge.emoji, fontSize = 34.sp)
            Spacer(Modifier.height(6.dp))
            Text(badge.title, style = MaterialTheme.typography.titleMedium, color = p.textPrimary, textAlign = TextAlign.Center)
            Text(badge.description, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 15.sp), color = p.textMuted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun GradientButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMotionPalette.current
    Box(
        modifier = modifier.height(58.dp).bouncyClick(onClick).background(p.accentBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = p.onAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 2.sp)
    }
}

@Composable
private fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalMotionPalette.current
    Box(
        modifier = modifier
            .height(58.dp)
            .bouncyClick(onClick)
            .background(p.glass, CircleShape)
            .androidxBorder(p),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = p.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 2.sp)
    }
}

/** Hairline glass border helper. */
private fun Modifier.androidxBorder(p: com.pulse.tracker.ui.theme.MotionPalette): Modifier =
    this.then(Modifier.border(1.dp, p.glassBorder, CircleShape))

/** Saves the rendered card to the cache folder and opens the Android share sheet. */
private suspend fun shareBitmap(context: Context, bitmap: Bitmap, distanceMeters: Double) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        File(dir, "motion_workout.png").also { f ->
            FileOutputStream(f).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "Just finished ${Formatters.distanceKm(distanceMeters)} km with Motion ⚡")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Share your workout"))
}
