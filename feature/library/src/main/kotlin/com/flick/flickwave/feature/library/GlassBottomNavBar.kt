package com.flick.flickwave.feature.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.theme.FlickColors
import dev.chrisbanes.haze.HazeState

/**
 * Floating 4-tab Pure Liquid Glass Bottom Navigation Bar.
 * Original FlickWave layout: Home, Library, Search, Settings.
 */
@Composable
fun GlassBottomNavBar(
    selectedTab: RootTab,
    hazeState: HazeState,
    blurRadius: Dp,
    onSelectTab: (RootTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassPill(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        hazeState = hazeState,
        blurRadius = blurRadius,
        tintAlpha = 0.68f,
        baseColor = FlickColors.ElevatedSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(
                label = "Home",
                icon = Icons.Rounded.Home,
                selected = selectedTab == RootTab.HOME,
                onClick = { onSelectTab(RootTab.HOME) },
                modifier = Modifier.weight(1f),
            )
            NavItem(
                label = "Library",
                icon = Icons.Rounded.LibraryMusic,
                selected = selectedTab == RootTab.LIBRARY,
                onClick = { onSelectTab(RootTab.LIBRARY) },
                modifier = Modifier.weight(1f),
            )
            NavItem(
                label = "Search",
                icon = Icons.Rounded.Search,
                selected = selectedTab == RootTab.SEARCH,
                onClick = { onSelectTab(RootTab.SEARCH) },
                modifier = Modifier.weight(1f),
            )
            NavItem(
                label = "Settings",
                icon = Icons.Rounded.Settings,
                selected = selectedTab == RootTab.SETTINGS,
                onClick = { onSelectTab(RootTab.SETTINGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) FlickColors.CrimsonSoft else Color.Transparent,
        label = "navBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) FlickColors.CrimsonBright else FlickColors.TextSecondary,
        label = "navTint",
    )

    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}
