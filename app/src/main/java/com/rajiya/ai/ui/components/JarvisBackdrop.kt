package com.rajiya.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.rajiya.ai.ui.theme.ArcCyan
import com.rajiya.ai.ui.theme.DeepCosmos
import com.rajiya.ai.ui.theme.HudBorder
import com.rajiya.ai.ui.theme.VoidBlack

@Composable
fun JarvisBackdrop(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepCosmos, VoidBlack, VoidBlack)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 72f
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = HudBorder.copy(alpha = 0.14f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = HudBorder.copy(alpha = 0.14f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ArcCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = size.minDimension * 0.65f
                ),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width / 2f, size.height * 0.42f)
            )
        }
        content()
    }
}
