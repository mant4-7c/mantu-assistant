package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantSettings
import com.example.model.AssistantStatus
import com.example.ui.components.AssistantStatusOrb
import com.example.ui.components.HudBackdrop
import com.example.ui.components.HudPanelCard
import com.example.ui.theme.HudBorderSubtle
import com.example.ui.theme.HudCyan
import com.example.ui.theme.HudDeepNavy
import com.example.ui.theme.HudMint
import com.example.ui.theme.HudOnCyan
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary

@Composable
fun LoginScreen(
    onInitializeWithName: (String) -> Unit,
    onSkipUseDefault: () -> Unit
) {
    var nameInput by rememberSaveable { mutableStateOf("") }
    val previewName = nameInput.trim().ifEmpty { AssistantSettings.DEFAULT_USER_NAME }

    HudBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header Emblem + Title + Developer Credit
                AssistantStatusOrb(
                    status = AssistantStatus.IDLE,
                    rmsLevel = 0.2f,
                    size = 96.dp
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HudCyan.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, HudCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = HudCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.login_headline),
                                style = MaterialTheme.typography.labelMedium,
                                color = HudCyan
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall,
                        color = HudTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(R.string.app_credit),
                        style = MaterialTheme.typography.titleSmall,
                        color = HudMint,
                        textAlign = TextAlign.Center
                    )
                }

                // Futuristic Operator Setup Card
                HudPanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = HudCyan,
                    contentPadding = 20.dp
                ) {
                    Text(
                        text = "Operator Profile Setup",
                        style = MaterialTheme.typography.titleLarge,
                        color = HudTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.login_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudTextSecondary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 40) nameInput = it },
                        label = { Text(stringResource(R.string.login_name_label)) },
                        placeholder = { Text(stringResource(R.string.login_name_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Badge,
                                contentDescription = null,
                                tint = HudCyan
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onInitializeWithName(nameInput) }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = HudCyan,
                            unfocusedBorderColor = HudBorderSubtle,
                            focusedLabelColor = HudCyan,
                            unfocusedLabelColor = HudTextSecondary,
                            cursorColor = HudCyan,
                            focusedTextColor = HudTextPrimary,
                            unfocusedTextColor = HudTextPrimary,
                            focusedContainerColor = HudDeepNavy,
                            unfocusedContainerColor = HudDeepNavy
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_name_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live Greeting Preview
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = HudMint.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, HudMint.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = HudMint,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "STARTUP VOICE GREETING PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudMint
                                )
                                Text(
                                    text = "\"Hey $previewName, your assistant is ready\"",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = HudTextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = { onInitializeWithName(nameInput) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_initialize_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HudCyan,
                            contentColor = HudOnCyan
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.login_initialize_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = onSkipUseDefault,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_skip_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HudBorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = HudTextSecondary
                        )
                    ) {
                        Text(
                            text = "${stringResource(R.string.login_skip_cta)} (Mantu)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Text(
                    text = "Wake phrase: \"Hey Mantu Assistant\"  •  English (en-IN) & Kannada (kn-IN)",
                    style = MaterialTheme.typography.labelSmall,
                    color = HudTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
