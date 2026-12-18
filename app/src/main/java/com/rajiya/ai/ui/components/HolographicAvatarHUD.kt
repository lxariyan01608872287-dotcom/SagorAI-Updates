package com.rajiya.ai.ui.components
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.*
import com.rajiya.ai.R

enum class AvatarHologramMode(val label: String) { ORB("Orb"), FEMALE("Female"), MALE("Male") }

@Composable
fun HolographicAvatarHUD(mode: AvatarHologramMode, isSpeaking: Boolean, isListening: Boolean, modifier: Modifier = Modifier, size: Dp = 216.dp) {
    val inf = rememberInfiniteTransition(label = "hud")
    val rot1 by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(if (isSpeaking) 7000 else 18000, easing = LinearEasing)), label = "r1")
    val rot2 by inf.animateFloat(360f, 0f, infiniteRepeatable(tween(if (isListening) 5500 else 13000, easing = LinearEasing)), label = "r2")
    val pulse by inf.animateFloat(0.94f, if (isSpeaking || isListening) 1.07f else 1.01f, infiniteRepeatable(tween(if (isSpeaking) 450 else 1400), RepeatMode.Reverse), label = "p")
    val cyan = Color(0xFF00E5FF); val gold = Color(0xFFFFB74D)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f); val maxR = (minOf(this.size.width, this.size.height) / 2f) - 4.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(cyan.copy(alpha = if (isSpeaking) 0.28f else 0.14f), Color.Transparent), c, maxR * pulse), maxR * pulse, c)
            listOf(0f to 65f, 95f to 55f, 180f to 70f, 275f to 50f).forEachIndexed { i, (s, w) ->
                drawArc(if (i % 2 == 0) cyan else gold, rot1 + s, w, false, Offset(c.x - maxR * 0.96f, c.y - maxR * 0.96f), Size(maxR * 1.92f, maxR * 1.92f), style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
            }
            listOf(15f to 45f, 95f to 45f, 175f to 50f, 265f to 50f).forEach { (s, w) ->
                drawArc(cyan.copy(alpha = 0.75f), rot2 + s, w, false, Offset(c.x - maxR * 0.86f, c.y - maxR * 0.86f), Size(maxR * 1.72f, maxR * 1.72f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        Box(
            modifier = Modifier.size(size * 0.74f).clip(CircleShape).background(Color(0xFF04131D)).border(1.5.dp, Brush.linearGradient(listOf(cyan, gold, cyan)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            when (mode) {
                AvatarHologramMode.FEMALE -> Image(painterResource(R.drawable.holo_female), "Female", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                AvatarHologramMode.MALE -> Image(painterResource(R.drawable.holo_male), "Male", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                AvatarHologramMode.ORB -> Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(this.size.width / 2f, this.size.height / 2f); val r = (minOf(this.size.width, this.size.height) / 2f) * 0.75f * pulse
                    drawCircle(Brush.radialGradient(listOf(Color.White, cyan, Color.Transparent), c, r), r, c)
                }
            }
        }
    }
}
