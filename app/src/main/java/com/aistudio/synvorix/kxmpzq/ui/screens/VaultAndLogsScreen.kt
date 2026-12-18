package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.PayoutStatus
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VaultKey
import com.aistudio.synvorix.kxmpzq.model.VoiceKeyStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import com.aistudio.synvorix.kxmpzq.paymentreceiver.AutoPaymentReceiverPanel
import com.aistudio.synvorix.kxmpzq.ui.components.AiStudioKeyInlinePanel
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@Composable
fun VaultAndLogsScreen(
    profile: EmpireProfile?,
    aiKeyStatus: AiKeyStatus,
    aiKeyVerifyState: AiTaskState<String>,
    vaultAddState: AiTaskState<String>,
    vaultKeys: List<VaultKey>,
    payouts: List<PayoutRecord>,
    logs: List<ActivityLog>,
    initialSection: Int = 0,
    sectionRequestKey: Int = 0,
    payoutAccount: PayoutAccountProfile = PayoutAccountProfile(),
    voiceKeyStatus: VoiceKeyStatus = VoiceKeyStatus(),
    youtubeConnectStatus: YouTubeConnectStatus = YouTubeConnectStatus(),
    onVerifyAndSaveAiKey: (String) -> Unit,
    onTestActiveAiKey: () -> Unit,
    onClearAiKey: () -> Unit,
    onSaveElevenLabsKey: (String, String) -> Unit = { _, _ -> },
    onClearElevenLabsKey: () -> Unit = {},
    onSaveGoogleTtsKey: (String) -> Unit = {},
    onClearGoogleTtsKey: () -> Unit = {},
    onSaveYouTubeConnect: (String, String, String, YouTubePrivacy) -> Unit = { _, _, _, _ -> },
    onSaveYouTubeConnectFull: ((
        apiKey: String,
        oauthToken: String,
        channelLabel: String,
        privacy: YouTubePrivacy,
        refreshToken: String,
        clientId: String,
        clientSecret: String
    ) -> Unit)? = null,
    onRefreshYouTubeTokenNow: () -> Unit = {},
    onSetYouTubePrivacy: (YouTubePrivacy) -> Unit = {},
    onClearYouTubeConnect: () -> Unit = {},
    onAddVaultKey: (String, String, String) -> Unit,
    onClearVaultAddState: () -> Unit,
    onDecryptVaultKey: (VaultKey) -> Result<String>,
    onRotateVaultKey: (VaultKey, String) -> Unit,
    onDeleteVaultKey: (VaultKey) -> Unit,
    onSavePayoutAccount: (String, String, PayoutMethod, String, Boolean) -> Unit = { _, _, _, _, _ -> },
    onAddPayout: (String, PayoutMethod, Double, String?) -> Unit,
    onSettlePayout: (PayoutRecord) -> Unit,
    onSelectTheme: (SynvorixThemeId) -> Unit,
    onToggleHourlyAutoTheme: (Boolean) -> Unit,
    backupSnapshot: String? = null,
    onExportBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var selectedSection by remember(initialSection, sectionRequestKey) { mutableIntStateOf(initialSection) }
    val sections = listOf("API Vault", "Payments", "Logs & Audit", "Theme & Backup")

    BackHandler(enabled = selectedSection != 0) {
        selectedSection = 0
    }

    var rotateTarget by remember { mutableStateOf<VaultKey?>(null) }
    var rotateSecret by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sections.forEachIndexed { idx, label ->
                val selected = selectedSection == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.glowPrimary else palette.cardSurface,
                    border = BorderStroke(1.dp, if (selected) palette.glowPrimary else palette.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { selectedSection = idx }
                        .testTag("vault_tab_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> VaultSection(
                aiKeyStatus = aiKeyStatus,
                aiKeyVerifyState = aiKeyVerifyState,
                vaultAddState = vaultAddState,
                vaultKeys = vaultKeys,
                voiceKeyStatus = voiceKeyStatus,
                youtubeConnectStatus = youtubeConnectStatus,
                onVerifyAndSaveAiKey = onVerifyAndSaveAiKey,
                onTestActiveAiKey = onTestActiveAiKey,
                onClearAiKey = onClearAiKey,
                onSaveElevenLabsKey = onSaveElevenLabsKey,
                onClearElevenLabsKey = onClearElevenLabsKey,
                onSaveGoogleTtsKey = onSaveGoogleTtsKey,
                onClearGoogleTtsKey = onClearGoogleTtsKey,
                onSaveYouTubeConnect = onSaveYouTubeConnect,
                onSaveYouTubeConnectFull = onSaveYouTubeConnectFull,
                onRefreshYouTubeTokenNow = onRefreshYouTubeTokenNow,
                onSetYouTubePrivacy = onSetYouTubePrivacy,
                onClearYouTubeConnect = onClearYouTubeConnect,
                onAddKey = onAddVaultKey,
                onClearVaultAddState = onClearVaultAddState,
                onDecryptVaultKey = onDecryptVaultKey,
                onRotateClick = { key ->
                    rotateTarget = key
                    rotateSecret = ""
                },
                onDeleteKey = onDeleteVaultKey
            )
            1 -> PaymentsSection(
                payouts = payouts,
                totalApiCost = profile?.totalApiCostInr ?: 0.0,
                payoutAccount = payoutAccount,
                onSavePayoutAccount = onSavePayoutAccount,
                onAddPayout = onAddPayout,
                onSettlePayout = onSettlePayout
            )
            2 -> LogsAndComplianceSection(logs = logs)
            3 -> SettingsAndBackupSection(
                profile = profile,
                backupPreview = backupSnapshot,
                onSelectTheme = onSelectTheme,
                onToggleHourlyAutoTheme = onToggleHourlyAutoTheme,
                onExportBackup = onExportBackup,
                onRestoreBackup = onRestoreBackup
            )
        }
    }

    rotateTarget?.let { key ->
        AlertDialog(
            onDismissRequest = { rotateTarget = null },
            title = { Text("Rotate ${key.providerName} Key") },
            text = {
                OutlinedTextField(
                    value = rotateSecret,
                    onValueChange = { rotateSecret = it },
                    label = { Text("New API Secret (min 4 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRotateVaultKey(key, rotateSecret)
                        rotateTarget = null
                    },
                    enabled = rotateSecret.trim().length >= 4
                ) {
                    Text("Encrypt & Rotate")
                }
            },
            dismissButton = {
                TextButton(onClick = { rotateTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun VaultSection(
    aiKeyStatus: AiKeyStatus,
    aiKeyVerifyState: AiTaskState<String>,
    vaultAddState: AiTaskState<String>,
    vaultKeys: List<VaultKey>,
    voiceKeyStatus: VoiceKeyStatus,
    youtubeConnectStatus: YouTubeConnectStatus,
    onVerifyAndSaveAiKey: (String) -> Unit,
    onTestActiveAiKey: () -> Unit,
    onClearAiKey: () -> Unit,
    onSaveElevenLabsKey: (String, String) -> Unit,
    onClearElevenLabsKey: () -> Unit,
    onSaveGoogleTtsKey: (String) -> Unit,
    onClearGoogleTtsKey: () -> Unit,
    onSaveYouTubeConnect: (String, String, String, YouTubePrivacy) -> Unit,
    onSaveYouTubeConnectFull: ((String, String, String, YouTubePrivacy, String, String, String) -> Unit)?,
    onRefreshYouTubeTokenNow: () -> Unit,
    onSetYouTubePrivacy: (YouTubePrivacy) -> Unit,
    onClearYouTubeConnect: () -> Unit,
    onAddKey: (String, String, String) -> Unit,
    onClearVaultAddState: () -> Unit,
    onDecryptVaultKey: (VaultKey) -> Result<String>,
    onRotateClick: (VaultKey) -> Unit,
    onDeleteKey: (VaultKey) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var provider by remember { mutableStateOf("") }
    var alias by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var elevenLabsInput by remember { mutableStateOf("") }
    var elevenLabsVoiceIdInput by remember(voiceKeyStatus.elevenLabsVoiceId) { mutableStateOf(voiceKeyStatus.elevenLabsVoiceId) }
    var googleTtsInput by remember { mutableStateOf("") }
    var ytApiKeyInput by remember { mutableStateOf("") }
    var ytOAuthInput by remember { mutableStateOf("") }
    var ytRefreshTokenInput by remember { mutableStateOf("") }
    var ytClientIdInput by remember { mutableStateOf("") }
    var ytClientSecretInput by remember { mutableStateOf("") }
    var ytChannelInput by remember(youtubeConnectStatus.channelLabel) { mutableStateOf(youtubeConnectStatus.channelLabel) }
    var ytPrivacyInput by remember(youtubeConnectStatus.defaultPrivacy) { mutableStateOf(youtubeConnectStatus.defaultPrivacy) }
    val revealedMap = remember { mutableStateMapOf<String, String>() }

    // Clear fields ONLY after verified save succeeds, never blindly on click
    LaunchedEffect(vaultAddState) {
        if (vaultAddState is AiTaskState.Success) {
            provider = ""
            alias = ""
            secret = ""
        }
    }

    val submitVaultKey = {
        if (secret.trim().length >= 4 && vaultAddState !is AiTaskState.Loading) {
            onAddKey(provider, alias, secret)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AiStudioKeyInlinePanel(
                aiKeyStatus = aiKeyStatus,
                verifyState = aiKeyVerifyState,
                onVerifyAndSave = onVerifyAndSaveAiKey,
                onTestActiveKey = onTestActiveAiKey,
                onClearKey = onClearAiKey
            )
        }

        item {
            GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Key, contentDescription = "YouTube Connect", tint = palette.earningGold)
                        Spacer(Modifier.width(8.dp))
                        Text("YouTube Connect (Optional)", style = MaterialTheme.typography.titleLarge)
                    }
                    StatusPill(
                        text = if (youtubeConnectStatus.isUploadReady) "UPLOAD READY" else "LOCAL SAVE",
                        color = if (youtubeConnectStatus.isUploadReady) palette.successGreen else palette.earningGold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Optional: YouTube Data API Key (link analysis ke liye) aur OAuth 2.0 Access Token (youtube.upload scope — direct video upload ke liye). Key na hone par video phone me save hoga aur 'अपलोड के लिए Key डालें' notification aayega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Status: ${youtubeConnectStatus.statusSummary}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (youtubeConnectStatus.isUploadReady) palette.successGreen else palette.glowPrimary
                )
                if (youtubeConnectStatus.lastRefreshStatus.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = youtubeConnectStatus.lastRefreshStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = ytApiKeyInput,
                    onValueChange = { ytApiKeyInput = it.replace("\n", "") },
                    label = {
                        Text(
                            if (youtubeConnectStatus.hasApiKey) "YouTube Data API Key (${youtubeConnectStatus.maskedApiKey})"
                            else "YouTube Data API Key (Optional - AIza...)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("youtube_api_key_input")
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = ytOAuthInput,
                    onValueChange = { ytOAuthInput = it.replace("\n", "") },
                    label = {
                        Text(
                            if (youtubeConnectStatus.hasOAuthToken) "YouTube OAuth Token (${youtubeConnectStatus.maskedOAuthToken})"
                            else "YouTube OAuth 2.0 Access Token (ya29... Optional)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("youtube_oauth_token_input")
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = ytRefreshTokenInput,
                    onValueChange = { ytRefreshTokenInput = it.replace("\n", "") },
                    label = {
                        Text(
                            if (youtubeConnectStatus.hasRefreshToken) "OAuth Refresh Token (${youtubeConnectStatus.maskedRefreshToken})"
                            else "YouTube OAuth Refresh Token (हर घंटे ऑटो-रीफ्रेश के लिए)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("youtube_refresh_token_input")
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ytClientIdInput,
                        onValueChange = { ytClientIdInput = it.replace("\n", "") },
                        label = {
                            Text(
                                if (youtubeConnectStatus.hasOAuthClientConfig) "OAuth Client ID (Saved)"
                                else "OAuth Client ID"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("youtube_client_id_input")
                    )
                    OutlinedTextField(
                        value = ytClientSecretInput,
                        onValueChange = { ytClientSecretInput = it.replace("\n", "") },
                        label = { Text("Client Secret (Optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("youtube_client_secret_input")
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = ytChannelInput,
                    onValueChange = { ytChannelInput = it.replace("\n", "") },
                    label = { Text("Channel Label (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("Default Upload Privacy:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    YouTubePrivacy.entries.forEach { priv ->
                        val selected = ytPrivacyInput == priv
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.glowPrimary else palette.cardSurface,
                            border = BorderStroke(1.dp, if (selected) palette.glowPrimary else palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable {
                                    ytPrivacyInput = priv
                                    onSetYouTubePrivacy(priv)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = priv.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val canSaveYt = ytApiKeyInput.trim().length >= 12 ||
                    ytOAuthInput.trim().length >= 15 ||
                    ytRefreshTokenInput.trim().length >= 15 ||
                    ytClientIdInput.trim().length >= 10
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            if (onSaveYouTubeConnectFull != null) {
                                onSaveYouTubeConnectFull(
                                    ytApiKeyInput,
                                    ytOAuthInput,
                                    ytChannelInput,
                                    ytPrivacyInput,
                                    ytRefreshTokenInput,
                                    ytClientIdInput,
                                    ytClientSecretInput
                                )
                            } else {
                                onSaveYouTubeConnect(ytApiKeyInput, ytOAuthInput, ytChannelInput, ytPrivacyInput)
                            }
                            ytApiKeyInput = ""
                            ytOAuthInput = ""
                            ytRefreshTokenInput = ""
                            ytClientIdInput = ""
                            ytClientSecretInput = ""
                        },
                        enabled = canSaveYt,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_youtube_connect_button")
                    ) {
                        Text("YouTube Connect")
                    }
                    if (youtubeConnectStatus.hasRefreshToken && youtubeConnectStatus.hasOAuthClientConfig) {
                        OutlinedButton(
                            onClick = onRefreshYouTubeTokenNow,
                            modifier = Modifier.height(48.dp).testTag("refresh_youtube_token_button")
                        ) {
                            Text("Refresh")
                        }
                    }
                    if (youtubeConnectStatus.hasApiKey || youtubeConnectStatus.hasOAuthToken || youtubeConnectStatus.hasRefreshToken) {
                        OutlinedButton(
                            onClick = onClearYouTubeConnect,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Disconnect")
                        }
                    }
                }
            }
        }

        item {
            GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = "DJ Voice Keys", tint = palette.glowPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Optional AI Lady DJ Voice Keys", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Optional: Add ElevenLabs or Google Cloud TTS key for Female DJ drops. If empty, Music Studio works normally with Scripts + Free Beat/TTS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Status: ${voiceKeyStatus.activeProviderLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (voiceKeyStatus.hasElevenLabsKey || voiceKeyStatus.hasGoogleTtsKey) palette.successGreen else palette.earningGold
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = elevenLabsInput,
                    onValueChange = { elevenLabsInput = it.replace("\n", "") },
                    label = {
                        Text(
                            if (voiceKeyStatus.hasElevenLabsKey) "ElevenLabs Key (${voiceKeyStatus.maskedElevenLabsKey})"
                            else "ElevenLabs API Key (Optional)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("elevenlabs_key_input")
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = elevenLabsVoiceIdInput,
                    onValueChange = { elevenLabsVoiceIdInput = it.replace("\n", "") },
                    label = { Text("ElevenLabs Female Voice ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSaveElevenLabsKey(elevenLabsInput, elevenLabsVoiceIdInput)
                            elevenLabsInput = ""
                        },
                        enabled = elevenLabsInput.trim().length >= 8,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_elevenlabs_button")
                    ) {
                        Text("Save ElevenLabs")
                    }
                    if (voiceKeyStatus.hasElevenLabsKey) {
                        OutlinedButton(
                            onClick = onClearElevenLabsKey,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Clear")
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = googleTtsInput,
                    onValueChange = { googleTtsInput = it.replace("\n", "") },
                    label = {
                        Text(
                            if (voiceKeyStatus.hasGoogleTtsKey) "Google TTS Key (${voiceKeyStatus.maskedGoogleTtsKey})"
                            else "Google Cloud TTS API Key (Optional)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("google_tts_key_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            onSaveGoogleTtsKey(googleTtsInput)
                            googleTtsInput = ""
                        },
                        enabled = googleTtsInput.trim().length >= 10,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("save_google_tts_button")
                    ) {
                        Text("Save Google TTS")
                    }
                    if (voiceKeyStatus.hasGoogleTtsKey) {
                        OutlinedButton(
                            onClick = onClearGoogleTtsKey,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }

        item {
            GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = "Vault", tint = palette.successGreen)
                    Spacer(Modifier.width(8.dp))
                    Text("AES-256-GCM Platform Keys Vault", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Store Razorpay, YouTube, Stripe, or Google AI Studio keys encrypted on-device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = provider,
                    onValueChange = {
                        provider = it.replace("\n", "")
                        if (vaultAddState !is AiTaskState.Idle) onClearVaultAddState()
                    },
                    label = { Text("Provider (e.g. Google AI Studio, Razorpay, YouTube)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = alias,
                    onValueChange = {
                        alias = it.replace("\n", "")
                        if (vaultAddState !is AiTaskState.Idle) onClearVaultAddState()
                    },
                    label = { Text("Key Alias (e.g. prod_main)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = secret,
                    onValueChange = {
                        secret = it.replace("\n", "")
                        if (vaultAddState !is AiTaskState.Idle) onClearVaultAddState()
                    },
                    label = { Text("Secret Key (encrypted before storage)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitVaultKey() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                                submitVaultKey()
                                true
                            } else false
                        }
                )
                Spacer(Modifier.height(10.dp))
                val canSave = secret.trim().length >= 4 && (
                    secret.trim().startsWith("AIza") ||
                        (provider.trim().length >= 2 && alias.trim().length >= 2)
                    )
                Button(
                    onClick = submitVaultKey,
                    enabled = canSave && vaultAddState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_vault_key_button")
                ) {
                    if (vaultAddState is AiTaskState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Encrypting & Verifying...")
                    } else {
                        Text("Encrypt & Store in Vault")
                    }
                }

                when (vaultAddState) {
                    is AiTaskState.Success -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = vaultAddState.data,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.successGreen
                        )
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = vaultAddState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerRed
                        )
                    }
                    else -> Unit
                }
            }
        }

        if (vaultKeys.isEmpty()) {
            item {
                GlassHudCard {
                    Text(
                        text = "Vault is empty. Add your Google AI Studio or platform API keys above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onCardMuted
                    )
                }
            }
        } else {
            items(vaultKeys, key = { it.id }) { key ->
                val revealed = revealedMap[key.id]
                GlassHudCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${key.providerName} • ${key.keyAlias}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${revealed ?: key.maskedPreview} • Rotation v${key.rotationVersion}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.glowPrimary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (revealed != null) {
                                        revealedMap.remove(key.id)
                                    } else {
                                        revealedMap[key.id] = onDecryptVaultKey(key)
                                            .getOrElse { "Decrypt error: ${it.localizedMessage}" }
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (revealed != null) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (revealed != null) "Hide secret" else "Reveal secret"
                                )
                            }
                            IconButton(
                                onClick = { onRotateClick(key) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Rotate Key")
                            }
                            IconButton(
                                onClick = { onDeleteKey(key) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete Key",
                                    tint = palette.dangerRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentsSection(
    payouts: List<PayoutRecord>,
    totalApiCost: Double,
    payoutAccount: PayoutAccountProfile,
    onSavePayoutAccount: (String, String, PayoutMethod, String, Boolean) -> Unit,
    onAddPayout: (String, PayoutMethod, Double, String?) -> Unit,
    onSettlePayout: (PayoutRecord) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var platform by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(PayoutMethod.UPI) }

    val totalSettled = payouts.filter { it.status == PayoutStatus.SETTLED.name }.sumOf { it.amountInr }
    val totalTaxReserve = payouts.sumOf { it.taxReserveInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PayoutAccountSetupCard(
                payoutAccount = payoutAccount,
                onSavePayoutAccount = onSavePayoutAccount
            )
        }

        item {
            AutoPaymentReceiverPanel()
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GlassHudCard(modifier = Modifier.weight(1f), borderColor = palette.earningGold) {
                    Text("SETTLED", style = MaterialTheme.typography.labelSmall, color = palette.onCardMuted)
                    Text(formatInr(totalSettled), style = MaterialTheme.typography.titleLarge, color = palette.earningGold)
                }
                GlassHudCard(modifier = Modifier.weight(1f), borderColor = palette.glowSecondary) {
                    Text("10% TAX HELPER", style = MaterialTheme.typography.labelSmall, color = palette.onCardMuted)
                    Text(formatInr(totalTaxReserve), style = MaterialTheme.typography.titleLarge, color = palette.glowSecondary)
                }
                GlassHudCard(modifier = Modifier.weight(1f), borderColor = palette.dangerRed.copy(alpha = 0.6f)) {
                    Text("API COST", style = MaterialTheme.typography.labelSmall, color = palette.onCardMuted)
                    Text(formatInr(totalApiCost), style = MaterialTheme.typography.titleLarge, color = palette.dangerRed)
                }
            }
        }

        item {
            GlassHudCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = "Payout", tint = palette.earningGold)
                    Spacer(Modifier.width(8.dp))
                    Text("Log Platform Payout", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = platform,
                    onValueChange = { platform = it },
                    label = { Text("Platform (e.g. YouTube, Gumroad, Fiverr)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (INR)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PayoutMethod.entries) { m ->
                        val sel = m == selectedMethod
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (sel) palette.glowPrimary else palette.cardSurface,
                            border = BorderStroke(1.dp, if (sel) palette.glowPrimary else palette.cardBorder),
                            modifier = Modifier.clickable { selectedMethod = m }
                        ) {
                            Text(
                                text = m.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val parsedAmount = amountStr.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onAddPayout(platform, selectedMethod, parsedAmount, null)
                        platform = ""
                        amountStr = ""
                    },
                    enabled = platform.trim().length >= 2 && parsedAmount > 0.0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("log_payout_button")
                ) {
                    Text("Record Payout + Auto Tax Reserve")
                }
            }
        }

        items(payouts, key = { it.id }) { payout ->
            val settled = payout.status == PayoutStatus.SETTLED.name
            GlassHudCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${payout.platform} (${payout.method})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${formatInr(payout.amountInr)} • Tax Reserve: ${formatInr(payout.taxReserveInr)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.earningGold
                        )
                        if (!payout.referenceNote.isNullOrBlank()) {
                            Text(
                                text = payout.referenceNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onCardMuted
                            )
                        }
                    }
                    if (settled) {
                        StatusPill(text = "SETTLED", color = palette.successGreen)
                    } else {
                        OutlinedButton(
                            onClick = { onSettlePayout(payout) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Mark Settled")
                        }
                    }
                }
            }
        }
    }
}
