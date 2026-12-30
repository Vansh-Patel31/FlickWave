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
import com.flick.flickwave.core.designsystem.theme.FlickColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.rememberHazeState

@Composable
fun rememberFlickHazeState(): HazeState = rememberHazeState()

/**
 * Pure frosted / liquid glass modifier powered by Compose Haze on Android 12+,
 * with a clean translucent obsidian rim fallback on Android 8–11 or when blur is set to 0.
 */
fun Modifier.flickGlass(
    hazeState: HazeState?,
    shape: Shape,
    blurRadius: Dp = 20.dp,
    tintAlpha: Float = 0.62f,
    rimWidth: Dp = 0.75.dp,
    baseColor: Color = FlickColors.ElevatedSurface,
): Modifier {
    val canBlur = hazeState != null &&
        blurRadius > 0.dp &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseLayer = if (canBlur) {
        this
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = FlickColors.Obsidian,
                    blurRadius = blurRadius,
                    tint = HazeTint(baseColor.copy(alpha = tintAlpha)),
                    noiseFactor = 0.04f,
                ),
            )
    } else {
        this
            .clip(shape)
            .background(baseColor.copy(alpha = (tintAlpha + 0.24f).coerceAtMost(0.94f)), shape)
    }

    val specularRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.04f),
        ),
    )

    return baseLayer.border(width = rimWidth, brush = specularRim, shape = shape)
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(20.dp),
    blurRadius: Dp = 20.dp,
    tintAlpha: Float = 0.62f,
    rimWidth: Dp = 0.75.dp,
    baseColor: Color = FlickColors.ElevatedSurface,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.flickGlass(
            hazeState = hazeState,
            shape = shape,
            blurRadius = blurRadius,
            tintAlpha = tintAlpha,
            rimWidth = rimWidth,
            baseColor = baseColor,
        ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    shape: Shape = RoundedCornerShape(20.dp),
    blurRadius: Dp = 16.dp,
    tintAlpha: Float = 0.56f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    GlassSurface(
        modifier = modifier.then(clickModifier),
        hazeState = hazeState,
        shape = shape,
        blurRadius = blurRadius,
        tintAlpha = tintAlpha,
        rimWidth = 0.6.dp,
        baseColor = FlickColors.CardSurface,
        content = content,
    )
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    blurRadius: Dp = 22.dp,
    tintAlpha: Float = 0.60f,
    baseColor: Color = FlickColors.ElevatedSurface,
    onClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = CircleShape
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    GlassSurface(
        modifier = modifier.then(clickModifier),
        hazeState = hazeState,
        shape = shape,
        blurRadius = blurRadius,
        tintAlpha = tintAlpha,
        rimWidth = 0.75.dp,
        baseColor = baseColor,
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
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color = FlickColors.TextPrimary,
    baseColor: Color = FlickColors.CardSurface,
    hazeState: HazeState? = null,
) {
    GlassPill(
        modifier = modifier.size(size),
        hazeState = hazeState,
        baseColor = baseColor,
        tintAlpha = 0.55f,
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

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF202026), FlickColors.CardSurface),
                ),
            )
            .border(0.5.dp, FlickColors.HairlineBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = FlickColors.TextTertiary,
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
            .background(FlickColors.CrimsonSoft, RoundedCornerShape(5.dp))
            .border(0.5.dp, FlickColors.Crimson.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}
