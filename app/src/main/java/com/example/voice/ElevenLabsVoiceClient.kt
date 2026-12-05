package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.remote.NetworkChecker
import com.example.ui.model.ElevenLabsModelOption
import com.example.ui.model.MaleVoiceOption
import com.example.ui.model.VoiceEngineProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

data class ElevenLabsConfig(
    val provider: VoiceEngineProvider = VoiceEngineProvider.ELEVENLABS,
    val apiKey: String = "",
    val voiceId: String = DEFAULT_ELEVENLABS_VOICE_ID,
    val modelId: String = DEFAULT_ELEVENLABS_MODEL_ID,
    val stability: Float = 0.50f,
    val similarityBoost: Float = 0.75f
) {
    companion object {
        const val DEFAULT_ELEVENLABS_VOICE_ID = "JBFqnCBsd6RMkjVDRZzb" // George (Warm Male)
        const val DEFAULT_ELEVENLABS_MODEL_ID = "eleven_multilingual_v2"
    }
}

val supportedElevenLabsModels: List<ElevenLabsModelOption> = listOf(
    ElevenLabsModelOption(
        id = "eleven_multilingual_v2",
        displayName = "Multilingual v2",
        description = "Natural Bengali & English male voice clarity"
    ),
    ElevenLabsModelOption(
        id = "eleven_flash_v2_5",
        displayName = "Flash v2.5",
        description = "Ultra-low latency bilingual speech (~75ms)"
    ),
    ElevenLabsModelOption(
        id = "eleven_turbo_v2_5",
        displayName = "Turbo v2.5",
        description = "Fast high-quality conversational voice"
    ),
    ElevenLabsModelOption(
        id = "eleven_monolingual_v1",
        displayName = "English v1",
        description = "Legacy English-only model"
    )
)

val presetElevenLabsMaleVoices: List<MaleVoiceOption> = listOf(
    MaleVoiceOption(
        id = "JBFqnCBsd6RMkjVDRZzb",
        displayName = "George • Warm Male (Multilingual)",
        localeTag = "bn/en",
        isConfirmedMale = true,
        isNetworkVoice = true
    ),
    MaleVoiceOption(
        id = "pNInz6obpgDQGcFmaJgB",
        displayName = "Adam • Deep Studio Male",
        localeTag = "bn/en",
        isConfirmedMale = true,
        isNetworkVoice = true
    ),
    MaleVoiceOption(
        id = "TxGEqnHWrfWFTfGW9XjX",
        displayName = "Josh • Friendly Conversational Male",
        localeTag = "bn/en",
        isConfirmedMale = true,
        isNetworkVoice = true
    ),
    MaleVoiceOption(
        id = "ErXwobaYiN019PkySvjV",
        displayName = "Antoni • Natural Male Companion",
        localeTag = "bn/en",
        isConfirmedMale = true,
        isNetworkVoice = true
    ),
    MaleVoiceOption(
        id = "onwK4e9ZLuTAKqWW03F9",
        displayName = "Daniel • Clear Crisp Male",
        localeTag = "bn/en",
        isConfirmedMale = true,
        isNetworkVoice = true
    )
)

sealed class ElevenLabsException(val userMessageBn: String, cause: Throwable? = null) :
    Exception(userMessageBn, cause) {

    class MissingApiKey : ElevenLabsException(
        "ElevenLabs API Key সেট করা নেই। Settings → VOICE ENGINE থেকে আপনার API Key যোগ করুন।"
    )

    class InvalidApiKey : ElevenLabsException(
        "ElevenLabs API Key সঠিক নয়। অনুগ্রহ করে যাচাই করে আবার সেভ করুন।"
    )

    class InvalidVoiceId : ElevenLabsException(
        "নির্বাচিত ElevenLabs Voice ID সঠিক নয় বা পাওয়া যায়নি। Settings থেকে Voice ID পরিবর্তন করুন।"
    )

    class QuotaExceeded : ElevenLabsException(
        "আপনার ElevenLabs ক্রেডিট বা ভয়েস কোটা শেষ হয়ে গেছে। অ্যাকাউন্ট ব্যালেন্স পরীক্ষা করুন।"
    )

    class RateLimited : ElevenLabsException(
        "ElevenLabs API রেট লিমিট পূর্ণ হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
    )

    class UnsupportedLanguage(detail: String) : ElevenLabsException(detail)

    class NoInternet : ElevenLabsException(
        "ইন্টারনেট সংযোগ নেই। ElevenLabs ভয়েস তৈরি করতে নেটওয়ার্ক চালু করুন।"
    )

    class AudioGenerationFailed(detail: String? = null, cause: Throwable? = null) : ElevenLabsException(
        detail ?: "ElevenLabs থেকে ভয়েস অডিও তৈরি করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।",
        cause
    )

    class PlaybackFailed(cause: Throwable? = null) : ElevenLabsException(
        "অডিও প্লেব্যাক চালু করা যায়নি। ফোনের সাউন্ড বা মিডিয়া ফরম্যাট পরীক্ষা করুন।",
        cause
    )
}

