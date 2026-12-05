package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AssistantSettings
import com.example.model.DrawableAssetStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private val Context.mantuSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mantu_assistant_prefs"
)

class SettingsRepository(
    private val context: Context,
    private val cipher: SecureKeyCipher = SecureKeyCipher()
) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val AUTO_SPEAK_ON_LAUNCH = booleanPreferencesKey("auto_speak_on_launch")
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_gemini_api_key")
        val MODEL_NAME = stringPreferencesKey("gemini_model_name")
        val SYSTEM_INSTRUCTIONS = stringPreferencesKey("system_instructions")
        val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val CUSTOM_PHOTO_URI = stringPreferencesKey("custom_photo_uri")
        val CUSTOM_PHOTO_LOCAL_PATH = stringPreferencesKey("custom_photo_local_path")
    }

    val settingsFlow: Flow<AssistantSettings> = context.mantuSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val decryptedKey = cipher.decrypt(prefs[Keys.ENCRYPTED_API_KEY])
            val storedLocalPath = prefs[Keys.CUSTOM_PHOTO_LOCAL_PATH]
            val validLocalPath = storedLocalPath?.takeIf { File(it).exists() }
            AssistantSettings(
                userName = prefs[Keys.USER_NAME].orEmpty(),
                isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
                autoSpeakOnLaunch = prefs[Keys.AUTO_SPEAK_ON_LAUNCH] ?: true,
                apiKey = decryptedKey,
                modelName = prefs[Keys.MODEL_NAME]?.takeIf { it.isNotBlank() }
                    ?: AssistantSettings.DEFAULT_GEMINI_MODEL,
                systemInstructions = prefs[Keys.SYSTEM_INSTRUCTIONS]?.takeIf { it.isNotBlank() }
                    ?: AssistantSettings.DEFAULT_SYSTEM_INSTRUCTIONS,
                ttsSpeechRate = (prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f).coerceIn(0.5f, 2.0f),
                ttsPitch = (prefs[Keys.TTS_PITCH] ?: 1.0f).coerceIn(0.5f, 2.0f),
                language = AppLanguage.fromTag(prefs[Keys.LANGUAGE_CODE]),
                autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: true,
                wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: true,
                customPhotoUri = prefs[Keys.CUSTOM_PHOTO_URI]?.takeIf { it.isNotBlank() },
                customPhotoLocalPath = validLocalPath
            )
        }

    suspend fun completeLogin(rawName: String, useDefaultIfBlank: Boolean = true) {
        val cleaned = rawName.trim()
        val finalName = if (cleaned.isEmpty() && useDefaultIfBlank) {
            AssistantSettings.DEFAULT_USER_NAME
        } else {
            cleaned
        }
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = finalName
            prefs[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun updateUserName(rawName: String) {
        val cleaned = rawName.trim().ifEmpty { AssistantSettings.DEFAULT_USER_NAME }
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleaned
            prefs[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun logoutAndResetUser() {
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = ""
            prefs[Keys.IS_LOGGED_IN] = false
        }
    }

    suspend fun setAutoSpeakOnLaunch(enabled: Boolean) {
        context.mantuSettingsDataStore.edit { it[Keys.AUTO_SPEAK_ON_LAUNCH] = enabled }
    }

    suspend fun saveGeminiApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        context.mantuSettingsDataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.ENCRYPTED_API_KEY)
            } else {
                prefs[Keys.ENCRYPTED_API_KEY] = cipher.encrypt(trimmed)
            }
        }
    }

    suspend fun saveModelAndInstructions(modelName: String, instructions: String) {
        val cleanModel = modelName.trim().ifEmpty { AssistantSettings.DEFAULT_GEMINI_MODEL }
        val cleanInstructions = instructions.trim().ifEmpty {
            AssistantSettings.DEFAULT_SYSTEM_INSTRUCTIONS
        }
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.MODEL_NAME] = cleanModel
            prefs[Keys.SYSTEM_INSTRUCTIONS] = cleanInstructions
        }
    }

    suspend fun updateSpeechRate(rate: Float) {
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.TTS_SPEECH_RATE] = rate.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun updateSpeechPitch(pitch: Float) {
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.TTS_PITCH] = pitch.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.bcp47Tag
        }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK_REPLIES] = enabled
        }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.mantuSettingsDataStore.edit { prefs ->
            prefs[Keys.WAKE_WORD_ENABLED] = enabled
        }
    }

    suspend fun saveCustomPhoto(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            // Attempt to persist URI read permission when supported by the document provider
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            // Copy photo bytes to app-private storage so avatar renders reliably across restarts
            val targetFile = File(context.filesDir, "mantu_profile_avatar.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected image stream.")

            context.mantuSettingsDataStore.edit { prefs ->
                prefs[Keys.CUSTOM_PHOTO_URI] = uri.toString()
                prefs[Keys.CUSTOM_PHOTO_LOCAL_PATH] = targetFile.absolutePath
            }
            targetFile.absolutePath
        }
    }

    suspend fun clearCustomPhoto() = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, "mantu_profile_avatar.jpg")
            if (file.exists()) file.delete()
        }
        context.mantuSettingsDataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_PHOTO_URI)
            prefs.remove(Keys.CUSTOM_PHOTO_LOCAL_PATH)
        }
    }

    /**
     * Safely resolves optional user-supplied drawables in res/drawable by name without failing
     * compilation if those files are absent.
     */
    @SuppressLint("DiscouragedApi")
    fun inspectDrawableAssets(): List<DrawableAssetStatus> {
        val candidates = listOf(
            "mantu_avatar" to "Primary custom drawable avatar (res/drawable/mantu_avatar.*)",
            "assistant_avatar" to "Alternate drawable avatar (res/drawable/assistant_avatar.*)",
            "assistant_banner" to "Optional HUD banner drawable (res/drawable/assistant_banner.*)",
            "ic_launcher_foreground" to "Built-in futuristic HUD emblem fallback"
        )
        return candidates.map { (name, description) ->
            val resId = context.resources.getIdentifier(name, "drawable", context.packageName)
            DrawableAssetStatus(
                resourceName = name,
                description = description,
                isPresent = resId != 0,
                resourceId = resId
            )
        }
    }

    fun resolveOptionalCustomDrawableId(): Int? {
        val customNames = listOf("mantu_avatar", "assistant_avatar")
        for (name in customNames) {
            @SuppressLint("DiscouragedApi")
            val id = context.resources.getIdentifier(name, "drawable", context.packageName)
            if (id != 0) return id
        }
        return null
    }
}
