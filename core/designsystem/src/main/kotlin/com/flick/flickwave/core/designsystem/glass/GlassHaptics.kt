package com.flick.flickwave.core.designsystem.glass

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class Haptic {
    Select,
    Tick,
    Pause,
    Resume,
    SkipNext,
    SkipPrevious,
    Favorite,
    Queue,
}

class GlassHaptics(private val perform: (Int) -> Unit) {
    fun play(haptic: Haptic) {
        val constant = when (haptic) {
            Haptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
            Haptic.Select -> HapticFeedbackConstants.VIRTUAL_KEY
            Haptic.Pause, Haptic.Resume -> HapticFeedbackConstants.CONTEXT_CLICK
            Haptic.SkipNext, Haptic.SkipPrevious -> HapticFeedbackConstants.CLOCK_TICK
            Haptic.Favorite, Haptic.Queue -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                }
            }
        }
        runCatching { perform(constant) }
    }
}

@Composable
fun rememberHaptics(): GlassHaptics {
    val view = LocalView.current
    return remember(view) {
        GlassHaptics { constant ->
            view.performHapticFeedback(constant)
        }
    }
}
