package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CredentialAndPrefsStore
import com.example.data.local.DataStoreCredentialStore
import com.example.data.local.TohidDatabase
import com.example.data.remote.NetworkChecker
import com.example.data.remote.OkHttpGeminiClient
import com.example.data.repository.SettingsRepository
import com.example.data.repository.TohidChatRepository
import com.example.termux.AndroidTermuxCommander
import com.example.termux.TermuxAgentEngine
import com.example.termux.TermuxAgentPhase
import com.example.termux.TermuxCommandRequest
import com.example.termux.TermuxCommandResult
import com.example.termux.TermuxCommander
import com.example.termux.TermuxConstants
import com.example.termux.TermuxEnvironmentStatus
import com.example.termux.TermuxExecutionBus
import com.example.termux.TermuxResultReceiver
import com.example.termux.TermuxStepStatus
import com.example.ui.model.TohidUiViewModel
import com.example.ui.model.tohidDrawerItems
import com.example.voice.SpeechRecognizerState
import com.example.voice.TtsEngineState
import com.example.voice.VoiceRecognizer
import com.example.voice.VoiceSynthesizer
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TermuxPowerAgentTest {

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

    private fun waitUntil(timeoutMs: Long = 3500L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40L))
            if (condition()) return
            Thread.sleep(20L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40L))
        assertTrue("Condition timed out after ${timeoutMs}ms", condition())
    }

    private class FakeTermuxCredentialStore(
        initialGeminiKey: String = "AIza-termux-test-key"
    ) : CredentialAndPrefsStore {
        private val apiKey = MutableStateFlow(initialGeminiKey)
        private val model = MutableStateFlow(DataStoreCredentialStore.DEFAULT_MODEL_ID)
        private val activeConv = MutableStateFlow<String?>(null)
        private val lang = MutableStateFlow("English & বাংলা")
        private val bilingual = MutableStateFlow(true)
        private val contextMem = MutableStateFlow(true)
        private val speed = MutableStateFlow(1.0f)
        private val pitch = MutableStateFlow(0.95f)
        private val profile = MutableStateFlow("Tohid Natural (Male)")
        private val ttsVoice = MutableStateFlow("")
        private val wakeWord = MutableStateFlow(true)
        private val recLang = MutableStateFlow("auto")
        private val autoSpeak = MutableStateFlow(true)
        private val continuous = MutableStateFlow(true)
        private val provider = MutableStateFlow("elevenlabs")
        private val elKey = MutableStateFlow("")
        private val elVoice = MutableStateFlow("JBFqnCBsd6RMkjVDRZzb")
        private val elModel = MutableStateFlow("eleven_multilingual_v2")
        private val elStability = MutableStateFlow(0.50f)
        private val elSim = MutableStateFlow(0.75f)
        private val extEnabled = MutableStateFlow(false)
        private val extEndpoint = MutableStateFlow("")
        private val extKey = MutableStateFlow("")
        private val extVoice = MutableStateFlow("onyx")

        override val apiKeyFlow: Flow<String> = apiKey
        override val selectedModelFlow: Flow<String> = model
        override val activeConversationIdFlow: Flow<String?> = activeConv
        override val preferredLanguageFlow: Flow<String> = lang
        override val bilingualAutoDetectFlow: Flow<Boolean> = bilingual
        override val contextMemoryFlow: Flow<Boolean> = contextMem
        override val voiceSpeedFlow: Flow<Float> = speed
        override val voicePitchFlow: Flow<Float> = pitch
        override val selectedVoiceProfileFlow: Flow<String> = profile
        override val selectedTtsVoiceNameFlow: Flow<String> = ttsVoice
        override val wakeWordEnabledFlow: Flow<Boolean> = wakeWord
        override val voiceRecognitionLanguageFlow: Flow<String> = recLang
        override val autoSpeakResponsesFlow: Flow<Boolean> = autoSpeak
        override val continuousConversationFlow: Flow<Boolean> = continuous
        override val voiceEngineProviderFlow: Flow<String> = provider
        override val elevenLabsApiKeyFlow: Flow<String> = elKey
        override val elevenLabsVoiceIdFlow: Flow<String> = elVoice
        override val elevenLabsModelIdFlow: Flow<String> = elModel
        override val elevenLabsStabilityFlow: Flow<Float> = elStability
        override val elevenLabsSimilarityBoostFlow: Flow<Float> = elSim
        override val externalTtsEnabledFlow: Flow<Boolean> = extEnabled
        override val externalTtsEndpointFlow: Flow<String> = extEndpoint
        override val externalTtsApiKeyFlow: Flow<String> = extKey
        override val externalTtsVoiceIdFlow: Flow<String> = extVoice

        override suspend fun saveApiKey(apiKey: String) { this.apiKey.value = apiKey }
        override suspend fun getApiKey(): String = apiKey.value
        override suspend fun clearApiKey() { apiKey.value = "" }
        override suspend fun saveSelectedModel(modelId: String) { model.value = modelId }
        override suspend fun saveActiveConversationId(conversationId: String?) { activeConv.value = conversationId }
        override suspend fun savePreferredLanguage(language: String) { lang.value = language }
        override suspend fun saveBilingualAutoDetect(enabled: Boolean) { bilingual.value = enabled }
        override suspend fun saveContextMemory(enabled: Boolean) { contextMem.value = enabled }
        override suspend fun saveVoiceSpeed(speed: Float) { this.speed.value = speed }
        override suspend fun saveVoicePitch(pitch: Float) { this.pitch.value = pitch }
        override suspend fun saveSelectedVoiceProfile(profile: String) { this.profile.value = profile }
        override suspend fun saveSelectedTtsVoiceName(voiceName: String) { ttsVoice.value = voiceName }
        override suspend fun saveWakeWordEnabled(enabled: Boolean) { wakeWord.value = enabled }
        override suspend fun saveVoiceRecognitionLanguage(languageTag: String) { recLang.value = languageTag }
        override suspend fun saveAutoSpeakResponses(enabled: Boolean) { autoSpeak.value = enabled }
        override suspend fun saveContinuousConversation(enabled: Boolean) { continuous.value = enabled }
        override suspend fun saveVoiceEngineProvider(providerId: String) { provider.value = providerId }
        override suspend fun saveElevenLabsApiKey(apiKey: String) { elKey.value = apiKey }
        override suspend fun getElevenLabsApiKey(): String = elKey.value
        override suspend fun clearElevenLabsApiKey() { elKey.value = "" }
        override suspend fun saveElevenLabsVoiceId(voiceId: String) { elVoice.value = voiceId }
        override suspend fun saveElevenLabsModelId(modelId: String) { elModel.value = modelId }
        override suspend fun saveElevenLabsStability(stability: Float) { elStability.value = stability }
        override suspend fun saveElevenLabsSimilarityBoost(similarityBoost: Float) { elSim.value = similarityBoost }
        override suspend fun saveExternalTtsConfig(
            enabled: Boolean,
            endpointUrl: String,
            apiKey: String,
            voiceId: String
        ) {
            extEnabled.value = enabled
            extEndpoint.value = endpointUrl
            extKey.value = apiKey
            extVoice.value = voiceId
        }
    }

    private fun stubRecognizer() = object : VoiceRecognizer {
        override val state = MutableStateFlow(SpeechRecognizerState())
        override fun startListening(languageMode: String, onFinalResult: (String) -> Unit, onError: (String) -> Unit) = Unit
        override fun stopListening() = Unit
        override fun cancel() = Unit
        override fun release() = Unit
    }

    private fun stubSynthesizer() = object : VoiceSynthesizer {
        override val state = MutableStateFlow(TtsEngineState())
        override fun refreshVoices(savedVoiceName: String, preferredLanguage: String) = Unit
        override fun selectMaleVoice(voiceName: String) = Unit
        override fun speak(
            text: String,
            preferredLanguage: String,
            speechRate: Float,
            pitch: Float,
            onCompleted: () -> Unit
        ) {
            onCompleted()
        }
        override fun pause() = Unit
        override fun resume() = Unit
        override fun stop() = Unit
        override fun release() = Unit
    }

    private fun sseBodyForText(text: String): String {
        val payload = JSONObject().apply {
            put(
                "candidates",
                org.json.JSONArray().put(
                    JSONObject().put(
                        "content",
                        JSONObject().put(
                            "parts",
                            org.json.JSONArray().put(JSONObject().put("text", text))
                        )
                    )
                )
            )
        }
        return "data: $payload\n\n"
    }

    @Test
    fun navigationMenuHasExact11ItemsAndExcludesRemovedFeatures() {
        val titles = tohidDrawerItems.map { it.title }
        assertEquals(
            listOf(
                "Home",
                "AI Chat",
                "Voice Assistant",
                "Camera Vision",
                "Notes",
                "Web Search",
                "Termux Power",
                "Website Builder",
                "Android App Builder",
                "Settings",
                "About Tohid AI"
            ),
            titles
        )
        assertFalse(titles.any { it.contains("Image", ignoreCase = true) })
        assertFalse(titles.any { it.contains("Video", ignoreCase = true) })
        assertFalse(titles.any { it.contains("Translator", ignoreCase = true) })
    }

    @Test
    fun buildRunCommandIntentTargetsRealTermuxRunCommandService() {
        val intent = AndroidTermuxCommander.buildRunCommandIntent(
            context = context,
            executionId = "exec-123",
            command = "python3 --version",
            workdir = "/data/data/com.termux/files/home",
            runInBackground = true
        )

        assertEquals(TermuxConstants.ACTION_RUN_COMMAND, intent.action)
        assertEquals(TermuxConstants.TERMUX_PACKAGE, intent.component?.packageName)
        assertEquals(TermuxConstants.TERMUX_RUN_COMMAND_SERVICE, intent.component?.className)
        assertEquals(TermuxConstants.TERMUX_BASH_PATH, intent.getStringExtra(TermuxConstants.EXTRA_COMMAND_PATH))
        val args = intent.getStringArrayExtra(TermuxConstants.EXTRA_ARGUMENTS)
        assertNotNull(args)
        assertEquals(listOf("-lc", "python3 --version"), args!!.toList())
        assertEquals("/data/data/com.termux/files/home", intent.getStringExtra(TermuxConstants.EXTRA_WORKDIR))
        assertTrue(intent.getBooleanExtra(TermuxConstants.EXTRA_BACKGROUND, false))
        assertNotNull(intent.getParcelableExtra(TermuxConstants.EXTRA_PENDING_INTENT))
    }

    @Test
    fun termuxResultReceiverDeliversRealStdoutStderrAndExitCode() = runBlocking {
        val deferred = TermuxExecutionBus.registerExecution("exec-cb-1")
        val receiver = TermuxResultReceiver()
        val resultBundle = Bundle().apply {
            putString("stdout", "Python 3.12.1\n")
            putString("stderr", "")
            putInt("exitCode", 0)
        }
        val callbackIntent = Intent(TermuxConstants.ACTION_TERMUX_COMMAND_RESULT).apply {
            putExtra(TermuxConstants.EXTRA_EXECUTION_ID, "exec-cb-1")
            putExtra(TermuxConstants.EXTRA_RESULT_BUNDLE, resultBundle)
        }

        receiver.onReceive(context, callbackIntent)
        val received = deferred.await()
        assertEquals("Python 3.12.1\n", received.stdout)
        assertEquals("", received.stderr)
        assertEquals(0, received.exitCode)
    }

    @Test
    fun termuxAgentRequiresApprovalExecutesDiagnosesErrorAndProposesApprovedFix() {
        val geminiCallIndex = AtomicInteger(0)
        httpServer.createContext("/") { exchange ->
            val callNum = geminiCallIndex.incrementAndGet()
            val responseJson = when (callNum) {
                1 -> """
                    {
                      "goalSummary": "Run Python helper script",
                      "analysis": "Check Python and run hello.py",
                      "steps": [
                        {
                          "title": "Run Python Script",
                          "explanation": "Execute script inside Termux",
                          "command": "python3 ~/hello.py",
                          "workdir": "/data/data/com.termux/files/home",
                          "riskLevel": "Safe"
                        }
                      ],
                      "verificationCommand": "ls -la ~/hello.py"
                    }
                """.trimIndent()
                2 -> """
                    {
                      "diagnosis": "hello.py does not exist yet (exit code 2).",
                      "fixSteps": [
                        {
                          "title": "Create hello.py and run it",
                          "explanation": "Write hello.py then execute with python3",
                          "command": "echo 'print(\"TOHID OK\")' > ~/hello.py && python3 ~/hello.py",
                          "workdir": "/data/data/com.termux/files/home",
                          "riskLevel": "File Write"
                        }
                      ]
                    }
                """.trimIndent()
                else -> "Verified: ~/hello.py was created and python3 printed TOHID OK (exitCode=0)."
            }
            val bytes = sseBodyForText(responseJson).toByteArray(StandardCharsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "text/event-stream")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        val executionCount = AtomicInteger(0)
        val fakeCommander = object : TermuxCommander {
            override fun inspectEnvironment() = TermuxEnvironmentStatus(
                isTermuxInstalled = true,
                termuxVersionName = "0.118.1",
                hasRunCommandPermission = true
            )
            override fun openTermuxApp() = true
            override fun openTermuxInstallPage() = true
            override suspend fun executeCommand(request: TermuxCommandRequest): TermuxCommandResult {
                val n = executionCount.incrementAndGet()
                return if (n == 1) {
                    TermuxCommandResult(
                        executionId = request.executionId,
                        command = request.command,
                        workdir = request.workdir,
                        dispatchedToTermux = true,
                        executedInBackground = true,
                        exitCode = 2,
                        stdout = "",
                        stderr = "python3: can't open file 'hello.py': [Errno 2] No such file or directory"
                    )
                } else {
                    TermuxCommandResult(
                        executionId = request.executionId,
                        command = request.command,
                        workdir = request.workdir,
                        dispatchedToTermux = true,
                        executedInBackground = true,
                        exitCode = 0,
                        stdout = "TOHID OK\n",
                        stderr = ""
                    )
                }
            }
        }

        val store = FakeTermuxCredentialStore()
        val gemini = OkHttpGeminiClient(
            networkChecker = object : NetworkChecker { override fun isInternetAvailable() = true },
            baseUrl = baseUrl
        )
        val vm = TohidUiViewModel(
            chatRepository = TohidChatRepository(database.conversationDao(), store, gemini),
            settingsRepository = SettingsRepository(store, gemini),
            voiceRecognizer = stubRecognizer(),
            voiceSynthesizer = stubSynthesizer(),
            termuxCommander = fakeCommander,
            termuxAgentEngine = TermuxAgentEngine(gemini)
        )

        // 1. Analyze instruction -> MUST stop at AWAITING_APPROVAL without executing anything
        vm.analyzeAndPlanTermuxTask("Create and run a Python hello script")
        waitUntil { vm.uiState.value.termuxAgent.phase == TermuxAgentPhase.AWAITING_APPROVAL }
        assertEquals(0, executionCount.get())
        assertEquals("python3 ~/hello.py", vm.uiState.value.termuxAgent.editablePendingCommand)

        // 2. User approves step 1 -> executes in Termux -> fails -> Gemini diagnoses & proposes fix -> pauses at AWAITING_APPROVAL
        vm.approveAndExecuteCurrentTermuxStep()
        waitUntil {
            vm.uiState.value.termuxAgent.phase == TermuxAgentPhase.AWAITING_APPROVAL &&
                vm.uiState.value.termuxAgent.errorDiagnosis != null
        }
        assertEquals(1, executionCount.get())
        assertTrue(vm.uiState.value.termuxAgent.errorDiagnosis!!.contains("hello.py"))
        assertEquals(
            "echo 'print(\"TOHID OK\")' > ~/hello.py && python3 ~/hello.py",
            vm.uiState.value.termuxAgent.editablePendingCommand
        )

        // 3. User approves fix step -> executes -> succeeds -> awaits verification step approval
        vm.approveAndExecuteCurrentTermuxStep()
        waitUntil {
            vm.uiState.value.termuxAgent.phase == TermuxAgentPhase.AWAITING_APPROVAL &&
                executionCount.get() == 2
        }
        assertEquals("ls -la ~/hello.py", vm.uiState.value.termuxAgent.editablePendingCommand)

        // 4. User approves verification step -> completes with honest verified report
        vm.approveAndExecuteCurrentTermuxStep()
        waitUntil { vm.uiState.value.termuxAgent.phase == TermuxAgentPhase.COMPLETED }
        assertEquals(3, executionCount.get())
        assertTrue(vm.uiState.value.termuxAgent.finalHonestReport!!.contains("TOHID OK"))
        assertEquals(
            TermuxStepStatus.SUCCEEDED,
            vm.uiState.value.termuxAgent.activePlan!!.steps.last().status
        )
    }

    @Test
    fun buildersProduceRealTermuxProjectWorkflowInstructions() {
        val store = FakeTermuxCredentialStore()
        val gemini = OkHttpGeminiClient(
            networkChecker = object : NetworkChecker { override fun isInternetAvailable() = true },
            baseUrl = baseUrl
        )
        val vm = TohidUiViewModel(
            chatRepository = TohidChatRepository(database.conversationDao(), store, gemini),
            settingsRepository = SettingsRepository(store, gemini),
            voiceRecognizer = stubRecognizer(),
            voiceSynthesizer = stubSynthesizer(),
            termuxCommander = AndroidTermuxCommander(context),
            termuxAgentEngine = TermuxAgentEngine(gemini)
        )

        vm.updateWebsiteProjectName("My Shop")
        val webInstruction = vm.buildWebsiteTermuxInstruction()
        assertTrue(webInstruction.contains("tohid_projects/websites/my-shop"))
        assertTrue(webInstruction.contains("mkdir -p"))

        vm.updateAndroidAppName("ShopApk")
        val androidInstruction = vm.buildAndroidTermuxInstruction()
        assertTrue(androidInstruction.contains("tohid_projects/android/ShopApk"))
        assertTrue(androidInstruction.contains("assembleDebug"))
    }
}
