package com.example.voice

import java.util.Locale

data class WakeDetectionResult(
    val detected: Boolean,
    val matchedPhrase: String = "",
    val inlineCommand: String = ""
)

/**
 * Case-insensitive wake phrase matcher for "Hey Mantu Assistant" that also tolerates
 * common speech-to-text transcription variations and extracts optional inline commands.
 */
object WakePhraseDetector {

    private val wakePatterns: List<Regex> = listOf(
        Regex("""\b(?:hey|hay|hi|hello|ok|okay)\s+(?:mantu|mantoo|manthu|manto|manju|montu|muntu)(?:'s)?\s+assistant\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:mantu|mantoo|manthu)\s+assistant\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(?:hey|hay|hi)\s+(?:mantu|mantoo|manthu|manto|montu)\b""", RegexOption.IGNORE_CASE),
        Regex("""ಹೇ\s*ಮಂಟು(?:\s*ಅಸಿಸ್ಟೆಂಟ್)?""")
    )

    fun detect(transcript: String): WakeDetectionResult {
        val cleaned = transcript.trim()
        if (cleaned.isEmpty()) return WakeDetectionResult(detected = false)

        for (pattern in wakePatterns) {
            val match = pattern.find(cleaned)
            if (match != null) {
                val remainder = cleaned.substring(match.range.last + 1)
                    .trimStart(',', '.', ':', '-', '?', '!', ' ')
                    .trim()
                return WakeDetectionResult(
                    detected = true,
                    matchedPhrase = match.value.lowercase(Locale.ROOT),
                    inlineCommand = remainder
                )
            }
        }
        return WakeDetectionResult(detected = false)
    }
}
