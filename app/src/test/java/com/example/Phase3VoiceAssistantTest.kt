package com.example

import android.content.Context
import android.media.AudioManager
import android.os.Looper
import android.speech.SpeechRecognizer
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CredentialAndPrefsStore
import com.example.data.local.DataStoreCredentialStore
import com.example.data.local.TohidDatabase
import com.example.data.remote.NetworkChecker
import com.example.data.remote.OkHttpGeminiClient
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TohidChatRepository
import com.example.ui.TohidAiApp
import com.example.ui.model.AssistantStatus
import com.example.ui.model.MaleVoiceOption
import com.example.ui.model.MicPermissionState
import com.example.ui.model.TohidUiViewModel
import com.example.ui.theme.TohidAiTheme
import com.example.voice.AndroidVoiceRecognizer
import com.example.voice.AndroidVoiceSynthesizer
import com.example.voice.ExternalTtsConfig
import com.example.voice.ExternalVoicePlayer
import com.example.voice.MaleVoiceSelector
import com.example.voice.OkHttpExternalVoicePlayer
import com.example.voice.SpeechRecognizerState
import com.example.voice.SpeechTextFormatter
import com.example.voice.TtsEngineState
import com.example.voice.TtsVoiceDescriptor
import com.example.voice.VoiceRecognizer
import com.example.voice.VoiceSynthesizer
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase3VoiceAssistantTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: TohidDatabase
    private lateinit var httpServer: HttpServer
    private lateinit var baseUrl: String
    private lateinit var testViewModelStore: ViewModelStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        testViewModelStore = ViewModelStore()
        database = Room.inMemoryDatabaseBuilder(context, TohidDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        httpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        httpServer.start()
        baseUrl = "http://127.0.0.1:${httpServer.address.port}/v1beta"
    }

    @After
    fun tearDown() {
        testViewModelStore.clear()
        pumpMainLooper(60)
        httpServer.stop(0)
        database.close()
    }

    private fun pumpMainLooper(delayMs: Long = 80L) {
        Thread.sleep(20L)
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(delayMs))
    }

    private fun waitUntil(timeoutMs: Long = 3000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40L))
            if (condition()) return
            Thread.sleep(25L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40L))
        assertTrue("Condition was not satisfied within ${timeoutMs}ms", condition())
    }

    private fun createViewModel(
        recognizer: FakeVoiceRecognizer = FakeVoiceRecognizer(),
        synthesizer: FakeVoiceSynthesizer = FakeVoiceSynthesizer(),
        apiKey: String = "valid-voice-key",
        online: Boolean = true
    ): TohidUiViewModel {
        val store = TestVoiceCredentialStore(initialKey = apiKey)
        val client = OkHttpGeminiClient(
            networkChecker = object : NetworkChecker {
                override fun isInternetAvailable(): Boolean = online
            },
            baseUrl = baseUrl
        )
        val chatRepo = TohidChatRepository(database.conversationDao(), store, client)
        val settingsRepo = SettingsRepository(store, client)
        val vm = ViewModelProvider(
            testViewModelStore,
            TohidUiViewModel.provideFactory(chatRepo, settingsRepo, recognizer, synthesizer)
        )["vm", TohidUiViewModel::class.java]
        waitUntil { vm.uiState.value.activeConversationId != null }
        return vm
    }

    @Test
    fun test1_bengaliVoiceInputGeneratesGeminiResponseAndSpeaksMaleVoice() {
        val capturedRequest = StringBuilder()
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            capturedRequest.append(exchange.requestBody.bufferedReader().readText())
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"**কোটলিন** হলো আধুনিক এবং নিরাপদ প্রোগ্রামিং ভাষা।\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        vm.onVoiceMicTriggered(
            hasMicPermission = true,
            shouldShowRationale = false,
            onRequestPermission = {}
        )
        assertEquals(AssistantStatus.LISTENING, vm.uiState.value.assistantStatus)

        recognizer.emitPartial("বাংলায় কোটলিন", rms = 0.72f)
        pumpMainLooper(40)
        assertEquals("বাংলায় কোটলিন", vm.uiState.value.voiceTranscript)
        assertEquals(0.72f, vm.uiState.value.voiceRmsLevel, 0.01f)

        recognizer.emitFinal("বাংলায় কোটলিন কী বুঝিয়ে বলো")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }

        assertTrue(capturedRequest.toString().contains("বাংলায় কোটলিন কী বুঝিয়ে বলো"))
        assertEquals("**কোটলিন** হলো আধুনিক এবং নিরাপদ প্রোগ্রামিং ভাষা।", synthesizer.lastSpokenText)
        assertEquals(1.0f, synthesizer.lastSpeechRate, 0.01f)
        assertEquals(0.95f, synthesizer.lastPitch, 0.01f)

        synthesizer.completeSpeaking()
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.IDLE }
    }

    @Test
    fun test2_englishVoiceInputRespectsLanguageAndSpeaksReply() {
        val capturedLanguageMode = mutableListOf<String>()
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"ViewModel keeps UI state safely across rotation.\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val recognizer = FakeVoiceRecognizer(onStarted = { lang -> capturedLanguageMode.add(lang) })
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        vm.setVoiceRecognitionLanguage("en-US")
        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}

        assertEquals("en-US", capturedLanguageMode.last())
        recognizer.emitFinal("Explain Android ViewModel briefly")

        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        assertEquals("ViewModel keeps UI state safely across rotation.", synthesizer.lastSpokenText)
    }

    @Test
    fun test3_markdownFormattingStrippedAndLongResponsesChunked() {
        val markdown = """
            ### TOHID Guide
            **Hello** *User*, check `val x = 1` and [Docs](https://example.com).
            - First point
            - Second point
            ```kotlin
            fun test() = println("secret")
            ```
        """.trimIndent()

        val clean = SpeechTextFormatter.stripMarkdownForSpeech(markdown)
        assertFalse(clean.contains("**"))
        assertFalse(clean.contains("```"))
        assertFalse(clean.contains("#"))
        assertFalse(clean.contains("`"))
        assertTrue(clean.contains("Hello User"))
        assertTrue(clean.contains("Docs"))
        assertTrue(clean.contains("Code snippet is shown on screen"))

        val longBn = buildString {
            repeat(12) { idx ->
                append("এটি বাংলা বাক্য নম্বর ${idx + 1}, যা স্বাভাবিক গতিতে পড়া হচ্ছে। ")
            }
        }
        val chunks = SpeechTextFormatter.splitIntoSpeechChunks(longBn, maxChunkLength = 140)
        assertTrue(chunks.size >= 3)
        assertTrue(chunks.all { it.length <= 140 })
    }

    @Test
    fun test4_maleVoiceSelectorNeverSelectsFemaleAndWarnsWhenBengaliMaleMissing() {
        val mixedVoices = listOf(
            TtsVoiceDescriptor("bn-bd-x-bnf-local", "bn-BD", setOf("female")),
            TtsVoiceDescriptor("bn-bd-x-bnm-local", "bn-BD", setOf("male")),
            TtsVoiceDescriptor("en-us-x-sfg-local", "en-US", setOf("female")),
            TtsVoiceDescriptor("en-us-x-iom-local", "en-US", setOf("male"))
        )

        val bnResult = MaleVoiceSelector.selectVoices(
            allVoices = mixedVoices,
            needsBengali = true,
            preferredLanguageTag = "bn-BD",
            savedVoiceName = ""
        )
        assertEquals("bn-bd-x-bnm-local", bnResult.selectedVoice?.id)
        assertNull(bnResult.bengaliMaleVoiceWarning)
        assertTrue(bnResult.availableMaleVoices.none { it.id.contains("bnf") || it.id.contains("sfg") })

        // Even if a female voice was saved externally, MaleVoiceSelector rejects it
        val rejectedFemaleSave = MaleVoiceSelector.selectVoices(
            allVoices = mixedVoices,
            needsBengali = false,
            preferredLanguageTag = "en-US",
            savedVoiceName = "en-us-x-sfg-local"
        )
        assertEquals("en-us-x-iom-local", rejectedFemaleSave.selectedVoice?.id)

        // When only Bengali female + English male exist, never pick Bengali female and show warning
        val noBnMaleVoices = listOf(
            TtsVoiceDescriptor("bn-bd-x-bnf-local", "bn-BD", setOf("female")),
            TtsVoiceDescriptor("en-us-x-iom-local", "en-US", setOf("male"))
        )
        val warningResult = MaleVoiceSelector.selectVoices(
            allVoices = noBnMaleVoices,
            needsBengali = true,
            preferredLanguageTag = "bn-BD",
            savedVoiceName = ""
        )
        assertEquals("en-us-x-iom-local", warningResult.selectedVoice?.id)
        assertNotNull(warningResult.bengaliMaleVoiceWarning)
        assertTrue(warningResult.bengaliMaleVoiceWarning!!.contains("পুরুষ"))

        // When ALL installed voices are female, never select any voice
        val allFemale = listOf(
            TtsVoiceDescriptor("bn-bd-x-bnf-local", "bn-BD"),
            TtsVoiceDescriptor("en-us-x-samantha-local", "en-US")
        )
        val noMaleResult = MaleVoiceSelector.selectVoices(
            allVoices = allFemale,
            needsBengali = true,
            preferredLanguageTag = "bn-BD",
            savedVoiceName = ""
        )
        assertNull(noMaleResult.selectedVoice)
        assertTrue(noMaleResult.availableMaleVoices.isEmpty())
    }

    @Test
    fun test5_stopSpeakingPauseResumeAndInterruptByMic() {
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"আপনার জন্য বিস্তারিত উত্তর বলছি।\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        vm.handleRecognizedVoiceTranscript("বিস্তারিত বলো")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }

        // Pause & Resume
        vm.pauseOrResumeVoiceSpeech()
        assertTrue(synthesizer.pauseCalled)
        assertTrue(vm.uiState.value.isVoicePaused)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)

        vm.pauseOrResumeVoiceSpeech()
        assertTrue(synthesizer.resumeCalled)
        assertFalse(vm.uiState.value.isVoicePaused)
        assertEquals(AssistantStatus.SPEAKING, vm.uiState.value.assistantStatus)

        // Interrupt mid-speech with mic tap
        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}
        assertTrue(synthesizer.stopCalled)
        assertEquals(AssistantStatus.LISTENING, vm.uiState.value.assistantStatus)

        // Stop assistant completely
        vm.stopAssistant()
        assertTrue(recognizer.cancelCalled)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
    }

    @Test
    fun test6_stopListeningAndSleepModeControlResources() {
        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}
        recognizer.emitPartial("শুনছি টেস্ট", rms = 0.8f)
        pumpMainLooper(30)
        assertEquals(AssistantStatus.LISTENING, vm.uiState.value.assistantStatus)

        vm.stopListeningOnly()
        assertTrue(recognizer.stopListeningCalled)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
        assertEquals(0f, vm.uiState.value.voiceRmsLevel, 0.001f)

        // Sleep and Wake
        vm.toggleSleepMode()
        assertEquals(AssistantStatus.SLEEP, vm.uiState.value.assistantStatus)
        vm.toggleSleepMode()
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
    }

    @Test
    fun test7_microphonePermissionFlowRationalePermanentDenialAndDialogUi() {
        val recognizer = FakeVoiceRecognizer()
        val vm = createViewModel(recognizer = recognizer)
        val systemPromptRequested = AtomicBoolean(false)

        // Case A: Should show rationale -> displays rationale dialog without starting fake listening
        vm.onVoiceMicTriggered(
            hasMicPermission = false,
            shouldShowRationale = true,
            onRequestPermission = { systemPromptRequested.set(true) }
        )
        assertFalse(systemPromptRequested.get())
        assertTrue(vm.uiState.value.showMicRationaleDialog)
        assertEquals(MicPermissionState.NEEDS_RATIONALE, vm.uiState.value.micPermissionState)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)

        // Verify rationale dialog renders properly in TohidAiApp UI
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            TohidAiTheme {
                TohidAiApp(viewModel = vm)
            }
        }
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.onNodeWithTag("mic_permission_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("mic_permission_confirm_button").assertIsDisplayed()
        composeRule.onNodeWithTag("mic_permission_dismiss_button").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        assertFalse(vm.uiState.value.showMicRationaleDialog)

        // Case B: First-time permission request -> user grants -> automatically starts listening
        vm.onVoiceMicTriggered(
            hasMicPermission = false,
            shouldShowRationale = false,
            onRequestPermission = { systemPromptRequested.set(true) }
        )
        assertTrue(systemPromptRequested.get())
        vm.onMicPermissionRequestResult(granted = true, shouldShowRationale = false)
        assertEquals(MicPermissionState.GRANTED, vm.uiState.value.micPermissionState)
        assertEquals(AssistantStatus.LISTENING, vm.uiState.value.assistantStatus)

        // Case C: Permanent denial -> shows settings guidance dialog
        vm.stopAssistant()
        vm.onVoiceMicTriggered(hasMicPermission = false, shouldShowRationale = false) {}
        vm.onMicPermissionRequestResult(granted = false, shouldShowRationale = false)
        assertEquals(MicPermissionState.PERMANENTLY_DENIED, vm.uiState.value.micPermissionState)
        assertTrue(vm.uiState.value.showMicRationaleDialog)
        assertTrue(vm.uiState.value.voiceErrorMessage.orEmpty().contains("App Settings"))
    }

    @Test
    fun test8_voiceConversationContextSyncedWithChatAndDeduplicated() {
        val requestCount = AtomicInteger(0)
        val requestBodies = mutableListOf<String>()
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val body = exchange.requestBody.bufferedReader().readText()
            requestBodies.add(body)
            val idx = requestCount.incrementAndGet()
            val reply = if (idx == 1) "আপনার নাম করিম, আমি মনে রেখেছি।" else "আপনার নাম করিম।"
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"$reply\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(synthesizer = synthesizer)

        // Turn 1
        vm.handleRecognizedVoiceTranscript("আমার নাম করিম")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        synthesizer.completeSpeaking()
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.IDLE }

        // Duplicate identical rapid utterance within 1500ms should be ignored
        vm.handleRecognizedVoiceTranscript("আমার নাম করিম")
        pumpMainLooper(50)
        assertEquals(1, requestCount.get())

        // Turn 2 with new question verifies context preserved & synced with Chat
        vm.handleRecognizedVoiceTranscript("আমার নাম কী?")
        waitUntil { requestCount.get() == 2 && vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        assertTrue(requestBodies[1].contains("আমার নাম করিম"))
        assertTrue(requestBodies[1].contains("আপনার নাম করিম, আমি মনে রেখেছি।"))

        waitUntil { vm.uiState.value.chatMessages.any { it.text.contains("আমার নাম কী?") } }
        val messages = vm.uiState.value.chatMessages
        assertTrue(messages.any { it.isFromUser && it.text == "আমার নাম করিম" })
        assertTrue(messages.any { !it.isFromUser && it.text.contains("আপনার নাম করিম") })
    }

    @Test
    fun test9_backgroundStopsMicPausesTtsAndForegroundRefreshesPermission() {
        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        // Listening -> Background cancels microphone immediately
        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}
        assertEquals(AssistantStatus.LISTENING, vm.uiState.value.assistantStatus)

        vm.onAppBackgrounded()
        assertTrue(recognizer.cancelCalled)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
        assertEquals(0f, vm.uiState.value.voiceRmsLevel, 0.001f)

        // Speaking -> Background pauses TTS
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"ব্যাকগ্রাউন্ড টেস্ট উত্তর।\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }
        vm.handleRecognizedVoiceTranscript("টেস্ট")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }

        vm.onAppBackgrounded()
        assertTrue(synthesizer.pauseCalled)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)

        // Foreground resume refreshes permission state
        vm.syncMicPermissionState(granted = true, shouldShowRationale = false)
        assertEquals(MicPermissionState.GRANTED, vm.uiState.value.micPermissionState)
    }

    @Test
    fun test10_errorRecoveryForSpeechErrorsAndGeminiFailures() {
        // Verify Bengali error mapping for Android SpeechRecognizer codes
        assertTrue(AndroidVoiceRecognizer.mapSpeechErrorToBengali(SpeechRecognizer.ERROR_NO_MATCH).contains("বুঝতে পারিনি"))
        assertTrue(AndroidVoiceRecognizer.mapSpeechErrorToBengali(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS).contains("অনুমতি"))
        assertTrue(AndroidVoiceRecognizer.mapSpeechErrorToBengali(SpeechRecognizer.ERROR_NETWORK).contains("ইন্টারনেট"))

        val shouldFailServer = AtomicBoolean(true)
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            if (shouldFailServer.get()) {
                val err = """{"error":{"code":401,"message":"Invalid API key"}}""".toByteArray()
                exchange.sendResponseHeaders(401, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
            } else {
                val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"এখন সব ঠিক আছে!\"}]}}]}\n\n"
                    .toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(200, sse.size.toLong())
                exchange.responseBody.use { it.write(sse) }
            }
        }

        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        // 1. Speech recognition error returns cleanly to IDLE
        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}
        recognizer.emitError(AndroidVoiceRecognizer.mapSpeechErrorToBengali(SpeechRecognizer.ERROR_NO_MATCH))
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.IDLE && vm.uiState.value.voiceErrorMessage != null }
        assertTrue(vm.uiState.value.voiceErrorMessage!!.contains("বুঝতে পারিনি"))
        vm.clearVoiceError()
        assertNull(vm.uiState.value.voiceErrorMessage)

        // 2. Gemini API failure recovers back to IDLE without speaking
        vm.handleRecognizedVoiceTranscript("প্রথম চেষ্টা")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.IDLE && vm.uiState.value.voiceErrorMessage != null }
        assertNull(synthesizer.lastSpokenText)

        // 3. Subsequent voice turn succeeds after recovery
        shouldFailServer.set(false)
        vm.handleRecognizedVoiceTranscript("দ্বিতীয় চেষ্টা")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        assertEquals("এখন সব ঠিক আছে!", synthesizer.lastSpokenText)
    }

    @Test
    fun test11_typedChatMessageAutomaticallySpeaksResponseWithoutAutoRelisten() {
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"আমার নাম TOHID AI।\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)
        vm.syncMicPermissionState(granted = true, shouldShowRationale = false)

        // Scenario 1: User types "তোমার নাম কি?" -> displays response AND automatically speaks aloud
        vm.updateChatInput("তোমার নাম কি?")
        vm.sendMessage()

        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        assertEquals("আমার নাম TOHID AI।", synthesizer.lastSpokenText)
        assertEquals(1, synthesizer.speakCount)
        assertTrue(vm.uiState.value.chatMessages.any { !it.isFromUser && it.text.contains("TOHID AI") })

        // Completing typed chat speech must NOT open the microphone automatically
        synthesizer.completeSpeaking()
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.IDLE }
        pumpMainLooper(460)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
        assertEquals(0, recognizer.startCount)

        // When auto-speak is disabled, typed chat skips speech
        vm.setAutoSpeakResponses(false)
        vm.updateChatInput("দ্বিতীয় প্রশ্ন")
        vm.sendMessage()
        waitUntil { vm.uiState.value.chatMessages.any { it.text == "দ্বিতীয় প্রশ্ন" } && !vm.uiState.value.isStreaming }
        assertEquals(1, synthesizer.speakCount)
    }

    @Test
    fun test12_continuousTwoWayVoiceLoopAutoRelistensAndRespectsStop() {
        val turnCounter = AtomicInteger(0)
        httpServer.createContext("/v1beta/models/gemini-2.5-flash:streamGenerateContent") { exchange ->
            val turn = turnCounter.incrementAndGet()
            val reply = if (turn == 1) {
                "আমি খুব ভালো আছি, ধন্যবাদ!"
            } else {
                "Kotlin is concise and null-safe."
            }
            val sse = "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"$reply\"}]}}]}\n\n"
                .toByteArray(StandardCharsets.UTF_8)
            exchange.sendResponseHeaders(200, sse.size.toLong())
            exchange.responseBody.use { it.write(sse) }
        }

        val recognizer = FakeVoiceRecognizer()
        val synthesizer = FakeVoiceSynthesizer()
        val vm = createViewModel(recognizer = recognizer, synthesizer = synthesizer)

        // Turn 1: User taps Mic and speaks Bengali ("তুমি কেমন আছো?")
        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}
        assertEquals(1, recognizer.startCount)
        assertEquals(AssistantStatus.LISTENING, vm.uiState.value.assistantStatus)

        recognizer.emitFinal("তুমি কেমন আছো?")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        assertEquals("আমি খুব ভালো আছি, ধন্যবাদ!", synthesizer.lastSpokenText)

        // Scenario 5: After speaking finishes, continuous two-way mode automatically re-enters LISTENING
        synthesizer.completeSpeaking()
        waitUntil(timeoutMs = 1500L) {
            vm.uiState.value.assistantStatus == AssistantStatus.LISTENING && recognizer.startCount == 2
        }

        // Scenario 3: Turn 2 in English during continuous conversation
        recognizer.emitFinal("Tell me about Kotlin")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        assertEquals("Kotlin is concise and null-safe.", synthesizer.lastSpokenText)

        // Scenario 4: Stop immediately cancels speech and prevents further relistening
        vm.stopAssistant()
        assertTrue(synthesizer.stopCalled)
        assertTrue(recognizer.cancelCalled)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
        pumpMainLooper(480)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
        assertEquals(2, recognizer.startCount)

        // Single-turn mode does NOT auto-relisten after speech finishes
        vm.setContinuousConversationEnabled(false)
        vm.onVoiceMicTriggered(hasMicPermission = true, shouldShowRationale = false) {}
        assertEquals(3, recognizer.startCount)
        recognizer.emitFinal("একবার বলো")
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.SPEAKING }
        synthesizer.completeSpeaking()
        waitUntil { vm.uiState.value.assistantStatus == AssistantStatus.IDLE }
        pumpMainLooper(460)
        assertEquals(AssistantStatus.IDLE, vm.uiState.value.assistantStatus)
        assertEquals(3, recognizer.startCount)
    }

    @Test
    fun test13_externalMaleTtsProviderAndMutedVolumeCheck() {
        val capturedAuth = StringBuilder()
        val capturedBody = StringBuilder()
        httpServer.createContext("/v1/audio/speech") { exchange ->
            capturedAuth.append(exchange.requestHeaders.getFirst("Authorization").orEmpty())
            capturedBody.append(exchange.requestBody.bufferedReader().readText())
            val fakeMp3 = byteArrayOf(0x49, 0x44, 0x33, 0x03, 0x00, 0x00, 0x00)
            exchange.responseHeaders.add("Content-Type", "audio/mpeg")
            exchange.sendResponseHeaders(200, fakeMp3.size.toLong())
            exchange.responseBody.use { it.write(fakeMp3) }
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)

        val externalRequested = AtomicBoolean(false)
        val fakeExternalPlayer = object : ExternalVoicePlayer {
            override suspend fun synthesizeAndPlay(
                config: ExternalTtsConfig,
                text: String,
                speechRate: Float,
                onStart: () -> Unit,
                onCompleted: () -> Unit,
                onError: (String) -> Unit
            ): Boolean {
                externalRequested.set(true)
                onStart()
                onCompleted()
                return true
            }

            override fun pause() = Unit
            override fun resume(): Boolean = false
            override fun stop() = Unit
            override fun release() = Unit
        }

        val realSynthesizer = AndroidVoiceSynthesizer(context, fakeExternalPlayer)
        realSynthesizer.configureExternalProvider(
            ExternalTtsConfig(
                enabled = true,
                endpointUrl = "http://127.0.0.1:${httpServer.address.port}/v1/audio/speech",
                apiKey = "ext-secret",
                voiceId = "onyx"
            )
        )
        assertTrue(realSynthesizer.state.value.activeEngineLabel.contains("onyx"))

        val completed = AtomicBoolean(false)
        realSynthesizer.speak(
            text = "হ্যালো তৌহিদ",
            preferredLanguage = "English & বাংলা",
            speechRate = 1.0f,
            pitch = 0.92f,
            onCompleted = { completed.set(true) }
        )
        waitUntil { externalRequested.get() && completed.get() }
        // Because media volume was set to 0, synthesizer surfaces a clear muted warning instead of silent failure
        assertTrue(realSynthesizer.state.value.errorMessage.orEmpty().contains("ভলিউম"))

        // Also verify OkHttpExternalVoicePlayer sends valid OpenAI-compatible male payload to HTTP server
        val httpPlayer = OkHttpExternalVoicePlayer(context)
        val fetchResult = httpPlayer.fetchAudioBytes(
            config = ExternalTtsConfig(
                enabled = true,
                endpointUrl = "http://127.0.0.1:${httpServer.address.port}/v1/audio/speech",
                apiKey = "ext-secret",
                voiceId = "onyx"
            ),
            text = "Testing male voice",
            speechRate = 1.05f
        )
        assertTrue(fetchResult.isSuccess)
        assertEquals("Bearer ext-secret", capturedAuth.toString())
        assertTrue(capturedBody.toString().contains("\"voice\":\"onyx\""))
        assertTrue(capturedBody.toString().contains("\"input\":\"Testing male voice\""))

        httpPlayer.release()
        realSynthesizer.release()
    }

    // ---- Test Fakes ----

    private class FakeVoiceRecognizer(
        private val onStarted: (String) -> Unit = {}
    ) : VoiceRecognizer {
        private val _state = MutableStateFlow(SpeechRecognizerState(isAvailable = true))
        override val state = _state

        private var onFinal: ((String) -> Unit)? = null
        private var onErr: ((String) -> Unit)? = null

        var startCount = 0
        var stopListeningCalled = false
        var cancelCalled = false

        override fun startListening(
            languageMode: String,
            onFinalResult: (String) -> Unit,
            onError: (String) -> Unit
        ) {
            startCount += 1
            onStarted(languageMode)
            onFinal = onFinalResult
            onErr = onError
            _state.update { it.copy(isListening = true, partialTranscript = "", rmsNormalized = 0f, errorMessage = null) }
        }

        fun emitPartial(text: String, rms: Float = 0.5f) {
            _state.update { it.copy(isListening = true, partialTranscript = text, rmsNormalized = rms) }
        }

        fun emitFinal(text: String) {
            _state.update { it.copy(isListening = false, partialTranscript = text, rmsNormalized = 0f) }
            onFinal?.invoke(text)
        }

        fun emitError(msg: String) {
            _state.update { it.copy(isListening = false, rmsNormalized = 0f, errorMessage = msg) }
            onErr?.invoke(msg)
        }

        override fun stopListening() {
            stopListeningCalled = true
            _state.update { it.copy(isListening = false, rmsNormalized = 0f) }
        }

        override fun cancel() {
            cancelCalled = true
            onFinal = null
            onErr = null
            _state.update { it.copy(isListening = false, partialTranscript = "", rmsNormalized = 0f) }
        }

        override fun release() = cancel()
    }

    private class FakeVoiceSynthesizer : VoiceSynthesizer {
        private val _state = MutableStateFlow(
            TtsEngineState(
                isInitialized = true,
                availableMaleVoices = listOf(
                    MaleVoiceOption("bn-bd-x-bnm-local", "বাংলা (BD) • Male (bnm)", "bn-BD", true),
                    MaleVoiceOption("en-us-x-iom-local", "English (US) • Male (iom)", "en-US", true)
                ),
                selectedVoiceName = "bn-bd-x-bnm-local"
            )
        )
        override val state = _state

        var lastSpokenText: String? = null
        var lastSpeechRate: Float = 0f
        var lastPitch: Float = 0f
        var speakCount: Int = 0
        var pauseCalled = false
        var resumeCalled = false
        var stopCalled = false
        private var completionCallback: (() -> Unit)? = null

        override fun speak(
            text: String,
            preferredLanguage: String,
            speechRate: Float,
            pitch: Float,
            onCompleted: () -> Unit
        ) {
            speakCount += 1
            lastSpokenText = text
            lastSpeechRate = speechRate
            lastPitch = pitch
            completionCallback = onCompleted
            _state.update { it.copy(isSpeaking = true, isPaused = false, errorMessage = null) }
        }

        fun completeSpeaking() {
            _state.update { it.copy(isSpeaking = false, isPaused = false) }
            completionCallback?.invoke()
            completionCallback = null
        }

        override fun pause() {
            pauseCalled = true
            _state.update { it.copy(isSpeaking = false, isPaused = true) }
        }

        override fun resume() {
            resumeCalled = true
            _state.update { it.copy(isSpeaking = true, isPaused = false) }
        }

        override fun stop() {
            stopCalled = true
            completionCallback = null
            _state.update { it.copy(isSpeaking = false, isPaused = false) }
        }

        override fun selectMaleVoice(voiceName: String) {
            _state.update { it.copy(selectedVoiceName = voiceName) }
        }

        override fun refreshVoices(savedVoiceName: String, preferredLanguage: String) = Unit

        override fun release() = stop()
    }

    private class TestVoiceCredentialStore(
        initialKey: String = "valid-voice-key",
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
}
