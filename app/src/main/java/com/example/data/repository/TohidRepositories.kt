package com.example.data.repository

import android.content.Context
import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.CredentialAndPrefsStore
import com.example.data.local.DataStoreCredentialStore
import com.example.data.local.MessageEntity
import com.example.data.local.TohidDatabase
import com.example.data.remote.AndroidNetworkChecker
import com.example.data.remote.GeminiClient
import com.example.data.remote.GeminiException
import com.example.data.remote.GeminiStreamEvent
import com.example.data.remote.GeminiTurn
import com.example.data.remote.NetworkChecker
import com.example.data.remote.OkHttpGeminiClient
import com.example.data.remote.TohidPersonality
import com.example.data.remote.supportedGeminiModels
import com.example.termux.AndroidTermuxCommander
import com.example.termux.TermuxAgentEngine
import com.example.termux.TermuxCommander
import com.example.voice.AndroidVoiceRecognizer
import com.example.voice.AndroidVoiceSynthesizer
import com.example.voice.ElevenLabsApi
import com.example.voice.ElevenLabsConnectionInfo
import com.example.voice.OkHttpElevenLabsApi
import com.example.voice.VoiceRecognizer
import com.example.voice.VoiceSynthesizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface ChatStreamProgress {
    data class Started(val conversationId: String, val assistantMessageId: String) : ChatStreamProgress
    data class Streaming(val assistantMessageId: String, val partialText: String) : ChatStreamProgress
    data class Completed(val assistantMessageId: String, val fullText: String) : ChatStreamProgress
    data class Failed(val assistantMessageId: String, val error: GeminiException) : ChatStreamProgress
}

