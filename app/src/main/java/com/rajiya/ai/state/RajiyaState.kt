package com.rajiya.ai.state

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rajiya.ai.actions.DeviceActionExecutor
import com.rajiya.ai.ai.ChatApiResult
import com.rajiya.ai.ai.ConnectionTestResult
import com.rajiya.ai.ai.GeminiChatService
import com.rajiya.ai.ai.GeminiConnectionService
import com.rajiya.ai.ai.GeminiLiveListener
import com.rajiya.ai.ai.GeminiLiveService
import com.rajiya.ai.audio.LiveVoiceForegroundService
import com.rajiya.ai.audio.VoiceAudioManager
import com.rajiya.ai.overlay.FloatingOrbService
import com.rajiya.ai.data.AppUpdateChecker
import com.rajiya.ai.data.AppUpdateInfo
import com.rajiya.ai.data.ChatHistoryRepository
import com.rajiya.ai.data.ChatMessage
import com.rajiya.ai.data.MemoryItem
import com.rajiya.ai.data.PersonalMemoryRepository
import com.rajiya.ai.data.RoutineItem
import com.rajiya.ai.data.ImageUtils
import com.rajiya.ai.data.LicenseCheckResult
import com.rajiya.ai.data.LicenseManager
import com.rajiya.ai.data.SecureSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AiConnectionStatus(val label: String) {
    API_KEY_REQUIRED("API KEY REQUIRED"),
    DISCONNECTED("DISCONNECTED"),
    CONNECTING("CONNECTING"),
    READY("GEMINI READY"),
    ERROR("INVALID KEY / ERROR")
}

enum class VoiceSessionState(val label: String) {
    STANDBY("STANDBY"),
    CONNECTING("CONNECTING"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING"),
    DISCONNECTED("DISCONNECTED")
}

data class RajiyaUiState(
    val connectionStatus: AiConnectionStatus = AiConnectionStatus.API_KEY_REQUIRED,
    val voiceState: VoiceSessionState = VoiceSessionState.STANDBY,
    val statusDetail: String = "Configure Gemini API key in Settings to activate SAGOR",
    val savedApiKey: String = "",
    val selectedModel: String = SecureSettingsRepository.DEFAULT_MODEL,
    val availableModels: List<String> = listOf(
        "gemini-flash-latest",
        "gemini-3.5-flash-lite",
        "gemini-2.5-flash",
        "gemini-2.5-pro"
    ),
    val selectedLiveModel: String = SecureSettingsRepository.DEFAULT_LIVE_MODEL,
    val availableLiveModels: List<String> = SecureSettingsRepository.LIVE_MODEL_OPTIONS,
    val selectedVoiceName: String = SecureSettingsRepository.DEFAULT_VOICE_NAME,
    val preferredLanguage: String = "Auto (Bangla / English / Banglish)",
    val isTestingConnection: Boolean = false,
    val settingsFeedback: String = "",
    val settingsError: String = "",
    val chatMessages: List<ChatMessage> = emptyList(),
    val isChatLoading: Boolean = false,
    val isWebSearchEnabled: Boolean = true,
    val voiceInputTranscript: String = "",
    val voiceOutputTranscript: String = "",
    val voiceError: String = "",
    val voiceAudioLevel: Float = 0f,
    val lastExecutedAction: String = "",
    val personalMemories: List<MemoryItem> = emptyList(),
    val dailyRoutines: List<RoutineItem> = emptyList(),
    val pendingSharedUri: Uri? = null,
    val availableUpdate: AppUpdateInfo? = null,
    val isAppLocked: Boolean = false,
    val isLicenseChecking: Boolean = false,
    val licenseError: String = "",
    val remainingTrialMinutes: Int = 10,
    val remainingTrialSeconds: Long = 600L,
    val isLicensed: Boolean = false
)

class RajiyaViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SecureSettingsRepository(application)
    private val chatRepo = ChatHistoryRepository(application)
    private val liveService = GeminiLiveService()
    private val audioManager = VoiceAudioManager()
    private val memoryRepo = PersonalMemoryRepository(application)
    private val licenseManager = LicenseManager(application)
    private val deviceActions = DeviceActionExecutor(application, memoryRepo)

