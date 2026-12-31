package com.flick.flickwave.core.designsystem.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.flick.flickwave.core.designsystem.glass.lightweightLiquidGlass
import com.flick.flickwave.core.designsystem.glass.liquidGlass
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun rememberFlickHazeState(): HazeState = rememberHazeState()

/**
 * Clean translucent glass modifier adapted for both Light & Dark modes.
 */
fun Modifier.flickGlass(
    hazeState: HazeState?,
    shape: Shape,
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.42f,
    baseColor: Color = Color(0xFF121214),
    elevation: Dp = 0.dp,
): Modifier {
    val canBlur = hazeState != null &&
        blurRadius > 0.dp &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val withShadow = if (elevation > 0.dp) {
        this.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.25f),
            spotColor = Color.Black.copy(alpha = 0.35f),
        )
    } else {
        this
    }

    return if (canBlur) {
        withShadow
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = baseColor.copy(alpha = 0.20f),
                    blurRadius = blurRadius,
                    tint = HazeTint(baseColor.copy(alpha = tintAlpha)),
                    noiseFactor = 0.02f,
                ),
            )
    } else {
        withShadow
            .clip(shape)
            .background(baseColor.copy(alpha = (tintAlpha + 0.32f).coerceAtMost(0.94f)), shape)
    }
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(16.dp),
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.42f,
    baseColor: Color = MaterialTheme.colorScheme.surface,
    elevation: Dp = 0.dp,
    useLiquidGlass: Boolean = false,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassMod = if (useLiquidGlass && shape is CornerBasedShape) {
        Modifier.liquidGlass(shape = shape, surfaceTint = baseColor.copy(alpha = tintAlpha))
    } else {
        Modifier.flickGlass(
            hazeState = hazeState,
            shape = shape,
            blurRadius = blurRadius,
            tintAlpha = tintAlpha,
            baseColor = baseColor,
            elevation = elevation,
        )
    }

    Box(
        modifier = modifier.then(glassMod),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Clean grouped container:
 * - Dark Mode: matte #121214, zero boxy borders
 * - Light Mode: crisp #FFFFFF with delicate 0.5.dp #000000@6% hairline
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val borderMod = if (isDark) {
        Modifier
    } else {
        Modifier.border(0.5.dp, Color.Black.copy(alpha = 0.06f), shape)
    }
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .then(borderMod)
            .then(clickModifier),
        content = content,
    )
}

/**
 * Sleek translucent pill adapted for both Light & Dark themes.
 */
@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    blurRadius: Dp = 24.dp,
    tintAlpha: Float = 0.42f,
    baseColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    elevation: Dp = 0.dp,
    useLiquidGlass: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = CircleShape
    val surfaceMod = when {
        useLiquidGlass -> Modifier.liquidGlass(shape = shape)
        hazeState != null -> Modifier.flickGlass(
            hazeState = hazeState,
            shape = shape,
            blurRadius = blurRadius,
            tintAlpha = tintAlpha,
            baseColor = baseColor,
            elevation = elevation,
        )
        else -> Modifier.lightweightLiquidGlass(
            shape = shape,
            fallbackColor = baseColor.copy(alpha = (tintAlpha + 0.30f).coerceAtMost(0.95f)),
            surfaceTint = baseColor.copy(alpha = tintAlpha),
        )
    }
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = modifier
            .then(surfaceMod)
            .then(clickModifier),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    baseColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    tintAlpha: Float = 0.72f,
    hazeState: HazeState? = null,
) {
    GlassPill(
        modifier = modifier.size(size),
        hazeState = hazeState,
        baseColor = baseColor,
        tintAlpha = tintAlpha,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Borderless rounded album/track artwork thumbnail adapting placeholder tone for Light/Dark.
 */
@Composable
fun ArtworkThumb(
    artUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    placeholderIconSize: Dp = 22.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val gradientColors = if (isDark) {
        listOf(Color(0xFF1E1E22), Color(0xFF121215))
    } else {
        listOf(Color(0xFFEAEAEF), Color(0xFFE0E0E7))
    }
    val iconTint = if (isDark) FlickColors.TextTertiary else Color(0xFF8E8E98)

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(colors = gradientColors)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(placeholderIconSize),
        )
        if (artUri.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artUri)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun FormatBadge(
    formatLabel: String,
    modifier: Modifier = Modifier,
) {
    if (formatLabel.isBlank()) return
    Text(
        text = formatLabel,
        style = MaterialTheme.typography.labelSmall,
        color = FlickColors.CrimsonBright,
        modifier = modifier
            .background(FlickColors.CrimsonBright.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}
