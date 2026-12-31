package com.flick.flickwave.feature.library

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
import com.flick.flickwave.core.designsystem.components.GlassCard
import com.flick.flickwave.core.designsystem.components.springPress
import com.flick.flickwave.core.designsystem.glass.Haptic
import com.flick.flickwave.core.designsystem.glass.rememberHaptics
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.LocalIsDarkTheme
import com.flick.flickwave.core.model.AppThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    state: LibraryUiState,
    cachedLyricsCount: Int,
    bottomPadding: PaddingValues,
    onToggleSmartFilter: (Boolean) -> Unit,
    onSelectMinDuration: (Int) -> Unit,
    onUnhideFolder: (String) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onToggleGapless: (Boolean) -> Unit,
    onToggleStopOnSwipeAway: (Boolean) -> Unit,
    onClearCachedLyrics: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    val isDark = LocalIsDarkTheme.current
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    var hiddenExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 14.dp,
            bottom = bottomPadding.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Clean Large Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                    ),
                    color = onSurface,
                )
                Text(
                    text = "Customize your FlickWave experience",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = onSurfaceVariant,
                )
            }
        }

        // Section 1 — Appearance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsGroupHeader("APPEARANCE")
                GlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 3-way Theme Selector (System / Light / Dark)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "Theme",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = onSurface,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(surfaceVariant)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                listOf(
                                    Triple(AppThemeMode.SYSTEM, "System", Icons.Rounded.BrightnessAuto),
                                    Triple(AppThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                                    Triple(AppThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
                                ).forEach { (mode, label, icon) ->
                                    ThemeModeChip(
                                        label = label,
                                        icon = icon,
                                        selected = state.themeMode == mode,
                                        onClick = {
                                            haptics.play(Haptic.Select)
                                            onSelectThemeMode(mode)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )

                        // Refined Glass Blur Slider with live % pill
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Glass Blur Intensity",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = onSurface,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(FlickColors.CrimsonBright.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        text = if (state.blurIntensity <= 0.05f) "Off" else "${(state.blurIntensity * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = FlickColors.CrimsonBright,
                                    )
                                }
                            }
                            Slider(
                                value = state.blurIntensity,
                                onValueChange = onBlurIntensityChange,
                                valueRange = 0f..1f,
                                thumb = {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) Color.White else FlickColors.CrimsonBright),
                                    )
                                },
                                track = { sliderState ->
                                    SliderDefaults.Track(
                                        sliderState = sliderState,
                                        modifier = Modifier.height(3.dp),
                                        colors = SliderDefaults.colors(
                                            activeTrackColor = FlickColors.CrimsonBright,
                                            inactiveTrackColor = onSurface.copy(alpha = 0.14f),
                                        ),
                                        thumbTrackGapSize = 0.dp,
                                        drawStopIndicator = null,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }

        // Section 2 — Music Library
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsGroupHeader("MUSIC LIBRARY")
                GlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            title = "Smart Audio Filter",
                            subtitle = "Hide recordings, voice notes & clips under 100 KB.",
                            checked = state.filterCallRecordings,
                            onCheckedChange = {
                                haptics.play(Haptic.Tick)
                                onToggleSmartFilter(it)
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Minimum Track Duration",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = onSurface,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(surfaceVariant)
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                listOf(0 to "Off", 15 to "15s", 30 to "30s", 60 to "60s").forEach { (sec, label) ->
                                    val selected = state.minTrackDurationSec == sec
                                    val bg by animateColorAsState(
                                        targetValue = if (selected) FlickColors.CrimsonBright else Color.Transparent,
                                        label = "minDurBg",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bg)
                                            .clickable {
                                                haptics.play(Haptic.Tick)
                                                onSelectMinDuration(sec)
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            color = if (selected) Color.White else onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )

                        // Expandable Hidden Folders row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = state.excludedFolders.isNotEmpty()) {
                                    hiddenExpanded = !hiddenExpanded
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOff,
                                    contentDescription = null,
                                    tint = if (state.excludedFolders.isEmpty()) onSurfaceVariant else FlickColors.CrimsonBright,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = "Hidden Folders",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = onSurface,
                                    )
                                    Text(
                                        text = if (state.excludedFolders.isEmpty()) {
                                            "No folders manually hidden"
                                        } else {
                                            "${state.excludedFolders.size} hidden — tap to manage"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                        color = onSurfaceVariant,
                                    )
                                }
                            }
                            if (state.excludedFolders.isNotEmpty()) {
                                Icon(
                                    imageVector = if (hiddenExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = onSurfaceVariant,
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = hiddenExpanded && state.excludedFolders.isNotEmpty(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val sorted = state.excludedFolders.sorted()
                                sorted.forEachIndexed { idx, path ->
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 48.dp, end = 16.dp),
                                        thickness = 0.5.dp,
                                        color = dividerColor,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.play(Haptic.Tick)
                                                onUnhideFolder(path)
                                            }
                                            .padding(start = 48.dp, end = 16.dp, top = 11.dp, bottom = 11.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = path,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                            color = onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = "Unhide folder",
                                            tint = FlickColors.CrimsonBright,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3 — Playback & Storage
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingsGroupHeader("PLAYBACK & STORAGE")
                GlassCard(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            title = "Gapless Playback",
                            subtitle = "Seamless transitions between album tracks.",
                            checked = state.gaplessPlayback,
                            onCheckedChange = {
                                haptics.play(Haptic.Tick)
                                onToggleGapless(it)
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )

                        SettingsSwitchRow(
                            title = "Stop Playback on Swipe Away",
                            subtitle = "Closes playback and notification on Recents swipe.",
                            checked = state.stopOnSwipeAway,
                            onCheckedChange = {
                                haptics.play(Haptic.Tick)
                                onToggleStopOnSwipeAway(it)
                            },
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = dividerColor,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = cachedLyricsCount > 0) {
                                    haptics.play(Haptic.Tick)
                                    onClearCachedLyrics()
                                    Toast.makeText(context, "Cleared cached lyrics", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Clear Cached Lyrics",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = onSurface,
                                )
                                Text(
                                    text = if (cachedLyricsCount == 0) {
                                        "No cached lyrics stored locally"
                                    } else {
                                        "$cachedLyricsCount track${if (cachedLyricsCount == 1) "" else "s"} cached offline"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                    color = onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear cached lyrics",
                                tint = if (cachedLyricsCount > 0) FlickColors.CrimsonBright else onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }
        }

        // Section 4 — Minimal Developer Card (no GPL / BitChord clutter inside Settings)
        item {
            GlassCard(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FlickWaveBrandMark(size = 48.dp)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "FlickWave v2.6.3",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = onSurface,
                        )
                        Text(
                            text = "By Vansh Patel (@Vansh-Patel31)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = FlickColors.CrimsonBright,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "GitHub" to "https://github.com/Vansh-Patel31",
                            "Instagram" to "https://instagram.com/Vansh._.patel31",
                            "X" to "https://x.com/FlickForReal69",
                        ).forEach { (label, url) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .springPress(pressedScale = 0.94f)
                                    .clip(CircleShape)
                                    .background(surfaceVariant)
                                    .clickable {
                                        haptics.play(Haptic.Select)
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                            context.startActivity(intent)
                                        }.onFailure {
                                            Toast.makeText(context, "No browser found to open $label", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = onSurface,
                                )
                            }
                        }
                    }

                    Text(
                        text = "100% offline-first. Internet is used solely for optional keyless LRCLIB lyrics. Zero ads, zero tracking, zero accounts.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg by animateColorAsState(
        targetValue = if (selected) FlickColors.CrimsonBright else Color.Transparent,
        label = "themeChipBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "themeChipContent",
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = flickSwitchColors(),
        )
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun flickSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedTrackColor = FlickColors.CrimsonBright,
    checkedThumbColor = Color.White,
    uncheckedTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
    uncheckedThumbColor = if (LocalIsDarkTheme.current) Color.White.copy(alpha = 0.90f) else Color.White,
    uncheckedBorderColor = Color.Transparent,
)
