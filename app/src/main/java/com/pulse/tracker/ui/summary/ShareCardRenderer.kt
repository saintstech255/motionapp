package com.pulse.tracker.ui.summary

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.pulse.tracker.domain.model.Badge
import com.pulse.tracker.domain.model.TrackPoint
import com.pulse.tracker.domain.model.UserProfile
import com.pulse.tracker.domain.model.Workout
import com.pulse.tracker.ui.components.drawableRes
import com.pulse.tracker.ui.theme.MotionPalette
import com.pulse.tracker.util.Formatters
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min

/**
 * Renders the 1080x1920 story image with plain Android graphics.
 * Call from a background thread (e.g. Dispatchers.Default); it touches no UI state.
 */
object ShareCardRenderer {

    private const val W = 1080
    private const val H = 1920
    private const val MARGIN = 84f

    fun render(
        context: Context,
        palette: MotionPalette,
        profile: UserProfile,
        workout: Workout,
        points: List<TrackPoint>,
        badges: List<Badge>
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val accent = palette.accent.toArgb()
        val accentAlt = palette.accentAlt.toArgb()
        val textPrimary = palette.textPrimary.toArgb()
        val textMuted = palette.textMuted.toArgb()

        drawBackground(canvas, palette)

        // ---- Header ----
        canvas.drawText("MOTION", MARGIN, 150f, text(accent, 52f, bold = true, spacing = 0.3f))
        canvas.drawText(
            Formatters.date(workout.startTime), W - MARGIN, 150f,
            text(textMuted, 34f, align = Paint.Align.RIGHT)
        )

        // ---- Avatar + name ----
        val cx = MARGIN + 90f
        val cy = 330f
        drawAvatar(context, canvas, profile, cx, cy, 90f, accent, accentAlt)
        canvas.drawText(
            profile.displayName.ifBlank { "Athlete" }, MARGIN + 220f, 318f,
            text(textPrimary, 64f, bold = true)
        )
        canvas.drawText("Workout complete", MARGIN + 220f, 378f, text(textMuted, 38f))

        // ---- Route ----
        drawRoute(canvas, points, RectF(MARGIN, 500f, W - MARGIN, 1130f), accent, accentAlt)

        // ---- Distance ----
        canvas.drawText(
            Formatters.distanceKm(workout.distanceMeters), MARGIN, 1400f,
            text(textPrimary, 300f, light = true)
        )
        canvas.drawText("KILOMETERS", MARGIN + 6f, 1475f, text(accent, 42f, bold = true, spacing = 0.35f))

        // ---- Stats ----
        val columns = listOf(
            "PACE /KM" to Formatters.pace(workout.avgPaceSecPerKm),
            "TIME" to Formatters.duration(workout.durationMillis),
            "KCAL" to Formatters.estimateCalories(workout.distanceMeters).toString()
        )
        columns.forEachIndexed { i, (label, value) ->
            val x = MARGIN + i * 340f
            canvas.drawText(label, x, 1610f, text(textMuted, 32f, bold = true, spacing = 0.2f))
            canvas.drawText(value, x, 1692f, text(textPrimary, 68f, bold = true))
        }

        // ---- Badges ----
        badges.take(5).forEachIndexed { i, badge ->
            canvas.drawText(badge.emoji, MARGIN + i * 105f, 1840f, text(textPrimary, 80f))
        }

        return bitmap
    }

    // ---------------------------------------------------------------------------------

    private fun drawBackground(canvas: Canvas, p: MotionPalette) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, H.toFloat(),
                p.backgroundTop.toArgb(), p.backgroundBottom.toArgb(), Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)
        glow(canvas, W * 0.95f, H * 0.06f, W * 0.9f, p.accent, 0.35f)
        glow(canvas, 0f, H * 0.98f, W * 0.9f, p.accentAlt, 0.30f)
    }

    private fun glow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
        val argb = ColorUtils.setAlphaComponent(color.toArgb(), (alpha * 255).toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, radius, argb, android.graphics.Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawAvatar(
        context: Context, canvas: Canvas, profile: UserProfile,
        cx: Float, cy: Float, r: Float, accent: Int, accentAlt: Int
    ) {
        val drawable = ContextCompat.getDrawable(context, profile.avatar.drawableRes())?.mutate()
        if (drawable != null) {
            canvas.save()
            val clip = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            canvas.clipPath(clip)
            drawable.setBounds((cx - r).toInt(), (cy - r).toInt(), (cx + r).toInt(), (cy + r).toInt())
            drawable.draw(canvas)
            canvas.restore()
        }
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, accent, accentAlt, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, r + 6f, ring)
    }

    /** Same projection as the Compose preview so both renderers match. */
    private fun drawRoute(canvas: Canvas, points: List<TrackPoint>, area: RectF, accent: Int, accentAlt: Int) {
        if (points.size < 2) return
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }

        val lonFactor = cos(Math.toRadians((minLat + maxLat) / 2.0))
        val xRange = (maxLon - minLon) * lonFactor
        val yRange = maxLat - minLat
        if (abs(xRange) < 1e-9 && abs(yRange) < 1e-9) return

        val pad = 50f
        val scale = min(
            (area.width() - 2 * pad) / xRange.coerceAtLeast(1e-9),
            (area.height() - 2 * pad) / yRange.coerceAtLeast(1e-9)
        ).toFloat()
        val offX = area.left + (area.width() - (xRange * scale).toFloat()) / 2f
        val offY = area.top + (area.height() - (yRange * scale).toFloat()) / 2f

        fun x(p: TrackPoint) = offX + ((p.longitude - minLon) * lonFactor * scale).toFloat()
        fun y(p: TrackPoint) = offY + ((maxLat - p.latitude) * scale).toFloat()

        val path = Path()
        points.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p), y(p)) else path.lineTo(x(p), y(p)) }

        val gradient = LinearGradient(area.left, area.top, area.right, area.bottom, accent, accentAlt, Shader.TileMode.CLAMP)
        fun stroke(width: Float, alpha: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            shader = gradient
            this.alpha = alpha
        }
        canvas.drawPath(path, stroke(44f, 64))   // glow
        canvas.drawPath(path, stroke(15f, 255))  // crisp line

        val first = points.first()
        val last = points.last()
        canvas.drawCircle(x(first), y(first), 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
        canvas.drawCircle(x(last), y(last), 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentAlt })
    }

    private fun text(
        color: Int,
        size: Float,
        bold: Boolean = false,
        light: Boolean = false,
        spacing: Float = 0f,
        align: Paint.Align = Paint.Align.LEFT
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = align
        letterSpacing = spacing
        typeface = Typeface.create(
            if (light) "sans-serif-light" else "sans-serif",
            if (bold) Typeface.BOLD else Typeface.NORMAL
        )
    }
}
