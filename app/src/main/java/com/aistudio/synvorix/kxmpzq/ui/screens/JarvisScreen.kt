package com.aistudio.synvorix.kxmpzq.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisExecutionRecord
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisServiceStatus
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import com.aistudio.synvorix.kxmpzq.ui.components.ApexLiveClockPill
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.PulsingStatusDot
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils

private data class JarvisQuickPreset(
    val tag: String,
    val label: String,
    val command: String
)

private val JarvisPresets = listOf(
    JarvisQuickPreset("jarvis_preset_youtube", "YouTube खोलो", "YouTube खोलो AI automation income"),
    JarvisQuickPreset("jarvis_preset_fiverr", "Fiverr बिड ड्राफ्ट", "Fiverr पर Android Compose App की बिड करो"),
    JarvisQuickPreset("jarvis_preset_blog", "ब्लॉग पोस्ट ड्राफ्ट", "ब्लॉग पर AI freelancing पोस्ट डालो"),
    JarvisQuickPreset("jarvis_preset_search", "Google सर्च", "सर्च करो trending digital products 2026"),
    JarvisQuickPreset("jarvis_preset_heal", "System Self-Heal", "सिस्टम चेक और ठीक करो")
)

@Composable
fun JarvisScreen(
    language: AppLanguage,
    records: List<JarvisExecutionRecord>,
    isRunning: Boolean,
    serviceStatus: JarvisServiceStatus,
    latestDraft: Pair<String, String>?,
    pendingUrl: String?,
    voiceController: VoiceController,
    onRunJarvisCommand: (command: String, autoLaunchExternal: Boolean) -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopyDraft: (title: String, body: String) -> Unit,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalSynvorixPalette.current
    var commandInput by rememberSaveable { mutableStateOf("") }
    var autoLaunchExternal by rememberSaveable { mutableStateOf(true) }
    var isListening by rememberSaveable { mutableStateOf(false) }
    var micNotice by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRunAfterNotifPerm by rememberSaveable { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val cmd = pendingRunAfterNotifPerm
        pendingRunAfterNotifPerm = null
        if (cmd != null) {
            onRunJarvisCommand(cmd, autoLaunchExternal)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micNotice = "सुन रहा हूँ... बोलिए क्या काम करना है?"
            voiceController.startListening(
                language = language,
                onPartialOrFinal = { recognized -> commandInput = recognized },
                onError = { err -> micNotice = err },
                onListeningChanged = { listening -> isListening = listening }
            )
        } else {
            micNotice = "Mic अनुमति नहीं मिली — आप टाइप करके या नीचे के बटन से भी JARVIS चला सकते हैं।"
        }
    }

    fun executeCommandSafely(cmd: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SynvorixNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingRunAfterNotifPerm = cmd
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onRunJarvisCommand(cmd, autoLaunchExternal)
        }
    }

    fun toggleVoiceInput() {
        if (isListening) {
            voiceController.stopListening()
            isListening = false
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micNotice = "सुन रहा हूँ... बोलिए क्या काम करना है?"
            voiceController.startListening(
                language = language,
                onPartialOrFinal = { recognized -> commandInput = recognized },
                onError = { err -> micNotice = err },
                onListeningChanged = { listening -> isListening = listening }
            )
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassHudCard(borderColor = if (isRunning || serviceStatus.isRunning) palette.successGreen else palette.glowPrimary) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RecordVoiceOver,
                            contentDescription = "JARVIS Safe Automation",
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "JARVIS VOICE & AUTO",
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.glowPrimary
                            )
                            Text(
                                text = "Safe Earning Assistant • Foreground Service",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        text = if (isRunning || serviceStatus.isRunning) "BG LIVE" else "SAFE READY",
                        color = if (isRunning || serviceStatus.isRunning) palette.successGreen else palette.glowPrimary
                    )
                }

                Spacer(Modifier.height(6.dp))
                ApexLiveClockPill(language = language)
                Spacer(Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isRunning || serviceStatus.isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.successGreen
                        )
                    } else {
                        PulsingStatusDot(color = palette.successGreen)
                    }
                    Text(
                        text = serviceStatus.progressNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Open Website / App",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "ON: ड्राफ्ट कॉपी करके सुरक्षित ब्राउज़र खुद खोले (कोई ऑटो-क्लिक बॉट नहीं)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoLaunchExternal,
                        onCheckedChange = { autoLaunchExternal = it },
                        modifier = Modifier.testTag("jarvis_auto_launch_switch")
                    )
                }

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.cardSurface.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sachai & Play Policy: Accessibility Service se dusre apps (Fiverr/YouTube/Bank) ke andar auto-click aur runtime package install Google Play Policy se blocked hai. JARVIS aapke bolne par AI Proposal/Blog/SEO Clipboard me copy karke app/website safely kholta hai aur Terminal Self-Heal + Background Service chalata hai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "SAFE EARNING PRESETS",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.glowPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(JarvisPresets) { preset ->
                        OutlinedButton(
                            onClick = {
                                commandInput = preset.command
                                executeCommandSafely(preset.command)
                            },
                            enabled = !isRunning,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(preset.tag)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Build,
                                contentDescription = preset.label,
                                modifier = Modifier.size(16.dp),
                                tint = palette.glowPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(preset.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            GlassHudCard {
                Text(
                    text = "VOICE / TEXT COMMAND",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.glowPrimary
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = { commandInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jarvis_command_input"),
                    placeholder = {
                        Text("बोलें या लिखें: YouTube खोलो, Fiverr पर बिड करो, ब्लॉग पोस्ट...")
                    },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (!isRunning) executeCommandSafely(commandInput)
                        }
                    )
                )

                if (!micNotice.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = micNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { toggleVoiceInput() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isListening) palette.dangerRed else palette.glowPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("jarvis_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (isListening) "Stop Mic" else "Speak Command",
                            tint = if (isListening) palette.dangerRed else palette.glowPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isListening) "Stop" else "Speak")
                    }

                    Button(
                        onClick = { executeCommandSafely(commandInput) },
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.glowPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("jarvis_run_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Run JARVIS",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRunning) "Working..." else "Run JARVIS")
                    }

                    OutlinedButton(
                        onClick = onClearHistory,
                        enabled = !isRunning && records.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("jarvis_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear JARVIS History"
                        )
                    }
                }
            }
        }

        if (latestDraft != null || !pendingUrl.isNullOrBlank()) {
            item {
                GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.7f)) {
                    Text(
                        text = "READY-TO-PASTE WORKSPACE",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.earningGold
                    )
                    if (latestDraft != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = latestDraft.first,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = latestDraft.second.take(360),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (latestDraft != null) {
                            OutlinedButton(
                                onClick = { onCopyDraft(latestDraft.first, latestDraft.second) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("jarvis_copy_draft_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Draft", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Draft")
                            }
                        }
                        if (!pendingUrl.isNullOrBlank()) {
                            Button(
                                onClick = { onOpenUrl(pendingUrl) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("jarvis_open_url_button")
                            ) {
                                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open Website", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Open & Paste")
                            }
                        }
                    }
                }
            }
        }

        items(records, key = { it.id }) { rec ->
            val accent = if (rec.isWarning || !rec.isSuccess) palette.dangerRed else palette.successGreen
            GlassHudCard(borderColor = accent.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (rec.isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = rec.categoryLabel,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = rec.categoryLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                    StatusPill(
                        text = ApexDateTimeUtils.normalizeLegacyTimeLabel(rec.timeLabel),
                        color = accent
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Command: ${rec.commandText}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.glowPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = rec.statusSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
