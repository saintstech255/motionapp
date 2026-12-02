package com.pulse.tracker.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pulse.tracker.R
import com.pulse.tracker.domain.model.AvatarType
import com.pulse.tracker.ui.theme.LocalMotionPalette
import kotlin.math.roundToInt

/** Maps an avatar choice to its vector drawable (shared by Compose and the native share-card renderer). */
fun AvatarType.drawableRes(): Int = when (this) {
    AvatarType.MALE -> R.drawable.avatar_male
    AvatarType.FEMALE -> R.drawable.avatar_female
}

/** Soft vertical gradient with two blurred colour glows, tinted by the active style. */
@Composable
fun MotionBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val p = LocalMotionPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.backgroundTop, p.backgroundBottom)))
            .drawBehind {
                val topRight = Offset(size.width * 0.95f, size.height * 0.04f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.accent.copy(alpha = 0.28f), Color.Transparent), topRight, size.width * 0.9f),
                    radius = size.width * 0.9f,
                    center = topRight
                )
                val bottomLeft = Offset(0f, size.height * 0.92f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.accentAlt.copy(alpha = 0.22f), Color.Transparent), bottomLeft, size.width * 0.9f),
                    radius = size.width * 0.9f,
                    center = bottomLeft
                )
            },
        content = content
    )
}

/** Glassmorphism card: translucent fill + hairline gradient border. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalMotionPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(p.glass, p.glass.copy(alpha = p.glass.alpha * 0.5f))), shape)
            .border(1.dp, Brush.linearGradient(listOf(p.glassBorder, p.glassBorder.copy(alpha = 0.03f))), shape)
            .padding(contentPadding),
        content = content
    )
}

/** The user's chosen avatar in a glowing ring. Used on the dashboard, profile and summary. */
@Composable
fun AvatarImage(
    avatar: AvatarType,
    size: Dp,
    modifier: Modifier = Modifier,
    showRing: Boolean = true
) {
    val p = LocalMotionPalette.current
    val ring = if (showRing) Modifier.border(2.dp, p.accentBrush, CircleShape).padding(3.dp) else Modifier
    Image(
        painter = painterResource(avatar.drawableRes()),
        contentDescription = "${avatar.label} avatar",
        modifier = modifier.size(size).then(ring).clip(CircleShape)
    )
}

/**
 * Glowing 270-degree health score gauge: sweep-gradient arc (accent -> accentAlt) with a soft halo.
 */
@Composable
fun HealthScoreRing(
    score: Int,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp
) {
    val p = LocalMotionPalette.current
    val progress by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "healthRing"
    )

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val inset = stroke * 1.6f // leave room for the glow
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val sweep = 270f * progress

            // Track
            rotate(135f, center) {
                drawArc(
                    color = Color.White.copy(alpha = 0.08f),
                    startAngle = 0f, sweepAngle = 270f, useCenter = false,
                    topLeft = topLeft, size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }

            if (progress > 0.001f) {
                val brush = Brush.sweepGradient(
                    0f to p.accent,
                    0.75f to p.accentAlt,
                    1f to p.accentAlt,
                    center = center
                )
                rotate(135f, center) {
                    // halo
                    drawArc(
                        brush = brush, startAngle = 0f, sweepAngle = sweep, useCenter = false,
                        topLeft = topLeft, size = arcSize, alpha = 0.22f,
                        style = Stroke(stroke * 2.1f, cap = StrokeCap.Round)
                    )
                    // crisp arc
                    drawArc(
                        brush = brush, startAngle = 0f, sweepAngle = sweep, useCenter = false,
                        topLeft = topLeft, size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = (progress * 100f).roundToInt().toString(),
                style = MaterialTheme.typography.displayLarge,
                color = p.textPrimary
            )
            Text("HEALTH SCORE", style = MaterialTheme.typography.labelSmall, color = p.textMuted)
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                color = p.accent,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Springy press feedback shared by the round/pill buttons. */
@Composable
fun Modifier.bouncyClick(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pressScale"
    )
    return this
        .scale(scale)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}
