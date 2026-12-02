package com.pulse.tracker.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.animation
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin

private val MotionBlack = Color(0xFF07090B)
private val MotionLime = Color(0xFFC7FF35)

@Composable
fun MotionSplashScreen(onFinished: () -> Unit) {
    val titleAlpha = remember { Animatable(0f) }
    val titleBlur = remember { Animatable(16f) }
    val titleScale = remember { Animatable(0.82f) }
    val runnerMotion = rememberInfiniteTransition(label = "runner-motion")
    val stride by runnerMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 620,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "running-stride"
    )

    LaunchedEffect(Unit) {
        titleAlpha.animateTo(1f, androidx.compose.animation.core.tween(520))
        titleBlur.animateTo(0f, androidx.compose.animation.core.tween(520))
        titleScale.animateTo(1f, androidx.compose.animation.core.tween(520))
        delay(780)
        titleAlpha.animateTo(0f, androidx.compose.animation.core.tween(680))
        titleBlur.animateTo(18f, androidx.compose.animation.core.tween(680))
        delay(260)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF111713), MotionBlack, Color(0xFF030405))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            RunnerArtwork(
                stride = stride,
                modifier = Modifier.size(width = 250.dp, height = 250.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "MOTION",
                color = Color.White.copy(alpha = titleAlpha.value),
                fontSize = 42.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 9.sp,
                modifier = Modifier
                    .graphicsLayer {
                        alpha = titleAlpha.value
                        scaleX = titleScale.value
                        scaleY = titleScale.value
                    }
                    .blur(titleBlur.value.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "MOVE BEYOND",
                color = MotionLime.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
        }
    }
}

@Composable
private fun RunnerArtwork(stride: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.48f)
        val glowRadius = w * 0.43f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(MotionLime.copy(alpha = 0.17f), Color.Transparent),
                center = center,
                radius = glowRadius
            ),
            radius = glowRadius,
            center = center
        )

        // Fine speed trails give the runner a sense of forward motion.
        for (i in 0..5) {
            val y = h * (0.37f + i * 0.055f)
            val trailWidth = w * (0.10f + (i % 3) * 0.055f)
            drawLine(
                color = MotionLime.copy(alpha = 0.10f + (i % 2) * 0.05f),
                start = Offset(w * 0.08f, y),
                end = Offset(w * 0.08f + trailWidth, y - h * 0.025f),
                strokeWidth = w * 0.008f,
                cap = StrokeCap.Round
            )
        }

        val swing = sin(stride * Math.PI).toFloat()
        val stroke = w * 0.047f
        fun limb(start: Offset, end: Offset, width: Float = stroke, color: Color = Color.White) {
            drawLine(color, start, end, width, cap = StrokeCap.Round)
        }

        val head = Offset(w * 0.59f, h * 0.19f + swing * h * 0.008f)
        drawCircle(Color.White, radius = w * 0.052f, center = head)

        val shoulder = Offset(w * 0.53f, h * 0.29f)
        val hip = Offset(w * 0.47f, h * 0.52f)
        val torso = Path().apply {
            moveTo(shoulder.x, shoulder.y)
            cubicTo(w * 0.51f, h * 0.37f, w * 0.48f, h * 0.44f, hip.x, hip.y)
        }
        drawPath(torso, MotionLime, style = Stroke(width = stroke * 1.35f, cap = StrokeCap.Round))

        val armSwing = swing * h * 0.07f
        val nearElbow = Offset(w * 0.67f, h * 0.37f - armSwing)
        val nearHand = Offset(w * 0.59f, h * 0.48f - armSwing)
        limb(shoulder, nearElbow, color = Color.White)
        limb(nearElbow, nearHand, color = Color.White)

        val farShoulder = Offset(w * 0.49f, h * 0.31f)
        val farElbow = Offset(w * 0.37f, h * 0.40f + armSwing)
        val farHand = Offset(w * 0.31f, h * 0.31f + armSwing)
        limb(farShoulder, farElbow, color = MotionLime.copy(alpha = 0.8f))
        limb(farElbow, farHand, color = MotionLime.copy(alpha = 0.8f))

        val nearKnee = Offset(w * 0.62f, h * 0.62f + swing * h * 0.055f)
        val nearFoot = Offset(w * 0.76f, h * 0.72f + swing * h * 0.025f)
        limb(hip, nearKnee, width = stroke * 1.12f)
        limb(nearKnee, nearFoot, width = stroke * 1.12f)

        val farKnee = Offset(w * 0.35f, h * 0.65f - swing * h * 0.045f)
        val farFoot = Offset(w * 0.24f, h * 0.79f - swing * h * 0.02f)
        limb(hip, farKnee, width = stroke * 1.12f, color = MotionLime)
        limb(farKnee, farFoot, width = stroke * 1.12f, color = MotionLime)
    }
}
