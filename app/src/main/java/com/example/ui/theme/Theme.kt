package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePalette

@Immutable
data class QuitSmokeColors(
    val border: Color,
    val surfaceMuted: Color,
    val mutedInk: Color,
    val emerald: Color,
    val emeraldTint: Color,
    val ember: Color,
    val emberTint: Color,
    val highlight: Color,
    val slate: Color,
    val isDark: Boolean,
    val palette: ThemePalette
)

@Immutable
data class RawPaletteSpec(
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val border: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val accentTint: Color,
    val onAccent: Color,
    val loss: Color,
    val lossTint: Color,
    val highlight: Color,
    val isDark: Boolean
)

fun paletteSpec(palette: ThemePalette, isDark: Boolean): RawPaletteSpec {
    return when (palette) {
        ThemePalette.WARM_LINEN -> if (isDark) {
            RawPaletteSpec(
                bg = LinenDarkBg,
                surface = LinenDarkSurface,
                surfaceMuted = LinenDarkSurfaceMuted,
                border = LinenDarkBorder,
                ink = LinenDarkInk,
                mutedInk = LinenDarkMutedInk,
                accent = LinenDarkAccent,
                accentTint = LinenDarkAccentTint,
                onAccent = Color(0xFF0E1D17),
                loss = LinenDarkLoss,
                lossTint = LinenDarkLossTint,
                highlight = LinenDarkAccent,
                isDark = true
            )
        } else {
            RawPaletteSpec(
                bg = LinenLightBg,
                surface = LinenLightSurface,
                surfaceMuted = LinenLightSurfaceMuted,
                border = LinenLightBorder,
                ink = LinenLightInk,
                mutedInk = LinenLightMutedInk,
                accent = LinenLightAccent,
                accentTint = LinenLightAccentTint,
                onAccent = Color.White,
                loss = LinenLightLoss,
                lossTint = LinenLightLossTint,
                highlight = LinenLightAccent,
                isDark = false
            )
        }

        ThemePalette.OBSIDIAN_MINT -> if (isDark) {
            RawPaletteSpec(
                bg = ObsidianDarkBg,
                surface = ObsidianDarkSurface,
                surfaceMuted = ObsidianDarkSurfaceMuted,
                border = ObsidianDarkBorder,
                ink = ObsidianDarkInk,
                mutedInk = ObsidianDarkMutedInk,
                accent = ObsidianDarkAccent,
                accentTint = ObsidianDarkAccentTint,
                onAccent = Color(0xFF091712),
                loss = ObsidianDarkLoss,
                lossTint = ObsidianDarkLossTint,
                highlight = ObsidianDarkHighlight,
                isDark = true
            )
        } else {
            RawPaletteSpec(
                bg = ObsidianLightBg,
                surface = ObsidianLightSurface,
                surfaceMuted = ObsidianLightSurfaceMuted,
                border = ObsidianLightBorder,
                ink = ObsidianLightInk,
                mutedInk = ObsidianLightMutedInk,
                accent = ObsidianLightAccent,
                accentTint = ObsidianLightAccentTint,
                onAccent = Color.White,
                loss = ObsidianLightLoss,
                lossTint = ObsidianLightLossTint,
                highlight = ObsidianLightHighlight,
                isDark = false
            )
        }

        ThemePalette.NORDIC_SLATE -> if (isDark) {
            RawPaletteSpec(
                bg = NordicDarkBg,
                surface = NordicDarkSurface,
                surfaceMuted = NordicDarkSurfaceMuted,
                border = NordicDarkBorder,
                ink = NordicDarkInk,
                mutedInk = NordicDarkMutedInk,
                accent = NordicDarkAccent,
                accentTint = NordicDarkAccentTint,
                onAccent = Color(0xFF09181B),
                loss = NordicDarkLoss,
                lossTint = NordicDarkLossTint,
                highlight = NordicDarkAccent,
                isDark = true
            )
        } else {
            RawPaletteSpec(
                bg = NordicLightBg,
                surface = NordicLightSurface,
                surfaceMuted = NordicLightSurfaceMuted,
                border = NordicLightBorder,
                ink = NordicLightInk,
                mutedInk = NordicLightMutedInk,
                accent = NordicLightAccent,
                accentTint = NordicLightAccentTint,
                onAccent = Color.White,
                loss = NordicLightLoss,
                lossTint = NordicLightLossTint,
                highlight = NordicLightAccent,
                isDark = false
            )
        }
    }
}