    private val _uiState = MutableStateFlow(RajiyaUiState())
    val uiState: StateFlow<RajiyaUiState> = _uiState.asStateFlow()

    @Volatile
    private var liveSessionActive = false

    @Volatile
    private var newLiveInputTurn = true

    @Volatile
    private var newLiveOutputTurn = true

    init {
        LiveVoiceForegroundService.onStopRequested = { stopLiveSession() }
        val key = repo.getApiKey()
        val model = repo.getSelectedModel()
        val liveModel = repo.getSelectedLiveModel()
        val voiceName = repo.getSelectedVoiceName()
        val lang = repo.getLanguagePreference()
        val savedMessages = chatRepo.loadMessages()
        val memorySnap = memoryRepo.load()
        _uiState.update {
            it.copy(
                savedApiKey = key,
                selectedModel = model,
                selectedLiveModel = liveModel,
                selectedVoiceName = voiceName,
                preferredLanguage = lang,
                chatMessages = savedMessages,
                personalMemories = memorySnap.memories,
                dailyRoutines = memorySnap.routines,
                connectionStatus = if (key.isNotBlank()) AiConnectionStatus.READY else AiConnectionStatus.API_KEY_REQUIRED,
                statusDetail = if (key.isNotBlank()) {
                    "Gemini API key configured ($model)"
                } else {
                    "Configure Gemini API key in Settings to activate SAGOR"
                }
            )
        }
        val initialLicense = licenseManager.getSnapshot()
        _uiState.update {
            it.copy(
                isAppLocked = initialLicense.isLocked,
                isLicensed = initialLicense.isLicensed,
                remainingTrialSeconds = initialLicense.remainingTrialSeconds,
                remainingTrialMinutes = ((initialLicense.remainingTrialSeconds + 59L) / 60L).toInt()
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val stillValid = licenseManager.revalidateSavedLicense()
            if (!stillValid) {
                stopLiveSession()
                _uiState.update {
                    it.copy(
                        isAppLocked = true,
                        licenseError = "আপনার লাইসেন্স কী-টি বন্ধ করা হয়েছে। নতুন কী দিন।"
                    )
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1_000L)
                val snap = licenseManager.getSnapshot()
                if (snap.isLocked && !_uiState.value.isAppLocked) {
                    stopLiveSession()
                }
                _uiState.update {
                    it.copy(
                        isAppLocked = snap.isLocked,
                        isLicensed = snap.isLicensed,
                        remainingTrialSeconds = snap.remainingTrialSeconds,
                        remainingTrialMinutes = ((snap.remainingTrialSeconds + 59L) / 60L).toInt()
                    )
                }
                if (snap.isLicensed) break
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val update = AppUpdateChecker.checkForUpdate(getApplication())
            if (update != null) {
                _uiState.update { it.copy(availableUpdate = update) }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(availableUpdate = null) }
    }

    private fun nowTime(): String =
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())

    // --- Live Voice Session Controls ---

    fun startLiveSession() {
        val state = _uiState.value
        if (liveSessionActive || state.voiceState == VoiceSessionState.CONNECTING) return

        if (state.savedApiKey.isBlank()) {
            _uiState.update {
                it.copy(
                    voiceState = VoiceSessionState.DISCONNECTED,
                    voiceError = "Gemini API key is required. Open Settings to add your key."
                )
            }
            return
        }

        liveSessionActive = true
        newLiveInputTurn = true
        newLiveOutputTurn = true
        _uiState.update {
            it.copy(
                voiceState = VoiceSessionState.CONNECTING,
                voiceError = "",
                voiceInputTranscript = "",
                voiceOutputTranscript = "",
                voiceAudioLevel = 0f,
                lastExecutedAction = "",
                statusDetail = "Connecting to ${state.selectedLiveModel}..."
            )
        }

        liveService.connect(
            apiKey = state.savedApiKey,
            liveModel = state.selectedLiveModel,
            voiceName = state.selectedVoiceName,
            preferredLanguage = state.preferredLanguage,
            memoryContext = memoryRepo.buildMemoryContextForPrompt(),
            listener = object : GeminiLiveListener {
                override fun onSetupComplete(activeModel: String) {
                    if (!liveSessionActive) return
                    LiveVoiceForegroundService.start(getApplication(), "Listening • ${state.selectedVoiceName}")
                    audioManager.start(
                        context = getApplication(),
                        onAudioChunk = { pcm ->
                            if (liveSessionActive) {
                                liveService.sendAudioChunk(pcm)
                            }
                        },
                        onInputLevel = { level ->
                            _uiState.update { cur ->
                                val smoothed = (cur.voiceAudioLevel * 0.45f) + (level * 0.55f)
                                if (kotlin.math.abs(smoothed - cur.voiceAudioLevel) < 0.025f && level < 0.03f) {
                                    cur
                                } else {
                                    cur.copy(voiceAudioLevel = smoothed)
                                }
                            }
                        },
                        onError = { err ->
                            stopLiveSessionWithError(err)
                        }
                    )
                    _uiState.update {
                        it.copy(
                            selectedLiveModel = activeModel,
                            voiceState = VoiceSessionState.LISTENING,
                            statusDetail = "Live listening • $activeModel • ${it.selectedVoiceName}"
                        )
                    }
                }

                override fun onAudioReceived(pcmBytes: ByteArray) {
                    if (!liveSessionActive) return
                    audioManager.playAudioChunk(pcmBytes)
                    _uiState.update {
                        it.copy(
                            voiceState = VoiceSessionState.SPEAKING,
                            statusDetail = "SAGOR is speaking..."
                        )
                    }
                }

                override fun onInputTranscript(text: String) {
                    val resetInput = newLiveInputTurn
                    newLiveInputTurn = false
                    newLiveOutputTurn = true
                    _uiState.update { cur ->
                        val nextState = if (cur.voiceState == VoiceSessionState.LISTENING) {
                            VoiceSessionState.THINKING
                        } else {
                            cur.voiceState
                        }
                        val combined = if (resetInput) text.trim() else (cur.voiceInputTranscript + " " + text).trim()
                        cur.copy(
                            voiceInputTranscript = combined,
                            voiceState = nextState
                        )
                    }
                }

                override fun onOutputTranscript(text: String) {
                    val resetOutput = newLiveOutputTurn
                    newLiveOutputTurn = false
                    _uiState.update { cur ->
                        val combined = if (resetOutput) text.trimStart() else (cur.voiceOutputTranscript + text)
                        cur.copy(
                            voiceOutputTranscript = combined.trim()
                        )
                    }
                }

                override fun onToolCall(callId: String, name: String, args: JSONObject) {
                    viewModelScope.launch {
                        val outcome = withContext(Dispatchers.Main) {
                            deviceActions.execute(name, args)
                        }
                        refreshMemorySnapshot(outcome.summary, outcome.updatedMemory)
                        liveService.sendToolResponse(callId, name, outcome.payload)
                    }
                }

                override fun onInterrupted() {
                    newLiveInputTurn = true
                    newLiveOutputTurn = true
                    audioManager.flushPlayback()
                    FloatingOrbService.isListening = true
                    _uiState.update {
                        it.copy(
                            voiceState = VoiceSessionState.LISTENING,
                            statusDetail = "Listening..."
                        )
                    }
                }

                override fun onTurnComplete() {
                    if (!liveSessionActive) return
                    newLiveInputTurn = true
                    newLiveOutputTurn = true
                    FloatingOrbService.isListening = true
                    _uiState.update {
                        it.copy(
                            voiceState = VoiceSessionState.LISTENING,
                            statusDetail = "Live listening • ${it.selectedVoiceName}"
                        )
                    }
                }

                override fun onError(message: String) {
                    stopLiveSessionWithError(message)
                }

                override fun onDisconnected(reason: String?) {
                    if (liveSessionActive) {
                        stopLiveSessionWithError(reason ?: "Live voice session disconnected.")
                    }
                }
            }
        )
    }

    fun interruptSpeaking() {
        if (!liveSessionActive) return
        audioManager.flushPlayback()
        _uiState.update {
            it.copy(
                voiceState = VoiceSessionState.LISTENING,
                statusDetail = "Listening..."
            )
        }
    }

    fun stopLiveSession() {
        FloatingOrbService.isListening = false
        liveSessionActive = false
        audioManager.stop()
        liveService.disconnect(silent = true)
        LiveVoiceForegroundService.stop(getApplication())
        _uiState.update {
            it.copy(
                voiceState = VoiceSessionState.STANDBY,
                voiceAudioLevel = 0f,
                statusDetail = if (it.savedApiKey.isNotBlank()) {
                    "Connected • Model: ${it.selectedModel}"
                } else {
                    "Configure Gemini API key in Settings to activate SAGOR"
                }
            )
        }
    }

    private fun stopLiveSessionWithError(errorMsg: String) {
        liveSessionActive = false
        audioManager.stop()
        liveService.disconnect(silent = true)
        LiveVoiceForegroundService.stop(getApplication())
        _uiState.update {
            it.copy(
                voiceState = VoiceSessionState.DISCONNECTED,
                voiceAudioLevel = 0f,
                voiceError = errorMsg,
                statusDetail = "Live voice disconnected"
            )
        }
    }

    fun clearVoiceError() {
        _uiState.update { it.copy(voiceError = "") }
    }

    fun onAppBackgrounded() {
        if (liveSessionActive || _uiState.value.voiceState != VoiceSessionState.STANDBY) {
            stopLiveSession()
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveSessionActive = false
        audioManager.stop()
        liveService.disconnect(silent = true)
        LiveVoiceForegroundService.stop(getApplication())
    }

    // --- Text Chat + Image Vision + Live Web Search ---

    fun setPendingSharedUri(uri: Uri?) {
        _uiState.update { it.copy(pendingSharedUri = uri) }
    }

    fun toggleWebSearch() {
        _uiState.update { it.copy(isWebSearchEnabled = !it.isWebSearchEnabled) }
    }

    fun sendChatMessage(
        rawText: String,
        imageUri: Uri? = null,
        imageBitmap: Bitmap? = null
    ) {
        val ctx = getApplication<Application>()
        val isVideoUri = imageUri != null && (ctx.contentResolver.getType(imageUri)?.startsWith("video/") == true)
        val hasMedia = imageUri != null || imageBitmap != null
        val prompt = rawText.trim().ifEmpty {
            when {
                isVideoUri -> "এই ভিডিওটি সুন্দর ও আকর্ষণীয়ভাবে এডিট করে দিন।"
                hasMedia -> "এই ছবিটি বিশ্লেষণ করে বিস্তারিত বলুন।"
                else -> ""
            }
        }
        if (prompt.isEmpty() || _uiState.value.isChatLoading) return

        val historySnapshot = _uiState.value.chatMessages
        _uiState.update {
            it.copy(
                isChatLoading = true,
                lastExecutedAction = ""
            )
        }

        viewModelScope.launch {
            if (isVideoUri && imageUri != null) {
                val prepVideo = withContext(Dispatchers.IO) {
                    ImageUtils.prepareVideoFromUri(ctx, imageUri)
                }
                if (prepVideo.error != null || prepVideo.base64Data.isNullOrBlank()) {
                    val errMsg = ChatMessage(
                        id = "${System.currentTimeMillis()}_e",
                        isUser = false,
                        text = prepVideo.error ?: "ভিডিও ফাইল লোড করা যায়নি।",
                        timestamp = nowTime(),
                        isError = true,
                        failedPrompt = prompt
                    )
                    val nextList = _uiState.value.chatMessages + errMsg
                    chatRepo.saveMessages(nextList)
                    _uiState.update { it.copy(chatMessages = nextList, isChatLoading = false) }
                    return@launch
                }

                val userMsg = ChatMessage(
                    id = "${System.currentTimeMillis()}_u",
                    isUser = true,
                    text = prompt,
                    timestamp = nowTime(),
                    videoPath = prepVideo.localPath
                )
                val updatedWithUser = historySnapshot + userMsg
                chatRepo.saveMessages(updatedWithUser)
                _uiState.update { it.copy(chatMessages = updatedWithUser) }

                requestGeminiReply(
                    prompt = prompt,
                    historyContext = historySnapshot,
                    inputVideoBase64 = prepVideo.base64Data,
                    inputVideoMimeType = prepVideo.mimeType
                )
            } else {
                val prepared = withContext(Dispatchers.IO) {
                    when {
                        imageBitmap != null -> ImageUtils.prepareFromBitmap(ctx, imageBitmap)
                        imageUri != null -> ImageUtils.prepareFromUri(ctx, imageUri)
                        else -> null
                    }
                }

                val userMsg = ChatMessage(
                    id = "${System.currentTimeMillis()}_u",
                    isUser = true,
                    text = prompt,
                    timestamp = nowTime(),
                    imagePath = prepared?.localPath
                )
                val updatedWithUser = historySnapshot + userMsg
                chatRepo.saveMessages(updatedWithUser)
                _uiState.update { it.copy(chatMessages = updatedWithUser) }

                requestGeminiReply(
                    prompt = prompt,
                    historyContext = historySnapshot,
                    imageBase64 = prepared?.base64Jpeg
                )
            }
        }
    }

    fun retryFailedMessage(errorMessageId: String, failedPrompt: String) {
        if (_uiState.value.isChatLoading) return
        val cleanedList = _uiState.value.chatMessages.filterNot { it.id == errorMessageId }
        val lastUserMsg = cleanedList.lastOrNull { it.isUser && it.text == failedPrompt }
        val historyBeforePrompt = cleanedList.dropLastWhile { it.isUser && it.text == failedPrompt }
        chatRepo.saveMessages(cleanedList)
        _uiState.update {
            it.copy(
                chatMessages = cleanedList,
                isChatLoading = true
            )
        }
        viewModelScope.launch {
            val imageB64 = withContext(Dispatchers.IO) {
                lastUserMsg?.imagePath?.let { ImageUtils.fileToBase64(it) }
            }
            requestGeminiReply(failedPrompt, historyBeforePrompt, imageB64)
        }
    }

    private suspend fun requestGeminiReply(
        prompt: String,
        historyContext: List<ChatMessage>,
        imageBase64: String? = null,
        inputVideoBase64: String? = null,
        inputVideoMimeType: String = "video/mp4"
    ) {
        val state = _uiState.value
        when (val res = GeminiChatService.sendChat(
            apiKey = state.savedApiKey,
            model = state.selectedModel,
            preferredLanguage = state.preferredLanguage,
            history = historyContext,
            userMessage = prompt,
            imageBase64 = imageBase64,
            inputVideoBase64 = inputVideoBase64,
            inputVideoMimeType = inputVideoMimeType,
            useWebSearch = state.isWebSearchEnabled,
            memoryContext = memoryRepo.buildMemoryContextForPrompt(),
            onExecuteAction = { name, args ->
                withContext(Dispatchers.Main) {
                    val outcome = deviceActions.execute(name, args)
                    if (outcome.updatedMemory) {
                        refreshMemorySnapshot(outcome.summary, true)
                    }
                    outcome
                }
            }
        )) {
            is ChatApiResult.Success -> {
                val generatedPath = res.generatedImageBase64?.let { b64 ->
                    withContext(Dispatchers.IO) {
                        ImageUtils.saveGeneratedBase64(
                            getApplication(),
                            b64,
                            res.generatedImageMimeType
                        )
                    }
                }
                val generatedVideoPath = res.generatedVideoBase64?.let { b64 ->
                    withContext(Dispatchers.IO) {
                        ImageUtils.saveGeneratedVideoBase64(getApplication(), b64)
                    }
                }
                val aiMsg = ChatMessage(
                    id = "${System.currentTimeMillis()}_a",
                    isUser = false,
                    text = res.reply,
                    timestamp = nowTime(),
                    imagePath = generatedPath,
                    videoPath = generatedVideoPath,
                    sources = res.sources
                )
                val nextList = _uiState.value.chatMessages + aiMsg
                chatRepo.saveMessages(nextList)
                _uiState.update {
                    it.copy(
                        chatMessages = nextList,
                        isChatLoading = false,
                        lastExecutedAction = res.actionSummary
                    )
                }
            }
            is ChatApiResult.Failure -> {
                val errMsg = ChatMessage(
                    id = "${System.currentTimeMillis()}_e",
                    isUser = false,
                    text = res.errorMessage,
                    timestamp = nowTime(),
                    isError = true,
                    failedPrompt = prompt
                )
                val nextList = _uiState.value.chatMessages + errMsg
                chatRepo.saveMessages(nextList)
                _uiState.update {
                    it.copy(
                        chatMessages = nextList,
                        isChatLoading = false
                    )
                }
            }
        }
    }

    fun clearChatHistory() {
        chatRepo.clearMessages()
        _uiState.update {
            it.copy(
                chatMessages = emptyList(),
                settingsFeedback = "Chat history cleared."
            )
        }
    }


    private fun refreshMemorySnapshot(actionSummary: String, updatedMemory: Boolean) {
        if (updatedMemory) {
            val snap = memoryRepo.load()
            _uiState.update {
                it.copy(
                    lastExecutedAction = actionSummary,
                    personalMemories = snap.memories,
                    dailyRoutines = snap.routines
                )
            }
        } else {
            _uiState.update { it.copy(lastExecutedAction = actionSummary) }
        }
    }

    fun addMemory(category: String, content: String) {
        val snap = memoryRepo.addMemory(category, content)
        _uiState.update { it.copy(personalMemories = snap.memories) }
    }

    fun deleteMemory(id: String) {
        val snap = memoryRepo.deleteMemory(id)
        _uiState.update { it.copy(personalMemories = snap.memories) }
    }

    fun addRoutine(title: String, timeHint: String) {
        val snap = memoryRepo.addRoutine(title, timeHint)
        _uiState.update { it.copy(dailyRoutines = snap.routines) }
    }

    fun toggleRoutine(id: String) {
        val snap = memoryRepo.toggleRoutine(id)
        _uiState.update { it.copy(dailyRoutines = snap.routines) }
    }

    fun deleteRoutine(id: String) {
        val snap = memoryRepo.deleteRoutine(id)
        _uiState.update { it.copy(dailyRoutines = snap.routines) }
    }

    // --- Settings & API Config ---

    fun saveApiKey(rawKey: String) {
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            repo.clearApiKey()
            _uiState.update {
                it.copy(
                    savedApiKey = "",
                    connectionStatus = AiConnectionStatus.API_KEY_REQUIRED,
                    statusDetail = "Configure Gemini API key in Settings to activate SAGOR",
                    settingsFeedback = "",
                    settingsError = "API key cleared. Please enter a valid Gemini API key."
                )
            }
            return
        }
        repo.saveApiKey(cleaned)
        _uiState.update {
            it.copy(
                savedApiKey = cleaned,
                connectionStatus = AiConnectionStatus.READY,
                statusDetail = "Gemini API key saved (${it.selectedModel})",
                settingsFeedback = "API key saved securely on device.",
                settingsError = ""
            )
        }
    }

    fun testConnection(rawKey: String) {
        val keyToTest = rawKey.trim().ifEmpty { repo.getApiKey() }
        if (keyToTest.isEmpty()) {
            _uiState.update {
                it.copy(
                    connectionStatus = AiConnectionStatus.API_KEY_REQUIRED,
                    settingsFeedback = "",
                    settingsError = "Enter your Gemini API key before testing."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isTestingConnection = true,
                connectionStatus = AiConnectionStatus.CONNECTING,
                settingsFeedback = "Testing connection to Google Gemini...",
                settingsError = ""
            )
        }

        viewModelScope.launch {
            when (val res = GeminiConnectionService.testApiKey(keyToTest)) {
                is ConnectionTestResult.Success -> {
                    repo.saveApiKey(keyToTest)
                    val models = res.availableModels.ifEmpty { _uiState.value.availableModels }
                    val currentModel = _uiState.value.selectedModel
                    val chosen = if (currentModel in models) currentModel else models.first()
                    repo.saveSelectedModel(chosen)

                    val liveModels = (res.availableLiveModels + SecureSettingsRepository.LIVE_MODEL_OPTIONS)
                        .distinct()
                    val currentLive = _uiState.value.selectedLiveModel
                    val chosenLive = if (currentLive in liveModels) currentLive else liveModels.first()
                    repo.saveSelectedLiveModel(chosenLive)

                    _uiState.update {
                        it.copy(
                            savedApiKey = keyToTest,
                            isTestingConnection = false,
                            connectionStatus = AiConnectionStatus.READY,
                            availableModels = models,
                            selectedModel = chosen,
                            availableLiveModels = liveModels,
                            selectedLiveModel = chosenLive,
                            statusDetail = "Connected • Model: $chosen",
                            settingsFeedback = "Connected! ${models.size} text & ${res.availableLiveModels.size} live models discovered.",
                            settingsError = ""
                        )
                    }
                }
                is ConnectionTestResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isTestingConnection = false,
                            connectionStatus = AiConnectionStatus.ERROR,
                            statusDetail = "API connection failed",
                            settingsFeedback = "",
                            settingsError = res.message
                        )
                    }
                }
            }
        }
    }

