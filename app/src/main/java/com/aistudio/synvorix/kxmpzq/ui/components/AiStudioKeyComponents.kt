package com.aistudio.synvorix.kxmpzq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@Composable
fun AiStudioKeyBannerCard(
    aiKeyStatus: AiKeyStatus,
    onOpenKeySetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val customKey = aiKeyStatus.hasKey
    val borderColor = if (customKey) palette.successGreen.copy(alpha = 0.65f) else palette.glowPrimary.copy(alpha = 0.65f)

    GlassHudCard(
        modifier = modifier,
        borderColor = borderColor,
        onClick = onOpenKeySetup
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (customKey) Icons.Filled.CheckCircle else Icons.Filled.Key,
                    contentDescription = "SYNVORIX AI Engine Status",
                    tint = if (customKey) palette.successGreen else palette.glowPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (customKey) {
                            "Custom AI Studio Key Active (${aiKeyStatus.activeModel})"
                        } else {
                            "⚡ Auto-AI Engine Ready (Firebase AI)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (customKey) palette.successGreen else palette.glowPrimary
                    )
                    Text(
                        text = if (customKey) {
                            "Key: ${aiKeyStatus.maskedKey} • Tap to test or switch"
                        } else {
                            "Zero-key Gemini AI active • Optional: tap to add custom AI Studio key"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onCardMuted
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            StatusPill(
                text = if (customKey) "KEY LIVE" else "AUTO LIVE",
                color = palette.successGreen
            )
        }
    }
}

@Composable
fun AiStudioKeyInlinePanel(
    aiKeyStatus: AiKeyStatus,
    verifyState: AiTaskState<String>,
    onVerifyAndSave: (String) -> Unit,
    onTestActiveKey: () -> Unit,
    onClearKey: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var revealText by rememberSaveable { mutableStateOf(false) }

    val submitKey = {
        val trimmed = apiKeyInput.trim()
        if (trimmed.isNotBlank() && verifyState !is AiTaskState.Loading) {
            keyboardController?.hide()
            onVerifyAndSave(trimmed)
        }
    }

    GlassHudCard(
        modifier = modifier,
        borderColor = if (aiKeyStatus.hasKey) palette.successGreen.copy(alpha = 0.7f) else palette.glowPrimary
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = "Google AI Studio Key",
                    tint = if (aiKeyStatus.hasKey) palette.successGreen else palette.glowPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Google AI Studio API Key",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            StatusPill(
                text = if (aiKeyStatus.hasKey) "LIVE" else "SETUP",
                color = if (aiKeyStatus.hasKey) palette.successGreen else palette.earningGold
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = if (aiKeyStatus.hasKey) {
                "Connected Key: ${aiKeyStatus.maskedKey} • Model: ${aiKeyStatus.activeModel}"
            } else {
                "Paste your Google AI Studio key (starts with AIza...) and press Enter or Verify."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (aiKeyStatus.hasKey) palette.successGreen else palette.onCardMuted
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = apiKeyInput,
            onValueChange = { apiKeyInput = it.replace("\n", "").replace("\r", "") },
            label = { Text("Google AI Studio API Key (AIza...)") },
            placeholder = { Text("Paste AIzaSy... key here") },
            singleLine = true,
            visualTransformation = if (revealText) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { revealText = !revealText }) {
                    Icon(
                        imageVector = if (revealText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (revealText) "Hide key" else "Show key"
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submitKey() }
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { event ->
                    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                        if (event.type == KeyEventType.KeyDown) {
                            submitKey()
                        }
                        true
                    } else {
                        false
                    }
                }
                .testTag("ai_studio_key_input")
        )

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = submitKey,
            enabled = apiKeyInput.trim().isNotEmpty() && verifyState !is AiTaskState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("verify_ai_studio_key_button")
        ) {
            if (verifyState is AiTaskState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text("Verifying with Google AI Studio...")
            } else {
                Text(if (aiKeyStatus.hasKey) "Update & Verify AI Key" else "Verify & Activate SYNVORIX AI")
            }
        }

        if (aiKeyStatus.hasKey) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTestActiveKey,
                    enabled = verifyState !is AiTaskState.Loading,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Test Active Key")
                }
                OutlinedButton(
                    onClick = onClearKey,
                    enabled = verifyState !is AiTaskState.Loading,
                    border = BorderStroke(1.dp, palette.dangerRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Remove Key", color = palette.dangerRed)
                }
            }
        }

        when (verifyState) {
            is AiTaskState.Success -> {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.successGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.successGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Verified! Model active: ${verifyState.data}. All SYNVORIX AI agents & Voice are ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.successGreen,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is AiTaskState.Error -> {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.dangerRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.dangerRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = verifyState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.dangerRed,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            else -> Unit
        }
    }
}

@Composable
fun AiStudioKeySetupDialog(
    aiKeyStatus: AiKeyStatus,
    verifyState: AiTaskState<String>,
    onVerifyAndSave: (String) -> Unit,
    onTestActiveKey: () -> Unit,
    onClearKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var apiKeyInput by rememberSaveable { mutableStateOf("") }
    var revealText by rememberSaveable { mutableStateOf(false) }

    val submitKey = {
        val trimmed = apiKeyInput.trim()
        if (trimmed.isNotBlank() && verifyState !is AiTaskState.Loading) {
            keyboardController?.hide()
            onVerifyAndSave(trimmed)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Key, contentDescription = "AI Key", tint = palette.glowPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Google AI Studio Key")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (aiKeyStatus.hasKey) {
                        "Current active key: ${aiKeyStatus.maskedKey} (${aiKeyStatus.activeModel}). Paste a new key below to replace it."
                    } else {
                        "Apni Google AI Studio API key (AIza...) paste karein aur Enter ya Verify dabayein. Key aapke device par AES-256 se encrypted rahegi."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it.replace("\n", "").replace("\r", "") },
                    label = { Text("Paste AI Studio Key (AIza...)") },
                    singleLine = true,
                    visualTransformation = if (revealText) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealText = !revealText }) {
                            Icon(
                                imageVector = if (revealText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (revealText) "Hide key" else "Show key"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitKey() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
                                if (event.type == KeyEventType.KeyDown) {
                                    submitKey()
                                }
                                true
                            } else {
                                false
                            }
                        }
                        .testTag("dialog_ai_studio_key_input")
                )

                when (verifyState) {
                    is AiTaskState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Verifying key with Google AI Studio...")
                        }
                    }
                    is AiTaskState.Success -> {
                        Text(
                            text = "Connected (${verifyState.data})!",
                            color = palette.successGreen,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is AiTaskState.Error -> {
                        Text(
                            text = verifyState.message,
                            color = palette.dangerRed,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    else -> Unit
                }

                if (aiKeyStatus.hasKey) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onTestActiveKey, enabled = verifyState !is AiTaskState.Loading) {
                            Text("Test Active")
                        }
                        TextButton(onClick = onClearKey, enabled = verifyState !is AiTaskState.Loading) {
                            Text("Remove", color = palette.dangerRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = submitKey,
                enabled = apiKeyInput.trim().isNotEmpty() && verifyState !is AiTaskState.Loading,
                modifier = Modifier.testTag("dialog_verify_key_button")
            ) {
                Text("Verify & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
