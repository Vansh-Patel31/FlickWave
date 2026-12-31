package com.flick.flickwave.feature.library

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.flickGlass
import com.flick.flickwave.core.designsystem.floatingtabbar.FloatingTabBar
import com.flick.flickwave.core.designsystem.floatingtabbar.FloatingTabBarDefaults
import com.flick.flickwave.core.designsystem.floatingtabbar.FloatingTabBarInlineBehavior
import com.flick.flickwave.core.designsystem.floatingtabbar.rememberFloatingTabBarScrollConnection
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.LocalLiquidGlassEnabled
import com.flick.flickwave.core.designsystem.glass.NAV_BAR_GUTTER
import com.flick.flickwave.core.designsystem.glass.NAV_BAR_LIFT
import com.flick.flickwave.core.designsystem.glass.PILL_INSET
import com.flick.flickwave.core.designsystem.glass.TAB_ICON_LABEL_GAP
import com.flick.flickwave.core.designsystem.glass.TAB_VERTICAL_PADDING
import com.flick.flickwave.core.designsystem.glass.floatingBarInsets
import com.flick.flickwave.core.designsystem.glass.glassContentColor
import com.flick.flickwave.core.designsystem.glass.glassIndicatorColor
import com.flick.flickwave.core.designsystem.glass.isGlassSupported
import com.flick.flickwave.core.designsystem.glass.liquidGlass
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
import com.flick.flickwave.core.designsystem.theme.FlickColors
import dev.chrisbanes.haze.HazeState

/**
 * Verbatim BitChord optical Liquid Glass 5-tab floating navigation bar (GPL-3.0),
 * powered by the vendored Kyant0/backdrop AGSL refraction & lens engine and
 * FloatingTabBar + GlassSelectionPill spring physics.
 *
 * Order: Home | Library | Playlists (center) | Search | Settings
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
            RootTab.PLAYLISTS to Icons.AutoMirrored.Rounded.QueueMusic,
            RootTab.SEARCH to Icons.Rounded.Search,
            RootTab.SETTINGS to Icons.Rounded.Settings,
        )
    }
    val selectedIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val pillShape = remember { RoundedCornerShape(percent = 50) }
    val useOpticalGlass = LocalLiquidGlassEnabled.current && isGlassSupported()
    val baseContentColor = glassContentColor()
    val selectedColor = FlickColors.CrimsonBright
    val unselectedColor = baseContentColor.copy(alpha = 0.64f)
    val haptics = rememberHaptics()
    val currentOnSelectTab = rememberUpdatedState(onSelectTab)
    val scrollConnection = rememberFloatingTabBarScrollConnection(
        initialIsInline = false,
        inlineBehavior = FloatingTabBarInlineBehavior.Never,
    )

    val fallbackSurface = MaterialTheme.colorScheme.surface
    val glassSurface: @Composable () -> Modifier = {
        if (useOpticalGlass) {
            Modifier.liquidGlass(shape = pillShape)
        } else {
            Modifier.flickGlass(
                hazeState = hazeState,
                shape = pillShape,
                blurRadius = blurRadius,
                tintAlpha = 0.56f,
                baseColor = fallbackSurface,
            )
        }
    }

    FloatingTabBar(
        selectedTabKey = selectedIndex,
        scrollConnection = scrollConnection,
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(horizontal = NAV_BAR_GUTTER)
            .padding(bottom = NAV_BAR_LIFT)
            .fillMaxWidth(),
        tabBarContentModifier = glassSurface,
        colors = FloatingTabBarDefaults.colors(
            backgroundColor = Color.Transparent,
            accessoryBackgroundColor = Color.Transparent,
            indicatorColor = glassIndicatorColor(),
        ),
        elevations = FloatingTabBarDefaults.elevations(
            inlineElevation = 0.dp,
            expandedElevation = 0.dp,
        ),
        sizes = FloatingTabBarDefaults.sizes(
            tabBarContentPadding = PaddingValues(PILL_INSET),
            tabExpandedContentPadding = PaddingValues(vertical = TAB_VERTICAL_PADDING),
            inlineComponentSpacing = 14.dp,
            inlineBarPadding = PaddingValues(
                start = 28.dp - NAV_BAR_GUTTER,
                end = 28.dp - NAV_BAR_GUTTER,
                bottom = 7.dp,
            ),
        ),
        contentKey = remember(selectedIndex, tabs, baseContentColor, useOpticalGlass) {
            listOf(selectedIndex, tabs, baseContentColor, useOpticalGlass)
        },
        mergeStandaloneWhenExpanded = true,
    ) {
        tabs.forEachIndexed { index, (tab, iconVector) ->
            val isSelected = index == selectedIndex
            val tint = if (isSelected) selectedColor else unselectedColor
            val onClick = {
                if (!isSelected) {
                    haptics.play(Haptic.Select)
                }
                currentOnSelectTab.value(tab)
            }
            val icon = @Composable {
                Icon(
                    imageVector = iconVector,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
            val title = @Composable {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        letterSpacing = 0.1.sp,
                    ),
                    color = tint,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(top = TAB_ICON_LABEL_GAP),
                )
            }
            if (index == tabs.lastIndex) {
                standaloneTab(key = index, icon = icon, onClick = onClick, title = title)
            } else {
                tab(key = index, icon = icon, title = title, onClick = onClick)
            }
        }
    }
}
