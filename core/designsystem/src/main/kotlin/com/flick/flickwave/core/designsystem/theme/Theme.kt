package com.flick.flickwave.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.flick.flickwave.core.model.AppThemeMode

/** Whether the active FlickWave theme is dark. */
val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val FlickDarkColorScheme = darkColorScheme(
    primary = FlickColors.Crimson,
    onPrimary = Color.White,
    primaryContainer = FlickColors.CrimsonSoft,
    onPrimaryContainer = FlickColors.TextPrimary,
    secondary = FlickColors.TextPrimary,
    onSecondary = FlickColors.Obsidian,
    secondaryContainer = FlickColors.CardSurface,
    onSecondaryContainer = FlickColors.TextPrimary,
    tertiary = FlickColors.CrimsonBright,
    onTertiary = Color.White,
    background = FlickColors.Obsidian,
    onBackground = FlickColors.TextPrimary,
    surface = FlickColors.ElevatedSurface,
    onSurface = FlickColors.TextPrimary,
    surfaceVariant = FlickColors.CardSurface,
    onSurfaceVariant = FlickColors.TextSecondary,
    outline = Color(0x14FFFFFF),
    outlineVariant = Color(0x0FFFFFFF),
)

private val FlickLightColorScheme = lightColorScheme(
    primary = FlickColors.Crimson,
    onPrimary = Color.White,
    primaryContainer = Color(0x1AFA243C),
    onPrimaryContainer = Color(0xFF0D0D10),
    secondary = Color(0xFF0D0D10),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECECF0),
    onSecondaryContainer = Color(0xFF0D0D10),
    tertiary = FlickColors.CrimsonBright,
    onTertiary = Color.White,
    background = Color(0xFFF8F8FA),
    onBackground = Color(0xFF0D0D10),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0D0D10),
    surfaceVariant = Color(0xFFF0F0F4),
    onSurfaceVariant = Color(0xFF63636A),
    outline = Color(0x14000000),
    outlineVariant = Color(0x0F000000),
)

val FlickShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * Shared rim width for frosted glass borders and light-mode card hairlines.
 */
val GLASS_EDGE_WIDTH = 0.5.dp

@Composable
fun FlickWaveTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = if (isDark) FlickDarkColorScheme else FlickLightColorScheme,
            typography = FlickTypography,
            shapes = FlickShapes,
            content = content,
        )
    }
}
