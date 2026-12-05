package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.MessageRole
import com.example.model.ResponseSource
import com.example.model.WakeListenerStatus
import com.example.ui.components.AssistantStatusOrb
import com.example.ui.components.HudBackdrop
import com.example.ui.components.HudPanelCard
import com.example.ui.components.OperatorAvatar
import com.example.ui.components.StatusTelemetryPill
import com.example.ui.components.statusAccentColor
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudCyan
import com.example.ui.theme.HudDeepNavy
import com.example.ui.theme.HudMint
import com.example.ui.theme.HudOnCyan
import com.example.ui.theme.HudPanelElevated
import com.example.ui.theme.HudPanelSurface
import com.example.ui.theme.HudTextMuted
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.viewmodel.AssistantUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AssistantHudScreen(
    uiState: AssistantUiState,
    onSendText: (String) -> Unit,
    onMicClick: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenTechnicalPanel: () -> Unit,
    onPickProfilePhoto: () -> Unit,
    onReplayMessage: (String) -> Unit,
    onDismissNotice: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    HudBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // 1. Futuristic HUD Top Bar
            HudTopBar(
                languageShort = uiState.settings.language.shortLabel,
                onToggleLanguage = onToggleLanguage,
                onOpenTechnicalPanel = onOpenTechnicalPanel
            )

            // 2. Centered adaptive content container
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 14.dp)
            ) {
                // Assistant Profile & Live Telemetry HUD Card
                HudTelemetryHeaderCard(
                    uiState = uiState,
                    onPickProfilePhoto = onPickProfilePhoto,
                    onOpenTechnicalPanel = onOpenTechnicalPanel,
                    onRequestMicPermission = onRequestMicPermission
                )

                // Dismissible status notice bar (permission, settings confirmation, etc.)
                AnimatedVisibility(
                    visible = !uiState.statusNotice.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val notice = uiState.statusNotice.orEmpty()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = HudAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, HudAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = HudTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissNotice,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss notice",
                                    tint = HudAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. Chat History Stream
                if (uiState.messages.isEmpty()) {
                    EmptyHudPromptSuggestions(
                        userName = uiState.settings.effectiveUserName,
                        onSuggestionClick = onSendText,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.messages, key = { it.id }) { message ->
                            ChatMessageBubble(
                                message = message,
                                onReplay = { onReplayMessage(message.text) }
                            )
                        }

                        if (uiState.isThinking) {
                            item(key = "thinking_indicator") {
                                ThinkingMessagePlaceholder()
                            }
                        }
                    }
                }
            }

            // 4. Bottom Text & Voice HUD Control Deck
            HudBottomInputDeck(
                inputText = inputText,
                onInputChange = { inputText = it },
                onSend = {
                    val text = inputText.trim()
                    if (text.isNotEmpty()) {
                        inputText = ""
                        onSendText(text)
                    }
                },
                onQuickAction = onSendText,
                assistantStatus = uiState.assistantStatus,
                hasMicPermission = uiState.hasMicPermission,
                isMuted = uiState.isMuted,
                rmsLevel = uiState.rmsLevel,
                onMicClick = {
                    if (uiState.hasMicPermission) onMicClick() else onRequestMicPermission()
                },
                onStopSpeaking = onStopSpeaking,
                onToggleMute = onToggleMute
            )
        }
    }
}

