package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class ExternalTtsConfig(
    val enabled: Boolean = false,
    val endpointUrl: String = "",
    val apiKey: String = "",
    val voiceId: String = "onyx"
) {
    val isConfigured: Boolean
        get() = enabled && endpointUrl.trim().startsWith("http")
}

interface ExternalVoicePlayer {
    suspend fun synthesizeAndPlay(
        config: ExternalTtsConfig,
        text: String,
        speechRate: Float,
        onStart: () -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ): Boolean

    fun pause()
    fun resume(): Boolean
    fun stop()
    fun release()
}

/**
 * Configurable external HTTP Male TTS provider (supports OpenAI-compatible
 * `/v1/audio/speech` endpoints or any HTTP TTS endpoint returning MP3/WAV/OGG audio).
 * Used as an alternative male voice backend when device Android TTS lacks a
 * suitable Bengali male voice or when the user enables external male voice output.
 */
class OkHttpExternalVoicePlayer(
    context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()
) : ExternalVoicePlayer {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null
    private var tempAudioFile: File? = null
    @Volatile
    private var isStoppedOrReleased = false

    override suspend fun synthesizeAndPlay(
        config: ExternalTtsConfig,
        text: String,
        speechRate: Float,
        onStart: () -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        if (!config.isConfigured || text.isBlank()) return false
        isStoppedOrReleased = false

        val audioBytes = withContext(Dispatchers.IO) {
            fetchAudioBytes(config, text, speechRate)
        }

        if (isStoppedOrReleased) return true

        return audioBytes.fold(
            onSuccess = { bytes ->
                withContext(Dispatchers.Main) {
                    if (isStoppedOrReleased) return@withContext true
                    playBytesWithMediaPlayer(bytes, onStart, onCompleted, onError)
                }
                true
            },
            onFailure = { err ->
                mainHandler.post {
                    onError("বাহ্যিক পুরুষ TTS সার্ভার থেকে অডিও আনতে ব্যর্থ: ${err.message ?: "নেটওয়ার্ক ত্রুটি"}")
                }
                false
            }
        )
    }

    internal fun fetchAudioBytes(
        config: ExternalTtsConfig,
        text: String,
        speechRate: Float
    ): Result<ByteArray> {
        return runCatching {
            val endpoint = config.endpointUrl.trim()
            val payload = JSONObject().apply {
                put("model", "tts-1")
                put("input", text)
                put("voice", config.voiceId.ifBlank { "onyx" })
                put("speed", speechRate.coerceIn(0.6f, 1.6f).toDouble())
                put("response_format", "mp3")
            }

            val reqBuilder = Request.Builder()
                .url(endpoint)
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "audio/mpeg, audio/*")

            if (config.apiKey.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${config.apiKey.trim()}")
            }

            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val bytes = response.body?.bytes() ?: ByteArray(0)
                if (bytes.isEmpty()) {
                    error("খালি অডিও রেসপন্স")
                }
                bytes
            }
        }
    }

    private fun playBytesWithMediaPlayer(
        bytes: ByteArray,
        onStart: () -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopMediaPlayerOnly()
        try {
            val file = File.createTempFile("tohid_tts_", ".mp3", appContext.cacheDir)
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
                    if (isStoppedOrReleased) {
                        stopMediaPlayerOnly()
                    } else {
                        onStart()
                        mp.start()
                    }
                }
                setOnCompletionListener {
                    stopMediaPlayerOnly()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stopMediaPlayerOnly()
                    onError("অডিও প্লেব্যাক চালু করা যায়নি।")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (t: Throwable) {
            stopMediaPlayerOnly()
            onError("বাহ্যিক TTS অডিও চালাতে সমস্যা হয়েছে: ${t.message ?: ""}")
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
        isStoppedOrReleased = true
        stopMediaPlayerOnly()
    }

    override fun release() {
        stop()
    }

    private fun stopMediaPlayerOnly() {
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
