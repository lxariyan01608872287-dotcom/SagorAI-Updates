package com.rajiya.ai.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajiya.ai.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

@Composable
fun SagorSplashIntro(onDone: () -> Unit) {
    val alpha = remember { Animatable(1f) }
    val scale = remember { Animatable(0.75f) }
    val shake = remember { Animatable(0f) }
    val flash = remember { Animatable(0.65f) }

    LaunchedEffect(Unit) {
        launch(Dispatchers.IO) { playAudibleSciFiIntroSound() }
        launch { flash.animateTo(0f, tween(550)) }
        launch { scale.animateTo(1.06f, tween(1300, easing = FastOutSlowInEasing)) }
        repeat(6) { shake.animateTo(if (it % 2 == 0) 8f else -8f, tween(45)) }
        shake.animateTo(0f, tween(90))
        delay(2200)
        alpha.animateTo(0f, tween(480))
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .alpha(alpha.value)
            .background(Color(0xFF04090C))
            .offset(x = shake.value.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .alpha(flash.value)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF1FE8F2), Color(0xFF005566), Color.Transparent)
                    )
                )
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(214.dp)
                    .scale(scale.value)
                    .border(2.dp, Color(0xFF1FE8F2), CircleShape)
                    .padding(6.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painterResource(R.drawable.holo_female),
                    contentDescription = "SAGOR AI",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                "SAGOR AI",
                color = Color(0xFF28E8F2),
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 5.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "INITIALIZING...",
                color = Color(0xFF9EDAE6),
                fontSize = 12.sp,
                letterSpacing = 3.sp
            )
        }
    }
}

/**
 * Generates a bright, loud, phone-speaker-friendly futuristic sci-fi boot sound.
 * Uses audible mid/high harmonics (220Hz - 1320Hz) instead of silent sub-bass (<60Hz).
 */
private fun playAudibleSciFiIntroSound() {
    runCatching {
        val sr = 44100
        val durationSec = 2.3
        val n = (sr * durationSec).toInt()
        val buf = ShortArray(n)

        for (i in 0 until n) {
            val t = i.toDouble() / sr

            // Fast attack, smooth cinematic tail
            val masterEnv = min(1.0, t / 0.04) * exp(-max(0.0, t - 0.35) * 1.45)

            // 1. Punchy mid-range power-up sweep (220 Hz -> 880 Hz) clearly audible on any phone speaker
            val sweepFreq = 220.0 * (4.0).pow(min(1.0, t / 0.65))
            val sweepEnv = min(1.0, t / 0.03) * exp(-t * 2.1)
            val sweep = sin(2.0 * PI * sweepFreq * t) * 0.42 * sweepEnv

            // 2. Warm futuristic chord (A3=220Hz, E4=330Hz, A4=440Hz, C#5=554.37Hz)
            val chord = (
                sin(2.0 * PI * 220.0 * t) * 0.22 +
                sin(2.0 * PI * 330.0 * t) * 0.22 +
                sin(2.0 * PI * 440.0 * t) * 0.24 +
                sin(2.0 * PI * 554.37 * t) * 0.16
            ) * masterEnv

            // 3. Crisp bright activation chime starting at 0.42s (880Hz + 1320Hz)
            val chimeT = t - 0.42
            val chime = if (chimeT > 0.0) {
                val cEnv = min(1.0, chimeT / 0.015) * exp(-chimeT * 3.1)
                (sin(2.0 * PI * 880.0 * chimeT) * 0.28 +
                 sin(2.0 * PI * 1318.5 * chimeT) * 0.18) * cEnv
            } else {
                0.0
            }

            // 4. Subtle second sparkle tone at 0.72s (1046.5Hz C6-ish shimmer)
            val sparkT = t - 0.72
            val spark = if (sparkT > 0.0) {
                val sEnv = min(1.0, sparkT / 0.02) * exp(-sparkT * 2.8)
                sin(2.0 * PI * 1174.66 * sparkT) * 0.20 * sEnv
            } else {
                0.0
            }

            val mixed = (sweep + chord + chime + spark).coerceIn(-0.98, 0.98)
            buf[i] = (mixed * 32000.0).toInt().coerceIn(-32768, 32767).toShort()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sr)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buf.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.setVolume(AudioTrack.getMaxVolume())
        track.write(buf, 0, buf.size)
        track.play()
        Thread.sleep((durationSec * 1000).toLong() + 120L)
        track.stop()
        track.release()
    }
}