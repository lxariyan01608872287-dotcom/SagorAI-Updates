package com.rajiya.ai.ui.screens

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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajiya.ai.ui.components.AvatarHologramMode
import com.rajiya.ai.ui.components.AvatarModeTogglePill
import com.rajiya.ai.ui.components.HolographicAvatarCore

@Composable
fun HomeScreen(uiState: com.rajiya.ai.state.RajiyaUiState, onOpenVoice: () -> Unit, onOpenChat: () -> Unit, onOpenSettings: () -> Unit, onOpenMemory: () -> Unit, onOpenAppStudio: () -> Unit = {}, onOpenToolsHub: () -> Unit = {}, onOpenAbout: () -> Unit = {}, onQuickPrompt: (String) -> Unit = {}, onDismissUpdate: () -> Unit = {}) { var mode by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.rajiya.ai.ui.components.AvatarHologramMode.FEMALE) }; SagorSciFiHomeScreen(isVipActive = false, isSpeaking = uiState.voiceAudioLevel > 0.05f, isListening = false, aiTranscript = "SAGOR : " + uiState.voiceOutputTranscript, userTranscript = uiState.voiceInputTranscript, broadcastBannerText = "৪৪+ এআই ও পিডিএফ টুলস চালু আছে", todayTasksSummary = "VIP অটো-সিঙ্ক ও অটো-আপডেট সক্রিয়", avatarMode = mode, onAvatarModeChange = { mode = it }, onLiveCameraClick = onOpenVoice, onShareScreenClick = onOpenVoice, onMemoryClick = onOpenMemory, onChatClick = onOpenChat, onToolsHubClick = onOpenToolsHub, onSettingsClick = onOpenSettings, onOverlayClick = onOpenToolsHub, onStartAiClick = onOpenVoice, onMicClick = onOpenVoice, onMorningBriefClick = { onQuickPrompt("Morning Brief") }, onHeadlinesClick = onOpenToolsHub, onTasksClick = onOpenSettings) }
@androidx.compose.runtime.Composable
fun UnusedHud(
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050B10))
    ) {
        // Sci-Fi Cyber Grid Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 34.dp.toPx()
            val gridColor = Color(0xFF0E343E).copy(alpha = 0.55f)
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
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Brand & VIP / 44+ Tools Status Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xEB0A1620))
                    .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SAGOR AI",
                        color = Color(0xFF00E5FF),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "v2.8.4",
                        color = Color(0xFF8CC8DC),
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isVipActive) Color(0xFF261C0C) else Color(0xFF10242E))
                        .border(
                            1.dp,
                            if (isVipActive) Color(0xFFFFC341) else Color(0xFF00E5FF),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onToolsHubClick() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (isVipActive) "VIP ACTIVE | 44+ TOOLS" else "FREE MODE | 44+ TOOLS",
                        color = if (isVipActive) Color(0xFFFFD25A) else Color(0xFF00E5FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 2. Top Action Row: LIVE CAMERA & SHARE SCREEN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudTopActionButton(
                    icon = Icons.Rounded.Face,
                    label = "LIVE CAMERA",
                    onClick = onLiveCameraClick,
                    modifier = Modifier.weight(1f)
                )
                HudTopActionButton(
                    icon = Icons.Rounded.Share,
                    label = "SHARE SCREEN",
                    onClick = onShareScreenClick,
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. Live Transcript Box (SAGOR AI vs YOU)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xF00A1118))
                    .border(1.2.dp, Color(0xFF204A58), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "TRANSCRIPT",
                    color = Color(0xFFC3DCE6),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SAGOR AI",
                        color = Color(0xFF00E5FF),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "YOU",
                        color = Color(0xFF9EBBC6),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = aiTranscript.ifBlank { "আসসালামু আলাইকুম! কথা বলতে START AI চাপুন বা নিচে টুলস খুলুন।" },
                    color = Color(0xFFEBF8FC),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (userTranscript.isNotBlank()) {
                    Text(
                        text = userTranscript,
                        color = Color(0xFF8CE1FA),
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            // 4. Segmented Toggle Pill: Orb | Female | Male
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                AvatarModeTogglePill(
                    selectedMode = avatarMode,
                    onModeSelected = onAvatarModeChange
                )
            }

            // 5. Center Circuit Hub: Left 4 Neon HUD Buttons + Glowing Circuit Traces + Right Hologram Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
            ) {
                // Neon Circuit Lines connecting Left Buttons to Right Hologram Circle
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftEnd = size.width * 0.41f
                    val elbowX = size.width * 0.49f
                    val targetX = size.width * 0.56f
                    val colors = listOf(
                        Color(0xFF00E5FF),
                        Color(0xFFFF9128),
                        Color(0xFF23EB87),
                        Color(0xFFC8D7E1)
                    )
                    val startYs = listOf(0.13f, 0.38f, 0.63f, 0.88f)
                    val endYs = listOf(0.32f, 0.44f, 0.56f, 0.68f)

                    for (i in 0 until 4) {
                        val sy = size.height * startYs[i]
                        val ey = size.height * endYs[i]
                        val path = Path().apply {
                            moveTo(leftEnd, sy)
                            lineTo(elbowX, sy)
                            lineTo(targetX, ey)
                        }
                        drawPath(
                            path = path,
                            color = colors[i].copy(alpha = 0.28f),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = path,
                            color = colors[i],
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Left 4 Stacked Chamfered HUD Buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    HudCircuitButton(
                        icon = Icons.Rounded.Star,
                        label = "MEMORY",
                        accentColor = Color(0xFF00E5FF),
                        onClick = onMemoryClick
                    )
                    HudCircuitButton(
                        icon = Icons.Rounded.Email,
                        label = "CHAT",
                        accentColor = Color(0xFFFF9128),
                        onClick = onChatClick
                    )
                    HudCircuitButton(
                        icon = Icons.Rounded.Menu,
                        label = "TOOLS",
                        accentColor = Color(0xFF23EB87),
                        onClick = onToolsHubClick
                    )
                    HudCircuitButton(
                        icon = Icons.Rounded.Settings,
                        label = "SETTING",
                        accentColor = Color(0xFFC8D7E1),
                        onClick = onSettingsClick
                    )
                }

                // Right Circular Holographic Avatar (Orb / Female / Male)
                HolographicAvatarCore(
                    mode = avatarMode,
                    isSpeaking = isSpeaking,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(214.dp)
                )
            }

            // 6. Action Bar Below Hologram: Overlay + START AI + Mic
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0C221C))
                        .border(1.5.dp, Color(0xFF23EB87), CircleShape)
                        .clickable { onOverlayClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Floating Overlay",
                        tint = Color(0xFF23EB87),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Row(
                    modifier = Modifier
                        .clip(CutCornerShape(12.dp))
                        .background(if (isListening) Color(0xFF103848) else Color(0xFF0A1C26))
                        .border(1.8.dp, Color(0xFF00E5FF), CutCornerShape(12.dp))
                        .clickable { onStartAiClick() }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isListening) Color(0xFF23EB87) else Color(0xFF00E5FF))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isListening) "LISTENING..." else "START AI",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0C1C24))
                        .border(1.5.dp, Color(0xFF237382), CircleShape)
                        .clickable { onMicClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Voice Mic",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // 7. Morning Brief Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF10221C))
                    .border(1.2.dp, Color(0xFF2D7355), CircleShape)
                    .clickable { onMorningBriefClick() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Morning Brief",
                    tint = Color(0xFFFFC337),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Morning Brief",
                    color = Color(0xFFEBF8F2),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // 8. Bottom Dual Cards: TODAY HEADLINES (Broadcast Offer) & TODAY TASKS (VIP Sync & Tools)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudBottomInfoCard(
                    title = "TODAY HEADLINES",
                    subtitle = broadcastBannerText.ifBlank { "৪৪+ এআই ও পিডিএফ টুলস চালু আছে" },
                    accentColor = Color(0xFF00E5FF),
                    showProgress = false,
                    onClick = onHeadlinesClick,
                    modifier = Modifier.weight(1f)
                )
                HudBottomInfoCard(
                    title = "TODAY TASKS",
                    subtitle = todayTasksSummary.ifBlank { "VIP অটো-সিঙ্ক ও ব্যাকআপ সক্রিয়" },
                    accentColor = Color(0xFF00E5FF),
                    showProgress = true,
                    onClick = onTasksClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HudTopActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CutCornerShape(12.dp))
            .background(Color(0xF00B171F))
            .border(1.2.dp, Color(0xFF235F6E), CutCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color(0xFFDCF0F8),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = Color(0xFFEBF8FC),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
private fun HudCircuitButton(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val shape = CutCornerShape(topEnd = 14.dp, bottomEnd = 14.dp, topStart = 6.dp, bottomStart = 6.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(Color(0xF20B161E))
            .border(1.4.dp, accentColor.copy(alpha = 0.85f), shape)
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF081218))
                    .border(1.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
        Box(
            modifier = Modifier
                .size(7.dp)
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
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF20B121A))
            .border(1.2.dp, Color(0xFF224855), RoundedCornerShape(18.dp))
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
                color = Color(0xFFEBF8FC),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF18242E)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = title,
                    tint = Color(0xFFBED7E1),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        if (showProgress) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF182630))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
        Text(
            text = subtitle,
            color = Color(0xFF9BB9C3),
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
