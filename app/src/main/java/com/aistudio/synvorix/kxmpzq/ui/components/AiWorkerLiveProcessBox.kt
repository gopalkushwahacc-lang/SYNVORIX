package com.aistudio.synvorix.kxmpzq.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AriaChatTurn
import com.aistudio.synvorix.kxmpzq.aiworker.AriaConversationEngine
import com.aistudio.synvorix.kxmpzq.aiworker.FreelanceLaunchKit
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerLiveStatus
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerNodeState
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val KIT_PREF_NAME = "alex_freelance_launch_kit"

private fun readSavedLaunchKit(context: Context): FreelanceLaunchKit? {
    val prefs = context.applicationContext.getSharedPreferences(KIT_PREF_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString("latest_kit", null) ?: return null
    return runCatching {
        val o = JSONObject(raw)
        FreelanceLaunchKit(
            platform = o.optString("platform", "Fiverr"),
            niche = o.optString("niche", ""),
            signupUrl = o.optString("signupUrl", "https://www.fiverr.com/join"),
            profileBio = o.optString("profileBio", ""),
            gigTitle = o.optString("gigTitle", ""),
            packagesAndPricing = o.optString("packagesAndPricing", ""),
            firstOrderPitch = o.optString("firstOrderPitch", ""),
            generatedAtMillis = o.optLong("generatedAtMillis", 0L)
        )
    }.getOrNull()
}

private fun persistLaunchKit(context: Context, kit: FreelanceLaunchKit) {
    val prefs = context.applicationContext.getSharedPreferences(KIT_PREF_NAME, Context.MODE_PRIVATE)
    val obj = JSONObject().apply {
        put("platform", kit.platform)
        put("niche", kit.niche)
        put("signupUrl", kit.signupUrl)
        put("profileBio", kit.profileBio)
        put("gigTitle", kit.gigTitle)
        put("packagesAndPricing", kit.packagesAndPricing)
        put("firstOrderPitch", kit.firstOrderPitch)
        put("generatedAtMillis", kit.generatedAtMillis)
    }
    prefs.edit().putString("latest_kit", obj.toString()).apply()
}

/**
 * Unified grand "AI LIVE COMMAND CENTER" box replacing all smaller scanning boxes:
 * 1. ARIA Animated Female AI Commander Avatar (Lip-Sync, Bluetooth Headset, Blue Glasses, Studio Lighting).
 * 2. Wake-Word ("ARIA") Voice Activation + Human-Like Conversation Engine.
 * 3. Live Browser, Typing & Scanning Activity Tracker + 20 AI Workers Grid.
 * 4. Non-Stop Auto-Loop starting immediately on app launch.
 * 5. Voice-Synced Studio Lighting & 2-Minute Non-Repeating Scanning Backdrop.
 * 6. Zero Dummy Money (₹0.00 until real verified payouts arrive).
 * 7. Integrated Auto-QA Gate & Fiverr/Upwork First-Order Launch Kit + 1-Tap Signup.
 */
@Composable
fun AiWorkerLiveProcessBox(
    realVerifiedEarningsInr: Double,
    totalApiCostInr: Double,
    masterOn: Boolean,
    autoSpeakEnabled: Boolean,
    voiceController: VoiceController?,
    onToggleMaster: (Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onOpenWorkerNetworkDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val networkEngine = remember(context) { AIWorkerNetworkEngine.getInstance(context) }
    val ariaEngine = remember(context) { AriaConversationEngine(context) }
    val networkSnapshot by networkEngine.snapshot.collectAsStateWithLifecycle()

    val fallbackSpeakingFlow = remember { MutableStateFlow(false) }
    val isSpeaking by (voiceController?.isSpeakingFlow ?: fallbackSpeakingFlow).collectAsStateWithLifecycle()

    var voiceEnabled by rememberSaveable { mutableStateOf(autoSpeakEnabled) }
    var wakeWordEnabled by rememberSaveable { mutableStateOf(false) }
    var isListeningNow by remember { mutableStateOf(false) }
    var isPushToTalkMode by remember { mutableStateOf(false) }
    var lastSpokenAtMs by remember { mutableLongStateOf(0L) }
    var lastNarrationHandled by remember { mutableStateOf("") }
    var ariaDialogueLine by remember { mutableStateOf(networkSnapshot.activeNarrationLine) }
    var chatInput by rememberSaveable { mutableStateOf("") }
    var isSendingChat by remember { mutableStateOf(false) }
    var chatHistory by remember { mutableStateOf<List<AriaChatTurn>>(emptyList()) }

    var handRaisedActive by rememberSaveable { mutableStateOf(false) }
    var isGeneratingKit by remember { mutableStateOf(false) }
    var showLaunchKitPanel by rememberSaveable { mutableStateOf(true) }
    var kitPlatform by rememberSaveable { mutableStateOf("Fiverr") }
    var kitNiche by rememberSaveable { mutableStateOf("YouTube Video Editing, Shorts Scripts & AI Thumbnails") }
    var launchKit by remember { mutableStateOf(readSavedLaunchKit(context)) }

    fun handleAriaUtterance(input: String, requireWakeWord: Boolean, showUserTurn: Boolean = true) {
        if (isSendingChat) return
        scope.launch {
            isSendingChat = true
            val reply = ariaEngine.processUserMessage(input, requireWakeWord = requireWakeWord)
            isSendingChat = false
            if (!reply.ignored && reply.spokenReply.isNotBlank()) {
                ariaDialogueLine = reply.spokenReply
                if (showUserTurn) {
                    chatHistory = (chatHistory +
                        AriaChatTurn(speaker = "You", message = input.trim()) +
                        AriaChatTurn(speaker = "Ria", message = reply.spokenReply)).takeLast(6)
                } else {
                    chatHistory = (chatHistory + AriaChatTurn(speaker = "Ria", message = reply.spokenReply)).takeLast(6)
                }
                if (voiceEnabled) {
                    lastSpokenAtMs = System.currentTimeMillis()
                    voiceController?.speak(reply.spokenReply, AppLanguage.EN, CompanionMode.FRIENDLY)
                }
                if (reply.actionNote.isNotBlank()) {
                    onNotify("Ria: ${reply.actionNote}")
                }
            }
        }
    }

    fun startSingleListenCycle(requireWakeWord: Boolean) {
        if (voiceController == null) {
            onNotify("Voice recognition engine unavailable.")
            return
        }
        isPushToTalkMode = !requireWakeWord
        voiceController.startListening(
            language = AppLanguage.EN,
            onPartialOrFinal = { spoken ->
                if (!isListeningNow && spoken.isNotBlank()) {
                    handleAriaUtterance(spoken, requireWakeWord = requireWakeWord)
                }
            },
            onError = { errMsg ->
                isListeningNow = false
                if (!requireWakeWord) {
                    onNotify(errMsg)
                }
            },
            onListeningChanged = { listening ->
                isListeningNow = listening
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (isPushToTalkMode) {
                startSingleListenCycle(requireWakeWord = false)
            } else {
                wakeWordEnabled = true
                onNotify("🎙️ Wake word 'Ria / ARIA' activated! Say 'Ria, what are you doing?'")
            }
        } else {
            wakeWordEnabled = false
            onNotify("Microphone permission denied. Type in Ria chat box anytime.")
        }
    }

    // Immediate non-stop startup + continuous 15-second autonomous loop on APK install
    LaunchedEffect(masterOn) {
        if (!masterOn) return@LaunchedEffect
        networkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = false)
        while (isActive && masterOn) {
            delay(15_000L)
            networkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = false)
        }
    }

    // Sync ARIA dialogue line with live worker cycle and speak naturally
    LaunchedEffect(networkSnapshot.narrationNonce, voiceEnabled, masterOn) {
        val line = networkSnapshot.activeNarrationLine
        if (line != lastNarrationHandled) {
            lastNarrationHandled = line
            ariaDialogueLine = line
            if (voiceEnabled && masterOn) {
                val now = System.currentTimeMillis()
                if (now - lastSpokenAtMs >= 12_000L) {
                    lastSpokenAtMs = now
                    voiceController?.speak(line, AppLanguage.EN, CompanionMode.FRIENDLY)
                }
            }
        }
    }

    // Continuous Wake-Word listener loop ("ARIA") — pauses automatically while ARIA is speaking
    LaunchedEffect(wakeWordEnabled, isSpeaking) {
        if (!wakeWordEnabled) {
            voiceController?.stopListening()
            isListeningNow = false
            return@LaunchedEffect
        }
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            wakeWordEnabled = false
            return@LaunchedEffect
        }
        if (isSpeaking) {
            voiceController?.stopListening()
            isListeningNow = false
            return@LaunchedEffect
        }
        while (isActive && wakeWordEnabled && !isSpeaking) {
            if (!isListeningNow) {
                delay(700L)
                if (wakeWordEnabled && !isSpeaking && !isListeningNow) {
                    startSingleListenCycle(requireWakeWord = true)
                }
            }
            delay(2500L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceController?.stopListening()
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0D0D0D),
        border = BorderStroke(
            1.75.dp,
            Brush.linearGradient(
                listOf(
                    Color(0xFFFF5722),
                    Color(0xFF00E5FF),
                    Color(0xFFFFD700)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_worker_live_process_box")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Silent 5-Minute Control Room Rotating Backdrop (5 futuristic scenes + optional studio_scene_1..5 MP4)
            ControlRoom5MinBackdrop(
                modifier = Modifier.matchParentSize(),
                isSpeaking = isSpeaking
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Grand Header + Real Verified Balance (Zero Dummy Money) + Master Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PulsingStatusDot(
                                color = if (masterOn) palette.successGreen else palette.dangerRed
                            )
                            Text(
                                text = "⚡ AI LIVE COMMAND CENTER",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFF5722),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formatInr(realVerifiedEarningsInr),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (realVerifiedEarningsInr > 0.0) palette.successGreen else palette.earningGold
                            )
                            Text(
                                text = "Verified Only • API: ${formatInr(totalApiCostInr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBDBDBD),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Switch(
                            checked = masterOn,
                            onCheckedChange = onToggleMaster,
                            modifier = Modifier.testTag("master_automation_switch")
                        )
                        Text(
                            text = if (masterOn) "24/7 NEVER-STOP" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (masterOn) palette.successGreen else palette.dangerRed,
                            fontSize = 9.sp
                        )
                    }
                }

                // 2. Ria / ARIA YouTube-Style Cinematic Stage (Media3 ExoPlayer MP4 Loop, Hologram & Voice Chat)
                AriaYoutubeCinemaStage(
                    narrationLine = ariaDialogueLine,
                    isSpeaking = isSpeaking,
                    voiceEnabled = voiceEnabled,
                    wakeWordEnabled = wakeWordEnabled,
                    isListeningNow = isListeningNow,
                    handRaisedActive = handRaisedActive,
                    chatInput = chatInput,
                    isSendingChat = isSendingChat,
                    chatHistory = chatHistory,
                    liveBrowserActions = networkSnapshot.liveBrowserActions,
                    onChatInputChange = { chatInput = it },
                    onSubmitChat = { msg ->
                        chatInput = ""
                        handleAriaUtterance(msg, requireWakeWord = false, showUserTurn = true)
                    },
                    onToggleVoiceOutput = {
                        voiceEnabled = !voiceEnabled
                        if (!voiceEnabled) {
                            voiceController?.stopSpeaking()
                        } else {
                            voiceController?.speak(ariaDialogueLine, AppLanguage.EN, CompanionMode.FRIENDLY)
                        }
                    },
                    onToggleWakeWord = {
                        if (wakeWordEnabled) {
                            wakeWordEnabled = false
                            voiceController?.stopListening()
                            onNotify("Wake word 'ARIA' paused.")
                        } else {
                            val hasMic = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasMic) {
                                isPushToTalkMode = false
                                wakeWordEnabled = true
                                onNotify("🎙️ Say 'ARIA' anytime to talk to her!")
                            } else {
                                isPushToTalkMode = false
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onPushToTalk = {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasMic) {
                            startSingleListenCycle(requireWakeWord = false)
                        } else {
                            isPushToTalkMode = true
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onToggleHandRaised = {
                        handRaisedActive = !handRaisedActive
                        onNotify(if (handRaisedActive) "✋ ARIA Hand-Raised Hologram Control Activated!" else "Hologram screen minimized.")
                    }
                )

                // 3. Live Browser, Typing & Scanning Activity Tracker
                LiveBrowserActivityPanel(actions = networkSnapshot.liveBrowserActions)

                // 3. Live 20-AI-Worker Process Screen (5-Stage Pipeline + Auto Run + 2-Column Grid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "⚡ LIVE ${networkSnapshot.nodes.size.coerceAtLeast(20)} AI WORKERS PROCESS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (networkSnapshot.failedTasksCount > 0 || networkSnapshot.autoRetriedCount > 0) {
                            Text(
                                text = "🔄 Failed: ${networkSnapshot.failedTasksCount} | Auto-Retried: ${networkSnapshot.autoRetriedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF59E0B),
                                fontSize = 10.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val updated = networkEngine.triggerAutoRunAll(context)
                                    if (voiceEnabled) {
                                        voiceController?.speak(
                                            "Auto run pipeline active across all 20 workers.",
                                            AppLanguage.EN,
                                            CompanionMode.FRIENDLY
                                        )
                                    }
                                    onNotify("⚡ Auto Run 20-Worker Pipeline: ${updated.lastSummary}")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00E5FF),
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_box_auto_run_all_btn")
                        ) {
                            Text("⚡ Auto Run", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val updated = networkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = true)
                                    if (voiceEnabled) {
                                        voiceController?.speak(
                                            updated.activeNarrationLine,
                                            AppLanguage.EN,
                                            CompanionMode.FRIENDLY
                                        )
                                    }
                                    onNotify("⚡ Next task activated: ${updated.activeNarrationLine}")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF5722)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("live_box_next_cycle_btn")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFFF5722), modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Next Task", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (networkSnapshot.pipelineStages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        networkSnapshot.pipelineStages.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF141820),
                                border = BorderStroke(
                                    1.dp,
                                    if (st.workingWorkers > 0) palette.successGreen.copy(alpha = 0.55f)
                                    else Color(0xFF00E5FF).copy(alpha = 0.35f)
                                )
                            ) {
                                Text(
                                    text = "${st.stage.stepNumber}. ${st.stage.label} (${st.workingWorkers}/${st.totalWorkers})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (st.workingWorkers > 0) palette.successGreen else Color(0xFFE0E0E0),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    networkSnapshot.nodes.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { node ->
                                WorkerMiniProcessTile(
                                    node = node,
                                    isFocused = node.workerIndex == networkSnapshot.activeFocusWorkerIndex,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 4. Active Earning Systems Strip (All Systems Running Non-Stop)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xB312141A),
                    border = BorderStroke(1.dp, Color(0xFF2B2B2B)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🔄 ACTIVE EARNING SYSTEMS (${networkSnapshot.activeEarningSystems.size} NON-STOP)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.successGreen
                            )
                            OutlinedButton(
                                onClick = onOpenWorkerNetworkDashboard,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Full Mesh", fontSize = 10.sp, color = Color.White)
                            }
                        }
                        networkSnapshot.activeEarningSystems.chunked(2).forEach { sysPair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sysPair.forEach { sys ->
                                    Surface(
                                        color = Color(0xFF191C24),
                                        border = BorderStroke(1.dp, palette.successGreen.copy(alpha = 0.35f)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.successGreen)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = sys.systemName,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = sys.workerLabel,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFF9E9E9E),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Connected Auto-QA Gate + AI First-Order Launch Kit & 1-Tap Signup
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xCC12161E),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.VerifiedUser,
                                        contentDescription = "Auto-QA Gate",
                                        tint = palette.successGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "🛡️ AUTO-QA GATE & LAUNCH KIT",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF00E5FF)
                                    )
                                }
                                Text(
                                    text = networkSnapshot.latestQaSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.successGreen,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        val res = networkEngine.runAutoQaPassOnLatestTask()
                                        onNotify(res)
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("live_box_auto_qa_btn")
                            ) {
                                Text("Run QA", fontSize = 11.sp, color = palette.successGreen, fontWeight = FontWeight.Bold)
                            }
                        }

                        AnimatedVisibility(visible = showLaunchKitPanel) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Fiverr", "Upwork").forEach { plat ->
                                        val active = kitPlatform == plat
                                        OutlinedButton(
                                            onClick = { kitPlatform = plat },
                                            border = BorderStroke(
                                                1.dp,
                                                if (active) Color(0xFFFF5722) else Color(0xFF2B2B2B)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = plat,
                                                color = if (active) Color(0xFFFF5722) else Color.White,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = kitNiche,
                                    onValueChange = { kitNiche = it },
                                    label = { Text("Service Niche (Fiverr / Upwork)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            if (isGeneratingKit) return@Button
                                            isGeneratingKit = true
                                            scope.launch {
                                                val kit = withContext(Dispatchers.IO) {
                                                    AIWorkerEngine(context).generateFreelanceLaunchKit(kitPlatform, kitNiche)
                                                }
                                                persistLaunchKit(context, kit)
                                                launchKit = kit
                                                isGeneratingKit = false
                                                onNotify("✨ ${kit.platform} Profile, Gig & Pitch ready! Signup kholkar OTP/KYC karein.")
                                            }
                                        },
                                        enabled = !isGeneratingKit,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("live_box_generate_kit_btn")
                                    ) {
                                        Text(
                                            text = if (isGeneratingKit) "Generating..." else "✨ Generate Gig & Pitch",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val url = if (kitPlatform == "Upwork") {
                                                "https://www.upwork.com/nx/signup/"
                                            } else {
                                                "https://www.fiverr.com/join"
                                            }
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("live_box_open_signup_btn")
                                    ) {
                                        Text("🌐 $kitPlatform Signup", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                                launchKit?.let { kit ->
                                    Surface(
                                        color = Color(0xFF0A0C10),
                                        border = BorderStroke(1.dp, Color(0xFF2B2B2B)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Text(
                                                text = "${kit.platform}: ${kit.gigTitle}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.earningGold
                                            )
                                            Text(
                                                text = "Bio: ${kit.profileBio}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFFE0E0E0),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Pitch: ${kit.firstOrderPitch}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.successGreen,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val all = "${kit.gigTitle}\n\n${kit.profileBio}\n\n${kit.packagesAndPricing}\n\nPitch:\n${kit.firstOrderPitch}"
                                                        clipboard.setText(AnnotatedString(all))
                                                        onNotify("Full ${kit.platform} Kit copied!")
                                                    },
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Text("Copy Kit", fontSize = 11.sp, color = Color.White)
                                                }
                                                Button(
                                                    onClick = {
                                                        val share = Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, kit.firstOrderPitch)
                                                        }
                                                        runCatching {
                                                            context.startActivity(Intent.createChooser(share, "Share First-Order Pitch"))
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF), contentColor = Color.Black),
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) {
                                                    Text("Share Pitch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkerMiniProcessTile(
    node: WorkerNodeState,
    isFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val statusColor = when (node.status) {
        WorkerLiveStatus.WORKING -> Color(0xFF22C55E)
        WorkerLiveStatus.ONLINE -> Color(0xFF00E5FF)
        WorkerLiveStatus.ALERTING -> Color(0xFFF59E0B)
        WorkerLiveStatus.OFFLINE -> Color(0xFFEF4444)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isFocused) Color(0xFF1F1612) else Color(0xFF13151B),
        border = BorderStroke(
            width = if (isFocused) 1.5.dp else 1.dp,
            color = if (isFocused) Color(0xFFFF5722) else statusColor.copy(alpha = 0.4f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = "W${node.workerIndex} ${node.codename}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = node.status.label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            Text(
                text = node.currentTaskTitle,
                fontSize = 9.sp,
                color = Color(0xFFBDBDBD),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
