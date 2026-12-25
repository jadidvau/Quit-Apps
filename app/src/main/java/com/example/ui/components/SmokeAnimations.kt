package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.QSTheme
import com.example.ui.theme.SunMoteGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ambient hero background canvas:
 * Layered sinusoidal curling translucent smoke wisps (alpha 0.04–0.12) that drift gently upward
 * and progressively thin out into calm sunlit air as the user's smoke-free streak grows.
 */
@Composable
fun ClearingSmokeHeroCanvas(
    streakDays: Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val isDark = QSTheme.colors.isDark
    val emerald = QSTheme.colors.emerald
    val hazeBaseColor = if (isDark) Color(0xFFDDE2DF) else Color(0xFF5D6662)

    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "smoke_drift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "smoke_phase"
        )
        p
    }

    // Haze density: 1.0 on Day 0 -> ~0.35 by Day 3 -> 0.06 by Day 7+
    val smokeDensity = (1f - (streakDays / 7f)).coerceIn(0.06f, 1f)
    // Sunlight motes emerge smoothly starting Day 3 -> full clarity at Day 7+
    val moteVisibility = ((streakDays - 2.5f) / 4.5f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Subtle calm atmospheric gradient wash
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    emerald.copy(alpha = if (isDark) 0.09f else 0.06f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = h
            )
        )

        // Layered sinusoidal curling smoke wisps
        val wispCount = 5
        for (i in 0 until wispCount) {
            val baseAlpha = (0.045f + (i % 3) * 0.025f) * smokeDensity
            if (baseAlpha < 0.004f) continue

            val path = Path()
            val startX = w * (0.14f + i * 0.19f)
            val amplitude = w * (0.035f + (i % 2) * 0.022f)
            val freq = 2.1f + (i % 3) * 0.55f
            val speedOffset = phase + i * 1.15f
            val steps = 28

            for (s in 0..steps) {
                val t = s / steps.toFloat()
                val y = h * (1.06f - t * 1.18f)
                val curl = sin(t * freq * PI.toFloat() + speedOffset) * amplitude * (0.5f + t * 0.7f)
                val drift = cos(t * 1.6f + speedOffset * 0.7f) * w * 0.015f
                val x = startX + curl + drift
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            drawPath(
                path = path,
                color = hazeBaseColor.copy(alpha = baseAlpha.coerceAtMost(0.12f)),
                style = Stroke(
                    width = (18f + (i % 3) * 14f) * (0.55f + 0.45f * smokeDensity),
                    cap = StrokeCap.Round
                )
            )
        }

        // Soft floating sunlight motes appearing as air clears (Day 3 -> Day 7+)
        if (moteVisibility > 0.02f) {
            val moteCount = 12
            val moteColor = if (isDark) SunMoteGold else emerald
            for (m in 0 until moteCount) {
                val seedX = ((m * 73) % 100) / 100f
                val seedY = ((m * 41) % 100) / 100f
                val x = w * seedX + sin(phase + m * 0.9f) * 14f
                val rawY = (seedY - (phase / (2f * PI.toFloat())) * 0.35f + 1f) % 1f
                val y = h * rawY
                val radius = 2.5f + (m % 3) * 1.8f
                val alpha = (0.14f + 0.12f * sin(phase * 2f + m).coerceAtLeast(0f)) * moteVisibility

                drawCircle(
                    color = moteColor.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }
    }
}

/**
 * Brief, tasteful 2-second slip animation:
 * Minimal burning-ember glow dot pulse with delicate rising smoke curls that dissipate softly.
 */
@Composable
fun SlipEmberOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(0f) }
    val emberColor = QSTheme.colors.ember
    val smokeColor = if (QSTheme.colors.isDark) Color(0xFFD0D5D2) else Color(0xFF6B726E)

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        if (reducedMotion) {
            progress.animateTo(1f, tween(400))
        } else {
            progress.animateTo(1f, tween(2000, easing = FastOutSlowInEasing))
        }
    }

    val p = progress.value
    if (p <= 0f || p >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val centerX = size.width * 0.5f
        val originY = size.height * 0.78f

        // Ember glow pulse (fades smoothly after 0.65)
        val emberAlpha = when {
            p < 0.2f -> (p / 0.2f)
            p < 0.85f -> 1f - ((p - 0.2f) / 0.65f)
            else -> 0f
        }.coerceIn(0f, 1f)

        val haloRadius = 18f + 34f * sin(p * PI.toFloat())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    emberColor.copy(alpha = 0.55f * emberAlpha),
                    emberColor.copy(alpha = 0.12f * emberAlpha),
                    Color.Transparent
                ),
                center = Offset(centerX, originY),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(centerX, originY)
        )
        drawCircle(
            color = emberColor.copy(alpha = 0.92f * emberAlpha),
            radius = 6f + 2.5f * sin(p * 12f).coerceAtLeast(0f),
            center = Offset(centerX, originY)
        )

        // Delicate rising smoke curls that dissipate softly
        if (!reducedMotion) {
            val curls = 3
            for (c in 0 until curls) {
                val curlFade = (1f - p) * (0.28f - c * 0.05f)
                val path = Path()
                val rise = size.height * 0.58f * p
                val xOffset = (c - 1) * 18f
                val segments = 16
                for (s in 0..segments) {
                    val t = s / segments.toFloat()
                    val y = originY - rise * t
                    val sway = sin(t * 4.5f + p * 7f + c * 1.4f) * (10f + 24f * t * p)
                    val x = centerX + xOffset + sway
                    if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = smokeColor.copy(alpha = curlFade.coerceAtLeast(0f)),
                    style = Stroke(width = 6f + c * 2f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Delicate emerald ripple & particle burst when defeating a craving or reaching a milestone.
 */
@Composable
fun EmeraldBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return
    val progress = remember { Animatable(0f) }
    val emerald = QSTheme.colors.emerald

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }

    val p = progress.value
    if (p <= 0f || p >= 1f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.45f)
        val maxRadius = size.minDimension * 0.48f
        val fade = (1f - p).coerceIn(0f, 1f)

        drawCircle(
            color = emerald.copy(alpha = 0.25f * fade),
            radius = maxRadius * p,
            center = center,
            style = Stroke(width = (8f * fade).coerceAtLeast(1f))
        )

        val dots = 12
        for (i in 0 until dots) {
            val angle = (i * (2f * PI / dots)).toFloat()
            val dist = maxRadius * (0.2f + 0.72f * p)
            val dx = center.x + cos(angle) * dist
            val dy = center.y + sin(angle) * dist
            drawCircle(
                color = emerald.copy(alpha = 0.65f * fade),
                radius = (5.5f * fade).coerceAtLeast(1.5f),
                center = Offset(dx, dy)
            )
        }
    }
}

/**
 * Organic expanding/contracting layered halo ring for 4-7-8 breathing visualizer.
 * [expansion]: 0f = deflated (start of inhale / end of exhale), 1f = fully expanded (hold).
 */
@Composable
fun BreathingHaloCanvas(
    expansion: Float,
    modifier: Modifier = Modifier
) {
    val emerald = QSTheme.colors.emerald
    val border = QSTheme.colors.border

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.47f
        val minR = size.minDimension * 0.20f
        val r = minR + (maxR - minR) * expansion.coerceIn(0f, 1f)

        // Outer quiet guide ring
        drawCircle(
            color = border,
            radius = maxR,
            center = center,
            style = Stroke(width = 1.5f)
        )

        // Outer soft halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    emerald.copy(alpha = 0.14f + 0.08f * expansion),
                    emerald.copy(alpha = 0.03f),
                    Color.Transparent
                ),
                center = center,
                radius = r * 1.18f
            ),
            radius = r * 1.18f,
            center = center
        )

        // Middle translucent ring
        drawCircle(
            color = emerald.copy(alpha = 0.18f + 0.10f * expansion),
            radius = r * 0.88f,
            center = center
        )

        // Core organic disc
        drawCircle(
            color = emerald.copy(alpha = 0.88f),
            radius = r * 0.56f,
            center = center
        )
    }
}

/**
 * Soft radial breathing glow for the active Health Recovery milestone card.
 */
@Composable
fun LungRecoveryPulseGlow(modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    val emerald = QSTheme.colors.emerald

    val pulse = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "lung_pulse")
        val v by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_value"
        )
        v
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.86f, size.height * 0.25f)
        val radius = size.minDimension * (0.75f + 0.28f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    emerald.copy(alpha = 0.11f + 0.07f * pulse),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}
