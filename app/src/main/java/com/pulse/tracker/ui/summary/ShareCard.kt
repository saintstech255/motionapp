package com.pulse.tracker.ui.summary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulse.tracker.domain.model.Badge
import com.pulse.tracker.domain.model.GeoPoint
import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.UserProfile
import com.pulse.tracker.domain.model.Workout
import com.pulse.tracker.ui.components.AvatarImage
import com.pulse.tracker.ui.theme.LocalMotionPalette
import com.pulse.tracker.ui.theme.MotionPalette
import com.pulse.tracker.util.Formatters
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

/** 9:16 design size (360x640 dp = 1080x1920 px at 3x), the Instagram/TikTok story ratio. */
val ShareCardWidth = 360.dp
val ShareCardHeight = 640.dp

/**
 * Live preview of the story card. The exported PNG is produced by [ShareCardRenderer] with the
 * same layout, so what you see here is what gets shared.
 */
@Composable
fun ShareCard(
    profile: UserProfile,
    workout: Workout,
    points: List<TrackPoint>,
    badges: List<Badge>,
    modifier: Modifier = Modifier
) {
    val p = LocalMotionPalette.current
    val route = remember(points) { points.map { it.toGeoPoint() } }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(p.backgroundTop, p.backgroundBottom)))
    ) {
        // Ambient glows
        Canvas(Modifier.fillMaxSize()) {
            val tr = Offset(size.width * 0.95f, size.height * 0.06f)
            drawCircle(Brush.radialGradient(listOf(p.accent.copy(alpha = 0.35f), Color.Transparent), tr, size.width * 0.9f), size.width * 0.9f, tr)
            val bl = Offset(0f, size.height * 0.98f)
            drawCircle(Brush.radialGradient(listOf(p.accentAlt.copy(alpha = 0.30f), Color.Transparent), bl, size.width * 0.9f), size.width * 0.9f, bl)
        }

        Column(Modifier.fillMaxSize().padding(28.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MOTION", color = p.accent, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                Text(Formatters.date(workout.startTime), color = p.textMuted, fontSize = 12.sp)
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarImage(profile.avatar, 56.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(profile.displayName.ifBlank { "Athlete" }, color = p.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Workout complete", color = p.textMuted, fontSize = 13.sp)
                }
            }

            Canvas(Modifier.weight(1f).fillMaxWidth().padding(vertical = 14.dp)) {
                drawRoute(route, p)
            }

            Text(
                Formatters.distanceKm(workout.distanceMeters),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 92.sp, lineHeight = 96.sp),
                color = p.textPrimary
            )
            Text("KILOMETERS", color = p.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                CardStat("PACE /KM", Formatters.pace(workout.avgPaceSecPerKm))
                CardStat("TIME", Formatters.duration(workout.durationMillis))
                CardStat("KCAL", Formatters.estimateCalories(workout.distanceMeters).toString())
            }

            if (badges.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    badges.take(5).forEach { Text(it.emoji, fontSize = 26.sp) }
                }
            }
        }
    }
}

@Composable
private fun CardStat(label: String, value: String) {
    val p = LocalMotionPalette.current
    Column {
        Text(label, color = p.textMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
        Text(value, color = p.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

/** Projects lat/lng into the canvas (keeping the real aspect ratio) and strokes it with a glow. */
private fun DrawScope.drawRoute(points: List<GeoPoint>, p: MotionPalette) {
    if (points.size < 2) return
    val minLat = points.minOf { it.latitude }
    val maxLat = points.maxOf { it.latitude }
    val minLon = points.minOf { it.longitude }
    val maxLon = points.maxOf { it.longitude }

    val lonFactor = cos(Math.toRadians((minLat + maxLat) / 2.0))
    val xRange = (maxLon - minLon) * lonFactor
    val yRange = maxLat - minLat
    if (abs(xRange) < 1e-9 && abs(yRange) < 1e-9) return

    val pad = 24.dp.toPx()
    val scale = min(
        (size.width - 2 * pad) / xRange.coerceAtLeast(1e-9),
        (size.height - 2 * pad) / yRange.coerceAtLeast(1e-9)
    ).toFloat()
    val offX = (size.width - (xRange * scale).toFloat()) / 2f
    val offY = (size.height - (yRange * scale).toFloat()) / 2f

    fun project(g: GeoPoint) = Offset(
        offX + ((g.longitude - minLon) * lonFactor * scale).toFloat(),
        offY + ((maxLat - g.latitude) * scale).toFloat()
    )

    val path = Path()
    points.forEachIndexed { i, g ->
        val o = project(g)
        if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
    }
    val brush = Brush.linearGradient(listOf(p.accent, p.accentAlt), Offset(0f, 0f), Offset(size.width, size.height))
    drawPath(path, brush, alpha = 0.25f, style = Stroke(22f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, brush, style = Stroke(7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(Color.White, 11f, project(points.first()))
    drawCircle(p.accentAlt, 11f, project(points.last()))
}
