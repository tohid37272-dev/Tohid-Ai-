package com.example.ui.model

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DataStoreCredentialStore
import com.example.data.local.MessageEntity
import com.example.data.remote.GeminiException
import com.example.data.repository.ChatStreamProgress
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TohidAppContainer
import com.example.data.repository.TohidChatRepository
import com.example.termux.TermuxAgentEngine
import com.example.termux.TermuxAgentPhase
import com.example.termux.TermuxAgentState
import com.example.termux.TermuxCommandRequest
import com.example.termux.TermuxCommander
import com.example.termux.TermuxConstants
import com.example.termux.TermuxLogEntry
import com.example.termux.TermuxPlanStep
import com.example.termux.TermuxStepStatus
import com.example.voice.ElevenLabsConfig
import com.example.voice.ElevenLabsException
import com.example.voice.ExternalTtsConfig
import com.example.voice.VoiceRecognizer
import com.example.voice.VoiceSynthesizer
import com.example.voice.presetElevenLabsMaleVoices
import kotlinx.coroutines.Job
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class TohidUiState(
    val assistantStatus: AssistantStatus = AssistantStatus.IDLE,
    val aiMode: AiMode = AiMode.OMNI,
    val isOnline: Boolean = true,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatInput: String = "",
    val isStreaming: Boolean = false,
    val streamingMessageId: String? = null,
    val chatErrorMessage: String? = null,
    val conversations: List<ConversationSummary> = emptyList(),
    val activeConversationId: String? = null,
    val activeConversationTitle: String = TohidChatRepository.DEFAULT_CONVERSATION_TITLE,
    // AI Settings state
    val selectedModelId: String = DataStoreCredentialStore.DEFAULT_MODEL_ID,
    val apiKeyInput: String = "",
    val hasSavedApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val connectionStatus: ConnectionStatus = ConnectionStatus.NotConfigured,
    // Real Voice Assistant state (Phase 3)
    val voiceTranscript: String = "",
    val voiceResponsePreview: String = "",
    val voiceRmsLevel: Float = 0f,
    val voiceErrorMessage: String? = null,
    val isVoicePaused: Boolean = false,
    val isSpeechRecognitionAvailable: Boolean = true,
    val isTtsInitialized: Boolean = false,
    val voiceRecognitionLanguage: String = "auto",
    val availableMaleVoices: List<MaleVoiceOption> = emptyList(),
    val selectedTtsVoiceName: String = "",
    val bengaliMaleVoiceWarning: String? = null,
    val micPermissionState: MicPermissionState = MicPermissionState.UNKNOWN,
    val showMicRationaleDialog: Boolean = false,
    val autoSpeakResponses: Boolean = true,
    val continuousConversationEnabled: Boolean = true,
    val voiceEngineProvider: VoiceEngineProvider = VoiceEngineProvider.ELEVENLABS,
    val elevenLabsApiKeyInput: String = "",
    val hasSavedElevenLabsKey: Boolean = false,
    val maskedElevenLabsKey: String = "",
    val elevenLabsConnectionStatus: ConnectionStatus = ConnectionStatus.NotConfigured,
    val elevenLabsVoiceId: String = ElevenLabsConfig.DEFAULT_ELEVENLABS_VOICE_ID,
    val elevenLabsModelId: String = ElevenLabsConfig.DEFAULT_ELEVENLABS_MODEL_ID,
    val elevenLabsStability: Float = 0.50f,
    val elevenLabsSimilarityBoost: Float = 0.75f,
    val availableElevenLabsVoices: List<MaleVoiceOption> = presetElevenLabsMaleVoices,
    val activeVoiceEngineLabel: String = "ElevenLabs",
    val externalTtsEnabled: Boolean = false,
    val externalTtsEndpointUrl: String = "",
    val externalTtsApiKey: String = "",
    val externalTtsVoiceId: String = "onyx",
    // Notes & Vision preview state
    val notes: List<NoteItem> = defaultNotes,
    val noteSearchQuery: String = "",
    val selectedNoteCategory: String = "All",
    val selectedVisionMode: String = "Object",
    val visionQuestion: String = "",
    val visionPreviewCaptured: Boolean = false,
    // Settings UI state
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 0.95f,
    val wakeWordEnabled: Boolean = true,
    val selectedVoiceProfile: String = "Tohid Natural (Male)",
    val neonGlowIntensity: Float = 0.85f,
    val ambientAnimationsEnabled: Boolean = true,
    val compactDensity: Boolean = false,
    val contextMemoryEnabled: Boolean = true,
    val bilingualAutoDetect: Boolean = true,
    val preferredLanguage: String = "English & বাংলা",
    val privateSessionLock: Boolean = false,
    // Termux Power, Builders & Web Search state
    val termuxAgent: TermuxAgentState = TermuxAgentState(),
    val websiteBuilder: WebsiteBuilderState = WebsiteBuilderState(),
    val androidAppBuilder: AndroidAppBuilderState = AndroidAppBuilderState(),
    val webSearch: WebSearchState = WebSearchState()
)

private val defaultNotes = listOf(
    NoteItem(
        id = "n1",
        title = "TOHID AI Voice Tone & Persona",
        content = "Warm, intelligent male companion voice. Keep Bengali greetings natural and respectful with crisp neon-violet visual cues.",
        category = "AI Ideas",
        updatedAt = "Today, 6:30 PM",
        isPinned = true
    ),
    NoteItem(
        id = "n2",
        title = "YouTube Tech Reel Hook (BN)",
        content = "Opening shot: purple gaming setup with live soundwave orb. Hook line: আপনার পকেটেই আপনার ব্যক্তিগত এআই জগৎ।",
        category = "Scripts",
        updatedAt = "Today, 4:15 PM",
        isPinned = true
    ),
    NoteItem(
        id = "n3",
        title = "Termux Quick Workspace Stack",
        content = "pkg update && pkg install python git neovim openssh — link shared storage for local script prototyping.",
        category = "Code",
        updatedAt = "Yesterday"
    ),
    NoteItem(
        id = "n4",
        title = "English → Bangla UI Copy",
        content = "Start: শুরু করুন • Listening: শুনছি... • Speaking: কথা বলছি... • Tagline: আপনার কণ্ঠ, আমার জগৎ",
        category = "Bangla",
        updatedAt = "Dec 1"
    )
)

