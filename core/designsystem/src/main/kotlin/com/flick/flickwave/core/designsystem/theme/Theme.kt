package com.flick.flickwave.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val FlickDarkColorScheme = darkColorScheme(
    primary = FlickColors.Crimson,
    onPrimary = FlickColors.TextPrimary,
    primaryContainer = FlickColors.CrimsonSoft,
    onPrimaryContainer = FlickColors.TextPrimary,
    secondary = FlickColors.TextPrimary,
    onSecondary = FlickColors.Obsidian,
    secondaryContainer = FlickColors.CardSurface,
    onSecondaryContainer = FlickColors.TextPrimary,
    tertiary = FlickColors.CrimsonBright,
    onTertiary = FlickColors.TextPrimary,
    background = FlickColors.Obsidian,
    onBackground = FlickColors.TextPrimary,
    surface = FlickColors.ElevatedSurface,
    onSurface = FlickColors.TextPrimary,
    surfaceVariant = FlickColors.CardSurface,
    onSurfaceVariant = FlickColors.TextSecondary,
    outline = FlickColors.HairlineBorder,
    outlineVariant = FlickColors.SubtleDivider,
)

val FlickShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * Shared rim width inspired by BitChord's frosted glass borders.
 */
val GLASS_EDGE_WIDTH = 0.5.dp

@Composable
fun FlickWaveTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = FlickDarkColorScheme,
        typography = FlickTypography,
        shapes = FlickShapes,
        content = content,
    )
}
