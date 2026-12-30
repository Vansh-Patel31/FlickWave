package com.flick.flickwave.feature.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.theme.FlickColors
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlin.math.roundToInt

private val PILL_INSET = 4.dp
private val GLASS_SPRING = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)
private const val LIQUID_STRETCH = 0.16f
private const val LIQUID_SQUASH = 0.50f

/**
 * True BitChord-inspired Floating Liquid Glass 4-Tab Bottom Navigation Bar.
 * - Continuous spring-animated sliding glass capsule that stretches/squashes like liquid
 * - Supports both tap AND direct horizontal drag-scrubbing across tabs
 * - Translucent Haze frosted glass with specular hairline rim & soft drop shadow
 */
@Composable
fun GlassBottomNavBar(
    selectedTab: RootTab,
    hazeState: HazeState,
    blurRadius: Dp,
    onSelectTab: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = remember {
        listOf(
            RootTab.HOME to Icons.Rounded.Home,
            RootTab.LIBRARY to Icons.Rounded.LibraryMusic,
            RootTab.SEARCH to Icons.Rounded.Search,
            RootTab.SETTINGS to Icons.Rounded.Settings,
        )
    }
    val selectedIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val density = LocalDensity.current

    var barSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var lastHapticIndex by remember { mutableIntStateOf(selectedIndex) }

    val innerPadPx = with(density) { PILL_INSET.toPx() }
    val innerWidthPx = (barSize.width - innerPadPx * 2f).coerceAtLeast(0f)
    val tabWidthPx = if (tabs.isNotEmpty()) innerWidthPx / tabs.size else 0f
    val tabWidthDp = with(density) { tabWidthPx.toDp() }
    val pillHeightDp = with(density) { (barSize.height - innerPadPx * 2f).coerceAtLeast(0f).toDp() }

    val restTargetPx = selectedIndex * tabWidthPx
    val activeTargetPx = if (isDragging) {
        dragOffsetPx.coerceIn(0f, ((tabs.size - 1) * tabWidthPx).coerceAtLeast(0f))
    } else {
        restTargetPx
    }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = activeTargetPx,
        animationSpec = GLASS_SPRING,
        label = "slidingGlassPillOffset",
    )

    // Liquid stretch/squash driven purely by distance remaining ("lag")
    val lag = if (tabWidthPx > 0f) {
        (abs(activeTargetPx - animatedOffsetPx) / tabWidthPx).coerceIn(0f, 1f)
    } else {
        0f
    }
    val pillScaleX = 1f + LIQUID_STRETCH * lag
    val pillScaleY = 1f - LIQUID_STRETCH * LIQUID_SQUASH * lag

    GlassPill(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        hazeState = hazeState,
        blurRadius = blurRadius.coerceAtLeast(24.dp),
        tintAlpha = 0.42f,
        baseColor = Color(0xFF141418),
        elevation = 14.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { barSize = it }
                .pointerInput(tabWidthPx, selectedIndex) {
                    if (tabWidthPx <= 0f) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            isDragging = true
                            dragOffsetPx = (startOffset.x - innerPadPx - tabWidthPx * 0.5f)
                                .coerceIn(0f, (tabs.size - 1) * tabWidthPx)
                            val hovered = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                            lastHapticIndex = hovered
                        },
                        onDragEnd = {
                            val targetIdx = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                            isDragging = false
                            onSelectTab(tabs[targetIdx].first)
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffsetPx = (dragOffsetPx + dragAmount)
                                .coerceIn(0f, (tabs.size - 1) * tabWidthPx)
                            val hovered = (dragOffsetPx / tabWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                            if (hovered != lastHapticIndex) {
                                lastHapticIndex = hovered
                                onSelectTab(tabs[hovered].first)
                            }
                        },
                    )
                }
                .padding(PILL_INSET),
        ) {
            // Sliding Liquid Glass Selection Capsule
            if (barSize.width > 0 && tabWidthDp > 0.dp && pillHeightDp > 0.dp) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = animatedOffsetPx
                            scaleX = pillScaleX
                            scaleY = pillScaleY
                        }
                        .width(tabWidthDp)
                        .height(pillHeightDp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.10f),
                                ),
                            ),
                        )
                        .border(
                            width = 0.5.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.06f),
                                ),
                            ),
                            shape = CircleShape,
                        ),
                )
            }

            // Tab Icons & Labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, (tab, icon) ->
                    val selected = index == selectedIndex
                    NavTabItem(
                        label = tab.label,
                        icon = icon,
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) FlickColors.CrimsonBright else FlickColors.TextPrimary.copy(alpha = 0.72f),
        label = "navTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.06f else 1.0f,
        animationSpec = GLASS_SPRING,
        label = "navIconScale",
    )

    Column(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 0.35.sp,
            ),
            color = if (selected) FlickColors.TextPrimary else FlickColors.TextSecondary,
        )
    }
}
