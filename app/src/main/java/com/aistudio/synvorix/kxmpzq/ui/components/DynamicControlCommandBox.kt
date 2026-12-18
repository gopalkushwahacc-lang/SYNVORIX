package com.aistudio.synvorix.kxmpzq.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.aistudio.synvorix.kxmpzq.control.DynamicControlResult
import com.aistudio.synvorix.kxmpzq.data.DynamicControlSettings
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController

private val QuickControlCommands = listOf(
    "बैकग्राउंड लाल करो",
    "नीला बैकग्राउंड करो",
    "JARVIS थीम चालू करो",
    "लव थीम लगाओ",
    "आवाज़ तेज़ करो",
    "आवाज़ बंद करो",
    "वैदिक थीम चालू करो",
    "रीसेट करो"
)

@Composable
fun DynamicControlCommandBox(
    language: AppLanguage,
    activeTheme: SynvorixThemeId,
    autoSpeak: Boolean,
    settings: DynamicControlSettings,
    lastResult: DynamicControlResult?,
    voiceController: VoiceController?,
    onExecuteCommand: (String) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current

    var commandText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val startVoiceCapture = remember(voiceController, language) {
        {
            if (voiceController == null) {
                micNotice = "वॉइस कंट्रोलर अभी उपलब्ध नहीं है।"
            } else {
                micNotice = null
                voiceController.startListening(
                    language = language,
                    onPartialOrFinal = { recognized ->
                        commandText = recognized
                    },
                    onError = { err ->
                        isListening = false
                        micNotice = err
                    },
                    onListeningChanged = { active ->
                        isListening = active
                    }
                )
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            micNotice = "माइक अनुमति नहीं मिली। आप कमांड लिखकर भी तुरंत बदलाव कर सकते हैं।"
        }
    }

    val submitCommand = {
        val clean = commandText.trim()
        if (clean.isNotBlank()) {
            micNotice = null
            onExecuteCommand(clean)
        }
    }

    GlassHudCard(
        modifier = modifier.testTag("dynamic_control_card"),
        borderColor = palette.glowPrimary.copy(alpha = 0.65f)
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
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Dynamic In-App Control",
                    tint = palette.glowPrimary
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "🎛️ Dynamic In-App Control",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "रंग, थीम, आवाज़ और सेटिंग्स बिना रीस्टार्ट के तुरंत बदलें (100% ऑफलाइन)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted
                    )
                }
            }

            IconButton(
                onClick = {
                    commandText = ""
                    micNotice = null
                    onResetAll()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dynamic_control_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.RestartAlt,
                    contentDescription = "Reset dynamic theme and voice settings",
                    tint = palette.earningGold
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Live active runtime pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            item {
                val bgLabel = if (settings.customBgLabel.isNotBlank()) {
                    "BG: ${settings.customBgLabel}"
                } else if (settings.useVedicTheme) {
                    "थीम: वैदिक रत्न"
                } else {
                    "थीम: ${activeTheme.titleEn}"
                }
                StatusPill(text = bgLabel, color = palette.glowPrimary)
            }
            item {
                val voiceLabel = if (!autoSpeak) {
                    "🔇 आवाज़ बंद"
                } else {
                    val speed = settings.voiceRateOverride?.let { String.format("%.1fx", it) } ?: "नॉर्मल"
                    "🔊 आवाज़ चालू ($speed)"
                }
                StatusPill(
                    text = voiceLabel,
                    color = if (autoSpeak) palette.successGreen else palette.dangerRed
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = commandText,
            onValueChange = { commandText = it.replace("\n", "") },
            label = { Text("कमांड लिखें (हिंदी / Hinglish / English)") },
            placeholder = { Text("उदा: बैकग्राउंड लाल करो या JARVIS थीम चालू करो") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { submitCommand() }),
            trailingIcon = {
                IconButton(
                    onClick = {
                        if (isListening) {
                            voiceController?.stopListening()
                            isListening = false
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                startVoiceCapture()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dynamic_control_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = if (isListening) "Stop voice command" else "Speak command",
                        tint = if (isListening) palette.dangerRed else palette.glowPrimary
                    )
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { ev ->
                    if (ev.key == Key.Enter || ev.key == Key.NumPadEnter) {
                        if (ev.type == KeyEventType.KeyDown) submitCommand()
                        true
                    } else {
                        false
                    }
                }
                .testTag("dynamic_control_input")
        )

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = submitCommand,
                enabled = commandText.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dynamic_control_apply_button"),
                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary)
            ) {
                Text(
                    text = "तुरंत लागू करें",
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = {
                    commandText = ""
                    micNotice = null
                    onResetAll()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dynamic_control_reset_text_button")
            ) {
                Text("रीसेट")
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quick tap commands
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(QuickControlCommands) { preset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardSurface,
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable {
                            commandText = preset
                            onExecuteCommand(preset)
                        }
                        .testTag("quick_control_chip_${preset.hashCode()}")
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = !micNotice.isNullOrBlank()) {
            Text(
                text = micNotice.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = palette.earningGold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        AnimatedVisibility(visible = lastResult != null) {
            val res = lastResult ?: return@AnimatedVisibility
            val borderCol = if (res.isApplied) palette.successGreen else palette.dangerRed
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = borderCol.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, borderCol.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("dynamic_control_result_box")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (res.isApplied) Icons.Filled.CheckCircle else Icons.Filled.Info,
                        contentDescription = if (res.isApplied) "Applied" else "Runtime limit notice",
                        tint = borderCol,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = res.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
