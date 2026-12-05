package com.example

import android.Manifest
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.HudBackdrop
import com.example.ui.screens.AssistantHudScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.TechnicalControlPanelScreen
import com.example.ui.theme.HudCyan
import com.example.ui.theme.MantuAssistantTheme
import com.example.viewmodel.AssistantViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            MantuAssistantTheme {
                MantuAssistantRoot()
            }
        }
    }
}

private enum class AppScreenState {
    LOADING,
    LOGIN,
    ASSISTANT_HUD,
    TECHNICAL_PANEL
}

@Composable
private fun MantuAssistantRoot(
    viewModel: AssistantViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var askedPermissionAfterLogin by rememberSaveable { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        viewModel.onCustomPhotoSelected(uri)
    }

    val launchGalleryPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Pause SpeechRecognizer when backgrounded; resume cleanly when returning to foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForeground()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Request RECORD_AUDIO once after operator completes login if not yet granted
    LaunchedEffect(uiState.isSettingsLoaded, uiState.settings.isLoggedIn, uiState.hasMicPermission) {
        if (uiState.isSettingsLoaded && uiState.settings.isLoggedIn &&
            !uiState.hasMicPermission && !askedPermissionAfterLogin
        ) {
            askedPermissionAfterLogin = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val currentScreen = when {
        !uiState.isSettingsLoaded -> AppScreenState.LOADING
        !uiState.settings.isLoggedIn -> AppScreenState.LOGIN
        uiState.isTechnicalPanelOpen -> AppScreenState.TECHNICAL_PANEL
        else -> AppScreenState.ASSISTANT_HUD
    }

    Crossfade(
        targetState = currentScreen,
        label = "mantu_screen_transition"
    ) { screen ->
        when (screen) {
            AppScreenState.LOADING -> {
                HudBackdrop {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = HudCyan)
                    }
                }
            }

            AppScreenState.LOGIN -> {
                LoginScreen(
                    onInitializeWithName = viewModel::completeLogin,
                    onSkipUseDefault = viewModel::skipLoginUseDefault
                )
            }

            AppScreenState.ASSISTANT_HUD -> {
                AssistantHudScreen(
                    uiState = uiState,
                    onSendText = { text -> viewModel.submitUserInput(text, fromVoice = false) },
                    onMicClick = viewModel::onMicButtonPressed,
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onStopSpeaking = viewModel::stopSpeaking,
                    onToggleMute = viewModel::toggleMute,
                    onToggleLanguage = viewModel::toggleLanguageQuick,
                    onOpenTechnicalPanel = viewModel::openTechnicalPanel,
                    onPickProfilePhoto = launchGalleryPicker,
                    onReplayMessage = viewModel::speakMessageAgain,
                    onDismissNotice = viewModel::dismissStatusNotice
                )
            }

            AppScreenState.TECHNICAL_PANEL -> {
                TechnicalControlPanelScreen(
                    uiState = uiState,
                    onClose = viewModel::closeTechnicalPanel,
                    onUpdateUserName = viewModel::updateUserName,
                    onLogoutSwitchUser = viewModel::logoutAndSwitchUser,
                    onSetAutoSpeakOnLaunch = viewModel::setAutoSpeakOnLaunch,
                    onSaveApiKey = viewModel::saveApiKey,
                    onSaveModelAndInstructions = viewModel::saveModelAndInstructions,
                    onUpdateSpeechRate = viewModel::updateSpeechRate,
                    onUpdateSpeechPitch = viewModel::updateSpeechPitch,
                    onTestVoice = viewModel::testVoicePlayback,
                    onSelectLanguage = viewModel::setLanguage,
                    onSetAutoSpeakReplies = viewModel::setAutoSpeakReplies,
                    onSetWakeWordEnabled = viewModel::setWakeWordEnabled,
                    onPickPhoto = launchGalleryPicker,
                    onClearPhoto = viewModel::clearCustomPhoto,
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onClearLogs = viewModel::clearDiagnosticLogs,
                    onClearChatHistory = viewModel::clearChatHistory,
                    onRunTestCommand = { cmd -> viewModel.submitUserInput(cmd, fromVoice = false) }
                )
            }
        }
    }
}
