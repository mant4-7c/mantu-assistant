package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.DiagnosticLogger
import com.example.model.AppLanguage
import com.example.model.AssistantSettings
import com.example.model.ChatMessage
import com.example.model.MessageRole
import com.example.model.NetworkDiagnosticState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface GeminiResult {
    data class Success(
        val replyText: String,
        val modelUsed: String,
        val latencyMs: Long
    ) : GeminiResult

    data class Failure(
        val userFacingMessage: String,
        val technicalDetail: String,
        val latencyMs: Long
    ) : GeminiResult
}

class GeminiRepository(
    private val context: Context,
    private val logger: DiagnosticLogger
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor { line ->
                if (!line.contains("x-goog-api-key", ignoreCase = true)) {
                    logger.api("HTTP", line.take(180))
                }
            }.apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("x-goog-api-key")
            }
        )
        .build()

    private val apiService: GeminiApiService = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GeminiApiService::class.java)

    fun currentNetworkState(): NetworkDiagnosticState {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkDiagnosticState(false, "UNAVAILABLE")
        val activeNetwork = cm.activeNetwork ?: return NetworkDiagnosticState(false, "OFFLINE")
        val caps = cm.getNetworkCapabilities(activeNetwork)
            ?: return NetworkDiagnosticState(false, "OFFLINE")
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return NetworkDiagnosticState(false, "OFFLINE")

        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "ONLINE (WI-FI)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "ONLINE (CELLULAR)"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ONLINE (ETHERNET)"
            else -> "ONLINE"
        }
        return NetworkDiagnosticState(true, transport)
    }

    fun observeNetworkState(): Flow<NetworkDiagnosticState> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        trySend(currentNetworkState())

        if (cm == null) {
            close()
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentNetworkState())
            }

            override fun onLost(network: Network) {
                trySend(currentNetworkState())
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                trySend(currentNetworkState())
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching { cm.registerNetworkCallback(request, callback) }
            .onFailure { logger.error("NET", "NetworkCallback registration failed: ${it.message}") }

        awaitClose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    suspend fun generateReply(
        userPrompt: String,
        sessionHistory: List<ChatMessage>,
        settings: AssistantSettings
    ): GeminiResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            val elapsed = System.currentTimeMillis() - startMs
            logger.error("API", "Gemini API key not configured.")
            return@withContext GeminiResult.Failure(
                userFacingMessage = "Gemini API key is not configured yet. Open Technical Panel to save your API key.",
                technicalDetail = "MISSING_API_KEY",
                latencyMs = elapsed
            )
        }

        val netState = currentNetworkState()
        if (!netState.isConnected) {
            val elapsed = System.currentTimeMillis() - startMs
            logger.error("API", "Network offline; cannot reach Gemini endpoint.")
            return@withContext GeminiResult.Failure(
                userFacingMessage = "No internet connection detected. Local device commands still work offline.",
                technicalDetail = "NETWORK_OFFLINE",
                latencyMs = elapsed
            )
        }

        val model = settings.modelName.trim().ifEmpty { AssistantSettings.DEFAULT_GEMINI_MODEL }
        val languageDirective = when (settings.language) {
            AppLanguage.KANNADA_IN ->
                "Respond naturally in Kannada (kn-IN) unless the user explicitly asks for English. Keep phrasing clear for Text-to-Speech."
            AppLanguage.ENGLISH_IN ->
                "Respond concisely in clear English (en-IN) suitable for spoken Text-to-Speech playback."
        }
        val combinedInstructions = buildString {
            append(settings.systemInstructions.trim())
            append("\nCurrent operator name: ${settings.effectiveUserName}.")
            append("\n$languageDirective")
            append("\nAvoid markdown asterisks, bullet symbols, or code fences unless requested.")
        }

        // Convert recent session chat history (up to last 16 user/assistant turns) into Gemini contents
        val historyContents = sessionHistory
            .filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
            .takeLast(16)
            .map { msg ->
                GeminiContent(
                    role = if (msg.role == MessageRole.USER) "user" else "model",
                    parts = listOf(GeminiPart(text = msg.text))
                )
            }
            .toMutableList()

        // Ensure latest user prompt is present at the end of contents
        val lastEntry = historyContents.lastOrNull()
        if (lastEntry == null || lastEntry.role != "user" || lastEntry.parts.firstOrNull()?.text != userPrompt) {
            historyContents.add(
                GeminiContent(
                    role = "user",
                    parts = listOf(GeminiPart(text = userPrompt))
                )
            )
        }

        val request = GeminiGenerateRequest(
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = combinedInstructions))
            ),
            contents = historyContents,
            generationConfig = GeminiGenerationConfig(
                temperature = 0.7f,
                maxOutputTokens = 512
            )
        )

        logger.api("GEMINI", "POST models/$model:generateContent (turns=${historyContents.size})")

        return@withContext try {
            val response = apiService.generateContent(
                model = model,
                apiKey = apiKey,
                request = request
            )
            val elapsed = System.currentTimeMillis() - startMs

            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.mapNotNull { it.text }
                    ?.joinToString("\n")
                    ?.trim()

                if (!text.isNullOrBlank()) {
                    logger.api("GEMINI", "200 OK in ${elapsed}ms (${text.length} chars)")
                    GeminiResult.Success(
                        replyText = text,
                        modelUsed = model,
                        latencyMs = elapsed
                    )
                } else {
                    val finishReason = body?.candidates?.firstOrNull()?.finishReason ?: "EMPTY"
                    logger.error("GEMINI", "Empty response candidate (finishReason=$finishReason)")
                    GeminiResult.Failure(
                        userFacingMessage = "I received an empty response from Gemini. Please try rephrasing.",
                        technicalDetail = "EMPTY_CANDIDATE:$finishReason",
                        latencyMs = elapsed
                    )
                }
            } else {
                val rawError = response.errorBody()?.string().orEmpty()
                val parsedError = runCatching {
                    moshi.adapter(GeminiGenerateResponse::class.java).fromJson(rawError)?.error?.message
                }.getOrNull()
                val detail = parsedError ?: "HTTP ${response.code()} ${response.message()}"
                logger.error("GEMINI", "Error ${response.code()}: $detail")

                val friendly = when (response.code()) {
                    400 -> "Gemini rejected the request ($detail). Verify the selected model name in Technical Panel."
                    401, 403 -> "Invalid or unauthorized Gemini API key. Check your key in Technical Panel."
                    404 -> "Model '$model' was not found. Switch to gemini-2.5-flash in Technical Panel."
                    429 -> "Gemini API rate limit reached. Please wait a moment and try again."
                    else -> "Gemini API returned error ${response.code()}: $detail"
                }
                GeminiResult.Failure(
                    userFacingMessage = friendly,
                    technicalDetail = "HTTP_${response.code()}: $detail",
                    latencyMs = elapsed
                )
            }
        } catch (ioe: IOException) {
            val elapsed = System.currentTimeMillis() - startMs
            logger.error("GEMINI", "Network I/O error: ${ioe.message}")
            GeminiResult.Failure(
                userFacingMessage = "Network error while contacting Gemini. Please check your connection.",
                technicalDetail = "IO_ERROR: ${ioe.message}",
                latencyMs = elapsed
            )
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - startMs
            logger.error("GEMINI", "Unexpected API error: ${e.message}")
            GeminiResult.Failure(
                userFacingMessage = "Unable to complete the Gemini request: ${e.message ?: "unknown error"}.",
                technicalDetail = "EXCEPTION: ${e.javaClass.simpleName}: ${e.message}",
                latencyMs = elapsed
            )
        }
    }
}
