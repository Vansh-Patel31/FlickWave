package com.flick.flickwave.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.components.FlickWaveBrandMark
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.GLASS_EDGE_WIDTH

@Composable
fun PermissionOnboardingScreen(
    showRationale: Boolean,
    isPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A0D0F),
                        FlickColors.Obsidian,
                        FlickColors.Obsidian,
                    ),
                ),
            )
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FlickWaveBrandMark(size = 88.dp)
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "FlickWave",
                    style = MaterialTheme.typography.displayLarge,
                    color = FlickColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your music. Pure obsidian.\nZero ads. Zero tracking. 100% offline-first.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = FlickColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(36.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FlickColors.ElevatedSurface, RoundedCornerShape(24.dp))
                        .border(GLASS_EDGE_WIDTH, FlickColors.HairlineBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FeatureHighlightRow(
                        icon = Icons.Rounded.OfflinePin,
                        title = "Instant Local Library",
                        subtitle = "Scans MP3, FLAC, WAV, AAC, M4A, OGG & OPUS on device.",
                    )
                    FeatureHighlightRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = "Clean Audio Filter",
                        subtitle = "Automatically skips ringtones and clips under 15 seconds.",
                    )
                    FeatureHighlightRow(
                        icon = Icons.Rounded.LockOpen,
                        title = "Private By Design",
                        subtitle = "Audio stays strictly on your phone — no logins, no uploads.",
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showRationale && !isPermanentlyDenied) {
                    Text(
                        text = "Audio access is required so FlickWave can find and play music stored on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.Warning,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                } else if (isPermanentlyDenied) {
                    Text(
                        text = "Audio permission is disabled in system settings. Enable it to load your music library.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.Warning,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }

                if (isPermanentlyDenied) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FlickColors.TextPrimary),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open App Settings", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlickColors.Crimson,
                            contentColor = FlickColors.TextPrimary,
                        ),
                    ) {
                        Text(
                            text = if (showRationale) "Grant Audio Permission" else "Allow Music Access",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Open source · GNU GPL v3.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = FlickColors.TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(FlickColors.CrimsonSoft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FlickColors.CrimsonBright,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FlickColors.TextPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = FlickColors.TextSecondary,
            )
        }
    }
}
