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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import com.example.ui.theme.QSTheme
import com.example.ui.theme.SunMoteGold
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Returns a subtle time-of-day atmospheric tint for the Home hero card:
 * - Light mode: soft warm ivory-amber morning -> crisp alabaster midday -> serene cool dusk evening/night
 * - Dark mode: deep emerald-charcoal depth tuned gently by hour
 */
@Composable
fun rememberTimeOfDayAmbientTint(isDark: Boolean): Color {
    return remember(isDark) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (isDark) {
            when (hour) {
                in 5..10 -> Color(0xFF2B6B56).copy(alpha = 0.11f) // calm dawn
                in 11..16 -> Color(0xFF3E8E72).copy(alpha = 0.08f) // balanced midday
                else -> Color(0xFF264E46).copy(alpha = 0.14f) // deep evening emerald-charcoal
            }
        } else {
            when (hour) {
                in 5..10 -> Color(0xFFE7C896).copy(alpha = 0.16f) // soft warm ivory-amber glow
                in 11..16 -> Color(0xFF2B6B56).copy(alpha = 0.05f) // crisp neutral alabaster
                else -> Color(0xFF7B8E9B).copy(alpha = 0.10f) // serene cool dusk tint
            }
        }
    }
}

/**
 * Ambient hero background canvas:
 * Ultra-refined feathered radial-gradient mist wisps (0.03..0.06 alpha max) drifting gently
 * around the outer perimeter while keeping the center behind the currency figure razor-sharp.
 * Progressively clears as streak grows: Day 0 subtle mist -> Day 3 faint wisps -> Day 7+ clear air with floating motes.
 */
