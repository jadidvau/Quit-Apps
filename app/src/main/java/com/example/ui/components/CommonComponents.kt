package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.QSTheme
import com.example.ui.theme.tabular
import java.text.DecimalFormat
import java.text.NumberFormat
import java.util.Locale

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

fun Modifier.pressScale(
    enabled: Boolean = true,
    targetScale: Float = 0.97f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) targetScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            role = Role.Button,
            onClick = onClick
        )
}

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = QSTheme.colors.border,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .pressScale(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = QSTheme.colors.border
    )
}

@Composable
fun SpringProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = QSTheme.colors.surfaceMuted,
    fillColor: Color = QSTheme.colors.emerald,
    height: Dp = 6.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessLow
        ),
        label = "spring_progress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction = animatedProgress)
                .clip(RoundedCornerShape(99.dp))
                .background(fillColor)
        )
    }
}

@Composable
fun AnimatedBdtCounter(
    valueText: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    if (reducedMotion) {
        Text(
            text = valueText,
            style = style.tabular(),
            color = color,
            modifier = modifier,
            maxLines = 1
        )
    } else {
        AnimatedContent(
            targetState = valueText,
            modifier = modifier,
            transitionSpec = {
                (slideInVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) { height -> height / 3 } + fadeIn()) togetherWith
                    (slideOutVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    ) { height -> -height / 3 } + fadeOut())
            },
            label = "bdt_ticker"
        ) { text ->
            Text(
                text = text,
                style = style.tabular(),
                color = color,
                maxLines = 1
            )
        }
    }
}

fun formatBdt(amount: Double, decimals: Int = 0): String {
    val absAmount = kotlin.math.abs(amount)
    val sign = if (amount < -0.005) "-" else ""
    return if (decimals > 0) {
        val formatter = DecimalFormat("#,##0." + "0".repeat(decimals))
        "$sign৳${formatter.format(absAmount)}"
    } else {
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        "$sign৳${nf.format(kotlin.math.round(absAmount).toLong())}"
    }
}

fun formatCompactDuration(
    totalSeconds: Long,
    dLabel: String,
    hLabel: String,
    mLabel: String,
    sLabel: String? = null
): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val days = safe / 86400L
    val hours = (safe % 86400L) / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return buildString {
        if (days > 0) append("${days}$dLabel ")
        if (days > 0 || hours > 0) append("${hours}$hLabel ")
        append("${mins}$mLabel")
        if (sLabel != null && days == 0L) append(" ${secs}$sLabel")
    }.trim()
}
