package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DiagnosticLogLevel
import com.example.model.TtsEngineStatus
import com.example.model.WakeListenerStatus
import com.example.ui.components.HudPanelCard
import com.example.ui.components.OperatorAvatar
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudCyan
import com.example.ui.theme.HudDeepNavy
import com.example.ui.theme.HudMint
import com.example.ui.theme.HudObsidian
import com.example.ui.theme.HudOnCyan
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.HudViolet
import com.example.viewmodel.AssistantUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun MediaAndImageControlSection(
    uiState: AssistantUiState,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit
) {
    val settings = uiState.settings
    val hasGalleryPhoto = !settings.customPhotoLocalPath.isNullOrBlank() &&
        File(settings.customPhotoLocalPath).exists() || !settings.customPhotoUri.isNullOrBlank()

    val activeSourceLabel = when {
        hasGalleryPhoto -> "GALLERY PHOTO (PERSISTED)"
        uiState.fallbackCustomDrawableId != null -> "RES/DRAWABLE CUSTOM"
        else -> "DEFAULT VECTOR HUD EMBLEM"
    }

    HudPanelCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = HudViolet
    ) {
        PanelSectionHeader(
            icon = Icons.Rounded.Image,
            title = "4. Media & Image Controls",
            accent = HudViolet,
            trailingBadge = activeSourceLabel,
            trailingBadgeColor = if (hasGalleryPhoto) HudMint else HudCyan
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OperatorAvatar(
                customPhotoLocalPath = settings.customPhotoLocalPath,
                customPhotoUri = settings.customPhotoUri,
                fallbackDrawableId = uiState.fallbackCustomDrawableId,
                size = 64.dp,
                accentColor = HudViolet
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("panel_pick_photo_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HudCyan,
                        contentColor = HudOnCyan
                    )
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Photo from Gallery")
                }

                OutlinedButton(
                    onClick = onClearPhoto,
                    enabled = hasGalleryPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("panel_clear_photo_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, HudBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = HudCrimson,
                        disabledContentColor = HudTextMuted
                    )
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Custom Photo")
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "RES/DRAWABLE ASSET STATUS (SAFE FALLBACK)",
            style = MaterialTheme.typography.labelSmall,
            color = HudTextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = HudDeepNavy,
            border = BorderStroke(1.dp, HudBorderSubtle)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                uiState.drawableAssets.forEach { asset ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (asset.isPresent) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.ErrorOutline
                            },
                            contentDescription = null,
                            tint = if (asset.isPresent) HudMint else HudAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "R.drawable.${asset.resourceName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = HudTextPrimary
                            )
                            Text(
                                text = asset.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = HudTextMuted
                            )
                        }
                        Text(
                            text = if (asset.isPresent) "FOUND" else "FALLBACK",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (asset.isPresent) HudMint else HudAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SystemDiagnosticsSection(
    uiState: AssistantUiState,
    onRequestMicPermission: () -> Unit,
    onClearLogs: () -> Unit,
    onClearChatHistory: () -> Unit
) {
    HudPanelCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = HudCyan
    ) {
        PanelSectionHeader(
            icon = Icons.Rounded.MonitorHeart,
            title = "5. System Diagnostics & Logs",
            accent = HudCyan,
            trailingBadge = "${uiState.diagnosticLogs.size} EVENTS"
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Live Status Matrix
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagnosticTile(
                    label = "MIC PERMISSION",
                    value = if (uiState.hasMicPermission) "GRANTED" else "DENIED",
                    color = if (uiState.hasMicPermission) HudMint else HudCrimson,
                    modifier = Modifier.weight(1f)
                )
                DiagnosticTile(
                    label = "NETWORK",
                    value = uiState.networkState.transportLabel,
                    color = if (uiState.networkState.isConnected) HudMint else HudCrimson,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagnosticTile(
                    label = "GEMINI API KEY",
                    value = if (uiState.settings.apiKeyConfigured) "CONFIGURED" else "NOT SET",
                    color = if (uiState.settings.apiKeyConfigured) HudMint else HudAmber,
                    modifier = Modifier.weight(1f)
                )
                val ttsColor = when (uiState.ttsStatus) {
                    TtsEngineStatus.READY, TtsEngineStatus.SPEAKING -> HudMint
                    TtsEngineStatus.MUTED, TtsEngineStatus.INITIALIZING -> HudAmber
                    TtsEngineStatus.ERROR -> HudCrimson
                }
                DiagnosticTile(
                    label = "TTS ENGINE",
                    value = uiState.ttsStatus.label,
                    color = ttsColor,
                    modifier = Modifier.weight(1f)
                )
            }

            val wakeColor = when (uiState.wakeStatus) {
                WakeListenerStatus.STANDBY, WakeListenerStatus.COMMAND_CAPTURE, WakeListenerStatus.WAKE_DETECTED -> HudMint
                WakeListenerStatus.PAUSED_FOR_TTS -> HudAmber
                WakeListenerStatus.PERMISSION_REQUIRED, WakeListenerStatus.UNAVAILABLE -> HudCrimson
                WakeListenerStatus.DISABLED -> HudTextMuted
            }
            DiagnosticTile(
                label = "WAKE LISTENER (\"HEY MANTU ASSISTANT\")",
                value = uiState.wakeStatus.label,
                color = wakeColor,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!uiState.hasMicPermission) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onRequestMicPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("panel_grant_mic_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudCrimson,
                    contentColor = HudTextPrimary
                )
            ) {
                Text("Grant Microphone Permission")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "LIVE DIAGNOSTIC EVENT LOG",
                style = MaterialTheme.typography.labelSmall,
                color = HudTextSecondary
            )
            Row {
                TextButton(onClick = onClearChatHistory) {
                    Text("Clear Chat", style = MaterialTheme.typography.labelMedium, color = HudAmber)
                }
                TextButton(
                    onClick = onClearLogs,
                    modifier = Modifier.testTag("panel_clear_logs_button")
                ) {
                    Text("Clear Logs", style = MaterialTheme.typography.labelMedium, color = HudCyan)
                }
            }
        }

        // Scrollable Console Log Window
        val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 140.dp, max = 230.dp),
            shape = RoundedCornerShape(10.dp),
            color = HudObsidian,
            border = BorderStroke(1.dp, HudBorderSubtle)
        ) {
            val logScroll = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(logScroll)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (uiState.diagnosticLogs.isEmpty()) {
                    Text(
                        text = "No diagnostic events logged yet.",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudTextMuted
                    )
                } else {
                    uiState.diagnosticLogs.asReversed().forEach { entry ->
                        val levelColor = when (entry.level) {
                            DiagnosticLogLevel.INFO -> HudCyan
                            DiagnosticLogLevel.WAKE -> HudMint
                            DiagnosticLogLevel.INTENT -> HudViolet
                            DiagnosticLogLevel.API -> HudAmber
                            DiagnosticLogLevel.TTS -> HudMint
                            DiagnosticLogLevel.ERROR -> HudCrimson
                        }
                        val ts = timeFormatter.format(Date(entry.timestampMillis))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "[$ts] ",
                                style = MaterialTheme.typography.labelSmall,
                                color = HudTextMuted
                            )
                            Text(
                                text = "${entry.level.code}/${entry.tag}: ",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = levelColor
                            )
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = HudTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = HudDeepNavy,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HudTextMuted
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickCommandTestSection(
    uiState: AssistantUiState,
    onRunTestCommand: (String) -> Unit
) {
    var testInput by rememberSaveable { mutableStateOf("") }
    val quickTests = listOf(
        "Turn on flashlight",
        "Turn off flashlight",
        "Open Wi-Fi settings",
        "Open Bluetooth settings",
        "Set timer for 2 minutes",
        "Set alarm for 7:00 am",
        "Open Calculator",
        "Give a 1-sentence greeting"
    )

    HudPanelCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = HudMint
    ) {
        PanelSectionHeader(
            icon = Icons.Rounded.Terminal,
            title = "6. Quick Command Test & Inspector",
            accent = HudMint
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            quickTests.forEach { cmd ->
                AssistChip(
                    onClick = { onRunTestCommand(cmd) },
                    label = { Text(cmd, style = MaterialTheme.typography.labelMedium) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = HudDeepNavy,
                        labelColor = HudCyan
                    ),
                    border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.35f))
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = testInput,
                onValueChange = { testInput = it },
                placeholder = { Text("Enter custom test command…") },
                singleLine = true,
                colors = hudTextFieldColors(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("panel_quick_test_input")
            )
            Button(
                onClick = {
                    val trimmed = testInput.trim()
                    if (trimmed.isNotEmpty()) {
                        onRunTestCommand(trimmed)
                    }
                },
                enabled = testInput.isNotBlank(),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("panel_run_test_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HudMint,
                    contentColor = HudOnCyan
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Run")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Last Parsed Intent & Response Inspector
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = HudObsidian,
            border = BorderStroke(1.dp, HudBorderSubtle)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = HudAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LAST PARSED INTENT & RESPONSE INSPECTOR",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = HudAmber
                    )
                }

                HorizontalDivider(color = HudBorderSubtle)

                val report = uiState.lastIntentReport
                if (report == null) {
                    Text(
                        text = "No command executed yet. Tap any preset above or run a custom test.",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudTextMuted
                    )
                } else {
                    InspectorRow("INPUT", report.inputText, HudTextPrimary)
                    InspectorRow("INTENT", report.intentType, HudCyan)
                    InspectorRow("SOURCE", "${report.source.badge} (${report.latencyMs} ms)", HudMint)
                    InspectorRow("PARAMS", report.parametersSummary, HudTextSecondary)
                    InspectorRow("RESPONSE", report.responsePreview, HudTextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HudDeepNavy, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Credits: Mantu Assistant (Developed by Mantu) • Native Android Compose HUD",
                style = MaterialTheme.typography.labelSmall,
                color = HudTextSecondary
            )
        }
    }
}

@Composable
private fun InspectorRow(
    key: String,
    value: String,
    valueColor: Color
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$key: ",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = HudTextMuted,
            modifier = Modifier.width(74.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}
