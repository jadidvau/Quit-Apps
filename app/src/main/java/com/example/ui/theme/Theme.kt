package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.ThemeMode

@Immutable
data class QuitSmokeColors(
    val border: Color,
    val surfaceMuted: Color,
    val mutedInk: Color,
    val emerald: Color,
    val emeraldTint: Color,
    val ember: Color,
    val emberTint: Color,
    val slate: Color,
    val isDark: Boolean
)

val LocalQuitSmokeColors = staticCompositionLocalOf {
    QuitSmokeColors(
        border = LightBorder,
        surfaceMuted = LightSurfaceMuted,
        mutedInk = LightMutedInk,
        emerald = SageEmerald,
        emeraldTint = SageEmeraldTintLight,
        ember = TerracottaEmber,
        emberTint = TerracottaTintLight,
        slate = NeutralSlate,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SageEmerald,
    onPrimary = Color.White,
    primaryContainer = SageEmeraldTintLight,
    onPrimaryContainer = SageEmerald,
    secondary = TerracottaEmber,
    onSecondary = Color.White,
    secondaryContainer = TerracottaTintLight,
    onSecondaryContainer = TerracottaEmber,
    tertiary = NeutralSlate,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceMuted,
    onSurfaceVariant = LightMutedInk,
    outline = LightBorder,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = SageEmeraldLight,
    onPrimary = Color(0xFF0E1D17),
    primaryContainer = SageEmeraldTintDark,
    onPrimaryContainer = SageEmeraldLight,
    secondary = TerracottaEmberLight,
    onSecondary = Color(0xFF231309),
    secondaryContainer = TerracottaTintDark,
    onSecondaryContainer = TerracottaEmberLight,
    tertiary = Color(0xFF94A3B8),
    onTertiary = Color(0xFF0F172A),
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

private val QuitSmokeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun QuitSmokeTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        QuitSmokeColors(
            border = DarkBorder,
            surfaceMuted = DarkSurfaceMuted,
            mutedInk = DarkMutedInk,
            emerald = SageEmeraldLight,
            emeraldTint = SageEmeraldTintDark,
            ember = TerracottaEmberLight,
            emberTint = TerracottaTintDark,
            slate = Color(0xFF94A3B8),
            isDark = true
        )
    } else {
        QuitSmokeColors(
            border = LightBorder,
            surfaceMuted = LightSurfaceMuted,
            mutedInk = LightMutedInk,
            emerald = SageEmerald,
            emeraldTint = SageEmeraldTintLight,
            ember = TerracottaEmber,
            emberTint = TerracottaTintLight,
            slate = NeutralSlate,
            isDark = false
        )
    }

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
