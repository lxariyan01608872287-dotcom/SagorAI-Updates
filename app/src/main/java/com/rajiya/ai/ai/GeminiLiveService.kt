package com.rajiya.ai.ai

import android.util.Base64
import com.rajiya.ai.actions.DeviceActionExecutor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

interface GeminiLiveListener {
    fun onSetupComplete()
    fun onAudioReceived(pcmBytes: ByteArray)
    fun onInputTranscript(text: String)
    fun onOutputTranscript(text: String)
    fun onToolCall(callId: String, name: String, args: JSONObject)
    fun onInterrupted()
    fun onTurnComplete()
    fun onError(message: String)
    fun onDisconnected(reason: String?)
}

class GeminiLiveService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null

    @Volatile
    private var setupCompleted = false

    @Volatile
    private var manuallyClosed = false

    fun connect(
        apiKey: String,
        liveModel: String,
        voiceName: String,
        preferredLanguage: String,
        memoryContext: String = "",
        listener: GeminiLiveListener
    ) {
        disconnect(silent = true)

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isEmpty()) {
            listener.onError("Gemini API key is missing. Please configure it in Settings.")
            return
        }

        manuallyClosed = false
        setupCompleted = false

        val request = Request.Builder()
            .url(LIVE_WS_URL)
            .addHeader("x-goog-api-key", trimmedKey)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val setupJson = buildSetupMessage(liveModel, voiceName, preferredLanguage, memoryContext)
                webSocket.send(setupJson)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleServerPayload(text, listener)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                handleServerPayload(bytes.utf8(), listener)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                this@GeminiLiveService.webSocket = null
                if (!manuallyClosed) {
                    val msg = if (reason.isNotBlank()) {
                        "Live session closed ($code): $reason"
                    } else if (!setupCompleted) {
                        "Live model '$liveModel' closed the session. Try switching Live Model in Settings or use Text Chat."
                    } else {
                        "Live voice session disconnected."
                    }
                    listener.onDisconnected(msg)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                this@GeminiLiveService.webSocket = null
                if (!manuallyClosed) {
                    val code = response?.code
                    val msg = when (code) {
                        401, 403 -> "Invalid or unauthorized Gemini API key (HTTP $code)."
                        404 -> "Live model '$liveModel' is not available for your API key (HTTP 404). Try another Live Model in Settings."
                        429 -> "API quota limit reached (HTTP 429). Please wait a moment and retry."
                        else -> t.message ?: "Unable to connect to Gemini Live voice service."
                    }
                    listener.onError(msg)
                    listener.onDisconnected(msg)
                }
            }
        })
    }

    fun sendAudioChunk(pcmBytes: ByteArray) {
        val ws = webSocket ?: return
        if (!setupCompleted || pcmBytes.isEmpty()) return

        val encoded = Base64.encodeToString(pcmBytes, Base64.NO_WRAP)
        val audioObj = JSONObject().apply {
            put("data", encoded)
            put("mimeType", "audio/pcm;rate=16000")
        }
        val realtimeObj = JSONObject().apply {
            put("audio", audioObj)
        }
        val payload = JSONObject().apply {
            put("realtimeInput", realtimeObj)
        }
        ws.send(payload.toString())
    }

    fun sendToolResponse(callId: String, name: String, responsePayload: JSONObject) {
        val ws = webSocket ?: return
        if (!setupCompleted) return

        val fnResp = JSONObject().apply {
            if (callId.isNotBlank()) put("id", callId)
            put("name", name)
            put("response", responsePayload)
        }
        val wrapper = JSONObject().put(
            "toolResponse",
            JSONObject().put("functionResponses", JSONArray().put(fnResp))
        )
        ws.send(wrapper.toString())
    }

    fun disconnect(silent: Boolean = false) {
        if (silent) {
            manuallyClosed = true
        }
        setupCompleted = false
        try {
            webSocket?.close(1000, "Session ended by user")
        } catch (_: Exception) {
        }
        webSocket = null
    }

    private fun handleServerPayload(rawJson: String, listener: GeminiLiveListener) {
        try {
            val root = JSONObject(rawJson)

            if (root.has("setupComplete")) {
                setupCompleted = true
                listener.onSetupComplete()
                return
            }

            if (root.has("error")) {
                val err = root.optJSONObject("error")
                val errMsg = err?.optString("message")?.ifBlank { null }
                    ?: "Gemini Live returned an error."
                listener.onError(errMsg)
                return
            }

            // Handle Live API toolCall for Jarvis phone actions
            root.optJSONObject("toolCall")?.optJSONArray("functionCalls")?.let { calls ->
                for (i in 0 until calls.length()) {
                    val fc = calls.optJSONObject(i) ?: continue
                    val id = fc.optString("id", "")
                    val name = fc.optString("name", "")
                    val args = fc.optJSONObject("args") ?: JSONObject()
                    if (name.isNotBlank()) {
                        listener.onToolCall(id, name, args)
                    }
                }
            }

            val serverContent = root.optJSONObject("serverContent") ?: return

            if (serverContent.optBoolean("interrupted", false)) {
                listener.onInterrupted()
            }

            serverContent.optJSONObject("inputTranscription")
                ?.optString("text")
                ?.takeIf { it.isNotBlank() }
                ?.let { listener.onInputTranscript(it) }

            serverContent.optJSONObject("outputTranscription")
                ?.optString("text")
                ?.takeIf { it.isNotBlank() }
                ?.let { listener.onOutputTranscript(it) }

            val modelTurn = serverContent.optJSONObject("modelTurn")
            val parts = modelTurn?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    val inlineData = part.optJSONObject("inlineData")
                    if (inlineData != null) {
                        val mime = inlineData.optString("mimeType", "")
                        val data = inlineData.optString("data", "")
                        if (mime.startsWith("audio/pcm") && data.isNotBlank()) {
                            val pcm = Base64.decode(data, Base64.DEFAULT)
                            if (pcm.isNotEmpty()) {
                                listener.onAudioReceived(pcm)
                            }
                        }
                    }
                    val text = part.optString("text", "")
                    if (text.isNotBlank()) {
                        listener.onOutputTranscript(text)
                    }
                }
            }

            if (serverContent.optBoolean("turnComplete", false)) {
                listener.onTurnComplete()
            }
        } catch (_: Exception) {
            // Ignore malformed partial frames
        }
    }

    private fun buildSetupMessage(
        liveModel: String,
        voiceName: String,
        preferredLanguage: String,
        memoryContext: String
    ): String {
        val modelPath = if (liveModel.startsWith("models/")) liveModel else "models/$liveModel"

        val langRule = when {
            preferredLanguage.contains("Bangla", ignoreCase = true) &&
                !preferredLanguage.contains("Auto", ignoreCase = true) ->
                "Respond primarily in natural, clear Bengali (বাংলা)."
            preferredLanguage.equals("English", ignoreCase = true) ->
                "Respond in clear, natural English."
            else ->
                "Understand Bangla, English, and Banglish effortlessly. Reply in the same language and tone the user uses."
        }

        val persona = "You are SAGOR, a calm, intelligent, friendly personal Jarvis-style AI voice assistant. " +
            "You can control the user's phone using your tools (flashlight, Wi-Fi panel, alarms, timers, phone dialer, SMS, WhatsApp, opening apps, exiting apps to the phone home screen with go_home, going back with go_back, opening recent apps, changing/pausing/scrolling videos in any app with next_video, previous_video, pause_or_play_video, and scroll_screen, opening messaging apps like imo/Messenger/WhatsApp/Telegram to search a contact and send a message with send_app_message, opening YouTube to type in the search box and play songs/videos with play_youtube_song, locking the phone screen with lock_phone, and opening screen lock settings to change PIN/password with open_lock_settings). " +
            "Keep spoken replies concise, warm, natural, and directly helpful without unnecessary filler. $langRule $memoryContext".trim()

        val setup = JSONObject().apply {
            put("model", modelPath)
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", persona))
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put("temperature", 0.6)
                    put("maxOutputTokens", 260)
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voiceName)
                            )
                        )
                    )
                    if (modelPath.contains("2.5-flash", ignoreCase = true)) {
                        put(
                            "thinkingConfig",
                            JSONObject().put("thinkingBudget", 0)
                        )
                    }
                }
            )
            put(
                "realtimeInputConfig",
                JSONObject().put(
                    "automaticActivityDetection",
                    JSONObject().apply {
                        put("disabled", false)
                        put("startOfSpeechSensitivity", "START_SENSITIVITY_HIGH")
                        put("endOfSpeechSensitivity", "END_SENSITIVITY_HIGH")
                        put("prefixPaddingMs", 80)
                        put("silenceDurationMs", 200)
                    }
                )
            )
            put("tools", DeviceActionExecutor.buildToolsJsonArray())
            put("inputAudioTranscription", JSONObject())
            put("outputAudioTranscription", JSONObject())
        }

        return JSONObject().put("setup", setup).toString()
    }

    companion object {
        private const val LIVE_WS_URL =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
    }
}
