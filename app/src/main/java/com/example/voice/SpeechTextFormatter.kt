package com.example.voice

/**
 * Cleans Markdown responses so Android TextToSpeech speaks naturally without
 * reading asterisks, backticks, hashes, or raw code punctuation aloud, and splits
 * long answers into responsive chunks for smooth pause/resume/stop control.
 */
object SpeechTextFormatter {

    fun containsBengali(text: String): Boolean {
        return text.any { ch -> ch in '\u0980'..'\u09FF' }
    }

    fun stripMarkdownForSpeech(rawMarkdown: String): String {
        if (rawMarkdown.isBlank()) return ""
        val hasBn = containsBengali(rawMarkdown)
        val codeReplacement = if (hasBn) {
            " কোড অংশ স্ক্রিনে দেওয়া হয়েছে। "
        } else {
            " Code snippet is shown on screen. "
        }

        var text = rawMarkdown.replace("\r\n", "\n")

        // Replace fenced code blocks first so internal symbols are not spoken literally
        text = text.replace(Regex("```[\\s\\S]*?```"), codeReplacement)
        // Handle an unclosed trailing code fence gracefully
        text = text.replace(Regex("```[\\s\\S]*$"), codeReplacement)

        // Markdown links [label](url) -> label
        text = text.replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")

        // Inline code `expr` -> expr
        text = text.replace(Regex("`([^`]*)`"), "$1")

        // Bold/italic markers **, __, *, _
        text = text.replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
        text = text.replace(Regex("__([^_]+)__"), "$1")
        text = text.replace(Regex("(?<!\\w)\\*([^*\\n]+)\\*(?!\\w)"), "$1")
        text = text.replace(Regex("(?<!\\w)_([^_\\n]+)_(?!\\w)"), "$1")

        // Headings (#, ##, ###) and blockquotes (>)
        text = text.replace(Regex("(?m)^\\s{0,3}#{1,6}\\s+"), "")
        text = text.replace(Regex("(?m)^\\s{0,3}>+\\s?"), "")

        // Horizontal rules
        text = text.replace(Regex("(?m)^\\s*([-*_]){3,}\\s*$"), "")

        // Bullet markers at line start
        text = text.replace(Regex("(?m)^\\s*[-*•]\\s+"), "")

        // Remove stray formatting symbols (*, `, ~, #)
        text = text.replace(Regex("[*`~#]"), "")

        // Turn line breaks into natural speech pauses and collapse whitespace
        text = text.replace(Regex("\\n+"), ". ")
        text = text.replace(Regex("\\s{2,}"), " ").trim()
        return text
    }

    fun splitIntoSpeechChunks(cleanText: String, maxChunkLength: Int = 280): List<String> {
        val normalized = cleanText.trim()
        if (normalized.isEmpty()) return emptyList()
        if (normalized.length <= maxChunkLength) return listOf(normalized)

        // Split on Bengali dari (।), period, exclamation, or question mark
        val sentences = normalized
            .split(Regex("(?<=[।.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        fun flushCurrent() {
            val built = current.toString().trim()
            if (built.isNotEmpty()) {
                chunks.add(built)
            }
            current.clear()
        }

        for (sentence in sentences) {
            if (sentence.length > maxChunkLength) {
                flushCurrent()
                chunks.addAll(splitOversizedSentence(sentence, maxChunkLength))
                continue
            }
            val candidateLen = if (current.isEmpty()) sentence.length else current.length + 1 + sentence.length
            if (candidateLen <= maxChunkLength) {
                if (current.isNotEmpty()) current.append(' ')
                current.append(sentence)
            } else {
                flushCurrent()
                current.append(sentence)
            }
        }
        flushCurrent()

        return chunks
    }

    private fun splitOversizedSentence(sentence: String, maxLen: Int): List<String> {
        val result = mutableListOf<String>()
        var remaining = sentence.trim()
        while (remaining.length > maxLen) {
            val slice = remaining.substring(0, maxLen)
            val breakIdx = listOf(
                slice.lastIndexOf(','),
                slice.lastIndexOf(';'),
                slice.lastIndexOf(' ')
            ).maxOrNull()?.takeIf { it > maxLen / 3 } ?: maxLen
            result.add(remaining.substring(0, breakIdx).trim())
            remaining = remaining.substring(breakIdx).trimStart(',', ';', ' ')
        }
        if (remaining.isNotEmpty()) {
            result.add(remaining)
        }
        return result
    }
}