val LocalQuitSmokeColors = staticCompositionLocalOf {
    QuitSmokeColors(
        border = LinenLightBorder,
        surfaceMuted = LinenLightSurfaceMuted,
        mutedInk = LinenLightMutedInk,
        emerald = LinenLightAccent,
        emeraldTint = LinenLightAccentTint,
        ember = LinenLightLoss,
        emberTint = LinenLightLossTint,
        highlight = LinenLightAccent,
        slate = NeutralSlate,
        isDark = false,
        palette = ThemePalette.WARM_LINEN
    )
}

private val QuitSmokeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QuitSmokeTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    themePalette: ThemePalette = ThemePalette.WARM_LINEN,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val spec = paletteSpec(themePalette, darkTheme)
    val animSpec = tween<Color>(durationMillis = 320)

    val bg by animateColorAsState(spec.bg, animSpec, label = "theme_bg")
    val surface by animateColorAsState(spec.surface, animSpec, label = "theme_surface")
    val surfaceMuted by animateColorAsState(spec.surfaceMuted, animSpec, label = "theme_surface_muted")
    val border by animateColorAsState(spec.border, animSpec, label = "theme_border")
    val ink by animateColorAsState(spec.ink, animSpec, label = "theme_ink")
    val mutedInk by animateColorAsState(spec.mutedInk, animSpec, label = "theme_muted_ink")
    val accent by animateColorAsState(spec.accent, animSpec, label = "theme_accent")
    val accentTint by animateColorAsState(spec.accentTint, animSpec, label = "theme_accent_tint")
    val onAccent by animateColorAsState(spec.onAccent, animSpec, label = "theme_on_accent")
    val loss by animateColorAsState(spec.loss, animSpec, label = "theme_loss")
    val lossTint by animateColorAsState(spec.lossTint, animSpec, label = "theme_loss_tint")
    val highlight by animateColorAsState(spec.highlight, animSpec, label = "theme_highlight")

    val colorScheme: ColorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentTint,
            onPrimaryContainer = accent,
            secondary = loss,
            onSecondary = Color(0xFF231309),
            secondaryContainer = lossTint,
            onSecondaryContainer = loss,
            tertiary = highlight,
            onTertiary = Color(0xFF0F172A),
            background = bg,
            onBackground = ink,
            surface = surface,
            onSurface = ink,
            surfaceVariant = surfaceMuted,
            onSurfaceVariant = mutedInk,
            outline = border,
            outlineVariant = border
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accentTint,
            onPrimaryContainer = accent,
            secondary = loss,
            onSecondary = Color.White,
            secondaryContainer = lossTint,
            onSecondaryContainer = loss,
            tertiary = highlight,
            onTertiary = Color.White,
            background = bg,
            onBackground = ink,
            surface = surface,
            onSurface = ink,
            surfaceVariant = surfaceMuted,
            onSurfaceVariant = mutedInk,
            outline = border,
            outlineVariant = border
        )
    }

    val extendedColors = QuitSmokeColors(
        border = border,
        surfaceMuted = surfaceMuted,
        mutedInk = mutedInk,
        emerald = accent,
        emeraldTint = accentTint,
        ember = loss,
        emberTint = lossTint,
        highlight = highlight,
        slate = NeutralSlate,
        isDark = darkTheme,
        palette = themePalette
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalQuitSmokeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuitSmokeTypography,
            shapes = QuitSmokeShapes,
            content = content
        )
    }
}

object QSTheme {
    val colors: QuitSmokeColors
        @Composable get() = LocalQuitSmokeColors.current
}
