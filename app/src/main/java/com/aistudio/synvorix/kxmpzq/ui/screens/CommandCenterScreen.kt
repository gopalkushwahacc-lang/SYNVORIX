package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerDatabase
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerRepository
import com.aistudio.synvorix.kxmpzq.health.AppStartupSelfTest
import com.aistudio.synvorix.kxmpzq.protocol500.Protocol500SwarmEngine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import com.aistudio.synvorix.kxmpzq.control.DynamicControlResult
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.data.DynamicControlSettings
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.AutopilotStatus
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import android.net.Uri
import com.aistudio.synvorix.kxmpzq.model.LiveWorkStep
import com.aistudio.synvorix.kxmpzq.model.LogCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.SelfDevEvolution
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.ui.components.AiStudioKeyBannerCard
import com.aistudio.synvorix.kxmpzq.ui.components.AiWorkerLiveProcessBox
import com.aistudio.synvorix.kxmpzq.ui.components.ApexLiveClockBar
import com.aistudio.synvorix.kxmpzq.ui.components.AutoEarnActionDeck
import com.aistudio.synvorix.kxmpzq.ui.components.DynamicControlCommandBox
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.LanguagePillRow
import com.aistudio.synvorix.kxmpzq.ui.components.PulsingStatusDot
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.ThemeSelectorStrip
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.components.formatSecondsToMmSs
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils

