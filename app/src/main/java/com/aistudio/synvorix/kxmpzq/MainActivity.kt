package com.aistudio.synvorix.kxmpzq

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.firebase.configureAppCheck
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VedicCalendarRegistry
import com.aistudio.synvorix.kxmpzq.ui.components.AiStudioKeySetupDialog
import com.aistudio.synvorix.kxmpzq.ui.components.VedicRotatingGemstoneWidget
import com.aistudio.synvorix.kxmpzq.ui.components.rememberIstDayKey
import com.aistudio.synvorix.kxmpzq.ui.screens.AiArmyScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.AiMusicCreatorScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.AiVisionRadarScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.CommandCenterScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.CompanionScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.EarnEngineScreen
import com.aistudio.synvorix.kxmpzq.controlcenter.ControlCenterScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.JarvisScreen
import com.aistudio.synvorix.kxmpzq.ui.screens.VaultAndLogsScreen
import com.aistudio.synvorix.kxmpzq.ui.theme.HolographicBackdrop
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.theme.SynvorixTheme
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.DataUiState
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.SynvorixViewModel
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController
import com.aistudio.synvorix.kxmpzq.util.AlexDeepLinkBus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Optional App Check init for Firebase AI fallback inside AI Studio
        configureAppCheck(this, intent)
        AlexDeepLinkBus.publishFromIntent(intent)

        enableEdgeToEdge()
        setContent {
            SynvorixAppRoot(currentUserId = "local_commander")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AlexDeepLinkBus.publishFromIntent(intent)
    }
}

private data class NavTab(
    val title: String,
    val icon: ImageVector
)

private val EmpireTabs = listOf(
    NavTab("Home", Icons.Filled.Dashboard),
    NavTab("Eye", Icons.Filled.RemoveRedEye),
    NavTab("Army", Icons.Filled.SmartToy),
    NavTab("Earn ∞", Icons.Filled.AttachMoney),
    NavTab("Music", Icons.Filled.MusicNote),
    NavTab("Voice", Icons.Filled.GraphicEq),
    NavTab("Vault", Icons.Filled.Security)
)