class SettingsRepository(
    private val store: CredentialAndPrefsStore,
    private val geminiClient: GeminiClient,
    private val elevenLabsApi: ElevenLabsApi? = null
) {
    val apiKeyFlow: Flow<String> = store.apiKeyFlow
    val selectedModelFlow: Flow<String> = store.selectedModelFlow
    val activeConversationIdFlow: Flow<String?> = store.activeConversationIdFlow
    val preferredLanguageFlow: Flow<String> = store.preferredLanguageFlow
    val bilingualAutoDetectFlow: Flow<Boolean> = store.bilingualAutoDetectFlow
    val contextMemoryFlow: Flow<Boolean> = store.contextMemoryFlow
    val voiceSpeedFlow: Flow<Float> = store.voiceSpeedFlow
    val voicePitchFlow: Flow<Float> = store.voicePitchFlow
    val selectedVoiceProfileFlow: Flow<String> = store.selectedVoiceProfileFlow
    val selectedTtsVoiceNameFlow: Flow<String> = store.selectedTtsVoiceNameFlow
    val wakeWordEnabledFlow: Flow<Boolean> = store.wakeWordEnabledFlow
    val voiceRecognitionLanguageFlow: Flow<String> = store.voiceRecognitionLanguageFlow
    val autoSpeakResponsesFlow: Flow<Boolean> = store.autoSpeakResponsesFlow
    val continuousConversationFlow: Flow<Boolean> = store.continuousConversationFlow
    val voiceEngineProviderFlow: Flow<String> = store.voiceEngineProviderFlow
    val elevenLabsApiKeyFlow: Flow<String> = store.elevenLabsApiKeyFlow
    val elevenLabsVoiceIdFlow: Flow<String> = store.elevenLabsVoiceIdFlow
    val elevenLabsModelIdFlow: Flow<String> = store.elevenLabsModelIdFlow
    val elevenLabsStabilityFlow: Flow<Float> = store.elevenLabsStabilityFlow
    val elevenLabsSimilarityBoostFlow: Flow<Float> = store.elevenLabsSimilarityBoostFlow
    val externalTtsEnabledFlow: Flow<Boolean> = store.externalTtsEnabledFlow
    val externalTtsEndpointFlow: Flow<String> = store.externalTtsEndpointFlow
    val externalTtsApiKeyFlow: Flow<String> = store.externalTtsApiKeyFlow
    val externalTtsVoiceIdFlow: Flow<String> = store.externalTtsVoiceIdFlow

    suspend fun saveApiKey(rawKey: String) = store.saveApiKey(rawKey)
    suspend fun getApiKey(): String = store.getApiKey()
    suspend fun clearApiKey() = store.clearApiKey()
    suspend fun saveSelectedModel(modelId: String) = store.saveSelectedModel(modelId)
    suspend fun saveActiveConversationId(conversationId: String?) = store.saveActiveConversationId(conversationId)
    suspend fun savePreferredLanguage(language: String) = store.savePreferredLanguage(language)
    suspend fun saveBilingualAutoDetect(enabled: Boolean) = store.saveBilingualAutoDetect(enabled)
    suspend fun saveContextMemory(enabled: Boolean) = store.saveContextMemory(enabled)
    suspend fun saveVoiceSpeed(speed: Float) = store.saveVoiceSpeed(speed)
    suspend fun saveVoicePitch(pitch: Float) = store.saveVoicePitch(pitch)
    suspend fun saveSelectedVoiceProfile(profile: String) = store.saveSelectedVoiceProfile(profile)
    suspend fun saveSelectedTtsVoiceName(voiceName: String) = store.saveSelectedTtsVoiceName(voiceName)
    suspend fun saveWakeWordEnabled(enabled: Boolean) = store.saveWakeWordEnabled(enabled)
    suspend fun saveVoiceRecognitionLanguage(languageTag: String) = store.saveVoiceRecognitionLanguage(languageTag)
    suspend fun saveAutoSpeakResponses(enabled: Boolean) = store.saveAutoSpeakResponses(enabled)
    suspend fun saveContinuousConversation(enabled: Boolean) = store.saveContinuousConversation(enabled)
    suspend fun saveVoiceEngineProvider(providerId: String) = store.saveVoiceEngineProvider(providerId)
    suspend fun saveElevenLabsApiKey(rawKey: String) = store.saveElevenLabsApiKey(rawKey)
    suspend fun getElevenLabsApiKey(): String = store.getElevenLabsApiKey()
    suspend fun clearElevenLabsApiKey() = store.clearElevenLabsApiKey()
    suspend fun saveElevenLabsVoiceId(voiceId: String) = store.saveElevenLabsVoiceId(voiceId)
    suspend fun saveElevenLabsModelId(modelId: String) = store.saveElevenLabsModelId(modelId)
    suspend fun saveElevenLabsStability(stability: Float) = store.saveElevenLabsStability(stability)
    suspend fun saveElevenLabsSimilarityBoost(similarityBoost: Float) =
        store.saveElevenLabsSimilarityBoost(similarityBoost)
    suspend fun saveExternalTtsConfig(
        enabled: Boolean,
        endpointUrl: String,
        apiKey: String,
        voiceId: String
    ) = store.saveExternalTtsConfig(enabled, endpointUrl, apiKey, voiceId)

    suspend fun testConnection(apiKey: String, modelId: String): Result<String> {
        return geminiClient.testConnection(apiKey, modelId)
    }

    suspend fun testElevenLabsConnection(apiKey: String): Result<ElevenLabsConnectionInfo> {
        val api = elevenLabsApi
            ?: return Result.failure(IllegalStateException("ElevenLabs client unavailable"))
        return api.testConnection(apiKey)
    }

    suspend fun generateSingleReply(
        apiKey: String,
        modelId: String,
        systemInstruction: String,
        userPrompt: String
    ): Result<String> {
        return try {
            val sb = StringBuilder()
            var completed = ""
            geminiClient.streamChatResponse(
                apiKey = apiKey,
                modelId = modelId,
                history = listOf(GeminiTurn(role = "user", text = userPrompt)),
                systemInstruction = systemInstruction
            ).collect { event ->
                when (event) {
                    is GeminiStreamEvent.Delta -> sb.append(event.text)
                    is GeminiStreamEvent.Completed -> completed = event.fullText
                }
            }
            val finalText = completed.ifBlank { sb.toString() }.trim()
            if (finalText.isEmpty()) {
                Result.failure(GeminiException.MalformedResponse())
            } else {
                Result.success(finalText)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure((t as? GeminiException) ?: GeminiException.MalformedResponse(t))
        }
    }
}

class TohidChatRepository(
    private val dao: ConversationDao,
    private val store: CredentialAndPrefsStore,
    private val geminiClient: GeminiClient
) {
    fun observeConversations(): Flow<List<ConversationEntity>> = dao.observeConversations()

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun ensureActiveConversation(): ConversationEntity {
        val savedId = store.activeConversationIdFlow.first()
        if (!savedId.isNullOrBlank()) {
            val existing = dao.getConversationById(savedId)
            if (existing != null) return existing
        }
        val mostRecent = dao.getMostRecentConversation()
        if (mostRecent != null) {
            store.saveActiveConversationId(mostRecent.id)
            return mostRecent
        }
        return createNewConversation()
    }

    suspend fun createNewConversation(): ConversationEntity {
        val now = System.currentTimeMillis()
        val modelId = store.selectedModelFlow.first()
        val conversation = ConversationEntity(
            id = UUID.randomUUID().toString(),
            title = DEFAULT_CONVERSATION_TITLE,
            modelId = modelId,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertConversation(conversation)
        dao.insertMessage(createWelcomeMessage(conversation.id, now))
        store.saveActiveConversationId(conversation.id)
        return conversation
    }

    suspend fun selectConversation(conversationId: String): ConversationEntity? {
        val conversation = dao.getConversationById(conversationId) ?: return null
        store.saveActiveConversationId(conversation.id)
        return conversation
    }

    suspend fun clearConversation(conversationId: String) {
        val now = System.currentTimeMillis()
        dao.deleteMessagesForConversation(conversationId)
        dao.insertMessage(createWelcomeMessage(conversationId, now))
        dao.updateConversationTitleAndTime(
            conversationId = conversationId,
            title = DEFAULT_CONVERSATION_TITLE,
            updatedAt = now
        )
    }

    suspend fun deleteConversation(conversationId: String): ConversationEntity {
        dao.deleteConversationById(conversationId)
        val remaining = dao.getMostRecentConversation()
        return if (remaining != null) {
            store.saveActiveConversationId(remaining.id)
            remaining
        } else {
            createNewConversation()
        }
    }

    suspend fun getMessagesSnapshot(conversationId: String): List<MessageEntity> =
        dao.getMessagesSnapshot(conversationId)

    fun sendUserMessageAndStreamReply(
        conversationId: String,
        rawPrompt: String
    ): Flow<ChatStreamProgress> = flow {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) {
            throw GeminiException.EmptyMessage()
        }

        val now = System.currentTimeMillis()
        val modelId = store.selectedModelFlow.first()
        val modelLabel = modelDisplayName(modelId)

        var conversation = dao.getConversationById(conversationId)
        if (conversation == null) {
            conversation = ConversationEntity(
                id = conversationId,
                title = buildTitleFromPrompt(prompt),
                modelId = modelId,
                createdAt = now,
                updatedAt = now
            )
            dao.upsertConversation(conversation)
        } else {
            if (conversation.title == DEFAULT_CONVERSATION_TITLE) {
                dao.updateConversationTitleAndTime(
                    conversationId = conversationId,
                    title = buildTitleFromPrompt(prompt),
                    updatedAt = now
                )
            } else {
                dao.updateConversationModelAndTime(
                    conversationId = conversationId,
                    modelId = modelId,
                    updatedAt = now
                )
            }
        }

        val maxOrder = dao.getMaxOrderIndex(conversationId) ?: -1
        val userMessage = MessageEntity(
            id = "u_${UUID.randomUUID()}",
            conversationId = conversationId,
            isFromUser = true,
            text = prompt,
            timestampLabel = formatTimeLabel(now),
            createdAt = now,
            orderIndex = maxOrder + 1
        )
        dao.insertMessage(userMessage)

        val assistantId = "a_${UUID.randomUUID()}"
        val assistantPlaceholder = MessageEntity(
            id = assistantId,
            conversationId = conversationId,
            isFromUser = false,
            text = "",
            timestampLabel = formatTimeLabel(now + 1),
            createdAt = now + 1,
            orderIndex = maxOrder + 2,
            badge = "TOHID • $modelLabel",
            isError = false,
            failedPrompt = null
        )
        dao.insertMessage(assistantPlaceholder)
        emit(ChatStreamProgress.Started(conversationId, assistantId))

        streamIntoAssistantMessage(
            conversationId = conversationId,
            assistantMessageId = assistantId,
            userPrompt = prompt,
            upToOrderExclusive = assistantPlaceholder.orderIndex,
            modelId = modelId,
            modelLabel = modelLabel
        ).collect { progress ->
            emit(progress)
        }
    }

    fun retryFailedMessage(
        conversationId: String,
        failedAssistantMessageId: String
    ): Flow<ChatStreamProgress> = flow {
        val snapshot = dao.getMessagesSnapshot(conversationId)
        val target = snapshot.firstOrNull { it.id == failedAssistantMessageId }
            ?: return@flow
        val prompt = target.failedPrompt?.trim().orEmpty()
        if (prompt.isEmpty()) return@flow

        val modelId = store.selectedModelFlow.first()
        val modelLabel = modelDisplayName(modelId)

        dao.updateMessageState(
            messageId = target.id,
            text = "",
            badge = "TOHID • $modelLabel",
            isError = false,
            failedPrompt = null
        )
        emit(ChatStreamProgress.Started(conversationId, target.id))

        streamIntoAssistantMessage(
            conversationId = conversationId,
            assistantMessageId = target.id,
            userPrompt = prompt,
            upToOrderExclusive = target.orderIndex,
            modelId = modelId,
            modelLabel = modelLabel
        ).collect { progress ->
            emit(progress)
        }
    }

    private fun streamIntoAssistantMessage(
        conversationId: String,
        assistantMessageId: String,
        userPrompt: String,
        upToOrderExclusive: Int,
        modelId: String,
        modelLabel: String
    ): Flow<ChatStreamProgress> = flow {
        val apiKey = store.getApiKey()
        val preferredLanguage = store.preferredLanguageFlow.first()
        val bilingualAutoDetect = store.bilingualAutoDetectFlow.first()
        val contextMemoryEnabled = store.contextMemoryFlow.first()

        val allMessages = dao.getMessagesSnapshot(conversationId)
            .filter { it.orderIndex < upToOrderExclusive }

        val history = buildGeminiHistory(
            messages = allMessages,
            fallbackUserPrompt = userPrompt,
            contextMemoryEnabled = contextMemoryEnabled
        )

        val systemInstruction = TohidPersonality.buildSystemInstruction(
            preferredLanguage = preferredLanguage,
            bilingualAutoDetect = bilingualAutoDetect
        )

        val accumulated = StringBuilder()
        var lastPersistMs = 0L

        try {
            geminiClient.streamChatResponse(
                apiKey = apiKey,
                modelId = modelId,
                history = history,
                systemInstruction = systemInstruction
            ).collect { event ->
                when (event) {
                    is GeminiStreamEvent.Delta -> {
                        accumulated.append(event.text)
                        val partial = accumulated.toString()
                        emit(ChatStreamProgress.Streaming(assistantMessageId, partial))
                        val now = System.currentTimeMillis()
                        if (now - lastPersistMs >= 200L) {
                            lastPersistMs = now
                            dao.updateMessageState(
                                messageId = assistantMessageId,
                                text = partial,
                                badge = "TOHID • $modelLabel",
                                isError = false,
                                failedPrompt = null
                            )
                        }
                    }

                    is GeminiStreamEvent.Completed -> {
                        val finalText = event.fullText.ifBlank { accumulated.toString() }.trim()
                        dao.updateMessageState(
                            messageId = assistantMessageId,
                            text = finalText,
                            badge = "TOHID • $modelLabel",
                            isError = false,
                            failedPrompt = null
                        )
                        dao.updateConversationTime(conversationId, System.currentTimeMillis())
                        emit(ChatStreamProgress.Completed(assistantMessageId, finalText))
                    }
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val geminiError = (t as? GeminiException) ?: GeminiException.MalformedResponse(t)
            dao.updateMessageState(
                messageId = assistantMessageId,
                text = geminiError.userMessageBn,
                badge = "ত্রুটি",
                isError = true,
                failedPrompt = userPrompt
            )
            emit(ChatStreamProgress.Failed(assistantMessageId, geminiError))
        }
    }

    internal fun buildGeminiHistory(
        messages: List<MessageEntity>,
        fallbackUserPrompt: String,
        contextMemoryEnabled: Boolean
    ): List<GeminiTurn> {
        if (!contextMemoryEnabled) {
            return listOf(GeminiTurn(role = "user", text = fallbackUserPrompt))
        }

        val validTurns = messages
            .filter { msg ->
                !msg.isError &&
                    msg.text.isNotBlank() &&
                    msg.badge != WELCOME_BADGE
            }
            .map { msg ->
                GeminiTurn(
                    role = if (msg.isFromUser) "user" else "model",
                    text = msg.text.trim()
                )
            }
            .dropWhile { it.role != "user" }

        if (validTurns.isEmpty()) {
            return listOf(GeminiTurn(role = "user", text = fallbackUserPrompt))
        }

        val normalized = mutableListOf<GeminiTurn>()
        for (turn in validTurns) {
            val last = normalized.lastOrNull()
            if (last != null && last.role == turn.role) {
                normalized[normalized.lastIndex] = last.copy(text = "${last.text}\n\n${turn.text}")
            } else {
                normalized.add(turn)
            }
        }

        val bounded = if (normalized.size > 24) {
            normalized.takeLast(24).dropWhile { it.role != "user" }
        } else {
            normalized
        }

        return bounded.ifEmpty { listOf(GeminiTurn(role = "user", text = fallbackUserPrompt)) }
    }

    private fun createWelcomeMessage(conversationId: String, timestampMs: Long): MessageEntity {
        return MessageEntity(
            id = "welcome_${UUID.randomUUID()}",
            conversationId = conversationId,
            isFromUser = false,
            text = "আসসালামু আলাইকুম ও স্বাগতম! আমি TOHID AI — আপনার ব্যক্তিগত বাংলা ও ইংরেজি AI সঙ্গী। যেকোনো প্রশ্ন করুন, কোড লিখুন বা সহজ বাংলায় জেনে নিন।",
            timestampLabel = formatTimeLabel(timestampMs),
            createdAt = timestampMs,
            orderIndex = 0,
            badge = WELCOME_BADGE
        )
    }

    private fun buildTitleFromPrompt(prompt: String): String {
        val singleLine = prompt.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        return if (singleLine.length <= 36) {
            singleLine
        } else {
            singleLine.take(33).trimEnd() + "..."
        }
    }

    private fun modelDisplayName(modelId: String): String {
        return supportedGeminiModels.firstOrNull { it.id == modelId }?.displayName ?: modelId
    }

    private fun formatTimeLabel(timestampMs: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.US).format(Date(timestampMs))
    }

    companion object {
        const val DEFAULT_CONVERSATION_TITLE = "নতুন কথোপকথন"
        const val WELCOME_BADGE = "TOHID • Welcome"
    }
}

class TohidAppContainer(
    context: Context,
    database: TohidDatabase = TohidDatabase.getInstance(context),
    val credentialStore: CredentialAndPrefsStore = DataStoreCredentialStore(context),
    val networkChecker: NetworkChecker = AndroidNetworkChecker(context),
    val geminiClient: GeminiClient = OkHttpGeminiClient(networkChecker),
    val elevenLabsApi: ElevenLabsApi = OkHttpElevenLabsApi(networkChecker),
    val voiceRecognizer: VoiceRecognizer = AndroidVoiceRecognizer(context),
    val voiceSynthesizer: VoiceSynthesizer = AndroidVoiceSynthesizer(
        context = context,
        elevenLabsApi = elevenLabsApi
    ),
    val termuxCommander: TermuxCommander = AndroidTermuxCommander(context),
    val termuxAgentEngine: TermuxAgentEngine = TermuxAgentEngine(geminiClient)
) {
    val settingsRepository = SettingsRepository(credentialStore, geminiClient, elevenLabsApi)
    val chatRepository = TohidChatRepository(database.conversationDao(), credentialStore, geminiClient)

    companion object {
        @Volatile
        private var INSTANCE: TohidAppContainer? = null

        @Volatile
        private var instanceAppContext: Context? = null

        fun getInstance(context: Context): TohidAppContainer {
            val appContext = context.applicationContext ?: context
            val current = INSTANCE
            if (current != null && instanceAppContext === appContext) {
                return current
            }
            return synchronized(this) {
                val existing = INSTANCE
                if (existing != null && instanceAppContext === appContext) {
                    existing
                } else {
                    val created = TohidAppContainer(appContext)
                    INSTANCE = created
                    instanceAppContext = appContext
                    created
                }
            }
        }
    }
}