@Composable
private fun HudTopBar(
    languageShort: String,
    onToggleLanguage: () -> Unit,
    onOpenTechnicalPanel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = HudDeepNavy.copy(alpha = 0.92f),
        border = BorderStroke(0.5.dp, HudBorderSubtle.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = HudTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.app_credit),
                    style = MaterialTheme.typography.labelSmall,
                    color = HudCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick EN / Kannada toggle
            Surface(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleLanguage)
                    .testTag("language_toggle_button"),
                shape = RoundedCornerShape(10.dp),
                color = HudPanelElevated,
                border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = stringResource(R.string.cd_toggle_language),
                        tint = HudCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = languageShort,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HudTextPrimary
                    )
                }
            }

            // Technical Panel button
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenTechnicalPanel)
                    .testTag("technical_panel_button"),
                shape = RoundedCornerShape(10.dp),
                color = HudCyan.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.cd_open_technical_panel),
                        tint = HudCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.technical_panel_button),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = HudCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun HudTelemetryHeaderCard(
    uiState: AssistantUiState,
    onPickProfilePhoto: () -> Unit,
    onOpenTechnicalPanel: () -> Unit,
    onRequestMicPermission: () -> Unit
) {
    val accent = statusAccentColor(uiState.assistantStatus)
    HudPanelCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        accentColor = accent,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Operator Profile Avatar with camera badge
            Box(
                modifier = Modifier.testTag("hud_avatar_button"),
                contentAlignment = Alignment.BottomEnd
            ) {
                OperatorAvatar(
                    customPhotoLocalPath = uiState.settings.customPhotoLocalPath,
                    customPhotoUri = uiState.settings.customPhotoUri,
                    fallbackDrawableId = uiState.fallbackCustomDrawableId,
                    size = 54.dp,
                    accentColor = accent,
                    onClick = onPickProfilePhoto
                )
                Surface(
                    shape = CircleShape,
                    color = HudDeepNavy,
                    border = BorderStroke(1.dp, HudCyan),
                    modifier = Modifier.size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = "Pick photo from gallery",
                            tint = HudCyan,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = uiState.settings.effectiveUserName,
                        style = MaterialTheme.typography.titleMedium,
                        color = HudTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    StatusTelemetryPill(
                        status = uiState.assistantStatus,
                        modifier = Modifier.testTag("assistant_status_badge")
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = uiState.settings.buildStartupGreeting(),
                    style = MaterialTheme.typography.bodySmall,
                    color = HudTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            AssistantStatusOrb(
                status = uiState.assistantStatus,
                rmsLevel = uiState.rmsLevel,
                size = 56.dp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Live Telemetry Status Chips Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                val wakeColor = when (uiState.wakeStatus) {
                    WakeListenerStatus.STANDBY -> HudMint
                    WakeListenerStatus.WAKE_DETECTED, WakeListenerStatus.COMMAND_CAPTURE -> HudCrimson
                    WakeListenerStatus.PAUSED_FOR_TTS -> HudAmber
                    WakeListenerStatus.PERMISSION_REQUIRED -> HudCrimson
                    WakeListenerStatus.DISABLED, WakeListenerStatus.UNAVAILABLE -> HudTextMuted
                }
                TelemetryMiniChip(
                    icon = Icons.Rounded.Hearing,
                    label = "WAKE: ${uiState.wakeStatus.label}",
                    color = wakeColor,
                    onClick = {
                        if (!uiState.hasMicPermission) onRequestMicPermission() else onOpenTechnicalPanel()
                    }
                )
            }

            item {
                val keyConfigured = uiState.settings.apiKeyConfigured
                TelemetryMiniChip(
                    icon = Icons.Rounded.Key,
                    label = if (keyConfigured) "GEMINI: ${uiState.settings.modelName}" else "API KEY: SET IN PANEL",
                    color = if (keyConfigured) HudCyan else HudAmber,
                    onClick = onOpenTechnicalPanel
                )
            }

            item {
                TelemetryMiniChip(
                    icon = Icons.Rounded.GraphicEq,
                    label = "LANG: ${uiState.settings.language.bcp47Tag}",
                    color = HudCyan,
                    onClick = onOpenTechnicalPanel
                )
            }
        }

        // Live wake cue or real-time partial transcription overlay
        val activeTranscriptText = when {
            uiState.partialTranscript.isNotBlank() -> "\"${uiState.partialTranscript}\""
            !uiState.wakeCueBanner.isNullOrBlank() -> uiState.wakeCueBanner
            uiState.assistantStatus == AssistantStatus.LISTENING -> "Listening… Speak your command now"
            else -> null
        }

        AnimatedVisibility(visible = activeTranscriptText != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(10.dp),
                color = HudCrimson.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, HudCrimson.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = HudCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = activeTranscriptText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = HudTextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryMiniChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyHudPromptSuggestions(
    userName: String,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickPrompts = listOf(
        "Turn on flashlight",
        "Open Wi-Fi settings",
        "Set timer for 5 minutes",
        "Open Calculator"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = HudCyan.copy(alpha = 0.7f),
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Say \"Hey Mantu Assistant\" or tap the mic, $userName",
            style = MaterialTheme.typography.titleMedium,
            color = HudTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Try a local device command or ask Gemini anything:",
            style = MaterialTheme.typography.bodySmall,
            color = HudTextSecondary
        )
        Spacer(modifier = Modifier.height(14.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            quickPrompts.forEach { suggestion ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSuggestionClick(suggestion) },
                    shape = RoundedCornerShape(12.dp),
                    color = HudPanelSurface,
                    border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.labelLarge,
                        color = HudCyan,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    onReplay: () -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestampMillis))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) HudCyan.copy(alpha = 0.16f) else HudPanelSurface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) HudCyan.copy(alpha = 0.55f) else HudBorderSubtle
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val badgeColor = when (message.source) {
                        ResponseSource.LOCAL_COMMAND -> HudMint
                        ResponseSource.GEMINI_API -> HudCyan
                        ResponseSource.SYSTEM_GREETING -> HudMint
                        ResponseSource.SYSTEM_INFO -> HudAmber
                    }
                    Text(
                        text = if (isUser) "OPERATOR" else "MANTU • ${message.source.badge}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isUser) HudCyan else badgeColor
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = HudTextMuted
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = HudTextPrimary
                )

                if (!isUser) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = message.intentTag.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = HudTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onReplay,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeUp,
                                contentDescription = stringResource(R.string.cd_replay_message),
                                tint = HudCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingMessagePlaceholder() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = HudAmber.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, HudAmber.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PROCESSING INTENT & GEMINI LINK…",
                    style = MaterialTheme.typography.labelMedium,
                    color = HudAmber
                )
            }
        }
    }
}

private data class QuickActionShortcut(
    val labelResId: Int,
    val command: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accent: Color,
    val testTag: String
)

