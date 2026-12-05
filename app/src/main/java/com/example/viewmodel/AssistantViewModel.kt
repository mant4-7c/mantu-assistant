package com.example.viewmodel

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.commands.LocalCommandOutcome
import com.example.commands.LocalCommandProcessor
import com.example.data.DiagnosticLogger
import com.example.data.SettingsRepository
import com.example.model.AppLanguage
import com.example.model.AssistantSettings
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.DiagnosticLogEntry
import com.example.model.DrawableAssetStatus
import com.example.model.MessageRole
import com.example.model.NetworkDiagnosticState
import com.example.model.ParsedIntentReport
import com.example.model.ResponseSource
import com.example.model.TtsEngineStatus
import com.example.model.WakeListenerStatus
import com.example.network.GeminiRepository
import com.example.network.GeminiResult
import com.example.voice.VoiceEngineManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantUiState(
    val isSettingsLoaded: Boolean = false,
    val settings: AssistantSettings = AssistantSettings(),
    val assistantStatus: AssistantStatus = AssistantStatus.IDLE,
    val wakeStatus: WakeListenerStatus = WakeListenerStatus.DISABLED,
    val ttsStatus: TtsEngineStatus = TtsEngineStatus.INITIALIZING,
    val isMuted: Boolean = false,
    val hasMicPermission: Boolean = false,
    val networkState: NetworkDiagnosticState = NetworkDiagnosticState(),
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val wakeCueBanner: String? = null,
    val statusNotice: String? = null,
    val messages: List<ChatMessage> = emptyList(),
    val diagnosticLogs: List<DiagnosticLogEntry> = emptyList(),
    val lastIntentReport: ParsedIntentReport? = null,
    val drawableAssets: List<DrawableAssetStatus> = emptyList(),
    val fallbackCustomDrawableId: Int? = null,
    val isTechnicalPanelOpen: Boolean = false,
    val isThinking: Boolean = false
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val logger = DiagnosticLogger()
    private val settingsRepository = SettingsRepository(appContext)
    private val geminiRepository = GeminiRepository(appContext, logger)
    private val localCommandProcessor = LocalCommandProcessor(appContext, logger)

    private val _uiState = MutableStateFlow(
        AssistantUiState(
            hasMicPermission = checkMicPermission(),
            networkState = geminiRepository.currentNetworkState(),
            drawableAssets = settingsRepository.inspectDrawableAssets(),
            fallbackCustomDrawableId = settingsRepository.resolveOptionalCustomDrawableId()
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private var ttsReadyFlag: Boolean = false
    private var startupGreetingDelivered: Boolean = false

    private val voiceEngine = VoiceEngineManager(
        context = appContext,
        logger = logger,
        onWakePhraseDetected = { matchedPhrase, inlineCommand ->
            handleWakePhraseCue(matchedPhrase, inlineCommand)
        },
        onCommandRecognized = { recognizedText ->
            submitUserInput(recognizedText, fromVoice = true)
        },
        onSpeechErrorMessage = { message ->
            _uiState.update { it.copy(statusNotice = message) }
        },
        onTtsReady = {
            ttsReadyFlag = true
            maybeDeliverStartupGreeting()
        }
    )

    init {
        logger.info("SYS", "Mantu Assistant (Developed by Mantu) booted.")
        observeSettings()
        observeVoiceStates()
        observeNetwork()
        observeLogs()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        isSettingsLoaded = true,
                        settings = settings
                    )
                }
                pushConfigToVoiceEngine()
                maybeDeliverStartupGreeting()
            }
        }
    }

    private fun observeVoiceStates() {
        viewModelScope.launch {
            voiceEngine.ttsStatus.collect { status ->
                _uiState.update { it.copy(ttsStatus = status) }
                recomputeAssistantStatus()
            }
        }
        viewModelScope.launch {
            voiceEngine.wakeStatus.collect { status ->
                _uiState.update { it.copy(wakeStatus = status) }
            }
        }
        viewModelScope.launch {
            voiceEngine.isActivelyListening.collect { listening ->
                if (!listening) {
                    _uiState.update { it.copy(wakeCueBanner = null) }
                }
                recomputeAssistantStatus()
            }
        }
        viewModelScope.launch {
            voiceEngine.isSpeaking.collect {
                recomputeAssistantStatus()
            }
        }
        viewModelScope.launch {
            voiceEngine.partialTranscript.collect { partial ->
                _uiState.update { it.copy(partialTranscript = partial) }
            }
        }
        viewModelScope.launch {
            voiceEngine.rmsLevel.collect { rms ->
                _uiState.update { it.copy(rmsLevel = rms) }
            }
        }
    }

    private fun observeNetwork() {
        viewModelScope.launch {
            geminiRepository.observeNetworkState().collect { net ->
                _uiState.update { it.copy(networkState = net) }
                logger.info("NET", "Network state: ${net.transportLabel}")
            }
        }
    }

    private fun observeLogs() {
        viewModelScope.launch {
            logger.logs.collect { entries ->
                _uiState.update { it.copy(diagnosticLogs = entries) }
            }
        }
    }

    private fun recomputeAssistantStatus() {
        val state = _uiState.value
        val newStatus = when {
            state.isThinking -> AssistantStatus.THINKING
            voiceEngine.isSpeaking.value -> AssistantStatus.SPEAKING
            voiceEngine.isActivelyListening.value -> AssistantStatus.LISTENING
            else -> AssistantStatus.IDLE
        }
        if (state.assistantStatus != newStatus) {
            _uiState.update { it.copy(assistantStatus = newStatus) }
        }
    }

    private fun pushConfigToVoiceEngine() {
        val state = _uiState.value
        voiceEngine.updateConfiguration(
            language = state.settings.language,
            rate = state.settings.ttsSpeechRate,
            pitch = state.settings.ttsPitch,
            wakeEnabled = state.settings.wakeWordEnabled,
            micGranted = state.hasMicPermission,
            loggedIn = state.settings.isLoggedIn,
            muted = state.isMuted
        )
    }

    private fun maybeDeliverStartupGreeting() {
        val state = _uiState.value
        if (!state.isSettingsLoaded || !state.settings.isLoggedIn || !ttsReadyFlag || startupGreetingDelivered) {
            return
        }
        startupGreetingDelivered = true
        val greeting = state.settings.buildStartupGreeting()
        logger.info("GREET", "Startup greeting ready: \"$greeting\"")

        val greetingMessage = ChatMessage(
            role = MessageRole.ASSISTANT,
            text = greeting,
            source = ResponseSource.SYSTEM_GREETING,
            intentTag = "STARTUP_GREETING"
        )
        _uiState.update { current ->
            current.copy(messages = current.messages + greetingMessage)
        }

        if (state.settings.autoSpeakOnLaunch && !state.isMuted) {
            voiceEngine.speak(greeting)
        }
    }

    private fun handleWakePhraseCue(matchedPhrase: String, inlineCommand: String) {
        val cue = if (inlineCommand.isBlank()) {
            "Wake phrase \"$matchedPhrase\" detected — Listening for command..."
        } else {
            "Wake phrase detected — Running \"$inlineCommand\""
        }
        _uiState.update { it.copy(wakeCueBanner = cue, statusNotice = null) }
    }

    // --- Lifecycle & Permissions ---

    fun onAppForeground() {
        refreshMicPermission()
        voiceEngine.onForeground()
    }

    fun onAppBackground() {
        voiceEngine.onBackground()
    }

    fun onMicPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                statusNotice = if (granted) {
                    "Microphone permission granted."
                } else {
                    "Microphone permission denied. Voice input and wake phrase require mic access."
                }
            )
        }
        logger.info("PERM", "RECORD_AUDIO permission granted=$granted")
        pushConfigToVoiceEngine()
    }

    fun refreshMicPermission() {
        val granted = checkMicPermission()
        if (granted != _uiState.value.hasMicPermission) {
            _uiState.update { it.copy(hasMicPermission = granted) }
            pushConfigToVoiceEngine()
        }
    }

    private fun checkMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    // --- Login & Profile ---

    fun completeLogin(enteredName: String) {
        viewModelScope.launch {
            startupGreetingDelivered = false
            settingsRepository.completeLogin(enteredName, useDefaultIfBlank = true)
            logger.info("AUTH", "Operator logged in as '${enteredName.trim().ifEmpty { AssistantSettings.DEFAULT_USER_NAME }}'")
        }
    }

    fun skipLoginUseDefault() {
        viewModelScope.launch {
            startupGreetingDelivered = false
            settingsRepository.completeLogin("", useDefaultIfBlank = true)
            logger.info("AUTH", "Operator skipped login; defaulted to '${AssistantSettings.DEFAULT_USER_NAME}'")
        }
    }

    fun updateUserName(newName: String) {
        viewModelScope.launch {
            settingsRepository.updateUserName(newName)
            val resolved = newName.trim().ifEmpty { AssistantSettings.DEFAULT_USER_NAME }
            logger.info("PROFILE", "Updated operator name to '$resolved'")
            _uiState.update { it.copy(statusNotice = "User name updated to $resolved.") }
        }
    }

    fun logoutAndSwitchUser() {
        viewModelScope.launch {
            voiceEngine.stopSpeaking()
            voiceEngine.stopActiveListening()
            startupGreetingDelivered = false
            settingsRepository.logoutAndResetUser()
            _uiState.update {
                it.copy(
                    messages = emptyList(),
                    isTechnicalPanelOpen = false,
                    wakeCueBanner = null,
                    statusNotice = null
                )
            }
            logger.info("AUTH", "Operator logged out; returning to Login HUD.")
        }
    }

    // --- Voice Controls ---

    fun onMicButtonPressed() {
        if (!_uiState.value.hasMicPermission) {
            _uiState.update { it.copy(statusNotice = "Tap Allow to grant Microphone access.") }
            return
        }
        if (voiceEngine.isActivelyListening.value) {
            voiceEngine.stopActiveListening()
        } else {
            _uiState.update { it.copy(statusNotice = null) }
            voiceEngine.startManualCommandListening()
        }
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun toggleMute() {
        val nextMuted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = nextMuted) }
        logger.tts("TTS", if (nextMuted) "Voice output muted." else "Voice output unmuted.")
        pushConfigToVoiceEngine()
    }

    fun speakMessageAgain(text: String) {
        voiceEngine.speak(text, forceEvenIfMuted = true)
    }

    fun toggleLanguageQuick() {
        val nextLang = if (_uiState.value.settings.language == AppLanguage.ENGLISH_IN) {
            AppLanguage.KANNADA_IN
        } else {
            AppLanguage.ENGLISH_IN
        }
        setLanguage(nextLang)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.updateLanguage(language)
            logger.info("LANG", "Switched active language to ${language.bcp47Tag} (${language.displayName})")
        }
    }

    // --- Command & Gemini Execution ---

    fun submitUserInput(rawText: String, fromVoice: Boolean = false) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val startMs = System.currentTimeMillis()
        val userMsg = ChatMessage(
            role = MessageRole.USER,
            text = trimmed,
            source = ResponseSource.SYSTEM_INFO
        )
        _uiState.update { current ->
            current.copy(
                messages = current.messages + userMsg,
                isThinking = true,
                wakeCueBanner = null,
                statusNotice = null
            )
        }
        recomputeAssistantStatus()

        viewModelScope.launch {
            logger.intent(
                "INPUT",
                "Processing ${if (fromVoice) "voice" else "text"} input: \"$trimmed\""
            )

            // 1. Try local device commands first
            when (val localOutcome = localCommandProcessor.tryExecute(trimmed)) {
                is LocalCommandOutcome.Handled -> {
                    val elapsed = System.currentTimeMillis() - startMs
                    val replyMsg = ChatMessage(
                        role = MessageRole.ASSISTANT,
                        text = localOutcome.spokenResponse,
                        source = ResponseSource.LOCAL_COMMAND,
                        intentTag = localOutcome.intentType
                    )
                    val report = ParsedIntentReport(
                        inputText = trimmed,
                        intentType = localOutcome.intentType,
                        parametersSummary = localOutcome.parametersSummary,
                        source = ResponseSource.LOCAL_COMMAND,
                        latencyMs = elapsed,
                        responsePreview = localOutcome.spokenResponse
                    )
                    _uiState.update { current ->
                        current.copy(
                            messages = current.messages + replyMsg,
                            isThinking = false,
                            lastIntentReport = report
                        )
                    }
                    recomputeAssistantStatus()
                    speakReplyIfEnabled(localOutcome.spokenResponse)
                    return@launch
                }

                LocalCommandOutcome.NotMatched -> {
                    // 2. Fallback to Gemini REST API with session history
                    val currentState = _uiState.value
                    when (val result = geminiRepository.generateReply(
                        userPrompt = trimmed,
                        sessionHistory = currentState.messages,
                        settings = currentState.settings
                    )) {
                        is GeminiResult.Success -> {
                            val replyMsg = ChatMessage(
                                role = MessageRole.ASSISTANT,
                                text = result.replyText,
                                source = ResponseSource.GEMINI_API,
                                intentTag = result.modelUsed
                            )
                            val report = ParsedIntentReport(
                                inputText = trimmed,
                                intentType = "GEMINI_GENERATE_CONTENT",
                                parametersSummary = "model=${result.modelUsed}, lang=${currentState.settings.language.bcp47Tag}",
                                source = ResponseSource.GEMINI_API,
                                latencyMs = result.latencyMs,
                                responsePreview = result.replyText.take(200)
                            )
                            _uiState.update { current ->
                                current.copy(
                                    messages = current.messages + replyMsg,
                                    isThinking = false,
                                    lastIntentReport = report
                                )
                            }
                            recomputeAssistantStatus()
                            speakReplyIfEnabled(result.replyText)
                        }

                        is GeminiResult.Failure -> {
                            val errorMsg = ChatMessage(
                                role = MessageRole.ASSISTANT,
                                text = result.userFacingMessage,
                                source = ResponseSource.SYSTEM_INFO,
                                intentTag = "API_ERROR"
                            )
                            val report = ParsedIntentReport(
                                inputText = trimmed,
                                intentType = "GEMINI_ERROR",
                                parametersSummary = result.technicalDetail,
                                source = ResponseSource.SYSTEM_INFO,
                                latencyMs = result.latencyMs,
                                responsePreview = result.userFacingMessage
                            )
                            _uiState.update { current ->
                                current.copy(
                                    messages = current.messages + errorMsg,
                                    isThinking = false,
                                    lastIntentReport = report
                                )
                            }
                            recomputeAssistantStatus()
                            speakReplyIfEnabled(result.userFacingMessage)
                        }
                    }
                }
            }
        }
    }

    private fun speakReplyIfEnabled(text: String) {
        val state = _uiState.value
        if (state.settings.autoSpeakReplies && !state.isMuted) {
            voiceEngine.speak(text)
        } else {
            // Ensure wake listener resumes cleanly even when TTS is muted/disabled
            voiceEngine.syncWakeListenerState()
        }
    }

    // --- Technical Team Control Panel Actions ---

    fun openTechnicalPanel() {
        _uiState.update {
            it.copy(
                isTechnicalPanelOpen = true,
                drawableAssets = settingsRepository.inspectDrawableAssets(),
                fallbackCustomDrawableId = settingsRepository.resolveOptionalCustomDrawableId(),
                networkState = geminiRepository.currentNetworkState(),
                hasMicPermission = checkMicPermission()
            )
        }
    }

    fun closeTechnicalPanel() {
        _uiState.update { it.copy(isTechnicalPanelOpen = false) }
    }

    fun setAutoSpeakOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSpeakOnLaunch(enabled)
            logger.info("CFG", "Auto-speak greeting on launch = $enabled")
        }
    }

    fun saveApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsRepository.saveGeminiApiKey(apiKey)
            val configured = apiKey.trim().isNotEmpty()
            logger.info("SEC", if (configured) "Gemini API key encrypted & saved." else "Gemini API key cleared.")
            _uiState.update {
                it.copy(
                    statusNotice = if (configured) {
                        "Gemini API key saved securely."
                    } else {
                        "Gemini API key cleared."
                    }
                )
            }
        }
    }

    fun saveModelAndInstructions(modelName: String, instructions: String) {
        viewModelScope.launch {
            settingsRepository.saveModelAndInstructions(modelName, instructions)
            logger.info("CFG", "Saved model='${modelName.trim()}' and system instructions.")
            _uiState.update { it.copy(statusNotice = "Model and assistant instructions saved.") }
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch {
            settingsRepository.updateSpeechRate(rate)
        }
    }

    fun updateSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            settingsRepository.updateSpeechPitch(pitch)
        }
    }

    fun testVoicePlayback() {
        val greeting = _uiState.value.settings.buildStartupGreeting()
        voiceEngine.speak(greeting, forceEvenIfMuted = true)
    }

    fun setAutoSpeakReplies(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSpeakReplies(enabled)
            logger.tts("CFG", "Auto-speak replies = $enabled")
        }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWakeWordEnabled(enabled)
            logger.wake("WAKE", "Wake phrase listener ('Hey Mantu Assistant') = $enabled")
        }
    }

    fun onCustomPhotoSelected(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            val result = settingsRepository.saveCustomPhoto(uri)
            result.onSuccess { savedPath ->
                logger.info("MEDIA", "Saved custom gallery photo to internal store ($savedPath).")
                _uiState.update { it.copy(statusNotice = "Profile photo updated.") }
            }.onFailure { err ->
                logger.error("MEDIA", "Failed to persist gallery photo: ${err.message}")
                _uiState.update { it.copy(statusNotice = "Unable to load selected photo.") }
            }
        }
    }

    fun clearCustomPhoto() {
        viewModelScope.launch {
            settingsRepository.clearCustomPhoto()
            logger.info("MEDIA", "Custom gallery photo cleared; using drawable/default fallback.")
            _uiState.update { it.copy(statusNotice = "Custom photo cleared.") }
        }
    }

    fun clearDiagnosticLogs() {
        logger.clear()
    }

    fun clearChatHistory() {
        _uiState.update { it.copy(messages = emptyList()) }
        logger.info("CHAT", "Session conversation history cleared.")
    }

    fun dismissStatusNotice() {
        _uiState.update { it.copy(statusNotice = null) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
