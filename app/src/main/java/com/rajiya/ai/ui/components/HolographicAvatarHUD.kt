package com.rajiya.ai.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import com.rajiya.ai.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class AvatarHologramMode(val label: String) { ORB("Orb"), FEMALE("Female"), MALE("Male") }

@Composable
fun AvatarModeTogglePill(
    selectedMode: AvatarHologramMode,
    onModeSelected: (AvatarHologramMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val cyan = Color(0xFF28E0E8)
    val tealFill = Color(0xFF0E4A52)
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xE8061015))
            .border(1.dp, cyan.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarHologramMode.values().forEach { m ->
            val sel = m == selectedMode
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) tealFill else Color.Transparent)
                    .border(
                        width = if (sel) 1.dp else 0.dp,
                        color = if (sel) cyan.copy(alpha = 0.85f) else Color.Transparent,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { onModeSelected(m) }
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = m.label,
                    color = if (sel) Color(0xFF7CF7FF) else Color(0xFF7E99A2),
                    fontSize = 11.5.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun HolographicAvatarCore(
    mode: AvatarHologramMode,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "sagor_holo_hud")
    val rot1 by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isSpeaking) 4800 else 14000, easing = LinearEasing)
        ),
        label = "r1"
    )
    val rot2 by inf.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isSpeaking) 6800 else 20000, easing = LinearEasing)
        ),
        label = "r2"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isSpeaking) 1.04f else 1.01f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isSpeaking) 460 else 1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "p"
    )
    val shimmer by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = if (isSpeaking) 900 else 2400, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "sh"
    )

    val cyan = Color(0xFF1FE8F2)
    val aqua = Color(0xFF00C2D1)
    val pearl = Color(0xFFB8F8FF)

    Box(modifier.size(214.dp), contentAlignment = Alignment.Center) {
        // Outer Ambient Glow + Concentric Rotating Sci-Fi HUD Rings
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = min(size.width, size.height) / 2f

            // Soft cyan atmospheric halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cyan.copy(alpha = if (isSpeaking) 0.34f else 0.16f),
                        aqua.copy(alpha = if (isSpeaking) 0.14f else 0.06f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = maxR * pulse
                ),
                radius = maxR * pulse,
                center = c
            )

            // Outer faint thin ring
            val outerRingR = maxR - 2.dp.toPx()
            drawCircle(
                color = cyan.copy(alpha = if (isSpeaking) 0.55f else 0.28f),
                radius = outerRingR,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )

            // Rotating segmented HUD arc ring
            val arcR = maxR - 5.dp.toPx()
            rotate(degrees = rot1, pivot = c) {
                val topLeft = Offset(c.x - arcR, c.y - arcR)
                val arcSize = Size(arcR * 2f, arcR * 2f)
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(cyan.copy(alpha = 0.85f), startAngle = 15f, sweepAngle = 68f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawArc(pearl.copy(alpha = 0.65f), startAngle = 128f, sweepAngle = 44f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawArc(cyan.copy(alpha = 0.78f), startAngle = 210f, sweepAngle = 74f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
                drawArc(aqua.copy(alpha = 0.55f), startAngle = 315f, sweepAngle = 34f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
            }

            // Counter-rotating radar tick marks
            val tickInnerR = maxR - 11.dp.toPx()
            val tickOuterR = maxR - 8.dp.toPx()
            rotate(degrees = rot2, pivot = c) {
                val tickCount = 36
                for (i in 0 until tickCount) {
                    val angle = (i * (360f / tickCount)) * PI / 180.0
                    val isMajor = i % 6 == 0
                    val rStart = if (isMajor) tickInnerR - 2.dp.toPx() else tickInnerR
                    val sx = c.x + (cos(angle) * rStart).toFloat()
                    val sy = c.y + (sin(angle) * rStart).toFloat()
                    val ex = c.x + (cos(angle) * tickOuterR).toFloat()
                    val ey = c.y + (sin(angle) * tickOuterR).toFloat()
                    drawLine(
                        color = cyan.copy(alpha = if (isMajor) 0.75f else 0.28f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = if (isMajor) 1.5.dp.toPx() else 0.9.dp.toPx()
                    )
                }
            }
        }

        // Inner Pitch-Black Hologram Chamber
        Box(
            Modifier
                .fillMaxSize(0.88f)
                .clip(CircleShape)
                .background(Color(0xFF020608))
                .border(
                    width = 1.6.dp,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            cyan.copy(alpha = 0.9f),
                            aqua.copy(alpha = 0.4f),
                            pearl.copy(alpha = 0.85f),
                            aqua.copy(alpha = 0.35f),
                            cyan.copy(alpha = 0.9f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (mode == AvatarHologramMode.ORB) {
                // Luminous Layered Plasma Orb
                Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val baseR = min(size.width, size.height) / 2f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF),
                                pearl.copy(alpha = 0.95f),
                                cyan.copy(alpha = 0.65f),
                                aqua.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = baseR * 0.86f * pulse
                        ),
                        radius = baseR * 0.86f * pulse,
                        center = c
                    )
                    rotate(rot1, c) {
                        drawOval(
                            color = cyan.copy(alpha = 0.55f),
                            topLeft = Offset(c.x - baseR * 0.62f, c.y - baseR * 0.22f),
                            size = Size(baseR * 1.24f, baseR * 0.44f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                    rotate(rot2, c) {
                        drawOval(
                            color = pearl.copy(alpha = 0.45f),
                            topLeft = Offset(c.x - baseR * 0.28f, c.y - baseR * 0.62f),
                            size = Size(baseR * 0.56f, baseR * 1.24f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            } else {
                val staticRes = if (mode == AvatarHologramMode.FEMALE) R.drawable.holo_female else R.drawable.holo_male
                val gifRes = if (mode == AvatarHologramMode.FEMALE) R.drawable.holo_female_hair else R.drawable.holo_male_hair
                val avatarModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val sw = sin(rot1 * 0.035f)
                        scaleX = pulse * (1.03f + sw * 0.01f)
                        scaleY = pulse * (1.03f - sw * 0.01f)
                        rotationZ = sw * (if (isSpeaking) 1.4f else 0.5f)
                        translationY = cos(rot2 * 0.035f) * (if (isSpeaking) 3.8f else 1.8f)
                        alpha = 0.94f + shimmer * 0.06f
                    }

                // Real looping animated GIF via native Android ImageDecoder (API 28+, zero extra libraries)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    AndroidView(
                        modifier = avatarModifier,
                        factory = { ctx ->
                            ImageView(ctx).apply {
                                scaleType = ImageView.ScaleType.CENTER_CROP
                            }
                        },
                        update = { imageView ->
                            if (imageView.tag != gifRes) {
                                imageView.tag = gifRes
                                try {
                                    val src = ImageDecoder.createSource(imageView.context.resources, gifRes)
                                    val drawable = ImageDecoder.decodeDrawable(src)
                                    imageView.setImageDrawable(drawable)
                                    if (drawable is AnimatedImageDrawable) {
                                        drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                                        drawable.start()
                                    }
                                } catch (_: Throwable) {
                                    imageView.setImageResource(staticRes)
                                }
                            }
                        }
                    )
                } else {
                    Image(
                        painter = painterResource(staticRes),
                        contentDescription = mode.label,
                        contentScale = ContentScale.Crop,
                        modifier = avatarModifier
                    )
                }

                // Deep smooth radial vignette so edges melt seamlessly into pitch black
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.52f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x2202090D),
                                Color(0xAA020608),
                                Color(0xFF020608)
                            ),
                            center = center,
                            radius = r
                        )
                    )
                    // Subtle floating mist particles
                    val particleOffsets = listOf(
                        Offset(0.24f, 0.28f),
                        Offset(0.76f, 0.22f),
                        Offset(0.18f, 0.68f),
                        Offset(0.81f, 0.64f),
                        Offset(0.65f, 0.34f),
                        Offset(0.32f, 0.76f)
                    )
                    particleOffsets.forEachIndexed { idx, p ->
                        val driftY = sin((rot1 * 0.04f) + idx * 1.1f) * 6.dp.toPx()
                        val pAlpha = (0.28f + 0.38f * ((idx + shimmer) % 1f))
                        drawCircle(
                            color = pearl.copy(alpha = pAlpha),
                            radius = if (idx % 2 == 0) 1.6.dp.toPx() else 1.1.dp.toPx(),
                            center = Offset(size.width * p.x, size.height * p.y + driftY)
                        )
                    }
                }
            }

            // Live pulsing waveform inside bottom edge when speaking
            if (isSpeaking) {
                Canvas(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .width(88.dp)
                        .height(18.dp)
                ) {
                    val bars = 11
                    val gap = size.width / bars
                    for (i in 0 until bars) {
                        val wave = kotlin.math.abs(sin((rot1 * 0.14f) + i * 0.72f))
                        val centerWeight = 1f - kotlin.math.abs(i - (bars - 1) / 2f) / (bars / 2f)
                        val barH = (3.dp.toPx() + wave * centerWeight * 13.dp.toPx()).coerceAtMost(size.height)
                        val x = gap * i + gap / 2f
                        drawLine(
                            color = if (i % 3 == 0) pearl else cyan,
                            start = Offset(x, (size.height - barH) / 2f),
                            end = Offset(x, (size.height + barH) / 2f),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}