@Composable
fun ClearingSmokeHeroCanvas(
    streakDays: Float,
    ambientTint: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val isDark = QSTheme.colors.isDark
    val emerald = QSTheme.colors.emerald
    val highlight = QSTheme.colors.highlight
    val hazeBaseColor = if (isDark) Color(0xFFD8DFDC) else Color(0xFF56605D)

    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "smoke_drift")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "smoke_phase"
        )
        p
    }

    // Day 0 -> 1.0, Day 3 -> ~0.5, Day 7+ -> minimal serene clear air
    val smokeDensity = (1f - (streakDays / 7f)).coerceIn(0.0f, 1f)
    val moteVisibility = ((streakDays - 2.0f) / 5.0f).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // Delicate time-of-day atmospheric wash along top edge fading to transparent
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (ambientTint == Color.Transparent) {
                        emerald.copy(alpha = if (isDark) 0.06f else 0.045f)
                    } else {
                        ambientTint.copy(alpha = ambientTint.alpha * 0.65f)
                    },
                    Color.Transparent
                ),
                startY = 0f,
                endY = h * 0.72f
            )
        )

        // Feathered radial-gradient mist puffs orbiting outer edges (never cutting through the hero ৳ counter)
        if (smokeDensity > 0.02f) {
            data class WispAnchor(
                val baseX: Float,
                val baseY: Float,
                val radiusX: Float,
                val driftX: Float,
                val driftY: Float,
                val maxAlpha: Float,
                val phaseOffset: Float
            )

            val anchors = listOf(
                // Upper-right & top corner wisps
                WispAnchor(0.88f, 0.14f, 0.42f, 0.055f, 0.025f, 0.055f, 0.0f),
                WispAnchor(0.14f, 0.18f, 0.36f, 0.045f, 0.020f, 0.042f, 1.4f),
                // Outer side gentle clouds
                WispAnchor(0.96f, 0.56f, 0.38f, 0.040f, 0.030f, 0.045f, 2.7f),
                WispAnchor(0.05f, 0.64f, 0.35f, 0.035f, 0.025f, 0.036f, 4.1f),
                // Subtle bottom corner mist
                WispAnchor(0.76f, 0.92f, 0.44f, 0.050f, 0.020f, 0.048f, 5.0f),
                WispAnchor(0.24f, 0.94f, 0.40f, 0.045f, 0.018f, 0.032f, 3.3f)
            )

            anchors.forEach { a ->
                val cx = w * (a.baseX + sin(phase + a.phaseOffset) * a.driftX)
                val cy = h * (a.baseY + cos(phase * 0.7f + a.phaseOffset) * a.driftY)
                val r = maxOf(w, h) * a.radiusX
                val peakAlpha = (a.maxAlpha * smokeDensity).coerceIn(0f, 0.06f)
                if (peakAlpha > 0.002f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                hazeBaseColor.copy(alpha = peakAlpha),
                                hazeBaseColor.copy(alpha = peakAlpha * 0.38f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                }
            }
        }

        // Subtle emerald/highlight ambient corner glow emerging as air clears
        val clearGlowAlpha = (0.04f + 0.045f * moteVisibility)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    emerald.copy(alpha = clearGlowAlpha),
                    Color.Transparent
                ),
                center = Offset(w * 0.92f, h * 0.08f),
                radius = maxOf(w, h) * 0.56f
            ),
            radius = maxOf(w, h) * 0.56f,
            center = Offset(w * 0.92f, h * 0.08f)
        )

        // Delicate floating motes appearing from Day 3 -> Day 7+ (staying mostly around margins)
        if (moteVisibility > 0.02f) {
            val moteCount = 10
            val moteColor = if (isDark) highlight else emerald
            for (m in 0 until moteCount) {
                val isLeft = m % 2 == 0
                val seedX = if (isLeft) {
                    0.05f + ((m * 17) % 18) / 100f
                } else {
                    0.77f + ((m * 19) % 18) / 100f
                }
                val seedY = ((m * 41) % 92) / 100f + 0.04f
                val x = w * seedX + sin(phase + m * 1.05f) * 10f
                val rawY = (seedY - (phase / (2f * PI.toFloat())) * 0.16f + 1f) % 1f
                val y = h * rawY
                // Soft top/bottom edge fade so motes never pop sharply at card edges
                val edgeFade = (minOf(rawY, 1f - rawY) / 0.18f).coerceIn(0f, 1f)
                val radius = 2.0f + (m % 3) * 1.4f
                val alpha = (0.11f + 0.10f * sin(phase * 2f + m).coerceAtLeast(0f)) *
                    moteVisibility * edgeFade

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
 * Artistic minimalist vector/Canvas lungs for the Health tab:
 * Gently expands & contracts in a calm breathing loop.
 * Transitions smoothly from hazy smoky slate (Day 0) -> soft muted sage (Day 7) -> crisp forest emerald + radial glow (Day 30+).
 */
@Composable
fun AnimatedLungsCanvas(
    streakDays: Float,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val breath = if (reducedMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "lung_breath")
        val b by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lung_breath_val"
        )
        b
    }

    val slate = Color(0xFF6B7672)
    val sage = Color(0xFF5D8F7B)
    val emerald = QSTheme.colors.emerald
    val lungColor = when {
        streakDays < 7f -> lerp(slate, sage, (streakDays / 7f).coerceIn(0f, 1f))
        streakDays < 30f -> lerp(sage, emerald, ((streakDays - 7f) / 23f).coerceIn(0f, 1f))
        else -> emerald
    }
    val glowStrength = ((streakDays - 3f) / 27f).coerceIn(0.08f, 0.30f)

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val scaleBase = size.minDimension / 200f
        val breatheScale = 1f + 0.048f * breath

        // Soft radial recovery glow expanding on inhale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    lungColor.copy(alpha = glowStrength * (0.75f + 0.35f * breath)),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * (0.44f + 0.07f * breath)
            ),
            radius = size.minDimension * (0.44f + 0.07f * breath),
            center = Offset(cx, cy)
        )

        scale(scaleX = breatheScale, scaleY = breatheScale, pivot = Offset(cx, cy + 8f * scaleBase)) {
            val s = scaleBase
            val stroke = Stroke(width = 5.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val fillAlpha = 0.14f + 0.08f * breath + (streakDays / 30f).coerceIn(0f, 1f) * 0.08f

            // Trachea & bronchi
            drawLine(lungColor, Offset(cx, cy - 68f * s), Offset(cx, cy - 12f * s), strokeWidth = 6f * s, cap = StrokeCap.Round)
            drawLine(lungColor, Offset(cx, cy - 14f * s), Offset(cx - 26f * s, cy + 8f * s), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
            drawLine(lungColor, Offset(cx, cy - 14f * s), Offset(cx + 26f * s, cy + 8f * s), strokeWidth = 4.5f * s, cap = StrokeCap.Round)

            // Delicate trachea rings
            for (r in 0..2) {
                val ry = cy - (56f - r * 12f) * s
                drawLine(
                    color = lungColor.copy(alpha = 0.45f),
                    start = Offset(cx - 7f * s, ry),
                    end = Offset(cx + 7f * s, ry),
                    strokeWidth = 2f * s,
                    cap = StrokeCap.Round
                )
            }

            // Left lobe
            val leftPath = Path().apply {
                moveTo(cx - 12f * s, cy - 12f * s)
                cubicTo(cx - 56f * s, cy - 38f * s, cx - 86f * s, cy + 16f * s, cx - 64f * s, cy + 56f * s)
                cubicTo(cx - 52f * s, cy + 74f * s, cx - 16f * s, cy + 70f * s, cx - 10f * s, cy + 44f * s)
                cubicTo(cx - 8f * s, cy + 20f * s, cx - 10f * s, cy + 2f * s, cx - 12f * s, cy - 12f * s)
                close()
            }
            // Right lobe
            val rightPath = Path().apply {
                moveTo(cx + 12f * s, cy - 12f * s)
                cubicTo(cx + 56f * s, cy - 38f * s, cx + 86f * s, cy + 16f * s, cx + 64f * s, cy + 56f * s)
                cubicTo(cx + 52f * s, cy + 74f * s, cx + 16f * s, cy + 70f * s, cx + 10f * s, cy + 44f * s)
                cubicTo(cx + 8f * s, cy + 20f * s, cx + 10f * s, cy + 2f * s, cx + 12f * s, cy - 12f * s)
                close()
            }

            drawPath(leftPath, color = lungColor.copy(alpha = fillAlpha))
            drawPath(rightPath, color = lungColor.copy(alpha = fillAlpha))
            drawPath(leftPath, color = lungColor, style = stroke)
            drawPath(rightPath, color = lungColor, style = stroke)

            // Fine bronchial twigs inside each lobe
            val twigColor = lungColor.copy(alpha = 0.42f)
            drawLine(twigColor, Offset(cx - 26f * s, cy + 8f * s), Offset(cx - 46f * s, cy + 32f * s), strokeWidth = 2.6f * s, cap = StrokeCap.Round)
            drawLine(twigColor, Offset(cx - 26f * s, cy + 8f * s), Offset(cx - 28f * s, cy + 42f * s), strokeWidth = 2.4f * s, cap = StrokeCap.Round)
            drawLine(twigColor, Offset(cx + 26f * s, cy + 8f * s), Offset(cx + 46f * s, cy + 32f * s), strokeWidth = 2.6f * s, cap = StrokeCap.Round)
            drawLine(twigColor, Offset(cx + 26f * s, cy + 8f * s), Offset(cx + 28f * s, cy + 42f * s), strokeWidth = 2.4f * s, cap = StrokeCap.Round)
        }
    }
}

/**
 * Refined diagonal metallic light-sweep shimmer across unlocked achievement badges.
 */
fun Modifier.badgeShimmer(enabled: Boolean): Modifier = composed {
    if (!enabled) return@composed this
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) return@composed this

    val transition = rememberInfiniteTransition(label = "badge_shimmer")
    val offset by transition.animateFloat(
        initialValue = -1.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, delayMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val startX = w * offset
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                start = Offset(startX - w * 0.35f, 0f),
                end = Offset(startX + w * 0.35f, h)
            )
        )
    }
}

/**
 * Brief, tasteful 2-second slip animation: burning-ember glow pulse + rising smoke curls.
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

        drawCircle(
            color = border,
            radius = maxR,
            center = center,
            style = Stroke(width = 1.5f)
        )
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
        drawCircle(
            color = emerald.copy(alpha = 0.18f + 0.10f * expansion),
            radius = r * 0.88f,
            center = center
        )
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
