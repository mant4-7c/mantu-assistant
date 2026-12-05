package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.DiagnosticLogger
import com.example.model.AppLanguage
import com.example.model.TtsEngineStatus
import com.example.model.WakeListenerStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class SpeechSessionMode {
    NONE,
    WAKE_STANDBY,
    ACTIVE_COMMAND
}

/**
 * Coordinates Android SpeechRecognizer (continuous wake-phrase listening + active command capture)
 * and Android TextToSpeech with strict echo prevention so the assistant never hears its own voice.
 */
class VoiceEngineManager(
    private val context: Context,
    private val logger: DiagnosticLogger,
    private val onWakePhraseDetected: (matchedPhrase: String, inlineCommand: String) -> Unit,
    private val onCommandRecognized: (commandText: String) -> Unit,
    private val onSpeechErrorMessage: (String) -> Unit,
    private val onTtsReady: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsInitialized: Boolean = false
    private var isTtsCurrentlySpeaking: Boolean = false
    private var isAppInForeground: Boolean = true
    private var isUserLoggedIn: Boolean = false
    private var hasMicPermission: Boolean = false
    private var wakeWordEnabled: Boolean = true
    private var currentLanguage: AppLanguage = AppLanguage.ENGLISH_IN
    private var speechRate: Float = 1.0f
    private var speechPitch: Float = 1.0f
    private var isMuted: Boolean = false
    private var currentMode: SpeechSessionMode = SpeechSessionMode.NONE
    private var consecutiveErrors: Int = 0
    private var isReleased: Boolean = false

    private val _ttsStatus = MutableStateFlow(TtsEngineStatus.INITIALIZING)
    val ttsStatus: StateFlow<TtsEngineStatus> = _ttsStatus.asStateFlow()

    private val _wakeStatus = MutableStateFlow(WakeListenerStatus.DISABLED)
    val wakeStatus: StateFlow<WakeListenerStatus> = _wakeStatus.asStateFlow()

    private val _isActivelyListening = MutableStateFlow(false)
    val isActivelyListening: StateFlow<Boolean> = _isActivelyListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private var restartRunnable: Runnable? = null

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(context.applicationContext) { status ->
            mainHandler.post {
                if (isReleased) return@post
                if (status == TextToSpeech.SUCCESS) {
                    isTtsInitialized = true
                    applyTtsParametersInternal()
                    setupTtsProgressListener()
                    _ttsStatus.value = if (isMuted) TtsEngineStatus.MUTED else TtsEngineStatus.READY
                    logger.tts("TTS", "TextToSpeech initialized successfully (${currentLanguage.bcp47Tag}).")
                    onTtsReady()
                } else {
                    isTtsInitialized = false
                    _ttsStatus.value = TtsEngineStatus.ERROR
                    logger.error("TTS", "TextToSpeech initialization failed (code=$status).")
                }
            }
        }
    }

    private fun setupTtsProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    if (isReleased) return@post
                    isTtsCurrentlySpeaking = true
                    _isSpeaking.value = true
                    _ttsStatus.value = TtsEngineStatus.SPEAKING
                    pauseRecognitionForTts()
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    if (isReleased) return@post
                    onTtsFinishedInternal()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (isReleased) return@post
                    logger.error("TTS", "TTS playback error for utterance=$utteranceId")
                    onTtsFinishedInternal()
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    if (isReleased) return@post
                    logger.error("TTS", "TTS playback error (code=$errorCode)")
                    onTtsFinishedInternal()
                }
            }
        })
    }

    private fun onTtsFinishedInternal() {
        isTtsCurrentlySpeaking = false
        _isSpeaking.value = false
        _ttsStatus.value = if (isMuted) TtsEngineStatus.MUTED else TtsEngineStatus.READY
        // Resume wake listener after a brief acoustic tail delay so speaker echo dissipates
        scheduleWakeRestart(delayMs = 450L)
    }

    private fun pauseRecognitionForTts() {
        cancelPendingRestart()
        stopRecognizerInternal()
        currentMode = SpeechSessionMode.NONE
        _isActivelyListening.value = false
        _rmsLevel.value = 0f
        if (wakeWordEnabled && hasMicPermission && isUserLoggedIn) {
            _wakeStatus.value = WakeListenerStatus.PAUSED_FOR_TTS
            logger.wake("WAKE", "Paused SpeechRecognizer while TTS is speaking.")
        }
    }

    fun updateConfiguration(
        language: AppLanguage,
        rate: Float,
        pitch: Float,
        wakeEnabled: Boolean,
        micGranted: Boolean,
        loggedIn: Boolean,
        muted: Boolean
    ) {
        mainHandler.post {
            if (isReleased) return@post
            val languageChanged = currentLanguage != language
            val wakeConfigChanged = wakeWordEnabled != wakeEnabled ||
                hasMicPermission != micGranted ||
                isUserLoggedIn != loggedIn

            currentLanguage = language
            speechRate = rate.coerceIn(0.5f, 2.0f)
            speechPitch = pitch.coerceIn(0.5f, 2.0f)
            wakeWordEnabled = wakeEnabled
            hasMicPermission = micGranted
            isUserLoggedIn = loggedIn
            isMuted = muted

            if (isTtsInitialized) {
                applyTtsParametersInternal()
                if (!isTtsCurrentlySpeaking) {
                    _ttsStatus.value = if (isMuted) TtsEngineStatus.MUTED else TtsEngineStatus.READY
                }
            }

            if (isMuted && isTtsCurrentlySpeaking) {
                stopSpeaking()
            }

            if (wakeConfigChanged || (languageChanged && currentMode == SpeechSessionMode.WAKE_STANDBY)) {
                syncWakeListenerState()
            }
        }
    }

    private fun applyTtsParametersInternal() {
        val engine = tts ?: return
        engine.setSpeechRate(speechRate)
        engine.setPitch(speechPitch)
        val langResult = engine.setLanguage(currentLanguage.locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            logger.tts(
                "TTS",
                "Locale ${currentLanguage.bcp47Tag} unavailable on device TTS; falling back to default voice."
            )
        }
    }

    fun speak(text: String, forceEvenIfMuted: Boolean = false) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        mainHandler.post {
            if (isReleased) return@post
            if (isMuted && !forceEvenIfMuted) {
                logger.tts("TTS", "Speech skipped (muted).")
                return@post
            }
            val engine = tts
            if (!isTtsInitialized || engine == null) {
                logger.error("TTS", "Cannot speak yet; TTS engine not initialized.")
                return@post
            }
            // Proactively pause recognition BEFORE starting TTS to prevent acoustic loopback
            pauseRecognitionForTts()
            isTtsCurrentlySpeaking = true
            _isSpeaking.value = true
            _ttsStatus.value = TtsEngineStatus.SPEAKING

            val utteranceId = "mantu_${UUID.randomUUID()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val result = engine.speak(clean, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result != TextToSpeech.SUCCESS) {
                logger.error("TTS", "TTS speak() returned failure code=$result")
                onTtsFinishedInternal()
            } else {
                logger.tts("TTS", "Speaking (${currentLanguage.bcp47Tag}): \"${clean.take(70)}\"")
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            if (isReleased) return@post
            tts?.stop()
            val wasSpeaking = isTtsCurrentlySpeaking
            isTtsCurrentlySpeaking = false
            _isSpeaking.value = false
            if (isTtsInitialized) {
                _ttsStatus.value = if (isMuted) TtsEngineStatus.MUTED else TtsEngineStatus.READY
            }
            if (wasSpeaking) {
                logger.tts("TTS", "Playback stopped by operator.")
            }
            scheduleWakeRestart(delayMs = 350L)
        }
    }

    fun startManualCommandListening() {
        mainHandler.post {
            if (isReleased) return@post
            if (!hasMicPermission) {
                onSpeechErrorMessage("Microphone permission is required for voice input.")
                _wakeStatus.value = WakeListenerStatus.PERMISSION_REQUIRED
                return@post
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _wakeStatus.value = WakeListenerStatus.UNAVAILABLE
                onSpeechErrorMessage("Android Speech Recognition service is unavailable on this device.")
                return@post
            }

            // Stop any active TTS before capturing user command
            if (isTtsCurrentlySpeaking) {
                tts?.stop()
                isTtsCurrentlySpeaking = false
                _isSpeaking.value = false
                if (isTtsInitialized) {
                    _ttsStatus.value = if (isMuted) TtsEngineStatus.MUTED else TtsEngineStatus.READY
                }
            }

            cancelPendingRestart()
            consecutiveErrors = 0
            startListeningInternal(SpeechSessionMode.ACTIVE_COMMAND)
        }
    }

    fun stopActiveListening() {
        mainHandler.post {
            if (isReleased) return@post
            cancelPendingRestart()
            stopRecognizerInternal()
            currentMode = SpeechSessionMode.NONE
            _isActivelyListening.value = false
            _partialTranscript.value = ""
            _rmsLevel.value = 0f
            scheduleWakeRestart(delayMs = 400L)
        }
    }

    fun onForeground() {
        mainHandler.post {
            if (isReleased) return@post
            isAppInForeground = true
            syncWakeListenerState()
        }
    }

    fun onBackground() {
        mainHandler.post {
            if (isReleased) return@post
            isAppInForeground = false
            cancelPendingRestart()
            stopRecognizerInternal()
            currentMode = SpeechSessionMode.NONE
            _isActivelyListening.value = false
            _rmsLevel.value = 0f
        }
    }

    fun syncWakeListenerState() {
        mainHandler.post {
            if (isReleased) return@post
            if (!isUserLoggedIn || !isAppInForeground) {
                cancelPendingRestart()
                stopRecognizerInternal()
                currentMode = SpeechSessionMode.NONE
                _wakeStatus.value = if (wakeWordEnabled) WakeListenerStatus.DISABLED else WakeListenerStatus.DISABLED
                return@post
            }

            if (!wakeWordEnabled) {
                cancelPendingRestart()
                if (currentMode == SpeechSessionMode.WAKE_STANDBY) {
                    stopRecognizerInternal()
                    currentMode = SpeechSessionMode.NONE
                }
                _wakeStatus.value = WakeListenerStatus.DISABLED
                return@post
            }

            if (!hasMicPermission) {
                cancelPendingRestart()
                stopRecognizerInternal()
                currentMode = SpeechSessionMode.NONE
                _wakeStatus.value = WakeListenerStatus.PERMISSION_REQUIRED
                return@post
            }

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _wakeStatus.value = WakeListenerStatus.UNAVAILABLE
                return@post
            }

            if (isTtsCurrentlySpeaking) {
                _wakeStatus.value = WakeListenerStatus.PAUSED_FOR_TTS
                return@post
            }

            if (currentMode == SpeechSessionMode.ACTIVE_COMMAND) {
                _wakeStatus.value = WakeListenerStatus.COMMAND_CAPTURE
                return@post
            }

            startListeningInternal(SpeechSessionMode.WAKE_STANDBY)
        }
    }

    private fun startListeningInternal(mode: SpeechSessionMode) {
        stopRecognizerInternal()
        currentMode = mode
        _partialTranscript.value = ""
        _rmsLevel.value = 0f

        if (mode == SpeechSessionMode.ACTIVE_COMMAND) {
            _isActivelyListening.value = true
            _wakeStatus.value = WakeListenerStatus.COMMAND_CAPTURE
            logger.wake("STT", "Started active command capture (${currentLanguage.bcp47Tag}).")
        } else {
            _isActivelyListening.value = false
            _wakeStatus.value = WakeListenerStatus.STANDBY
        }

        val recognizer = try {
            SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        } catch (e: Exception) {
            logger.error("STT", "Failed to create SpeechRecognizer: ${e.message}")
            _wakeStatus.value = WakeListenerStatus.UNAVAILABLE
            _isActivelyListening.value = false
            currentMode = SpeechSessionMode.NONE
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(createRecognitionListener(mode))

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguage.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            if (mode == SpeechSessionMode.WAKE_STANDBY) {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            } else {
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            }
        }

        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            logger.error("STT", "startListening failed: ${e.message}")
            _isActivelyListening.value = false
            currentMode = SpeechSessionMode.NONE
            scheduleWakeRestart(delayMs = 1500L)
        }
    }

    private fun createRecognitionListener(sessionMode: SpeechSessionMode): RecognitionListener {
        return object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                consecutiveErrors = 0
                if (sessionMode == SpeechSessionMode.WAKE_STANDBY) {
                    _wakeStatus.value = WakeListenerStatus.STANDBY
                } else {
                    _wakeStatus.value = WakeListenerStatus.COMMAND_CAPTURE
                }
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                // Normalize Android dB range (-2f..10f) into smooth 0f..1f energy level
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                _rmsLevel.value = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                _rmsLevel.value = 0f
            }

            override fun onError(error: Int) {
                if (isReleased || sessionMode != currentMode) return
                _rmsLevel.value = 0f
                val errorName = speechErrorName(error)

                if (sessionMode == SpeechSessionMode.ACTIVE_COMMAND) {
                    _isActivelyListening.value = false
                    _partialTranscript.value = ""
                    currentMode = SpeechSessionMode.NONE
                    if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        logger.error("STT", "Command recognition error: $errorName ($error)")
                        onSpeechErrorMessage("Voice input stopped ($errorName).")
                    } else {
                        logger.info("STT", "No command speech detected ($errorName).")
                    }
                    scheduleWakeRestart(delayMs = 500L)
                } else {
                    // Wake standby mode: recover smoothly with gentle backoff
                    currentMode = SpeechSessionMode.NONE
                    if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        _wakeStatus.value = WakeListenerStatus.PERMISSION_REQUIRED
                        return
                    }
                    consecutiveErrors++
                    val backoffMs = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 400L
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1200L
                        else -> (800L * consecutiveErrors.coerceAtMost(5))
                    }
                    scheduleWakeRestart(delayMs = backoffMs)
                }
            }

            override fun onResults(results: Bundle?) {
                if (isReleased || sessionMode != currentMode) return
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val topTranscript = matches.firstOrNull()?.trim().orEmpty()
                _rmsLevel.value = 0f

                if (sessionMode == SpeechSessionMode.ACTIVE_COMMAND) {
                    _isActivelyListening.value = false
                    _partialTranscript.value = ""
                    currentMode = SpeechSessionMode.NONE
                    if (topTranscript.isNotEmpty()) {
                        // Strip optional repeated wake phrase if spoken during active mode
                        val wakeCheck = WakePhraseDetector.detect(topTranscript)
                        val finalCommand = if (wakeCheck.detected && wakeCheck.inlineCommand.isNotBlank()) {
                            wakeCheck.inlineCommand
                        } else {
                            topTranscript
                        }
                        logger.intent("STT", "Captured command: \"$finalCommand\"")
                        onCommandRecognized(finalCommand)
                    } else {
                        scheduleWakeRestart(delayMs = 450L)
                    }
                } else {
                    // Wake standby mode: inspect all candidate transcripts for "Hey Mantu Assistant"
                    currentMode = SpeechSessionMode.NONE
                    val detection = matches
                        .map { WakePhraseDetector.detect(it) }
                        .firstOrNull { it.detected }

                    if (detection != null) {
                        logger.wake(
                            "WAKE",
                            "Detected '${detection.matchedPhrase}' (inline='${detection.inlineCommand}')"
                        )
                        _wakeStatus.value = WakeListenerStatus.WAKE_DETECTED
                        onWakePhraseDetected(detection.matchedPhrase, detection.inlineCommand)
                        if (detection.inlineCommand.isBlank()) {
                            // Transition immediately into active command listening
                            mainHandler.postDelayed({
                                if (!isReleased && !isTtsCurrentlySpeaking) {
                                    startListeningInternal(SpeechSessionMode.ACTIVE_COMMAND)
                                }
                            }, 220L)
                        } else {
                            // Execute inline command directly
                            onCommandRecognized(detection.inlineCommand)
                        }
                    } else {
                        scheduleWakeRestart(delayMs = 350L)
                    }
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (isReleased || sessionMode != currentMode) return
                val partials = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val partialText = partials.firstOrNull()?.trim().orEmpty()
                if (partialText.isEmpty()) return

                if (sessionMode == SpeechSessionMode.ACTIVE_COMMAND) {
                    _partialTranscript.value = partialText
                } else {
                    // Fast wake-word trigger on partial results when user says exact wake phrase cleanly
                    val wakeMatch = WakePhraseDetector.detect(partialText)
                    if (wakeMatch.detected && wakeMatch.inlineCommand.isEmpty() &&
                        wakeMatch.matchedPhrase.contains("assistant")
                    ) {
                        logger.wake("WAKE", "Fast partial trigger: '${wakeMatch.matchedPhrase}'")
                        _wakeStatus.value = WakeListenerStatus.WAKE_DETECTED
                        stopRecognizerInternal()
                        currentMode = SpeechSessionMode.NONE
                        onWakePhraseDetected(wakeMatch.matchedPhrase, "")
                        mainHandler.postDelayed({
                            if (!isReleased && !isTtsCurrentlySpeaking) {
                                startListeningInternal(SpeechSessionMode.ACTIVE_COMMAND)
                            }
                        }, 180L)
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }
    }

    private fun scheduleWakeRestart(delayMs: Long) {
        cancelPendingRestart()
        if (isReleased || !isAppInForeground || !isUserLoggedIn || !wakeWordEnabled || !hasMicPermission) {
            return
        }
        if (isTtsCurrentlySpeaking || currentMode == SpeechSessionMode.ACTIVE_COMMAND) {
            return
        }
        val runnable = Runnable {
            if (!isReleased && isAppInForeground && isUserLoggedIn && wakeWordEnabled &&
                hasMicPermission && !isTtsCurrentlySpeaking && currentMode == SpeechSessionMode.NONE
            ) {
                startListeningInternal(SpeechSessionMode.WAKE_STANDBY)
            }
        }
        restartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelPendingRestart() {
        restartRunnable?.let { mainHandler.removeCallbacks(it) }
        restartRunnable = null
    }

    private fun stopRecognizerInternal() {
        val existing = speechRecognizer
        speechRecognizer = null
        if (existing != null) {
            runCatching { existing.cancel() }
            runCatching { existing.destroy() }
        }
    }

    fun release() {
        isReleased = true
        mainHandler.post {
            cancelPendingRestart()
            stopRecognizerInternal()
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    private fun speechErrorName(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "AUDIO"
        SpeechRecognizer.ERROR_CLIENT -> "CLIENT"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "NO_PERMISSION"
        SpeechRecognizer.ERROR_NETWORK -> "NETWORK"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "NET_TIMEOUT"
        SpeechRecognizer.ERROR_NO_MATCH -> "NO_MATCH"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "BUSY"
        SpeechRecognizer.ERROR_SERVER -> "SERVER"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "SPEECH_TIMEOUT"
        else -> "CODE_$code"
    }
}
