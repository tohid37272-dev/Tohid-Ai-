package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

interface NetworkChecker {
    fun isInternetAvailable(): Boolean
}

class AndroidNetworkChecker(private val context: Context) : NetworkChecker {
    override fun isInternetAvailable(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            true
        }
    }
}

interface GeminiClient {
    suspend fun testConnection(apiKey: String, modelId: String): Result<String>
    fun streamChatResponse(
        apiKey: String,
        modelId: String,
        history: List<GeminiTurn>,
        systemInstruction: String
    ): Flow<GeminiStreamEvent>
}

@JsonClass(generateAdapter = true)
data class GeminiPartDto(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContentDto(
    val role: String? = null,
    val parts: List<GeminiPartDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfigDto(
    val temperature: Double = 0.7,
    val maxOutputTokens: Int = 2048
)

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequestDto(
    val systemInstruction: GeminiContentDto? = null,
    val contents: List<GeminiContentDto>,
    val generationConfig: GeminiGenerationConfigDto = GeminiGenerationConfigDto()
)

@JsonClass(generateAdapter = true)
data class GeminiCandidateDto(
    val content: GeminiContentDto? = null,
    val finishReason: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiErrorDetailDto(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiErrorEnvelopeDto(
    val error: GeminiErrorDetailDto? = null
)

@JsonClass(generateAdapter = true)
data class GeminiStreamChunkDto(
    val candidates: List<GeminiCandidateDto>? = null,
    val error: GeminiErrorDetailDto? = null
)

class OkHttpGeminiClient(
    private val networkChecker: NetworkChecker,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val okHttpClient: OkHttpClient = defaultOkHttpClient()
) : GeminiClient {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val requestAdapter = moshi.adapter(GeminiGenerateRequestDto::class.java)
    private val chunkAdapter = moshi.adapter(GeminiStreamChunkDto::class.java)
    private val errorAdapter = moshi.adapter(GeminiErrorEnvelopeDto::class.java)

    override suspend fun testConnection(apiKey: String, modelId: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext Result.failure(GeminiException.MissingApiKey())
            }
            if (!networkChecker.isInternetAvailable()) {
                return@withContext Result.failure(GeminiException.NoInternet())
            }

            val cleanModel = modelId.ifBlank { "gemini-2.5-flash" }
            val url = "${baseUrl.trimEnd('/')}/models/$cleanModel"
            val request = Request.Builder()
                .url(url)
                .header(HEADER_API_KEY, cleanKey)
                .get()
                .build()

            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        Result.success("সংযুক্ত সফল হয়েছে ($cleanModel)")
                    } else {
                        Result.failure(mapHttpError(response.code, bodyText))
                    }
                }
            } catch (e: SocketTimeoutException) {
                Result.failure(GeminiException.Timeout(e))
            } catch (e: UnknownHostException) {
                Result.failure(GeminiException.NoInternet(e))
            } catch (e: IOException) {
                Result.failure(GeminiException.NoInternet(e))
            } catch (e: Throwable) {
                Result.failure(GeminiException.MalformedResponse(e))
            }
        }

    override fun streamChatResponse(
        apiKey: String,
        modelId: String,
        history: List<GeminiTurn>,
        systemInstruction: String
    ): Flow<GeminiStreamEvent> = flow {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) {
            throw GeminiException.MissingApiKey()
        }
        if (history.isEmpty() || history.last().text.isBlank()) {
            throw GeminiException.EmptyMessage()
        }
        if (!networkChecker.isInternetAvailable()) {
            throw GeminiException.NoInternet()
        }

        val cleanModel = modelId.ifBlank { "gemini-2.5-flash" }
        val payload = GeminiGenerateRequestDto(
            systemInstruction = GeminiContentDto(
                role = "user",
                parts = listOf(GeminiPartDto(text = systemInstruction))
            ),
            contents = history.map { turn ->
                GeminiContentDto(
                    role = turn.role,
                    parts = listOf(GeminiPartDto(text = turn.text))
                )
            }
        )
        val jsonBody = requestAdapter.toJson(payload)
        val url = "${baseUrl.trimEnd('/')}/models/$cleanModel:streamGenerateContent?alt=sse"

        var attempt = 0
        val maxAttempts = 2
        var lastError: Throwable? = null

        while (attempt < maxAttempts) {
            attempt++
            var emittedAnyToken = false
            try {
                val request = Request.Builder()
                    .url(url)
                    .header(HEADER_API_KEY, cleanKey)
                    .header("Accept", "text/event-stream")
                    .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        val mapped = mapHttpError(response.code, errBody)
                        if (response.code >= 500 && attempt < maxAttempts) {
                            lastError = mapped
                            return@use
                        }
                        throw mapped
                    }

                    val body = response.body ?: throw GeminiException.MalformedResponse()
                    val fullBuilder = StringBuilder()
                    val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
                    val eventBuffer = StringBuilder()

                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val current = line ?: continue
                        if (current.startsWith("data:")) {
                            val dataPart = current.removePrefix("data:").trimStart()
                            if (dataPart.isNotEmpty() && dataPart != "[DONE]") {
                                eventBuffer.append(dataPart)
                            }
                        } else if (current.isBlank() && eventBuffer.isNotEmpty()) {
                            val jsonEvent = eventBuffer.toString()
                            eventBuffer.clear()
                            val chunkText = parseStreamChunk(jsonEvent)
                            if (chunkText.isNotEmpty()) {
                                emittedAnyToken = true
                                fullBuilder.append(chunkText)
                                emit(GeminiStreamEvent.Delta(chunkText))
                            }
                        }
                    }

                    if (eventBuffer.isNotEmpty()) {
                        val remaining = eventBuffer.toString()
                        eventBuffer.clear()
                        val chunkText = parseStreamChunk(remaining)
                        if (chunkText.isNotEmpty()) {
                            emittedAnyToken = true
                            fullBuilder.append(chunkText)
                            emit(GeminiStreamEvent.Delta(chunkText))
                        }
                    }

                    val completedText = fullBuilder.toString().trim()
                    if (completedText.isEmpty()) {
                        throw GeminiException.MalformedResponse()
                    }
                    emit(GeminiStreamEvent.Completed(completedText))
                    return@flow
                }
            } catch (e: GeminiException) {
                if (e is GeminiException.ServerError && !emittedAnyToken && attempt < maxAttempts) {
                    lastError = e
                } else {
                    throw e
                }
            } catch (e: SocketTimeoutException) {
                val timeoutEx = GeminiException.Timeout(e)
                if (!emittedAnyToken && attempt < maxAttempts) {
                    lastError = timeoutEx
                } else {
                    throw timeoutEx
                }
            } catch (e: UnknownHostException) {
                throw GeminiException.NoInternet(e)
            } catch (e: IOException) {
                val ioEx = GeminiException.NoInternet(e)
                if (!emittedAnyToken && attempt < maxAttempts) {
                    lastError = ioEx
                } else {
                    throw ioEx
                }
            }

            if (attempt < maxAttempts) {
                delay(650L)
            }
        }

        throw lastError ?: GeminiException.ServerError()
    }.flowOn(Dispatchers.IO)

    private fun parseStreamChunk(jsonText: String): String {
        val parsed = try {
            chunkAdapter.fromJson(jsonText)
        } catch (e: Throwable) {
            throw GeminiException.MalformedResponse(e)
        } ?: throw GeminiException.MalformedResponse()

        parsed.error?.let { err ->
            throw mapHttpError(err.code ?: 500, jsonText)
        }

        val candidates = parsed.candidates.orEmpty()
        if (candidates.isEmpty()) return ""
        val parts = candidates.first().content?.parts.orEmpty()
        return parts.mapNotNull { it.text }.joinToString("")
    }

    private fun mapHttpError(statusCode: Int, bodyText: String): GeminiException {
        val errorDetail = try {
            errorAdapter.fromJson(bodyText)?.error
        } catch (_: Throwable) {
            null
        }
        val msg = errorDetail?.message.orEmpty().lowercase()
        val status = errorDetail?.status.orEmpty().uppercase()

        return when {
            statusCode == 401 || statusCode == 403 ||
                msg.contains("api key") || msg.contains("api_key_invalid") ||
                status == "PERMISSION_DENIED" || status == "UNAUTHENTICATED" ->
                GeminiException.InvalidApiKey()

            statusCode == 404 || msg.contains("model") && msg.contains("not found") ||
                status == "NOT_FOUND" ->
                GeminiException.UnsupportedModel()

            statusCode == 429 || status == "RESOURCE_EXHAUSTED" ||
                msg.contains("quota") || msg.contains("rate limit") ->
                GeminiException.QuotaExceeded()

            statusCode == 400 && (msg.contains("key") || msg.contains("invalid argument")) ->
                GeminiException.InvalidApiKey()

            statusCode == 400 ->
                GeminiException.UnsupportedModel()

            statusCode >= 500 ->
                GeminiException.ServerError()

            else ->
                GeminiException.MalformedResponse()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val HEADER_API_KEY = "x-goog-api-key"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultOkHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()
        }
    }
}
