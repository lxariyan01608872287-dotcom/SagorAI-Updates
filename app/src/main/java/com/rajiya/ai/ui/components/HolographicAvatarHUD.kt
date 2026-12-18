package com.rajiya.ai.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

enum class AvatarHologramMode(val label: String) {
    ORB("Orb"),
    FEMALE("Female"),
    MALE("Male")
}

@Composable
fun AvatarModeTogglePill(
    selectedMode: AvatarHologramMode,
    onModeSelected: (AvatarHologramMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xE60B161E))
            .border(1.dp, Color(0xFF235562), RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarHologramMode.values().forEach { mode ->
            val isSelected = mode == selectedMode
            val accentColor = when (mode) {
                AvatarHologramMode.ORB -> Color(0xFF00E5FF)
                AvatarHologramMode.FEMALE -> Color(0xFFF4A7B9)
                AvatarHologramMode.MALE -> Color(0xFFFFC84B)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) Color(0xFF163A46) else Color.Transparent)
                    .then(
                        if (isSelected) Modifier.border(1.2.dp, accentColor, RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .clickable { onModeSelected(mode) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    color = if (isSelected) Color.White else Color(0xFF8AA8B2),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun HolographicAvatarCore(
    mode: AvatarHologramMode,
    isSpeaking: Boolean,
    audioLevel: Float = 0.35f,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hud_hologram")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_ring"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_ring"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val primaryGlow = when (mode) {
        AvatarHologramMode.ORB -> Color(0xFF00E5FF)
        AvatarHologramMode.FEMALE -> Color(0xFF64F4FF)
        AvatarHologramMode.MALE -> Color(0xFF38D9FF)
    }
    val secondaryGold = when (mode) {
        AvatarHologramMode.ORB -> Color(0xFF35EB87)
        AvatarHologramMode.FEMALE -> Color(0xFFF4A7B9)
        AvatarHologramMode.MALE -> Color(0xFFFFC84B)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(Color(0xFF04090E))
            .border(2.dp, Color(0xFF2A5662), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension / 2f
            val voiceBoost = if (isSpeaking) (1f + audioLevel * 0.16f) else 1f

            // Ambient radial hologram glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.28f),
                        secondaryGold.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = maxR * 0.96f
                ),
                radius = maxR * 0.96f,
                center = Offset(cx, cy)
            )

            // Rotating segmented outer HUD ring
            rotate(outerAngle, pivot = Offset(cx, cy)) {
                val r1 = maxR * 0.90f
                for (i in 0 until 8) {
                    val start = i * 45f + 6f
                    drawArc(
                        color = if (i % 2 == 0) primaryGlow.copy(alpha = 0.75f) else secondaryGold.copy(alpha = 0.70f),
                        startAngle = start,
                        sweepAngle = 32f,
                        useCenter = false,
                        topLeft = Offset(cx - r1, cy - r1),
                        size = Size(r1 * 2f, r1 * 2f),
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Counter-rotating inner precision ring
            rotate(innerAngle, pivot = Offset(cx, cy)) {
                val r2 = maxR * 0.78f
                for (i in 0 until 12) {
                    val start = i * 30f + 4f
                    drawArc(
                        color = primaryGlow.copy(alpha = 0.45f),
                        startAngle = start,
                        sweepAngle = 18f,
                        useCenter = false,
                        topLeft = Offset(cx - r2, cy - r2),
                        size = Size(r2 * 2f, r2 * 2f),
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                }
            }

            when (mode) {
                AvatarHologramMode.ORB -> drawEnergyOrb(cx, cy, maxR * 0.48f * pulse * voiceBoost, primaryGlow, secondaryGold, outerAngle)
                AvatarHologramMode.FEMALE -> drawFemaleHologram(cx, cy, maxR * 0.72f * voiceBoost, primaryGlow, secondaryGold, pulse)
                AvatarHologramMode.MALE -> drawMaleHologram(cx, cy, maxR * 0.72f * voiceBoost, primaryGlow, secondaryGold, pulse)
            }

            // Horizontal holographic scanlines
            val step = 6.dp.toPx()
            var y = cy - maxR * 0.75f
            while (y < cy + maxR * 0.75f) {
                drawLine(
                    color = primaryGlow.copy(alpha = 0.07f),
                    start = Offset(cx - maxR * 0.75f, y),
                    end = Offset(cx + maxR * 0.75f, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }
    }
}

private fun DrawScope.drawEnergyOrb(
    cx: Float,
    cy: Float,
    radius: Float,
    cyan: Color,
    accent: Color,
    angle: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, cyan, accent.copy(alpha = 0.4f), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
    for (i in 0 until 8) {
        val rad = Math.toRadians((angle * 1.5 + i * 45.0))
        val px = cx + (cos(rad) * radius * 0.65f).toFloat()
        val py = cy + (sin(rad) * radius * 0.65f).toFloat()
        drawCircle(
            color = cyan.copy(alpha = 0.85f),
            radius = 5.dp.toPx(),
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawFemaleHologram(
    cx: Float,
    cy: Float,
    scale: Float,
    cyan: Color,
    roseGold: Color,
    pulse: Float
) {
    // Flowing luminous hair aura
    val hairPath = Path().apply {
        moveTo(cx, cy - scale * 0.62f)
        cubicTo(
            cx - scale * 0.62f, cy - scale * 0.55f,
            cx - scale * 0.68f, cy + scale * 0.15f,
            cx - scale * 0.42f, cy + scale * 0.48f
        )
        lineTo(cx + scale * 0.42f, cy + scale * 0.48f)
        cubicTo(
            cx + scale * 0.68f, cy + scale * 0.15f,
            cx + scale * 0.62f, cy - scale * 0.55f,
            cx, cy - scale * 0.62f
        )
        close()
    }
    drawPath(
        path = hairPath,
        brush = Brush.verticalGradient(
            colors = listOf(cyan.copy(alpha = 0.42f), roseGold.copy(alpha = 0.25f), Color.Transparent)
        )
    )
    drawPath(
        path = hairPath,
        color = cyan.copy(alpha = 0.7f),
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Elegant feminine face & neck contour
    val headPath = Path().apply {
        moveTo(cx, cy - scale * 0.44f)
        cubicTo(cx - scale * 0.28f, cy - scale * 0.44f, cx - scale * 0.27f, cy - scale * 0.05f, cx, cy + scale * 0.08f)
        cubicTo(cx + scale * 0.27f, cy - scale * 0.05f, cx + scale * 0.28f, cy - scale * 0.44f, cx, cy - scale * 0.44f)
        close()
    }
    drawPath(
        path = headPath,
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.85f), cyan.copy(alpha = 0.55f), cyan.copy(alpha = 0.15f)),
            center = Offset(cx, cy - scale * 0.20f),
            radius = scale * 0.35f
        )
    )

    // Glowing eyes
    val eyeY = cy - scale * 0.20f
    drawCircle(color = Color.White, radius = 3.2.dp.toPx() * pulse, center = Offset(cx - scale * 0.10f, eyeY))
    drawCircle(color = Color.White, radius = 3.2.dp.toPx() * pulse, center = Offset(cx + scale * 0.10f, eyeY))

    // Draped holographic shoulders
    val shoulderPath = Path().apply {
        moveTo(cx - scale * 0.56f, cy + scale * 0.58f)
        quadraticBezierTo(cx, cy + scale * 0.16f, cx + scale * 0.56f, cy + scale * 0.58f)
        close()
    }
    drawPath(
        path = shoulderPath,
        brush = Brush.verticalGradient(
            colors = listOf(cyan.copy(alpha = 0.55f), roseGold.copy(alpha = 0.20f))
        )
    )
    drawPath(
        path = shoulderPath,
        color = cyan.copy(alpha = 0.85f),
        style = Stroke(width = 1.8.dp.toPx())
    )
}

private fun DrawScope.drawMaleHologram(
    cx: Float,
    cy: Float,
    scale: Float,
    cyan: Color,
    gold: Color,
    pulse: Float
) {
    // Sharp futuristic hair crown
    val hairCrown = Path().apply {
        moveTo(cx - scale * 0.31f, cy - scale * 0.26f)
        lineTo(cx - scale * 0.33f, cy - scale * 0.48f)
        lineTo(cx - scale * 0.10f, cy - scale * 0.58f)
        lineTo(cx + scale * 0.16f, cy - scale * 0.55f)
        lineTo(cx + scale * 0.33f, cy - scale * 0.44f)
        lineTo(cx + scale * 0.31f, cy - scale * 0.26f)
        close()
    }
    drawPath(
        path = hairCrown,
        brush = Brush.verticalGradient(colors = listOf(gold.copy(alpha = 0.45f), cyan.copy(alpha = 0.35f)))
    )
    drawPath(path = hairCrown, color = cyan.copy(alpha = 0.8f), style = Stroke(width = 1.6.dp.toPx()))

    // Chiseled masculine jawline & face
    val facePath = Path().apply {
        moveTo(cx - scale * 0.28f, cy - scale * 0.34f)
        lineTo(cx + scale * 0.28f, cy - scale * 0.34f)
        lineTo(cx + scale * 0.25f, cy - scale * 0.04f)
        lineTo(cx + scale * 0.11f, cy + scale * 0.11f)
        lineTo(cx - scale * 0.11f, cy + scale * 0.11f)
        lineTo(cx - scale * 0.25f, cy - scale * 0.04f)
        close()
    }
    drawPath(
        path = facePath,
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.85f), cyan.copy(alpha = 0.55f), cyan.copy(alpha = 0.18f)),
            center = Offset(cx, cy - scale * 0.16f),
            radius = scale * 0.38f
        )
    )
    drawPath(path = facePath, color = cyan.copy(alpha = 0.85f), style = Stroke(width = 1.6.dp.toPx()))

    // Glowing HUD eyes
    val eyeY = cy - scale * 0.19f
    drawLine(
        color = Color.White,
        start = Offset(cx - scale * 0.16f, eyeY),
        end = Offset(cx - scale * 0.06f, eyeY),
        strokeWidth = 3.dp.toPx() * pulse,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White,
        start = Offset(cx + scale * 0.06f, eyeY),
        end = Offset(cx + scale * 0.16f, eyeY),
        strokeWidth = 3.dp.toPx() * pulse,
        cap = StrokeCap.Round
    )

    // Broad armored cyber-shoulders
    val armorPath = Path().apply {
        moveTo(cx - scale * 0.64f, cy + scale * 0.58f)
        lineTo(cx - scale * 0.46f, cy + scale * 0.24f)
        lineTo(cx - scale * 0.16f, cy + scale * 0.18f)
        lineTo(cx + scale * 0.16f, cy + scale * 0.18f)
        lineTo(cx + scale * 0.46f, cy + scale * 0.24f)
        lineTo(cx + scale * 0.64f, cy + scale * 0.58f)
        close()
    }
    drawPath(
        path = armorPath,
        brush = Brush.verticalGradient(
            colors = listOf(cyan.copy(alpha = 0.55f), gold.copy(alpha = 0.22f))
        )
    )
    drawPath(path = armorPath, color = gold.copy(alpha = 0.85f), style = Stroke(width = 1.8.dp.toPx()))
}
