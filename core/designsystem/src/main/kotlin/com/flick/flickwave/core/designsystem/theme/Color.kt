package com.flick.flickwave.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * FlickWave True-Black Dark Palette — strictly NO purple, violet, or neon-magenta.
 */
object FlickColors {
    val Obsidian = Color(0xFF000000)
    val IconObsidian = Color(0xFF0B0B0D)
    val ElevatedSurface = Color(0xFF121214)
    val CardSurface = Color(0xFF161618)
    val CardSurfaceHover = Color(0xFF1F1F23)
    val HairlineBorder = Color(0x14FFFFFF)
    val SubtleDivider = Color(0x0FFFFFFF) // 6% white hairline divider

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF9A9AA2)
    val TextTertiary = Color(0xFF63636B)

    // Signature FlickWave Crimson Accent (zero purple/violet)
    val Crimson = Color(0xFFE50914)
    val CrimsonBright = Color(0xFFFA243C)
    val CrimsonDeep = Color(0xFFB30710)
    val CrimsonSoft = Color(0x22FA243C)

    // Neutral frosted overlays (used for glass chrome & API < 31 fallbacks)
    val GlassSurface = Color(0x66121214)
    val GlassRim = Color(0x1AFFFFFF)
    val Success = Color(0xFF34C759)
    val Warning = Color(0xFFFF9F0A)
}