@Composable
private fun QuickActionChipsRow(
    onQuickAction: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shortcuts = listOf(
        QuickActionShortcut(
            labelResId = R.string.quick_action_set_alarm,
            command = "Set alarm",
            icon = Icons.Rounded.Alarm,
            accent = HudCyan,
            testTag = "quick_action_set_alarm"
        ),
        QuickActionShortcut(
            labelResId = R.string.quick_action_toggle_flashlight,
            command = "Toggle flashlight",
            icon = Icons.Rounded.FlashlightOn,
            accent = HudAmber,
            testTag = "quick_action_toggle_flashlight"
        ),
        QuickActionShortcut(
            labelResId = R.string.quick_action_check_weather,
            command = "Check weather",
            icon = Icons.Rounded.WbSunny,
            accent = HudMint,
            testTag = "quick_action_check_weather"
        ),
        QuickActionShortcut(
            labelResId = R.string.quick_action_system_settings,
            command = "Open system settings",
            icon = Icons.Rounded.Settings,
            accent = HudCyan,
            testTag = "quick_action_system_settings"
        )
    )

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .testTag("quick_actions_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(shortcuts, key = { it.testTag }) { action ->
            val label = stringResource(action.labelResId)
            AssistChip(
                onClick = { onQuickAction(action.command) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = label,
                        tint = action.accent,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(10.dp),
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = HudPanelSurface,
                    labelColor = HudTextPrimary
                ),
                border = BorderStroke(1.dp, action.accent.copy(alpha = 0.48f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(action.testTag)
            )
        }
    }
}

@Composable
private fun HudBottomInputDeck(
    inputText: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onQuickAction: (String) -> Unit,
    assistantStatus: AssistantStatus,
    hasMicPermission: Boolean,
    isMuted: Boolean,
    rmsLevel: Float,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleMute: () -> Unit
) {
    val isListening = assistantStatus == AssistantStatus.LISTENING
    val isSpeaking = assistantStatus == AssistantStatus.SPEAKING

    val micContainerColor by animateColorAsState(
        targetValue = when {
            !hasMicPermission -> HudAmber
            isListening -> HudCrimson
            else -> HudCyan
        },
        animationSpec = tween(220),
        label = "mic_bg"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = HudDeepNavy.copy(alpha = 0.96f),
        border = BorderStroke(0.8.dp, HudBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Action shortcut chips directly above chat input
            QuickActionChipsRow(
                onQuickAction = onQuickAction,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Text input + Send row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.input_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudTextMuted
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HudCyan,
                        unfocusedBorderColor = HudBorderSubtle,
                        cursorColor = HudCyan,
                        focusedTextColor = HudTextPrimary,
                        unfocusedTextColor = HudTextPrimary,
                        focusedContainerColor = HudPanelSurface,
                        unfocusedContainerColor = HudPanelSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_text_input")
                )

                FilledIconButton(
                    onClick = onSend,
                    enabled = inputText.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_message_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = HudCyan,
                        contentColor = HudOnCyan,
                        disabledContainerColor = HudPanelElevated,
                        disabledContentColor = HudTextMuted
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Voice HUD Action Row: Mute/Unmute  —  Prominent Mic  —  Stop Speaking
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Mute / Unmute
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledIconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mute_toggle_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isMuted) HudAmber.copy(alpha = 0.22f) else HudPanelElevated,
                            contentColor = if (isMuted) HudAmber else HudTextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.cd_toggle_mute)
                        )
                    }
                    Text(
                        text = if (isMuted) "UNMUTE" else "MUTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMuted) HudAmber else HudTextSecondary
                    )
                }

                // Prominent Reactive Mic Button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(micContainerColor.copy(alpha = 0.18f + rmsLevel * 0.24f)),
                        contentAlignment = Alignment.Center
                    ) {
                        FilledIconButton(
                            onClick = onMicClick,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("mic_button"),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = micContainerColor,
                                contentColor = if (isListening) HudTextPrimary else HudOnCyan
                            )
                        ) {
                            Icon(
                                imageVector = when {
                                    !hasMicPermission -> Icons.Rounded.MicOff
                                    isListening -> Icons.Rounded.Stop
                                    else -> Icons.Rounded.Mic
                                },
                                contentDescription = stringResource(R.string.cd_mic_button),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = when {
                            !hasMicPermission -> "GRANT MIC"
                            isListening -> "LISTENING"
                            else -> "TAP TO SPEAK"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = micContainerColor
                    )
                }

                // Stop Speaking
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledIconButton(
                        onClick = onStopSpeaking,
                        enabled = isSpeaking,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("stop_speaking_button"),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = HudCrimson.copy(alpha = 0.24f),
                            contentColor = HudCrimson,
                            disabledContainerColor = HudPanelElevated.copy(alpha = 0.55f),
                            disabledContentColor = HudTextMuted
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = stringResource(R.string.cd_stop_speaking)
                        )
                    }
                    Text(
                        text = "STOP TTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSpeaking) HudCrimson else HudTextMuted
                    )
                }
            }
        }
    }
}
