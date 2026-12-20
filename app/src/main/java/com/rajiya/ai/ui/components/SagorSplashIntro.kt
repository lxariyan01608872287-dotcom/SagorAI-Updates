package com.rajiya.ai.ui.components
import android.media.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.rajiya.ai.R
import kotlinx.coroutines.*
import kotlin.math.*

@Composable
fun SagorSplashIntro(onDone: () -> Unit) {
    val alpha = remember { Animatable(1f) }
    val scale = remember { Animatable(0.75f) }
    val shake = remember { Animatable(0f) }
    val flash = remember { Animatable(0.65f) }
    LaunchedEffect(Unit) {
        launch(Dispatchers.Default) { playDarkIntroSound() }
        launch { flash.animateTo(0f, tween(550)) }
        launch { scale.animateTo(1.06f, tween(1300, easing = FastOutSlowInEasing)) }
        repeat(6) { shake.animateTo(if (it % 2 == 0) 9f else -9f, tween(45)) }
        shake.animateTo(0f, tween(90))
        delay(2100)
        alpha.animateTo(0f, tween(480))
        onDone()
    }
    Box(Modifier.fillMaxSize().alpha(alpha.value).background(Color.Black).offset(x = shake.value.dp), Alignment.Center) {
        Box(Modifier.fillMaxSize().alpha(flash.value).background(Color(0xFF00E5FF)))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(210.dp).scale(scale.value).border(2.dp, Color(0xFF00E5FF), CircleShape).padding(6.dp).clip(CircleShape), Alignment.Center) {
                Image(painterResource(R.drawable.holo_female), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Spacer(Modifier.height(26.dp))
            Text("SAGOR AI", color = Color(0xFF4DD0E1), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
            Spacer(Modifier.height(6.dp))
            Text("INITIALIZING...", color = Color(0xFF90CAF9), fontSize = 12.sp, letterSpacing = 3.sp)
        }
    }
}

private fun playDarkIntroSound() {
    runCatching {
        val sr = 22050; val n = (sr * 2.4).toInt(); val buf = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sr
            val env = min(1.0, t / 0.08) * max(0.0, 1.0 - t / 2.4)
            val freq = 118.0 * 28.0.div(118.0).pow(min(1.0, t / 1.2))
            val s = 0.5 * sin(2 * PI * freq * t) + 0.3 * sin(2 * PI * 41.0 * t) + 0.2 * sin(2 * PI * 61.5 * t)
            buf[i] = (s * env * 24000).toInt().coerceIn(-32768, 32767).toShort()
        }
        val at = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(buf.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
        at.write(buf, 0, buf.size); at.play(); Thread.sleep(2450); at.release()
    }
}
