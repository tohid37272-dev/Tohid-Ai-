package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CredentialAndPrefsStore
import com.example.data.local.DataStoreCredentialStore
import com.example.data.local.TohidDatabase
import com.example.data.remote.GeminiException
import com.example.data.remote.GeminiStreamEvent
import com.example.data.remote.GeminiTurn
import com.example.data.remote.NetworkChecker
import com.example.data.remote.OkHttpGeminiClient
import com.example.data.remote.TohidPersonality
import com.example.data.repository.ChatStreamProgress
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TohidChatRepository
import com.example.ui.model.ConnectionStatus
import com.example.ui.model.TohidUiViewModel
import com.example.voice.SpeechRecognizerState
import com.example.voice.TtsEngineState
import com.example.voice.VoiceRecognizer
import com.example.voice.VoiceSynthesizer
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase2AiBrainTest {

    private lateinit var context: Context
    private lateinit var database: TohidDatabase
    private lateinit var httpServer: HttpServer
    private lateinit var baseUrl: String

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, TohidDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        httpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        httpServer.start()
        baseUrl = "http://127.0.0.1:${httpServer.address.port}/v1beta"
    }

    @After
    fun tearDown() {
        httpServer.stop(0)
        database.close()
    }

    private fun alwaysOnlineChecker() = object : NetworkChecker {
        override fun isInternetAvailable(): Boolean = true
    }

    private fun offlineChecker() = object : NetworkChecker {
        override fun isInternetAvailable(): Boolean = false
    }

    private class InMemoryCredentialStore(
        initialKey: String = "",
        initialModel: String = DataStoreCredentialStore.DEFAULT_MODEL_ID
    ) : CredentialAndPrefsStore {
        private val keyState = MutableStateFlow(initialKey)
        private val modelState = MutableStateFlow(initialModel)
        private val activeConvState = MutableStateFlow<String?>(null)
        private val langState = MutableStateFlow("English & বাংলা")
        private val bilingualState = MutableStateFlow(true)
        private val contextMemState = MutableStateFlow(true)
        private val voiceSpeedState = MutableStateFlow(1.0f)
        private val voicePitchState = MutableStateFlow(0.95f)
        private val voiceProfileState = MutableStateFlow("Tohid Natural (Male)")
        private val ttsVoiceNameState = MutableStateFlow("")
        private val wakeWordState = MutableStateFlow(true)
        private val voiceRecLangState = MutableStateFlow("auto")
        private val autoSpeakState = MutableStateFlow(true)
        private val continuousConvState = MutableStateFlow(true)
        private val voiceProviderState = MutableStateFlow("elevenlabs")
        private val elevenLabsKeyState = MutableStateFlow("")
        private val elevenLabsVoiceIdState = MutableStateFlow("JBFqnCBsd6RMkjVDRZzb")
        private val elevenLabsModelIdState = MutableStateFlow("eleven_multilingual_v2")
        private val elevenLabsStabilityState = MutableStateFlow(0.50f)
        private val elevenLabsSimilarityState = MutableStateFlow(0.75f)
        private val externalTtsEnabledState = MutableStateFlow(false)
        private val externalTtsEndpointState = MutableStateFlow("")
        private val externalTtsApiKeyState = MutableStateFlow("")
        private val externalTtsVoiceIdState = MutableStateFlow("onyx")

        override val apiKeyFlow: Flow<String> = keyState
        override val selectedModelFlow: Flow<String> = modelState
        override val activeConversationIdFlow: Flow<String?> = activeConvState
        override val preferredLanguageFlow: Flow<String> = langState
        override val bilingualAutoDetectFlow: Flow<Boolean> = bilingualState
        override val contextMemoryFlow: Flow<Boolean> = contextMemState
        override val voiceSpeedFlow: Flow<Float> = voiceSpeedState
        override val voicePitchFlow: Flow<Float> = voicePitchState
        override val selectedVoiceProfileFlow: Flow<String> = voiceProfileState
        override val selectedTtsVoiceNameFlow: Flow<String> = ttsVoiceNameState
        override val wakeWordEnabledFlow: Flow<Boolean> = wakeWordState
        override val voiceRecognitionLanguageFlow: Flow<String> = voiceRecLangState
        override val autoSpeakResponsesFlow: Flow<Boolean> = autoSpeakState
        override val continuousConversationFlow: Flow<Boolean> = continuousConvState
        override val voiceEngineProviderFlow: Flow<String> = voiceProviderState
        override val elevenLabsApiKeyFlow: Flow<String> = elevenLabsKeyState
        override val elevenLabsVoiceIdFlow: Flow<String> = elevenLabsVoiceIdState
        override val elevenLabsModelIdFlow: Flow<String> = elevenLabsModelIdState
        override val elevenLabsStabilityFlow: Flow<Float> = elevenLabsStabilityState
        override val elevenLabsSimilarityBoostFlow: Flow<Float> = elevenLabsSimilarityState
        override val externalTtsEnabledFlow: Flow<Boolean> = externalTtsEnabledState
        override val externalTtsEndpointFlow: Flow<String> = externalTtsEndpointState
        override val externalTtsApiKeyFlow: Flow<String> = externalTtsApiKeyState
        override val externalTtsVoiceIdFlow: Flow<String> = externalTtsVoiceIdState

        override suspend fun saveApiKey(rawKey: String) {
            keyState.value = rawKey.trim()
        }

        override suspend fun getApiKey(): String = keyState.value

        override suspend fun clearApiKey() {
            keyState.value = ""
        }

        override suspend fun saveSelectedModel(modelId: String) {
            modelState.value = modelId
        }

        override suspend fun saveActiveConversationId(conversationId: String?) {
            activeConvState.value = conversationId
        }

        override suspend fun savePreferredLanguage(language: String) {
            langState.value = language
        }

        override suspend fun saveBilingualAutoDetect(enabled: Boolean) {
            bilingualState.value = enabled
        }

        override suspend fun saveContextMemory(enabled: Boolean) {
            contextMemState.value = enabled
        }

        override suspend fun saveVoiceSpeed(speed: Float) {
            voiceSpeedState.value = speed
        }

        override suspend fun saveVoicePitch(pitch: Float) {
            voicePitchState.value = pitch
        }

        override suspend fun saveSelectedVoiceProfile(profile: String) {
            voiceProfileState.value = profile
        }

        override suspend fun saveSelectedTtsVoiceName(voiceName: String) {
            ttsVoiceNameState.value = voiceName
        }

        override suspend fun saveWakeWordEnabled(enabled: Boolean) {
            wakeWordState.value = enabled
        }

        override suspend fun saveVoiceRecognitionLanguage(languageTag: String) {
            voiceRecLangState.value = languageTag
        }

        override suspend fun saveAutoSpeakResponses(enabled: Boolean) {
            autoSpeakState.value = enabled
        }

        override suspend fun saveContinuousConversation(enabled: Boolean) {
            continuousConvState.value = enabled
        }

        override suspend fun saveVoiceEngineProvider(providerId: String) {
            voiceProviderState.value = providerId
        }

        override suspend fun saveElevenLabsApiKey(rawKey: String) {
            elevenLabsKeyState.value = rawKey.trim()
        }

        override suspend fun getElevenLabsApiKey(): String = elevenLabsKeyState.value

        override suspend fun clearElevenLabsApiKey() {
            elevenLabsKeyState.value = ""
        }

        override suspend fun saveElevenLabsVoiceId(voiceId: String) {
            elevenLabsVoiceIdState.value = voiceId
        }

        override suspend fun saveElevenLabsModelId(modelId: String) {
            elevenLabsModelIdState.value = modelId
        }

        override suspend fun saveElevenLabsStability(stability: Float) {
            elevenLabsStabilityState.value = stability
        }

        override suspend fun saveElevenLabsSimilarityBoost(similarityBoost: Float) {
            elevenLabsSimilarityState.value = similarityBoost
        }

        override suspend fun saveExternalTtsConfig(
            enabled: Boolean,
            endpointUrl: String,
            apiKey: String,
            voiceId: String
        ) {
            externalTtsEnabledState.value = enabled
            externalTtsEndpointState.value = endpointUrl.trim()
            externalTtsApiKeyState.value = apiKey.trim()
            externalTtsVoiceIdState.value = voiceId.trim().ifBlank { "onyx" }
        }
    }

    @Test
    fun test1_apiKeySaveUpdateAndClearPersistence() = runBlocking {
        val store = DataStoreCredentialStore(context)
        store.saveApiKey("AIzaSyTestKey12345678")
        assertEquals("AIzaSyTestKey12345678", store.getApiKey())

        store.saveApiKey("AIzaSyUpdatedKey9999")
        assertEquals("AIzaSyUpdatedKey9999", store.apiKeyFlow.first())

        store.saveSelectedModel("gemini-2.5-pro")
        assertEquals("gemini-2.5-pro", store.selectedModelFlow.first())

        store.clearApiKey()
        assertEquals("", store.getApiKey())
    }

    @Test
    fun test2_apiConnectionSuccessAndInvalidKey() = runBlocking {
        val capturedHeader = AtomicReference<String?>()
        httpServer.createContext("/v1beta/models/gemini-2.5-flash") { exchange ->
            val keyHeader = exchange.requestHeaders.getFirst("x-goog-api-key")
            capturedHeader.set(keyHeader)
            val (code, body) = if (keyHeader == "valid-test-key") {
                200 to """{"name":"models/gemini-2.5-flash"}"""
            } else {
                401 to """{"error":{"code":401,"message":"API key not valid","status":"UNAUTHENTICATED"}}"""
            }
            val bytes = body.toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(code, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        val client = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl)

        val okResult = client.testConnection("valid-test-key", "gemini-2.5-flash")
        assertTrue(okResult.isSuccess)
        assertEquals("valid-test-key", capturedHeader.get())
        assertTrue(okResult.getOrNull().orEmpty().contains("সংযুক্ত সফল হয়েছে"))

        val badResult = client.testConnection("wrong-key", "gemini-2.5-flash")
        assertTrue(badResult.isFailure)
        assertTrue(badResult.exceptionOrNull() is GeminiException.InvalidApiKey)
    }

    @Test
    fun test3_4_5_bengaliEnglishStreamingAndPersonality() = runBlocking {
        val capturedRequestBody = AtomicReference<String>("")
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            capturedRequestBody.set(exchange.requestBody.bufferedReader().readText())
            val ssePayload = buildString {
                append("data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"হ্যালো! আমি **TOHID AI**। \"}]}}]}\n\n")
                append("data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"আমি আপনাকে বাংলা ও ইংরেজিতে সাহায্য করতে পারি।\"}]}}]}\n\n")
            }.toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/event-stream")
            exchange.sendResponseHeaders(200, ssePayload.size.toLong())
            exchange.responseBody.use { it.write(ssePayload) }
        }

        val store = InMemoryCredentialStore(initialKey = "valid-test-key")
        val client = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl)
        val repo = TohidChatRepository(database.conversationDao(), store, client)
        val conv = repo.ensureActiveConversation()

        // Bengali message
        val bnEvents = repo.sendUserMessageAndStreamReply(conv.id, "বাংলায় এআই কী বুঝিয়ে বলো").toList()
        val completedBn = bnEvents.filterIsInstance<ChatStreamProgress.Completed>().firstOrNull()
        assertNotNull(completedBn)
        assertTrue(completedBn!!.fullText.contains("TOHID AI"))
        assertTrue(capturedRequestBody.get().contains("TOHID AI"))
        assertTrue(capturedRequestBody.get().contains("বাংলায় এআই কী বুঝিয়ে বলো"))

        // English message in same conversation
        val enEvents = repo.sendUserMessageAndStreamReply(conv.id, "Explain Kotlin coroutines simply").toList()
        assertTrue(enEvents.any { it is ChatStreamProgress.Streaming })
        assertTrue(enEvents.any { it is ChatStreamProgress.Completed })

        val systemInstruction = TohidPersonality.buildSystemInstruction(
            preferredLanguage = "English & বাংলা",
            bilingualAutoDetect = true
        )
        assertTrue(systemInstruction.contains("TOHID AI"))
        assertTrue(systemInstruction.contains("male"))
        assertTrue(systemInstruction.contains("Bengali"))
    }

    @Test
    fun test6_multiTurnConversationContextPreserved() = runBlocking {
        val requestBodies = mutableListOf<String>()
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            requestBodies.add(exchange.requestBody.bufferedReader().readText())
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"অবশ্যই, আমি মনে রেখেছি।\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val store = InMemoryCredentialStore(initialKey = "valid-test-key")
        val client = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl)
        val repo = TohidChatRepository(database.conversationDao(), store, client)
        val conv = repo.ensureActiveConversation()

        repo.sendUserMessageAndStreamReply(conv.id, "আমার নাম রাহিম").toList()
        repo.sendUserMessageAndStreamReply(conv.id, "আমার নাম কী বলো তো?").toList()

        assertEquals(2, requestBodies.size)
        val secondBody = requestBodies[1]
        assertTrue(secondBody.contains("আমার নাম রাহিম"))
        assertTrue(secondBody.contains("অবশ্যই, আমি মনে রেখেছি।"))
        assertTrue(secondBody.contains("আমার নাম কী বলো তো?"))
    }

    @Test
    fun test7_conversationListOpenClearDeleteAndOrderPersistence() = runBlocking {
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"উত্তর প্রস্তুত।\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val store = InMemoryCredentialStore(initialKey = "valid-test-key")
        val client = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl)
        val repo = TohidChatRepository(database.conversationDao(), store, client)

        val conv1 = repo.ensureActiveConversation()
        repo.sendUserMessageAndStreamReply(conv1.id, "প্রথম চ্যাট প্রশ্ন").toList()

        val conv2 = repo.createNewConversation()
        repo.sendUserMessageAndStreamReply(conv2.id, "Second conversation question").toList()

        val list = repo.observeConversations().first()
        assertEquals(2, list.size)

        // Verify order preserved for conv1
        val conv1Messages = repo.getMessagesSnapshot(conv1.id)
        assertEquals(3, conv1Messages.size) // Welcome + User + AI
        assertEquals(0, conv1Messages[0].orderIndex)
        assertEquals(1, conv1Messages[1].orderIndex)
        assertEquals(2, conv1Messages[2].orderIndex)
        assertTrue(conv1Messages[1].isFromUser)
        assertFalse(conv1Messages[2].isFromUser)

        // Open conv1 again
        val reopened = repo.selectConversation(conv1.id)
        assertEquals(conv1.id, reopened?.id)

        // Clear conv1
        repo.clearConversation(conv1.id)
        val afterClear = repo.getMessagesSnapshot(conv1.id)
        assertEquals(1, afterClear.size) // Reset to fresh welcome

        // Delete conv1 -> active falls back to conv2
        val remaining = repo.deleteConversation(conv1.id)
        assertEquals(conv2.id, remaining.id)
    }

    @Test
    fun test8_allErrorCasesMappedToBengali() = runBlocking {
        val store = InMemoryCredentialStore(initialKey = "")

        // 1. Missing API key
        val onlineClient = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl)
        val missingKeyErr = runCatching {
            onlineClient.streamChatResponse("", "gemini-2.5-flash", listOf(GeminiTurn("user", "Hi")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(missingKeyErr is GeminiException.MissingApiKey)
        assertTrue((missingKeyErr as GeminiException).userMessageBn.contains("API Key"))

        // 2. Empty message
        val emptyMsgErr = runCatching {
            onlineClient.streamChatResponse("key", "gemini-2.5-flash", listOf(GeminiTurn("user", "   ")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(emptyMsgErr is GeminiException.EmptyMessage)

        // 3. No internet
        val offlineClient = OkHttpGeminiClient(offlineChecker(), baseUrl)
        val offlineErr = runCatching {
            offlineClient.streamChatResponse("key", "gemini-2.5-flash", listOf(GeminiTurn("user", "Hello")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(offlineErr is GeminiException.NoInternet)
        assertTrue((offlineErr as GeminiException).userMessageBn.contains("ইন্টারনেট"))

        // 4. Quota 429, 5. Unsupported model 404, 6. Malformed JSON, 7. Server 500 retry, 8. Timeout
        val serverAttempts = AtomicInteger(0)
        httpServer.createContext("/v1beta/models/quota-model:streamGenerateContent") { exchange ->
            val body = """{"error":{"code":429,"message":"Quota exceeded","status":"RESOURCE_EXHAUSTED"}}""".toByteArray()
            exchange.sendResponseHeaders(429, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        httpServer.createContext("/v1beta/models/unknown-model:streamGenerateContent") { exchange ->
            val body = """{"error":{"code":404,"message":"Model not found","status":"NOT_FOUND"}}""".toByteArray()
            exchange.sendResponseHeaders(404, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        httpServer.createContext("/v1beta/models/malformed-model:streamGenerateContent") { exchange ->
            val body = "data: {not_valid_json\n\n".toByteArray()
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        httpServer.createContext("/v1beta/models/retry-model:streamGenerateContent") { exchange ->
            val attempt = serverAttempts.incrementAndGet()
            if (attempt == 1) {
                val body = """{"error":{"code":503,"message":"Unavailable"}}""".toByteArray()
                exchange.sendResponseHeaders(503, body.size.toLong())
                exchange.responseBody.use { it.write(body) }
            } else {
                val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"পুনরায় চেষ্টায় সফল!\"}]}}]}\n\n".toByteArray()
                exchange.sendResponseHeaders(200, sse.size.toLong())
                exchange.responseBody.use { it.write(sse) }
            }
        }
        httpServer.createContext("/v1beta/models/slow-model:streamGenerateContent") { exchange ->
            Thread.sleep(500)
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"late\"}]}}]}\n\n".toByteArray()
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val quotaErr = runCatching {
            onlineClient.streamChatResponse("k", "quota-model", listOf(GeminiTurn("user", "hi")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(quotaErr is GeminiException.QuotaExceeded)

        val modelErr = runCatching {
            onlineClient.streamChatResponse("k", "unknown-model", listOf(GeminiTurn("user", "hi")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(modelErr is GeminiException.UnsupportedModel)

        val malformedErr = runCatching {
            onlineClient.streamChatResponse("k", "malformed-model", listOf(GeminiTurn("user", "hi")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(malformedErr is GeminiException.MalformedResponse)

        // Retry succeeds on 2nd attempt after 503
        val retryEvents = onlineClient.streamChatResponse(
            "k", "retry-model", listOf(GeminiTurn("user", "hi")), "sys"
        ).toList()
        assertEquals(2, serverAttempts.get())
        assertTrue(retryEvents.any { it is GeminiStreamEvent.Completed && it.fullText == "পুনরায় চেষ্টায় সফল!" })

        // Timeout mapped cleanly
        val fastTimeoutHttp = OkHttpClient.Builder()
            .connectTimeout(200, TimeUnit.MILLISECONDS)
            .readTimeout(150, TimeUnit.MILLISECONDS)
            .build()
        val timeoutClient = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl, fastTimeoutHttp)
        val timeoutErr = runCatching {
            timeoutClient.streamChatResponse("k", "slow-model", listOf(GeminiTurn("user", "hi")), "sys").toList()
        }.exceptionOrNull()
        assertTrue(timeoutErr is GeminiException.Timeout)
        assertNotNull(store.getApiKey())
    }

    @Test
    fun test9_appRestartRestoresConversationAndSettings() = runBlocking {
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"রিস্টার্টের পরও মনে থাকবে!\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val sharedStore = InMemoryCredentialStore(initialKey = "persisted-key-123456")
        val client = OkHttpGeminiClient(alwaysOnlineChecker(), baseUrl)

        // Session 1
        val repo1 = TohidChatRepository(database.conversationDao(), sharedStore, client)
        val conv = repo1.ensureActiveConversation()
        repo1.sendUserMessageAndStreamReply(conv.id, "অ্যাপ রিস্টার্ট টেস্ট").toList()

        // Session 2 (simulating app restart with fresh repository + ViewModel against same DB & Store)
        val repo2 = TohidChatRepository(database.conversationDao(), sharedStore, client)
        val settings2 = SettingsRepository(sharedStore, client)
        val restoredConv = repo2.ensureActiveConversation()

        assertEquals(conv.id, restoredConv.id)
        assertTrue(restoredConv.title.contains("অ্যাপ রিস্টার্ট টেস্ট"))

        val restoredMessages = repo2.getMessagesSnapshot(restoredConv.id)
        assertEquals(3, restoredMessages.size)
        assertEquals("অ্যাপ রিস্টার্ট টেস্ট", restoredMessages[1].text)
        assertEquals("রিস্টার্টের পরও মনে থাকবে!", restoredMessages[2].text)

        val noopRecognizer = object : VoiceRecognizer {
            override val state = MutableStateFlow(SpeechRecognizerState())
            override fun startListening(languageMode: String, onFinalResult: (String) -> Unit, onError: (String) -> Unit) = Unit
            override fun stopListening() = Unit
            override fun cancel() = Unit
            override fun release() = Unit
        }
        val noopSynthesizer = object : VoiceSynthesizer {
            override val state = MutableStateFlow(TtsEngineState())
            override fun speak(text: String, preferredLanguage: String, speechRate: Float, pitch: Float, onCompleted: () -> Unit) = Unit
            override fun pause() = Unit
            override fun resume() = Unit
            override fun stop() = Unit
            override fun selectMaleVoice(voiceName: String) = Unit
            override fun refreshVoices(savedVoiceName: String, preferredLanguage: String) = Unit
            override fun release() = Unit
        }

        val vm = TohidUiViewModel(repo2, settings2, noopRecognizer, noopSynthesizer)
        // Pump Robolectric main looper and allow Room/DataStore IO flows to emit
        Thread.sleep(100)
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        val state = vm.uiState.value
        assertTrue(state.hasSavedApiKey)
        assertTrue(state.connectionStatus is ConnectionStatus.Saved)
    }
}
