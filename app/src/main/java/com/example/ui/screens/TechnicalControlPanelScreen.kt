package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AssistantSettings
import com.example.ui.components.HudBackdrop
import com.example.ui.components.HudPanelCard
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudCyan
import com.example.ui.theme.HudDeepNavy
import com.example.ui.theme.HudMint
import com.example.ui.theme.HudOnCyan
import com.example.ui.theme.HudPanelElevated
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.viewmodel.AssistantUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TechnicalControlPanelScreen(
    uiState: AssistantUiState,
    onClose: () -> Unit,
    onUpdateUserName: (String) -> Unit,
    onLogoutSwitchUser: () -> Unit,
    onSetAutoSpeakOnLaunch: (Boolean) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onSaveModelAndInstructions: (String, String) -> Unit,
    onUpdateSpeechRate: (Float) -> Unit,
    onUpdateSpeechPitch: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSetAutoSpeakReplies: (Boolean) -> Unit,
    onSetWakeWordEnabled: (Boolean) -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onClearLogs: () -> Unit,
    onClearChatHistory: () -> Unit,
    onRunTestCommand: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    val settings = uiState.settings
    var nameField by rememberSaveable(settings.userName) { mutableStateOf(settings.effectiveUserName) }
    var apiKeyField by rememberSaveable { mutableStateOf(settings.apiKey) }
    var showApiKey by rememberSaveable { mutableStateOf(false) }
    var modelField by rememberSaveable(settings.modelName) { mutableStateOf(settings.modelName) }
    var instructionsField by rememberSaveable(settings.systemInstructions) {
        mutableStateOf(settings.systemInstructions)
    }

    LaunchedEffect(settings.apiKey) {
        if (apiKeyField.isEmpty() && settings.apiKey.isNotEmpty()) {
            apiKeyField = settings.apiKey
        }
    }

    HudBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = HudDeepNavy.copy(alpha = 0.96f),
                border = BorderStroke(0.8.dp, HudBorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_technical_panel_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_close_panel),
                            tint = HudCyan
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.technical_panel_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = HudTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.app_full_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMint
                        )
                    }
                }
            }

            // Scrollable Control Panel Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // SECTION 1: User Profile & Greeting
                    HudPanelCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = HudCyan
                    ) {
                        PanelSectionHeader(
                            icon = Icons.Rounded.Badge,
                            title = "1. User Profile & Greeting",
                            accent = HudCyan
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = nameField,
                            onValueChange = { if (it.length <= 40) nameField = it },
                            label = { Text("Logged-in User Name") },
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_username_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onUpdateUserName(nameField) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("panel_save_username_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HudCyan,
                                    contentColor = HudOnCyan
                                )
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Name")
                            }

                            OutlinedButton(
                                onClick = onLogoutSwitchUser,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("panel_logout_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HudCrimson.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HudCrimson)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Switch User")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        HudSwitchRow(
                            title = "Auto-speak greeting on launch",
                            subtitle = "\"${settings.buildStartupGreeting()}\"",
                            checked = settings.autoSpeakOnLaunch,
                            onCheckedChange = onSetAutoSpeakOnLaunch,
                            testTag = "panel_auto_greet_switch"
                        )
                    }

                    // SECTION 2: API & Model Config
                    HudPanelCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = HudAmber
                    ) {
                        PanelSectionHeader(
                            icon = Icons.Rounded.Key,
                            title = "2. API & Model Config",
                            accent = HudAmber,
                            trailingBadge = if (settings.apiKeyConfigured) "KEY ENCRYPTED" else "KEY NOT SET",
                            trailingBadgeColor = if (settings.apiKeyConfigured) HudMint else HudCrimson
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = apiKeyField,
                            onValueChange = { apiKeyField = it },
                            label = { Text("Gemini API Key (AndroidKeyStore AES-256)") },
                            placeholder = { Text("Paste your AIza… Gemini API key") },
                            singleLine = true,
                            visualTransformation = if (showApiKey) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showApiKey = !showApiKey }) {
                                    Icon(
                                        imageVector = if (showApiKey) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = "Toggle API key visibility",
                                        tint = HudCyan
                                    )
                                }
                            },
                            colors = hudTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_api_key_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSaveApiKey(apiKeyField) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("panel_save_api_key_button"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HudCyan,
                                    contentColor = HudOnCyan
                                )
                            ) {
                                Text("Save Key")
                            }
                            OutlinedButton(
                                onClick = {
                                    apiKeyField = ""
                                    onSaveApiKey("")
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("panel_clear_api_key_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HudBorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = HudTextSecondary)
                            ) {
                                Text("Clear")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "GEMINI MODEL SELECTOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AssistantSettings.RECOMMENDED_MODELS.forEach { preset ->
                                val selected = modelField.equals(preset, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { modelField = preset },
                                    label = {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HudCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = HudCyan,
                                        containerColor = HudDeepNavy,
                                        labelColor = HudTextSecondary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = modelField,
                            onValueChange = { modelField = it },
                            label = { Text("Model Name (generateContent)") },
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_model_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = instructionsField,
                            onValueChange = { instructionsField = it },
                            label = { Text("Assistant System Instructions") },
                            minLines = 3,
                            maxLines = 5,
                            colors = hudTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("panel_instructions_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = { onSaveModelAndInstructions(modelField, instructionsField) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("panel_save_model_config_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HudAmber,
                                contentColor = HudOnCyan
                            )
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Model & Instructions")
                        }
                    }

                    // SECTION 3: Voice & Audio Tuning
                    HudPanelCard(
                        modifier = Modifier.fillMaxWidth(),
                        accentColor = HudMint
                    ) {
                        PanelSectionHeader(
                            icon = Icons.Rounded.GraphicEq,
                            title = "3. Voice & Audio Tuning",
                            accent = HudMint
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("TTS Speech Rate", style = MaterialTheme.typography.bodyMedium, color = HudTextPrimary)
                            Text(
                                text = String.format(Locale.US, "%.2fx", settings.ttsSpeechRate),
                                style = MaterialTheme.typography.labelMedium,
                                color = HudCyan
                            )
                        }
                        Slider(
                            value = settings.ttsSpeechRate,
                            onValueChange = onUpdateSpeechRate,
                            valueRange = 0.5f..2.0f,
                            steps = 14,
                            colors = SliderDefaults.colors(
                                thumbColor = HudCyan,
                                activeTrackColor = HudCyan,
                                inactiveTrackColor = HudPanelElevated
                            ),
                            modifier = Modifier.testTag("panel_speech_rate_slider")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("TTS Voice Pitch", style = MaterialTheme.typography.bodyMedium, color = HudTextPrimary)
                            Text(
                                text = String.format(Locale.US, "%.2fx", settings.ttsPitch),
                                style = MaterialTheme.typography.labelMedium,
                                color = HudMint
                            )
                        }
                        Slider(
                            value = settings.ttsPitch,
                            onValueChange = onUpdateSpeechPitch,
                            valueRange = 0.5f..2.0f,
                            steps = 14,
                            colors = SliderDefaults.colors(
                                thumbColor = HudMint,
                                activeTrackColor = HudMint,
                                inactiveTrackColor = HudPanelElevated
                            ),
                            modifier = Modifier.testTag("panel_speech_pitch_slider")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedButton(
                            onClick = onTestVoice,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("panel_test_voice_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HudMint.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HudMint)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Voice Output Now")
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "DEFAULT LANGUAGE",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = settings.language == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectLanguage(lang) },
                                    label = {
                                        Text("${lang.shortLabel} (${lang.bcp47Tag})")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("panel_lang_${lang.bcp47Tag}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = HudMint.copy(alpha = 0.22f),
                                        selectedLabelColor = HudMint,
                                        containerColor = HudDeepNavy,
                                        labelColor = HudTextSecondary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        HudSwitchRow(
                            title = "Auto-speak assistant replies",
                            subtitle = "Automatically read Gemini & command replies aloud via TTS",
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = onSetAutoSpeakReplies,
                            testTag = "panel_auto_speak_replies_switch"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        HudSwitchRow(
                            title = "\"Hey Mantu Assistant\" Wake Listener",
                            subtitle = "Continuous foreground listening (auto-pauses while TTS speaks)",
                            checked = settings.wakeWordEnabled,
                            onCheckedChange = onSetWakeWordEnabled,
                            testTag = "panel_wake_word_switch"
                        )
                    }

                    // SECTION 4: Media & Image Controls
                    MediaAndImageControlSection(
                        uiState = uiState,
                        onPickPhoto = onPickPhoto,
                        onClearPhoto = onClearPhoto
                    )

                    // SECTION 5: System Diagnostics & Logs
                    SystemDiagnosticsSection(
                        uiState = uiState,
                        onRequestMicPermission = onRequestMicPermission,
                        onClearLogs = onClearLogs,
                        onClearChatHistory = onClearChatHistory
                    )

                    // SECTION 6: Quick Command Test & Intent Inspector
                    QuickCommandTestSection(
                        uiState = uiState,
                        onRunTestCommand = onRunTestCommand
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun PanelSectionHeader(
    icon: ImageVector,
    title: String,
    accent: Color,
    trailingBadge: String? = null,
    trailingBadgeColor: Color = accent
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = HudTextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (!trailingBadge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = trailingBadgeColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, trailingBadgeColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = trailingBadgeColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
internal fun HudSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = HudTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = HudTextSecondary
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = HudOnCyan,
                checkedTrackColor = HudCyan,
                uncheckedThumbColor = HudTextMuted,
                uncheckedTrackColor = HudDeepNavy
            )
        )
    }
}

@Composable
internal fun hudTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = HudCyan,
    unfocusedBorderColor = HudBorderSubtle,
    focusedLabelColor = HudCyan,
    unfocusedLabelColor = HudTextSecondary,
    cursorColor = HudCyan,
    focusedTextColor = HudTextPrimary,
    unfocusedTextColor = HudTextPrimary,
    focusedContainerColor = HudDeepNavy,
    unfocusedContainerColor = HudDeepNavy
)
