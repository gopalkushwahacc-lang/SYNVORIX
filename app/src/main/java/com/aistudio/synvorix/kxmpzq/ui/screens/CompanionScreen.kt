package com.aistudio.synvorix.kxmpzq.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.ChatMessage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.LanguagePillRow
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController

@Composable
fun CompanionScreen(
    profile: EmpireProfile?,
    aiKeyStatus: AiKeyStatus,
    messages: List<ChatMessage>,
    streamingReply: String?,
    chatError: String?,
    autoSpeak: Boolean,
    voiceController: VoiceController,
    onOpenKeySetup: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSelectMode: (CompanionMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val palette = LocalSynvorixPalette.current
    val selectedMode = CompanionMode.fromRaw(profile?.companionMode ?: CompanionMode.FRIENDLY.name)
    val language = AppLanguage.fromRaw(profile?.language ?: AppLanguage.HINGLISH.name)
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatusMessage by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val sendCurrentMessage = {
        val toSend = inputText.trim()
        if (toSend.isNotBlank() && streamingReply == null) {
            inputText = ""
            onSendMessage(toSend)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(
                language = language,
                onPartialOrFinal = { recognized -> inputText = recognized },
                onError = { msg -> voiceStatusMessage = msg },
                onListeningChanged = { listening -> isListening = listening }
            )
        } else {
            voiceStatusMessage = "Mic permission denied. You can still type commands or enable Mic in Settings."
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header + Voice Mute Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SYNVORIX VOICE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Gen-Z Friend • ${selectedMode.emoji} ${selectedMode.titleHi}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.glowPrimary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LanguagePillRow(selected = language, onSelect = onSelectLanguage)
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        val next = !autoSpeak
                        onToggleAutoSpeak(next)
                        if (!next) voiceController.stopSpeaking()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (autoSpeak) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = if (autoSpeak) "Mute Voice" else "Enable Voice",
                        tint = if (autoSpeak) palette.glowPrimary else palette.onCardMuted
                    )
                }
            }
        }

        if (!aiKeyStatus.hasKey) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onOpenKeySetup,
                border = BorderStroke(1.dp, palette.successGreen.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("companion_auto_ai_banner")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto AI Active", tint = palette.successGreen)
                Spacer(Modifier.width(8.dp))
                Text("⚡ Auto-AI Chat Ready • Optional: Custom Key", color = palette.successGreen)
            }
        }

        Spacer(Modifier.height(8.dp))

        // 6 Conversation Modes
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CompanionMode.entries) { mode ->
                val active = mode == selectedMode
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) palette.glowSecondary.copy(alpha = 0.24f) else palette.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (active) palette.glowSecondary else palette.cardBorder
                    ),
                    modifier = Modifier.clickable { onSelectMode(mode) }
                ) {
                    Text(
                        text = "${mode.emoji} ${if (language == AppLanguage.EN) mode.titleEn else mode.titleHi}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) palette.glowSecondary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Instant "OK & Execute" Action Chips
        val quickPrompts = listOf(
            "काम करो (Run Work)",
            "ResearchAI से नए तरीके खोजो",
            "Love theme लगाओ",
            "Hacker theme लगाओ",
            "Evolve yourself"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(quickPrompts) { chip ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glowPrimary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { onSendMessage(chip) }
                ) {
                    Text(
                        text = chip,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Chat Feed
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    GlassHudCard(
                        modifier = Modifier.widthIn(max = 310.dp),
                        borderColor = if (msg.isUser) palette.glowSecondary.copy(alpha = 0.6f) else palette.glowPrimary.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (msg.isUser) "YOU" else "SYNVORIX ${msg.mode.emoji}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (msg.isUser) palette.glowSecondary else palette.glowPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (msg.detectedMood.isNotBlank()) {
                                Text(
                                    text = msg.detectedMood,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onCardMuted
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!msg.executedCommand.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            StatusPill(
                                text = msg.executedCommand,
                                color = palette.successGreen
                            )
                        }
                    }
                }
            }

            if (streamingReply != null) {
                item(key = "streaming_bubble") {
                    GlassHudCard(
                        modifier = Modifier.widthIn(max = 310.dp),
                        borderColor = palette.glowPrimary
                    ) {
                        Text(
                            text = "SYNVORIX • Live...",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.glowPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = streamingReply.ifBlank { "Thinking..." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (!chatError.isNullOrBlank()) {
            Text(
                text = chatError,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.dangerRed,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .clickable { onOpenKeySetup() }
            )
        }
        if (!voiceStatusMessage.isNullOrBlank()) {
            Text(
                text = voiceStatusMessage!!,
                style = MaterialTheme.typography.labelMedium,
                color = palette.earningGold,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }

        // Input Bar + Mic + Send
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    voiceStatusMessage = null
                    if (isListening) {
                        voiceController.stopListening()
                        isListening = false
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            voiceController.startListening(
                                language = language,
                                onPartialOrFinal = { recognized -> inputText = recognized },
                                onError = { msg -> voiceStatusMessage = msg },
                                onListeningChanged = { listening -> isListening = listening }
                            )
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (isListening) palette.dangerRed else palette.cardSurface,
                    contentColor = if (isListening) MaterialTheme.colorScheme.onError else palette.glowPrimary
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("companion_mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isListening) "Stop Listening" else "Speak Command"
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it.replace("\n", "") },
                placeholder = { Text("Bol boss, kya karna hai? (Hindi / English)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                            sendCurrentMessage()
                            true
                        } else false
                    }
                    .testTag("companion_chat_input")
            )

            IconButton(
                onClick = sendCurrentMessage,
                enabled = inputText.isNotBlank() && streamingReply == null,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = palette.glowPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("companion_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Message"
                )
            }
        }
    }
}
