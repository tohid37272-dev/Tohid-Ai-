package com.example.ui.model

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class TohidUiState(
    val assistantStatus: AssistantStatus = AssistantStatus.IDLE,
    val aiMode: AiMode = AiMode.OMNI,
    val isOnline: Boolean = true,
    val chatMessages: List<ChatMessage> = defaultChatMessages,
    val chatInput: String = "",
    val notes: List<NoteItem> = defaultNotes,
    val noteSearchQuery: String = "",
    val selectedNoteCategory: String = "All",
    val selectedVisionMode: String = "Object",
    val visionQuestion: String = "",
    val visionPreviewCaptured: Boolean = false,
    // Settings UI state
    val voiceSpeed: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val wakeWordEnabled: Boolean = true,
    val selectedVoiceProfile: String = "Tohid Natural (Male)",
    val neonGlowIntensity: Float = 0.85f,
    val ambientAnimationsEnabled: Boolean = true,
    val compactDensity: Boolean = false,
    val contextMemoryEnabled: Boolean = true,
    val bilingualAutoDetect: Boolean = true,
    val preferredLanguage: String = "English & বাংলা",
    val privateSessionLock: Boolean = false
)

private val defaultChatMessages = listOf(
    ChatMessage(
        id = "m1",
        isFromUser = false,
        text = "স্বাগতম! I'm TOHID, your futuristic companion. Tell me what we're building or exploring today.",
        timestamp = "06:40 PM",
        badge = "TOHID • Omni"
    ),
    ChatMessage(
        id = "m2",
        isFromUser = true,
        text = "Design a sleek dark-purple Android interface with voice wave controls and bilingual Bengali support.",
        timestamp = "06:41 PM"
    ),
    ChatMessage(
        id = "m3",
        isFromUser = false,
        text = "আপনার কণ্ঠ, আমার জগৎ — I've prepared the dark amethyst glassmorphism stage, live audio visualizer, Camera Vision lens, and Termux tool cards for your review.",
        timestamp = "06:41 PM",
        badge = "UI Concept"
    )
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

class TohidUiViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TohidUiState())
    val uiState: StateFlow<TohidUiState> = _uiState.asStateFlow()

    fun cycleAiMode() {
        _uiState.update { state ->
            val modes = AiMode.entries
            val next = modes[(modes.indexOf(state.aiMode) + 1) % modes.size]
            state.copy(aiMode = next)
        }
    }

    fun setAssistantStatus(status: AssistantStatus) {
        _uiState.update { it.copy(assistantStatus = status) }
    }

    fun toggleVoiceStateOnHome() {
        _uiState.update { state ->
            val next = when (state.assistantStatus) {
                AssistantStatus.IDLE, AssistantStatus.SLEEP -> AssistantStatus.LISTENING
                AssistantStatus.LISTENING -> AssistantStatus.SPEAKING
                AssistantStatus.SPEAKING -> AssistantStatus.IDLE
            }
            state.copy(assistantStatus = next)
        }
    }

    fun toggleSleepMode() {
        _uiState.update { state ->
            val next = if (state.assistantStatus == AssistantStatus.SLEEP) {
                AssistantStatus.IDLE
            } else {
                AssistantStatus.SLEEP
            }
            state.copy(assistantStatus = next)
        }
    }

    fun stopAssistant() {
        _uiState.update { it.copy(assistantStatus = AssistantStatus.IDLE) }
    }

    fun updateChatInput(value: String) {
        _uiState.update { it.copy(chatInput = value) }
    }

    fun sendPreviewMessage() {
        val text = _uiState.value.chatInput.trim()
        if (text.isEmpty()) return
        _uiState.update { state ->
            val newMsg = ChatMessage(
                id = "user_${state.chatMessages.size + 1}",
                isFromUser = true,
                text = text,
                timestamp = "Just now"
            )
            state.copy(
                chatMessages = state.chatMessages + newMsg,
                chatInput = ""
            )
        }
    }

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

    fun updateVoiceSpeed(value: Float) {
        _uiState.update { it.copy(voiceSpeed = value) }
    }

    fun updateVoicePitch(value: Float) {
        _uiState.update { it.copy(voicePitch = value) }
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        _uiState.update { it.copy(wakeWordEnabled = enabled) }
    }

    fun selectVoiceProfile(profile: String) {
        _uiState.update { it.copy(selectedVoiceProfile = profile) }
    }

    fun updateNeonGlowIntensity(value: Float) {
        _uiState.update { it.copy(neonGlowIntensity = value) }
    }

    fun setAmbientAnimationsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(ambientAnimationsEnabled = enabled) }
    }

    fun setContextMemoryEnabled(enabled: Boolean) {
        _uiState.update { it.copy(contextMemoryEnabled = enabled) }
    }

    fun setBilingualAutoDetect(enabled: Boolean) {
        _uiState.update { it.copy(bilingualAutoDetect = enabled) }
    }

    fun selectPreferredLanguage(language: String) {
        _uiState.update { it.copy(preferredLanguage = language) }
    }

    fun setPrivateSessionLock(enabled: Boolean) {
        _uiState.update { it.copy(privateSessionLock = enabled) }
    }
}