@Composable
fun SynvorixAppRoot(currentUserId: String = "commander_anonymous") {
    val context = LocalContext.current

    val viewModel: SynvorixViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val keyStore = AiKeyStore(app)
                SynvorixViewModel(
                    repository = SynvorixRepository(app),
                    aiService = SynvorixAiService(aiKeyStore = keyStore),
                    aiKeyStore = keyStore,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val voiceController = remember(context) { VoiceController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val agentsState by viewModel.agentsState.collectAsStateWithLifecycle()
    val streamsState by viewModel.streamsState.collectAsStateWithLifecycle()
    val logsState by viewModel.logsState.collectAsStateWithLifecycle()
    val vaultState by viewModel.vaultState.collectAsStateWithLifecycle()
    val payoutsState by viewModel.payoutsState.collectAsStateWithLifecycle()

    val aiKeyStatus by viewModel.aiKeyStatus.collectAsStateWithLifecycle()
    val aiKeyVerifyState by viewModel.aiKeyVerifyState.collectAsStateWithLifecycle()
    val showAiKeyDialog by viewModel.showAiKeyDialog.collectAsStateWithLifecycle()
    val vaultAddState by viewModel.vaultAddState.collectAsStateWithLifecycle()

    val selfDevState by viewModel.selfDevState.collectAsStateWithLifecycle()
    val hourlySecondsRemaining by viewModel.hourlySecondsRemaining.collectAsStateWithLifecycle()
    val liveWorkSteps by viewModel.liveWorkSteps.collectAsStateWithLifecycle()
    val isExecutingWork by viewModel.isExecutingWork.collectAsStateWithLifecycle()
    val agentTaskState by viewModel.agentTaskState.collectAsStateWithLifecycle()
    val factoryState by viewModel.factoryState.collectAsStateWithLifecycle()
    val researchState by viewModel.researchState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val autoSpeak by viewModel.autoSpeak.collectAsStateWithLifecycle()
    val lastSpokenReply by viewModel.lastSpokenReply.collectAsStateWithLifecycle()
    val actionBanner by viewModel.actionBanner.collectAsStateWithLifecycle()
    val seedError by viewModel.seedError.collectAsStateWithLifecycle()
    val turboMode by viewModel.turboMode.collectAsStateWithLifecycle()
    val selectedMedia by viewModel.selectedMedia.collectAsStateWithLifecycle()
    val visionPlanState by viewModel.visionPlanState.collectAsStateWithLifecycle()
    val thumbnailState by viewModel.thumbnailState.collectAsStateWithLifecycle()
    val futureRadarState by viewModel.futureRadarState.collectAsStateWithLifecycle()
    val viralMoneyState by viewModel.viralMoneyState.collectAsStateWithLifecycle()
    val payoutAccount by viewModel.payoutAccountState.collectAsStateWithLifecycle()
    val cyberWorkflowState by viewModel.cyberWorkflowState.collectAsStateWithLifecycle()
    val voiceKeyStatus by viewModel.voiceKeyStatus.collectAsStateWithLifecycle()
    val youtubeConnectStatus by viewModel.youtubeConnectStatus.collectAsStateWithLifecycle()
    val musicTracksState by viewModel.musicTracksState.collectAsStateWithLifecycle()
    val musicCreateState by viewModel.musicCreateState.collectAsStateWithLifecycle()
    val musicProgressLabel by viewModel.musicProgressLabel.collectAsStateWithLifecycle()
    val musicPlaybackState by viewModel.musicPlaybackState.collectAsStateWithLifecycle()
    val videoLinkAnalysisState by viewModel.videoLinkAnalysisState.collectAsStateWithLifecycle()
    val activeUploadKey by viewModel.activeUploadKey.collectAsStateWithLifecycle()
    val youtubeUploadProgress by viewModel.youtubeUploadProgress.collectAsStateWithLifecycle()
    val seoReportsState by viewModel.seoReportsState.collectAsStateWithLifecycle()
    val seoGenerateState by viewModel.seoGenerateState.collectAsStateWithLifecycle()
    val seoProgressLabel by viewModel.seoProgressLabel.collectAsStateWithLifecycle()
    val backupSnapshot by viewModel.backupSnapshot.collectAsStateWithLifecycle()
    val jarvisRecords by viewModel.jarvisRecords.collectAsStateWithLifecycle()
    val isJarvisRunning by viewModel.isJarvisRunning.collectAsStateWithLifecycle()
    val jarvisServiceStatus by viewModel.jarvisServiceStatus.collectAsStateWithLifecycle()
    val jarvisLatestDraft by viewModel.jarvisLatestDraft.collectAsStateWithLifecycle()
    val jarvisPendingUrl by viewModel.jarvisPendingUrl.collectAsStateWithLifecycle()
    val dynamicControlSettings by viewModel.dynamicControlSettings.collectAsStateWithLifecycle()
    val dynamicCommandResult by viewModel.dynamicCommandResult.collectAsStateWithLifecycle()
    val moneyHunterState by viewModel.moneyHunterState.collectAsStateWithLifecycle()
    val incomeSuitesState by viewModel.incomeSuitesState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadJarvisHistory(context)
        viewModel.initMoneyHunter(context)
        com.aistudio.synvorix.kxmpzq.protocol500.Protocol500SwarmEngine.getInstance(context).ensureStarted()
        com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerEngine.ensureAutonomousLoopRunning(context)
        com.aistudio.synvorix.kxmpzq.health.AppStartupSelfTest.runFullSelfTest(context)
    }

    LaunchedEffect(musicTracksState, payoutsState, youtubeConnectStatus, payoutAccount, logsState) {
        viewModel.refreshMoneyHunterSnapshot(context)
    }

    val profile = (profileState as? DataUiState.Success)?.data
    val activeTheme = SynvorixThemeId.fromRaw(profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)
    val language = AppLanguage.fromRaw(profile?.language ?: AppLanguage.HINGLISH.name)
    val companionMode = CompanionMode.fromRaw(profile?.companionMode ?: CompanionMode.FRIENDLY.name)

    LaunchedEffect(dynamicControlSettings.voicePitchOverride, dynamicControlSettings.voiceRateOverride) {
        voiceController.setVoiceOverrides(
            pitch = dynamicControlSettings.voicePitchOverride,
            rate = dynamicControlSettings.voiceRateOverride
        )
    }

    LaunchedEffect(lastSpokenReply) {
        val spoken = lastSpokenReply ?: return@LaunchedEffect
        voiceController.speak(spoken.second, language, companionMode)
        viewModel.clearSpokenSignal()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    LaunchedEffect(actionBanner?.id, seedError) {
        val msg = actionBanner?.message ?: seedError
        if (!msg.isNullOrBlank()) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.dismissBanner()
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedHomeMode by rememberSaveable { mutableIntStateOf(0) }
    var vaultInitialSection by rememberSaveable { mutableIntStateOf(0) }
    var vaultSectionNonce by rememberSaveable { mutableIntStateOf(0) }
    var ccInitialTabIdx by rememberSaveable { mutableIntStateOf(0) }
    var ccInitialApiOptionId by rememberSaveable { mutableStateOf<String?>(null) }
    var ccDeepLinkNonce by rememberSaveable { mutableStateOf(0L) }

    val pendingDeepLink by AlexDeepLinkBus.pendingTarget.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDeepLink?.nonce) {
        val target = pendingDeepLink ?: return@LaunchedEffect
        if (target.navTab >= 0) selectedTab = target.navTab.coerceIn(0, EmpireTabs.lastIndex)
        if (target.homeMode >= 0) selectedHomeMode = target.homeMode.coerceIn(0, 2)
        if (target.ccTab >= 0) {
            ccInitialTabIdx = target.ccTab.coerceIn(0, 9)
            ccInitialApiOptionId = target.ccApiOptionId.takeIf { it.isNotBlank() }
            ccDeepLinkNonce = target.nonce
        }
        AlexDeepLinkBus.consume()
    }

    BackHandler(enabled = selectedTab != 0 || selectedHomeMode != 0) {
        if (selectedTab != 0) {
            selectedTab = 0
        } else {
            selectedHomeMode = 0
        }
    }

    // Dynamic 10-Minute Automatic Studio & Background Calculation
    var studioLightingManualPreset by rememberSaveable { mutableStateOf<String?>(null) }
    val thirtyMinStudioPresets = remember {
        listOf(
            SynvorixThemeId.STUDIO_ROSE_GOLD,      // Vibrant Pink Blossom
            SynvorixThemeId.STUDIO_CRIMSON_FLORA,  // Deep Crimson Red Roses
            SynvorixThemeId.STUDIO_EMERALD,        // Lush Emerald Green Garden
            SynvorixThemeId.STUDIO_RAINBOW_GARDEN, // Pink, Red & Green Multi-Floral
            SynvorixThemeId.STUDIO_GOLD,           // Golden Sunlit Garden
            SynvorixThemeId.STUDIO_AMETHYST        // Colorful Blossom Violet
        )
    }
    val studioSlotAndCountdown = remember(hourlySecondsRemaining) {
        val nowMs = System.currentTimeMillis()
        val tenMinMs = 10L * 60L * 1000L
        val slot = ((nowMs / tenMinMs) % thirtyMinStudioPresets.size.toLong()).toInt()
        val remainingSec = (((tenMinMs - (nowMs % tenMinMs)) / 1000L).toInt()).coerceIn(0, 600)
        slot to remainingSec
    }
    val currentStudioSlot = studioSlotAndCountdown.first
    val studioSecondsRemaining = studioSlotAndCountdown.second
    val activeStudioTheme = remember(studioLightingManualPreset, currentStudioSlot) {
        val preset = studioLightingManualPreset
        if (preset != null) {
            SynvorixThemeId.fromRaw(preset)
        } else {
            thirtyMinStudioPresets[currentStudioSlot.coerceIn(0, thirtyMinStudioPresets.lastIndex)]
        }
    }

    // Full-Screen Immersive Vedic Planetary Day Theme Engine (auto-updates at 12:00 AM IST midnight & resume)
    val istDayKey = rememberIstDayKey()
    val todayVedicGraha = remember(istDayKey) { VedicCalendarRegistry.getTodayGraha() }
    val activeVedicTheme = remember(dynamicControlSettings.vedicThemeOverride, todayVedicGraha, istDayKey) {
        val override = dynamicControlSettings.vedicThemeOverride
        if (override != null) {
            SynvorixThemeId.fromRaw(override)
        } else {
            todayVedicGraha.themeId
        }
    }

    val effectiveTheme = when {
        isJarvisRunning -> SynvorixThemeId.HACKER
        selectedTab == 1 || selectedTab == 4 -> activeStudioTheme
        dynamicControlSettings.useVedicTheme -> activeVedicTheme
        else -> activeTheme
    }

    val customBgColor = remember(dynamicControlSettings.customBgColorHex) {
        dynamicControlSettings.customBgColorHex?.let { Color(it) }
    }
    val customAccentColor = remember(dynamicControlSettings.customAccentColorHex) {
        dynamicControlSettings.customAccentColorHex?.let { Color(it) }
    }

    SynvorixTheme(
        themeId = effectiveTheme,
        customBgColor = customBgColor,
        customAccentColor = customAccentColor
    ) {
        val palette = LocalSynvorixPalette.current
        HolographicBackdrop(
            patternSeed = (selectedTab * 2) + selectedHomeMode,
            glitchTriggerKey = "${effectiveTheme.name}_${dynamicControlSettings.customBgColorHex}_${selectedTab}_${selectedHomeMode}_${isJarvisRunning}"
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = palette.cardSurface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                EmpireTabs.forEachIndexed { index, tab ->
                                    NavigationBarItem(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        modifier = Modifier.testTag("nav_tab_$index"),
                                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                                        label = {
                                            Text(
                                                text = tab.title,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = palette.cardSurface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                EmpireTabs.forEachIndexed { index, tab ->
                                    NavigationRailItem(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        modifier = Modifier.testTag("nav_tab_$index"),
                                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                                        label = { Text(tab.title) }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 900.dp)
                                    .fillMaxSize()
                            ) {
                                // Top Vedic Planetary Gemstone Strip (Visible across all screens)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "SYNVORIX 🪐",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.glowPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = palette.glowPrimary.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = if (dynamicControlSettings.customBgLabel.isNotBlank()) {
                                                    "LIVE CONTROL"
                                                } else {
                                                    "VEDIC PALACE"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.glowSecondary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    VedicRotatingGemstoneWidget(
                                        activeTheme = effectiveTheme,
                                        onSelectVedicTheme = { theme ->
                                            viewModel.selectVedicTheme(theme)
                                        },
                                        modifier = Modifier.weight(1f),
                                        istDayKey = istDayKey
                                    )
                                }

                                when (selectedTab) {
                                    0 -> Column(modifier = Modifier.fillMaxSize()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                0 to ("Command" to Icons.Filled.Dashboard),
                                                1 to ("Control" to Icons.Filled.Analytics),
                                                2 to ("JARVIS" to Icons.Filled.RecordVoiceOver)
                                            ).forEach { (modeIdx, labelAndIcon) ->
                                                val isSel = selectedHomeMode == modeIdx
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = if (isSel) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
                                                    border = BorderStroke(
                                                        width = if (isSel) 1.5.dp else 1.dp,
                                                        color = if (isSel) palette.glowPrimary else palette.cardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .clickable { selectedHomeMode = modeIdx }
                                                        .testTag("home_mode_$modeIdx")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = labelAndIcon.second,
                                                            contentDescription = labelAndIcon.first,
                                                            tint = if (isSel) palette.glowPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = labelAndIcon.first,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = if (isSel) palette.glowPrimary else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Box(modifier = Modifier.weight(1f)) {
                                            when (selectedHomeMode) {
                                                0 -> CommandCenterScreen(
                                                    profile = profile,
                                                    agents = (agentsState as? DataUiState.Success)?.data.orEmpty(),
                                                    streams = (streamsState as? DataUiState.Success)?.data.orEmpty(),
                                                    logs = (logsState as? DataUiState.Success)?.data.orEmpty(),
                                                    payouts = (payoutsState as? DataUiState.Success)?.data.orEmpty(),
                                                    musicTracks = (musicTracksState as? DataUiState.Success)?.data.orEmpty(),
                                                    aiKeyStatus = aiKeyStatus,
                                                    autopilotStatusFlow = viewModel.autopilotStatus,
                                                    hourlySecondsFlow = viewModel.hourlySecondsRemaining,
                                                    selfDevState = selfDevState,
                                                    liveWorkSteps = liveWorkSteps,
                                                    isExecutingWork = isExecutingWork,
                                                    turboMode = turboMode,
                                                    autoSpeak = autoSpeak,
                                                    dynamicControlSettings = dynamicControlSettings,
                                                    dynamicCommandResult = dynamicCommandResult,
                                                    voiceController = voiceController,
                                                    onOpenKeySetup = viewModel::openAiKeyDialog,
                                                    onSelectTheme = viewModel::setActiveTheme,
                                                    onSelectLanguage = viewModel::setLanguage,
                                                    onToggleMaster = viewModel::setMasterAutomation,
                                                    onToggleTurboMode = viewModel::toggleTurboMode,
                                                    onTriggerAutopilotNow = viewModel::triggerAutopilotCycleNow,
                                                    onRunLiveWork = { cmd -> viewModel.runTransparentLiveWork(cmd) },
                                                    onTriggerSelfDev = { viewModel.triggerSelfDevelopmentCycle(fromAutopilot = false) },
                                                    onExecuteDynamicCommand = { cmd ->
                                                        viewModel.executeDynamicControlCommand(cmd) { tab, homeMode ->
                                                            selectedTab = tab
                                                            if (homeMode != null) selectedHomeMode = homeMode
                                                        }
                                                    },
                                                    onResetDynamicControls = viewModel::resetDynamicControls,
                                                    onNotify = { msg ->
                                                        uiScope.launch {
                                                            snackbarHostState.currentSnackbarData?.dismiss()
                                                            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                                                        }
                                                    },
                                                    onOpenControlCenterTab = { tabIdx, optId ->
                                                        ccInitialTabIdx = tabIdx.coerceIn(0, 9)
                                                        if (!optId.isNullOrBlank()) ccInitialApiOptionId = optId
                                                        ccDeepLinkNonce = System.nanoTime()
                                                        selectedTab = 0
                                                        selectedHomeMode = 1
                                                    },
                                                    onCameraPhotoCaptured = { uri ->
                                                        viewModel.loadPickedMedia(context, uri)
                                                        selectedTab = 1
                                                    },
                                                    onAutoUploadTrack = { track, mode ->
                                                        viewModel.uploadTrackVideoToYouTube(context, track, mode)
                                                    },
                                                    onOpenMusicStudio = { selectedTab = 4 },
                                                    onNavigateToVisionRadar = { selectedTab = 1 },
                                                    onNavigateToArmy = { selectedTab = 2 },
                                                    onNavigateToResearch = { selectedTab = 3 }
                                                )

                                                1 -> ControlCenterScreen(
                                                    initialTabIdx = ccInitialTabIdx,
                                                    initialApiOptionId = ccInitialApiOptionId,
                                                    deepLinkNonce = ccDeepLinkNonce
                                                )

                                                else -> JarvisScreen(
                                                    language = language,
                                                    records = jarvisRecords,
                                                    isRunning = isJarvisRunning,
                                                    serviceStatus = jarvisServiceStatus,
                                                    latestDraft = jarvisLatestDraft,
                                                    pendingUrl = jarvisPendingUrl,
                                                    voiceController = voiceController,
                                                    onRunJarvisCommand = { cmd, autoLaunch ->
                                                        viewModel.runJarvisVoiceCommand(
                                                            context = context,
                                                            rawCommand = cmd,
                                                            autoLaunchExternal = autoLaunch,
                                                            voiceController = voiceController,
                                                            onSwitchTab = { targetTab -> selectedTab = targetTab }
                                                        )
                                                    },
                                                    onOpenUrl = { url -> viewModel.openPendingJarvisUrl(context, url) },
                                                    onCopyDraft = { title, body -> viewModel.copyJarvisDraft(context, title, body) },
                                                    onClearHistory = { viewModel.clearJarvisHistory(context) }
                                                )
                                            }
                                        }
                                    }

                                    1 -> AiVisionRadarScreen(
                                         language = language,
                                         companionMode = companionMode,
                                         turboMode = turboMode,
                                         selectedMedia = selectedMedia,
                                         visionPlanState = visionPlanState,
                                         thumbnailState = thumbnailState,
                                         futureRadarState = futureRadarState,
                                         viralMoneyState = viralMoneyState,
                                         voiceController = voiceController,
                                         activeStudioLighting = studioLightingManualPreset?.let { SynvorixThemeId.fromRaw(it) },
                                         studioSlotIndex = currentStudioSlot,
                                         studioCountdownSeconds = studioSecondsRemaining,
                                         onSelectStudioLighting = { preset -> studioLightingManualPreset = preset?.name },
                                         onToggleTurboMode = viewModel::toggleTurboMode,
                                         onPickMedia = { uri -> viewModel.loadPickedMedia(context, uri) },
                                         onClearMedia = viewModel::clearSelectedMedia,
                                         onAnalyzeWithAiEyes = viewModel::analyzeWithAiEyes,
                                         onGenerateThumbnail = viewModel::generateThumbnail,
                                         onRunYoutubeRadar = viewModel::runYoutubeFutureRadar,
                                         onAutoProduceFromTrend = viewModel::autoProduceFromTrend,
                                         onRunViralMoneyResearch = viewModel::runYouTubeViralMoneyResearch,
                                         onProduceViralTopic = { topic -> viewModel.produceVideoFromViralTopic(context, topic) }
                                     )

                                    2 -> when (val aState = agentsState) {
                                        is DataUiState.Loading -> CenteredLoading()
                                        is DataUiState.Error -> CenteredError(aState.message)
                                        is DataUiState.Success -> AiArmyScreen(
                                            agents = aState.data,
                                            factoryState = factoryState,
                                            agentTaskState = agentTaskState,
                                            onToggleAgent = viewModel::toggleAgent,
                                            onRunAgentTask = viewModel::executeSingleAgentTask,
                                            onClearAgentTask = viewModel::clearAgentTaskState,
                                            onGenerateFactoryAgent = viewModel::generateFactoryAgent,
                                            onDeployFactoryAgent = viewModel::deployFactoryAgent
                                        )
                                    }

                                    3 -> when (val sState = streamsState) {
                                        is DataUiState.Loading -> CenteredLoading()
                                        is DataUiState.Error -> CenteredError(sState.message)
                                        is DataUiState.Success -> EarnEngineScreen(
                                            language = language,
                                            streams = sState.data,
                                            researchState = researchState,
                                            payoutAccount = payoutAccount,
                                            cyberWorkflowState = cyberWorkflowState,
                                            moneyHunterState = moneyHunterState,
                                            incomeSuitesState = incomeSuitesState,
                                            onToggleStream = viewModel::toggleStream,
                                            onRunResearch = viewModel::runResearchDiscovery,
                                            onAddOpportunity = viewModel::addResearchedOpportunity,
                                            onRunCyberField = viewModel::runCyberFieldAutomation,
                                            onRunCyberPowerCombo = viewModel::runCyberPowerCombo,
                                            onOpenPayoutAccountSetup = {
                                                vaultInitialSection = 1
                                                vaultSectionNonce++
                                                selectedTab = 6
                                            },
                                            onToggleHunter24x7 = { enabled ->
                                                viewModel.toggleMoneyHunter24x7(context, enabled)
                                            },
                                            onRunHunterCycleNow = {
                                                viewModel.runMoneyHunterCycleNow(context)
                                            },
                                            onResearchHunterPlatform = { platform ->
                                                viewModel.researchHunterPlatform(context, platform)
                                            },
                                            onCreateHoneySinghRap = {
                                                viewModel.createHoneySinghRapForMoney(
                                                    context = context,
                                                    voiceController = voiceController,
                                                    onOpenMusicStudio = { selectedTab = 4 }
                                                )
                                            },
                                            onAddClientOrder = { platform, client, brief, quote ->
                                                viewModel.addAndPrepareClientOrder(
                                                    context = context,
                                                    platform = platform,
                                                    clientName = client,
                                                    demandBrief = brief,
                                                    quotedInr = quote
                                                )
                                            },
                                            onMarkClientOrderDelivered = { orderId ->
                                                viewModel.markClientOrderDelivered(context, orderId)
                                            },
                                            onMarkClientOrderPaid = { orderId ->
                                                viewModel.markClientOrderPaid(context, orderId)
                                            },
                                            onDeleteClientOrder = { orderId ->
                                                viewModel.deleteClientOrder(context, orderId)
                                            },
                                            onRunHunterAutoFix = { fixAction ->
                                                viewModel.runHunterAutoFix(
                                                    context = context,
                                                    fixAction = fixAction,
                                                    onOpenVaultSection = { sec ->
                                                        vaultInitialSection = sec
                                                        vaultSectionNonce++
                                                        selectedTab = 6
                                                    },
                                                    onOpenMusicStudio = { selectedTab = 4 }
                                                )
                                            },
                                            onNotifyHunterBanner = { msg ->
                                                uiScope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                                                }
                                            },
                                            onSelectIncomeSuiteTab = viewModel::selectIncomeSuiteTab,
                                            onScanMarketAdvisor = { extra ->
                                                viewModel.scanLiveMarketAdvisor(context, extra)
                                            },
                                            onCreateDigitalProduct = { type, topic ->
                                                viewModel.createDigitalProductAsset(context, type, topic)
                                            },
                                            onCreateAffiliateCampaign = { amz, fk, net, prod ->
                                                viewModel.saveAffiliateTagsAndCreateCampaign(context, amz, fk, net, prod)
                                            },
                                            onCreatePodDesign = { podType, concept ->
                                                viewModel.createPodDesignAsset(context, podType, concept)
                                            },
                                            onScanFreelanceBids = { skill ->
                                                viewModel.scanFreelanceProjectsForBid(context, skill)
                                            },
                                            onCreateStockAudio = { kind, title ->
                                                viewModel.createStockAudioAsset(context, kind, title)
                                            },
                                            onTogglePlayStockAudio = viewModel::togglePlayStockAudio,
                                            onCreateFlippaKit = { idea ->
                                                viewModel.createFlippaProjectKit(context, idea)
                                            },
                                            onOpenPaymentReceiverQr = {
                                                ccInitialTabIdx = 6
                                                ccDeepLinkNonce = System.nanoTime()
                                                selectedTab = 0
                                                selectedHomeMode = 1
                                            }
                                        )
                                    }

                                    4 -> when (val mState = musicTracksState) {
                                        is DataUiState.Loading -> CenteredLoading()
                                        is DataUiState.Error -> CenteredError(mState.message)
                                        is DataUiState.Success -> AiMusicCreatorScreen(
                                            voiceKeyStatus = voiceKeyStatus,
                                            youtubeConnectStatus = youtubeConnectStatus,
                                            tracks = mState.data,
                                            createState = musicCreateState,
                                            progressLabel = musicProgressLabel,
                                            playbackState = musicPlaybackState,
                                            linkAnalysisState = videoLinkAnalysisState,
                                            activeUploadKey = activeUploadKey,
                                            uploadProgressPct = youtubeUploadProgress,
                                            seoReports = (seoReportsState as? DataUiState.Success)?.data.orEmpty(),
                                            seoGenerateState = seoGenerateState,
                                            seoProgressLabel = seoProgressLabel,
                                            activeStudioLighting = studioLightingManualPreset?.let { SynvorixThemeId.fromRaw(it) },
                                            studioSlotIndex = currentStudioSlot,
                                            studioCountdownSeconds = studioSecondsRemaining,
                                            onSelectStudioLighting = { preset -> studioLightingManualPreset = preset?.name },
                                            onCreateAiTrack = { cat, lang, target, topic, autoUp, useOfflineTts ->
                                                viewModel.createAiMusicTrack(
                                                    context = context,
                                                    category = cat,
                                                    language = lang,
                                                    renderTarget = target,
                                                    customTopic = topic,
                                                    autoUploadIfConnected = autoUp,
                                                    useOfflineTtsIfNoKey = useOfflineTts,
                                                    voiceController = voiceController
                                                )
                                            },
                                            onCreateOfflineBeat = { cat, lang, target, topic, autoUp, useOfflineTts ->
                                                viewModel.createOfflineBeatTrack(
                                                    context = context,
                                                    category = cat,
                                                    language = lang,
                                                    renderTarget = target,
                                                    customTitle = topic,
                                                    autoUploadIfConnected = autoUp,
                                                    useOfflineTtsIfNoKey = useOfflineTts,
                                                    voiceController = voiceController
                                                )
                                            },
                                            onAnalyzeYoutubeLink = viewModel::analyzeYoutubeLink,
                                            onClearLinkAnalysis = viewModel::clearVideoLinkAnalysis,
                                            onGenerateFromAnalysis = { analysis, target, autoUp, useOfflineTts ->
                                                viewModel.generateFromVideoAnalysis(
                                                    context = context,
                                                    analysis = analysis,
                                                    renderTarget = target,
                                                    autoUploadIfConnected = autoUp,
                                                    useOfflineTtsIfNoKey = useOfflineTts,
                                                    voiceController = voiceController
                                                )
                                            },
                                            onTogglePlayTrack = viewModel::togglePlayMusicTrack,
                                            onRenderVersion = { track, mode, useOfflineTts ->
                                                viewModel.renderMissingTrackVersion(
                                                    context = context,
                                                    track = track,
                                                    targetMode = mode,
                                                    useOfflineTtsIfNoKey = useOfflineTts,
                                                    voiceController = voiceController
                                                )
                                            },
                                            onUploadVersion = { track, mode ->
                                                viewModel.uploadTrackVideoToYouTube(
                                                    context = context,
                                                    track = track,
                                                    targetMode = mode
                                                )
                                            },
                                            onDeleteTrack = viewModel::deleteMusicTrack,
                                            onRunSeoResearch = { niche, topic ->
                                                viewModel.runYouTubeSeoOptimizer(
                                                    context = context,
                                                    niche = niche,
                                                    customTopic = topic
                                                )
                                            },
                                            onSelectSeoTitle = viewModel::selectSeoTitleOption,
                                            onRegenerateSeoThumbnail = { report, headline, regenBg ->
                                                viewModel.regenerateSeoThumbnail(
                                                    context = context,
                                                    report = report,
                                                    customHeadline = headline,
                                                    regenerateAiBackground = regenBg
                                                )
                                            },
                                            onApplySeoToTrack = { report, track, scheduleBest ->
                                                viewModel.applySeoReportToSavedTrack(
                                                    context = context,
                                                    report = report,
                                                    track = track,
                                                    scheduleUploadAtBestTime = scheduleBest
                                                )
                                            },
                                            onCreateTrackFromSeo = { report, target, scheduleBest, useOfflineTts ->
                                                viewModel.createTrackFromSeoReport(
                                                    context = context,
                                                    report = report,
                                                    renderTarget = target,
                                                    scheduleUploadAtBestTime = scheduleBest,
                                                    useOfflineTtsIfNoKey = useOfflineTts,
                                                    voiceController = voiceController
                                                )
                                            },
                                            onSelectSavedSeoReport = viewModel::openSavedSeoReport,
                                            onDeleteSeoReport = viewModel::deleteSeoReport,
                                            onOpenVoiceKeyVault = {
                                                vaultInitialSection = 0
                                                vaultSectionNonce++
                                                selectedTab = 6
                                            },
                                            onAutoRunYouTubePipeline = {
                                                viewModel.autoRunYouTubePipeline(context)
                                            }
                                        )
                                    }

                                    5 -> CompanionScreen(
                                        profile = profile,
                                        aiKeyStatus = aiKeyStatus,
                                        messages = chatMessages,
                                        streamingReply = streamingReply,
                                        chatError = chatError,
                                        autoSpeak = autoSpeak,
                                        voiceController = voiceController,
                                        onOpenKeySetup = viewModel::openAiKeyDialog,
                                        onSendMessage = viewModel::sendCompanionMessage,
                                        onSelectMode = viewModel::setCompanionMode,
                                        onSelectLanguage = viewModel::setLanguage,
                                        onToggleAutoSpeak = viewModel::toggleAutoSpeak
                                    )

                                    6 -> VaultAndLogsScreen(
                                        profile = profile,
                                        aiKeyStatus = aiKeyStatus,
                                        aiKeyVerifyState = aiKeyVerifyState,
                                        vaultAddState = vaultAddState,
                                        vaultKeys = (vaultState as? DataUiState.Success)?.data.orEmpty(),
                                        payouts = (payoutsState as? DataUiState.Success)?.data.orEmpty(),
                                        logs = (logsState as? DataUiState.Success)?.data.orEmpty(),
                                        initialSection = vaultInitialSection,
                                        sectionRequestKey = vaultSectionNonce,
                                        payoutAccount = payoutAccount,
                                        voiceKeyStatus = voiceKeyStatus,
                                        youtubeConnectStatus = youtubeConnectStatus,
                                        onVerifyAndSaveAiKey = { key -> viewModel.verifyAndSaveAiStudioKey(key, closeOnSuccess = false) },
                                        onTestActiveAiKey = viewModel::testActiveAiKey,
                                        onClearAiKey = viewModel::clearAiStudioKey,
                                        onSaveElevenLabsKey = viewModel::saveElevenLabsKey,
                                        onClearElevenLabsKey = viewModel::clearElevenLabsKey,
                                        onSaveGoogleTtsKey = viewModel::saveGoogleTtsKey,
                                        onClearGoogleTtsKey = viewModel::clearGoogleTtsKey,
                                        onSaveYouTubeConnect = viewModel::saveYouTubeConnect,
                                        onSaveYouTubeConnectFull = viewModel::saveYouTubeConnectFull,
                                        onRefreshYouTubeTokenNow = viewModel::refreshYouTubeTokenNow,
                                        onSetYouTubePrivacy = viewModel::setYouTubePrivacy,
                                        onClearYouTubeConnect = viewModel::clearYouTubeConnect,
                                        onAddVaultKey = viewModel::addVaultKey,
                                        onClearVaultAddState = viewModel::clearVaultAddState,
                                        onDecryptVaultKey = viewModel::decryptVaultKey,
                                        onRotateVaultKey = viewModel::rotateVaultKey,
                                        onDeleteVaultKey = viewModel::deleteVaultKey,
                                        onSavePayoutAccount = viewModel::savePayoutAccount,
                                        onAddPayout = viewModel::addPayout,
                                        onSettlePayout = viewModel::settlePayout,
                                        onSelectTheme = viewModel::setActiveTheme,
                                        onToggleHourlyAutoTheme = viewModel::setAutoHourlyTheme,
                                        backupSnapshot = backupSnapshot,
                                        onExportBackup = viewModel::exportBackupSnapshot,
                                        onRestoreBackup = viewModel::restoreBackupSnapshot
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAiKeyDialog) {
                    AiStudioKeySetupDialog(
                        aiKeyStatus = aiKeyStatus,
                        verifyState = aiKeyVerifyState,
                        onVerifyAndSave = { key -> viewModel.verifyAndSaveAiStudioKey(key, closeOnSuccess = true) },
                        onTestActiveKey = viewModel::testActiveAiKey,
                        onClearKey = viewModel::clearAiStudioKey,
                        onDismiss = viewModel::closeAiKeyDialog
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredLoading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun CenteredError(message: String) {
    val palette = LocalSynvorixPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.dangerRed
        )
    }
}
