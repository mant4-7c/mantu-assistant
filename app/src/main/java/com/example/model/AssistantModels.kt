package com.example.model

import java.util.Locale
import java.util.UUID

enum class AssistantStatus(val label: String) {
    IDLE("IDLE"),
    LISTENING("LISTENING"),
    THINKING("THINKING"),
    SPEAKING("SPEAKING")
}

enum class WakeListenerStatus(val label: String) {
    DISABLED("DISABLED"),
    PERMISSION_REQUIRED("MIC DENIED"),
    STANDBY("WAKE STANDBY"),
    WAKE_DETECTED("WAKE DETECTED"),
    COMMAND_CAPTURE("COMMAND MODE"),
    PAUSED_FOR_TTS("PAUSED (TTS)"),
    UNAVAILABLE("UNAVAILABLE")
}

enum class TtsEngineStatus(val label: String) {
    INITIALIZING("INITIALIZING"),
    READY("READY"),
    SPEAKING("SPEAKING"),
    MUTED("MUTED"),
    ERROR("ERROR")
}

enum class AppLanguage(
    val bcp47Tag: String,
    val shortLabel: String,
    val displayName: String,
    val locale: Locale
) {
    ENGLISH_IN(
        bcp47Tag = "en-IN",
        shortLabel = "EN",
        displayName = "English (India)",
        locale = Locale.forLanguageTag("en-IN")
    ),
    KANNADA_IN(
        bcp47Tag = "kn-IN",
        shortLabel = "ಕನ್ನಡ",
        displayName = "Kannada (India)",
        locale = Locale.forLanguageTag("kn-IN")
    );

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            return entries.firstOrNull { it.bcp47Tag.equals(tag, ignoreCase = true) } ?: ENGLISH_IN
        }
    }
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM
}

enum class ResponseSource(val badge: String) {
    LOCAL_COMMAND("LOCAL"),
    GEMINI_API("GEMINI"),
    SYSTEM_GREETING("GREETING"),
    SYSTEM_INFO("SYSTEM")
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val source: ResponseSource = ResponseSource.SYSTEM_INFO,
    val intentTag: String? = null
)

enum class DiagnosticLogLevel(val code: String) {
    INFO("INFO"),
    WAKE("WAKE"),
    INTENT("INTENT"),
    API("API"),
    TTS("TTS"),
    ERROR("ERROR")
}

data class DiagnosticLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val level: DiagnosticLogLevel,
    val tag: String,
    val message: String
)

data class ParsedIntentReport(
    val inputText: String,
    val intentType: String,
    val parametersSummary: String,
    val source: ResponseSource,
    val latencyMs: Long,
    val responsePreview: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class DrawableAssetStatus(
    val resourceName: String,
    val description: String,
    val isPresent: Boolean,
    val resourceId: Int
)

data class NetworkDiagnosticState(
    val isConnected: Boolean = false,
    val transportLabel: String = "OFFLINE"
)

data class AssistantSettings(
    val userName: String = "",
    val isLoggedIn: Boolean = false,
    val autoSpeakOnLaunch: Boolean = true,
    val apiKey: String = "",
    val modelName: String = DEFAULT_GEMINI_MODEL,
    val systemInstructions: String = DEFAULT_SYSTEM_INSTRUCTIONS,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val language: AppLanguage = AppLanguage.ENGLISH_IN,
    val autoSpeakReplies: Boolean = true,
    val wakeWordEnabled: Boolean = true,
    val customPhotoUri: String? = null,
    val customPhotoLocalPath: String? = null
) {
    val effectiveUserName: String
        get() = userName.trim().ifEmpty { DEFAULT_USER_NAME }

    val apiKeyConfigured: Boolean
        get() = apiKey.isNotBlank()

    fun buildStartupGreeting(): String {
        return "Hey $effectiveUserName, your assistant is ready"
    }

    companion object {
        const val DEFAULT_USER_NAME = "Mantu"
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
        val RECOMMENDED_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-pro",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite"
        )
        const val DEFAULT_SYSTEM_INSTRUCTIONS =
            "You are Mantu Assistant (Developed by Mantu), a crisp, intelligent, voice-first Android HUD assistant. Keep spoken answers concise, accurate, friendly, and clear without markdown symbols or excessive formatting."
    }
}
