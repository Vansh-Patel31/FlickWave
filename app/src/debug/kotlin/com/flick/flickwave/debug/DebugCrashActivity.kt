package com.flick.flickwave.debug

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.flick.flickwave.MainActivity
import com.flick.flickwave.core.designsystem.theme.FlickColors
import com.flick.flickwave.core.designsystem.theme.FlickWaveTheme
import com.flick.flickwave.core.designsystem.theme.GLASS_EDGE_WIDTH

class DebugCrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = intent.getStringExtra(CrashReporter.EXTRA_STACK_TRACE)
            ?: "No stack trace captured."

        setContent {
            FlickWaveTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(FlickColors.Obsidian)
                        .systemBarsPadding()
                        .padding(16.dp),
                ) {
                    Text(
                        text = "FlickWave Debug Crash",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FlickColors.CrimsonBright,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Copy the trace below and share it to pinpoint the exact line.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlickColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = trace,
                        color = FlickColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(FlickColors.ElevatedSurface, RoundedCornerShape(12.dp))
                            .border(GLASS_EDGE_WIDTH, FlickColors.HairlineBorder, RoundedCornerShape(12.dp))
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("FlickWave Crash", trace))
                                Toast.makeText(this@DebugCrashActivity, "Stack trace copied", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FlickColors.Crimson,
                                contentColor = FlickColors.TextPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Copy Trace")
                        }
                        OutlinedButton(
                            onClick = {
                                val restart = Intent(this@DebugCrashActivity, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                }
                                startActivity(restart)
                                finish()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Restart App", color = FlickColors.TextPrimary)
                        }
                    }
                }
            }
        }
    }
}
