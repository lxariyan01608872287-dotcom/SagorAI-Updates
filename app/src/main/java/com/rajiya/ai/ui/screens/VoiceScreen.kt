package com.rajiya.ai.ui.screens
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.rajiya.ai.state.RajiyaUiState
import com.rajiya.ai.ui.components.*

@Composable
fun VoiceScreen(uiState: RajiyaUiState, onStartLiveSession: () -> Unit, onStopLiveSession: () -> Unit, onToggleScreenShare: () -> Unit, onToggleTranslatorMode: () -> Unit = {}, onSelectTranslatorLang: (String) -> Unit = {}, onToggleAutoReadNotif: () -> Unit = {}, onToggleWakeWord: () -> Unit = {}, onInterruptSpeaking: () -> Unit, onClearError: () -> Unit, onAppBackgrounded: () -> Unit, onOpenChat: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(AvatarHologramMode.FEMALE) }
    val cyan = Color(0xFF00E5FF); val gold = Color(0xFFFFB74D); val green = Color(0xFF00E676); val red = Color(0xFFFF5252); val card = Color(0xFF08141E).copy(alpha = 0.88f)
    val live = uiState.isListening || uiState.isSpeaking
    Box(Modifier.fillMaxSize().background(Color(0xFF050B10))) {
        Canvas(Modifier.fillMaxSize()) {
            val s = 34.dp.toPx(); val g = Color(0xFF0E343E).copy(alpha = 0.55f)
            var x = 0f; while (x <= size.width) { drawLine(g, Offset(x, 0f), Offset(x, size.height), 1f); x += s }
            var y = 0f; while (y <= size.height) { drawLine(g, Offset(0f, y), Offset(size.width, y), 1f); y += s }
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(card).border(1.2.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(cyan.copy(alpha = 0.14f)).border(1.dp, cyan, RoundedCornerShape(8.dp)).clickable { onBack() }.padding(horizontal = 9.dp, vertical = 5.dp)) { Text("< BACK", color = cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    Text("SAGOR AI • LIVE", color = cyan, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (live) red.copy(alpha = 0.2f) else cyan.copy(alpha = 0.12f)).border(1.dp, if (live) red else cyan, RoundedCornerShape(20.dp)).padding(horizontal = 9.dp, vertical = 4.dp)) {
                    Text(if (live) "● LIVE TALK" else "● READY", color = if (live) red else cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(card).border(1.dp, cyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp)).clickable { onStartLiveSession() }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text("LIVE CAMERA", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(card).border(1.dp, cyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp)).clickable { onToggleScreenShare() }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text("SHARE SCREEN", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(card).border(1.dp, cyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("LIVE TRANSCRIPT", color = Color(0xFFB0BEC5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("SAGOR AI: " + uiState.aiResponse.ifBlank { "আসসালামু আলাইকুম! সাগর এআই লাইভ প্রস্তুত, কথা বলুন..." }, color = Color.White, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (uiState.transcribedText.isNotBlank()) { Text("YOU: " + uiState.transcribedText, color = gold, fontSize = 12.sp, maxLines = 2) }
            }
            Row(Modifier.align(Alignment.End).clip(RoundedCornerShape(12.dp)).background(card).border(1.dp, cyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                AvatarHologramMode.values().forEach { m ->
                    val sel = mode == m
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(if (sel) cyan.copy(alpha = 0.18f) else Color.Transparent).border(if (sel) 1.dp else 0.dp, if (sel) gold else Color.Transparent, RoundedCornerShape(8.dp)).clickable { mode = m }.padding(horizontal = 12.dp, vertical = 5.dp)) {
                        Text(m.label, color = if (sel) Color.White else Color(0xFF90A4AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(0.42f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Triple("CHAT", gold, onOpenChat), Triple("TRANSLATE", green, onToggleTranslatorMode), Triple("STOP VOICE", cyan, onInterruptSpeaking), Triple("SETTING", Color(0xFFB0BEC5), onOpenSettings)).forEach { (lbl, col, fn) ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(card).border(1.dp, col.copy(alpha = 0.7f), RoundedCornerShape(10.dp)).clickable { fn() }.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(lbl, color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold); Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                        }
                    }
                }
                Box(Modifier.weight(0.58f), contentAlignment = Alignment.Center) { HolographicAvatarHUD(mode, uiState.isSpeaking, uiState.isListening, size = 200.dp) }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(card).border(1.2.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp)).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(if (live) green.copy(alpha = 0.22f) else cyan.copy(alpha = 0.22f)).border(1.2.dp, if (live) green else cyan, RoundedCornerShape(12.dp)).clickable { onStartLiveSession() }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(if (live) "● MIC LISTENING" else "● START TALK", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(red.copy(alpha = 0.22f)).border(1.2.dp, red, RoundedCornerShape(12.dp)).clickable { onStopLiveSession() }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("END CALL", color = red, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
