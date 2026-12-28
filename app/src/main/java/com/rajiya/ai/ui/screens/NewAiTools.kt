package com.rajiya.ai.ui.screens

import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.rajiya.ai.ui.theme.ArcCyan
import com.rajiya.ai.ui.theme.EmeraldReady
import com.rajiya.ai.ui.theme.HudSurface
import com.rajiya.ai.ui.theme.InkPrimary
import com.rajiya.ai.ui.theme.InkSecondary
import com.rajiya.ai.ui.theme.VoidBlack

private val GoldAccent = Color(0xFFFFCC40)

@Composable
fun NewAiToolsSection(
    onOpenChatWithPrompt: (String) -> Unit
) {
    var activeTool by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = HudSurface,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "✨ NEW AI TOOLS (2026)",
                    color = GoldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "5 LIVE",
                    color = EmeraldReady,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAiChip("🌐 Live Translate", Modifier.weight(1f)) { activeTool = "translate" }
                QuickAiChip("🎙 Live Dictation", Modifier.weight(1f)) { activeTool = "dictation" }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAiChip("🎨 Poster Studio", Modifier.weight(1f)) { activeTool = "poster" }
                QuickAiChip("🛠 Code Fixer", Modifier.weight(1f)) { activeTool = "codefix" }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { activeTool = "preview" },
                shape = RoundedCornerShape(10.dp),
                color = ArcCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "⚡ Interactive HTML / App Live Preview",
                    color = ArcCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }

    when (activeTool) {
        "translate" -> PromptToolDialog(
            title = "🌐 Live Translate (70+ Languages)",
            hint = "যেকোনো বাংলা বা ইংরেজি লেখা লিখুন...",
            actionLabel = "Translate in Chat",
            onDismiss = { activeTool = null },
            onSubmit = { text ->
                onOpenChatWithPrompt("Translate this naturally between Bangla and English (or detect target language): $text")
                activeTool = null
            }
        )
        "dictation" -> PromptToolDialog(
            title = "🎙 Live Dictation & Smart Notes",
            hint = "রাফ নোট বা ভয়েস-টু-টেক্সট লেখা পেস্ট করুন...",
            actionLabel = "Polish & Format",
            onDismiss = { activeTool = null },
            onSubmit = { text ->
                onOpenChatWithPrompt("Clean up, fix grammar, and format this dictated note cleanly: $text")
                activeTool = null
            }
        )
        "poster" -> PromptToolDialog(
            title = "🎨 AI Poster & Social Ad Studio",
            hint = "পোস্টারের বিষয় বা অফার লিখুন...",
            actionLabel = "Create Poster Copy",
            onDismiss = { activeTool = null },
            onSubmit = { text ->
                onOpenChatWithPrompt("Create a bold, high-converting social media poster caption, headline, and visual prompt for: $text")
                activeTool = null
            }
        )
        "codefix" -> PromptToolDialog(
            title = "🛠 Code Fixer & Bug Review",
            hint = "যেকোনো কোড পেস্ট করুন...",
            actionLabel = "Scan & Fix Bugs",
            onDismiss = { activeTool = null },
            onSubmit = { text ->
                onOpenChatWithPrompt("Review this code carefully, find every bug, and return the clean fixed code:\n```\n$text\n```")
                activeTool = null
            }
        )
        "preview" -> HtmlLivePreviewDialog(onDismiss = { activeTool = null })
    }
}

@Composable
private fun QuickAiChip(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = VoidBlack.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, ArcCyan.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            color = InkPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun PromptToolDialog(
    title: String,
    hint: String,
    actionLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudSurface,
        title = { Text(title, color = ArcCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(hint, color = InkSecondary, fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ArcCyan,
                    unfocusedBorderColor = InkSecondary.copy(alpha = 0.4f),
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { if (input.isNotBlank()) onSubmit(input.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = ArcCyan, contentColor = VoidBlack)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = InkSecondary) }
        }
    )
}

@Composable
private fun HtmlLivePreviewDialog(onDismiss: () -> Unit) {
    var html by remember {
        mutableStateOf(
            "<html><body style='background:#070b14;color:#00e5ff;font-family:sans-serif;text-align:center;padding:28px;'><h2>SAGOR AI</h2><p style='color:#ffcc40'>Interactive HTML Live Preview Ready!</p></body></html>"
        )
    }
    var runTick by remember { mutableStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HudSurface,
        title = { Text("⚡ Live HTML Preview", color = GoldAccent, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = html,
                    onValueChange = { html = it },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = InkSecondary.copy(alpha = 0.4f),
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        if (runTick >= 0) {
                            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                        }
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { runTick++ },
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = VoidBlack)
            ) {
                Text("Run", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = InkSecondary) }
        }
    )
}
