package com.example.commands

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import com.example.data.DiagnosticLogger
import java.util.Locale

sealed interface LocalCommandOutcome {
    data class Handled(
        val intentType: String,
        val parametersSummary: String,
        val spokenResponse: String
    ) : LocalCommandOutcome

    data object NotMatched : LocalCommandOutcome
}

/**
 * Parses and executes local Android device actions (flashlight, launching installed apps,
 * opening Wi-Fi/Bluetooth/System settings, and setting alarms/timers) before falling back to Gemini.
 */
class LocalCommandProcessor(
    private val context: Context,
    private val logger: DiagnosticLogger
) {
    private var isTorchOn: Boolean = false

    fun tryExecute(rawInput: String): LocalCommandOutcome {
        val cleaned = rawInput.trim()
        val normalized = cleaned.lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return LocalCommandOutcome.NotMatched

        // 1. Flashlight / Torch control
        parseFlashlightCommand(normalized)?.let { return it }

        // 2. Settings shortcuts (Wi-Fi, Bluetooth, Display, Sound, Battery, General Settings)
        parseSettingsCommand(normalized)?.let { return it }

        // 3. Alarm intent
        parseAlarmCommand(cleaned, normalized)?.let { return it }

        // 4. Timer intent
        parseTimerCommand(cleaned, normalized)?.let { return it }

        // 5. Weather forecast intent
        parseWeatherCommand(normalized)?.let { return it }

        // 6. Open installed apps via PackageManager
        parseOpenAppCommand(cleaned, normalized)?.let { return it }

        return LocalCommandOutcome.NotMatched
    }

    private fun parseFlashlightCommand(normalized: String): LocalCommandOutcome? {
        val mentionsFlash = normalized.contains("flashlight") ||
            normalized.contains("torch") ||
            normalized.contains("flash light") ||
            normalized.contains("ಟಾರ್ಚ್")
        if (!mentionsFlash) return null

        val targetState: Boolean = when {
            normalized.contains("off") || normalized.contains("disable") || normalized.contains("stop") -> false
            normalized.contains("on") || normalized.contains("enable") || normalized.contains("start") -> true
            normalized.contains("toggle") || normalized.contains("switch") -> !isTorchOn
            else -> !isTorchOn
        }

        return setFlashlight(targetState)
    }

    private fun setFlashlight(enable: Boolean): LocalCommandOutcome.Handled {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
        if (cameraManager == null) {
            logger.error("CMD", "CameraManager unavailable for flashlight.")
            return LocalCommandOutcome.Handled(
                intentType = "DEVICE_FLASHLIGHT",
                parametersSummary = "target=$enable, status=NO_CAMERA_SERVICE",
                spokenResponse = "Camera service is not available on this device."
            )
        }

        return try {
            val flashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (flashCameraId == null) {
                logger.error("CMD", "No camera with flash hardware found.")
                LocalCommandOutcome.Handled(
                    intentType = "DEVICE_FLASHLIGHT",
                    parametersSummary = "target=$enable, status=NO_FLASH_HARDWARE",
                    spokenResponse = "This device does not have a flashlight available."
                )
            } else {
                cameraManager.setTorchMode(flashCameraId, enable)
                isTorchOn = enable
                val stateLabel = if (enable) "on" else "off"
                logger.intent("CMD", "Flashlight turned $stateLabel (cameraId=$flashCameraId)")
                LocalCommandOutcome.Handled(
                    intentType = "DEVICE_FLASHLIGHT",
                    parametersSummary = "cameraId=$flashCameraId, torch=$enable",
                    spokenResponse = "Flashlight turned $stateLabel."
                )
            }
        } catch (e: Exception) {
            logger.error("CMD", "Flashlight error: ${e.message}")
            LocalCommandOutcome.Handled(
                intentType = "DEVICE_FLASHLIGHT",
                parametersSummary = "target=$enable, error=${e.javaClass.simpleName}",
                spokenResponse = "I could not toggle the flashlight right now."
            )
        }
    }

    private fun parseSettingsCommand(normalized: String): LocalCommandOutcome? {
        val hasActionVerb = normalized.contains("open") ||
            normalized.contains("show") ||
            normalized.contains("turn on") ||
            normalized.contains("turn off") ||
            normalized.contains("enable") ||
            normalized.contains("disable") ||
            normalized.contains("toggle") ||
            normalized.contains("go to") ||
            normalized.contains("settings")

        if (!hasActionVerb) return null

        val (action, label) = when {
            normalized.contains("wi-fi") || normalized.contains("wifi") || normalized.contains("wi fi") ->
                Settings.ACTION_WIFI_SETTINGS to "Wi-Fi settings"
            normalized.contains("bluetooth") ->
                Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth settings"
            normalized.contains("airplane") || normalized.contains("flight mode") ->
                Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane mode settings"
            normalized.contains("display") || normalized.contains("brightness") ->
                Settings.ACTION_DISPLAY_SETTINGS to "Display settings"
            normalized.contains("sound") || normalized.contains("volume") ->
                Settings.ACTION_SOUND_SETTINGS to "Sound settings"
            normalized.contains("battery") ->
                Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery settings"
            normalized.contains("location") || normalized.contains("gps") ->
                Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location settings"
            normalized == "settings" ||
                normalized.contains("open settings") ||
                normalized.contains("device settings") ||
                normalized.contains("system settings") ->
                Settings.ACTION_SETTINGS to "System settings"
            else -> return null
        }

        val launched = launchIntentSafely(Intent(action))
        logger.intent("CMD", "Opened $label ($action), launched=$launched")
        return LocalCommandOutcome.Handled(
            intentType = "DEVICE_SETTINGS",
            parametersSummary = "action=$action, launched=$launched",
            spokenResponse = if (launched) {
                "Opening $label."
            } else {
                "Unable to open $label on this device."
            }
        )
    }

    private fun parseWeatherCommand(normalized: String): LocalCommandOutcome? {
        val isWeatherIntent = normalized == "weather" ||
            normalized == "check weather" ||
            normalized == "check the weather" ||
            normalized == "open weather" ||
            normalized == "show weather" ||
            normalized == "current weather" ||
            normalized == "today's weather" ||
            normalized == "todays weather" ||
            normalized == "weather forecast" ||
            normalized.startsWith("check weather ") ||
            normalized.startsWith("weather in ") ||
            normalized.startsWith("what is the weather") ||
            normalized.startsWith("what's the weather") ||
            normalized.startsWith("whats the weather")

        if (!isWeatherIntent) return null

        val queryText = if (normalized.contains(" in ")) {
            normalized.substringAfter("weather").trim().let { "weather $it" }
        } else {
            "current weather"
        }

        val weatherAppIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory("android.intent.category.APP_WEATHER")
        }
        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, queryText)
        }
        val browserFallbackIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=${Uri.encode(queryText)}")
        )

        val (launched, usedAction) = when {
            launchIntentSafely(weatherAppIntent) -> true to "APP_WEATHER"
            launchIntentSafely(webSearchIntent) -> true to Intent.ACTION_WEB_SEARCH
            launchIntentSafely(browserFallbackIntent) -> true to Intent.ACTION_VIEW
            else -> false to "NONE"
        }

        logger.intent("CMD", "Weather check query='$queryText', action=$usedAction, launched=$launched")
        return LocalCommandOutcome.Handled(
            intentType = "DEVICE_WEATHER",
            parametersSummary = "query='$queryText', action=$usedAction, launched=$launched",
            spokenResponse = if (launched) {
                "Opening weather information."
            } else {
                "Unable to open weather on this device."
            }
        )
    }

    private fun parseAlarmCommand(cleaned: String, normalized: String): LocalCommandOutcome? {
        val isAlarm = (normalized.contains("alarm") && (
            normalized.contains("set") ||
                normalized.contains("create") ||
                normalized.contains("add") ||
                normalized.contains("for") ||
                normalized.contains("at")
            )) || normalized.startsWith("wake me")

        if (!isAlarm) return null

        // Extract time such as "6:30 am", "7 pm", "18:45", "6 30 am"
        val timeRegex = Regex("""\b(\d{1,2})(?:[:.\s](\d{2}))?\s*(a\.?m\.?|p\.?m\.?)?\b""", RegexOption.IGNORE_CASE)
        val match = timeRegex.find(normalized)

        var hour = 7
        var minute = 0
        var parsedTimeLabel = "default time"

        if (match != null) {
            val rawHour = match.groupValues[1].toIntOrNull() ?: 7
            val rawMinute = match.groupValues[2].toIntOrNull() ?: 0
            val amPm = match.groupValues[3].replace(".", "").lowercase(Locale.ROOT)

            hour = when {
                amPm == "pm" && rawHour in 1..11 -> rawHour + 12
                amPm == "am" && rawHour == 12 -> 0
                else -> rawHour.coerceIn(0, 23)
            }
            minute = rawMinute.coerceIn(0, 59)
            parsedTimeLabel = String.format(Locale.US, "%02d:%02d", hour, minute)
        }

        val labelMatch = Regex("""(?:labeled|called|named|for)\s+([a-zA-Z0-9\s]+)$""", RegexOption.IGNORE_CASE)
            .find(cleaned)
        val alarmLabel = labelMatch?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { !it.matches(Regex("""\d.*""")) }
            ?: "Mantu Assistant Alarm"

        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, alarmLabel)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }

        val launched = launchIntentSafely(intent)
        logger.intent("CMD", "Alarm intent time=$parsedTimeLabel, label=$alarmLabel, launched=$launched")
        return LocalCommandOutcome.Handled(
            intentType = "DEVICE_ALARM",
            parametersSummary = "hour=$hour, minute=$minute, label=$alarmLabel, launched=$launched",
            spokenResponse = if (launched) {
                "Setting an alarm for $parsedTimeLabel."
            } else {
                "No clock app was found to set the alarm."
            }
        )
    }

    private fun parseTimerCommand(cleaned: String, normalized: String): LocalCommandOutcome? {
        val isTimer = normalized.contains("timer") || normalized.contains("countdown")
        if (!isTimer) return null

        var totalSeconds = 0
        val hourRegex = Regex("""(\d+)\s*(?:hour|hours|hr|hrs)\b""")
        val minRegex = Regex("""(\d+)\s*(?:minute|minutes|min|mins)\b""")
        val secRegex = Regex("""(\d+)\s*(?:second|seconds|sec|secs)\b""")

        hourRegex.find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            totalSeconds += it * 3600
        }
        minRegex.find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            totalSeconds += it * 60
        }
        secRegex.find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            totalSeconds += it
        }

        // If user just said "timer 5", assume 5 minutes
        if (totalSeconds <= 0) {
            val bareNum = Regex("""\b(\d+)\b""").find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull()
            totalSeconds = if (bareNum != null && bareNum > 0) bareNum * 60 else 60
        }

        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, totalSeconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Mantu Assistant Timer")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }

        val launched = launchIntentSafely(intent)
        val humanDuration = formatDuration(totalSeconds)
        logger.intent("CMD", "Timer intent seconds=$totalSeconds ($humanDuration), launched=$launched")
        return LocalCommandOutcome.Handled(
            intentType = "DEVICE_TIMER",
            parametersSummary = "seconds=$totalSeconds, duration=$humanDuration, launched=$launched",
            spokenResponse = if (launched) {
                "Starting a timer for $humanDuration."
            } else {
                "No clock app was found to start a timer."
            }
        )
    }

    private fun parseOpenAppCommand(cleaned: String, normalized: String): LocalCommandOutcome? {
        val prefixes = listOf(
            "open ",
            "launch ",
            "start ",
            "run ",
            "open the ",
            "launch the "
        )
        val matchedPrefix = prefixes.firstOrNull { normalized.startsWith(it) } ?: return null
        val requestedAppRaw = cleaned.substring(matchedPrefix.length)
            .replace(Regex("""\bapp\b""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (requestedAppRaw.isEmpty()) return null

        val query = requestedAppRaw.lowercase(Locale.ROOT)
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val launchables = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val candidates = launchables.mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
            if (label.isEmpty()) null else Triple(label, label.lowercase(Locale.ROOT), pkg)
        }

        val bestMatch = candidates.firstOrNull { it.second == query }
            ?: candidates.firstOrNull { it.second.startsWith(query) }
            ?: candidates.firstOrNull { it.second.contains(query) }
            ?: candidates.firstOrNull { query.contains(it.second) && it.second.length >= 3 }

        if (bestMatch == null) {
            logger.intent("CMD", "App '$requestedAppRaw' not found among ${candidates.size} installed apps.")
            return LocalCommandOutcome.Handled(
                intentType = "DEVICE_OPEN_APP",
                parametersSummary = "requested='$requestedAppRaw', matched=NONE (scanned=${candidates.size})",
                spokenResponse = "I couldn't find an installed app named $requestedAppRaw."
            )
        }

        val (appLabel, _, packageName) = bestMatch
        val launchIntent = pm.getLaunchIntentForPackage(packageName)
        val launched = launchIntent != null && launchIntentSafely(launchIntent)
        logger.intent("CMD", "Launch app '$appLabel' ($packageName), launched=$launched")
        return LocalCommandOutcome.Handled(
            intentType = "DEVICE_OPEN_APP",
            parametersSummary = "app='$appLabel', package=$packageName, launched=$launched",
            spokenResponse = if (launched) {
                "Opening $appLabel."
            } else {
                "Found $appLabel, but Android prevented launching it right now."
            }
        )
    }

    private fun launchIntentSafely(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            logger.error("CMD", "Intent launch failed (${intent.action}): ${e.message}")
            false
        }
    }

    private fun formatDuration(totalSeconds: Int): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return buildList {
            if (hours > 0) add("$hours ${if (hours == 1) "hour" else "hours"}")
            if (minutes > 0) add("$minutes ${if (minutes == 1) "minute" else "minutes"}")
            if (seconds > 0) add("$seconds ${if (seconds == 1) "second" else "seconds"}")
        }.joinToString(" ").ifEmpty { "$totalSeconds seconds" }
    }
}
