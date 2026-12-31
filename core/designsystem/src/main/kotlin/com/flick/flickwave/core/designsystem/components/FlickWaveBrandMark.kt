package com.flick.flickwave.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.flick.flickwave.core.designsystem.R

/**
 * Renders the real FlickWave crimson/white wavy-note brand icon inside a smooth rounded squircle.
 */
@Composable
fun FlickWaveBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    showContainer: Boolean = true,
) {
    val shape = RoundedCornerShape(size * if (showContainer) 0.24f else 0.22f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape),
    ) {
        Image(
            painter = painterResource(id = R.drawable.flickwave_logo),
            contentDescription = "FlickWave",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
