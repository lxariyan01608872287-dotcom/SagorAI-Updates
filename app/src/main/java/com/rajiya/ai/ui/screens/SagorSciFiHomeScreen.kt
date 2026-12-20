package com.rajiya.ai.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajiya.ai.ui.components.AvatarHologramMode
import com.rajiya.ai.ui.components.AvatarModeTogglePill
import com.rajiya.ai.ui.components.HolographicAvatarCore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SagorSciFiHomeScreen(
    isVipActive: Boolean,
    isSpeaking: Boolean,
    isListening: Boolean,
    aiTranscript: String,
    userTranscript: String,
    broadcastBannerText: String,
    todayTasksSummary: String,
    avatarMode: AvatarHologramMode,
    onAvatarModeChange: (AvatarHologramMode) -> Unit,
    onLiveCameraClick: () -> Unit,
    onShareScreenClick: () -> Unit,
    onMemoryClick: () -> Unit,
    onChatClick: () -> Unit,
    onToolsHubClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOverlayClick: () -> Unit,
    onStartAiClick: () -> Unit,
    onMicClick: () -> Unit,
    onMorningBriefClick: () -> Unit,
    onHeadlinesClick: () -> Unit,
    onTasksClick: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "circuit_pulse")
    val pulseT by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "pt"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04090C))
    ) {
        // Deep Emerald-Navy Sci-Fi Grid Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 32.dp.toPx()
            val gridColor = Color(0xFF0A2E33).copy(alpha = 0.55f)
            var x = 0f
            while (x <= size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
            // Soft top ambient green-cyan glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x3308382D), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.22f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Sleek Top Brand Bar (History Icon | SAGOR AI | VIP / Tools Badge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xE0071816))
                    .border(1.dp, Color(0xFF144E46), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable { onMemoryClick() },
                    contentAlignment = Alignment.Center
                ) {
                    HistoryVectorIcon(tint = Color(0xFF23E884))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFFB8FCFF), Color(0xFF14D2E0), Color.Transparent)
                                )
                            )
                    )
                    Text(
                        text = "SAGOR AI",
                        color = Color(0xFFF0FCFF),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isVipActive) Color(0xFF2A1D08) else Color(0xFF0A2A1F))
                        .border(
                            1.1.dp,
                            if (isVipActive) Color(0xFFFFC94A) else Color(0xFF23E884),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onToolsHubClick() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isVipActive) "VIP • 44+" else "44+ TOOLS",
                        color = if (isVipActive) Color(0xFFFFD873) else Color(0xFF2CF28E),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            // 2. Top Action Row: LIVE CAMERA & SHARE SCREEN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudTopActionButton(
                    label = "LIVE CAMERA",
                    iconType = TopIconType.CAMERA,
                    onClick = onLiveCameraClick,
                    modifier = Modifier.weight(1f)
                )
                HudTopActionButton(
                    label = "SHARE SCREEN",
                    iconType = TopIconType.SHARE_SCREEN,
                    onClick = onShareScreenClick,
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. Compact Live Transcript Box (SAGOR AI vs YOU)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xEE070E12))
                    .border(1.1.dp, Color(0xFF1A3E46), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "TRANSCRIPT",
                    color = Color(0xFFDCEEF2),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SAGOR AI",
                        color = Color(0xFF26E4EE),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                    Text(
                        text = "YOU",
                        color = Color(0xFF9EB5BC),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
                Text(
                    text = aiTranscript.ifBlank { "আসসালামু আলাইকুম! কথা বলতে START AI চাপুন..." },
                    color = Color(0xFFEAF7FA),
                    fontSize = 12.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (userTranscript.isNotBlank()) {
                    Text(
                        text = userTranscript,
                        color = Color(0xFF8CE1FA),
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            // 4. Segmented Toggle Pill tucked cleanly right above the Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                AvatarModeTogglePill(
                    selectedMode = avatarMode,
                    onModeSelected = onAvatarModeChange
                )
            }

            // 5. Center Circuit Hub: Left 4 Chamfered Buttons + Exact Glowing Circuit Traces + Right Hologram Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
            ) {
                // Exact Geometry Neon Circuit Lines connecting each Button Dot directly into Avatar Ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftEnd = size.width * 0.395f
                    val avatarRadius = 100.dp.toPx()
                    val avatarCenterX = size.width - avatarRadius - 4.dp.toPx()
                    val targetX = avatarCenterX - avatarRadius + 3.dp.toPx()
                    val elbowX = leftEnd + (targetX - leftEnd) * 0.44f

                    val colors = listOf(
                        Color(0xFF19DEEC), // MEMORY
                        Color(0xFFFF8C24), // CHAT
                        Color(0xFF1FE885), // TOOLS
                        Color(0xFFBFCED6)  // SETTING
                    )
                    // Vertical centers matching 4x 48dp buttons evenly spaced inside 228dp
                    val btnHalf = 24.dp.toPx()
                    val btnStep = (size.height - 48.dp.toPx()) / 3f
                    val startYs = List(4) { i -> btnHalf + i * btnStep }
                    val endYs = listOf(
                        size.height * 0.34f,
                        size.height * 0.44f,
                        size.height * 0.56f,
                        size.height * 0.66f
                    )

                    for (i in 0 until 4) {
                        val sy = startYs[i]
                        val ey = endYs[i]
                        val path = Path().apply {
                            moveTo(leftEnd, sy)
                            lineTo(elbowX, sy)
                            lineTo(targetX, ey)
                        }
                        // Outer neon halo
                        drawPath(
                            path = path,
                            color = colors[i].copy(alpha = 0.25f),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        // Sharp glowing core line
                        drawPath(
                            path = path,
                            color = colors[i].copy(alpha = 0.92f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        // Animated energy pulse gliding from button dot into hologram ring
                        val segT = (pulseT + i * 0.25f) % 1f
                        val px: Float
                        val py: Float
                        if (segT < 0.45f) {
                            val t = segT / 0.45f
                            px = leftEnd + (elbowX - leftEnd) * t
                            py = sy
                        } else {
                            val t = (segT - 0.45f) / 0.55f
                            px = elbowX + (targetX - elbowX) * t
                            py = sy + (ey - sy) * t
                        }
                        drawCircle(color = Color.White, radius = 2.4.dp.toPx(), center = Offset(px, py))
                        // Junction glow dot on avatar ring
                        drawCircle(color = colors[i], radius = 3.dp.toPx(), center = Offset(targetX, ey))
                    }
                }

                // Left 4 Stacked Chamfered HUD Buttons with Glowing Icon Boxes
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.405f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    HudCircuitButton(
                        label = "MEMORY",
                        accentColor = Color(0xFF19DEEC),
                        tintBg = Color(0xFF072126),
                        iconType = SideIconType.MEMORY,
                        onClick = onMemoryClick
                    )
                    HudCircuitButton(
                        label = "CHAT",
                        accentColor = Color(0xFFFF8C24),
                        tintBg = Color(0xFF241506),
                        iconType = SideIconType.CHAT,
                        onClick = onChatClick
                    )
                    HudCircuitButton(
                        label = "TOOLS",
                        accentColor = Color(0xFF1FE885),
                        tintBg = Color(0xFF072214),
                        iconType = SideIconType.TOOLS,
                        onClick = onToolsHubClick
                    )
                    HudCircuitButton(
                        label = "SETTING",
                        accentColor = Color(0xFFBFCED6),
                        tintBg = Color(0xFF12191E),
                        iconType = SideIconType.SETTING,
                        onClick = onSettingsClick
                    )
                }

                // Right Circular Holographic Avatar (Orb / Female / Male)
                HolographicAvatarCore(
                    mode = avatarMode,
                    isSpeaking = isSpeaking,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(204.dp)
                )
            }

            // 6. Action Bar Directly Beneath Hologram: Overlay + START AI + Mic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF072018))
                        .border(1.4.dp, Color(0xFF1FE885), CircleShape)
                        .clickable { onOverlayClick() },
                    contentAlignment = Alignment.Center
                ) {
                    PipVectorIcon(tint = Color(0xFF2CF28E))
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .clip(CutCornerShape(10.dp))
                        .background(if (isListening) Color(0xFF0C3A45) else Color(0xFF071B22))
                        .border(1.6.dp, Color(0xFF19DEEC), CutCornerShape(10.dp))
                        .clickable { onStartAiClick() }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isListening) Color(0xFF23EB87) else Color(0xFF19DEEC))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isListening) "LISTENING..." else "START AI",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF071A21))
                        .border(1.4.dp, Color(0xFF1D8C99), CircleShape)
                        .clickable { onMicClick() },
                    contentAlignment = Alignment.Center
                ) {
                    MicVectorIcon(tint = Color(0xFF19DEEC))
                }
            }

            // 7. Morning Brief Pill with Golden Sun Icon
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF161A0E))
                    .border(1.1.dp, Color(0xFF6B5B28), CircleShape)
                    .clickable { onMorningBriefClick() }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SunVectorIcon(tint = Color(0xFFFFC93C))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Morning Brief",
                    color = Color(0xFFFFEAB0),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // 8. Bottom Dual Cards: TODAY HEADLINES & TODAY TASKS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudBottomInfoCard(
                    title = "TODAY HEADLINES",
                    subtitle = broadcastBannerText.ifBlank { "৪৪+ এআই ও পিডিএফ টুলস চালু আছে" },
                    accentColor = Color(0xFF19DEEC),
                    showProgress = false,
                    onClick = onHeadlinesClick,
                    modifier = Modifier.weight(1f)
                )
                HudBottomInfoCard(
                    title = "TODAY TASKS",
                    subtitle = todayTasksSummary.ifBlank { "VIP অটো-সিঙ্ক ও ব্যাকআপ সক্রিয়" },
                    accentColor = Color(0xFF19DEEC),
                    showProgress = true,
                    onClick = onTasksClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private enum class TopIconType { CAMERA, SHARE_SCREEN }
private enum class SideIconType { MEMORY, CHAT, TOOLS, SETTING }

@Composable
private fun HudTopActionButton(
    label: String,
    iconType: TopIconType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CutCornerShape(10.dp))
            .background(Color(0xF0081318))
            .border(1.1.dp, Color(0xFF1C5661), CutCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (iconType == TopIconType.CAMERA) {
            CameraVectorIcon(tint = Color(0xFFD9F3F8))
        } else {
            ShareScreenVectorIcon(tint = Color(0xFFD9F3F8))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = Color(0xFFEAF8FC),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
private fun HudCircuitButton(
    label: String,
    accentColor: Color,
    tintBg: Color,
    iconType: SideIconType,
    onClick: () -> Unit
) {
    val shape = CutCornerShape(topEnd = 12.dp, bottomEnd = 12.dp, topStart = 5.dp, bottomStart = 5.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(tintBg.copy(alpha = 0.94f))
            .border(1.3.dp, accentColor.copy(alpha = 0.85f), shape)
            .clickable { onClick() }
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                when (iconType) {
                    SideIconType.MEMORY -> MemoryVectorIcon(tint = accentColor)
                    SideIconType.CHAT -> ChatVectorIcon(tint = accentColor)
                    SideIconType.TOOLS -> ToolsVectorIcon(tint = accentColor)
                    SideIconType.SETTING -> GearVectorIcon(tint = accentColor)
                }
            }
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun HudBottomInfoCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    showProgress: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xF0070E12))
            .border(1.1.dp, Color(0xFF1A3E46), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color(0xFFEAF7FA),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF13222A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = title,
                    tint = Color(0xFFB5D2DB),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        if (showProgress) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF14242C))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.36f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
        Text(
            text = subtitle,
            color = Color(0xFF8FB0B9),
            fontSize = 11.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// --- Zero-Dependency Crisp Custom Vector Icons (No material-icons-extended needed) ---

@Composable
private fun HistoryVectorIcon(tint: Color) {
    Canvas(Modifier.size(19.dp)) {
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val r = size.minDimension * 0.42f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawArc(tint, startAngle = 150f, sweepAngle = 290f, useCenter = false, topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2), style = stroke)
        drawLine(tint, Offset(c.x - r, c.y - r * 0.45f), Offset(c.x - r - 2.dp.toPx(), c.y + 1.dp.toPx()), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, c, Offset(c.x, c.y - r * 0.5f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, c, Offset(c.x + r * 0.42f, c.y + r * 0.2f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun CameraVectorIcon(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        drawRoundRect(tint, topLeft = Offset(1.dp.toPx(), 4.dp.toPx()), size = Size(14.dp.toPx(), 10.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()), style = stroke)
        drawRoundRect(tint, topLeft = Offset(5.dp.toPx(), 2.dp.toPx()), size = Size(6.dp.toPx(), 2.dp.toPx()), cornerRadius = CornerRadius(1.dp.toPx()), style = stroke)
        drawCircle(tint, radius = 2.6.dp.toPx(), center = Offset(8.dp.toPx(), 9.dp.toPx()), style = stroke)
    }
}

@Composable
private fun ShareScreenVectorIcon(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, topLeft = Offset(1.dp.toPx(), 2.5.dp.toPx()), size = Size(14.dp.toPx(), 9.5.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()), style = stroke)
        drawLine(tint, Offset(5.dp.toPx(), 14.dp.toPx()), Offset(11.dp.toPx(), 14.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(5.5.dp.toPx(), 9.dp.toPx())
            quadraticBezierTo(6.5.dp.toPx(), 5.5.dp.toPx(), 10.5.dp.toPx(), 5.8.dp.toPx())
        }
        drawPath(arrow, tint, style = stroke)
        drawLine(tint, Offset(8.8.dp.toPx(), 4.3.dp.toPx()), Offset(10.8.dp.toPx(), 5.8.dp.toPx()), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(8.8.dp.toPx(), 7.3.dp.toPx()), Offset(10.8.dp.toPx(), 5.8.dp.toPx()), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun MemoryVectorIcon(tint: Color) {
    Canvas(Modifier.size(15.dp)) {
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        val c = Offset(size.width / 2f, size.height * 0.42f)
        drawCircle(tint, radius = 4.2.dp.toPx(), center = c, style = stroke)
        drawLine(tint, Offset(c.x - 1.8.dp.toPx(), c.y + 4.4.dp.toPx()), Offset(c.x + 1.8.dp.toPx(), c.y + 4.4.dp.toPx()), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(c.x - 1.2.dp.toPx(), c.y + 6.4.dp.toPx()), Offset(c.x + 1.2.dp.toPx(), c.y + 6.4.dp.toPx()), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun ChatVectorIcon(tint: Color) {
    Canvas(Modifier.size(15.dp)) {
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(tint, topLeft = Offset(1.5.dp.toPx(), 2.dp.toPx()), size = Size(12.dp.toPx(), 9.dp.toPx()), cornerRadius = CornerRadius(2.dp.toPx()), style = stroke)
        drawLine(tint, Offset(4.dp.toPx(), 5.2.dp.toPx()), Offset(11.dp.toPx(), 5.2.dp.toPx()), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(4.dp.toPx(), 8.dp.toPx()), Offset(8.5.dp.toPx(), 8.dp.toPx()), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(4.dp.toPx(), 11.dp.toPx()), Offset(3.dp.toPx(), 13.5.dp.toPx()), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun ToolsVectorIcon(tint: Color) {
    Canvas(Modifier.size(15.dp)) {
        val r = 2.dp.toPx()
        val gap = 2.dp.toPx()
        val box = 4.6.dp.toPx()
        drawRoundRect(tint, Offset(1.8.dp.toPx(), 1.8.dp.toPx()), Size(box, box), CornerRadius(r * 0.5f))
        drawRoundRect(tint, Offset(1.8.dp.toPx() + box + gap, 1.8.dp.toPx()), Size(box, box), CornerRadius(r * 0.5f))
        drawRoundRect(tint, Offset(1.8.dp.toPx(), 1.8.dp.toPx() + box + gap), Size(box, box), CornerRadius(r * 0.5f))
        drawRoundRect(tint, Offset(1.8.dp.toPx() + box + gap, 1.8.dp.toPx() + box + gap), Size(box, box), CornerRadius(r * 0.5f), style = Stroke(width = 1.4.dp.toPx()))
    }
}

@Composable
private fun GearVectorIcon(tint: Color) {
    Canvas(Modifier.size(15.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = 3.8.dp.toPx(), center = c, style = Stroke(width = 1.8.dp.toPx()))
        for (i in 0 until 8) {
            val a = i * 45.0 * PI / 180.0
            val p1 = Offset(c.x + (cos(a) * 4.5.dp.toPx()).toFloat(), c.y + (sin(a) * 4.5.dp.toPx()).toFloat())
            val p2 = Offset(c.x + (cos(a) * 6.4.dp.toPx()).toFloat(), c.y + (sin(a) * 6.4.dp.toPx()).toFloat())
            drawLine(tint, p1, p2, strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun PipVectorIcon(tint: Color) {
    Canvas(Modifier.size(17.dp)) {
        drawRoundRect(tint, Offset(1.5.dp.toPx(), 2.5.dp.toPx()), Size(14.dp.toPx(), 11.dp.toPx()), CornerRadius(2.dp.toPx()), style = Stroke(width = 1.5.dp.toPx()))
        drawRoundRect(tint, Offset(8.dp.toPx(), 7.5.dp.toPx()), Size(5.5.dp.toPx(), 4.dp.toPx()), CornerRadius(1.dp.toPx()))
    }
}

@Composable
private fun MicVectorIcon(tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(tint, Offset(6.2.dp.toPx(), 2.dp.toPx()), Size(5.6.dp.toPx(), 8.8.dp.toPx()), CornerRadius(2.8.dp.toPx()), style = stroke)
        drawArc(tint, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(3.8.dp.toPx(), 5.5.dp.toPx()), size = Size(10.4.dp.toPx(), 7.5.dp.toPx()), style = stroke)
        drawLine(tint, Offset(9.dp.toPx(), 13.dp.toPx()), Offset(9.dp.toPx(), 16.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(6.dp.toPx(), 16.dp.toPx()), Offset(12.dp.toPx(), 16.dp.toPx()), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
private fun SunVectorIcon(tint: Color) {
    Canvas(Modifier.size(15.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = 3.2.dp.toPx(), center = c)
        for (i in 0 until 8) {
            val a = i * 45.0 * PI / 180.0
            val p1 = Offset(c.x + (cos(a) * 4.8.dp.toPx()).toFloat(), c.y + (sin(a) * 4.8.dp.toPx()).toFloat())
            val p2 = Offset(c.x + (cos(a) * 6.8.dp.toPx()).toFloat(), c.y + (sin(a) * 6.8.dp.toPx()).toFloat())
            drawLine(tint, p1, p2, strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}