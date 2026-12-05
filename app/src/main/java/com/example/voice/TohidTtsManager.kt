package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.remote.AndroidNetworkChecker
import com.example.ui.model.MaleVoiceOption
import com.example.ui.model.VoiceEngineProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class TtsEngineState(
    val isInitialized: Boolean = false,
    val isGeneratingVoice: Boolean = false,
    val isSpeaking: Boolean = false,
    val isPaused: Boolean = false,
    val availableMaleVoices: List<MaleVoiceOption> = emptyList(),
    val selectedVoiceName: String = "",
    val bengaliMaleVoiceWarning: String? = null,
    val errorMessage: String? = null,
    val isFatalError: Boolean = false,
    val activeEngineLabel: String = "ElevenLabs"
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
    fun configureElevenLabs(config: ElevenLabsConfig) = Unit
    fun configureExternalProvider(config: ExternalTtsConfig) = Unit
    fun release()
}

private data class PendingSpeechRequest(
    val text: String,
    val preferredLanguage: String,
    val speechRate: Float,
    val pitch: Float,
    val onCompleted: () -> Unit
)

class AndroidVoiceSynthesizer(
    context: Context,
    private val elevenLabsApi: ElevenLabsApi = OkHttpElevenLabsApi(AndroidNetworkChecker(context)),
    private val clipPlayer: AudioClipPlayer = MediaPlayerAudioClipPlayer(context),
    private val externalPlayer: ExternalVoicePlayer = OkHttpExternalVoicePlayer(context)
) : VoiceSynthesizer {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(TtsEngineState())
    override val state: StateFlow<TtsEngineState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var focusRequest: AudioFocusRequest? = null
    private var rawVoices: List<Voice> = emptyList()
    private var isInitializing = false
    private var attemptedGoogleEngineFallback = false

    private var activeChunks: List<String> = emptyList()
    private var currentChunkIndex: Int = 0
    private var activeSessionId: String = ""
    private var activeSpeechRate: Float = 1.0f
    private var activePitch: Float = 0.95f
    private var activePreferredLanguage: String = "English & বাংলা"
    private var savedPreferredVoiceName: String = ""
    private var onPlaybackCompleted: (() -> Unit)? = null
    private var pendingSpeech: PendingSpeechRequest? = null

    private var elevenLabsConfig: ElevenLabsConfig = ElevenLabsConfig()
    private var elevenLabsJob: Job? = null
    private var playingViaElevenLabs: Boolean = false
    private var elevenLabsChunks: List<String> = emptyList()
    private var elevenLabsChunkIndex: Int = 0

    private var externalConfig: ExternalTtsConfig = ExternalTtsConfig()
    private var externalJob: Job? = null
    private var playingViaExternal: Boolean = false

    private val mediaSpeechAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    init {
        initTtsEngine(enginePackage = null)
    }

    private fun initTtsEngine(enginePackage: String?) {
        isInitializing = true
        try {
            val listener = TextToSpeech.OnInitListener { status ->
                mainHandler.post {
                    isInitializing = false
                    if (status == TextToSpeech.SUCCESS) {
                        tts?.setAudioAttributes(mediaSpeechAttributes)
                        configureListener()
                        _state.update {
                            it.copy(
                                isInitialized = true,
                                errorMessage = null,
                                activeEngineLabel = resolveEngineLabel()
                            )
                        }
                        refreshVoices(savedPreferredVoiceName, activePreferredLanguage)
                        pendingSpeech?.let { queued ->
                            pendingSpeech = null
                            speak(
                                text = queued.text,
                                preferredLanguage = queued.preferredLanguage,
                                speechRate = queued.speechRate,
                                pitch = queued.pitch,
                                onCompleted = queued.onCompleted
                            )
                        }
                    } else if (!attemptedGoogleEngineFallback && enginePackage == null) {
                        attemptedGoogleEngineFallback = true
                        try {
                            tts?.shutdown()
                        } catch (_: Throwable) {
                        }
                        tts = null
                        initTtsEngine(enginePackage = "com.google.android.tts")
                    } else {
                        _state.update {
                            it.copy(
                                isInitialized = false,
                                errorMessage = if (elevenLabsConfig.provider == VoiceEngineProvider.ANDROID_TTS) {
                                    "ডিভাইসের Text-to-Speech (TTS) ইঞ্জিন চালু করা যায়নি। Settings থেকে Google Speech Services বা ElevenLabs নির্বাচন করুন।"
                                } else {
                                    it.errorMessage
                                }
                            )
                        }
                        pendingSpeech?.let { queued ->
                            pendingSpeech = null
                            if (elevenLabsConfig.provider == VoiceEngineProvider.ELEVENLABS || externalConfig.isConfigured) {
                                speak(
                                    text = queued.text,
                                    preferredLanguage = queued.preferredLanguage,
                                    speechRate = queued.speechRate,
                                    pitch = queued.pitch,
                                    onCompleted = queued.onCompleted
                                )
                            } else {
                                queued.onCompleted()
                            }
                        }
                    }
                }
            }
            tts = if (enginePackage.isNullOrBlank()) {
                TextToSpeech(appContext, listener)
            } else {
                TextToSpeech(appContext, listener, enginePackage)
            }
        } catch (_: Throwable) {
            isInitializing = false
            _state.update {
                it.copy(
                    isInitialized = false,
                    errorMessage = if (elevenLabsConfig.provider == VoiceEngineProvider.ANDROID_TTS) {
                        "TTS সেবা এই ডিভাইসে উপলব্ধ নয়।"
                    } else {
                        it.errorMessage
                    }
                )
            }
            pendingSpeech?.let { queued ->
                pendingSpeech = null
                queued.onCompleted()
            }
        }
    }

    private fun configureListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith(activeSessionId)) return
                mainHandler.post {
                    _state.update {
                        it.copy(
                            isGeneratingVoice = false,
                            isSpeaking = true,
                            isPaused = false
                        )
                    }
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

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId == null || !utteranceId.startsWith(activeSessionId)) return
                mainHandler.post {
                    if (!_state.value.isPaused) {
                        finishPlayback(invokeCallback = interrupted)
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
            _state.update {
                it.copy(
                    isGeneratingVoice = false,
                    isSpeaking = false,
                    errorMessage = "ভয়েস আউটপুট চালানোর সময় সমস্যা হয়েছে। অনুগ্রহ করে Voice Engine সেটিংস দেখুন।",
                    isFatalError = true
                )
            }
            finishPlayback(invokeCallback = false)
        }
    }

    override fun configureElevenLabs(config: ElevenLabsConfig) {
        elevenLabsConfig = config
        _state.update { it.copy(activeEngineLabel = resolveEngineLabel()) }
    }

    override fun configureExternalProvider(config: ExternalTtsConfig) {
        externalConfig = config
        _state.update { it.copy(activeEngineLabel = resolveEngineLabel()) }
    }

    private fun resolveEngineLabel(): String {
        return when {
            elevenLabsConfig.provider == VoiceEngineProvider.ELEVENLABS -> {
                val model = supportedElevenLabsModels
                    .firstOrNull { it.id == elevenLabsConfig.modelId }
                    ?.displayName ?: elevenLabsConfig.modelId
                "ElevenLabs ($model)"
            }
            externalConfig.isConfigured -> "External Male TTS (${externalConfig.voiceId})"
            else -> "Android Male TTS"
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
        return runCatching {
            engine.voice = target
            true
        }.getOrDefault(false)
    }

    override fun speak(
        text: String,
        preferredLanguage: String,
        speechRate: Float,
        pitch: Float,
        onCompleted: () -> Unit
    ) {
        val cleanText = SpeechTextFormatter.stripMarkdownForSpeech(text)
        if (cleanText.isBlank()) {
            onCompleted()
            return
        }

        // Stop any in-progress generation or playback before starting the new utterance
        stopInternal(clearPending = true)

        activePreferredLanguage = preferredLanguage
        activeSpeechRate = speechRate.coerceIn(0.6f, 1.6f)
        activePitch = pitch.coerceIn(0.65f, 1.25f)

        val mutedWarning = checkMediaVolumeMutedWarning()

        if (elevenLabsConfig.provider == VoiceEngineProvider.ELEVENLABS) {
            speakViaElevenLabs(cleanText, mutedWarning, onCompleted)
            return
        }

        if (externalConfig.isConfigured) {
            speakViaExternalProvider(cleanText, mutedWarning, onCompleted)
            return
        }

        speakViaAndroidTts(cleanText, text, preferredLanguage, speechRate, pitch, mutedWarning, onCompleted)
    }

    private fun speakViaElevenLabs(
        cleanText: String,
        mutedWarning: String?,
        onCompleted: () -> Unit
    ) {
        val chunks = SpeechTextFormatter.splitIntoSpeechChunks(cleanText, maxChunkLength = 750)
        if (chunks.isEmpty()) {
            onCompleted()
            return
        }

        val sessionId = "el_${UUID.randomUUID()}"
        activeSessionId = sessionId
        playingViaElevenLabs = true
        elevenLabsChunks = chunks
        elevenLabsChunkIndex = 0
        onPlaybackCompleted = onCompleted

        _state.update {
            it.copy(
                isGeneratingVoice = true,
                isSpeaking = false,
                isPaused = false,
                errorMessage = mutedWarning,
                isFatalError = false,
                activeEngineLabel = resolveEngineLabel()
            )
        }

        elevenLabsJob = scope.launch {
            playNextElevenLabsChunk(sessionId, mutedWarning)
        }
    }

    private fun playNextElevenLabsChunk(sessionId: String, mutedWarning: String?) {
        if (!playingViaElevenLabs || activeSessionId != sessionId) return
        if (elevenLabsChunkIndex >= elevenLabsChunks.size) {
            finishPlayback(invokeCallback = true)
            return
        }

        val chunkText = elevenLabsChunks[elevenLabsChunkIndex]
        _state.update {
            it.copy(
                isGeneratingVoice = true,
                isSpeaking = false,
                errorMessage = mutedWarning,
                isFatalError = false
            )
        }

        elevenLabsJob = scope.launch {
            val result = try {
                elevenLabsApi.synthesizeSpeech(
                    config = elevenLabsConfig,
                    text = chunkText,
                    speechSpeed = activeSpeechRate
                )
            } catch (ce: CancellationException) {
                throw ce
            }

            if (!playingViaElevenLabs || activeSessionId != sessionId) return@launch

            result.fold(
                onSuccess = { mp3Bytes ->
                    requestAudioFocus()
                    clipPlayer.playMp3Bytes(
                        bytes = mp3Bytes,
                        onPlaybackStarted = {
                            mainHandler.post {
                                if (!playingViaElevenLabs || activeSessionId != sessionId) return@post
                                _state.update {
                                    it.copy(
                                        isGeneratingVoice = false,
                                        isSpeaking = true,
                                        isPaused = false,
                                        errorMessage = mutedWarning,
                                        isFatalError = false
                                    )
                                }
                            }
                        },
                        onCompleted = {
                            mainHandler.post {
                                if (!playingViaElevenLabs || activeSessionId != sessionId) return@post
                                if (_state.value.isPaused) return@post
                                elevenLabsChunkIndex += 1
                                if (elevenLabsChunkIndex < elevenLabsChunks.size) {
                                    playNextElevenLabsChunk(sessionId, mutedWarning)
                                } else {
                                    finishPlayback(invokeCallback = true)
                                }
                            }
                        },
                        onError = { playErr ->
                            mainHandler.post {
                                if (activeSessionId != sessionId) return@post
                                _state.update {
                                    it.copy(
                                        isGeneratingVoice = false,
                                        isSpeaking = false,
                                        isPaused = false,
                                        errorMessage = playErr,
                                        isFatalError = true
                                    )
                                }
                                finishPlayback(invokeCallback = false)
                            }
                        }
                    )
                },
                onFailure = { error ->
                    val bnMsg = (error as? ElevenLabsException)?.userMessageBn
                        ?: ElevenLabsException.AudioGenerationFailed(cause = error).userMessageBn
                    _state.update {
                        it.copy(
                            isGeneratingVoice = false,
                            isSpeaking = false,
                            isPaused = false,
                            errorMessage = bnMsg,
                            isFatalError = true
                        )
                    }
                    finishPlayback(invokeCallback = false)
                }
            )
        }
    }

    private fun speakViaAndroidTts(
        cleanText: String,
        rawText: String,
        preferredLanguage: String,
        speechRate: Float,
        pitch: Float,
        mutedWarning: String?,
        onCompleted: () -> Unit
    ) {
        val chunks = SpeechTextFormatter.splitIntoSpeechChunks(cleanText)
        if (chunks.isEmpty()) {
            onCompleted()
            return
        }

        val engine = tts
        if (engine == null || !_state.value.isInitialized) {
            if (isInitializing) {
                pendingSpeech = PendingSpeechRequest(
                    text = rawText,
                    preferredLanguage = preferredLanguage,
                    speechRate = speechRate,
                    pitch = pitch,
                    onCompleted = onCompleted
                )
                return
            }
            pendingSpeech = PendingSpeechRequest(
                text = rawText,
                preferredLanguage = preferredLanguage,
                speechRate = speechRate,
                pitch = pitch,
                onCompleted = onCompleted
            )
            initTtsEngine(enginePackage = null)
            return
        }

        val voices = try {
            engine.voices?.toList().orEmpty()
        } catch (_: Throwable) {
            rawVoices
        }
        if (voices.isNotEmpty()) {
            rawVoices = voices
        }

        val descriptors = rawVoices.map { voice ->
            TtsVoiceDescriptor(
                name = voice.name,
                localeTag = voice.locale?.toLanguageTag().orEmpty(),
                features = voice.features.orEmpty(),
                isNetworkRequired = voice.isNetworkConnectionRequired
            )
        }
        val textHasBengali = SpeechTextFormatter.containsBengali(cleanText)
        val selection = MaleVoiceSelector.selectVoices(
            allVoices = descriptors,
            needsBengali = textHasBengali,
            preferredLanguageTag = if (textHasBengali) "bn-BD" else "en-US",
            savedVoiceName = savedPreferredVoiceName
        )

        val chosenForUtterance = selection.availableMaleVoices.firstOrNull { option ->
            val matchesLang = if (textHasBengali) {
                option.localeTag.startsWith("bn", ignoreCase = true)
            } else {
                option.localeTag.startsWith("en", ignoreCase = true)
            }
            matchesLang && option.isConfirmedMale
        } ?: selection.availableMaleVoices.firstOrNull { option ->
            if (textHasBengali) {
                option.localeTag.startsWith("bn", ignoreCase = true)
            } else {
                option.localeTag.startsWith("en", ignoreCase = true)
            }
        } ?: selection.selectedVoice

        val targetLocale = if (textHasBengali) Locale("bn", "BD") else Locale.US
        var appliedVoiceOk = false
        var fallbackMalePitch = activePitch

        if (chosenForUtterance != null &&
            (!textHasBengali || chosenForUtterance.localeTag.startsWith("bn", ignoreCase = true))
        ) {
            appliedVoiceOk = applyVoiceByName(chosenForUtterance.id)
        }

        if (!appliedVoiceOk) {
            val langResult = try {
                val bdResult = engine.setLanguage(targetLocale)
                if (textHasBengali &&
                    (bdResult == TextToSpeech.LANG_MISSING_DATA || bdResult == TextToSpeech.LANG_NOT_SUPPORTED)
                ) {
                    engine.setLanguage(Locale("bn", "IN"))
                } else {
                    bdResult
                }
            } catch (_: Throwable) {
                TextToSpeech.LANG_NOT_SUPPORTED
            }

            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (!textHasBengali && chosenForUtterance != null && applyVoiceByName(chosenForUtterance.id)) {
                    appliedVoiceOk = true
                } else {
                    _state.update {
                        it.copy(
                            isGeneratingVoice = false,
                            isSpeaking = false,
                            isPaused = false,
                            bengaliMaleVoiceWarning = selection.bengaliMaleVoiceWarning,
                            isFatalError = true,
                            errorMessage = if (textHasBengali) {
                                "ডিভাইসে বাংলা ভয়েস ডাটা ইনস্টল করা নেই। Settings → VOICE ENGINE থেকে ElevenLabs ব্যবহার করুন অথবা সিস্টেম TTS-এ বাংলা ডাউনলোড করুন।"
                            } else {
                                "ডিভাইসে English TTS ভয়েস ডাটা পাওয়া যায়নি।"
                            }
                        )
                    }
                    return
                }
            } else {
                fallbackMalePitch = (activePitch * 0.86f).coerceIn(0.68f, 0.90f)
            }
        }

        activeChunks = chunks
        currentChunkIndex = 0
        activeSessionId = "tohid_tts_${UUID.randomUUID()}"
        onPlaybackCompleted = onCompleted
        playingViaExternal = false
        playingViaElevenLabs = false

        _state.update {
            it.copy(
                availableMaleVoices = selection.availableMaleVoices,
                selectedVoiceName = chosenForUtterance?.id ?: it.selectedVoiceName,
                bengaliMaleVoiceWarning = selection.bengaliMaleVoiceWarning,
                isGeneratingVoice = true,
                isSpeaking = false,
                isPaused = false,
                errorMessage = mutedWarning,
                isFatalError = false,
                activeEngineLabel = "Android Male TTS"
            )
        }

        requestAudioFocus()
        engine.setAudioAttributes(mediaSpeechAttributes)
        engine.setSpeechRate(activeSpeechRate)
        engine.setPitch(fallbackMalePitch)
        speakCurrentChunk()
    }

    private fun speakViaExternalProvider(
        cleanText: String,
        mutedWarning: String?,
        onCompleted: () -> Unit
    ) {
        playingViaExternal = true
        onPlaybackCompleted = onCompleted
        _state.update {
            it.copy(
                isGeneratingVoice = true,
                isSpeaking = false,
                isPaused = false,
                errorMessage = mutedWarning,
                isFatalError = false,
                activeEngineLabel = "External Male TTS (${externalConfig.voiceId})"
            )
        }
        requestAudioFocus()
        externalJob = scope.launch {
            val started = externalPlayer.synthesizeAndPlay(
                config = externalConfig,
                text = cleanText,
                speechRate = activeSpeechRate,
                onStart = {
                    _state.update { it.copy(isGeneratingVoice = false, isSpeaking = true, isPaused = false) }
                },
                onCompleted = {
                    playingViaExternal = false
                    finishPlayback(invokeCallback = true)
                },
                onError = { errMsg ->
                    playingViaExternal = false
                    _state.update {
                        it.copy(
                            isGeneratingVoice = false,
                            isSpeaking = false,
                            errorMessage = errMsg,
                            isFatalError = true
                        )
                    }
                    finishPlayback(invokeCallback = false)
                }
            )
            if (!started) {
                playingViaExternal = false
                finishPlayback(invokeCallback = false)
            }
        }
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: run {
            finishPlayback(invokeCallback = true)
            return
        }
        if (currentChunkIndex >= activeChunks.size) {
            finishPlayback(invokeCallback = true)
            return
        }
        val chunk = activeChunks[currentChunkIndex]
        val utteranceId = "${activeSessionId}_$currentChunkIndex"
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val queueStatus = engine.speak(chunk, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (queueStatus == TextToSpeech.ERROR) {
            handleUtteranceError(utteranceId)
        }
    }

    private fun checkMediaVolumeMutedWarning(): String? {
        val manager = audioManager ?: return null
        return try {
            val currentVol = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (currentVol <= 0) {
                "ফোনের মিডিয়া ভলিউম মিউট (০) করা আছে — কণ্ঠ শুনতে ভলিউম বাড়ান।"
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    override fun pause() {
        if (!_state.value.isSpeaking) return
        if (playingViaElevenLabs) {
            clipPlayer.pause()
            abandonAudioFocus()
            _state.update { it.copy(isGeneratingVoice = false, isSpeaking = false, isPaused = true) }
            return
        }
        if (playingViaExternal) {
            externalPlayer.pause()
            abandonAudioFocus()
            _state.update { it.copy(isGeneratingVoice = false, isSpeaking = false, isPaused = true) }
            return
        }
        if (activeChunks.isEmpty()) return
        activeSessionId = "paused_${UUID.randomUUID()}"
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        abandonAudioFocus()
        _state.update { it.copy(isGeneratingVoice = false, isSpeaking = false, isPaused = true) }
    }

    override fun resume() {
        if (!_state.value.isPaused) return
        if (playingViaElevenLabs) {
            if (clipPlayer.resume()) {
                requestAudioFocus()
                _state.update { it.copy(isGeneratingVoice = false, isSpeaking = true, isPaused = false) }
            }
            return
        }
        if (playingViaExternal) {
            if (externalPlayer.resume()) {
                requestAudioFocus()
                _state.update { it.copy(isGeneratingVoice = false, isSpeaking = true, isPaused = false) }
            }
            return
        }
        if (activeChunks.isEmpty()) return
        val engine = tts ?: return
        activeSessionId = "tohid_tts_${UUID.randomUUID()}"
        requestAudioFocus()
        engine.setAudioAttributes(mediaSpeechAttributes)
        engine.setSpeechRate(activeSpeechRate)
        engine.setPitch(activePitch)
        _state.update { it.copy(isGeneratingVoice = false, isSpeaking = true, isPaused = false) }
        speakCurrentChunk()
    }

    override fun stop() {
        stopInternal(clearPending = true)
    }

    private fun stopInternal(clearPending: Boolean) {
        if (clearPending) {
            pendingSpeech = null
        }
        activeSessionId = "stopped_${UUID.randomUUID()}"
        activeChunks = emptyList()
        currentChunkIndex = 0
        elevenLabsChunks = emptyList()
        elevenLabsChunkIndex = 0
        onPlaybackCompleted = null
        elevenLabsJob?.cancel()
        elevenLabsJob = null
        playingViaElevenLabs = false
        externalJob?.cancel()
        externalJob = null
        playingViaExternal = false
        try {
            clipPlayer.stop()
        } catch (_: Throwable) {
        }
        try {
            externalPlayer.stop()
        } catch (_: Throwable) {
        }
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        abandonAudioFocus()
        _state.update {
            it.copy(
                isGeneratingVoice = false,
                isSpeaking = false,
                isPaused = false,
                isFatalError = false
            )
        }
    }

    private fun finishPlayback(invokeCallback: Boolean) {
        val callback = onPlaybackCompleted
        activeChunks = emptyList()
        currentChunkIndex = 0
        elevenLabsChunks = emptyList()
        elevenLabsChunkIndex = 0
        onPlaybackCompleted = null
        playingViaElevenLabs = false
        playingViaExternal = false
        abandonAudioFocus()
        _state.update {
            it.copy(
                isGeneratingVoice = false,
                isSpeaking = false,
                isPaused = false
            )
        }
        if (invokeCallback) {
            callback?.invoke()
        }
    }

    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(mediaSpeechAttributes)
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
        stopInternal(clearPending = true)
        scope.cancel()
        clipPlayer.release()
        externalPlayer.release()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
    }
}
