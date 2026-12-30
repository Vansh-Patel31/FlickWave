package com.flick.flickwave.feature.lyrics

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.core.data.lyrics.LrcParser
import com.flick.flickwave.core.designsystem.components.ArtworkThumb
import com.flick.flickwave.core.designsystem.components.GlassIconButton
import com.flick.flickwave.core.designsystem.components.GlassPill
import com.flick.flickwave.core.designsystem.components.GlassSurface
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.extractAmbientArtworkColor
import com.flick.flickwave.core.model.LyricsState
import com.flick.flickwave.core.model.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * FlickWave Original Pure Glass Karaoke Lyrics View.
 * - Active line crisp white, bold, gently scaled up with crimson edge accent
 * - Inactive lines softly dimmed and lightly blurred on Android 12+
 * - Smooth auto-scroll following playback position; pauses on manual scroll
 * - Tap any synced line to seek immediately
 */
@Composable
fun LyricsOverlayScreen(
    song: Song,
    positionMs: Long,
    lyricsState: LyricsState,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var targetAmbient by remember { mutableStateOf(Color(0xFF280D10)) }
    LaunchedEffect(song.albumArtUri) {
        targetAmbient = extractAmbientArtworkColor(context, song.albumArtUri)
    }
    val ambientColor by animateColorAsState(
        targetValue = targetAmbient,
        animationSpec = tween(650),
        label = "lyricsAmbient",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ambientColor, Color(0xFF100C0E), FlickColors.Obsidian),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Frosted Glass Header
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                hazeState = null,
                shape = RoundedCornerShape(20.dp),
                baseColor = Color(0xFF181416),
                tintAlpha = 0.68f,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtworkThumb(
                        artUri = song.albumArtUri,
                        contentDescription = song.album,
                        cornerRadius = 10.dp,
                        placeholderIconSize = 18.dp,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = FlickColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sourceLabel = if (lyricsState is LyricsState.Found) {
                            when (lyricsState.data.source) {
                                "local" -> "${song.artist} · Local .lrc"
                                "lrclib" -> "${song.artist} · LRCLIB (Cached Offline)"
                                else -> song.artist
                            }
                        } else {
                            song.artist
                        }
                        Text(
                            text = sourceLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlickColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Refresh lyrics",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onRetry,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    GlassIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close lyrics",
                        size = 38.dp,
                        iconSize = 18.dp,
                        onClick = onClose,
                    )
                }
            }

            // Content body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (lyricsState) {
                    LyricsState.Idle, LyricsState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = FlickColors.CrimsonBright)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Fetching synced lyrics…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = FlickColors.TextSecondary,
                                )
                            }
                        }
                    }

                    is LyricsState.Found -> {
                        val data = lyricsState.data
                        if (data.isSynced) {
                            SyncedLyricsList(
                                lines = data.syncedLines,
                                positionMs = positionMs,
                                onSeekTo = onSeekTo,
                            )
                        } else if (!data.plainLyrics.isNullOrBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 24.dp, vertical = 20.dp),
                            ) {
                                Text(
                                    text = "PLAIN LYRICS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlickColors.CrimsonBright,
                                    modifier = Modifier.padding(bottom = 12.dp),
                                )
                                Text(
                                    text = data.plainLyrics.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        lineHeight = 36.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = FlickColors.TextPrimary,
                                )
                                Spacer(modifier = Modifier.height(48.dp))
                            }
                        } else {
                            LyricsEmptyState(
                                icon = Icons.Rounded.Lyrics,
                                title = "No lyrics found",
                                subtitle = "Try refreshing, or drop a matching .lrc file next to this track.",
                                onRetry = onRetry,
                            )
                        }
                    }

                    LyricsState.NotFound -> {
                        LyricsEmptyState(
                            icon = Icons.Rounded.Lyrics,
                            title = "No lyrics found",
                            subtitle = "LRCLIB didn't return lyrics for this track. Local .lrc files beside audio also work offline.",
                            onRetry = onRetry,
                        )
                    }

                    is LyricsState.OfflineError -> {
                        LyricsEmptyState(
                            icon = Icons.Rounded.CloudOff,
                            title = "Lyrics unavailable",
                            subtitle = lyricsState.message,
                            onRetry = onRetry,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsList(
    lines: List<com.flick.flickwave.core.model.LyricLine>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val activeIndex = remember(lines, positionMs) { LrcParser.findActiveLineIndex(lines, positionMs) }

    var userBrowsing by remember { mutableStateOf(false) }

    // Pause auto-scroll temporarily when user drags the lyrics manually
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userBrowsing = true
        } else if (userBrowsing) {
            delay(3_200L)
            userBrowsing = false
        }
    }

    // Smooth auto-scroll to keep active lyric comfortably centered
    LaunchedEffect(activeIndex, userBrowsing) {
        if (activeIndex >= 0 && !userBrowsing) {
            listState.animateScrollToItem(
                index = activeIndex,
                scrollOffset = -220,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 140.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "${line.timestampMs}_$index" },
            ) { index, line ->
                val isActive = index == activeIndex
                val isPast = activeIndex >= 0 && index < activeIndex
                val scale by animateFloatAsState(
                    targetValue = if (isActive) 1.04f else 0.96f,
                    animationSpec = tween(280),
                    label = "lyricScale",
                )
                val targetAlpha = when {
                    isActive -> 1f
                    isPast -> 0.34f
                    else -> 0.46f
                }
                val blurAmount = if (!isActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 1.2.dp else 0.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(scale)
                        .alpha(targetAlpha)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            userBrowsing = false
                            onSeekTo(line.timestampMs)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .clip(CircleShape)
                                .background(FlickColors.CrimsonBright),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = if (isActive) 25.sp else 21.sp,
                            lineHeight = if (isActive) 33.sp else 28.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = FlickColors.TextPrimary,
                        modifier = if (blurAmount > 0.dp) Modifier.blur(blurAmount) else Modifier,
                    )
                }
            }
        }

        // Sync-back pill when user scrolled manually
        AnimatedVisibility(
            visible = userBrowsing && activeIndex >= 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
        ) {
            GlassPill(
                baseColor = FlickColors.Crimson,
                tintAlpha = 0.88f,
                onClick = {
                    userBrowsing = false
                    scope.launch {
                        if (activeIndex >= 0) {
                            listState.animateScrollToItem(activeIndex, scrollOffset = -220)
                        }
                    }
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = FlickColors.TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Sync to current line",
                        style = MaterialTheme.typography.labelLarge,
                        color = FlickColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FlickColors.CrimsonBright,
                modifier = Modifier.size(48.dp),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = FlickColors.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = FlickColors.TextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            GlassPill(
                baseColor = FlickColors.Crimson,
                tintAlpha = 0.88f,
                onClick = onRetry,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = FlickColors.TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry", style = MaterialTheme.typography.labelLarge, color = FlickColors.TextPrimary)
                }
            }
        }
    }
}
