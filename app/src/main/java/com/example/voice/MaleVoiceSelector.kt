package com.example.voice

import com.example.ui.model.MaleVoiceOption

data class TtsVoiceDescriptor(
    val name: String,
    val localeTag: String,
    val features: Set<String> = emptySet(),
    val isNetworkRequired: Boolean = false
)

data class MaleVoiceSelectionResult(
    val availableMaleVoices: List<MaleVoiceOption>,
    val selectedVoice: MaleVoiceOption?,
    val bengaliMaleVoiceWarning: String?
)

/**
 * Pure voice-selection policy enforcing TOHID AI's male companion identity:
 * - Never intentionally selects a known female voice.
 * - Prefers explicit male Bengali/English voices from the installed TTS engine.
 * - Reports a clear Bengali notice when no male Bengali voice is available so the
 *   user can pick an available male voice or configure an external TTS provider.
 */
object MaleVoiceSelector {

    private val femaleTokens = listOf(
        "female", "woman", "girl", "#female", "-female", "_female",
        "-bnf-", "_bnf_", "x-bnf",
        "-bnd-", "_bnd_", "x-bnd",
        "-ban-", "_ban_", "x-ban",
        "-iob-", "x-iob",
        "-sfg-", "x-sfg",
        "-tpf-", "x-tpf",
        "-gba-", "x-gba",
        "-cba-", "x-cba",
        "kalpana", "lekha", "heera", "samantha", "karen", "victoria", "zira", "susan"
    )

    private val maleTokens = listOf(
        "male", "man", "#male", "-male", "_male",
        "-bnm-", "_bnm_", "x-bnm",
        "-bdo-", "_bdo_", "x-bdo",
        "-iom-", "x-iom",
        "-iol-", "x-iol",
        "-rjs-", "x-rjs",
        "-fis-", "x-fis",
        "-tpd-", "x-tpd",
        "hemant", "prabhat", "ravi", "david", "mark", "daniel", "george", "tohid"
    )

    fun isFemaleVoice(voice: TtsVoiceDescriptor): Boolean {
        val lowerName = voice.name.lowercase()
        val lowerFeatures = voice.features.joinToString(" ").lowercase()
        if (lowerFeatures.contains("female")) return true
        return femaleTokens.any { token -> lowerName.contains(token) }
    }

    fun isConfirmedMaleVoice(voice: TtsVoiceDescriptor): Boolean {
        if (isFemaleVoice(voice)) return false
        val lowerName = voice.name.lowercase()
        val lowerFeatures = voice.features.joinToString(" ").lowercase()
        if (lowerFeatures.contains("male") && !lowerFeatures.contains("female")) return true
        return maleTokens.any { token -> lowerName.contains(token) }
    }

    fun selectVoices(
        allVoices: List<TtsVoiceDescriptor>,
        needsBengali: Boolean,
        preferredLanguageTag: String,
        savedVoiceName: String
    ): MaleVoiceSelectionResult {
        val nonFemaleVoices = allVoices.filterNot { isFemaleVoice(it) }
        val confirmedMales = nonFemaleVoices.filter { isConfirmedMaleVoice(it) }

        // Only offer explicitly male voices if any exist; otherwise expose non-female fallback voices
        val candidatePool = if (confirmedMales.isNotEmpty()) confirmedMales else nonFemaleVoices

        val orderedOptions = candidatePool
            .sortedWith(
                compareByDescending<TtsVoiceDescriptor> { isConfirmedMaleVoice(it) }
                    .thenByDescending { it.localeTag.startsWith("bn", ignoreCase = true) }
                    .thenByDescending { it.localeTag.startsWith("en", ignoreCase = true) }
                    .thenBy { it.isNetworkRequired }
                    .thenBy { it.name }
            )
            .map { descriptor ->
                MaleVoiceOption(
                    id = descriptor.name,
                    displayName = formatVoiceDisplayName(descriptor),
                    localeTag = descriptor.localeTag,
                    isConfirmedMale = isConfirmedMaleVoice(descriptor),
                    isNetworkVoice = descriptor.isNetworkRequired
                )
            }

        val hasBengaliConfirmedMale = confirmedMales.any {
            it.localeTag.startsWith("bn", ignoreCase = true)
        }

        val savedMatch = if (savedVoiceName.isNotBlank()) {
            orderedOptions.firstOrNull { it.id == savedVoiceName }
        } else {
            null
        }

        val targetLangPrefix = when {
            needsBengali || preferredLanguageTag.startsWith("bn", ignoreCase = true) -> "bn"
            else -> "en"
        }

        val bestMatch = savedMatch
            ?: orderedOptions.firstOrNull {
                it.isConfirmedMale && it.localeTag.startsWith(targetLangPrefix, ignoreCase = true)
            }
            ?: orderedOptions.firstOrNull { it.isConfirmedMale }
            ?: orderedOptions.firstOrNull { it.localeTag.startsWith(targetLangPrefix, ignoreCase = true) }
            ?: orderedOptions.firstOrNull()

        val warning = when {
            allVoices.isEmpty() -> null
            needsBengali && !hasBengaliConfirmedMale ->
                "বর্তমান Android TTS ইঞ্জিনে নিশ্চিত বাংলা পুরুষ ভয়েস পাওয়া যায়নি। অনুগ্রহ করে উপলব্ধ পুরুষ ভয়েস নির্বাচন করুন অথবা TTS সেটিংস থেকে পুরুষ বাংলা ভয়েস/বাহ্যিক TTS যোগ করুন।"
            confirmedMales.isEmpty() && nonFemaleVoices.isEmpty() ->
                "এই ডিভাইসে শুধু মহিলা TTS ভয়েস পাওয়া গেছে। TOHID AI পুরুষ ভয়েস ব্যবহারের জন্য Android TTS সেটিংস থেকে পুরুষ ভয়েস বা বাহ্যিক TTS ইঞ্জিন যুক্ত করুন।"
            else -> null
        }

        return MaleVoiceSelectionResult(
            availableMaleVoices = orderedOptions,
            selectedVoice = bestMatch,
            bengaliMaleVoiceWarning = warning
        )
    }

    private fun formatVoiceDisplayName(voice: TtsVoiceDescriptor): String {
        val localeLabel = when {
            voice.localeTag.startsWith("bn-BD", ignoreCase = true) -> "বাংলা (BD)"
            voice.localeTag.startsWith("bn", ignoreCase = true) -> "বাংলা (IN)"
            voice.localeTag.startsWith("en-US", ignoreCase = true) -> "English (US)"
            voice.localeTag.startsWith("en-GB", ignoreCase = true) -> "English (UK)"
            voice.localeTag.isNotBlank() -> voice.localeTag
            else -> "Default"
        }
        val maleTag = if (isConfirmedMaleVoice(voice)) "Male" else "Neutral"
        val shortId = voice.name.substringAfterLast("#").take(18)
        return "$localeLabel • $maleTag ($shortId)"
    }
}