    fun selectModel(model: String) {
        repo.saveSelectedModel(model)
        _uiState.update {
            it.copy(
                selectedModel = model,
                statusDetail = if (it.savedApiKey.isNotBlank()) "Connected • Model: $model" else it.statusDetail,
                settingsFeedback = "Selected text model: $model",
                settingsError = ""
            )
        }
    }

    fun selectLiveModel(model: String) {
        repo.saveSelectedLiveModel(model)
        _uiState.update {
            it.copy(
                selectedLiveModel = model,
                settingsFeedback = "Selected live voice model: $model",
                settingsError = ""
            )
        }
    }

    fun selectVoiceName(voiceName: String) {
        repo.saveSelectedVoiceName(voiceName)
        _uiState.update {
            it.copy(
                selectedVoiceName = voiceName,
                settingsFeedback = "SAGOR voice set to $voiceName",
                settingsError = ""
            )
        }
    }

    fun selectLanguage(language: String) {
        repo.saveLanguagePreference(language)
        _uiState.update {
            it.copy(
                preferredLanguage = language,
                settingsFeedback = "Language set to $language",
                settingsError = ""
            )
        }
    }

    fun activateLicense(key: String) {
        if (_uiState.value.isLicenseChecking) return
        _uiState.update { it.copy(isLicenseChecking = true, licenseError = "") }
        viewModelScope.launch {
            when (val res = licenseManager.activateLicense(key)) {
                is LicenseCheckResult.Valid -> {
                    _uiState.update {
                        it.copy(
                            isAppLocked = false,
                            isLicensed = true,
                            remainingTrialSeconds = 0L,
                            isLicenseChecking = false,
                            licenseError = ""
                        )
                    }
                }
                is LicenseCheckResult.Invalid -> {
                    _uiState.update {
                        it.copy(
                            isLicenseChecking = false,
                            licenseError = res.reason
                        )
                    }
                }
                is LicenseCheckResult.NetworkError -> {
                    _uiState.update {
                        it.copy(
                            isLicenseChecking = false,
                            licenseError = res.reason
                        )
                    }
                }
            }
        }
    }

    fun clearSettingsMessages() {
        _uiState.update { it.copy(settingsFeedback = "", settingsError = "") }
    }
}