@Composable
fun CommandCenterScreen(
    profile: EmpireProfile?,
    agents: List<AiAgent>,
    streams: List<EarnStream>,
    logs: List<ActivityLog>,
    payouts: List<PayoutRecord> = emptyList(),
    musicTracks: List<MusicTrackProject> = emptyList(),
    aiKeyStatus: AiKeyStatus,
    autopilotStatusFlow: StateFlow<AutopilotStatus>,
    hourlySecondsFlow: StateFlow<Int>,
    selfDevState: AiTaskState<SelfDevEvolution>,
    liveWorkSteps: List<LiveWorkStep>,
    isExecutingWork: Boolean,
    turboMode: Boolean,
    autoSpeak: Boolean,
    dynamicControlSettings: DynamicControlSettings,
    dynamicCommandResult: DynamicControlResult?,
    voiceController: VoiceController?,
    onOpenKeySetup: () -> Unit,
    onSelectTheme: (SynvorixThemeId) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onToggleTurboMode: (Boolean) -> Unit,
    onTriggerAutopilotNow: () -> Unit,
    onRunLiveWork: (String) -> Unit,
    onTriggerSelfDev: () -> Unit,
    onExecuteDynamicCommand: (String) -> Unit,
    onResetDynamicControls: () -> Unit,
    onNotify: (String) -> Unit = {},
    onOpenControlCenterTab: (tabIdx: Int, apiOptionId: String?) -> Unit = { _, _ -> },
    onCameraPhotoCaptured: (Uri) -> Unit = {},
    onAutoUploadTrack: (MusicTrackProject, MusicCreationMode) -> Unit = { _, _ -> },
    onOpenMusicStudio: () -> Unit = {},
    onNavigateToVisionRadar: () -> Unit,
    onNavigateToArmy: () -> Unit,
    onNavigateToResearch: () -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()
    val workerRepo = remember(context) { AIWorkerRepository(AIWorkerDatabase.getInstance(context)) }
    val swarmEngine = remember(context) { Protocol500SwarmEngine.getInstance(context) }
    val workerVerifiedEarnings by workerRepo.verifiedEarningsFlow.collectAsStateWithLifecycle(initialValue = 0.0)
    val swarmUiState by swarmEngine.uiState.collectAsStateWithLifecycle()
    val startupHealth by AppStartupSelfTest.latestReport.collectAsStateWithLifecycle()
    val realVerifiedEarningsInr = remember(payouts, workerVerifiedEarnings, swarmUiState.actualVerifiedEarningsInr) {
        val realPayoutSum = payouts
            .filter {
                it.status.equals("SETTLED", true) ||
                    it.status.equals("WITHDRAWABLE", true) ||
                    it.status.equals("READY", true)
            }
            .sumOf { it.amountInr }
        realPayoutSum + workerVerifiedEarnings + swarmUiState.actualVerifiedEarningsInr
    }

    val activeTheme = SynvorixThemeId.fromRaw(profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)
    val language = AppLanguage.fromRaw(profile?.language ?: AppLanguage.HINGLISH.name)
    val masterOn = profile?.masterAutomationActive ?: true
    val enabledAgents = agents.count { it.enabled }
    val enabledStreams = streams.count { it.enabled }
    var sprintCommand by remember { mutableStateOf("") }

    val triggerSprint = {
        val cmd = sprintCommand.trim().ifBlank {
            "Execute daily high-ROI content, affiliate & automation sprint"
        }
        onRunLiveWork(cmd)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row + Live 12-Hour Clock & Day/Date/Month/Year Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // SYNVORIX Grand Brand Header (Golden / Neon Blue Gradient 3D Style with Glow & Shadow)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFFFD700).copy(alpha = 0.22f),
                                        Color(0xFF00E5FF).copy(alpha = 0.22f),
                                        Color(0xFFFF5722).copy(alpha = 0.22f)
                                    )
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .border(
                                width = 1.75.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFFFD700), Color(0xFF00E5FF), Color(0xFFFF5722))
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "SYNVORIX",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 2.sp
                                ),
                                color = Color(0xFFFFD700)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeTheme.emoji} EMPIRE COMMAND",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00E5FF)
                                )
                                Text(
                                    text = "• ${profile?.engineVersion ?: "v3.0"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFBDBDBD)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    LanguagePillRow(
                        selected = language,
                        onSelect = onSelectLanguage
                    )
                }
                ApexLiveClockBar(language = language)
                startupHealth?.let { report ->
                    val statusTint = if (report.overallHealthy) palette.successGreen else palette.earningGold
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusTint.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, statusTint.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onOpenControlCenterTab(2, null) }
                            .testTag("command_startup_selftest_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = report.summaryHi,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusTint,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    uiScope.launch {
                                        val refreshed = AppStartupSelfTest.runFullSelfTest(context)
                                        onNotify(refreshed.summaryHi)
                                    }
                                },
                                modifier = Modifier.testTag("command_rerun_selftest_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Re-run Startup Self-Test",
                                    tint = statusTint
                                )
                            }
                        }
                    }
                }
            }
        }

        // Unified Grand "AI LIVE COMMAND CENTER" Box (Replaces all old small scanning boxes)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AiWorkerLiveProcessBox(
                    realVerifiedEarningsInr = realVerifiedEarningsInr,
                    totalApiCostInr = profile?.totalApiCostInr ?: 0.0,
                    masterOn = masterOn,
                    autoSpeakEnabled = autoSpeak,
                    voiceController = voiceController,
                    onToggleMaster = onToggleMaster,
                    onNotify = onNotify,
                    onOpenWorkerNetworkDashboard = { onOpenControlCenterTab(2, null) }
                )

                // 3 KPI Badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KpiMiniBox(
                        label = "AI ARMY",
                        value = "$enabledAgents/${agents.size}",
                        accent = palette.glowPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMiniBox(
                        label = "STREAMS ∞",
                        value = "$enabledStreams/${streams.size}",
                        accent = palette.earningGold,
                        modifier = Modifier.weight(1f)
                    )
                    NextEvolveKpiBox(
                        hourlySecondsFlow = hourlySecondsFlow,
                        accent = palette.glowSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Guest-Mode Auto-Earn Action Deck (Dashboard, Receive-Only Payouts, Alerts, Camera & Auto-Upload)
        item {
            AutoEarnActionDeck(
                payouts = payouts,
                totalApiCostInr = profile?.totalApiCostInr ?: 0.0,
                musicTracks = musicTracks,
                onNotify = onNotify,
                onStartAutopilotAndSwarm = onTriggerAutopilotNow,
                onOpenControlCenterTab = onOpenControlCenterTab,
                onCameraPhotoCaptured = onCameraPhotoCaptured,
                onAutoUploadTrack = onAutoUploadTrack,
                onOpenMusicStudio = onOpenMusicStudio
            )
        }

        // Google AI Studio Key Status Banner
        item {
            AiStudioKeyBannerCard(
                aiKeyStatus = aiKeyStatus,
                onOpenKeySetup = onOpenKeySetup,
                modifier = Modifier.testTag("command_ai_key_banner")
            )
        }

        // Dynamic In-App Control Box (Instant Runtime Changes)
        item {
            DynamicControlCommandBox(
                language = language,
                activeTheme = activeTheme,
                autoSpeak = autoSpeak,
                settings = dynamicControlSettings,
                lastResult = dynamicCommandResult,
                voiceController = voiceController,
                onExecuteCommand = onExecuteDynamicCommand,
                onResetAll = onResetDynamicControls
            )
        }

        // Autonomous SYNVORIX Autopilot HUD Card
        item {
            AutopilotHudCard(
                autopilotStatusFlow = autopilotStatusFlow,
                isExecutingWork = isExecutingWork,
                onTriggerAutopilotNow = onTriggerAutopilotNow,
                onNavigateToVisionRadar = onNavigateToVisionRadar,
                onNavigateToArmy = onNavigateToArmy,
                onNavigateToResearch = onNavigateToResearch
            )
        }

        // Dynamic Theme Engine Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (language == AppLanguage.HI) "डायनामिक डिज़ाइन इंजन (8 थीम्स)" else "Dynamic Design Engine (8 Themes)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                ThemeSelectorStrip(
                    activeTheme = activeTheme,
                    onSelectTheme = onSelectTheme
                )
            }
        }

        // Turbo Speed + AI Eyes & YouTube Radar Quick Card
        item {
            GlassHudCard(
                borderColor = if (turboMode) palette.earningGold.copy(alpha = 0.55f) else palette.glowPrimary.copy(alpha = 0.45f)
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
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Turbo Speed Mode",
                            tint = if (turboMode) palette.earningGold else palette.onCardMuted
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (turboMode) "⚡ Turbo Speed & Parallel AI" else "🧠 Deep Reasoning Mode",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (turboMode) {
                                    "4x Parallel Agents + Fast Flash-Lite"
                                } else {
                                    "Maximum analytical depth enabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onCardMuted
                            )
                        }
                    }
                    Switch(
                        checked = turboMode,
                        onCheckedChange = onToggleTurboMode,
                        modifier = Modifier.testTag("command_turbo_switch")
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onNavigateToVisionRadar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_ai_eyes_radar_button")
                ) {
                    Icon(Icons.Filled.RemoveRedEye, contentDescription = "Open AI Eyes and YouTube Radar")
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (language == AppLanguage.HI) {
                            "👁️ AI की आँखें + YouTube Radar खोलें"
                        } else {
                            "👁️ Open AI Eyes, Thumbnail & YouTube Radar"
                        }
                    )
                }
            }
        }

        // Action Controls: Run Live Work + Self-Development + Research
        item {
            GlassHudCard {
                Text(
                    text = if (language == AppLanguage.HI) "लाइव वर्क स्क्रीन (Transparent Mode)" else "Live Work Screen (Transparent Mode)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Give any business command or run an autonomous AI sprint with live ROI & API cost reporting.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = sprintCommand,
                    onValueChange = { sprintCommand = it.replace("\n", "") },
                    label = { Text("Command for AI Army (optional)") },
                    placeholder = { Text("e.g. Create 5 viral Shorts ideas + Fiverr gig pitch") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (!isExecutingWork) triggerSprint() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { ev ->
                            if (ev.key == Key.Enter || ev.key == Key.NumPadEnter) {
                                if (ev.type == KeyEventType.KeyDown && !isExecutingWork) triggerSprint()
                                true
                            } else false
                        }
                        .testTag("sprint_command_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = triggerSprint,
                        enabled = !isExecutingWork,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("run_live_work_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary)
                    ) {
                        if (isExecutingWork) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Working...")
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Run Live Work")
                            Spacer(Modifier.width(6.dp))
                            Text(if (language == AppLanguage.HI) "काम शुरू करो" else "Execute Sprint")
                        }
                    }

                    OutlinedButton(
                        onClick = onNavigateToResearch,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_research_button")
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = "ResearchAI")
                        Spacer(Modifier.width(6.dp))
                        Text("ResearchAI")
                    }
                }

                AnimatedVisibility(visible = liveWorkSteps.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        liveWorkSteps.forEach { step ->
                            GlassHudCard(
                                borderColor = if (step.isCompleted) palette.successGreen else palette.glowPrimary
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${step.stepIndex}. ${step.agentName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.glowPrimary
                                    )
                                    StatusPill(
                                        text = if (step.isCompleted) "DONE • READY" else "ETA ${step.etaLabel}",
                                        color = if (step.isCompleted) palette.successGreen else palette.earningGold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = step.outputPreview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "API Cost: ${formatInr(step.apiCostInr)} • Theme: ${step.activeTheme.titleEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onCardMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Hourly Self-Development Engine Card
        item {
            GlassHudCard {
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
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Self-Development Engine",
                            tint = palette.glowSecondary
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Self-Development Engine",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SelfDevCountdownText(
                                hourlySecondsFlow = hourlySecondsFlow,
                                color = palette.onCardMuted
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onTriggerSelfDev,
                        enabled = selfDevState !is AiTaskState.Loading,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("evolve_now_button")
                    ) {
                        if (selfDevState is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = "Evolve Now")
                            Spacer(Modifier.width(4.dp))
                            Text("Evolve")
                        }
                    }
                }

                when (selfDevState) {
                    is AiTaskState.Success -> {
                        Spacer(Modifier.height(10.dp))
                        val evo = selfDevState.data
                        StatusPill(
                            text = "${evo.nextVersion} • ${evo.upgradeTitle}",
                            color = palette.successGreen
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = evo.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Strategy: ${evo.newCapabilityNote}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.earningGold
                        )
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = selfDevState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerRed
                        )
                    }
                    else -> Unit
                }
            }
        }

        // Recent Execution Telemetry Logs
        item {
            Text(
                text = "Recent Command Logs",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (logs.isEmpty()) {
            item {
                GlassHudCard {
                    Text(
                        text = "No execution logs yet. Tap Execute Sprint to watch your Multi-AI Army work live.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onCardMuted
                    )
                }
            }
        } else {
            items(logs.take(6), key = { it.id }) { log ->
                GlassHudCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            val isRealPayment = log.category == LogCategory.PAYMENT.name && log.earnedDeltaInr > 0
                            Icon(
                                imageVector = if (isRealPayment) Icons.Filled.Bolt else Icons.Filled.CheckCircle,
                                contentDescription = log.category,
                                tint = if (isRealPayment) palette.earningGold else palette.successGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = log.actionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (log.category == LogCategory.PAYMENT.name && log.earnedDeltaInr > 0) {
                            StatusPill(
                                text = "+${formatInr(log.earnedDeltaInr)}",
                                color = palette.earningGold
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${log.agentName} • ${log.detail}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onCardMuted,
                        maxLines = 3
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = ApexDateTimeUtils.formatShortDateTime12Hour(log.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMiniBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    GlassHudCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onCardMuted
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun NextEvolveKpiBox(
    hourlySecondsFlow: StateFlow<Int>,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val seconds by hourlySecondsFlow.collectAsStateWithLifecycle()
    KpiMiniBox(
        label = "NEXT EVOLVE",
        value = formatSecondsToMmSs(seconds),
        accent = accent,
        modifier = modifier
    )
}

@Composable
private fun SelfDevCountdownText(
    hourlySecondsFlow: StateFlow<Int>,
    color: androidx.compose.ui.graphics.Color
) {
    val seconds by hourlySecondsFlow.collectAsStateWithLifecycle()
    Text(
        text = "Hourly auto-update in ${formatSecondsToMmSs(seconds)}",
        style = MaterialTheme.typography.labelMedium,
        color = color
    )
}

@Composable
private fun AutopilotHudCard(
    autopilotStatusFlow: StateFlow<AutopilotStatus>,
    isExecutingWork: Boolean,
    onTriggerAutopilotNow: () -> Unit,
    onNavigateToVisionRadar: () -> Unit,
    onNavigateToArmy: () -> Unit,
    onNavigateToResearch: () -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val autopilotStatus by autopilotStatusFlow.collectAsStateWithLifecycle()

    GlassHudCard(
        borderColor = if (autopilotStatus.isRunningNow) palette.earningGold.copy(alpha = 0.7f) else palette.successGreen.copy(alpha = 0.55f)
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
                if (autopilotStatus.isRunningNow) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = palette.earningGold
                    )
                } else {
                    PulsingStatusDot(
                        color = if (autopilotStatus.masterEnabled) palette.successGreen else palette.dangerRed
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "🤖 SYNVORIX Autopilot (${autopilotStatus.cyclesCompleted} cycles)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${autopilotStatus.currentPhaseLabel} • ${formatSecondsToMmSs(autopilotStatus.nextCycleSeconds)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.glowPrimary
                    )
                }
            }
            OutlinedButton(
                onClick = onTriggerAutopilotNow,
                enabled = !isExecutingWork,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("autopilot_run_now_button")
            ) {
                if (autopilotStatus.isRunningNow) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Running...")
                } else {
                    Icon(Icons.Filled.Bolt, contentDescription = "Run Autopilot Cycle")
                    Spacer(Modifier.width(4.dp))
                    Text("Auto Now")
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = autopilotStatus.lastCycleSummary,
            style = MaterialTheme.typography.bodySmall,
            color = palette.onCardMuted
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onNavigateToVisionRadar,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("👁️ Eyes", maxLines = 1)
            }
            OutlinedButton(
                onClick = onNavigateToArmy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("🤖 Army", maxLines = 1)
            }
            OutlinedButton(
                onClick = onNavigateToResearch,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text("🛡️ Cyber+₹", maxLines = 1)
            }
        }
    }
}
