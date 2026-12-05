package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SpeechRecognizerState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val rmsNormalized: Float = 0f,
    val errorMessage: String? = null
)

interface VoiceRecognizer {
    val state: StateFlow<SpeechRecognizerState>
    fun startListening(
        languageMode: String,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    )
    fun stopListening()
    fun cancel()
    fun release()
}

class AndroidVoiceRecognizer(
    context: Context
) : VoiceRecognizer {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(
        SpeechRecognizerState(isAvailable = isRecognitionSupported())
    )
    override val state: StateFlow<SpeechRecognizerState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null
    private var hasDispatchedSessionResult = false
    private var finalCallback: ((String) -> Unit)? = null
    private var errorCallback: ((String) -> Unit)? = null

    private fun isRecognitionSupported(): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(appContext)
        } catch (_: Throwable) {
            false
        }
    }

    override fun startListening(
        languageMode: String,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            if (!isRecognitionSupported()) {
                val msg = "এই ডিভাইসে স্পিচ রিকগনিশন সেবা উপলব্ধ নয়। Google অ্যাপ বা Speech Services সক্রিয় করুন।"
                _state.update { it.copy(isAvailable = false, isListening = false, errorMessage = msg) }
                onError(msg)
                return@post
            }

            // Ensure clean prior session before starting a new one
            destroyRecognizerOnly()

            hasDispatchedSessionResult = false
            finalCallback = onFinalResult
            errorCallback = onError

            val instance = try {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            } catch (_: Throwable) {
                null
            }

            if (instance == null) {
                val msg = "মাইক্রোফোন স্পিচ রিকগনাইজার শুরু করা যায়নি।"
                _state.update { it.copy(isListening = false, errorMessage = msg) }
                onError(msg)
                return@post
            }

            instance.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.update {
                        it.copy(
                            isListening = true,
                            partialTranscript = "",
                            errorMessage = null
                        )
                    }
                }

                override fun onBeginningOfSpeech() {
                    _state.update { it.copy(isListening = true) }
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Android rmsdB generally ranges ~ -2 to 10
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    _state.update { it.copy(rmsNormalized = normalized) }
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.update { it.copy(rmsNormalized = 0f) }
                }

                override fun onError(error: Int) {
                    if (hasDispatchedSessionResult) return
                    // If user already had partial speech and hit minor no-match/timeout, salvage partial
                    val partial = _state.value.partialTranscript.trim()
                    if (partial.isNotEmpty() &&
                        (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH)
                    ) {
                        dispatchFinal(partial)
                        return
                    }
                    hasDispatchedSessionResult = true
                    val mapped = mapSpeechErrorToBengali(error)
                    destroyRecognizerOnly()
                    _state.update {
                        it.copy(
                            isListening = false,
                            rmsNormalized = 0f,
                            errorMessage = mapped
                        )
                    }
                    errorCallback?.invoke(mapped)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                    val best = matches.firstOrNull { it.isNotBlank() }?.trim()
                        ?: _state.value.partialTranscript.trim()

                    if (best.isEmpty()) {
                        if (!hasDispatchedSessionResult) {
                            hasDispatchedSessionResult = true
                            val msg = "কোনো কথা স্পষ্টভাবে শোনা যায়নি। অনুগ্রহ করে আবার বলুন।"
                            _state.update { it.copy(isListening = false, rmsNormalized = 0f, errorMessage = msg) }
                            errorCallback?.invoke(msg)
                        }
                    } else {
                        dispatchFinal(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        _state.update { it.copy(partialTranscript = partial) }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            recognizer = instance
            val intent = buildRecognizerIntent(languageMode)
            _state.update {
                it.copy(
                    isAvailable = true,
                    isListening = true,
                    partialTranscript = "",
                    rmsNormalized = 0f,
                    errorMessage = null
                )
            }
            try {
                instance.startListening(intent)
            } catch (_: Throwable) {
                hasDispatchedSessionResult = true
                val msg = "ভয়েস শোনা শুরু করতে ব্যর্থ হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                _state.update { it.copy(isListening = false, errorMessage = msg) }
                errorCallback?.invoke(msg)
            }
        }
    }

    private fun dispatchFinal(transcript: String) {
        if (hasDispatchedSessionResult) return
        hasDispatchedSessionResult = true
        destroyRecognizerOnly()
        _state.update {
            it.copy(
                isListening = false,
                partialTranscript = transcript,
                rmsNormalized = 0f,
                errorMessage = null
            )
        }
        finalCallback?.invoke(transcript)
    }

    override fun stopListening() {
        mainHandler.post {
            try {
                recognizer?.stopListening()
            } catch (_: Throwable) {
            }
            _state.update { it.copy(isListening = false, rmsNormalized = 0f) }
        }
    }

    override fun cancel() {
        mainHandler.post {
            hasDispatchedSessionResult = true
            finalCallback = null
            errorCallback = null
            destroyRecognizerOnly()
            _state.update {
                it.copy(
                    isListening = false,
                    partialTranscript = "",
                    rmsNormalized = 0f
                )
            }
        }
    }

    override fun release() {
        cancel()
    }

    private fun destroyRecognizerOnly() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Throwable) {
        }
        recognizer = null
    }

    companion object {
        fun buildRecognizerIntent(languageMode: String): Intent {
            val primaryLanguage = when (languageMode) {
                "en-US", "English" -> "en-US"
                "bn-BD", "বাংলা" -> "bn-BD"
                else -> "bn-BD"
            }
            return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryLanguage)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, primaryLanguage)
                // Allow bilingual Bengali + English auto detection when in auto mode
                putExtra(
                    RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE,
                    languageMode == "en-US" || languageMode == "bn-BD"
                )
            }
        }

        fun mapSpeechErrorToBengali(errorCode: Int): String {
            return when (errorCode) {
                SpeechRecognizer.ERROR_AUDIO ->
                    "মাইক্রোফোন অডিও রেকর্ডিং-এ সমস্যা হয়েছে।"
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "মাইক্রোফোন ব্যবহারের অনুমতি নেই। অনুগ্রহ করে Microphone অনুমতি দিন।"
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "স্পিচ রিকগনিশনের জন্য ইন্টারনেট সংযোগ প্রয়োজন।"
                SpeechRecognizer.ERROR_NO_MATCH ->
                    "আপনার কথা বুঝতে পারিনি। অনুগ্রহ করে একটু স্পষ্ট করে আবার বলুন।"
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "কোনো শব্দ শোনা যায়নি। মাইক্রোফোনে ট্যাপ করে আবার বলুন।"
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "স্পিচ রিকগনাইজার ব্যস্ত আছে। একটু পর আবার চেষ্টা করুন।"
                SpeechRecognizer.ERROR_SERVER ->
                    "ভয়েস সার্ভারে সাময়িক ত্রুটি হয়েছে। আবার চেষ্টা করুন।"
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
                    "নির্বাচিত ভাষা ডিভাইসের স্পিচ রিকগনাইজারে সমর্থিত নয়।"
                else ->
                    "ভয়েস চিনতে সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
            }
        }
    }
}
