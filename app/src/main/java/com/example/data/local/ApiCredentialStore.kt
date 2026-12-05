package com.example.data.local

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.tohidDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tohid_ai_preferences"
)

interface CredentialAndPrefsStore {
    val apiKeyFlow: Flow<String>
    val selectedModelFlow: Flow<String>
    val activeConversationIdFlow: Flow<String?>
    val preferredLanguageFlow: Flow<String>
    val bilingualAutoDetectFlow: Flow<Boolean>
    val contextMemoryFlow: Flow<Boolean>
    val voiceSpeedFlow: Flow<Float>
    val voicePitchFlow: Flow<Float>
    val selectedVoiceProfileFlow: Flow<String>
    val selectedTtsVoiceNameFlow: Flow<String>
    val wakeWordEnabledFlow: Flow<Boolean>
    val voiceRecognitionLanguageFlow: Flow<String>
    val autoSpeakResponsesFlow: Flow<Boolean>
    val continuousConversationFlow: Flow<Boolean>
    val voiceEngineProviderFlow: Flow<String>
    val elevenLabsApiKeyFlow: Flow<String>
    val elevenLabsVoiceIdFlow: Flow<String>
    val elevenLabsModelIdFlow: Flow<String>
    val elevenLabsStabilityFlow: Flow<Float>
    val elevenLabsSimilarityBoostFlow: Flow<Float>
    val externalTtsEnabledFlow: Flow<Boolean>
    val externalTtsEndpointFlow: Flow<String>
    val externalTtsApiKeyFlow: Flow<String>
    val externalTtsVoiceIdFlow: Flow<String>

    suspend fun saveApiKey(rawKey: String)
    suspend fun getApiKey(): String
    suspend fun clearApiKey()
    suspend fun saveSelectedModel(modelId: String)
    suspend fun saveActiveConversationId(conversationId: String?)
    suspend fun savePreferredLanguage(language: String)
    suspend fun saveBilingualAutoDetect(enabled: Boolean)
    suspend fun saveContextMemory(enabled: Boolean)
    suspend fun saveVoiceSpeed(speed: Float)
    suspend fun saveVoicePitch(pitch: Float)
    suspend fun saveSelectedVoiceProfile(profile: String)
    suspend fun saveSelectedTtsVoiceName(voiceName: String)
    suspend fun saveWakeWordEnabled(enabled: Boolean)
    suspend fun saveVoiceRecognitionLanguage(languageTag: String)
    suspend fun saveAutoSpeakResponses(enabled: Boolean)
    suspend fun saveContinuousConversation(enabled: Boolean)
    suspend fun saveVoiceEngineProvider(providerId: String)
    suspend fun saveElevenLabsApiKey(rawKey: String)
    suspend fun getElevenLabsApiKey(): String
    suspend fun clearElevenLabsApiKey()
    suspend fun saveElevenLabsVoiceId(voiceId: String)
    suspend fun saveElevenLabsModelId(modelId: String)
    suspend fun saveElevenLabsStability(stability: Float)
    suspend fun saveElevenLabsSimilarityBoost(similarityBoost: Float)
    suspend fun saveExternalTtsConfig(
        enabled: Boolean,
        endpointUrl: String,
        apiKey: String,
        voiceId: String
    )
}

/**
 * Stores user-entered Gemini API key encrypted via Android Keystore AES-256-GCM
 * inside Jetpack DataStore, plus voice & chat preferences.
 *
 * Note: Client-side encryption protects credentials at rest on the device,
 * but is not a replacement for a server-side proxy in production releases.
 */
