package com.example.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiGenerateRequest
    ): Response<GeminiGenerateResponse>
}

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(
    @Json(name = "system_instruction")
    val systemInstruction: GeminiContent? = null,
    @Json(name = "contents")
    val contents: List<GeminiContent>,
    @Json(name = "generationConfig")
    val generationConfig: GeminiGenerationConfig? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "role")
    val role: String? = null,
    @Json(name = "parts")
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text")
    val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "temperature")
    val temperature: Float = 0.7f,
    @Json(name = "maxOutputTokens")
    val maxOutputTokens: Int = 512
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(
    @Json(name = "candidates")
    val candidates: List<GeminiCandidate>? = null,
    @Json(name = "error")
    val error: GeminiApiError? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content")
    val content: GeminiContent? = null,
    @Json(name = "finishReason")
    val finishReason: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiApiError(
    @Json(name = "code")
    val code: Int? = null,
    @Json(name = "message")
    val message: String? = null,
    @Json(name = "status")
    val status: String? = null
)