data class ElevenLabsConnectionInfo(
    val statusMessageBn: String,
    val fetchedMaleVoices: List<MaleVoiceOption>
)

interface ElevenLabsApi {
    suspend fun testConnection(apiKey: String): Result<ElevenLabsConnectionInfo>
    suspend fun synthesizeSpeech(
        config: ElevenLabsConfig,
        text: String,
        speechSpeed: Float
    ): Result<ByteArray>
}

interface AudioClipPlayer {
    fun playMp3Bytes(
        bytes: ByteArray,
        onPlaybackStarted: () -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    )

    fun pause()
    fun resume(): Boolean
    fun stop()
    fun release()
}

class OkHttpElevenLabsApi(
    private val networkChecker: NetworkChecker,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) : ElevenLabsApi {

    override suspend fun testConnection(apiKey: String): Result<ElevenLabsConnectionInfo> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isEmpty()) {
                return@withContext Result.failure(ElevenLabsException.MissingApiKey())
            }
            if (!networkChecker.isInternetAvailable()) {
                return@withContext Result.failure(ElevenLabsException.NoInternet())
            }

            try {
                val userReq = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/user")
                    .get()
                    .header("xi-api-key", cleanKey)
                    .header("Accept", "application/json")
                    .build()

                val quotaHint = httpClient.newCall(userReq).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(mapHttpError(response.code, bodyStr))
                    }
                    parseQuotaSummary(bodyStr)
                }

                val voices = fetchAvailableMaleVoices(cleanKey)
                val combinedVoices = mergeVoiceLists(voices, presetElevenLabsMaleVoices)
                Result.success(
                    ElevenLabsConnectionInfo(
                        statusMessageBn = "ElevenLabs সংযুক্ত হয়েছে ($quotaHint)",
                        fetchedMaleVoices = combinedVoices
                    )
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: SocketTimeoutException) {
                Result.failure(
                    ElevenLabsException.AudioGenerationFailed(
                        "ElevenLabs সার্ভার থেকে উত্তর আসতে দেরি হচ্ছে। আবার চেষ্টা করুন।",
                        e
                    )
                )
            } catch (e: IOException) {
                Result.failure(
                    ElevenLabsException.AudioGenerationFailed(
                        "নেটওয়ার্ক ত্রুটি: ElevenLabs-এর সাথে সংযোগ করা যায়নি।",
                        e
                    )
                )
            } catch (t: Throwable) {
                Result.failure(ElevenLabsException.AudioGenerationFailed(cause = t))
            }
        }

    override suspend fun synthesizeSpeech(
        config: ElevenLabsConfig,
        text: String,
        speechSpeed: Float
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val cleanKey = config.apiKey.trim()
        if (cleanKey.isEmpty()) {
            return@withContext Result.failure(ElevenLabsException.MissingApiKey())
        }
        val cleanVoiceId = config.voiceId.trim()
        if (cleanVoiceId.isEmpty()) {
            return@withContext Result.failure(ElevenLabsException.InvalidVoiceId())
        }
        if (!networkChecker.isInternetAvailable()) {
            return@withContext Result.failure(ElevenLabsException.NoInternet())
        }

        val cleanText = SpeechTextFormatter.stripMarkdownForSpeech(text)
        if (cleanText.isBlank()) {
            return@withContext Result.failure(
                ElevenLabsException.AudioGenerationFailed("ভয়েস তৈরি করার মতো কোনো পাঠ্য পাওয়া যায়নি।")
            )
        }

        // Never translate Bengali into English; reject incompatible legacy monolingual model explicitly
        val hasBengali = SpeechTextFormatter.containsBengali(cleanText)
        if (hasBengali && config.modelId == "eleven_monolingual_v1") {
            return@withContext Result.failure(
                ElevenLabsException.UnsupportedLanguage(
                    "নির্বাচিত মডেল (English v1) বাংলা ভাষা সমর্থন করে না। বাংলা উচ্চারণের জন্য Settings → VOICE ENGINE থেকে Multilingual v2 বা Flash v2.5 নির্বাচন করুন অথবা Voice ID পরিবর্তন করুন।"
                )
            )
        }

        try {
            val url = "${baseUrl.trimEnd('/')}/text-to-speech/$cleanVoiceId"
            val payload = JSONObject().apply {
                put("text", cleanText)
                put("model_id", config.modelId.ifBlank { ElevenLabsConfig.DEFAULT_ELEVENLABS_MODEL_ID })
                put("voice_settings", JSONObject().apply {
                    put("stability", config.stability.coerceIn(0f, 1f).toDouble())
                    put("similarity_boost", config.similarityBoost.coerceIn(0f, 1f).toDouble())
                    put("speed", speechSpeed.coerceIn(0.7f, 1.2f).toDouble())
                })
            }

            val req = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("xi-api-key", cleanKey)
                .header("Accept", "audio/mpeg")
                .build()

            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty()
                    return@withContext Result.failure(mapHttpError(response.code, errBody))
                }
                val bytes = response.body?.bytes() ?: ByteArray(0)
                if (bytes.isEmpty()) {
                    return@withContext Result.failure(
                        ElevenLabsException.AudioGenerationFailed("ElevenLabs থেকে খালি অডিও পাওয়া গেছে।")
                    )
                }
                Result.success(bytes)
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: SocketTimeoutException) {
            Result.failure(
                ElevenLabsException.AudioGenerationFailed(
                    "অডিও জেনারেট করতে সময় বেশি লাগছে। আবার চেষ্টা করুন।",
                    e
                )
            )
        } catch (e: IOException) {
            Result.failure(
                ElevenLabsException.AudioGenerationFailed(
                    "নেটওয়ার্ক ত্রুটির কারণে ElevenLabs অডিও ডাউনলোড করা যায়নি।",
                    e
                )
            )
        } catch (t: Throwable) {
            Result.failure(ElevenLabsException.AudioGenerationFailed(cause = t))
        }
    }

    private fun fetchAvailableMaleVoices(cleanKey: String): List<MaleVoiceOption> {
        return try {
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/voices")
                .get()
                .header("xi-api-key", cleanKey)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val raw = response.body?.string().orEmpty()
                val root = JSONObject(raw)
                val arr = root.optJSONArray("voices") ?: return emptyList()
                val result = mutableListOf<MaleVoiceOption>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("voice_id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val labels = obj.optJSONObject("labels")
                    val gender = labels?.optString("gender").orEmpty().lowercase()
                    if (gender == "female") continue
                    val accent = labels?.optString("accent").orEmpty()
                    val isMale = gender == "male" ||
                        MaleVoiceSelector.isConfirmedMaleVoice(
                            TtsVoiceDescriptor(name = name, localeTag = "en")
                        )
                    val tag = if (accent.isNotBlank()) "bn/en • $accent" else "bn/en"
                    result.add(
                        MaleVoiceOption(
                            id = id,
                            displayName = if (isMale) "$name • Male" else name,
                            localeTag = tag,
                            isConfirmedMale = isMale,
                            isNetworkVoice = true
                        )
                    )
                }
                result
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun mergeVoiceLists(
        fetched: List<MaleVoiceOption>,
        presets: List<MaleVoiceOption>
    ): List<MaleVoiceOption> {
        val seen = LinkedHashMap<String, MaleVoiceOption>()
        fetched.forEach { seen[it.id] = it }
        presets.forEach { if (!seen.containsKey(it.id)) seen[it.id] = it }
        return seen.values.toList()
    }

    private fun parseQuotaSummary(bodyStr: String): String {
        return try {
            val sub = JSONObject(bodyStr).optJSONObject("subscription")
            val used = sub?.optInt("character_count", -1) ?: -1
            val limit = sub?.optInt("character_limit", -1) ?: -1
            if (used >= 0 && limit > 0) {
                val remaining = (limit - used).coerceAtLeast(0)
                "বাকি অক্ষর: $remaining"
            } else {
                "সক্রিয়"
            }
        } catch (_: Throwable) {
            "সক্রিয়"
        }
    }

    private fun mapHttpError(code: Int, rawBody: String): ElevenLabsException {
        val lower = rawBody.lowercase()
        val detailMessage = extractDetailMessage(rawBody)
        return when {
            lower.contains("quota_exceeded") || lower.contains("exceeds your quota") ->
                ElevenLabsException.QuotaExceeded()
            lower.contains("voice_not_found") || (code == 404 && lower.contains("voice")) ||
                (code == 400 && lower.contains("voice_id")) ->
                ElevenLabsException.InvalidVoiceId()
            lower.contains("language") && (lower.contains("not supported") || lower.contains("unsupported")) ->
                ElevenLabsException.UnsupportedLanguage(
                    "নির্বাচিত ভয়েস বা মডেল এই ভাষা সমর্থন করে না। Settings থেকে Voice ID বা মডেল (Multilingual v2) পরিবর্তন করুন।"
                )
            code == 401 || code == 403 || lower.contains("invalid_api_key") ->
                ElevenLabsException.InvalidApiKey()
            code == 404 ->
                ElevenLabsException.InvalidVoiceId()
            code == 429 || lower.contains("rate_limit") || lower.contains("too many requests") ->
                ElevenLabsException.RateLimited()
            code == 402 ->
                ElevenLabsException.QuotaExceeded()
            else ->
                ElevenLabsException.AudioGenerationFailed(
                    if (detailMessage.isNotBlank()) {
                        "ElevenLabs ত্রুটি ($code): $detailMessage"
                    } else {
                        "ElevenLabs সার্ভার ত্রুটি (কোড: $code)। আবার চেষ্টা করুন।"
                    }
                )
        }
    }

    private fun extractDetailMessage(rawBody: String): String {
        return try {
            val root = JSONObject(rawBody)
            when (val detail = root.opt("detail")) {
                is JSONObject -> detail.optString("message").ifBlank { detail.optString("status") }
                is String -> detail
                else -> root.optString("message")
            }
        } catch (_: Throwable) {
            ""
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.elevenlabs.io/v1"
    }
}

class MediaPlayerAudioClipPlayer(
    context: Context
) : AudioClipPlayer {

    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var tempAudioFile: File? = null
    @Volatile
    private var isStopped = false

    override fun playMp3Bytes(
        bytes: ByteArray,
        onPlaybackStarted: () -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopInternal()
        isStopped = false
        try {
            val file = File.createTempFile("tohid_el_", ".mp3", appContext.cacheDir)
            file.writeBytes(bytes)
            tempAudioFile = file

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    if (isStopped) {
                        stopInternal()
                    } else {
                        try {
                            mp.start()
                            onPlaybackStarted()
                        } catch (t: Throwable) {
                            stopInternal()
                            onError(ElevenLabsException.PlaybackFailed(t).userMessageBn)
                        }
                    }
                }
                setOnCompletionListener {
                    stopInternal()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopInternal()
                    onError(ElevenLabsException.PlaybackFailed().userMessageBn)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (t: Throwable) {
            stopInternal()
            onError(ElevenLabsException.PlaybackFailed(t).userMessageBn)
        }
    }

    override fun pause() {
        try {
            if (mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: Throwable) {
        }
    }

    override fun resume(): Boolean {
        return try {
            val mp = mediaPlayer ?: return false
            mp.start()
            true
        } catch (_: Throwable) {
            false
        }
    }

    override fun stop() {
        isStopped = true
        stopInternal()
    }

    override fun release() {
        stop()
    }

    private fun stopInternal() {
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        }
        mediaPlayer = null
        try {
            tempAudioFile?.delete()
        } catch (_: Throwable) {
        }
        tempAudioFile = null
    }
}
