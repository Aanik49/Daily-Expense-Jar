package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Clean capsule progress bar with rounded fill and no Material 3 end stop-dot.
 */
@Composable
fun CleanProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    minVisibleFraction: Float = 0.035f
) {
    val clamped = progress.coerceIn(0f, 1f)
    val visualFraction = if (clamped > 0f) clamped.coerceAtLeast(minVisibleFraction) else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (visualFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(visualFraction)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