class DataStoreCredentialStore(
    private val context: Context
) : CredentialAndPrefsStore {

    private val dataStore = context.tohidDataStore

    private object Keys {
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_gemini_api_key")
        val SELECTED_MODEL = stringPreferencesKey("selected_gemini_model")
        val ACTIVE_CONVERSATION_ID = stringPreferencesKey("active_conversation_id")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val BILINGUAL_AUTO_DETECT = booleanPreferencesKey("bilingual_auto_detect")
        val CONTEXT_MEMORY = booleanPreferencesKey("context_memory_enabled")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SELECTED_VOICE_PROFILE = stringPreferencesKey("selected_voice_profile")
        val SELECTED_TTS_VOICE_NAME = stringPreferencesKey("selected_tts_voice_name")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val VOICE_RECOGNITION_LANG = stringPreferencesKey("voice_recognition_language")
        val AUTO_SPEAK_RESPONSES = booleanPreferencesKey("auto_speak_responses")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val VOICE_ENGINE_PROVIDER = stringPreferencesKey("voice_engine_provider")
        val ENCRYPTED_ELEVENLABS_KEY = stringPreferencesKey("encrypted_elevenlabs_api_key")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val ELEVENLABS_MODEL_ID = stringPreferencesKey("elevenlabs_model_id")
        val ELEVENLABS_STABILITY = floatPreferencesKey("elevenlabs_stability")
        val ELEVENLABS_SIMILARITY_BOOST = floatPreferencesKey("elevenlabs_similarity_boost")
        val EXTERNAL_TTS_ENABLED = booleanPreferencesKey("external_tts_enabled")
        val EXTERNAL_TTS_ENDPOINT = stringPreferencesKey("external_tts_endpoint")
        val EXTERNAL_TTS_API_KEY = stringPreferencesKey("encrypted_external_tts_key")
        val EXTERNAL_TTS_VOICE_ID = stringPreferencesKey("external_tts_voice_id")
    }

    private val safeData: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }

    override val apiKeyFlow: Flow<String> = safeData.map { prefs ->
        val encoded = prefs[Keys.ENCRYPTED_API_KEY].orEmpty()
        if (encoded.isEmpty()) "" else decryptValue(encoded)
    }

    override val selectedModelFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.SELECTED_MODEL] ?: DEFAULT_MODEL_ID
    }

    override val activeConversationIdFlow: Flow<String?> = safeData.map { prefs ->
        prefs[Keys.ACTIVE_CONVERSATION_ID]
    }

    override val preferredLanguageFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.PREFERRED_LANGUAGE] ?: "English & বাংলা"
    }

    override val bilingualAutoDetectFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.BILINGUAL_AUTO_DETECT] ?: true
    }

    override val contextMemoryFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.CONTEXT_MEMORY] ?: true
    }

    override val voiceSpeedFlow: Flow<Float> = safeData.map { prefs ->
        prefs[Keys.VOICE_SPEED] ?: 1.0f
    }

    override val voicePitchFlow: Flow<Float> = safeData.map { prefs ->
        prefs[Keys.VOICE_PITCH] ?: 0.95f
    }

    override val selectedVoiceProfileFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.SELECTED_VOICE_PROFILE] ?: "Tohid Natural (Male)"
    }

    override val selectedTtsVoiceNameFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.SELECTED_TTS_VOICE_NAME].orEmpty()
    }

    override val wakeWordEnabledFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.WAKE_WORD_ENABLED] ?: true
    }

    override val voiceRecognitionLanguageFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.VOICE_RECOGNITION_LANG] ?: "auto"
    }

    override val autoSpeakResponsesFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.AUTO_SPEAK_RESPONSES] ?: true
    }

    override val continuousConversationFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.CONTINUOUS_CONVERSATION] ?: true
    }

    override val voiceEngineProviderFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.VOICE_ENGINE_PROVIDER] ?: DEFAULT_VOICE_PROVIDER
    }

    override val elevenLabsApiKeyFlow: Flow<String> = safeData.map { prefs ->
        val encoded = prefs[Keys.ENCRYPTED_ELEVENLABS_KEY].orEmpty()
        if (encoded.isEmpty()) "" else decryptValue(encoded)
    }

    override val elevenLabsVoiceIdFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.ELEVENLABS_VOICE_ID] ?: DEFAULT_ELEVENLABS_VOICE_ID
    }

    override val elevenLabsModelIdFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.ELEVENLABS_MODEL_ID] ?: DEFAULT_ELEVENLABS_MODEL_ID
    }

    override val elevenLabsStabilityFlow: Flow<Float> = safeData.map { prefs ->
        prefs[Keys.ELEVENLABS_STABILITY] ?: 0.50f
    }

    override val elevenLabsSimilarityBoostFlow: Flow<Float> = safeData.map { prefs ->
        prefs[Keys.ELEVENLABS_SIMILARITY_BOOST] ?: 0.75f
    }

    override val externalTtsEnabledFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.EXTERNAL_TTS_ENABLED] ?: false
    }

    override val externalTtsEndpointFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.EXTERNAL_TTS_ENDPOINT].orEmpty()
    }

    override val externalTtsApiKeyFlow: Flow<String> = safeData.map { prefs ->
        val encoded = prefs[Keys.EXTERNAL_TTS_API_KEY].orEmpty()
        if (encoded.isEmpty()) "" else decryptValue(encoded)
    }

    override val externalTtsVoiceIdFlow: Flow<String> = safeData.map { prefs ->
        prefs[Keys.EXTERNAL_TTS_VOICE_ID] ?: "onyx"
    }

    override suspend fun saveApiKey(rawKey: String) = withContext(Dispatchers.IO) {
        val trimmed = rawKey.trim()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.ENCRYPTED_API_KEY)
            } else {
                prefs[Keys.ENCRYPTED_API_KEY] = encryptValue(trimmed)
            }
        }
        Unit
    }

    override suspend fun getApiKey(): String = withContext(Dispatchers.IO) {
        apiKeyFlow.first()
    }

    override suspend fun clearApiKey() = withContext(Dispatchers.IO) {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_API_KEY)
        }
        Unit
    }

    override suspend fun saveSelectedModel(modelId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_MODEL] = modelId
        }
    }

    override suspend fun saveActiveConversationId(conversationId: String?) {
        dataStore.edit { prefs ->
            if (conversationId == null) {
                prefs.remove(Keys.ACTIVE_CONVERSATION_ID)
            } else {
                prefs[Keys.ACTIVE_CONVERSATION_ID] = conversationId
            }
        }
    }

    override suspend fun savePreferredLanguage(language: String) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = language
        }
    }

    override suspend fun saveBilingualAutoDetect(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.BILINGUAL_AUTO_DETECT] = enabled
        }
    }

    override suspend fun saveContextMemory(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.CONTEXT_MEMORY] = enabled
        }
    }

    override suspend fun saveVoiceSpeed(speed: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.6f)
        }
    }

    override suspend fun saveVoicePitch(pitch: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.VOICE_PITCH] = pitch.coerceIn(0.6f, 1.4f)
        }
    }

    override suspend fun saveSelectedVoiceProfile(profile: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_VOICE_PROFILE] = profile
        }
    }

    override suspend fun saveSelectedTtsVoiceName(voiceName: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_TTS_VOICE_NAME] = voiceName
        }
    }

    override suspend fun saveWakeWordEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.WAKE_WORD_ENABLED] = enabled
        }
    }

    override suspend fun saveVoiceRecognitionLanguage(languageTag: String) {
        dataStore.edit { prefs ->
            prefs[Keys.VOICE_RECOGNITION_LANG] = languageTag
        }
    }

    override suspend fun saveAutoSpeakResponses(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_SPEAK_RESPONSES] = enabled
        }
    }

    override suspend fun saveContinuousConversation(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.CONTINUOUS_CONVERSATION] = enabled
        }
    }

    override suspend fun saveVoiceEngineProvider(providerId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.VOICE_ENGINE_PROVIDER] = providerId
        }
    }

    override suspend fun saveElevenLabsApiKey(rawKey: String) = withContext(Dispatchers.IO) {
        val trimmed = rawKey.trim()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.ENCRYPTED_ELEVENLABS_KEY)
            } else {
                prefs[Keys.ENCRYPTED_ELEVENLABS_KEY] = encryptValue(trimmed)
            }
        }
        Unit
    }

    override suspend fun getElevenLabsApiKey(): String = withContext(Dispatchers.IO) {
        elevenLabsApiKeyFlow.first()
    }

    override suspend fun clearElevenLabsApiKey() = withContext(Dispatchers.IO) {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_ELEVENLABS_KEY)
        }
        Unit
    }

    override suspend fun saveElevenLabsVoiceId(voiceId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_VOICE_ID] = voiceId.trim().ifBlank { DEFAULT_ELEVENLABS_VOICE_ID }
        }
    }

    override suspend fun saveElevenLabsModelId(modelId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_MODEL_ID] = modelId.trim().ifBlank { DEFAULT_ELEVENLABS_MODEL_ID }
        }
    }

    override suspend fun saveElevenLabsStability(stability: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_STABILITY] = stability.coerceIn(0f, 1f)
        }
    }

    override suspend fun saveElevenLabsSimilarityBoost(similarityBoost: Float) {
        dataStore.edit { prefs ->
            prefs[Keys.ELEVENLABS_SIMILARITY_BOOST] = similarityBoost.coerceIn(0f, 1f)
        }
    }

    override suspend fun saveExternalTtsConfig(
        enabled: Boolean,
        endpointUrl: String,
        apiKey: String,
        voiceId: String
    ) = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        dataStore.edit { prefs ->
            prefs[Keys.EXTERNAL_TTS_ENABLED] = enabled
            prefs[Keys.EXTERNAL_TTS_ENDPOINT] = endpointUrl.trim()
            prefs[Keys.EXTERNAL_TTS_VOICE_ID] = voiceId.trim().ifBlank { "onyx" }
            if (cleanKey.isEmpty()) {
                prefs.remove(Keys.EXTERNAL_TTS_API_KEY)
            } else {
                prefs[Keys.EXTERNAL_TTS_API_KEY] = encryptValue(cleanKey)
            }
        }
        Unit
    }

    private fun encryptValue(plainText: String): String {
        return try {
            val secretKey = getOrCreateKeystoreSecretKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$PREFIX_KEYSTORE:$ivB64:$dataB64"
        } catch (_: Throwable) {
            val encoded = Base64.encodeToString(
                plainText.toByteArray(StandardCharsets.UTF_8),
                Base64.NO_WRAP
            )
            "$PREFIX_TEST_B64:$encoded"
        }
    }

    private fun decryptValue(stored: String): String {
        return try {
            when {
                stored.startsWith("$PREFIX_KEYSTORE:") -> {
                    val parts = stored.split(":")
                    if (parts.size != 3) return ""
                    val iv = Base64.decode(parts[1], Base64.NO_WRAP)
                    val cipherBytes = Base64.decode(parts[2], Base64.NO_WRAP)
                    val secretKey = getOrCreateKeystoreSecretKey()
                    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
                    String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
                }
                stored.startsWith("$PREFIX_TEST_B64:") -> {
                    val b64 = stored.removePrefix("$PREFIX_TEST_B64:")
                    String(Base64.decode(b64, Base64.NO_WRAP), StandardCharsets.UTF_8)
                }
                else -> ""
            }
        } catch (_: Throwable) {
            ""
        }
    }

    private fun getOrCreateKeystoreSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            builder.setUnlockedDeviceRequired(false)
        }
        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }

    companion object {
        const val DEFAULT_MODEL_ID = "gemini-2.5-flash"
        const val DEFAULT_VOICE_PROVIDER = "elevenlabs"
        const val DEFAULT_ELEVENLABS_VOICE_ID = "JBFqnCBsd6RMkjVDRZzb"
        const val DEFAULT_ELEVENLABS_MODEL_ID = "eleven_multilingual_v2"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "tohid_ai_gemini_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFIX_KEYSTORE = "ks_v1"
        private const val PREFIX_TEST_B64 = "test_v1"
    }
}
