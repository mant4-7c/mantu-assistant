package com.example.data

import com.example.model.DiagnosticLogEntry
import com.example.model.DiagnosticLogLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Thread-safe in-memory ring buffer for live Technical Team Control Panel diagnostic logs.
 */
class DiagnosticLogger(
    private val maxEntries: Int = 150
) {
    private val _logs = MutableStateFlow<List<DiagnosticLogEntry>>(emptyList())
    val logs: StateFlow<List<DiagnosticLogEntry>> = _logs.asStateFlow()

    fun log(level: DiagnosticLogLevel, tag: String, message: String) {
        val entry = DiagnosticLogEntry(
            level = level,
            tag = tag,
            message = message
        )
        _logs.update { current ->
            val updated = current + entry
            if (updated.size > maxEntries) updated.takeLast(maxEntries) else updated
        }
    }

    fun info(tag: String, message: String) = log(DiagnosticLogLevel.INFO, tag, message)
    fun wake(tag: String, message: String) = log(DiagnosticLogLevel.WAKE, tag, message)
    fun intent(tag: String, message: String) = log(DiagnosticLogLevel.INTENT, tag, message)
    fun api(tag: String, message: String) = log(DiagnosticLogLevel.API, tag, message)
    fun tts(tag: String, message: String) = log(DiagnosticLogLevel.TTS, tag, message)
    fun error(tag: String, message: String) = log(DiagnosticLogLevel.ERROR, tag, message)

    fun clear() {
        _logs.value = emptyList()
        info("DIAG", "Diagnostic log buffer cleared.")
    }
}