class TohidUiViewModel(
    private val chatRepository: TohidChatRepository,
    private val settingsRepository: SettingsRepository,
    private val voiceRecognizer: VoiceRecognizer,
    private val voiceSynthesizer: VoiceSynthesizer,
    private val termuxCommander: TermuxCommander? = null,
    private val termuxAgentEngine: TermuxAgentEngine? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TohidUiState())
    val uiState: StateFlow<TohidUiState> = _uiState.asStateFlow()

    private var messageObserverJob: Job? = null
    private var streamingJob: Job? = null
    private var continuousListenJob: Job? = null
    private var termuxJob: Job? = null
    private var builderJob: Job? = null
    private var liveStreamingText: String = ""

    private var isVoiceRequestInProgress: Boolean = false
    private var isUserInitiatedStopOrSleep: Boolean = false
    private var lastSubmittedVoicePrompt: String = ""
    private var lastSubmittedVoiceTimestampMs: Long = 0L
    private var pendingVoiceStartAfterPermission: Boolean = false

    init {
        observeSettingsAndConversations()
        observeVoiceEngines()
        initializeActiveConversation()
        refreshTermuxEnvironment()
    }

    private fun observeSettingsAndConversations() {
        viewModelScope.launch {
            settingsRepository.apiKeyFlow.collect { savedKey ->
                _uiState.update { state ->
                    val hasKey = savedKey.isNotBlank()
                    val nextStatus = when {
                        state.connectionStatus is ConnectionStatus.Connected ||
                            state.connectionStatus is ConnectionStatus.Testing -> state.connectionStatus
                        hasKey -> ConnectionStatus.Saved
                        else -> ConnectionStatus.NotConfigured
                    }
                    state.copy(
                        hasSavedApiKey = hasKey,
                        maskedApiKey = if (hasKey) maskApiKey(savedKey) else "",
                        apiKeyInput = if (state.apiKeyInput.isEmpty() && hasKey) savedKey else state.apiKeyInput,
                        connectionStatus = nextStatus
                    )
                }
            }
        }

        viewModelScope.launch {
            settingsRepository.selectedModelFlow.collect { modelId ->
                _uiState.update { it.copy(selectedModelId = modelId) }
            }
        }

        viewModelScope.launch {
            settingsRepository.preferredLanguageFlow.collect { lang ->
                _uiState.update { it.copy(preferredLanguage = lang) }
                voiceSynthesizer.refreshVoices(
                    savedVoiceName = _uiState.value.selectedTtsVoiceName,
                    preferredLanguage = lang
                )
            }
        }

        viewModelScope.launch {
            settingsRepository.bilingualAutoDetectFlow.collect { enabled ->
                _uiState.update { it.copy(bilingualAutoDetect = enabled) }
            }
        }

        viewModelScope.launch {
            settingsRepository.contextMemoryFlow.collect { enabled ->
                _uiState.update { it.copy(contextMemoryEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            settingsRepository.voiceSpeedFlow.collect { speed ->
                _uiState.update { it.copy(voiceSpeed = speed) }
            }
        }

        viewModelScope.launch {
            settingsRepository.voicePitchFlow.collect { pitch ->
                _uiState.update { it.copy(voicePitch = pitch) }
            }
        }

        viewModelScope.launch {
            settingsRepository.selectedVoiceProfileFlow.collect { profile ->
                _uiState.update { it.copy(selectedVoiceProfile = profile) }
            }
        }

        viewModelScope.launch {
            settingsRepository.selectedTtsVoiceNameFlow.collect { voiceName ->
                _uiState.update { it.copy(selectedTtsVoiceName = voiceName) }
                if (voiceName.isNotBlank()) {
                    voiceSynthesizer.refreshVoices(
                        savedVoiceName = voiceName,
                        preferredLanguage = _uiState.value.preferredLanguage
                    )
                }
            }
        }

        viewModelScope.launch {
            settingsRepository.wakeWordEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(wakeWordEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            settingsRepository.voiceRecognitionLanguageFlow.collect { langTag ->
                _uiState.update { it.copy(voiceRecognitionLanguage = langTag) }
            }
        }

        viewModelScope.launch {
            settingsRepository.autoSpeakResponsesFlow.collect { enabled ->
                _uiState.update { it.copy(autoSpeakResponses = enabled) }
            }
        }

        viewModelScope.launch {
            settingsRepository.continuousConversationFlow.collect { enabled ->
                _uiState.update { it.copy(continuousConversationEnabled = enabled) }
            }
        }

        viewModelScope.launch {
            settingsRepository.voiceEngineProviderFlow.collect { providerId ->
                val provider = VoiceEngineProvider.fromId(providerId)
                _uiState.update { it.copy(voiceEngineProvider = provider) }
                pushElevenLabsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.elevenLabsApiKeyFlow.collect { savedKey ->
                _uiState.update { state ->
                    val hasKey = savedKey.isNotBlank()
                    val nextStatus = when {
                        state.elevenLabsConnectionStatus is ConnectionStatus.Connected ||
                            state.elevenLabsConnectionStatus is ConnectionStatus.Testing ->
                            state.elevenLabsConnectionStatus
                        hasKey -> ConnectionStatus.Saved
                        else -> ConnectionStatus.NotConfigured
                    }
                    state.copy(
                        hasSavedElevenLabsKey = hasKey,
                        maskedElevenLabsKey = if (hasKey) maskApiKey(savedKey) else "",
                        elevenLabsApiKeyInput = if (state.elevenLabsApiKeyInput.isEmpty() && hasKey) {
                            savedKey
                        } else {
                            state.elevenLabsApiKeyInput
                        },
                        elevenLabsConnectionStatus = nextStatus
                    )
                }
                pushElevenLabsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.elevenLabsVoiceIdFlow.collect { voiceId ->
                _uiState.update { it.copy(elevenLabsVoiceId = voiceId) }
                pushElevenLabsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.elevenLabsModelIdFlow.collect { modelId ->
                _uiState.update { it.copy(elevenLabsModelId = modelId) }
                pushElevenLabsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.elevenLabsStabilityFlow.collect { stability ->
                _uiState.update { it.copy(elevenLabsStability = stability) }
                pushElevenLabsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.elevenLabsSimilarityBoostFlow.collect { similarity ->
                _uiState.update { it.copy(elevenLabsSimilarityBoost = similarity) }
                pushElevenLabsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.externalTtsEnabledFlow.collect { enabled ->
                _uiState.update { it.copy(externalTtsEnabled = enabled) }
                pushExternalTtsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.externalTtsEndpointFlow.collect { url ->
                _uiState.update { it.copy(externalTtsEndpointUrl = url) }
                pushExternalTtsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.externalTtsApiKeyFlow.collect { key ->
                _uiState.update { it.copy(externalTtsApiKey = key) }
                pushExternalTtsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            settingsRepository.externalTtsVoiceIdFlow.collect { voiceId ->
                _uiState.update { it.copy(externalTtsVoiceId = voiceId) }
                pushExternalTtsConfigToSynthesizer()
            }
        }

        viewModelScope.launch {
            chatRepository.observeConversations().collect { entities ->
                val summaries = entities.map { entity ->
                    ConversationSummary(
                        id = entity.id,
                        title = entity.title,
                        modelId = entity.modelId,
                        updatedAt = entity.updatedAt,
                        updatedLabel = formatConversationTime(entity.updatedAt)
                    )
                }
                _uiState.update { state ->
                    val activeTitle = summaries
                        .firstOrNull { it.id == state.activeConversationId }
                        ?.title
                        ?: state.activeConversationTitle
                    state.copy(
                        conversations = summaries,
                        activeConversationTitle = activeTitle
                    )
                }
            }
        }
    }

    private fun observeVoiceEngines() {
        viewModelScope.launch {
            voiceRecognizer.state.collect { speechState ->
                _uiState.update { state ->
                    val nextTranscript = if (speechState.partialTranscript.isNotBlank()) {
                        speechState.partialTranscript
                    } else {
                        state.voiceTranscript
                    }
                    val nextStatus = when {
                        speechState.isListening -> AssistantStatus.LISTENING
                        state.assistantStatus == AssistantStatus.LISTENING && !speechState.isListening &&
                            !isVoiceRequestInProgress -> AssistantStatus.IDLE
                        else -> state.assistantStatus
                    }
                    state.copy(
                        isSpeechRecognitionAvailable = speechState.isAvailable,
                        voiceRmsLevel = speechState.rmsNormalized,
                        voiceTranscript = nextTranscript,
                        assistantStatus = nextStatus
                    )
                }
            }
        }

        viewModelScope.launch {
            voiceSynthesizer.state.collect { ttsState ->
                _uiState.update { state ->
                    val nextStatus = when {
                        ttsState.isSpeaking -> AssistantStatus.SPEAKING
                        ttsState.isGeneratingVoice -> AssistantStatus.GENERATING_VOICE
                        ttsState.isFatalError &&
                            !ttsState.errorMessage.isNullOrBlank() &&
                            state.assistantStatus != AssistantStatus.LISTENING &&
                            state.assistantStatus != AssistantStatus.PROCESSING &&
                            state.assistantStatus != AssistantStatus.SLEEP -> AssistantStatus.ERROR
                        (state.assistantStatus == AssistantStatus.SPEAKING ||
                            state.assistantStatus == AssistantStatus.GENERATING_VOICE) &&
                            !ttsState.isSpeaking &&
                            !ttsState.isGeneratingVoice &&
                            !ttsState.isPaused &&
                            !isVoiceRequestInProgress -> AssistantStatus.IDLE
                        else -> state.assistantStatus
                    }
                    state.copy(
                        isTtsInitialized = ttsState.isInitialized,
                        isVoicePaused = ttsState.isPaused,
                        availableMaleVoices = ttsState.availableMaleVoices,
                        selectedTtsVoiceName = ttsState.selectedVoiceName.ifBlank { state.selectedTtsVoiceName },
                        bengaliMaleVoiceWarning = ttsState.bengaliMaleVoiceWarning,
                        voiceErrorMessage = ttsState.errorMessage ?: state.voiceErrorMessage,
                        activeVoiceEngineLabel = ttsState.activeEngineLabel,
                        assistantStatus = nextStatus
                    )
                }
            }
        }
    }

    private fun pushElevenLabsConfigToSynthesizer() {
        val state = _uiState.value
        val activeKey = state.elevenLabsApiKeyInput.trim().ifEmpty { "" }
        voiceSynthesizer.configureElevenLabs(
            ElevenLabsConfig(
                provider = state.voiceEngineProvider,
                apiKey = activeKey,
                voiceId = state.elevenLabsVoiceId,
                modelId = state.elevenLabsModelId,
                stability = state.elevenLabsStability,
                similarityBoost = state.elevenLabsSimilarityBoost
            )
        )
    }

    private fun pushExternalTtsConfigToSynthesizer() {
        val state = _uiState.value
        voiceSynthesizer.configureExternalProvider(
            ExternalTtsConfig(
                enabled = state.externalTtsEnabled,
                endpointUrl = state.externalTtsEndpointUrl,
                apiKey = state.externalTtsApiKey,
                voiceId = state.externalTtsVoiceId
            )
        )
    }

    private fun initializeActiveConversation() {
        viewModelScope.launch {
            val active = chatRepository.ensureActiveConversation()
            attachConversationObserver(active.id, active.title)
        }
    }

    private fun attachConversationObserver(conversationId: String, title: String) {
        _uiState.update {
            it.copy(
                activeConversationId = conversationId,
                activeConversationTitle = title,
                chatErrorMessage = null
            )
        }
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            chatRepository.observeMessages(conversationId).collectLatest { entities ->
                _uiState.update { state ->
                    val activeStreamId = state.streamingMessageId
                    val mapped = entities.map { entity ->
                        entity.toUiModel(
                            activeStreamId = activeStreamId,
                            liveStreamText = liveStreamingText
                        )
                    }
                    state.copy(chatMessages = mapped)
                }
            }
        }
    }

    fun cycleAiMode() {
        _uiState.update { state ->
            val modes = AiMode.entries
            val next = modes[(modes.indexOf(state.aiMode) + 1) % modes.size]
            val targetModel = when (next) {
                AiMode.OMNI -> "gemini-2.5-flash"
                AiMode.PRO -> "gemini-2.5-pro"
                AiMode.FAST -> "gemini-2.5-flash-lite"
            }
            viewModelScope.launch {
                settingsRepository.saveSelectedModel(targetModel)
            }
            state.copy(aiMode = next, selectedModelId = targetModel)
        }
    }

    // ---- Real Voice Assistant Pipeline (Phase 3) ----

    fun syncMicPermissionState(granted: Boolean, shouldShowRationale: Boolean) {
        _uiState.update { state ->
            val nextPerm = when {
                granted -> MicPermissionState.GRANTED
                shouldShowRationale -> MicPermissionState.NEEDS_RATIONALE
                state.micPermissionState == MicPermissionState.UNKNOWN -> MicPermissionState.UNKNOWN
                else -> MicPermissionState.PERMANENTLY_DENIED
            }
            state.copy(
                micPermissionState = nextPerm,
                showMicRationaleDialog = if (granted) false else state.showMicRationaleDialog
            )
        }
    }

    fun onMicPermissionRequestResult(granted: Boolean, shouldShowRationale: Boolean) {
        if (granted) {
            _uiState.update {
                it.copy(
                    micPermissionState = MicPermissionState.GRANTED,
                    showMicRationaleDialog = false,
                    voiceErrorMessage = null
                )
            }
            if (pendingVoiceStartAfterPermission) {
                pendingVoiceStartAfterPermission = false
                startVoiceListeningInternal()
            }
        } else {
            pendingVoiceStartAfterPermission = false
            val deniedState = if (shouldShowRationale) {
                MicPermissionState.NEEDS_RATIONALE
            } else {
                MicPermissionState.PERMANENTLY_DENIED
            }
            val message = if (deniedState == MicPermissionState.PERMANENTLY_DENIED) {
                "মাইক্রোফোন অনুমতি স্থায়ীভাবে বন্ধ করা আছে। ভয়েস ব্যবহার করতে App Settings থেকে Microphone অনুমতি চালু করুন।"
            } else {
                "আপনার কথা শুনে উত্তর দিতে TOHID AI-এর মাইক্রোফোন অনুমতি প্রয়োজন।"
            }
            _uiState.update {
                it.copy(
                    micPermissionState = deniedState,
                    showMicRationaleDialog = true,
                    voiceErrorMessage = message,
                    assistantStatus = AssistantStatus.IDLE
                )
            }
        }
    }

    fun dismissMicRationaleDialog() {
        pendingVoiceStartAfterPermission = false
        _uiState.update { it.copy(showMicRationaleDialog = false) }
    }

    fun clearVoiceError() {
        _uiState.update { state ->
            state.copy(
                voiceErrorMessage = null,
                assistantStatus = if (state.assistantStatus == AssistantStatus.ERROR) {
                    AssistantStatus.IDLE
                } else {
                    state.assistantStatus
                }
            )
        }
    }

    fun onVoiceMicTriggered(
        hasMicPermission: Boolean,
        shouldShowRationale: Boolean,
        onRequestPermission: () -> Unit
    ) {
        _uiState.update { it.copy(voiceErrorMessage = null) }

        if (!hasMicPermission) {
            pendingVoiceStartAfterPermission = true
            if (shouldShowRationale && !_uiState.value.showMicRationaleDialog) {
                _uiState.update {
                    it.copy(
                        micPermissionState = MicPermissionState.NEEDS_RATIONALE,
                        showMicRationaleDialog = true
                    )
                }
            } else {
                onRequestPermission()
            }
            return
        }

        _uiState.update { it.copy(micPermissionState = MicPermissionState.GRANTED, showMicRationaleDialog = false) }

        val currentStatus = _uiState.value.assistantStatus
        when {
            currentStatus == AssistantStatus.LISTENING -> {
                stopListeningOnly()
            }
            currentStatus == AssistantStatus.SPEAKING ||
                currentStatus == AssistantStatus.GENERATING_VOICE ||
                _uiState.value.isVoicePaused -> {
                // Allow interrupting TOHID mid-generation or mid-sentence to speak a new prompt
                voiceSynthesizer.stop()
                startVoiceListeningInternal()
            }
            currentStatus == AssistantStatus.PROCESSING -> {
                streamingJob?.cancel()
                isVoiceRequestInProgress = false
                startVoiceListeningInternal()
            }
            else -> {
                startVoiceListeningInternal()
            }
        }
    }

    private fun startVoiceListeningInternal() {
        continuousListenJob?.cancel()
        voiceSynthesizer.stop()
        isUserInitiatedStopOrSleep = false
        val languageMode = effectiveRecognitionLanguage()
        _uiState.update {
            it.copy(
                assistantStatus = AssistantStatus.LISTENING,
                voiceTranscript = "",
                voiceErrorMessage = null,
                isVoicePaused = false
            )
        }
        voiceRecognizer.startListening(
            languageMode = languageMode,
            onFinalResult = { transcript ->
                handleRecognizedVoiceTranscript(transcript)
            },
            onError = { errorMsg ->
                _uiState.update {
                    it.copy(
                        assistantStatus = AssistantStatus.IDLE,
                        voiceErrorMessage = errorMsg
                    )
                }
            }
        )
    }

    internal fun handleRecognizedVoiceTranscript(rawTranscript: String) {
        val clean = rawTranscript.trim()
        if (clean.isEmpty()) {
            _uiState.update { it.copy(assistantStatus = AssistantStatus.IDLE) }
            return
        }

        val now = System.currentTimeMillis()
        if (isVoiceRequestInProgress) return
        if (clean == lastSubmittedVoicePrompt && (now - lastSubmittedVoiceTimestampMs) < 1500L) {
            return
        }

        isVoiceRequestInProgress = true
        isUserInitiatedStopOrSleep = false
        lastSubmittedVoicePrompt = clean
        lastSubmittedVoiceTimestampMs = now

        _uiState.update {
            it.copy(
                assistantStatus = AssistantStatus.PROCESSING,
                voiceTranscript = clean,
                voiceResponsePreview = "",
                voiceErrorMessage = null
            )
        }

        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            try {
                val convId = _uiState.value.activeConversationId ?: run {
                    val active = chatRepository.ensureActiveConversation()
                    attachConversationObserver(active.id, active.title)
                    active.id
                }

                var completedText: String? = null
                var failedError: GeminiException? = null

                chatRepository.sendUserMessageAndStreamReply(convId, clean).collect { progress ->
                    when (progress) {
                        is ChatStreamProgress.Started -> {
                            _uiState.update { state ->
                                state.copy(
                                    isStreaming = true,
                                    streamingMessageId = progress.assistantMessageId
                                )
                            }
                        }
                        is ChatStreamProgress.Streaming -> {
                            liveStreamingText = progress.partialText
                            _uiState.update { state ->
                                state.copy(
                                    isStreaming = true,
                                    streamingMessageId = progress.assistantMessageId,
                                    voiceResponsePreview = progress.partialText
                                )
                            }
                        }
                        is ChatStreamProgress.Completed -> {
                            liveStreamingText = ""
                            completedText = progress.fullText
                            _uiState.update { state ->
                                state.copy(
                                    isStreaming = false,
                                    streamingMessageId = null,
                                    voiceResponsePreview = progress.fullText
                                )
                            }
                        }
                        is ChatStreamProgress.Failed -> {
                            liveStreamingText = ""
                            failedError = progress.error
                            _uiState.update { state ->
                                state.copy(
                                    isStreaming = false,
                                    streamingMessageId = null,
                                    chatErrorMessage = progress.error.userMessageBn
                                )
                            }
                        }
                    }
                }

                isVoiceRequestInProgress = false
                val err = failedError
                if (err != null) {
                    _uiState.update {
                        it.copy(
                            assistantStatus = AssistantStatus.IDLE,
                            voiceErrorMessage = err.userMessageBn
                        )
                    }
                    return@launch
                }

                val answer = completedText.orEmpty().trim()
                if (answer.isNotEmpty() && _uiState.value.assistantStatus != AssistantStatus.SLEEP) {
                    speakAssistantResponse(
                        text = answer,
                        triggerContinuousListenAfter = true
                    )
                } else if (_uiState.value.assistantStatus == AssistantStatus.PROCESSING) {
                    _uiState.update { it.copy(assistantStatus = AssistantStatus.IDLE) }
                }
            } catch (t: Throwable) {
                isVoiceRequestInProgress = false
                if (t !is kotlinx.coroutines.CancellationException) {
                    val bnError = (t as? GeminiException)?.userMessageBn
                        ?: GeminiException.MalformedResponse(t).userMessageBn
                    _uiState.update {
                        it.copy(
                            isStreaming = false,
                            streamingMessageId = null,
                            assistantStatus = AssistantStatus.IDLE,
                            voiceErrorMessage = bnError
                        )
                    }
                }
            }
        }
    }

    private fun speakAssistantResponse(
        text: String,
        triggerContinuousListenAfter: Boolean
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val stateSnap = _uiState.value
        if (stateSnap.assistantStatus == AssistantStatus.SLEEP) return

        pushElevenLabsConfigToSynthesizer()
        _uiState.update {
            it.copy(
                assistantStatus = AssistantStatus.GENERATING_VOICE,
                voiceResponsePreview = clean,
                voiceErrorMessage = null
            )
        }
        voiceSynthesizer.speak(
            text = clean,
            preferredLanguage = stateSnap.preferredLanguage,
            speechRate = stateSnap.voiceSpeed,
            pitch = stateSnap.voicePitch,
            onCompleted = {
                _uiState.update { current ->
                    if (current.assistantStatus == AssistantStatus.SPEAKING ||
                        current.assistantStatus == AssistantStatus.GENERATING_VOICE
                    ) {
                        current.copy(assistantStatus = AssistantStatus.IDLE)
                    } else {
                        current
                    }
                }
                val latest = _uiState.value
                if (triggerContinuousListenAfter &&
                    latest.continuousConversationEnabled &&
                    latest.micPermissionState == MicPermissionState.GRANTED &&
                    !isUserInitiatedStopOrSleep &&
                    latest.assistantStatus != AssistantStatus.SLEEP &&
                    latest.assistantStatus != AssistantStatus.ERROR &&
                    !voiceSynthesizer.state.value.isFatalError
                ) {
                    continuousListenJob?.cancel()
                    continuousListenJob = viewModelScope.launch {
                        // Brief acoustic tail delay so speaker output finishes before mic re-opens
                        delay(380L)
                        val afterDelay = _uiState.value
                        if (!isUserInitiatedStopOrSleep &&
                            afterDelay.continuousConversationEnabled &&
                            afterDelay.assistantStatus == AssistantStatus.IDLE &&
                            afterDelay.micPermissionState == MicPermissionState.GRANTED
                        ) {
                            startVoiceListeningInternal()
                        }
                    }
                }
            }
        )
    }

    fun stopListeningOnly() {
        isUserInitiatedStopOrSleep = true
        continuousListenJob?.cancel()
        voiceRecognizer.stopListening()
        _uiState.update {
            if (it.assistantStatus == AssistantStatus.LISTENING) {
                it.copy(assistantStatus = AssistantStatus.IDLE, voiceRmsLevel = 0f)
            } else {
                it
            }
        }
    }

    fun pauseOrResumeVoiceSpeech() {
        val state = _uiState.value
        when {
            state.assistantStatus == AssistantStatus.SPEAKING -> {
                continuousListenJob?.cancel()
                voiceSynthesizer.pause()
                _uiState.update { it.copy(isVoicePaused = true, assistantStatus = AssistantStatus.IDLE) }
            }
            state.isVoicePaused -> {
                voiceSynthesizer.resume()
                _uiState.update { it.copy(isVoicePaused = false, assistantStatus = AssistantStatus.SPEAKING) }
            }
        }
    }

    fun toggleSleepMode() {
        val current = _uiState.value.assistantStatus
        if (current == AssistantStatus.SLEEP) {
            isUserInitiatedStopOrSleep = false
            _uiState.update { it.copy(assistantStatus = AssistantStatus.IDLE) }
        } else {
            isUserInitiatedStopOrSleep = true
            continuousListenJob?.cancel()
            voiceRecognizer.cancel()
            if (current == AssistantStatus.SPEAKING) {
                voiceSynthesizer.pause()
            } else {
                voiceSynthesizer.stop()
            }
            streamingJob?.cancel()
            isVoiceRequestInProgress = false
            _uiState.update {
                it.copy(
                    assistantStatus = AssistantStatus.SLEEP,
                    isStreaming = false,
                    streamingMessageId = null,
                    voiceRmsLevel = 0f
                )
            }
        }
    }

    fun stopAssistant() {
        isUserInitiatedStopOrSleep = true
        continuousListenJob?.cancel()
        voiceRecognizer.cancel()
        voiceSynthesizer.stop()
        streamingJob?.cancel()
        liveStreamingText = ""
        isVoiceRequestInProgress = false
        _uiState.update {
            it.copy(
                assistantStatus = AssistantStatus.IDLE,
                isVoicePaused = false,
                isStreaming = false,
                streamingMessageId = null,
                voiceRmsLevel = 0f
            )
        }
    }

    fun onAppBackgrounded() {
        // Immediately stop microphone resources & continuous loop when app leaves foreground
        isUserInitiatedStopOrSleep = true
        continuousListenJob?.cancel()
        voiceRecognizer.cancel()
        when (_uiState.value.assistantStatus) {
            AssistantStatus.SPEAKING -> voiceSynthesizer.pause()
            AssistantStatus.GENERATING_VOICE -> voiceSynthesizer.stop()
            else -> Unit
        }
        _uiState.update { state ->
            val nextStatus = when (state.assistantStatus) {
                AssistantStatus.LISTENING,
                AssistantStatus.SPEAKING,
                AssistantStatus.GENERATING_VOICE -> AssistantStatus.IDLE
                else -> state.assistantStatus
            }
            state.copy(assistantStatus = nextStatus, voiceRmsLevel = 0f)
        }
    }

    fun cycleVoiceRecognitionLanguage() {
        val order = listOf("auto", "bn-BD", "en-US")
        val current = _uiState.value.voiceRecognitionLanguage
        val next = order[(order.indexOf(current) + 1) % order.size]
        setVoiceRecognitionLanguage(next)
    }

    fun setVoiceRecognitionLanguage(languageTag: String) {
        viewModelScope.launch {
            settingsRepository.saveVoiceRecognitionLanguage(languageTag)
        }
        _uiState.update { it.copy(voiceRecognitionLanguage = languageTag) }
    }

    fun selectMaleTtsVoice(voiceName: String) {
        viewModelScope.launch {
            settingsRepository.saveSelectedTtsVoiceName(voiceName)
        }
        voiceSynthesizer.selectMaleVoice(voiceName)
        _uiState.update { it.copy(selectedTtsVoiceName = voiceName) }
    }

    fun refreshTtsVoices() {
        voiceSynthesizer.refreshVoices(
            savedVoiceName = _uiState.value.selectedTtsVoiceName,
            preferredLanguage = _uiState.value.preferredLanguage
        )
    }

    private fun effectiveRecognitionLanguage(): String {
        return when (_uiState.value.voiceRecognitionLanguage) {
            "bn-BD", "en-US" -> _uiState.value.voiceRecognitionLanguage
            else -> when (_uiState.value.preferredLanguage) {
                "English" -> "en-US"
                "বাংলা" -> "bn-BD"
                else -> "auto"
            }
        }
    }

    // ---- Chat Actions ----

    fun updateChatInput(value: String) {
        _uiState.update { it.copy(chatInput = value, chatErrorMessage = null) }
    }

    fun dismissChatError() {
        _uiState.update { state ->
            state.copy(
                chatErrorMessage = null,
                voiceErrorMessage = null,
                assistantStatus = if (state.assistantStatus == AssistantStatus.ERROR) {
                    AssistantStatus.IDLE
                } else {
                    state.assistantStatus
                }
            )
        }
    }

    fun sendMessage() {
        if (_uiState.value.isStreaming) return
        val prompt = _uiState.value.chatInput.trim()
        if (prompt.isEmpty()) {
            _uiState.update {
                it.copy(chatErrorMessage = GeminiException.EmptyMessage().userMessageBn)
            }
            return
        }

        val optimisticMsg = ChatMessage(
            id = "pending_user_${System.currentTimeMillis()}",
            isFromUser = true,
            text = prompt,
            timestamp = "Just now"
        )
        _uiState.update { state ->
            state.copy(
                chatInput = "",
                chatErrorMessage = null,
                chatMessages = state.chatMessages + optimisticMsg
            )
        }

        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            val convId = _uiState.value.activeConversationId ?: run {
                val active = chatRepository.ensureActiveConversation()
                attachConversationObserver(active.id, active.title)
                active.id
            }

            collectStreamProgress(chatRepository.sendUserMessageAndStreamReply(convId, prompt))
        }
    }

    fun retryMessage(failedAssistantMessageId: String) {
        if (_uiState.value.isStreaming) return
        val convId = _uiState.value.activeConversationId ?: return
        streamingJob?.cancel()
        streamingJob = viewModelScope.launch {
            collectStreamProgress(
                chatRepository.retryFailedMessage(convId, failedAssistantMessageId)
            )
        }
    }

    private suspend fun collectStreamProgress(flow: Flow<ChatStreamProgress>) {
        continuousListenJob?.cancel()
        voiceSynthesizer.stop()
        isUserInitiatedStopOrSleep = false
        liveStreamingText = ""
        flow.collect { progress ->
            when (progress) {
                is ChatStreamProgress.Started -> {
                    liveStreamingText = ""
                    _uiState.update { state ->
                        state.copy(
                            isStreaming = true,
                            streamingMessageId = progress.assistantMessageId,
                            chatErrorMessage = null,
                            chatMessages = state.chatMessages.map { msg ->
                                if (msg.id == progress.assistantMessageId) {
                                    msg.copy(isStreaming = true, isError = false, text = "")
                                } else {
                                    msg
                                }
                            }
                        )
                    }
                }
                is ChatStreamProgress.Streaming -> {
                    liveStreamingText = progress.partialText
                    _uiState.update { state ->
                        state.copy(
                            isStreaming = true,
                            streamingMessageId = progress.assistantMessageId,
                            chatMessages = state.chatMessages.map { msg ->
                                if (msg.id == progress.assistantMessageId) {
                                    msg.copy(text = progress.partialText, isStreaming = true)
                                } else {
                                    msg
                                }
                            }
                        )
                    }
                }
                is ChatStreamProgress.Completed -> {
                    liveStreamingText = ""
                    _uiState.update { state ->
                        state.copy(
                            isStreaming = false,
                            streamingMessageId = null,
                            chatMessages = state.chatMessages.map { msg ->
                                if (msg.id == progress.assistantMessageId) {
                                    msg.copy(
                                        text = progress.fullText,
                                        isStreaming = false,
                                        isError = false
                                    )
                                } else {
                                    msg
                                }
                            }
                        )
                    }
                    // Automatically speak Gemini replies aloud when auto-speak is enabled
                    val snap = _uiState.value
                    if (snap.autoSpeakResponses &&
                        snap.assistantStatus != AssistantStatus.SLEEP &&
                        progress.fullText.isNotBlank()
                    ) {
                        speakAssistantResponse(
                            text = progress.fullText,
                            triggerContinuousListenAfter = false
                        )
                    }
                }
                is ChatStreamProgress.Failed -> {
                    liveStreamingText = ""
                    _uiState.update { state ->
                        state.copy(
                            isStreaming = false,
                            streamingMessageId = null,
                            chatErrorMessage = progress.error.userMessageBn
                        )
                    }
                }
            }
        }
    }

    fun startNewConversation() {
        streamingJob?.cancel()
        liveStreamingText = ""
        isVoiceRequestInProgress = false
        _uiState.update {
            it.copy(
                isStreaming = false,
                streamingMessageId = null,
                chatErrorMessage = null
            )
        }
        viewModelScope.launch {
            val created = chatRepository.createNewConversation()
            attachConversationObserver(created.id, created.title)
        }
    }

    fun selectConversation(conversationId: String) {
        if (conversationId == _uiState.value.activeConversationId) return
        streamingJob?.cancel()
        liveStreamingText = ""
        isVoiceRequestInProgress = false
        _uiState.update {
            it.copy(
                isStreaming = false,
                streamingMessageId = null,
                chatErrorMessage = null
            )
        }
        viewModelScope.launch {
            val selected = chatRepository.selectConversation(conversationId)
            if (selected != null) {
                attachConversationObserver(selected.id, selected.title)
            }
        }
    }

    fun clearActiveConversation() {
        val convId = _uiState.value.activeConversationId ?: return
        streamingJob?.cancel()
        liveStreamingText = ""
        isVoiceRequestInProgress = false
        _uiState.update {
            it.copy(
                isStreaming = false,
                streamingMessageId = null,
                chatErrorMessage = null
            )
        }
        viewModelScope.launch {
            chatRepository.clearConversation(convId)
        }
    }

    fun deleteConversation(conversationId: String) {
        val deletingActive = conversationId == _uiState.value.activeConversationId
        if (deletingActive) {
            streamingJob?.cancel()
            liveStreamingText = ""
            isVoiceRequestInProgress = false
            _uiState.update { it.copy(isStreaming = false, streamingMessageId = null) }
        }
        viewModelScope.launch {
            val nextActive = chatRepository.deleteConversation(conversationId)
            if (deletingActive) {
                attachConversationObserver(nextActive.id, nextActive.title)
            }
        }
    }

    // ---- AI Settings Actions ----

    fun updateApiKeyInput(value: String) {
        _uiState.update { it.copy(apiKeyInput = value) }
    }

    fun saveApiKey() {
        val clean = _uiState.value.apiKeyInput.trim()
        if (clean.isEmpty()) {
            _uiState.update {
                it.copy(connectionStatus = ConnectionStatus.Error(GeminiException.MissingApiKey().userMessageBn))
            }
            return
        }
        viewModelScope.launch {
            settingsRepository.saveApiKey(clean)
            _uiState.update {
                it.copy(
                    apiKeyInput = clean,
                    hasSavedApiKey = true,
                    maskedApiKey = maskApiKey(clean),
                    connectionStatus = ConnectionStatus.Saved
                )
            }
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            settingsRepository.clearApiKey()
            _uiState.update {
                it.copy(
                    apiKeyInput = "",
                    hasSavedApiKey = false,
                    maskedApiKey = "",
                    connectionStatus = ConnectionStatus.NotConfigured
                )
            }
        }
    }

    fun testApiConnection() {
        viewModelScope.launch {
            val keyToTest = _uiState.value.apiKeyInput.trim().ifEmpty {
                settingsRepository.getApiKey().trim()
            }
            if (keyToTest.isEmpty()) {
                _uiState.update {
                    it.copy(
                        connectionStatus = ConnectionStatus.Error(GeminiException.MissingApiKey().userMessageBn)
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(connectionStatus = ConnectionStatus.Testing) }
            val result = settingsRepository.testConnection(keyToTest, _uiState.value.selectedModelId)
            result.fold(
                onSuccess = { msg ->
                    if (!_uiState.value.hasSavedApiKey || _uiState.value.apiKeyInput.trim() == keyToTest) {
                        settingsRepository.saveApiKey(keyToTest)
                    }
                    _uiState.update {
                        it.copy(
                            hasSavedApiKey = true,
                            maskedApiKey = maskApiKey(keyToTest),
                            connectionStatus = ConnectionStatus.Connected(msg)
                        )
                    }
                },
                onFailure = { error ->
                    val bnMessage = (error as? GeminiException)?.userMessageBn
                        ?: GeminiException.MalformedResponse(error).userMessageBn
                    _uiState.update {
                        it.copy(connectionStatus = ConnectionStatus.Error(bnMessage))
                    }
                }
            )
        }
    }

    fun selectGeminiModel(modelId: String) {
        viewModelScope.launch {
            settingsRepository.saveSelectedModel(modelId)
        }
        _uiState.update { state ->
            val updatedStatus = if (state.connectionStatus is ConnectionStatus.Connected) {
                ConnectionStatus.Saved
            } else {
                state.connectionStatus
            }
            state.copy(selectedModelId = modelId, connectionStatus = updatedStatus)
        }
    }

    // ---- Notes & Vision preview actions ----

    fun updateNoteSearch(query: String) {
        _uiState.update { it.copy(noteSearchQuery = query) }
    }

    fun selectNoteCategory(category: String) {
        _uiState.update { it.copy(selectedNoteCategory = category) }
    }

    fun addNote(title: String, content: String, category: String) {
        if (title.isBlank() && content.isBlank()) return
        _uiState.update { state ->
            val created = NoteItem(
                id = "note_${state.notes.size + 1}",
                title = title.ifBlank { "Untitled Note" },
                content = content.ifBlank { "Draft note created in TOHID AI." },
                category = category,
                updatedAt = "Just now",
                isPinned = false
            )
            state.copy(notes = listOf(created) + state.notes)
        }
    }

    fun selectVisionMode(mode: String) {
        _uiState.update { it.copy(selectedVisionMode = mode) }
    }

    fun updateVisionQuestion(query: String) {
        _uiState.update { it.copy(visionQuestion = query) }
    }

    fun triggerVisionCapturePreview() {
        _uiState.update { it.copy(visionPreviewCaptured = !it.visionPreviewCaptured) }
    }

    // ---- Voice & Appearance Settings ----

    fun updateVoiceSpeed(value: Float) {
        val clamped = value.coerceIn(0.7f, 1.5f)
        viewModelScope.launch { settingsRepository.saveVoiceSpeed(clamped) }
        _uiState.update { it.copy(voiceSpeed = clamped) }
    }

    fun updateVoicePitch(value: Float) {
        val clamped = value.coerceIn(0.7f, 1.3f)
        viewModelScope.launch { settingsRepository.saveVoicePitch(clamped) }
        _uiState.update { it.copy(voicePitch = clamped) }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveWakeWordEnabled(enabled) }
        _uiState.update { it.copy(wakeWordEnabled = enabled) }
    }

    fun selectVoiceProfile(profile: String) {
        val recommendedPitch = when (profile) {
            "Tohid Deep Studio" -> 0.85f
            "Tohid Crisp" -> 1.0f
            else -> 0.95f
        }
        viewModelScope.launch {
            settingsRepository.saveSelectedVoiceProfile(profile)
            settingsRepository.saveVoicePitch(recommendedPitch)
        }
        _uiState.update { it.copy(selectedVoiceProfile = profile, voicePitch = recommendedPitch) }
    }

    fun updateNeonGlowIntensity(value: Float) {
        _uiState.update { it.copy(neonGlowIntensity = value) }
    }

    fun setAmbientAnimationsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(ambientAnimationsEnabled = enabled) }
    }

    fun setContextMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveContextMemory(enabled)
        }
        _uiState.update { it.copy(contextMemoryEnabled = enabled) }
    }

    fun setBilingualAutoDetect(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.saveBilingualAutoDetect(enabled)
        }
        _uiState.update { it.copy(bilingualAutoDetect = enabled) }
    }

    fun selectPreferredLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.savePreferredLanguage(language)
        }
        _uiState.update { it.copy(preferredLanguage = language) }
    }

    fun setPrivateSessionLock(enabled: Boolean) {
        _uiState.update { it.copy(privateSessionLock = enabled) }
    }

    fun setAutoSpeakResponses(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveAutoSpeakResponses(enabled) }
        if (!enabled &&
            (_uiState.value.assistantStatus == AssistantStatus.SPEAKING ||
                _uiState.value.assistantStatus == AssistantStatus.GENERATING_VOICE)
        ) {
            voiceSynthesizer.stop()
        }
        _uiState.update { it.copy(autoSpeakResponses = enabled) }
    }

    fun setContinuousConversationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.saveContinuousConversation(enabled) }
        if (!enabled) {
            continuousListenJob?.cancel()
        }
        _uiState.update { it.copy(continuousConversationEnabled = enabled) }
    }

    fun selectVoiceEngineProvider(provider: VoiceEngineProvider) {
        viewModelScope.launch {
            settingsRepository.saveVoiceEngineProvider(provider.id)
        }
        _uiState.update {
            it.copy(
                voiceEngineProvider = provider,
                voiceErrorMessage = null,
                assistantStatus = if (it.assistantStatus == AssistantStatus.ERROR) {
                    AssistantStatus.IDLE
                } else {
                    it.assistantStatus
                }
            )
        }
        pushElevenLabsConfigToSynthesizer()
    }

    fun updateElevenLabsApiKeyInput(value: String) {
        _uiState.update { it.copy(elevenLabsApiKeyInput = value) }
    }

    fun saveElevenLabsApiKey() {
        val clean = _uiState.value.elevenLabsApiKeyInput.trim()
        if (clean.isEmpty()) {
            _uiState.update {
                it.copy(
                    elevenLabsConnectionStatus = ConnectionStatus.Error(
                        ElevenLabsException.MissingApiKey().userMessageBn
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            settingsRepository.saveElevenLabsApiKey(clean)
            _uiState.update {
                it.copy(
                    elevenLabsApiKeyInput = clean,
                    hasSavedElevenLabsKey = true,
                    maskedElevenLabsKey = maskApiKey(clean),
                    elevenLabsConnectionStatus = ConnectionStatus.Saved,
                    voiceErrorMessage = null
                )
            }
            pushElevenLabsConfigToSynthesizer()
        }
    }

    fun clearElevenLabsApiKey() {
        viewModelScope.launch {
            settingsRepository.clearElevenLabsApiKey()
            _uiState.update {
                it.copy(
                    elevenLabsApiKeyInput = "",
                    hasSavedElevenLabsKey = false,
                    maskedElevenLabsKey = "",
                    elevenLabsConnectionStatus = ConnectionStatus.NotConfigured
                )
            }
            pushElevenLabsConfigToSynthesizer()
        }
    }

    fun testElevenLabsConnection() {
        viewModelScope.launch {
            val keyToTest = _uiState.value.elevenLabsApiKeyInput.trim().ifEmpty {
                settingsRepository.getElevenLabsApiKey().trim()
            }
            if (keyToTest.isEmpty()) {
                _uiState.update {
                    it.copy(
                        elevenLabsConnectionStatus = ConnectionStatus.Error(
                            ElevenLabsException.MissingApiKey().userMessageBn
                        )
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(elevenLabsConnectionStatus = ConnectionStatus.Testing) }
            val result = settingsRepository.testElevenLabsConnection(keyToTest)
            result.fold(
                onSuccess = { info ->
                    if (!_uiState.value.hasSavedElevenLabsKey ||
                        _uiState.value.elevenLabsApiKeyInput.trim() == keyToTest
                    ) {
                        settingsRepository.saveElevenLabsApiKey(keyToTest)
                    }
                    _uiState.update {
                        it.copy(
                            hasSavedElevenLabsKey = true,
                            maskedElevenLabsKey = maskApiKey(keyToTest),
                            elevenLabsConnectionStatus = ConnectionStatus.Connected(info.statusMessageBn),
                            availableElevenLabsVoices = info.fetchedMaleVoices.ifEmpty {
                                it.availableElevenLabsVoices
                            },
                            voiceErrorMessage = null
                        )
                    }
                    pushElevenLabsConfigToSynthesizer()
                },
                onFailure = { error ->
                    val bnMsg = (error as? ElevenLabsException)?.userMessageBn
                        ?: ElevenLabsException.AudioGenerationFailed(cause = error).userMessageBn
                    _uiState.update {
                        it.copy(elevenLabsConnectionStatus = ConnectionStatus.Error(bnMsg))
                    }
                }
            )
        }
    }

    fun updateElevenLabsVoiceId(voiceId: String) {
        _uiState.update { it.copy(elevenLabsVoiceId = voiceId) }
        pushElevenLabsConfigToSynthesizer()
    }

    fun selectElevenLabsVoice(voiceId: String) {
        val clean = voiceId.trim().ifBlank { ElevenLabsConfig.DEFAULT_ELEVENLABS_VOICE_ID }
        viewModelScope.launch {
            settingsRepository.saveElevenLabsVoiceId(clean)
        }
        _uiState.update { it.copy(elevenLabsVoiceId = clean, voiceErrorMessage = null) }
        pushElevenLabsConfigToSynthesizer()
    }

    fun selectElevenLabsModel(modelId: String) {
        viewModelScope.launch {
            settingsRepository.saveElevenLabsModelId(modelId)
        }
        _uiState.update { it.copy(elevenLabsModelId = modelId, voiceErrorMessage = null) }
        pushElevenLabsConfigToSynthesizer()
    }

    fun updateElevenLabsStability(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        viewModelScope.launch { settingsRepository.saveElevenLabsStability(clamped) }
        _uiState.update { it.copy(elevenLabsStability = clamped) }
        pushElevenLabsConfigToSynthesizer()
    }

    fun updateElevenLabsSimilarityBoost(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        viewModelScope.launch { settingsRepository.saveElevenLabsSimilarityBoost(clamped) }
        _uiState.update { it.copy(elevenLabsSimilarityBoost = clamped) }
        pushElevenLabsConfigToSynthesizer()
    }

    fun saveExternalTtsConfig(
        enabled: Boolean,
        endpointUrl: String,
        apiKey: String,
        voiceId: String
    ) {
        val cleanUrl = endpointUrl.trim()
        val cleanKey = apiKey.trim()
        val cleanVoice = voiceId.trim().ifBlank { "onyx" }
        viewModelScope.launch {
            settingsRepository.saveExternalTtsConfig(enabled, cleanUrl, cleanKey, cleanVoice)
        }
        _uiState.update {
            it.copy(
                externalTtsEnabled = enabled,
                externalTtsEndpointUrl = cleanUrl,
                externalTtsApiKey = cleanKey,
                externalTtsVoiceId = cleanVoice
            )
        }
        pushExternalTtsConfigToSynthesizer()
    }

    fun testMaleVoiceOutput() {
        val sample = if (_uiState.value.preferredLanguage == "English") {
            "Hello! I am TOHID AI, your intelligent male companion. My voice output is active."
        } else {
            "আসসালামু আলাইকুম! আমি তৌহিদ এআই। আমার পুরুষ কণ্ঠের ভয়েস আউটপুট এখন সঠিকভাবে কাজ করছে।"
        }
        speakAssistantResponse(text = sample, triggerContinuousListenAfter = false)
    }

    // ---- Real Termux Power Autonomous Agent ----

    fun refreshTermuxEnvironment() {
        val env = termuxCommander?.inspectEnvironment() ?: return
        _uiState.update { state ->
            state.copy(
                termuxAgent = state.termuxAgent.copy(
                    environment = env.copy(
                        lastDetectedExternalAppsBlocked = state.termuxAgent.environment.lastDetectedExternalAppsBlocked
                    )
                )
            )
        }
    }

    fun openTermuxApp() {
        val opened = termuxCommander?.openTermuxApp() ?: false
        if (!opened) {
            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        agentBannerError = "Termux অ্যাপ খোলা যায়নি। ফোনে com.termux ইনস্টল আছে কি না যাচাই করুন।"
                    )
                )
            }
        }
    }

    fun openTermuxInstallPage() {
        termuxCommander?.openTermuxInstallPage()
    }

    fun updateTermuxInstruction(value: String) {
        _uiState.update { state ->
            state.copy(
                termuxAgent = state.termuxAgent.copy(
                    instructionInput = value,
                    agentBannerError = null
                )
            )
        }
    }

    fun updateTermuxWorkdir(value: String) {
        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(workingDirectory = value))
        }
    }

    fun toggleTermuxBackgroundCapture(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(runInBackgroundCapture = enabled))
        }
    }

    fun toggleTermuxAutoAnalyzeErrors(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(autoAnalyzeErrors = enabled))
        }
    }

    fun updatePendingTermuxCommand(command: String) {
        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(editablePendingCommand = command))
        }
    }

    fun resetTermuxWorkflow() {
        termuxJob?.cancel()
        _uiState.update { state ->
            state.copy(
                termuxAgent = state.termuxAgent.copy(
                    phase = TermuxAgentPhase.IDLE,
                    activePlan = null,
                    currentStepIndex = 0,
                    editablePendingCommand = "",
                    errorDiagnosis = null,
                    finalHonestReport = null,
                    agentBannerError = null
                )
            )
        }
    }

    fun analyzeAndPlanTermuxTask(overrideInstruction: String? = null) {
        val instruction = (overrideInstruction ?: _uiState.value.termuxAgent.instructionInput).trim()
        if (instruction.isEmpty()) {
            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        agentBannerError = "অনুগ্রহ করে Termux-এর জন্য একটি নির্দেশ লিখুন।"
                    )
                )
            }
            return
        }
        val engine = termuxAgentEngine
        if (engine == null) {
            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        phase = TermuxAgentPhase.FAILED,
                        agentBannerError = "Termux Agent Engine কনফিগার করা হয়নি।"
                    )
                )
            }
            return
        }

        termuxJob?.cancel()
        termuxJob = viewModelScope.launch {
            val apiKey = resolveActiveGeminiApiKey()
            val modelId = _uiState.value.selectedModelId
            val workdir = _uiState.value.termuxAgent.workingDirectory.trim()
                .ifBlank { TermuxConstants.DEFAULT_WORKDIR }
            val env = termuxCommander?.inspectEnvironment() ?: _uiState.value.termuxAgent.environment

            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        environment = env,
                        instructionInput = instruction,
                        phase = TermuxAgentPhase.ANALYZING_INSTRUCTION,
                        activePlan = null,
                        currentStepIndex = 0,
                        editablePendingCommand = "",
                        errorDiagnosis = null,
                        finalHonestReport = null,
                        agentBannerError = null,
                        logs = state.termuxAgent.logs + TermuxLogEntry(
                            id = "log_${UUID.randomUUID()}",
                            timestampLabel = nowShortTime(),
                            title = "Step 1-4: Gemini Task Analysis",
                            note = "Instruction: $instruction"
                        )
                    )
                )
            }

            val planResult = engine.createExecutionPlan(
                apiKey = apiKey,
                modelId = modelId,
                instruction = instruction,
                workdir = workdir,
                preferredLanguage = _uiState.value.preferredLanguage
            )

            planResult.fold(
                onSuccess = { plan ->
                    val firstCmd = plan.steps.firstOrNull()?.command.orEmpty()
                    _uiState.update { state ->
                        state.copy(
                            termuxAgent = state.termuxAgent.copy(
                                phase = TermuxAgentPhase.AWAITING_APPROVAL,
                                activePlan = plan,
                                currentStepIndex = 0,
                                editablePendingCommand = firstCmd,
                                logs = state.termuxAgent.logs + TermuxLogEntry(
                                    id = "log_${UUID.randomUUID()}",
                                    timestampLabel = nowShortTime(),
                                    title = "Plan Ready — Awaiting User Approval",
                                    note = "${plan.steps.size} command step(s) prepared. Nothing will execute until approved."
                                )
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val msg = (error as? GeminiException)?.userMessageBn
                        ?: error.message
                        ?: "Gemini দিয়ে পরিকল্পনা তৈরি করা যায়নি।"
                    _uiState.update { state ->
                        state.copy(
                            termuxAgent = state.termuxAgent.copy(
                                phase = TermuxAgentPhase.FAILED,
                                agentBannerError = msg,
                                logs = state.termuxAgent.logs + TermuxLogEntry(
                                    id = "log_${UUID.randomUUID()}",
                                    timestampLabel = nowShortTime(),
                                    title = "Planning Error",
                                    note = msg,
                                    isError = true
                                )
                            )
                        )
                    }
                }
            )
        }
    }

    fun approveAndExecuteCurrentTermuxStep() {
        val agent = _uiState.value.termuxAgent
        val plan = agent.activePlan ?: return
        val stepIdx = agent.currentStepIndex
        val step = plan.steps.getOrNull(stepIdx) ?: return
        if (step.status != TermuxStepStatus.PENDING_APPROVAL) return

        val commander = termuxCommander
        if (commander == null) {
            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        phase = TermuxAgentPhase.FAILED,
                        agentBannerError = "TermuxCommander উপলব্ধ নয়।"
                    )
                )
            }
            return
        }

        val approvedCommand = agent.editablePendingCommand.trim().ifBlank { step.command }
        val updatedStepsRunning = plan.steps.toMutableList().apply {
            this[stepIdx] = step.copy(
                command = approvedCommand,
                status = TermuxStepStatus.APPROVED_RUNNING
            )
        }

        termuxJob?.cancel()
        termuxJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        phase = TermuxAgentPhase.EXECUTING_IN_TERMUX,
                        activePlan = plan.copy(steps = updatedStepsRunning),
                        errorDiagnosis = null,
                        agentBannerError = null
                    )
                )
            }

            val request = TermuxCommandRequest(
                executionId = "termux_${UUID.randomUUID()}",
                command = approvedCommand,
                workdir = step.workdir.ifBlank { agent.workingDirectory },
                runInBackground = agent.runInBackgroundCapture
            )
            val result = commander.executeCommand(request)
            val latestEnv = commander.inspectEnvironment()
            val externalBlocked = result.termuxErrorMessage
                ?.contains("allow-external-apps", ignoreCase = true) == true

            val stepSucceeded = result.isConfirmedSuccess ||
                (result.dispatchedToTermux && !result.executedInBackground && result.termuxErrorMessage.isNullOrBlank())

            val finalStepStatus = if (stepSucceeded) {
                TermuxStepStatus.SUCCEEDED
            } else {
                TermuxStepStatus.FAILED
            }

            val currentPlanAfterRun = (_uiState.value.termuxAgent.activePlan ?: plan).let { p ->
                val list = p.steps.toMutableList()
                list[stepIdx] = list[stepIdx].copy(
                    command = approvedCommand,
                    status = finalStepStatus,
                    lastResult = result
                )
                p.copy(steps = list)
            }

            val logEntry = TermuxLogEntry(
                id = "log_${UUID.randomUUID()}",
                timestampLabel = nowShortTime(),
                title = if (stepSucceeded) {
                    if (result.executedInBackground) "Step ${step.stepNumber} Verified (Exit 0)"
                    else "Step ${step.stepNumber} Opened in Termux Foreground"
                } else {
                    "Step ${step.stepNumber} Failed"
                },
                command = approvedCommand,
                exitCode = result.exitCode,
                stdout = result.stdout,
                stderr = result.stderr,
                note = result.termuxErrorMessage ?: if (!result.executedInBackground && result.dispatchedToTermux) {
                    "Dispatched to Termux UI (foreground mode does not capture stdout back)."
                } else {
                    ""
                },
                isError = !stepSucceeded
            )

            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        environment = latestEnv.copy(
                            lastDetectedExternalAppsBlocked = externalBlocked ||
                                state.termuxAgent.environment.lastDetectedExternalAppsBlocked
                        ),
                        activePlan = currentPlanAfterRun,
                        logs = state.termuxAgent.logs + logEntry
                    )
                )
            }

            if (stepSucceeded) {
                advanceOrVerifyPlan(currentPlanAfterRun, stepIdx)
            } else {
                handleFailedTermuxStep(
                    plan = currentPlanAfterRun,
                    failedIdx = stepIdx,
                    failedStep = currentPlanAfterRun.steps[stepIdx],
                    result = result
                )
            }
        }
    }

    fun rejectCurrentTermuxStep() {
        val agent = _uiState.value.termuxAgent
        val plan = agent.activePlan ?: return
        val idx = agent.currentStepIndex
        val step = plan.steps.getOrNull(idx) ?: return
        if (step.status != TermuxStepStatus.PENDING_APPROVAL) return

        val updatedList = plan.steps.toMutableList().apply {
            this[idx] = step.copy(status = TermuxStepStatus.REJECTED)
        }
        val updatedPlan = plan.copy(steps = updatedList)
        _uiState.update { state ->
            state.copy(
                termuxAgent = state.termuxAgent.copy(
                    activePlan = updatedPlan,
                    logs = state.termuxAgent.logs + TermuxLogEntry(
                        id = "log_${UUID.randomUUID()}",
                        timestampLabel = nowShortTime(),
                        title = "Step ${step.stepNumber} Skipped by User",
                        command = step.command,
                        note = "Not executed because user did not approve."
                    )
                )
            )
        }
        termuxJob?.cancel()
        termuxJob = viewModelScope.launch {
            advanceOrVerifyPlan(updatedPlan, idx)
        }
    }

    private suspend fun advanceOrVerifyPlan(plan: com.example.termux.TermuxExecutionPlan, currentIdx: Int) {
        val nextIdx = (currentIdx + 1 until plan.steps.size).firstOrNull { i ->
            plan.steps[i].status == TermuxStepStatus.PENDING_APPROVAL
        }
        if (nextIdx != null) {
            _uiState.update { state ->
                state.copy(
                    termuxAgent = state.termuxAgent.copy(
                        phase = TermuxAgentPhase.AWAITING_APPROVAL,
                        currentStepIndex = nextIdx,
                        editablePendingCommand = plan.steps[nextIdx].command
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(phase = TermuxAgentPhase.VERIFYING_RESULT))
        }
        val apiKey = resolveActiveGeminiApiKey()
        val report = termuxAgentEngine?.generateVerificationReport(
            apiKey = apiKey,
            modelId = _uiState.value.selectedModelId,
            plan = plan,
            stepHistory = plan.steps,
            preferredLanguage = _uiState.value.preferredLanguage
        ) ?: "Workflow finished."

        val lastEffectiveStep = plan.steps.lastOrNull { it.status != TermuxStepStatus.REJECTED }
        val unrecoveredFailure = plan.steps.withIndex().any { (idx, s) ->
            s.status == TermuxStepStatus.FAILED &&
                plan.steps.drop(idx + 1).none { later ->
                    later.isFixStep && later.status == TermuxStepStatus.SUCCEEDED
                }
        }
        val anySucceeded = plan.steps.any { it.status == TermuxStepStatus.SUCCEEDED }
        val finalPhase = if (!unrecoveredFailure &&
            anySucceeded &&
            lastEffectiveStep?.status == TermuxStepStatus.SUCCEEDED
        ) {
            TermuxAgentPhase.COMPLETED
        } else {
            TermuxAgentPhase.FAILED
        }

        _uiState.update { state ->
            state.copy(
                termuxAgent = state.termuxAgent.copy(
                    phase = finalPhase,
                    finalHonestReport = report,
                    editablePendingCommand = ""
                )
            )
        }
    }

    private suspend fun handleFailedTermuxStep(
        plan: com.example.termux.TermuxExecutionPlan,
        failedIdx: Int,
        failedStep: TermuxPlanStep,
        result: com.example.termux.TermuxCommandResult
    ) {
        val agent = _uiState.value.termuxAgent
        val engine = termuxAgentEngine
        val apiKey = resolveActiveGeminiApiKey()

        if (agent.autoAnalyzeErrors && engine != null && result.dispatchedToTermux && apiKey.isNotBlank()) {
            _uiState.update { state ->
                state.copy(termuxAgent = state.termuxAgent.copy(phase = TermuxAgentPhase.ANALYZING_ERROR))
            }
            val fixResult = engine.analyzeErrorAndProposeFix(
                apiKey = apiKey,
                modelId = _uiState.value.selectedModelId,
                taskPrompt = plan.taskPrompt,
                failedStep = failedStep,
                result = result,
                preferredLanguage = _uiState.value.preferredLanguage
            )
            fixResult.onSuccess { proposal ->
                if (proposal.fixSteps.isNotEmpty()) {
                    val insertedIdx = failedIdx + 1
                    val merged = plan.steps.toMutableList().apply {
                        addAll(insertedIdx, proposal.fixSteps)
                    }.mapIndexed { idx, s -> s.copy(stepNumber = idx + 1) }
                    val updatedPlan = plan.copy(steps = merged)
                    _uiState.update { state ->
                        state.copy(
                            termuxAgent = state.termuxAgent.copy(
                                phase = TermuxAgentPhase.AWAITING_APPROVAL,
                                activePlan = updatedPlan,
                                currentStepIndex = insertedIdx,
                                editablePendingCommand = merged[insertedIdx].command,
                                errorDiagnosis = proposal.diagnosis,
                                logs = state.termuxAgent.logs + TermuxLogEntry(
                                    id = "log_${UUID.randomUUID()}",
                                    timestampLabel = nowShortTime(),
                                    title = "Gemini Proposed Fix (Approval Required)",
                                    note = proposal.diagnosis
                                )
                            )
                        )
                    }
                    return
                }
            }
        }

        val honestReport = engine?.generateVerificationReport(
            apiKey = apiKey,
            modelId = _uiState.value.selectedModelId,
            plan = plan,
            stepHistory = plan.steps,
            preferredLanguage = _uiState.value.preferredLanguage
        ) ?: (result.termuxErrorMessage ?: "Command failed with exit code ${result.exitCode}.")

        _uiState.update { state ->
            state.copy(
                termuxAgent = state.termuxAgent.copy(
                    phase = TermuxAgentPhase.FAILED,
                    errorDiagnosis = result.termuxErrorMessage ?: result.stderr.ifBlank { null },
                    finalHonestReport = honestReport,
                    agentBannerError = result.termuxErrorMessage
                )
            )
        }
    }

    // ---- Website Builder, Android App Builder & Web Search ----

    fun updateWebsiteProjectName(name: String) {
        val sanitizedSlug = name.trim().lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-')
            .ifBlank { "web-project" }
        _uiState.update { state ->
            state.copy(
                websiteBuilder = state.websiteBuilder.copy(
                    projectName = name,
                    targetDirectory = "${TermuxConstants.DEFAULT_WORKDIR}/tohid_projects/websites/$sanitizedSlug",
                    errorMessage = null
                )
            )
        }
    }

    fun updateWebsiteDirectory(dir: String) {
        _uiState.update { state ->
            state.copy(websiteBuilder = state.websiteBuilder.copy(targetDirectory = dir))
        }
    }

    fun selectWebsiteStack(stack: WebsiteStack) {
        _uiState.update { state ->
            state.copy(websiteBuilder = state.websiteBuilder.copy(selectedStack = stack))
        }
    }

    fun updateWebsitePrompt(prompt: String) {
        _uiState.update { state ->
            state.copy(websiteBuilder = state.websiteBuilder.copy(prompt = prompt, errorMessage = null))
        }
    }

    fun generateWebsiteBlueprint() {
        val wb = _uiState.value.websiteBuilder
        if (wb.prompt.isBlank()) return
        builderJob?.cancel()
        builderJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    websiteBuilder = state.websiteBuilder.copy(
                        isGenerating = true,
                        errorMessage = null
                    )
                )
            }
            val apiKey = resolveActiveGeminiApiKey()
            val result = settingsRepository.generateSingleReply(
                apiKey = apiKey,
                modelId = _uiState.value.selectedModelId,
                systemInstruction = "You are TOHID AI's Website Builder Architect. Generate clean, complete, production-ready website project structure, starter code, and Termux setup/run commands.",
                userPrompt = """
                    Project Name: ${wb.projectName}
                    Stack: ${wb.selectedStack.label} (${wb.selectedStack.runtimeHint})
                    Target Folder: ${wb.targetDirectory}
                    Requirements: ${wb.prompt}
                """.trimIndent()
            )
            result.fold(
                onSuccess = { text ->
                    _uiState.update { state ->
                        state.copy(
                            websiteBuilder = state.websiteBuilder.copy(
                                isGenerating = false,
                                generatedBlueprint = text
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val msg = (error as? GeminiException)?.userMessageBn ?: "Blueprint তৈরি করা যায়নি।"
                    _uiState.update { state ->
                        state.copy(
                            websiteBuilder = state.websiteBuilder.copy(
                                isGenerating = false,
                                errorMessage = msg
                            )
                        )
                    }
                }
            )
        }
    }

    fun buildWebsiteTermuxInstruction(): String {
        val wb = _uiState.value.websiteBuilder
        val target = wb.targetDirectory.trim()
            .ifBlank { "${TermuxConstants.DEFAULT_WORKDIR}/tohid_projects/websites/site" }
        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(workingDirectory = TermuxConstants.DEFAULT_WORKDIR))
        }
        return """
            Create a complete ${wb.selectedStack.label} website project named "${wb.projectName}" inside $target.
            Features requested: ${wb.prompt}
            Steps required:
            1. Ensure project directory $target exists (`mkdir -p $target`).
            2. Create the actual source files (e.g., index.html, styles.css, app.js or stack files) inside $target.
            3. Verify the created files and syntax check them (do not hang on an infinite foreground server inside background mode; verify files and report how to serve on localhost:8080).
        """.trimIndent()
    }

    fun saveWebsiteBlueprintToNotes() {
        val wb = _uiState.value.websiteBuilder
        if (wb.generatedBlueprint.isBlank()) return
        addNote(
            title = "Web: ${wb.projectName} (${wb.selectedStack.label})",
            content = wb.generatedBlueprint.take(1500),
            category = "Code"
        )
    }

    fun updateAndroidAppName(name: String) {
        val folderName = name.trim().replace(Regex("[^A-Za-z0-9_-]+"), "").ifBlank { "MyAndroidApp" }
        _uiState.update { state ->
            state.copy(
                androidAppBuilder = state.androidAppBuilder.copy(
                    appName = name,
                    targetDirectory = "${TermuxConstants.DEFAULT_WORKDIR}/tohid_projects/android/$folderName",
                    errorMessage = null
                )
            )
        }
    }

    fun updateAndroidPackageName(pkg: String) {
        _uiState.update { state ->
            state.copy(androidAppBuilder = state.androidAppBuilder.copy(packageName = pkg))
        }
    }

    fun updateAndroidDirectory(dir: String) {
        _uiState.update { state ->
            state.copy(androidAppBuilder = state.androidAppBuilder.copy(targetDirectory = dir))
        }
    }

    fun selectAndroidTemplate(template: AndroidProjectTemplate) {
        _uiState.update { state ->
            state.copy(androidAppBuilder = state.androidAppBuilder.copy(selectedTemplate = template))
        }
    }

    fun updateAndroidPrompt(prompt: String) {
        _uiState.update { state ->
            state.copy(androidAppBuilder = state.androidAppBuilder.copy(prompt = prompt, errorMessage = null))
        }
    }

    fun generateAndroidAppSpec() {
        val ab = _uiState.value.androidAppBuilder
        if (ab.prompt.isBlank()) return
        builderJob?.cancel()
        builderJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    androidAppBuilder = state.androidAppBuilder.copy(
                        isGenerating = true,
                        errorMessage = null
                    )
                )
            }
            val apiKey = resolveActiveGeminiApiKey()
            val result = settingsRepository.generateSingleReply(
                apiKey = apiKey,
                modelId = _uiState.value.selectedModelId,
                systemInstruction = "You are TOHID AI's Android App Builder Engineer. Produce a real Jetpack Compose + Kotlin + Gradle project layout, key Kotlin source files, and Termux Gradle assembleDebug commands.",
                userPrompt = """
                    App Name: ${ab.appName}
                    Package Name: ${ab.packageName}
                    Template: ${ab.selectedTemplate.label}
                    Target Directory: ${ab.targetDirectory}
                    Features: ${ab.prompt}
                """.trimIndent()
            )
            result.fold(
                onSuccess = { text ->
                    _uiState.update { state ->
                        state.copy(
                            androidAppBuilder = state.androidAppBuilder.copy(
                                isGenerating = false,
                                generatedSpec = text
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val msg = (error as? GeminiException)?.userMessageBn ?: "Android স্পেক তৈরি করা যায়নি।"
                    _uiState.update { state ->
                        state.copy(
                            androidAppBuilder = state.androidAppBuilder.copy(
                                isGenerating = false,
                                errorMessage = msg
                            )
                        )
                    }
                }
            )
        }
    }

    fun buildAndroidTermuxInstruction(): String {
        val ab = _uiState.value.androidAppBuilder
        val target = ab.targetDirectory.trim()
            .ifBlank { "${TermuxConstants.DEFAULT_WORKDIR}/tohid_projects/android/StarterApp" }
        _uiState.update { state ->
            state.copy(termuxAgent = state.termuxAgent.copy(workingDirectory = TermuxConstants.DEFAULT_WORKDIR))
        }
        return """
            Create and build an Android project named "${ab.appName}" (package ${ab.packageName}, template ${ab.selectedTemplate.label}) in $target.
            Requirements: ${ab.prompt}
            Steps required:
            1. Inspect Termux environment (`java -version`, `gradle -v`, and `ANDROID_HOME` / Android SDK path).
            2. Create $target with Gradle/Kotlin Compose project files (settings.gradle.kts, build.gradle.kts, app/build.gradle.kts, AndroidManifest.xml, MainActivity.kt).
            3. Run Gradle assembleDebug (`gradle assembleDebug` or `./gradlew assembleDebug`) if Android SDK & Gradle are available, and verify any produced APK with `find $target -name "*.apk"`.
        """.trimIndent()
    }

    fun saveAndroidSpecToNotes() {
        val ab = _uiState.value.androidAppBuilder
        if (ab.generatedSpec.isBlank()) return
        addNote(
            title = "Android: ${ab.appName} (${ab.packageName})",
            content = ab.generatedSpec.take(1500),
            category = "Code"
        )
    }

    fun updateWebSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(webSearch = state.webSearch.copy(query = query, errorMessage = null))
        }
    }

    fun runWebSearchSynthesis() {
        val query = _uiState.value.webSearch.query.trim()
        if (query.isEmpty()) return
        builderJob?.cancel()
        builderJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(webSearch = state.webSearch.copy(isSearching = true, errorMessage = null))
            }
            val apiKey = resolveActiveGeminiApiKey()
            val result = settingsRepository.generateSingleReply(
                apiKey = apiKey,
                modelId = _uiState.value.selectedModelId,
                systemInstruction = "You are TOHID AI's Technical Research Assistant. Provide accurate, structured answers, actionable developer steps, and search keywords in ${_uiState.value.preferredLanguage}.",
                userPrompt = query
            )
            result.fold(
                onSuccess = { text ->
                    _uiState.update { state ->
                        state.copy(
                            webSearch = state.webSearch.copy(
                                isSearching = false,
                                synthesisOutput = text
                            )
                        )
                    }
                },
                onFailure = { error ->
                    val msg = (error as? GeminiException)?.userMessageBn ?: "রিসার্চ ফলাফল আনা যায়নি।"
                    _uiState.update { state ->
                        state.copy(
                            webSearch = state.webSearch.copy(
                                isSearching = false,
                                errorMessage = msg
                            )
                        )
                    }
                }
            )
        }
    }

    private suspend fun resolveActiveGeminiApiKey(): String {
        return _uiState.value.apiKeyInput.trim().ifEmpty {
            settingsRepository.getApiKey().trim()
        }
    }

    private fun nowShortTime(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    }

    override fun onCleared() {
        super.onCleared()
        continuousListenJob?.cancel()
        termuxJob?.cancel()
        builderJob?.cancel()
        voiceRecognizer.release()
        voiceSynthesizer.release()
    }

    private fun MessageEntity.toUiModel(
        activeStreamId: String?,
        liveStreamText: String
    ): ChatMessage {
        val isCurrentlyStreaming = activeStreamId == id
        val effectiveText = if (isCurrentlyStreaming && liveStreamText.length > text.length) {
            liveStreamText
        } else {
            text
        }
        return ChatMessage(
            id = id,
            isFromUser = isFromUser,
            text = effectiveText,
            timestamp = timestampLabel,
            badge = badge,
            isError = isError,
            isStreaming = isCurrentlyStreaming,
            failedPrompt = failedPrompt
        )
    }

    private fun maskApiKey(key: String): String {
        val clean = key.trim()
        return if (clean.length <= 8) {
            "••••••••"
        } else {
            "${clean.take(4)}••••${clean.takeLast(4)}"
        }
    }

    private fun formatConversationTime(timestampMs: Long): String {
        return SimpleDateFormat("MMM d, hh:mm a", Locale.US).format(Date(timestampMs))
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val container = TohidAppContainer.getInstance(context)
            return provideFactory(
                chatRepository = container.chatRepository,
                settingsRepository = container.settingsRepository,
                voiceRecognizer = container.voiceRecognizer,
                voiceSynthesizer = container.voiceSynthesizer,
                termuxCommander = container.termuxCommander,
                termuxAgentEngine = container.termuxAgentEngine
            )
        }

        fun provideFactory(
            chatRepository: TohidChatRepository,
            settingsRepository: SettingsRepository,
            voiceRecognizer: VoiceRecognizer,
            voiceSynthesizer: VoiceSynthesizer,
            termuxCommander: TermuxCommander? = null,
            termuxAgentEngine: TermuxAgentEngine? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TohidUiViewModel(
                    chatRepository = chatRepository,
                    settingsRepository = settingsRepository,
                    voiceRecognizer = voiceRecognizer,
                    voiceSynthesizer = voiceSynthesizer,
                    termuxCommander = termuxCommander,
                    termuxAgentEngine = termuxAgentEngine
                ) as T
            }
        }
    }
}
