package com.rajiya.ai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.premierGlow(
    glowColor: Color,
    cornerRadius: Dp = 14.dp,
    enabled: Boolean = true
): Modifier = if (!enabled) this else composed {
    val transition = rememberInfiniteTransition(label = "premier_glow")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    this.drawBehind {
        val baseRadius = cornerRadius.toPx()
        val layers = listOf(
            9.dp.toPx() to 0.14f * pulse,
            5.dp.toPx() to 0.24f * pulse,
            2.dp.toPx() to 0.38f * pulse
        )
        layers.forEach { (spread, alpha) ->
            drawRoundRect(
                color = glowColor.copy(alpha = alpha),
                topLeft = Offset(-spread, -spread),
                size = Size(size.width + spread * 2f, size.height + spread * 2f),
                cornerRadius = CornerRadius(baseRadius + spread, baseRadius + spread)
            )
        }
    }
}

fun Modifier.premierGlowCircle(
    glowColor: Color,
    enabled: Boolean = true
): Modifier = if (!enabled) this else composed {
    val transition = rememberInfiniteTransition(label = "premier_glow_circle")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "circle_pulse"
    )
    this.drawBehind {
        val radius = size.minDimension / 2f
        val layers = listOf(
            11.dp.toPx() to 0.15f * pulse,
            6.dp.toPx() to 0.26f * pulse,
            2.5.dp.toPx() to 0.42f * pulse
        )
        layers.forEach { (spread, alpha) ->
            drawCircle(
                color = glowColor.copy(alpha = alpha),
                radius = radius + spread
            )
        }
    }
}
