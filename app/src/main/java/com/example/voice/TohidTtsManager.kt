package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.ui.model.MaleVoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class TtsEngineState(
    val isInitialized: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val availableMaleVoices: List<MaleVoiceOption> = emptyList(),
    val selectedVoiceName: String = "",
    val bengaliMaleVoiceWarning: String? = null,
    val errorMessage: String? = null
)

interface VoiceSynthesizer {
    val state: StateFlow<TtsEngineState>
    fun speak(
        text: String,
        preferredLanguage: String,
        speechRate: Float,
        pitch: Float,
        onCompleted: () -> Unit = {}
    )
    fun pause()
    fun resume()
    fun stop()
    fun selectMaleVoice(voiceName: String)
    fun refreshVoices(savedVoiceName: String = "", preferredLanguage: String = "English & বাংলা")
    fun release()
}

class AndroidVoiceSynthesizer(
    context: Context
) : VoiceSynthesizer {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _state = MutableStateFlow(TtsEngineState())
    override val state: StateFlow<TtsEngineState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var focusRequest: AudioFocusRequest? = null
    private var rawVoices: List<Voice> = emptyList()

    private var activeChunks: List<String> = emptyList()
    private var currentChunkIndex: Int = 0
    private var activeSessionId: String = ""
    private var activeSpeechRate: Float = 1.0f
    private var activePitch: Float = 0.95f
    private var activePreferredLanguage: String = "English & বাংলা"
    private var savedPreferredVoiceName: String = ""
    private var onPlaybackCompleted: (() -> Unit)? = null

    init {
        initTtsEngine()
    }

    private fun initTtsEngine() {
        try {
            tts = TextToSpeech(appContext) { status ->
                mainHandler.post {
                    if (status == TextToSpeech.SUCCESS) {
                        configureListener()
                        _state.update { it.copy(isInitialized = true, errorMessage = null) }
                        refreshVoices(savedPreferredVoiceName, activePreferredLanguage)
                    } else {
                        _state.update {
                            it.copy(
                                isInitialized = false,
                                errorMessage = "ডিভাইসের Text-to-Speech (TTS) ইঞ্জিন চালু করা যায়নি। অনুগ্রহ করে TTS সেটিংস পরীক্ষা করুন।"
                            )
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            _state.update {
                it.copy(
                    isInitialized = false,
                    errorMessage = "TTS সেবা এই ডিভাইসে উপলব্ধ নয়।"
                )
            }
        }
    }

    private fun configureListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith(activeSessionId)) return
                mainHandler.post {
                    _state.update { it.copy(isSpeaking = true, isPaused = false, errorMessage = null) }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith(activeSessionId)) return
                mainHandler.post {
                    if (_state.value.isPaused) return@post
                    val nextIndex = currentChunkIndex + 1
                    if (nextIndex < activeChunks.size) {
                        currentChunkIndex = nextIndex
                        speakCurrentChunk()
                    } else {
                        finishPlayback(invokeCallback = true)
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceError(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceError(utteranceId)
            }
        })
    }

    private fun handleUtteranceError(utteranceId: String?) {
        if (utteranceId == null || !utteranceId.startsWith(activeSessionId)) return
        mainHandler.post {
            finishPlayback(invokeCallback = true)
            _state.update {
                it.copy(errorMessage = "ভয়েস আউটপুট চালানোর সময় সমস্যা হয়েছে। অনুগ্রহ করে TTS সেটিংস দেখুন।")
            }
        }
    }

    override fun refreshVoices(savedVoiceName: String, preferredLanguage: String) {
        if (savedVoiceName.isNotBlank()) {
            savedPreferredVoiceName = savedVoiceName
        }
        activePreferredLanguage = preferredLanguage
        val engine = tts ?: return
        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }
        rawVoices = voices
        val descriptors = voices.map { voice ->
            TtsVoiceDescriptor(
                name = voice.name,
                localeTag = voice.locale?.toLanguageTag().orEmpty(),
                features = voice.features.orEmpty(),
                isNetworkRequired = voice.isNetworkConnectionRequired
            )
        }
        val needsBengali = preferredLanguage.contains("বাংলা")
        val selection = MaleVoiceSelector.selectVoices(
            allVoices = descriptors,
            needsBengali = needsBengali,
            preferredLanguageTag = if (needsBengali) "bn-BD" else "en-US",
            savedVoiceName = savedPreferredVoiceName
        )

        val chosen = selection.selectedVoice
        if (chosen != null) {
            applyVoiceByName(chosen.id)
        }

        _state.update {
            it.copy(
                availableMaleVoices = selection.availableMaleVoices,
                selectedVoiceName = chosen?.id.orEmpty(),
                bengaliMaleVoiceWarning = selection.bengaliMaleVoiceWarning
            )
        }
    }

    override fun selectMaleVoice(voiceName: String) {
        savedPreferredVoiceName = voiceName
        val applied = applyVoiceByName(voiceName)
        if (applied) {
            _state.update { it.copy(selectedVoiceName = voiceName, errorMessage = null) }
        }
    }

    private fun applyVoiceByName(voiceName: String): Boolean {
        val engine = tts ?: return false
        val target = rawVoices.firstOrNull { it.name == voiceName } ?: return false
        val descriptor = TtsVoiceDescriptor(
            name = target.name,
            localeTag = target.locale?.toLanguageTag().orEmpty(),
            features = target.features.orEmpty(),
            isNetworkRequired = target.isNetworkConnectionRequired
        )
        if (MaleVoiceSelector.isFemaleVoice(descriptor)) {
            return false
        }
        engine.voice = target
        return true
    }

    override fun speak(
        text: String,
        preferredLanguage: String,
        speechRate: Float,
        pitch: Float,
        onCompleted: () -> Unit
    ) {
        val cleanText = SpeechTextFormatter.stripMarkdownForSpeech(text)
        val chunks = SpeechTextFormatter.splitIntoSpeechChunks(cleanText)
        if (chunks.isEmpty()) {
            onCompleted()
            return
        }

        val engine = tts
        if (engine == null || !_state.value.isInitialized) {
            _state.update {
                it.copy(errorMessage = "TTS ইঞ্জিন এখনো প্রস্তুত নয়। কিছুক্ষণ পর আবার চেষ্টা করুন।")
            }
            onCompleted()
            return
        }

        val textHasBengali = SpeechTextFormatter.containsBengali(cleanText)
        activePreferredLanguage = preferredLanguage
        activeSpeechRate = speechRate.coerceIn(0.6f, 1.6f)
        // Slightly warm male baseline clamp when default pitch is used
        activePitch = pitch.coerceIn(0.65f, 1.25f)
        activeChunks = chunks
        currentChunkIndex = 0
        activeSessionId = "tohid_tts_${UUID.randomUUID()}"
        onPlaybackCompleted = onCompleted

        // Refresh and ensure a male/non-female voice matching the utterance language
        val descriptors = rawVoices.map { voice ->
            TtsVoiceDescriptor(
                name = voice.name,
                localeTag = voice.locale?.toLanguageTag().orEmpty(),
                features = voice.features.orEmpty(),
                isNetworkRequired = voice.isNetworkConnectionRequired
            )
        }
        val selection = MaleVoiceSelector.selectVoices(
            allVoices = descriptors,
            needsBengali = textHasBengali,
            preferredLanguageTag = if (textHasBengali) "bn-BD" else "en-US",
            savedVoiceName = savedPreferredVoiceName
        )

        val chosenVoice = selection.selectedVoice
        if (chosenVoice != null) {
            applyVoiceByName(chosenVoice.id)
        } else {
            val targetLocale = if (textHasBengali) Locale("bn", "BD") else Locale.US
            engine.language = targetLocale
        }

        if (selection.availableMaleVoices.isEmpty() && rawVoices.isNotEmpty()) {
            // Device strictly returned only female voices; avoid speaking with a female voice
            _state.update {
                it.copy(
                    isSpeaking = false,
                    isPaused = false,
                    bengaliMaleVoiceWarning = selection.bengaliMaleVoiceWarning
                )
            }
            onCompleted()
            return
        }

        _state.update {
            it.copy(
                availableMaleVoices = selection.availableMaleVoices,
                selectedVoiceName = chosenVoice?.id ?: it.selectedVoiceName,
                bengaliMaleVoiceWarning = selection.bengaliMaleVoiceWarning,
                isSpeaking = true,
                isPaused = false,
                errorMessage = null
            )
        }

        requestAudioFocus()
        engine.setSpeechRate(activeSpeechRate)
        engine.setPitch(activePitch)
        speakCurrentChunk()
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: return
        if (currentChunkIndex >= activeChunks.size) {
            finishPlayback(invokeCallback = true)
            return
        }
        val chunk = activeChunks[currentChunkIndex]
        val utteranceId = "${activeSessionId}_$currentChunkIndex"
        engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    override fun pause() {
        if (!_state.value.isSpeaking || activeChunks.isEmpty()) return
        // Invalidate current utterance session so onDone doesn't advance or clear state
        activeSessionId = "paused_${UUID.randomUUID()}"
        tts?.stop()
        abandonAudioFocus()
        _state.update { it.copy(isSpeaking = false, isPaused = true) }
    }

    override fun resume() {
        if (!_state.value.isPaused || activeChunks.isEmpty()) return
        val engine = tts ?: return
        activeSessionId = "tohid_tts_${UUID.randomUUID()}"
        requestAudioFocus()
        engine.setSpeechRate(activeSpeechRate)
        engine.setPitch(activePitch)
        _state.update { it.copy(isSpeaking = true, isPaused = false) }
        speakCurrentChunk()
    }

    override fun stop() {
        activeSessionId = "stopped_${UUID.randomUUID()}"
        activeChunks = emptyList()
        currentChunkIndex = 0
        onPlaybackCompleted = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        abandonAudioFocus()
        _state.update { it.copy(isSpeaking = false, isPaused = false) }
    }

    private fun finishPlayback(invokeCallback: Boolean) {
        val callback = onPlaybackCompleted
        activeChunks = emptyList()
        currentChunkIndex = 0
        onPlaybackCompleted = null
        abandonAudioFocus()
        _state.update { it.copy(isSpeaking = false, isPaused = false) }
        if (invokeCallback) {
            callback?.invoke()
        }
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .build()
            focusRequest = req
            manager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            manager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
    }

    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { manager.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            manager.abandonAudioFocus(null)
        }
    }

    override fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
    }
}
