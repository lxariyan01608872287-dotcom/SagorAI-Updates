package com.rajiya.ai.ui.components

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.rajiya.ai.R
import kotlin.math.min

enum class AvatarHologramMode(val label: String) { ORB("Orb"), FEMALE("Female"), MALE("Male") }

@Composable
fun AvatarModeTogglePill(selectedMode: AvatarHologramMode, onModeSelected: (AvatarHologramMode) -> Unit, modifier: Modifier = Modifier) {
    val cyan = Color(0xFF4DD0E1); val gold = Color(0xFF26A69A)
    Row(modifier.clip(RoundedCornerShape(50)).background(Color(0xFF08141E)).border(1.dp, cyan.copy(0.45f), RoundedCornerShape(50)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AvatarHologramMode.values().forEach { m ->
            val sel = m == selectedMode
            Box(Modifier.clip(RoundedCornerShape(50)).background(if (sel) gold.copy(0.22f) else Color.Transparent).border(1.dp, if (sel) gold else Color.Transparent, RoundedCornerShape(50)).clickable { onModeSelected(m) }.padding(horizontal = 13.dp, vertical = 5.dp)) {
                Text(m.label, color = if (sel) Color.White else Color(0xFF90A4AE), fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
fun HolographicAvatarCore(mode: AvatarHologramMode, isSpeaking: Boolean, modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "hud")
    val rot1 by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(if (isSpeaking) 3600 else 10000, easing = LinearEasing)), label = "r1")
    val rot2 by inf.animateFloat(360f, 0f, infiniteRepeatable(tween(13000, easing = LinearEasing)), label = "r2")
    val pulse by inf.animateFloat(0.94f, if (isSpeaking) 1.07f else 1.01f, infiniteRepeatable(tween(if (isSpeaking) 450 else 1400), RepeatMode.Reverse), label = "p")
    val cyan = Color(0xFF4DD0E1); val gold = Color(0xFF26A69A)
    val holoMatrix = remember { ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        0.42f, 0.55f, 0.22f, 0f, 20f,
        0.32f, 0.42f, 0.16f, 0f, 8f,
        0.08f, 0.14f, 0.10f, 0f, -16f,
        0f, 0f, 0f, 1f, 0f
    ))) }
    Box(modifier.size(214.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f); val maxR = min(size.width, size.height) / 2f - 4.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(cyan.copy(if (isSpeaking) 0.32f else 0.16f), Color.Transparent), c, maxR * pulse), maxR * pulse, c)
        }
        Box(Modifier.fillMaxSize(0.94f).clip(CircleShape).background(Color(0xFF000000)).border(1.5.dp, Brush.linearGradient(listOf(cyan, gold, cyan)), CircleShape), contentAlignment = Alignment.Center) {
            if (mode == AvatarHologramMode.ORB) {
                Canvas(Modifier.fillMaxSize()) { val c = Offset(size.width / 2f, size.height / 2f); val r = min(size.width, size.height) / 2f * 0.75f * pulse; drawCircle(Brush.radialGradient(listOf(Color.White, cyan, Color.Transparent), c, r), r, c) }
            } else {
                val res = if (mode == AvatarHologramMode.FEMALE) R.drawable.holo_female else R.drawable.holo_male
                Image(painterResource(res), mode.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { val sw = kotlin.math.sin(rot1 * 0.05f); scaleX = pulse * (1.03f + sw * 0.015f); scaleY = pulse * (1.03f - sw * 0.015f); rotationZ = sw * (if (isSpeaking) 2.2f else 1.2f); translationY = kotlin.math.cos(rot2 * 0.05f) * (if (isSpeaking) 5f else 2.5f) })
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color(0x99000000), Color(0xFF000000)), center, size.minDimension * 0.52f))
                }
            }
        }
    }
}
