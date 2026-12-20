package com.rajiya.ai.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.hardware.camera2.*
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.rajiya.ai.ai.GeminiLiveService
import com.rajiya.ai.state.RajiyaUiState
import com.rajiya.ai.ui.components.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun VoiceScreen(
    uiState: RajiyaUiState,
    onStartLiveSession: () -> Unit,
    onStopLiveSession: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onToggleTranslatorMode: () -> Unit = {},
    onSelectTranslatorLang: (String) -> Unit = {},
    onToggleAutoReadNotif: () -> Unit = {},
    onToggleWakeWord: () -> Unit = {},
    onInterruptSpeaking: () -> Unit,
    onClearError: () -> Unit,
    onAppBackgrounded: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(AvatarHologramMode.FEMALE) }
    var isCameraActive by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraStatusText by remember { mutableStateOf("") }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isCameraActive = true
            cameraStatusText = "ক্যামেরা চালু হয়েছে — সাগর এখন সরাসরি দেখছে!"
            onStartLiveSession()
        } else {
            isCameraActive = false
            cameraStatusText = "ক্যামেরার পারমিশন দেওয়া হয়নি।"
        }
    }

    // Stream compressed live JPEG frames every ~1.2s directly to active GeminiLiveService
    LaunchedEffect(isCameraActive, textureViewRef) {
        while (isCameraActive) {
            val tv = textureViewRef
            val service = GeminiLiveService.activeInstance
            if (tv != null && tv.isAvailable && service != null && service.isReadyForVideo()) {
                val bmp = try { tv.bitmap } catch (_: Exception) { null }
                if (bmp != null) {
                    val jpegBytes = withContext(Dispatchers.Default) {
                        val maxSide = 512f
                        val scale = (maxSide / maxOf(bmp.width, bmp.height)).coerceAtMost(1f)
                        val scaled = if (scale < 1f) {
                            Bitmap.createScaledBitmap(
                                bmp,
                                (bmp.width * scale).toInt().coerceAtLeast(1),
                                (bmp.height * scale).toInt().coerceAtLeast(1),
                                true
                            )
                        } else bmp
                        val out = ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                        if (scaled !== bmp) scaled.recycle()
                        bmp.recycle()
                        out.toByteArray()
                    }
                    if (jpegBytes.isNotEmpty()) {
                        service.sendVideoFrame(jpegBytes)
                        cameraStatusText = "লাইভ ভিশন সক্রিয় — সাগর সরাসরি দেখছে"
                    }
                }
            }
            delay(1200L)
        }
    }

    val cyan = Color(0xFF1FE8F2)
    val gold = Color(0xFFFF8C24)
    val green = Color(0xFF1FE885)
    val red = Color(0xFFFF5252)
    val card = Color(0xEE071218)
    val live = uiState.voiceAudioLevel > 0.04f || uiState.voiceOutputTranscript.isNotBlank()

    Box(Modifier.fillMaxSize().background(Color(0xFF04090C))) {
        Canvas(Modifier.fillMaxSize()) {
            val s = 32.dp.toPx()
            val g = Color(0xFF0A2E33).copy(alpha = 0.55f)
            var x = 0f; while (x <= size.width) { drawLine(g, Offset(x, 0f), Offset(x, size.height), 1f); x += s }
            var y = 0f; while (y <= size.height) { drawLine(g, Offset(0f, y), Offset(size.width, y), 1f); y += s }
        }

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(card)
                    .border(1.2.dp, cyan.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(cyan.copy(alpha = 0.14f))
                            .border(1.dp, cyan, RoundedCornerShape(8.dp))
                            .clickable {
                                isCameraActive = false
                                onBack()
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text("< BACK", color = cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("SAGOR AI • LIVE", color = cyan, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isCameraActive || live) red.copy(alpha = 0.2f) else cyan.copy(alpha = 0.12f))
                        .border(1.dp, if (isCameraActive || live) red else cyan, RoundedCornerShape(20.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (isCameraActive) "● CAM LIVE" else if (live) "● LIVE TALK" else "● READY",
                        color = if (isCameraActive || live) red else cyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // LIVE CAMERA & SHARE SCREEN Row
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CutCornerShape(10.dp))
                        .background(if (isCameraActive) Color(0xFF0A3224) else card)
                        .border(1.2.dp, if (isCameraActive) green else cyan.copy(alpha = 0.6f), CutCornerShape(10.dp))
                        .clickable {
                            if (isCameraActive) {
                                isCameraActive = false
                                cameraStatusText = ""
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    isCameraActive = true
                                    cameraStatusText = "ক্যামেরা চালু হচ্ছে..."
                                    onStartLiveSession()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isCameraActive) "● STOP CAMERA" else "LIVE CAMERA",
                        color = if (isCameraActive) green else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
                Box(
                    Modifier
                        .weight(1f)
                        .clip(CutCornerShape(10.dp))
                        .background(card)
                        .border(1.2.dp, cyan.copy(alpha = 0.6f), CutCornerShape(10.dp))
                        .clickable { onToggleScreenShare() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("SHARE SCREEN", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                }
            }

            // Live Transcript Card
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(card)
                    .border(1.dp, cyan.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text("LIVE TRANSCRIPT", color = Color(0xFFB0BEC5), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(
                    "SAGOR AI: " + uiState.voiceOutputTranscript.ifBlank { "আসসালামু আলাইকুম! সাগর এআই লাইভ প্রস্তুত, কথা বলুন..." },
                    color = Color.White,
                    fontSize = 13.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                if (uiState.voiceInputTranscript.isNotBlank()) {
                    Text("YOU: " + uiState.voiceInputTranscript, color = gold, fontSize = 12.sp, maxLines = 2)
                }
                if (cameraStatusText.isNotBlank()) {
                    Text(cameraStatusText, color = green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Live Camera Preview (shown cleanly when LIVE CAMERA is ON)
            if (isCameraActive) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.5.dp, green.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                ) {
                    LiveCamera2Preview(
                        context = context,
                        useFrontCamera = useFrontCamera,
                        onTextureReady = { textureViewRef = it },
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xBB050E12))
                            .border(1.dp, cyan, RoundedCornerShape(50))
                            .clickable { useFrontCamera = !useFrontCamera }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (useFrontCamera) "BACK CAM" else "FRONT CAM",
                            color = cyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xBB061A12))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("● LIVE VISION ON", color = green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Avatar Mode Toggle
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                AvatarModeTogglePill(mode, { mode = it })
            }

            // Center Circuit HUD (Connected Glowing Neon Lines + Left Buttons + Right Hologram Avatar)
            Box(Modifier.fillMaxWidth().height(228.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val leftEnd = size.width * 0.405f
                    val avatarRadius = 96.dp.toPx()
                    val targetX = size.width - avatarRadius - avatarRadius - 4.dp.toPx()
                    val elbowX = leftEnd + (targetX - leftEnd) * 0.44f
                    val colors = listOf(gold, green, cyan, Color(0xFFBFCED6))
                    val btnHalf = 23.dp.toPx()
                    val step = (size.height - 46.dp.toPx()) / 3f
                    val startYs = List(4) { i -> btnHalf + i * step }
                    val endYs = listOf(size.height * 0.34f, size.height * 0.44f, size.height * 0.56f, size.height * 0.66f)
                    for (i in 0 until 4) {
                        val path = Path().apply {
                            moveTo(leftEnd, startYs[i])
                            lineTo(elbowX, startYs[i])
                            lineTo(targetX, endYs[i])
                        }
                        drawPath(path, colors[i].copy(alpha = 0.25f), style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(path, colors[i], style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawCircle(colors[i], radius = 3.dp.toPx(), center = Offset(targetX, endYs[i]))
                    }
                }

                Column(
                    Modifier.fillMaxWidth(0.415f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(
                        Triple("CHAT", gold, onOpenChat),
                        Triple("TRANSLATE", green, onToggleTranslatorMode),
                        Triple("STOP VOICE", cyan, onInterruptSpeaking),
                        Triple("SETTING", Color(0xFFBFCED6), onOpenSettings)
                    ).forEach { (lbl, col, fn) ->
                        val shape = CutCornerShape(topEnd = 12.dp, bottomEnd = 12.dp, topStart = 5.dp, bottomStart = 5.dp)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(shape)
                                .background(col.copy(alpha = 0.12f))
                                .border(1.3.dp, col.copy(alpha = 0.85f), shape)
                                .clickable { fn() }
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(lbl, color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Box(Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                        }
                    }
                }

                HolographicAvatarCore(
                    mode = mode,
                    isSpeaking = live,
                    modifier = Modifier.align(Alignment.CenterEnd).size(204.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            // Bottom Action Bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(card)
                    .border(1.2.dp, cyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (live) green.copy(alpha = 0.22f) else cyan.copy(alpha = 0.22f))
                        .border(1.2.dp, if (live) green else cyan, RoundedCornerShape(12.dp))
                        .clickable { onStartLiveSession() }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        if (live) "● MIC LISTENING" else "● START TALK",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(red.copy(alpha = 0.22f))
                        .border(1.2.dp, red, RoundedCornerShape(12.dp))
                        .clickable {
                            isCameraActive = false
                            cameraStatusText = ""
                            onStopLiveSession()
                        }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text("END CALL", color = red, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun LiveCamera2Preview(
    context: Context,
    useFrontCamera: Boolean,
    onTextureReady: (TextureView?) -> Unit,
    modifier: Modifier = Modifier
) {
    val bgThread = remember { HandlerThread("SagorCam2").apply { start() } }
    val bgHandler = remember { Handler(bgThread.looper) }
    var activeDevice by remember { mutableStateOf<CameraDevice?>(null) }
    var activeSession by remember { mutableStateOf<CameraCaptureSession?>(null) }
    var tvInstance by remember { mutableStateOf<TextureView?>(null) }

    fun closeCamera() {
        try { activeSession?.close() } catch (_: Exception) {}
        activeSession = null
        try { activeDevice?.close() } catch (_: Exception) {}
        activeDevice = null
    }

    fun openCamera(tv: TextureView) {
        val st = tv.surfaceTexture ?: return
        closeCamera()
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        val wantedFacing = if (useFrontCamera) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
        val camId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == wantedFacing
        } ?: cm.cameraIdList.firstOrNull() ?: return

        st.setDefaultBufferSize(640, 480)
        val surface = Surface(st)
        try {
            cm.openCamera(camId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    activeDevice = camera
                    try {
                        val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(surface)
                        }
                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(listOf(surface), object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                activeSession = session
                                try {
                                    session.setRepeatingRequest(req.build(), null, bgHandler)
                                } catch (_: Exception) {}
                            }
                            override fun onConfigureFailed(session: CameraCaptureSession) {}
                        }, bgHandler)
                    } catch (_: Exception) {}
                }
                override fun onDisconnected(camera: CameraDevice) { camera.close() }
                override fun onError(camera: CameraDevice, error: Int) { camera.close() }
            }, bgHandler)
        } catch (_: Exception) {}
    }

    LaunchedEffect(useFrontCamera, tvInstance) {
        val tv = tvInstance
        if (tv != null && tv.isAvailable) {
            openCamera(tv)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onTextureReady(null)
            closeCamera()
            try { bgThread.quitSafely() } catch (_: Exception) {}
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        tvInstance = this@apply
                        onTextureReady(this@apply)
                        openCamera(this@apply)
                    }
                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        onTextureReady(null)
                        closeCamera()
                        return true
                    }
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        },
        modifier = modifier
    )
}