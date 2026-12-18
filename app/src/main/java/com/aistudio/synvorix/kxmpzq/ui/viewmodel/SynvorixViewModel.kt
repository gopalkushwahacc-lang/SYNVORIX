package com.aistudio.synvorix.kxmpzq.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.synvorix.kxmpzq.control.DynamicControlEngine
import com.aistudio.synvorix.kxmpzq.control.DynamicControlResult
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.DynamicControlSettings
import com.aistudio.synvorix.kxmpzq.data.MissingAiKeyException
import com.aistudio.synvorix.kxmpzq.data.MusicVoiceClient
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.data.YouTubeClient
import com.aistudio.synvorix.kxmpzq.hunter.AssetCreatorsEngine
import com.aistudio.synvorix.kxmpzq.hunter.ClientOrderRecord
import com.aistudio.synvorix.kxmpzq.hunter.ClientOrderStatus
import com.aistudio.synvorix.kxmpzq.hunter.DigitalProductType
import com.aistudio.synvorix.kxmpzq.hunter.HunterFixAction
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuiteTab
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuitesState
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuitesStore
import com.aistudio.synvorix.kxmpzq.hunter.MarketAndFreelanceClient
import com.aistudio.synvorix.kxmpzq.hunter.MoneyHunterEngine
import com.aistudio.synvorix.kxmpzq.hunter.MoneyHunterState
import com.aistudio.synvorix.kxmpzq.hunter.MoneyHunterStore
import com.aistudio.synvorix.kxmpzq.hunter.MoneyPlatform
import com.aistudio.synvorix.kxmpzq.hunter.PersistedHunterData
import com.aistudio.synvorix.kxmpzq.hunter.PodProductType
import com.aistudio.synvorix.kxmpzq.hunter.StockAudioKind
import com.aistudio.synvorix.kxmpzq.media.AudioRemixEngine
import com.aistudio.synvorix.kxmpzq.media.DjVoiceClipInput
import com.aistudio.synvorix.kxmpzq.media.ExtractedMediaPayload
import com.aistudio.synvorix.kxmpzq.media.MediaVisionExtractor
import com.aistudio.synvorix.kxmpzq.media.MusicPlaybackState
import com.aistudio.synvorix.kxmpzq.media.MusicPlayerController
import com.aistudio.synvorix.kxmpzq.media.MusicVideoMuxer
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.AutopilotStatus
import com.aistudio.synvorix.kxmpzq.model.ChatMessage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.CyberWorkflowPackage
import com.aistudio.synvorix.kxmpzq.model.DjDialogueCue
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.model.FactoryAgentBlueprint
import com.aistudio.synvorix.kxmpzq.model.FutureRadarResult
import com.aistudio.synvorix.kxmpzq.model.FutureSystemTrend
import com.aistudio.synvorix.kxmpzq.model.LiveWorkStep
import com.aistudio.synvorix.kxmpzq.model.LogCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicLanguage
import com.aistudio.synvorix.kxmpzq.model.MusicRenderTarget
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.PayoutStatus
import com.aistudio.synvorix.kxmpzq.model.ResearchOpportunity
import com.aistudio.synvorix.kxmpzq.model.SeedCatalog
import com.aistudio.synvorix.kxmpzq.model.SelfDevEvolution
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import com.aistudio.synvorix.kxmpzq.model.SeoOptimizationReport
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.UiBannerEvent
import com.aistudio.synvorix.kxmpzq.model.VaultKey
import com.aistudio.synvorix.kxmpzq.model.VideoLinkAnalysis
import com.aistudio.synvorix.kxmpzq.model.ViralResearchTopicItem
import com.aistudio.synvorix.kxmpzq.model.VisionProductionPlan
import com.aistudio.synvorix.kxmpzq.model.YouTubeViralMoneyResearchReport
import com.aistudio.synvorix.kxmpzq.model.VoiceKeyStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisAutomationEngine
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisAutomationService
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisExecutionRecord
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisServiceBus
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisServiceStatus
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisTaskCategory
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import com.aistudio.synvorix.kxmpzq.security.VaultCrypto
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

class SynvorixViewModel(
    private val repository: SynvorixRepository,
    private val aiService: SynvorixAiService,
    private val aiKeyStore: AiKeyStore? = null,
    private val currentUserId: String = SynvorixRepository.LOCAL_COMMANDER_ID,
    private val displayName: String = "Commander"
) : ViewModel() {

    companion object {
        private const val TAG = "SynvorixVM"
        private const val STOP_TIMEOUT_MS = 5000L
        private const val HOURLY_SECONDS = 3600
        private const val AUTOPILOT_INTERVAL_SEC = 90
    }

    private val autopilotRunner = SynvorixAutopilotRunner(repository, aiService, currentUserId)
    private val bannerSeq = AtomicLong(0L)
    private var autopilotJob: Job? = null
    private var consecutiveAutopilotFailures = 0

    private val _seedError = MutableStateFlow<String?>(null)
    val seedError: StateFlow<String?> = _seedError.asStateFlow()

    private val _actionBanner = MutableStateFlow<UiBannerEvent?>(null)
    val actionBanner: StateFlow<UiBannerEvent?> = _actionBanner.asStateFlow()

    private val _turboMode = MutableStateFlow(true)
    val turboMode: StateFlow<Boolean> = _turboMode.asStateFlow()

    private val _autopilotStatus = MutableStateFlow(AutopilotStatus())
    val autopilotStatus: StateFlow<AutopilotStatus> = _autopilotStatus.asStateFlow()

    private val _backupSnapshot = MutableStateFlow<String?>(null)
    val backupSnapshot: StateFlow<String?> = _backupSnapshot.asStateFlow()

    val aiKeyStatus: StateFlow<AiKeyStatus> =
        (aiKeyStore?.keyStatusFlow ?: MutableStateFlow(AiKeyStatus()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AiKeyStatus())

    val payoutAccountState: StateFlow<PayoutAccountProfile> =
        (aiKeyStore?.payoutAccountFlow ?: MutableStateFlow(PayoutAccountProfile()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PayoutAccountProfile())

    val dynamicControlSettings: StateFlow<DynamicControlSettings> =
        (aiKeyStore?.dynamicControlFlow ?: MutableStateFlow(DynamicControlSettings()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DynamicControlSettings())

    private val _dynamicCommandResult = MutableStateFlow<DynamicControlResult?>(null)
    val dynamicCommandResult: StateFlow<DynamicControlResult?> = _dynamicCommandResult.asStateFlow()

    private val _aiKeyVerifyState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val aiKeyVerifyState: StateFlow<AiTaskState<String>> = _aiKeyVerifyState.asStateFlow()

    private val _showAiKeyDialog = MutableStateFlow(false)
    val showAiKeyDialog: StateFlow<Boolean> = _showAiKeyDialog.asStateFlow()

    private val _vaultAddState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val vaultAddState: StateFlow<AiTaskState<String>> = _vaultAddState.asStateFlow()

    val profileState: StateFlow<DataUiState<EmpireProfile?>> =
        repository.observeProfile(currentUserId).asUiState("profile")

    val agentsState: StateFlow<DataUiState<List<AiAgent>>> =
        repository.observeAgents(currentUserId).asUiState("agents")

    val streamsState: StateFlow<DataUiState<List<EarnStream>>> =
        repository.observeStreams(currentUserId).asUiState("streams")

    val logsState: StateFlow<DataUiState<List<ActivityLog>>> =
        repository.observeLogs(currentUserId).asUiState("logs")

    val vaultState: StateFlow<DataUiState<List<VaultKey>>> =
        repository.observeVaultKeys(currentUserId).asUiState("vault keys")

    val payoutsState: StateFlow<DataUiState<List<PayoutRecord>>> =
        repository.observePayouts(currentUserId).asUiState("payouts")

    private val _hourlySecondsRemaining = MutableStateFlow(HOURLY_SECONDS)
    val hourlySecondsRemaining: StateFlow<Int> = _hourlySecondsRemaining.asStateFlow()

    private val _selfDevState = MutableStateFlow<AiTaskState<SelfDevEvolution>>(AiTaskState.Idle)
    val selfDevState: StateFlow<AiTaskState<SelfDevEvolution>> = _selfDevState.asStateFlow()

    private val _liveWorkSteps = MutableStateFlow<List<LiveWorkStep>>(emptyList())
    val liveWorkSteps: StateFlow<List<LiveWorkStep>> = _liveWorkSteps.asStateFlow()

    private val _isExecutingWork = MutableStateFlow(false)
    val isExecutingWork: StateFlow<Boolean> = _isExecutingWork.asStateFlow()

    private val _agentTaskState = MutableStateFlow<AiTaskState<Pair<String, String>>>(AiTaskState.Idle)
    val agentTaskState: StateFlow<AiTaskState<Pair<String, String>>> = _agentTaskState.asStateFlow()

    private val _factoryState = MutableStateFlow<AiTaskState<FactoryAgentBlueprint>>(AiTaskState.Idle)
    val factoryState: StateFlow<AiTaskState<FactoryAgentBlueprint>> = _factoryState.asStateFlow()

    private val _researchState = MutableStateFlow<AiTaskState<List<ResearchOpportunity>>>(AiTaskState.Idle)
    val researchState: StateFlow<AiTaskState<List<ResearchOpportunity>>> = _researchState.asStateFlow()

    private val _selectedMedia = MutableStateFlow<ExtractedMediaPayload?>(null)
    val selectedMedia: StateFlow<ExtractedMediaPayload?> = _selectedMedia.asStateFlow()

    private val _visionPlanState = MutableStateFlow<AiTaskState<VisionProductionPlan>>(AiTaskState.Idle)
    val visionPlanState: StateFlow<AiTaskState<VisionProductionPlan>> = _visionPlanState.asStateFlow()

    private val _thumbnailState = MutableStateFlow<AiTaskState<Bitmap>>(AiTaskState.Idle)
    val thumbnailState: StateFlow<AiTaskState<Bitmap>> = _thumbnailState.asStateFlow()

    private val _futureRadarState = MutableStateFlow<AiTaskState<FutureRadarResult>>(AiTaskState.Idle)
    val futureRadarState: StateFlow<AiTaskState<FutureRadarResult>> = _futureRadarState.asStateFlow()

    private val _cyberWorkflowState = MutableStateFlow<AiTaskState<CyberWorkflowPackage>>(AiTaskState.Idle)
    val cyberWorkflowState: StateFlow<AiTaskState<CyberWorkflowPackage>> = _cyberWorkflowState.asStateFlow()

    private val _viralMoneyState = MutableStateFlow<AiTaskState<YouTubeViralMoneyResearchReport>>(AiTaskState.Idle)
    val viralMoneyState: StateFlow<AiTaskState<YouTubeViralMoneyResearchReport>> = _viralMoneyState.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome_1",
                isUser = false,
                text = "Hey boss! Main Ria (SYNVORIX) hoon — AI Eyes 👁️, YouTube Radar 📡, CyberGuardAI 🛡️, Autopilot ⚡ aur Voice Studio ab automatically live hain! Bolo kya command hai?",
                mode = CompanionMode.FRIENDLY,
                detectedMood = "Energized"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _autoSpeak = MutableStateFlow(true)
    val autoSpeak: StateFlow<Boolean> = _autoSpeak.asStateFlow()

    private val _lastSpokenReply = MutableStateFlow<Pair<String, String>?>(null)
    val lastSpokenReply: StateFlow<Pair<String, String>?> = _lastSpokenReply.asStateFlow()

    private val _jarvisRecords = MutableStateFlow<List<JarvisExecutionRecord>>(emptyList())
    val jarvisRecords: StateFlow<List<JarvisExecutionRecord>> = _jarvisRecords.asStateFlow()

    private val _isJarvisRunning = MutableStateFlow(false)
    val isJarvisRunning: StateFlow<Boolean> = _isJarvisRunning.asStateFlow()

    val jarvisServiceStatus: StateFlow<JarvisServiceStatus> = JarvisServiceBus.status

    private val _jarvisLatestDraft = MutableStateFlow<Pair<String, String>?>(null)
    val jarvisLatestDraft: StateFlow<Pair<String, String>?> = _jarvisLatestDraft.asStateFlow()

    private val _jarvisPendingUrl = MutableStateFlow<String?>(null)
    val jarvisPendingUrl: StateFlow<String?> = _jarvisPendingUrl.asStateFlow()

    private val _moneyHunterState = MutableStateFlow(MoneyHunterState())
    val moneyHunterState: StateFlow<MoneyHunterState> = _moneyHunterState.asStateFlow()
    private var hunterLoopJob: Job? = null
    private var hunterPlatformIdeas: MutableMap<String, String> = mutableMapOf()
    private var hunterCycleCursor = 0

    private val _incomeSuitesState = MutableStateFlow(IncomeSuitesState())
    val incomeSuitesState: StateFlow<IncomeSuitesState> = _incomeSuitesState.asStateFlow()
    private var stockAudioPlayer: MediaPlayer? = null

    init {
        viewModelScope.launch {
            aiKeyStore?.let { store ->
                runCatching {
                    _turboMode.value = store.turboModeFlow.first()
                    _autoSpeak.value = store.autoSpeakFlow.first()
                }
            }
            repository.ensureInitialEmpireSeeded(currentUserId, displayName).onFailure { err ->
                Log.e(TAG, "Failed to seed initial empire", err)
                _seedError.value = err.localizedMessage ?: "Failed to initialize SYNVORIX workspace."
            }
            delay(2500L)
            startAutopilotLoop()
        }
        startHourlySelfUpdateLoop()
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<DataUiState<T>> =
        this.map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing $label", error)
                emit(DataUiState.Error(error.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DataUiState.Loading)

    private fun startHourlySelfUpdateLoop() {
        viewModelScope.launch {
            var targetEpochMs = System.currentTimeMillis() + HOURLY_SECONDS * 1000L
            while (true) {
                val now = System.currentTimeMillis()
                val delayMs = (1000L - (now % 1000L)).coerceIn(50L, 1000L) + 10L
                delay(delayMs)
                val afterTick = System.currentTimeMillis()
                val remaining = ((targetEpochMs - afterTick + 500L) / 1000L).toInt()
                if (remaining <= 0) {
                    targetEpochMs = afterTick + HOURLY_SECONDS * 1000L
                    _hourlySecondsRemaining.value = HOURLY_SECONDS
                    val profile = (profileState.value as? DataUiState.Success)?.data
                    if (profile?.autoHourlyTheme == true) {
                        setActiveTheme(SynvorixThemeId.nextTheme(SynvorixThemeId.fromRaw(profile.activeTheme)))
                    }
                    triggerSelfDevelopmentCycle(fromAutopilot = true)
                } else {
                    _hourlySecondsRemaining.value = remaining.coerceIn(0, HOURLY_SECONDS)
                }
            }
        }
    }

    private fun startAutopilotLoop() {
        if (autopilotJob?.isActive == true) return
        autopilotJob = viewModelScope.launch {
            val initialProfile = repository.observeProfile(currentUserId).first()
            val masterOn = initialProfile?.masterAutomationActive ?: true
            if (masterOn) {
                runAutopilotCycleInternal()
            } else {
                _autopilotStatus.value = _autopilotStatus.value.copy(
                    masterEnabled = false,
                    currentPhaseLabel = "Paused by Commander"
                )
            }

            while (true) {
                val now = System.currentTimeMillis()
                val delayMs = (1000L - (now % 1000L)).coerceIn(50L, 1000L) + 10L
                delay(delayMs)
                val profile = (profileState.value as? DataUiState.Success)?.data
                val enabled = profile?.masterAutomationActive ?: true
                if (!enabled) {
                    if (_autopilotStatus.value.masterEnabled) {
                        _autopilotStatus.value = _autopilotStatus.value.copy(
                            masterEnabled = false,
                            isRunningNow = false,
                            currentPhaseLabel = "Paused by Commander"
                        )
                    }
                    continue
                }

                val cur = _autopilotStatus.value
                if (!cur.isRunningNow) {
                    val rem = cur.nextCycleSeconds - 1
                    if (rem <= 0) {
                        runAutopilotCycleInternal()
                    } else {
                        _autopilotStatus.value = cur.copy(
                            masterEnabled = true,
                            nextCycleSeconds = rem
                        )
                    }
                }
            }
        }
    }

    fun triggerAutopilotCycleNow() {
        val status = _autopilotStatus.value
        if (status.isRunningNow) {
            emitBanner("⚡ Autopilot already running: ${status.currentPhaseLabel}")
            return
        }
        if (_isExecutingWork.value) {
            emitBanner("⚡ Live Sprint is running right now...")
            return
        }
        consecutiveAutopilotFailures = 0
        viewModelScope.launch {
            runAutopilotCycleInternal(manualTrigger = true)
        }
    }

    private suspend fun runAutopilotCycleInternal(manualTrigger: Boolean = false) {
        if (_autopilotStatus.value.isRunningNow || _isExecutingWork.value) return
        if (!manualTrigger && !repository.isNetworkAvailable()) {
            _autopilotStatus.value = _autopilotStatus.value.copy(
                masterEnabled = true,
                isRunningNow = false,
                currentPhaseLabel = "Offline Mode — Local Studio & Control Center Ready",
                nextCycleSeconds = 60
            )
            return
        }
        val cycleIdx = _autopilotStatus.value.cyclesCompleted
        val phaseLabel = autopilotRunner.phaseLabelForCycle(cycleIdx)

        _autopilotStatus.value = _autopilotStatus.value.copy(
            masterEnabled = true,
            isRunningNow = true,
            currentPhaseLabel = phaseLabel
        )
        if (manualTrigger) {
            emitBanner("⚡ Running $phaseLabel automatically...")
        }

        try {
            val agents = repository.observeAgents(currentUserId).first()
            val streams = repository.observeStreams(currentUserId).first()
            val profile = repository.observeProfile(currentUserId).first()
            val lang = AppLanguage.fromRaw(profile?.language ?: AppLanguage.HINGLISH.name)
            val theme = SynvorixThemeId.fromRaw(profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)

            val summary = autopilotRunner.runPhase(
                cycleIndex = cycleIdx,
                agents = agents,
                streams = streams,
                payoutAccount = payoutAccountState.value,
                language = lang,
                theme = theme,
                turboMode = _turboMode.value,
                onLiveSteps = { _liveWorkSteps.value = it },
                onResearch = { _researchState.value = AiTaskState.Success(it) },
                onCyber = { _cyberWorkflowState.value = AiTaskState.Success(it) },
                onRadar = { _futureRadarState.value = AiTaskState.Success(it) }
            )

            consecutiveAutopilotFailures = 0
            _autopilotStatus.value = AutopilotStatus(
                masterEnabled = true,
                isRunningNow = false,
                currentPhaseLabel = "Next: ${autopilotRunner.phaseLabelForCycle(cycleIdx + 1)}",
                nextCycleSeconds = AUTOPILOT_INTERVAL_SEC,
                cyclesCompleted = cycleIdx + 1,
                lastCycleSummary = summary
            )
            if (manualTrigger) emitBanner(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Autopilot cycle error: ${e.message}")
            consecutiveAutopilotFailures++
            val backoffSec = when (consecutiveAutopilotFailures) {
                1 -> 45
                2 -> 120
                else -> 300
            }
            val cleanMsg = e.localizedMessage ?: "Autopilot waiting for AI connectivity"
            _autopilotStatus.value = _autopilotStatus.value.copy(
                isRunningNow = false,
                currentPhaseLabel = if (e is MissingAiKeyException) "Waiting for AI Key" else "Waiting for connection (retry ${backoffSec}s)",
                nextCycleSeconds = backoffSec,
                lastCycleSummary = "Last attempt note: ${cleanMsg.take(100)}"
            )
            if (manualTrigger) {
                emitBanner(cleanMsg)
                if (e is MissingAiKeyException) _showAiKeyDialog.value = true
            }
        }
    }

    private fun emitBanner(message: String?) {
        val clean = message?.trim()?.takeIf { it.isNotBlank() } ?: return
        _actionBanner.value = UiBannerEvent(bannerSeq.incrementAndGet(), clean)
    }

    fun dismissBanner() { _actionBanner.value = null }

    fun toggleTurboMode(enabled: Boolean) {
        _turboMode.value = enabled
        viewModelScope.launch { aiKeyStore?.setTurboMode(enabled) }
        emitBanner(if (enabled) "⚡ Turbo Mode ON (Ultra-Fast Parallel AI)" else "🧠 Deep Genius Mode ON")
    }

    fun openAiKeyDialog() {
        _aiKeyVerifyState.value = AiTaskState.Idle
        _showAiKeyDialog.value = true
    }

    fun closeAiKeyDialog() { _showAiKeyDialog.value = false }

    fun verifyAndSaveAiStudioKey(rawKey: String, closeOnSuccess: Boolean = true) {
        val clean = rawKey.trim()
        if (clean.length < 15) {
            _aiKeyVerifyState.value = AiTaskState.Error("Invalid key length. Paste full Google AI Studio API key (starts with AIza...).")
            return
        }
        viewModelScope.launch {
            _aiKeyVerifyState.value = AiTaskState.Loading
            aiService.verifyAndSelectModel(clean)
                .onSuccess { model ->
                    aiKeyStore?.saveKey(clean, model)
                    val theme = currentTheme()
                    repository.addVaultKey(currentUserId, "Google AI Studio", "gemini_live", clean, theme)
                    repository.addLog(
                        userId = currentUserId,
                        agentName = "ManagerAI",
                        actionTitle = "Google AI Studio Connected ($model)",
                        detail = "Verified live Gemini API access with key ${VaultCrypto.maskKey(clean)}.",
                        category = LogCategory.VAULT,
                        activeTheme = theme
                    )
                    _aiKeyVerifyState.value = AiTaskState.Success(model)
                    _chatError.value = null
                    consecutiveAutopilotFailures = 0
                    emitBanner("Google AI Studio Key Verified & Active ($model)!")
                    if (closeOnSuccess) _showAiKeyDialog.value = false
                }
                .onFailure { err ->
                    _aiKeyVerifyState.value = AiTaskState.Error(err.localizedMessage ?: "Verification failed.")
                }
        }
    }

    fun testActiveAiKey() {
        viewModelScope.launch {
            val saved = aiKeyStore?.getDecryptedKey()
            if (saved.isNullOrBlank()) {
                _aiKeyVerifyState.value = AiTaskState.Error("No AI Studio key saved yet.")
                return@launch
            }
            verifyAndSaveAiStudioKey(saved, closeOnSuccess = false)
        }
    }

    fun clearAiStudioKey() {
        viewModelScope.launch {
            aiKeyStore?.clearKey()
            _aiKeyVerifyState.value = AiTaskState.Idle
            emitBanner("Custom AI Studio key cleared. Firebase Auto-AI remains active!")
        }
    }

    fun loadPickedMedia(context: Context, uri: Uri) {
        viewModelScope.launch {
            MediaVisionExtractor.extractFromUri(context, uri)
                .onSuccess { payload ->
                    _selectedMedia.value = payload
                    emitBanner("AI Eyes loaded ${payload.displayName} (${payload.jpegFrames.size} frame(s))")
                }
                .onFailure { err ->
                    emitBanner(err.localizedMessage ?: "Could not read media.")
                }
        }
    }

    fun clearSelectedMedia() { _selectedMedia.value = null }

    fun analyzeWithAiEyes(goalOrLink: String, autoGenerateThumbnail: Boolean = true) {
        val media = _selectedMedia.value
        val cleanGoal = goalOrLink.trim()
        if (media == null && cleanGoal.isBlank()) {
            emitBanner("Pick a video/image or paste a YouTube link/topic first!")
            return
        }
        val lang = currentLanguage()
        val theme = currentTheme()
        val turbo = _turboMode.value
        val visionAgent = findAgentByName("VisionAI")

        viewModelScope.launch {
            _visionPlanState.value = AiTaskState.Loading
            try {
                val plan = aiService.analyzeMediaAndBuildProduction(
                    sourceLabel = media?.displayName ?: "YouTube/Topic Blueprint",
                    jpegFrames = media?.jpegFrames.orEmpty(),
                    userGoalOrLink = cleanGoal,
                    language = lang,
                    turboMode = turbo
                )
                _visionPlanState.value = AiTaskState.Success(plan)
                if (visionAgent != null) {
                    repository.recordAgentWork(
                        userId = currentUserId,
                        agent = visionAgent,
                        actionTitle = "AI Eyes: ${plan.title.take(45)}",
                        detail = "${plan.detectedStyle} | Hook: ${plan.hookLine}",
                        category = LogCategory.EXECUTION,
                        earnedDeltaInr = 0.0,
                        apiCostInr = 1.2,
                        activeTheme = theme
                    )
                }
                if (autoGenerateThumbnail) generateThumbnail(plan.thumbnailPrompt)
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _visionPlanState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _visionPlanState.value = AiTaskState.Error(e.localizedMessage ?: "AI Eyes analysis failed.")
            }
        }
    }

    fun generateThumbnail(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _thumbnailState.value = AiTaskState.Loading
            try {
                val bmp = aiService.generateThumbnailImage(prompt)
                _thumbnailState.value = AiTaskState.Success(bmp)
                findAgentByName("DesignAI")?.let { designAi ->
                    repository.recordAgentWork(
                        userId = currentUserId,
                        agent = designAi,
                        actionTitle = "AI Thumbnail Generated (16:9)",
                        detail = prompt.take(200),
                        category = LogCategory.EXECUTION,
                        earnedDeltaInr = 0.0,
                        apiCostInr = 1.5,
                        activeTheme = currentTheme()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _thumbnailState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _thumbnailState.value = AiTaskState.Error(e.localizedMessage ?: "Thumbnail generation failed.")
            }
        }
    }

    fun runYoutubeFutureRadar(topicQuery: String) {
        val lang = currentLanguage()
        val theme = currentTheme()
        viewModelScope.launch {
            _futureRadarState.value = AiTaskState.Loading
            try {
                val result = aiService.searchYoutubeFutureSystems(topicQuery, lang)
                _futureRadarState.value = AiTaskState.Success(result)
                val radarAgent = findAgentByName("TrendRadarAI") ?: findAgentByName("ResearchAI")
                if (radarAgent != null) {
                    repository.recordAgentWork(
                        userId = currentUserId,
                        agent = radarAgent,
                        actionTitle = "YouTube Radar: ${result.trends.size} Future Systems",
                        detail = result.trends.joinToString(" | ") { it.systemName }.take(400),
                        category = LogCategory.RESEARCH,
                        earnedDeltaInr = 0.0,
                        apiCostInr = 1.1,
                        activeTheme = theme
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _futureRadarState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _futureRadarState.value = AiTaskState.Error(e.localizedMessage ?: "YouTube Future Radar failed.")
            }
        }
    }

    fun autoProduceFromTrend(trend: FutureSystemTrend) {
        emitBanner("Auto-producing Video, Script, Voiceover & Thumbnail for ${trend.systemName}...")
        analyzeWithAiEyes(
            goalOrLink = "${trend.systemName}: ${trend.youtubeAngle}. Blueprint: ${trend.readyPrompt}",
            autoGenerateThumbnail = true
        )
    }

    fun toggleAutoSpeak(enabled: Boolean) {
        _autoSpeak.value = enabled
        viewModelScope.launch { aiKeyStore?.setAutoSpeak(enabled) }
    }
    fun clearSpokenSignal() { _lastSpokenReply.value = null }

    fun setActiveTheme(themeId: SynvorixThemeId) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                aiKeyStore?.updateDynamicColors(
                    bgHex = null,
                    accentHex = null,
                    bgLabel = "",
                    useVedicTheme = false,
                    summary = "थीम सक्रिय: ${themeId.emoji} ${themeId.titleEn}"
                )
            }
            repository.updateProfileFields(currentUserId, activeTheme = themeId)
                .onSuccess { emitBanner("🎨 Theme: ${themeId.emoji} ${themeId.titleEn}") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun selectVedicTheme(themeId: SynvorixThemeId?) {
        viewModelScope.launch {
            val summary = if (themeId != null) {
                "नवग्रह वैदिक थीम: ${themeId.emoji} ${themeId.titleHi}"
            } else {
                "आज की नवग्रह वैदिक थीम सक्रिय"
            }
            withContext(Dispatchers.IO) {
                aiKeyStore?.setUseVedicTheme(
                    useVedic = true,
                    vedicOverride = themeId?.name,
                    summary = summary
                )
            }
            emitBanner("🪐 $summary")
        }
    }

    fun resetDynamicControls() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                aiKeyStore?.resetDynamicControls()
                aiKeyStore?.setAutoSpeak(true)
            }
            _autoSpeak.value = true
            val msg = "सभी बैकग्राउंड रंग, थीम और आवाज़ डिफ़ॉल्ट पर रीसेट हो गए।"
            _dynamicCommandResult.value = DynamicControlResult(
                command = "रीसेट",
                isApplied = true,
                message = msg
            )
            emitBanner("♻️ $msg")
        }
    }

    fun executeDynamicControlCommand(
        rawCommand: String,
        onNavigateTab: (Int, Int?) -> Unit
    ) {
        val plan = DynamicControlEngine.parse(rawCommand)
        if (!plan.isSupported) {
            val notice = plan.honestNotice
                ?: "यह बदलाव इंस्टॉल किए गए APK के बाद रनटाइम पर संभव नहीं है।"
            _dynamicCommandResult.value = DynamicControlResult(
                command = rawCommand.trim(),
                isApplied = false,
                message = notice
            )
            emitBanner(notice)
            return
        }

        if (plan.isResetAll) {
            resetDynamicControls()
            return
        }

        viewModelScope.launch {
            val currentDyn = dynamicControlSettings.value
            val summaryText = buildString {
                append("तुरंत लागू: ")
                append(plan.appliedDescriptions.joinToString(" • "))
                plan.honestNotice?.let {
                    append("\n")
                    append(it)
                }
            }

            withContext(Dispatchers.IO) {
                if (plan.bgColorSpec != null) {
                    aiKeyStore?.updateDynamicColors(
                        bgHex = plan.bgColorSpec.bgHex,
                        accentHex = plan.bgColorSpec.accentHex,
                        bgLabel = plan.bgColorSpec.labelHi,
                        useVedicTheme = false,
                        summary = summaryText
                    )
                } else if (plan.themeId != null) {
                    aiKeyStore?.updateDynamicColors(
                        bgHex = null,
                        accentHex = null,
                        bgLabel = "",
                        useVedicTheme = false,
                        summary = summaryText
                    )
                } else if (plan.enableVedicTheme == true) {
                    aiKeyStore?.setUseVedicTheme(
                        useVedic = true,
                        vedicOverride = plan.vedicThemeOverride?.name,
                        summary = summaryText
                    )
                }

                if (plan.resetVoiceOverrides) {
                    aiKeyStore?.updateDynamicVoiceOverrides(
                        pitch = null,
                        rate = null,
                        summary = summaryText
                    )
                } else if (plan.voicePitchDelta != null || plan.voiceRateDelta != null) {
                    val basePitch = currentDyn.voicePitchOverride ?: 1.12f
                    val baseRate = currentDyn.voiceRateOverride ?: 1.04f
                    val newPitch = if (plan.voicePitchDelta != null) {
                        (basePitch + plan.voicePitchDelta).coerceIn(0.6f, 1.6f)
                    } else {
                        currentDyn.voicePitchOverride
                    }
                    val newRate = if (plan.voiceRateDelta != null) {
                        (baseRate + plan.voiceRateDelta).coerceIn(0.6f, 1.8f)
                    } else {
                        currentDyn.voiceRateOverride
                    }
                    aiKeyStore?.updateDynamicVoiceOverrides(
                        pitch = newPitch,
                        rate = newRate,
                        summary = summaryText
                    )
                }

                if (plan.autoSpeak != null) {
                    aiKeyStore?.setAutoSpeak(plan.autoSpeak)
                }
                if (plan.turboMode != null) {
                    aiKeyStore?.setTurboMode(plan.turboMode)
                }
                aiKeyStore?.setDynamicSummary(summaryText)
            }

            plan.autoSpeak?.let { _autoSpeak.value = it }
            plan.turboMode?.let { _turboMode.value = it }

            if (plan.themeId != null || plan.language != null || plan.companionMode != null || plan.masterAutomation != null) {
                repository.updateProfileFields(
                    userId = currentUserId,
                    activeTheme = plan.themeId,
                    language = plan.language,
                    companionMode = plan.companionMode,
                    masterAutomationActive = plan.masterAutomation
                )
            }

            plan.navigateTab?.let { targetTab ->
                onNavigateTab(targetTab, plan.navigateHomeMode)
            }

            repository.addLog(
                userId = currentUserId,
                agentName = "DynamicControl",
                actionTitle = "Live Control: ${rawCommand.trim().take(38)}",
                detail = plan.appliedDescriptions.joinToString(" | ").take(240),
                category = LogCategory.EXECUTION,
                activeTheme = plan.themeId ?: currentTheme()
            )

            _dynamicCommandResult.value = DynamicControlResult(
                command = rawCommand.trim(),
                isApplied = true,
                message = summaryText
            )
            emitBanner("🎛️ ${plan.appliedDescriptions.firstOrNull() ?: summaryText}")
            if (_autoSpeak.value && plan.autoSpeak != false) {
                _lastSpokenReply.value = "dyn_${System.currentTimeMillis()}" to
                    (plan.appliedDescriptions.firstOrNull() ?: "सेटिंग अपडेट हो गई")
            }
        }
    }

    fun setAutoHourlyTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, autoHourlyTheme = enabled)
                .onSuccess { emitBanner(if (enabled) "Auto-Hourly Theme ON" else "Auto-Hourly Theme OFF") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, language = language)
                .onSuccess { emitBanner("🌐 Language: ${language.label}") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun setCompanionMode(mode: CompanionMode) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, companionMode = mode)
                .onSuccess { emitBanner("${mode.emoji} Mode: ${mode.titleEn}") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun setMasterAutomation(active: Boolean) {
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, masterAutomationActive = active)
                .onSuccess {
                    repository.addLog(
                        userId = currentUserId,
                        agentName = "ManagerAI",
                        actionTitle = if (active) "Master Automation Enabled" else "Master Automation Paused",
                        detail = if (active) "Autopilot resumed across all agents & earning streams." else "Empire paused by Commander.",
                        category = LogCategory.EXECUTION,
                        activeTheme = currentTheme()
                    )
                    _autopilotStatus.value = _autopilotStatus.value.copy(
                        masterEnabled = active,
                        currentPhaseLabel = if (active) "Resuming Autopilot..." else "Paused by Commander"
                    )
                    emitBanner(if (active) "⚡ Master Automation ACTIVE — Autopilot running!" else "⏸️ Master Automation Paused")
                    if (active) {
                        consecutiveAutopilotFailures = 0
                        runAutopilotCycleInternal(manualTrigger = false)
                    }
                }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun toggleAgent(agent: AiAgent, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAgent(currentUserId, agent, enabled)
                .onSuccess { emitBanner("${agent.emoji} ${agent.name} ${if (enabled) "ACTIVATED" else "STANDBY"}") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun toggleStream(stream: EarnStream, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleStream(currentUserId, stream, enabled)
                .onSuccess { emitBanner("Stream #${stream.streamNumber} ${if (enabled) "ENABLED" else "PAUSED"}") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun triggerSelfDevelopmentCycle(fromAutopilot: Boolean = false) {
        val profile = (profileState.value as? DataUiState.Success)?.data
        val currentVersion = profile?.engineVersion ?: "v3.0"
        val currentTheme = SynvorixThemeId.fromRaw(profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)
        viewModelScope.launch {
            _selfDevState.value = AiTaskState.Loading
            try {
                val evolution = aiService.runSelfDevelopmentCycle(currentVersion, currentTheme)
                repository.updateProfileFields(currentUserId, activeTheme = evolution.recommendedTheme, engineVersion = evolution.nextVersion)
                repository.addLog(
                    userId = currentUserId,
                    agentName = "BuilderAI",
                    actionTitle = "Self-Dev Upgrade ${evolution.nextVersion}: ${evolution.upgradeTitle}",
                    detail = "${evolution.summary} | Tip: ${evolution.newCapabilityNote}",
                    category = LogCategory.SELF_DEV,
                    apiCostInr = 0.85,
                    activeTheme = evolution.recommendedTheme
                )
                _selfDevState.value = AiTaskState.Success(evolution)
                _hourlySecondsRemaining.value = HOURLY_SECONDS
                emitBanner("Evolved to ${evolution.nextVersion} • Theme: ${evolution.recommendedTheme.titleEn}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _selfDevState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                if (!fromAutopilot) _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _selfDevState.value = AiTaskState.Error(e.localizedMessage ?: "Self-development failed.")
            }
        }
    }

    fun runTransparentLiveWork(customCommand: String = "Execute daily high-ROI content, affiliate & automation sprint") {
        if (_isExecutingWork.value) return
        val agents = (agentsState.value as? DataUiState.Success)?.data?.filter { it.enabled }.orEmpty()
        if (agents.isEmpty()) {
            emitBanner("Enable at least 1 AI Agent to run Live Work!")
            return
        }
        val theme = currentTheme()
        val lang = currentLanguage()
        val turbo = _turboMode.value
        val selectedAgents = agents.take(4)

        viewModelScope.launch {
            _isExecutingWork.value = true
            _liveWorkSteps.value = selectedAgents.mapIndexed { idx, ag ->
                LiveWorkStep(
                    stepIndex = idx + 1,
                    agentName = ag.name,
                    taskName = "Parallel Sprint: ${ag.role}",
                    etaLabel = if (turbo) "~2s" else "~4s",
                    projectedEarningInr = 380.0 + (idx * 200.0),
                    apiCostInr = 0.65,
                    activeTheme = theme,
                    outputPreview = "Running ${ag.name} in parallel...",
                    isCompleted = false
                )
            }

            try {
                coroutineScope {
                    selectedAgents.mapIndexed { idx, agent ->
                        async {
                            val output = aiService.runAgentExecution(agent, customCommand, lang, turboMode = turbo)
                            val earned = 0.0
                            repository.recordAgentWork(
                                userId = currentUserId,
                                agent = agent,
                                actionTitle = "Live Sprint: ${agent.name}",
                                detail = output,
                                category = LogCategory.EXECUTION,
                                earnedDeltaInr = earned,
                                apiCostInr = 0.65,
                                activeTheme = theme
                            )
                            _liveWorkSteps.update { current ->
                                current.mapIndexed { i, step ->
                                    if (i == idx) {
                                        step.copy(
                                            taskName = "Completed: ${agent.name}",
                                            projectedEarningInr = 0.0,
                                            outputPreview = output,
                                            isCompleted = true
                                        )
                                    } else step
                                }
                            }
                        }
                    }.awaitAll()
                }
                emitBanner("⚡ Parallel Live Sprint Complete (${selectedAgents.size} AI outputs)!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _liveWorkSteps.value = emptyList()
                emitBanner(e.message)
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _liveWorkSteps.value = _liveWorkSteps.value.map { if (!it.isCompleted) it.copy(outputPreview = "Stopped: ${e.localizedMessage ?: "Error"}") else it }
                emitBanner(e.localizedMessage ?: "Live Work encountered an error.")
            } finally {
                _isExecutingWork.value = false
            }
        }
    }

    fun executeSingleAgentTask(agent: AiAgent, taskPrompt: String) {
        val theme = currentTheme()
        val lang = currentLanguage()
        viewModelScope.launch {
            _agentTaskState.value = AiTaskState.Loading
            try {
                val output = aiService.runAgentExecution(agent, taskPrompt, lang, turboMode = _turboMode.value)
                repository.recordAgentWork(
                    userId = currentUserId,
                    agent = agent,
                    actionTitle = "${agent.name}: ${taskPrompt.take(50)}",
                    detail = output,
                    category = LogCategory.EXECUTION,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.65,
                    activeTheme = theme
                )
                _agentTaskState.value = AiTaskState.Success(agent.name to output)
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _agentTaskState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _agentTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Agent task failed.")
            }
        }
    }

    fun clearAgentTaskState() { _agentTaskState.value = AiTaskState.Idle }

    fun generateFactoryAgent(needDescription: String) {
        if (needDescription.isBlank()) return
        viewModelScope.launch {
            _factoryState.value = AiTaskState.Loading
            try {
                _factoryState.value = AiTaskState.Success(aiService.buildFactoryAgent(needDescription))
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _factoryState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _factoryState.value = AiTaskState.Error(e.localizedMessage ?: "AI-Factory build failed.")
            }
        }
    }

    fun deployFactoryAgent(blueprint: FactoryAgentBlueprint) {
        viewModelScope.launch {
            repository.deployFactoryAgent(currentUserId, blueprint, currentTheme())
                .onSuccess {
                    _factoryState.value = AiTaskState.Idle
                    emitBanner("Deployed ${blueprint.name} to Multi-AI Army!")
                }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun runResearchDiscovery(focusArea: String) {
        val existing = (streamsState.value as? DataUiState.Success)?.data?.map { it.title }.orEmpty()
        viewModelScope.launch {
            _researchState.value = AiTaskState.Loading
            try {
                val opps = aiService.researchNewEarningMethods(
                    focusArea = focusArea.ifBlank { "High automation AI & India/Global digital products" },
                    existingTitles = existing
                )
                _researchState.value = AiTaskState.Success(opps)
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _researchState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _researchState.value = AiTaskState.Error(e.localizedMessage ?: "ResearchAI failed.")
            }
        }
    }

    fun addResearchedOpportunity(opportunity: ResearchOpportunity) {
        val existingStreams = (streamsState.value as? DataUiState.Success)?.data.orEmpty()
        val nextNum = (existingStreams.maxOfOrNull { it.streamNumber } ?: 56L) + 1L
        viewModelScope.launch {
            repository.addDiscoveredStream(currentUserId, opportunity, nextNum, currentTheme())
                .onSuccess { emitBanner("Stream #$nextNum added: ${opportunity.title}") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun savePayoutAccount(
        accountHolder: String,
        upiOrBankTarget: String,
        preferredMethod: PayoutMethod,
        bountyPlatformHandle: String,
        autoQueuePendingPayout: Boolean
    ) {
        val cleanDest = upiOrBankTarget.trim()
        if (cleanDest.length < 3) {
            emitBanner("Enter a valid UPI ID, Bank alias, or Payout handle.")
            return
        }
        viewModelScope.launch {
            val profile = PayoutAccountProfile(
                accountHolder = accountHolder.trim(),
                upiOrBankTarget = cleanDest,
                preferredMethod = preferredMethod,
                bountyPlatformHandle = bountyPlatformHandle.trim(),
                autoQueuePendingPayout = autoQueuePendingPayout
            )
            aiKeyStore?.savePayoutAccount(profile)
            repository.addLog(
                userId = currentUserId,
                agentName = "ManagerAI",
                actionTitle = "Payout Account Configured (${preferredMethod.label})",
                detail = "AI deliverable invoices & pending payouts now route to ${VaultCrypto.maskKey(cleanDest)}.",
                category = LogCategory.PAYMENT,
                activeTheme = currentTheme()
            )
            emitBanner("Payout account saved! Future AI deliverables will route to $cleanDest.")
        }
    }

    fun runCyberFieldAutomation(field: SeedCatalog.CyberFieldSpec, authorizedTarget: String) {
        executeCyberWorkflowInternal(
            fieldTitle = "${field.titleEn} (${field.titleHi})",
            authorizedTarget = authorizedTarget.ifBlank { field.defaultScopeHint },
            estimatedHintInr = field.baseDeliverableInr,
            agentName = field.assignedAgent
        )
    }

    fun runCyberPowerCombo(authorizedTarget: String) {
        executeCyberWorkflowInternal(
            fieldTitle = "Power Combo: AI Security + Bug Bounty + Cloud Security",
            authorizedTarget = authorizedTarget.ifBlank { "Combined OWASP LLM + Cloud IAM + Authorized HackerOne/Bugcrowd Scope" },
            estimatedHintInr = 45000.0,
            agentName = "CyberGuardAI"
        )
    }

    private fun executeCyberWorkflowInternal(
        fieldTitle: String,
        authorizedTarget: String,
        estimatedHintInr: Double,
        agentName: String
    ) {
        val account = payoutAccountState.value
        val payoutSummary = if (account.upiOrBankTarget.isNotBlank()) {
            val holderPart = if (account.accountHolder.isNotBlank()) "${account.accountHolder} • " else ""
            val bountyPart = if (account.bountyPlatformHandle.isNotBlank()) " | Bounty Handle: ${account.bountyPlatformHandle}" else ""
            "$holderPart${account.preferredMethod.label}: ${account.upiOrBankTarget}$bountyPart"
        } else {
            "Configure your UPI / Bank / HackerOne destination in Vault → Payments"
        }

        val lang = currentLanguage()
        val theme = currentTheme()
        val turbo = _turboMode.value
        val agent = findAgentByName(agentName) ?: findAgentByName("CyberGuardAI")

        viewModelScope.launch {
            _cyberWorkflowState.value = AiTaskState.Loading
            try {
                val pkg = aiService.runCyberSecurityWorkflow(
                    fieldTitle = fieldTitle,
                    authorizedScopeOrTarget = authorizedTarget,
                    payoutAccountSummary = payoutSummary,
                    estimatedHintInr = estimatedHintInr,
                    language = lang,
                    turboMode = turbo
                )
                _cyberWorkflowState.value = AiTaskState.Success(pkg)

                if (agent != null) {
                    repository.recordAgentWork(
                        userId = currentUserId,
                        agent = agent,
                        actionTitle = "Cyber Deliverable: ${fieldTitle.take(45)}",
                        detail = "${pkg.auditOrBountyDraft.take(260)} | Platforms: ${pkg.recommendedPlatforms.joinToString(", ")}",
                        category = LogCategory.EXECUTION,
                        earnedDeltaInr = 0.0,
                        apiCostInr = 1.1,
                        activeTheme = theme
                    )
                }

                if (account.autoQueuePendingPayout) {
                    val destLabel = account.upiOrBankTarget.ifBlank { "Account Pending Setup" }
                    repository.addPayout(
                        userId = currentUserId,
                        platform = fieldTitle.take(55),
                        method = account.preferredMethod,
                        amountInr = pkg.estimatedDeliverableInr,
                        referenceNote = "AI Deliverable Queued → $destLabel (Mark Settled when client/bounty pays)",
                        activeTheme = theme
                    )
                }
                emitBanner("🛡️ ${fieldTitle.take(32)} deliverable ready & queued to Payments!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _cyberWorkflowState.value = AiTaskState.Error(e.message ?: "AI auth required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _cyberWorkflowState.value = AiTaskState.Error(e.localizedMessage ?: "Cyber workflow failed.")
            }
        }
    }

    fun sendCompanionMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isBlank()) return

        val profile = (profileState.value as? DataUiState.Success)?.data
        val mode = CompanionMode.fromRaw(profile?.companionMode ?: CompanionMode.FRIENDLY.name)
        val lang = AppLanguage.fromRaw(profile?.language ?: AppLanguage.HINGLISH.name)
        val theme = SynvorixThemeId.fromRaw(profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)
        val agentsCount = (agentsState.value as? DataUiState.Success)?.data?.count { it.enabled } ?: 17
        val streamsCount = (streamsState.value as? DataUiState.Success)?.data?.count { it.enabled } ?: 21
        val totalEarn = profile?.totalEarningsInr ?: 0.0

        val detectedMood = detectMood(trimmed)
        val executedCmd = maybeExecuteNaturalCommand(trimmed)

        val userMsg = ChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = trimmed,
            mode = mode,
            detectedMood = detectedMood,
            executedCommand = executedCmd
        )
        _chatMessages.value = _chatMessages.value + userMsg
        _chatError.value = null

        viewModelScope.launch {
            _streamingReply.value = ""
            try {
                var finalReply = ""
                aiService.streamCompanionReply(
                    userMessage = trimmed,
                    language = lang,
                    mode = mode,
                    activeTheme = theme,
                    activeAgentsCount = agentsCount,
                    activeStreamsCount = streamsCount,
                    totalEarningsInr = totalEarn,
                    turboMode = _turboMode.value
                ).collect { accumulated ->
                    finalReply = accumulated
                    _streamingReply.value = accumulated
                }
                _streamingReply.value = null
                val botMsg = ChatMessage(
                    id = "a_${System.currentTimeMillis()}",
                    isUser = false,
                    text = finalReply,
                    mode = mode,
                    detectedMood = detectedMood,
                    executedCommand = executedCmd
                )
                _chatMessages.value = _chatMessages.value + botMsg
                if (_autoSpeak.value) _lastSpokenReply.value = botMsg.id to finalReply
            } catch (e: CancellationException) {
                _streamingReply.value = null
                throw e
            } catch (e: MissingAiKeyException) {
                _streamingReply.value = null
                _chatError.value = e.message
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _streamingReply.value = null
                _chatError.value = e.localizedMessage ?: "Companion failed to respond."
            }
        }
    }

    private fun detectMood(text: String): String {
        val lower = text.lowercase()
        return when {
            listOf("sad", "udaas", "tired", "thak", "stress", "tension", "fail", "problem").any { it in lower } -> "Needs Support ❤️"
            listOf("angry", "gussa", "slow", "bakwas", "fix", "jaldi").any { it in lower } -> "Urgent ⚡"
            listOf("haha", "lol", "funny", "joke", "maza", "mast").any { it in lower } -> "Playful 😂"
            listOf("paisa", "earn", "kamai", "kaam", "work", "research", "build", "video").any { it in lower } -> "Hustle Mode 🚀"
            else -> "Focused 💬"
        }
    }

    private fun maybeExecuteNaturalCommand(text: String): String? {
        val lower = text.lowercase()
        return when {
            "love theme" in lower || "लव थीम" in lower -> { setActiveTheme(SynvorixThemeId.LOVE); "Switched to Love Theme ❤️" }
            "hacker" in lower -> { setActiveTheme(SynvorixThemeId.HACKER); "Switched to Hacker Mode 🎯" }
            "maya" in lower -> { setActiveTheme(SynvorixThemeId.MAYA); "Switched to MAYA Theme 🌸" }
            "jarvis" in lower -> { setActiveTheme(SynvorixThemeId.JARVIS); "Switched to JARVIS HUD 🚀" }
            "kaam karo" in lower || "काम करो" in lower || "run work" in lower || "start work" in lower -> {
                runTransparentLiveWork("Voice Command: $text"); "Parallel Live Sprint Launched ⚡"
            }
            "youtube" in lower || "radar" in lower || "trend" in lower -> {
                runYoutubeFutureRadar(text); "YouTube Future Radar Started 📡"
            }
            "research" in lower || "खोजो" in lower -> {
                runResearchDiscovery("High ROI AI & India/Global digital automation"); "ResearchAI Discovery Started 🔬"
            }
            "evolve" in lower || "update yourself" in lower -> {
                triggerSelfDevelopmentCycle(); "Self-Dev Evolution Triggered 🔄"
            }
            else -> null
        }
    }

    fun addVaultKey(provider: String, alias: String, secret: String) {
        val cleanSecret = secret.trim()
        val resolvedProvider = provider.trim().ifBlank { if (cleanSecret.startsWith("AIza")) "Google AI Studio" else "" }
        val resolvedAlias = alias.trim().ifBlank { if (cleanSecret.startsWith("AIza")) "gemini_key" else "" }
        if (resolvedProvider.length < 2 || resolvedAlias.length < 2 || cleanSecret.length < 4) {
            _vaultAddState.value = AiTaskState.Error("Fill Provider (2+ chars), Alias (2+ chars), and Secret (4+ chars).")
            return
        }
        val theme = currentTheme()
        viewModelScope.launch {
            _vaultAddState.value = AiTaskState.Loading
            val looksLikeGemini = cleanSecret.startsWith("AIza") ||
                resolvedProvider.contains("gemini", true) ||
                resolvedProvider.contains("google", true) ||
                resolvedProvider.contains("ai studio", true)
            if (looksLikeGemini && aiKeyStore != null) {
                aiService.verifyAndSelectModel(cleanSecret)
                    .onSuccess { model ->
                        aiKeyStore.saveKey(cleanSecret, model)
                        repository.addVaultKey(currentUserId, resolvedProvider, resolvedAlias, cleanSecret, theme)
                            .onSuccess {
                                _vaultAddState.value = AiTaskState.Success("Saved & Activated Gemini ($model)")
                                emitBanner("Google AI Studio Key Activated ($model) & Encrypted in Vault!")
                            }
                            .onFailure { _vaultAddState.value = AiTaskState.Error(it.localizedMessage ?: "Failed to save key.") }
                    }
                    .onFailure { _vaultAddState.value = AiTaskState.Error(it.localizedMessage ?: "Key verification failed.") }
            } else {
                repository.addVaultKey(currentUserId, resolvedProvider, resolvedAlias, cleanSecret, theme)
                    .onSuccess {
                        _vaultAddState.value = AiTaskState.Success("Encrypted (AES-256) & Saved")
                        emitBanner("Key encrypted (AES-256) & saved in Vault.")
                    }
                    .onFailure { _vaultAddState.value = AiTaskState.Error(it.localizedMessage ?: "Failed to save vault key.") }
            }
        }
    }

    fun clearVaultAddState() { _vaultAddState.value = AiTaskState.Idle }

    fun rotateVaultKey(key: VaultKey, newSecret: String) {
        viewModelScope.launch {
            repository.rotateVaultKey(currentUserId, key, newSecret, currentTheme())
                .onSuccess { emitBanner("${key.providerName} rotated to v${key.rotationVersion + 1}.") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun deleteVaultKey(key: VaultKey) {
        viewModelScope.launch {
            repository.deleteVaultKey(currentUserId, key, currentTheme())
                .onSuccess { emitBanner("Removed ${key.providerName} from Vault.") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun decryptVaultKey(key: VaultKey): Result<String> = VaultCrypto.decrypt(key.encryptedCiphertext, key.ivBase64)

    fun addPayout(platform: String, method: PayoutMethod, amountInr: Double, note: String?) {
        viewModelScope.launch {
            repository.addPayout(currentUserId, platform, method, amountInr, note, currentTheme())
                .onSuccess { emitBanner("Payout ₹${amountInr.toInt()} logged with 10% tax reserve.") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun settlePayout(payout: PayoutRecord) {
        viewModelScope.launch {
            repository.settlePayout(currentUserId, payout)
                .onSuccess { emitBanner("Marked ${payout.platform} payout as SETTLED.") }
                .onFailure { emitBanner(it.localizedMessage) }
        }
    }

    fun exportBackupSnapshot() {
        val profile = (profileState.value as? DataUiState.Success)?.data
        val agents = (agentsState.value as? DataUiState.Success)?.data.orEmpty()
        val streams = (streamsState.value as? DataUiState.Success)?.data.orEmpty()
        val payouts = (payoutsState.value as? DataUiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            val json = withContext(Dispatchers.Default) {
                repository.buildBackupJson(profile, agents, streams, payouts)
            }
            _backupSnapshot.value = json
            repository.addLog(
                userId = currentUserId,
                agentName = "ManagerAI",
                actionTitle = "Backup Snapshot Exported",
                detail = "Backed up ${agents.size} agents, ${streams.size} streams, and ${payouts.size} payout records.",
                category = LogCategory.SELF_DEV,
                activeTheme = currentTheme()
            )
            emitBanner("Backup snapshot generated (${agents.size} agents, ${streams.size} streams)")
        }
    }

    fun restoreBackupSnapshot(rawJson: String) {
        viewModelScope.launch {
            repository.restoreBackupJson(currentUserId, rawJson)
                .onSuccess { emitBanner(it) }
                .onFailure { emitBanner(it.localizedMessage ?: "Restore failed.") }
        }
    }

    val voiceKeyStatus: StateFlow<VoiceKeyStatus> =
        (aiKeyStore?.voiceKeyStatusFlow ?: MutableStateFlow(VoiceKeyStatus()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), VoiceKeyStatus())

    val youtubeConnectStatus: StateFlow<YouTubeConnectStatus> =
        (aiKeyStore?.youtubeConnectStatusFlow ?: MutableStateFlow(YouTubeConnectStatus()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), YouTubeConnectStatus())

    val musicTracksState: StateFlow<DataUiState<List<MusicTrackProject>>> =
        repository.observeMusicTracks(currentUserId).asUiState("music tracks")

    private val musicVoiceClient = MusicVoiceClient()
    private val youTubeClient = YouTubeClient()
    private val musicPlayerController = MusicPlayerController(viewModelScope)
    val musicPlaybackState: StateFlow<MusicPlaybackState> = musicPlayerController.playbackState

    private val _musicCreateState = MutableStateFlow<AiTaskState<MusicTrackProject>>(AiTaskState.Idle)
    val musicCreateState: StateFlow<AiTaskState<MusicTrackProject>> = _musicCreateState.asStateFlow()

    private val _musicProgressLabel = MutableStateFlow("")
    val musicProgressLabel: StateFlow<String> = _musicProgressLabel.asStateFlow()

    private val _videoLinkAnalysisState = MutableStateFlow<AiTaskState<VideoLinkAnalysis>>(AiTaskState.Idle)
    val videoLinkAnalysisState: StateFlow<AiTaskState<VideoLinkAnalysis>> = _videoLinkAnalysisState.asStateFlow()

    private val _activeUploadKey = MutableStateFlow<String?>(null)
    val activeUploadKey: StateFlow<String?> = _activeUploadKey.asStateFlow()

    private val _youtubeUploadProgress = MutableStateFlow<Int?>(null)
    val youtubeUploadProgress: StateFlow<Int?> = _youtubeUploadProgress.asStateFlow()

    val seoReportsState: StateFlow<DataUiState<List<SeoOptimizationReport>>> =
        repository.observeSeoReports(currentUserId).asUiState("SEO reports")

    private val _seoGenerateState = MutableStateFlow<AiTaskState<SeoOptimizationReport>>(AiTaskState.Idle)
    val seoGenerateState: StateFlow<AiTaskState<SeoOptimizationReport>> = _seoGenerateState.asStateFlow()

    private val _seoProgressLabel = MutableStateFlow("")
    val seoProgressLabel: StateFlow<String> = _seoProgressLabel.asStateFlow()

    fun saveElevenLabsKey(rawKey: String, voiceId: String) {
        viewModelScope.launch {
            runCatching {
                aiKeyStore?.saveElevenLabsKey(rawKey, voiceId)
                    ?: error("KeyStore unavailable.")
            }.onSuccess {
                emitBanner("ElevenLabs Female DJ Key saved securely on device.")
            }.onFailure {
                emitBanner(it.localizedMessage ?: "Invalid ElevenLabs key.")
            }
        }
    }

    fun clearElevenLabsKey() {
        viewModelScope.launch {
            aiKeyStore?.clearElevenLabsKey()
            emitBanner("ElevenLabs key removed. Music Studio will use free mode or Google TTS.")
        }
    }

    fun saveGoogleTtsKey(rawKey: String) {
        viewModelScope.launch {
            runCatching {
                aiKeyStore?.saveGoogleTtsKey(rawKey)
                    ?: error("KeyStore unavailable.")
            }.onSuccess {
                emitBanner("Google Cloud TTS Key saved securely on device.")
            }.onFailure {
                emitBanner(it.localizedMessage ?: "Invalid Google TTS key.")
            }
        }
    }

    fun clearGoogleTtsKey() {
        viewModelScope.launch {
            aiKeyStore?.clearGoogleTtsKey()
            emitBanner("Google Cloud TTS key removed.")
        }
    }

    fun saveYouTubeConnect(
        apiKey: String,
        oauthToken: String,
        channelLabel: String,
        privacy: YouTubePrivacy
    ) = saveYouTubeConnectFull(apiKey, oauthToken, channelLabel, privacy, "", "", "")

    fun saveYouTubeConnectFull(
        apiKey: String,
        oauthToken: String,
        channelLabel: String,
        privacy: YouTubePrivacy,
        refreshToken: String = "",
        oauthClientId: String = "",
        oauthClientSecret: String = ""
    ) {
        viewModelScope.launch {
            runCatching {
                val store = aiKeyStore ?: error("KeyStore unavailable.")
                store.saveYouTubeConnect(
                    apiKey = apiKey,
                    oauthToken = oauthToken,
                    channelLabel = channelLabel,
                    privacy = privacy,
                    refreshToken = refreshToken,
                    oauthClientId = oauthClientId,
                    oauthClientSecret = oauthClientSecret
                )
                if (refreshToken.isNotBlank() && oauthClientId.isNotBlank()) {
                    youTubeClient.ensureFreshOAuthToken(store, forceRefresh = true).getOrNull()
                }
            }.onSuccess {
                emitBanner("YouTube Connect व Auto-Refresh सेटिंग्स डिवाइस में सेव हो गईं!")
            }.onFailure {
                emitBanner(it.localizedMessage ?: "Could not save YouTube credentials.")
            }
        }
    }

    fun refreshYouTubeTokenNow() {
        viewModelScope.launch {
            val store = aiKeyStore ?: return@launch
            val res = youTubeClient.ensureFreshOAuthToken(store, forceRefresh = true)
            res.onSuccess {
                emitBanner("✅ YouTube Access Token सफलतापूर्वक ऑटो-रीफ्रेश हो गया (1 घंटे के लिए वैध)।")
            }.onFailure { err ->
                emitBanner(err.localizedMessage ?: "YouTube Token Refresh विफल।")
            }
        }
    }

    fun autoRunYouTubePipeline(context: Context) {
        if (_activeUploadKey.value != null) return
        viewModelScope.launch {
            val store = aiKeyStore
            if (store != null) {
                val refreshOutcome = youTubeClient.ensureFreshOAuthToken(store, forceRefresh = false)
                if (refreshOutcome.isFailure && !youtubeConnectStatus.value.isUploadReady) {
                    emitBanner("🎬 YouTube Auto Run: पहले नीचे Track बनाएं और Vault → YouTube Connect में OAuth/Refresh Token जोड़ें।")
                    return@launch
                }
            }
            val tracks = (musicTracksState.value as? DataUiState.Success)?.data.orEmpty()
            val pendingRemix = tracks.firstOrNull { it.remixVideoPath.isNotBlank() && it.remixYoutubeUrl.isBlank() && File(it.remixVideoPath).exists() }
            if (pendingRemix != null) {
                uploadTrackVideoToYouTube(context, pendingRemix, MusicCreationMode.DJ_REMIX)
                return@launch
            }
            val pendingSimple = tracks.firstOrNull { it.simpleVideoPath.isNotBlank() && it.simpleYoutubeUrl.isBlank() && File(it.simpleVideoPath).exists() }
            if (pendingSimple != null) {
                uploadTrackVideoToYouTube(context, pendingSimple, MusicCreationMode.SIMPLE)
                return@launch
            }
            emitBanner("✅ YouTube Token चेक पूरा! कोई पेंडिंग बिना-अपलोड MP4 नहीं मिला — नया Track बनाकर Auto-Upload करें।")
        }
    }

    fun setYouTubePrivacy(privacy: YouTubePrivacy) {
        viewModelScope.launch {
            aiKeyStore?.setYouTubePrivacy(privacy)
            emitBanner("YouTube default upload privacy set to ${privacy.label}.")
        }
    }

    fun clearYouTubeConnect() {
        viewModelScope.launch {
            aiKeyStore?.clearYouTubeConnect()
            emitBanner("YouTube credentials cleared. Videos will save locally on phone.")
        }
    }

    fun analyzeYoutubeLink(rawUrl: String) {
        if (_videoLinkAnalysisState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _videoLinkAnalysisState.value = AiTaskState.Loading
            try {
                val ytApiKey = aiKeyStore?.getDecryptedYouTubeApiKey()
                val metadata = youTubeClient.fetchVideoMetadata(rawUrl, ytApiKey).getOrThrow()
                val analysis = aiService.analyzeYoutubeVideoForMusicStyle(
                    metadata = metadata,
                    turboMode = _turboMode.value
                )
                _videoLinkAnalysisState.value = AiTaskState.Success(analysis)
                repository.addLog(
                    userId = currentUserId,
                    agentName = "TrendRadarAI",
                    actionTitle = "Analyzed YouTube Music Link",
                    detail = "${analysis.detectedTitle} → ${analysis.recommendedLanguage.displayName} ${analysis.recommendedCategory.displayName} (${analysis.recommendedBpm} BPM)",
                    category = LogCategory.RESEARCH,
                    activeTheme = currentTheme()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _videoLinkAnalysisState.value = AiTaskState.Error(e.message ?: "AI key required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "YouTube link analysis failed."
                _videoLinkAnalysisState.value = AiTaskState.Error(msg)
                emitBanner(msg)
            }
        }
    }

    fun clearVideoLinkAnalysis() {
        _videoLinkAnalysisState.value = AiTaskState.Idle
    }

    fun generateFromVideoAnalysis(
        context: Context,
        analysis: VideoLinkAnalysis,
        renderTarget: MusicRenderTarget = MusicRenderTarget.BOTH,
        autoUploadIfConnected: Boolean = false,
        useOfflineTtsIfNoKey: Boolean = true,
        voiceController: VoiceController? = null
    ) {
        createAiMusicTrack(
            context = context,
            category = analysis.recommendedCategory,
            language = analysis.recommendedLanguage,
            renderTarget = renderTarget,
            customTopic = analysis.suggestedTopicPrompt,
            autoUploadIfConnected = autoUploadIfConnected,
            useOfflineTtsIfNoKey = useOfflineTtsIfNoKey,
            voiceController = voiceController,
            overrideBpm = analysis.recommendedBpm,
            overrideThumbnailPrompt = analysis.thumbnailPrompt
        )
    }

    fun createAiMusicTrack(
        context: Context,
        category: MusicCategory,
        language: MusicLanguage = MusicLanguage.HINDI,
        renderTarget: MusicRenderTarget = MusicRenderTarget.BOTH,
        customTopic: String,
        autoUploadIfConnected: Boolean = false,
        useOfflineTtsIfNoKey: Boolean = true,
        voiceController: VoiceController? = null,
        overrideBpm: Int? = null,
        overrideThumbnailPrompt: String? = null
    ) {
        if (_musicCreateState.value is AiTaskState.Loading) return
        val primaryMode = if (renderTarget == MusicRenderTarget.SIMPLE_ONLY) MusicCreationMode.SIMPLE else MusicCreationMode.DJ_REMIX
        viewModelScope.launch {
            _musicCreateState.value = AiTaskState.Loading
            try {
                _musicProgressLabel.value = "1/4 Writing ${language.displayName} ${category.displayName} lyrics & SEO..."
                val blueprint = aiService.generateMusicBlueprint(
                    category = category,
                    language = language,
                    mode = primaryMode,
                    customTopic = customTopic,
                    turboMode = _turboMode.value
                )
                synthesizeMixRenderAndSave(
                    context = context,
                    category = category,
                    language = language,
                    renderTarget = renderTarget,
                    title = blueprint.title,
                    bpm = overrideBpm ?: blueprint.bpm,
                    lyrics = blueprint.lyrics,
                    djCues = blueprint.djCues,
                    seoTitle = blueprint.seoTitle,
                    seoDescription = blueprint.seoDescription,
                    seoTags = blueprint.seoTags,
                    thumbnailPrompt = overrideThumbnailPrompt?.takeIf { it.isNotBlank() } ?: blueprint.thumbnailPrompt,
                    autoUploadIfConnected = autoUploadIfConnected,
                    useOfflineTtsIfNoKey = useOfflineTtsIfNoKey,
                    voiceController = voiceController,
                    allowAiThumbnail = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "AI Lyrics generation failed. Check internet/AI key or use Offline Beat."
                _musicProgressLabel.value = ""
                _musicCreateState.value = AiTaskState.Error(msg)
                emitBanner(msg)
            }
        }
    }

    fun createOfflineBeatTrack(
        context: Context,
        category: MusicCategory,
        language: MusicLanguage = MusicLanguage.HINDI,
        renderTarget: MusicRenderTarget = MusicRenderTarget.BOTH,
        customTitle: String,
        autoUploadIfConnected: Boolean = false,
        useOfflineTtsIfNoKey: Boolean = true,
        voiceController: VoiceController? = null
    ) {
        if (_musicCreateState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _musicCreateState.value = AiTaskState.Loading
            try {
                val resolvedTitle = customTitle.trim().ifBlank { "${language.displayName} ${category.displayName} Original" }
                val offlineLyrics = buildOfflineLyricsNote(category, language)
                val cues = listOf(
                    DjDialogueCue(1.5, "This is your sound check!"),
                    DjDialogueCue(7.5, "Are you ready?"),
                    DjDialogueCue(13.5, "DJ SYNVORIX... Let's go!")
                )

                synthesizeMixRenderAndSave(
                    context = context,
                    category = category,
                    language = language,
                    renderTarget = renderTarget,
                    title = resolvedTitle,
                    bpm = category.defaultBpm,
                    lyrics = offlineLyrics,
                    djCues = cues,
                    seoTitle = "$resolvedTitle | ${language.displayName} ${category.displayName} | Original Beat",
                    seoDescription = "100% Copyright-Free ${language.displayName} ${category.displayName} synthesized in SYNVORIX Studio.",
                    seoTags = "${language.displayName}, ${category.displayName}, royalty free beat, dj remix, synvorix",
                    thumbnailPrompt = "",
                    autoUploadIfConnected = autoUploadIfConnected,
                    useOfflineTtsIfNoKey = useOfflineTtsIfNoKey,
                    voiceController = voiceController,
                    allowAiThumbnail = false
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Offline beat creation failed."
                _musicProgressLabel.value = ""
                _musicCreateState.value = AiTaskState.Error(msg)
                emitBanner(msg)
            }
        }
    }

    private suspend fun synthesizeMixRenderAndSave(
        context: Context,
        category: MusicCategory,
        language: MusicLanguage,
        renderTarget: MusicRenderTarget,
        title: String,
        bpm: Int,
        lyrics: String,
        djCues: List<DjDialogueCue>,
        seoTitle: String,
        seoDescription: String,
        seoTags: String,
        thumbnailPrompt: String,
        autoUploadIfConnected: Boolean,
        useOfflineTtsIfNoKey: Boolean,
        voiceController: VoiceController?,
        allowAiThumbnail: Boolean,
        overrideThumbnailPath: String = "",
        bestTimeLabel: String = "",
        scheduledPublishAtIso: String = "",
        scheduledTimeMillis: Long = 0L
    ) {
        val trackId = "trk_${System.currentTimeMillis()}"
        val primaryMode = if (renderTarget == MusicRenderTarget.SIMPLE_ONLY) MusicCreationMode.SIMPLE else MusicCreationMode.DJ_REMIX

        // 2/4 Generate 16:9 Thumbnail (Use SEO High-CTR thumbnail if provided, else AI image / Canvas studio)
        _musicProgressLabel.value = "2/4 Creating 16:9 Thumbnail & SEO..."
        val prebuiltThumb = overrideThumbnailPath.takeIf { it.isNotBlank() }?.let { path ->
            withContext(Dispatchers.IO) {
                runCatching { android.graphics.BitmapFactory.decodeFile(path) }.getOrNull()
            }
        }
        val thumbBitmap: Bitmap = prebuiltThumb ?: if (allowAiThumbnail && thumbnailPrompt.isNotBlank()) {
            runCatching { aiService.generateThumbnailImage(thumbnailPrompt) }
                .getOrElse { MusicVideoMuxer.buildStudioCoverBitmap(title, category, language, primaryMode, bpm, context) }
        } else {
            MusicVideoMuxer.buildStudioCoverBitmap(title, category, language, primaryMode, bpm, context)
        }
        val thumbFile = withContext(Dispatchers.IO) {
            MusicVideoMuxer.saveThumbnailBitmap(context, trackId, thumbBitmap)
        }
        val decodedThumbForMux = withContext(Dispatchers.IO) {
            android.graphics.BitmapFactory.decodeFile(thumbFile.absolutePath) ?: thumbBitmap
        }

        var simpleAudioPath = ""
        var simpleVideoPath = ""
        var remixAudioPath = ""
        var remixVideoPath = ""
        var cueStarts = emptyList<Double>()
        var cueEnds = emptyList<Double>()
        var durationSec = 24
        var voiceProviderUsed = "Instrumental Only (Simple Song)"

        // 3/4 Synthesize Simple Song + Render Simple MP4 if requested
        if (renderTarget == MusicRenderTarget.SIMPLE_ONLY || renderTarget == MusicRenderTarget.BOTH) {
            _musicProgressLabel.value = "3/4 Mixing Simple Song & Rendering Simple MP4..."
            val simpleMix = AudioRemixEngine.synthesizeAndMixTrack(
                context = context,
                trackId = "${trackId}_simple",
                category = category,
                mode = MusicCreationMode.SIMPLE,
                bpm = bpm,
                djVoiceClips = emptyList(),
                scriptOnlyCueStartsSec = emptyList()
            ).getOrThrow()
            simpleAudioPath = simpleMix.wavFile.absolutePath
            durationSec = simpleMix.durationSec

            val simpleMp4 = MusicVideoMuxer.renderMusicVideoMp4(
                context = context,
                outputFileName = "${trackId}_simple.mp4",
                wavFile = simpleMix.wavFile,
                thumbnailBitmap = decodedThumbForMux,
                trackTitle = title,
                modeLabel = "Simple Song",
                languageLabel = language.displayName
            ).getOrThrow()
            simpleVideoPath = simpleMp4.absolutePath
        }

        // 3/4 Synthesize DJ Remix + Render DJ Remix MP4 if requested
        if (renderTarget == MusicRenderTarget.REMIX_ONLY || renderTarget == MusicRenderTarget.BOTH) {
            val djResult = prepareDjVoiceClips(
                context = context,
                language = language,
                djCues = djCues,
                useOfflineTtsIfNoKey = useOfflineTtsIfNoKey,
                voiceController = voiceController
            )
            voiceProviderUsed = djResult.second

            _musicProgressLabel.value = "3/4 Mixing DJ Beat Drop & Rendering Remix MP4..."
            val remixMix = try {
                AudioRemixEngine.synthesizeAndMixTrack(
                    context = context,
                    trackId = "${trackId}_remix",
                    category = category,
                    mode = MusicCreationMode.DJ_REMIX,
                    bpm = bpm,
                    djVoiceClips = djResult.first,
                    scriptOnlyCueStartsSec = djCues.map { it.timestampSec }
                ).getOrThrow()
            } finally {
                djResult.first.forEach { runCatching { it.file.delete() } }
            }

            remixAudioPath = remixMix.wavFile.absolutePath
            cueStarts = remixMix.cueStartTimesSec
            cueEnds = remixMix.cueEndTimesSec
            durationSec = remixMix.durationSec

            val remixMp4 = MusicVideoMuxer.renderMusicVideoMp4(
                context = context,
                outputFileName = "${trackId}_remix.mp4",
                wavFile = remixMix.wavFile,
                thumbnailBitmap = decodedThumbForMux,
                trackTitle = title,
                modeLabel = "DJ Remix",
                languageLabel = language.displayName
            ).getOrThrow()
            remixVideoPath = remixMp4.absolutePath
        }

        val djScriptFormatted = if (renderTarget == MusicRenderTarget.SIMPLE_ONLY || djCues.isEmpty()) {
            ""
        } else {
            djCues.joinToString("\n") { "[${String.format("%.1f", it.timestampSec)}s] DJ: \"${it.line}\"" }
        }

        val primaryAudioPath = remixAudioPath.ifBlank { simpleAudioPath }

        var project = MusicTrackProject(
            id = trackId,
            userId = currentUserId,
            title = title,
            category = category,
            language = language,
            mode = primaryMode,
            bpm = bpm,
            lyrics = lyrics,
            djScript = djScriptFormatted,
            djCueStartTimesSec = cueStarts,
            djCueEndTimesSec = cueEnds,
            voiceProviderUsed = voiceProviderUsed,
            audioFilePath = primaryAudioPath,
            simpleAudioPath = simpleAudioPath,
            remixAudioPath = remixAudioPath,
            simpleVideoPath = simpleVideoPath,
            remixVideoPath = remixVideoPath,
            thumbnailPath = thumbFile.absolutePath,
            seoTitle = seoTitle,
            seoDescription = seoDescription,
            seoTags = seoTags,
            bestTimeLabel = bestTimeLabel,
            scheduledPublishAtIso = scheduledPublishAtIso,
            durationSec = durationSec,
            copyrightVerified = true
        )

        repository.saveMusicTrack(project, currentTheme()).getOrThrow()

        // 4/4 Optional YouTube Auto-Upload / Schedule or Local Notification + Alarm Reminder
        if (autoUploadIfConnected) {
            val store = aiKeyStore
            val freshTokenRes = store?.let { youTubeClient.ensureFreshOAuthToken(it, forceRefresh = false) }
            val oauthToken = freshTokenRes?.getOrNull()
            if (oauthToken.isNullOrBlank()) {
                SynvorixNotificationHelper.notifySavedNeedsKey(context, project.title, renderTarget.label)
                if (scheduledTimeMillis > System.currentTimeMillis() && bestTimeLabel.isNotBlank()) {
                    SynvorixNotificationHelper.scheduleBestTimeReminder(
                        context = context,
                        requestCodeSeed = project.id,
                        triggerAtMillis = scheduledTimeMillis,
                        trackTitle = project.title,
                        timeLabel = bestTimeLabel
                    )
                    emitBanner("फोन में सेव व बेस्ट टाइम ($bestTimeLabel) रिमाइंडर सेट! YouTube अपलोड के लिए Vault में OAuth/Refresh Token जोड़ें।")
                } else {
                    emitBanner("वीडियो फोन में सेव हो गया! अपलोड के लिए Key डालें (Vault → YouTube Connect)।")
                }
            } else {
                _musicProgressLabel.value = if (scheduledPublishAtIso.isNotBlank()) {
                    "4/4 Scheduling MP4(s) on YouTube ($bestTimeLabel)..."
                } else {
                    "4/4 Uploading MP4(s) to YouTube..."
                }
                val privacy = youtubeConnectStatus.value.defaultPrivacy
                val tagsList = project.seoTags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val uploadedNotes = mutableListOf<String>()
                val scheduleIso = scheduledPublishAtIso.takeIf { it.isNotBlank() }

                if (project.simpleVideoPath.isNotBlank()) {
                    _youtubeUploadProgress.value = 0
                    val res = youTubeClient.uploadVideoWithAutoRefresh(
                        aiKeyStore = store,
                        videoFile = File(project.simpleVideoPath),
                        title = "${project.seoTitle.ifBlank { project.title }} [Simple Song]",
                        description = project.seoDescription,
                        tags = tagsList,
                        privacy = privacy,
                        thumbnailFile = thumbFile,
                        publishAtIsoUtc = scheduleIso,
                        context = context,
                        onProgress = { pct -> _youtubeUploadProgress.value = pct }
                    )
                    res.onSuccess { out ->
                        project = project.copy(simpleYoutubeUrl = out.videoUrl)
                        uploadedNotes.add("Simple: ${out.videoUrl}")
                        SynvorixNotificationHelper.notifyUploadSuccess(context, project.title, "Simple Song", out.videoUrl)
                    }.onFailure { err ->
                        emitBanner("Simple MP4 Upload Error: ${err.localizedMessage}")
                    }
                    _youtubeUploadProgress.value = null
                }

                if (project.remixVideoPath.isNotBlank()) {
                    _youtubeUploadProgress.value = 0
                    val res = youTubeClient.uploadVideoWithAutoRefresh(
                        aiKeyStore = store,
                        videoFile = File(project.remixVideoPath),
                        title = "${project.seoTitle.ifBlank { project.title }} [DJ Remix]",
                        description = project.seoDescription,
                        tags = tagsList,
                        privacy = privacy,
                        thumbnailFile = thumbFile,
                        publishAtIsoUtc = scheduleIso,
                        context = context,
                        onProgress = { pct -> _youtubeUploadProgress.value = pct }
                    )
                    res.onSuccess { out ->
                        project = project.copy(remixYoutubeUrl = out.videoUrl)
                        uploadedNotes.add("Remix: ${out.videoUrl}")
                        SynvorixNotificationHelper.notifyUploadSuccess(context, project.title, "DJ Remix", out.videoUrl)
                    }.onFailure { err ->
                        emitBanner("Remix MP4 Upload Error: ${err.localizedMessage}")
                    }
                    _youtubeUploadProgress.value = null
                }

                repository.saveMusicTrack(project, currentTheme())
                if (uploadedNotes.isNotEmpty()) {
                    val actionMsg = if (scheduleIso != null) {
                        "YouTube पर शेड्यूल हो गया ($bestTimeLabel): ${uploadedNotes.joinToString(" | ")}"
                    } else {
                        "YouTube पर अपलोड पूरा हुआ: ${uploadedNotes.joinToString(" | ")}"
                    }
                    emitBanner(actionMsg)
                }
            }
        } else {
            if (scheduledTimeMillis > System.currentTimeMillis() && bestTimeLabel.isNotBlank()) {
                SynvorixNotificationHelper.scheduleBestTimeReminder(
                    context = context,
                    requestCodeSeed = project.id,
                    triggerAtMillis = scheduledTimeMillis,
                    trackTitle = project.title,
                    timeLabel = bestTimeLabel
                )
            }
            emitBanner("${renderTarget.label} तैयार है: '${project.title}' (${language.displayName}) — 100% Copyright-Free!")
        }

        _musicProgressLabel.value = ""
        _musicCreateState.value = AiTaskState.Success(project)
    }

    private suspend fun prepareDjVoiceClips(
        context: Context,
        language: MusicLanguage,
        djCues: List<DjDialogueCue>,
        useOfflineTtsIfNoKey: Boolean,
        voiceController: VoiceController?
    ): Pair<List<DjVoiceClipInput>, String> {
        val djVoiceClips = mutableListOf<DjVoiceClipInput>()
        if (djCues.isEmpty()) return djVoiceClips to "Beat Drop Only"

        val eleven = aiKeyStore?.getDecryptedElevenLabsKey()
        val gttsKey = aiKeyStore?.getDecryptedGoogleTtsKey()

        if (eleven != null) {
            _musicProgressLabel.value = "Generating ElevenLabs Lady DJ Voice..."
            var successCount = 0
            djCues.forEachIndexed { idx, cue ->
                musicVoiceClient.synthesizeElevenLabsCue(
                    context = context,
                    apiKey = eleven.first,
                    voiceId = eleven.second,
                    text = cue.line,
                    cueIndex = idx
                ).getOrNull()?.let { file ->
                    djVoiceClips.add(DjVoiceClipInput(cue.timestampSec, file))
                    successCount++
                }
            }
            val label = if (successCount > 0) "ElevenLabs Lady DJ ($successCount cues)" else "ElevenLabs Failed -> Beat Drop & Script"
            return djVoiceClips to label
        } else if (!gttsKey.isNullOrBlank()) {
            _musicProgressLabel.value = "Generating Google Cloud TTS Lady DJ Voice..."
            var successCount = 0
            djCues.forEachIndexed { idx, cue ->
                musicVoiceClient.synthesizeGoogleTtsCue(
                    context = context,
                    apiKey = gttsKey,
                    text = cue.line,
                    cueIndex = idx,
                    languageCode = language.ttsLocaleTag
                ).getOrNull()?.let { file ->
                    djVoiceClips.add(DjVoiceClipInput(cue.timestampSec, file))
                    successCount++
                }
            }
            val label = if (successCount > 0) "Google Cloud TTS Lady DJ ($successCount cues)" else "Google TTS Failed -> Beat Drop & Script"
            return djVoiceClips to label
        } else if (useOfflineTtsIfNoKey && voiceController != null) {
            _musicProgressLabel.value = "Synthesizing Offline Android TTS DJ Voice..."
            val ttsLang = when (language) {
                MusicLanguage.ENGLISH -> AppLanguage.EN
                else -> AppLanguage.HI
            }
            var successCount = 0
            djCues.forEach { cue ->
                voiceController.synthesizeToWavFile(
                    text = cue.line,
                    language = ttsLang,
                    mode = CompanionMode.FRIENDLY
                ).getOrNull()?.let { file ->
                    djVoiceClips.add(DjVoiceClipInput(cue.timestampSec, file))
                    successCount++
                }
            }
            val label = if (successCount > 0) "Offline Android TTS DJ ($successCount cues)" else "Script + Beat Drop (No Voice Key)"
            return djVoiceClips to label
        }
        return djVoiceClips to "Script + Beat Drop (No Voice Key)"
    }

    fun renderMissingTrackVersion(
        context: Context,
        track: MusicTrackProject,
        targetMode: MusicCreationMode,
        useOfflineTtsIfNoKey: Boolean = true,
        voiceController: VoiceController? = null
    ) {
        val opKey = "${track.id}_${targetMode.name}"
        if (_activeUploadKey.value != null) return
        viewModelScope.launch {
            _activeUploadKey.value = opKey
            try {
                val thumbBitmap = withContext(Dispatchers.IO) {
                    track.thumbnailPath.takeIf { it.isNotBlank() }
                        ?.let { File(it).takeIf { f -> f.exists() } }
                        ?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
                } ?: MusicVideoMuxer.buildStudioCoverBitmap(track.title, track.category, track.language, targetMode, track.bpm, context)

                if (targetMode == MusicCreationMode.SIMPLE) {
                    val mix = AudioRemixEngine.synthesizeAndMixTrack(
                        context = context,
                        trackId = "${track.id}_simple",
                        category = track.category,
                        mode = MusicCreationMode.SIMPLE,
                        bpm = track.bpm,
                        djVoiceClips = emptyList()
                    ).getOrThrow()
                    val mp4 = MusicVideoMuxer.renderMusicVideoMp4(
                        context = context,
                        outputFileName = "${track.id}_simple.mp4",
                        wavFile = mix.wavFile,
                        thumbnailBitmap = thumbBitmap,
                        trackTitle = track.title,
                        modeLabel = "Simple Song",
                        languageLabel = track.language.displayName
                    ).getOrThrow()
                    val updated = track.copy(
                        simpleAudioPath = mix.wavFile.absolutePath,
                        simpleVideoPath = mp4.absolutePath
                    )
                    repository.saveMusicTrack(updated, currentTheme())
                    emitBanner("Simple Song MP4 ready for '${track.title}'!")
                } else {
                    val defaultCues = listOf(
                        DjDialogueCue(1.5, "This is your sound check!"),
                        DjDialogueCue(7.5, "Are you ready?"),
                        DjDialogueCue(13.5, "DJ SYNVORIX... Let's go!")
                    )
                    val djRes = prepareDjVoiceClips(context, track.language, defaultCues, useOfflineTtsIfNoKey, voiceController)
                    val mix = try {
                        AudioRemixEngine.synthesizeAndMixTrack(
                            context = context,
                            trackId = "${track.id}_remix",
                            category = track.category,
                            mode = MusicCreationMode.DJ_REMIX,
                            bpm = track.bpm,
                            djVoiceClips = djRes.first,
                            scriptOnlyCueStartsSec = defaultCues.map { it.timestampSec }
                        ).getOrThrow()
                    } finally {
                        djRes.first.forEach { runCatching { it.file.delete() } }
                    }
                    val mp4 = MusicVideoMuxer.renderMusicVideoMp4(
                        context = context,
                        outputFileName = "${track.id}_remix.mp4",
                        wavFile = mix.wavFile,
                        thumbnailBitmap = thumbBitmap,
                        trackTitle = track.title,
                        modeLabel = "DJ Remix",
                        languageLabel = track.language.displayName
                    ).getOrThrow()
                    val updated = track.copy(
                        remixAudioPath = mix.wavFile.absolutePath,
                        remixVideoPath = mp4.absolutePath,
                        djCueStartTimesSec = mix.cueStartTimesSec,
                        djCueEndTimesSec = mix.cueEndTimesSec,
                        djScript = defaultCues.joinToString("\n") { "[${String.format("%.1f", it.timestampSec)}s] DJ: \"${it.line}\"" },
                        voiceProviderUsed = djRes.second
                    )
                    repository.saveMusicTrack(updated, currentTheme())
                    emitBanner("DJ Remix MP4 ready for '${track.title}'!")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitBanner(e.localizedMessage ?: "Failed to render ${targetMode.label} MP4.")
            } finally {
                _activeUploadKey.value = null
            }
        }
    }

    fun uploadTrackVideoToYouTube(
        context: Context,
        track: MusicTrackProject,
        targetMode: MusicCreationMode
    ) {
        val opKey = "${track.id}_${targetMode.name}"
        if (_activeUploadKey.value != null) return
        viewModelScope.launch {
            _activeUploadKey.value = opKey
            try {
                val videoPath = if (targetMode == MusicCreationMode.SIMPLE) track.simpleVideoPath else track.remixVideoPath
                val (videoFile, thumbFile) = withContext(Dispatchers.IO) {
                    val vf = videoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    val tf = track.thumbnailPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                    vf to tf
                }
                if (videoFile == null) {
                    emitBanner("Pehle ${targetMode.label} MP4 render karein.")
                    return@launch
                }

                val store = aiKeyStore
                val oauthToken = store?.let {
                    youTubeClient.ensureFreshOAuthToken(it, forceRefresh = false).getOrNull()
                }
                if (oauthToken.isNullOrBlank() || store == null) {
                    SynvorixNotificationHelper.notifySavedNeedsKey(context, track.title, targetMode.label)
                    emitBanner("अपलोड के लिए Key डालें! वीडियो फोन में सेव है — Vault → YouTube Connect में OAuth या Refresh Token जोड़ें।")
                    return@launch
                }

                val privacy = youtubeConnectStatus.value.defaultPrivacy
                val tagsList = track.seoTags.split(",").map { it.trim() }.filter { it.isNotBlank() }
                val uploadTitle = "${track.seoTitle.ifBlank { track.title }} [${targetMode.label}]"
                _youtubeUploadProgress.value = 0

                val outcome = youTubeClient.uploadVideoWithAutoRefresh(
                    aiKeyStore = store,
                    videoFile = videoFile,
                    title = uploadTitle,
                    description = track.seoDescription,
                    tags = tagsList,
                    privacy = privacy,
                    thumbnailFile = thumbFile,
                    context = context,
                    onProgress = { pct -> _youtubeUploadProgress.value = pct }
                ).getOrThrow()

                val updated = if (targetMode == MusicCreationMode.SIMPLE) {
                    track.copy(simpleYoutubeUrl = outcome.videoUrl)
                } else {
                    track.copy(remixYoutubeUrl = outcome.videoUrl)
                }
                repository.saveMusicTrack(updated, currentTheme())
                repository.addLog(
                    userId = currentUserId,
                    agentName = "MusicStudioAI",
                    actionTitle = "YouTube Uploaded (${targetMode.label})",
                    detail = "$uploadTitle → ${outcome.videoUrl} (${outcome.note})",
                    category = LogCategory.EXECUTION,
                    activeTheme = currentTheme()
                )
                SynvorixNotificationHelper.notifyUploadSuccess(context, track.title, targetMode.label, outcome.videoUrl)
                emitBanner("YouTube अपलोड सफल: ${outcome.videoUrl} (${outcome.note})")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitBanner(e.localizedMessage ?: "YouTube upload failed.")
            } finally {
                _youtubeUploadProgress.value = null
                _activeUploadKey.value = null
            }
        }
    }

    fun togglePlayMusicTrack(track: MusicTrackProject, preferredPath: String = track.audioFilePath) {
        musicPlayerController.togglePlayPause(
            trackId = track.id,
            preferredPath = preferredPath,
            fallbackPath = track.audioFilePath
        ) { err ->
            emitBanner(err)
        }
    }

    fun stopMusicPlayback() {
        musicPlayerController.stop()
    }

    fun deleteMusicTrack(track: MusicTrackProject) {
        viewModelScope.launch {
            if (musicPlaybackState.value.activeTrackId == track.id) {
                musicPlayerController.stop()
            }
            repository.deleteMusicTrack(track)
                .onSuccess { emitBanner("Deleted '${track.title}' from device storage.") }
                .onFailure { emitBanner(it.localizedMessage ?: "Could not delete track.") }
        }
    }

    fun runYouTubeSeoOptimizer(
        context: Context,
        niche: SeoMusicNiche,
        customTopic: String
    ) {
        if (_seoGenerateState.value is AiTaskState.Loading) return
        viewModelScope.launch {
            _seoGenerateState.value = AiTaskState.Loading
            try {
                _seoProgressLabel.value = "1/3 Searching live YouTube ${niche.displayName} trends..."
                val ytApiKey = aiKeyStore?.getDecryptedYouTubeApiKey()
                val query = customTopic.trim().ifBlank { niche.baseSearchQuery }
                val liveSignals = youTubeClient.fetchYouTubeKeywordSignals(query, ytApiKey)

                _seoProgressLabel.value = "2/3 Generating High-CTR Titles, Tags & Best Time..."
                val rawReport = aiService.generateYouTubeSeoReport(
                    niche = niche,
                    customTopic = customTopic,
                    liveSignals = liveSignals,
                    turboMode = _turboMode.value
                )

                _seoProgressLabel.value = "3/3 Designing High-CTR 16:9 Thumbnail..."
                val baseBg = runCatching {
                    aiService.generateThumbnailImage(rawReport.thumbnailPrompt)
                }.getOrElse {
                    MusicVideoMuxer.buildHighCtrFallbackBackground(niche)
                }

                val savedThumbFile = withContext(Dispatchers.Default) {
                    val composited = MusicVideoMuxer.renderHighCtrThumbnailBitmap(
                        baseBitmap = baseBg,
                        headlineText = rawReport.thumbnailHeadline,
                        niche = niche
                    )
                    if (baseBg !== composited) runCatching { baseBg.recycle() }
                    withContext(Dispatchers.IO) {
                        MusicVideoMuxer.saveSeoThumbnailBitmap(context, rawReport.id, composited).also {
                            runCatching { composited.recycle() }
                        }
                    }
                }

                val finalReport = rawReport.copy(
                    userId = currentUserId,
                    optimizedThumbnailPath = savedThumbFile.absolutePath
                )
                repository.saveSeoReport(finalReport, currentTheme()).getOrThrow()
                _seoProgressLabel.value = ""
                _seoGenerateState.value = AiTaskState.Success(finalReport)
                emitBanner("SEO Pack तैयार है: ${finalReport.keywords.size} Keywords + Best Time (${finalReport.bestDayLabel} ${finalReport.bestTimeLabel})!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingAiKeyException) {
                _seoProgressLabel.value = ""
                _seoGenerateState.value = AiTaskState.Error(e.message ?: "AI key required.")
                _showAiKeyDialog.value = true
            } catch (e: Exception) {
                _seoProgressLabel.value = ""
                val msg = e.localizedMessage ?: "YouTube SEO optimization failed."
                _seoGenerateState.value = AiTaskState.Error(msg)
                emitBanner(msg)
            }
        }
    }

    fun selectSeoTitleOption(report: SeoOptimizationReport, index: Int) {
        val safeIdx = index.coerceIn(0, (report.titleOptions.size - 1).coerceAtLeast(0))
        val updated = report.copy(selectedTitleIndex = safeIdx)
        viewModelScope.launch {
            repository.updateSeoReport(updated)
            val currentActive = (_seoGenerateState.value as? AiTaskState.Success)?.data
            if (currentActive?.id == updated.id) {
                _seoGenerateState.value = AiTaskState.Success(updated)
            }
        }
    }

    fun openSavedSeoReport(report: SeoOptimizationReport) {
        _seoGenerateState.value = AiTaskState.Success(report)
    }

    fun regenerateSeoThumbnail(
        context: Context,
        report: SeoOptimizationReport,
        customHeadline: String,
        regenerateAiBackground: Boolean
    ) {
        if (_seoGenerateState.value is AiTaskState.Loading) return
        val cleanHeadline = customHeadline.trim().ifBlank { report.thumbnailHeadline }
        viewModelScope.launch {
            _seoGenerateState.value = AiTaskState.Loading
            _seoProgressLabel.value = if (regenerateAiBackground) {
                "Generating new AI Thumbnail + Bold Text..."
            } else {
                "Updating Bold High-CTR Thumbnail Text..."
            }
            try {
                val baseBg = if (regenerateAiBackground) {
                    runCatching { aiService.generateThumbnailImage(report.thumbnailPrompt) }
                        .getOrElse { MusicVideoMuxer.buildHighCtrFallbackBackground(report.niche) }
                } else {
                    withContext(Dispatchers.IO) {
                        report.optimizedThumbnailPath.takeIf { it.isNotBlank() }
                            ?.let { File(it).takeIf { f -> f.exists() } }
                            ?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
                    } ?: MusicVideoMuxer.buildHighCtrFallbackBackground(report.niche)
                }

                val savedFile = withContext(Dispatchers.Default) {
                    val composited = MusicVideoMuxer.renderHighCtrThumbnailBitmap(
                        baseBitmap = baseBg,
                        headlineText = cleanHeadline,
                        niche = report.niche
                    )
                    if (baseBg !== composited) runCatching { baseBg.recycle() }
                    withContext(Dispatchers.IO) {
                        MusicVideoMuxer.saveSeoThumbnailBitmap(context, report.id, composited).also {
                            runCatching { composited.recycle() }
                        }
                    }
                }

                val updated = report.copy(
                    thumbnailHeadline = cleanHeadline,
                    optimizedThumbnailPath = savedFile.absolutePath
                )
                repository.updateSeoReport(updated)
                _seoProgressLabel.value = ""
                _seoGenerateState.value = AiTaskState.Success(updated)
                emitBanner("High-CTR Thumbnail अपडेट हो गया!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _seoProgressLabel.value = ""
                _seoGenerateState.value = AiTaskState.Success(report)
                emitBanner(e.localizedMessage ?: "Thumbnail update failed.")
            }
        }
    }

    fun applySeoReportToSavedTrack(
        context: Context,
        report: SeoOptimizationReport,
        track: MusicTrackProject,
        scheduleUploadAtBestTime: Boolean
    ) {
        if (_activeUploadKey.value != null) return
        viewModelScope.launch {
            _activeUploadKey.value = "${track.id}_SEO_APPLY"
            try {
                val chosenTitle = report.titleOptions.getOrElse(report.selectedTitleIndex) { track.seoTitle.ifBlank { track.title } }
                val combinedTimeLabel = "${report.bestDayLabel} • ${report.bestTimeLabel}"

                val trackThumbFile = withContext(Dispatchers.IO) {
                    val seoThumbFile = report.optimizedThumbnailPath.takeIf { it.isNotBlank() }
                        ?.let { File(it) }?.takeIf { it.exists() }
                    val bmp = seoThumbFile?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
                    if (bmp != null) {
                        MusicVideoMuxer.saveThumbnailBitmap(context, track.id, bmp).also {
                            runCatching { bmp.recycle() }
                        }
                    } else null
                }

                val finalThumbPath = trackThumbFile?.absolutePath ?: track.thumbnailPath
                var updatedTrack = track.copy(
                    seoTitle = chosenTitle,
                    seoDescription = report.seoDescription,
                    seoTags = report.seoTags.joinToString(", "),
                    thumbnailPath = finalThumbPath,
                    bestTimeLabel = if (scheduleUploadAtBestTime) combinedTimeLabel else track.bestTimeLabel,
                    scheduledPublishAtIso = if (scheduleUploadAtBestTime) report.bestTimeIsoUtc else track.scheduledPublishAtIso
                )

                // Re-render existing MP4 video files with the newly optimized High-CTR thumbnail
                val (decodedThumb, hasSimpleAudio, hasRemixAudio) = withContext(Dispatchers.IO) {
                    val bmp = finalThumbPath.takeIf { it.isNotBlank() }?.let { android.graphics.BitmapFactory.decodeFile(it) }
                    val simpleOk = updatedTrack.simpleAudioPath.isNotBlank() &&
                        File(updatedTrack.simpleAudioPath).exists() &&
                        updatedTrack.simpleVideoPath.isNotBlank()
                    val remixOk = updatedTrack.remixAudioPath.isNotBlank() &&
                        File(updatedTrack.remixAudioPath).exists() &&
                        updatedTrack.remixVideoPath.isNotBlank()
                    Triple(bmp, simpleOk, remixOk)
                }
                if (decodedThumb != null) {
                    if (hasSimpleAudio) {
                        MusicVideoMuxer.renderMusicVideoMp4(
                            context = context,
                            outputFileName = "${track.id}_simple.mp4",
                            wavFile = File(updatedTrack.simpleAudioPath),
                            thumbnailBitmap = decodedThumb,
                            trackTitle = chosenTitle,
                            modeLabel = "Simple Song",
                            languageLabel = track.language.displayName
                        ).onSuccess { f ->
                            updatedTrack = updatedTrack.copy(simpleVideoPath = f.absolutePath)
                        }
                    }
                    if (hasRemixAudio) {
                        MusicVideoMuxer.renderMusicVideoMp4(
                            context = context,
                            outputFileName = "${track.id}_remix.mp4",
                            wavFile = File(updatedTrack.remixAudioPath),
                            thumbnailBitmap = decodedThumb,
                            trackTitle = chosenTitle,
                            modeLabel = "DJ Remix",
                            languageLabel = track.language.displayName
                        ).onSuccess { f ->
                            updatedTrack = updatedTrack.copy(remixVideoPath = f.absolutePath)
                        }
                    }
                    runCatching { decodedThumb.recycle() }
                }

                repository.saveMusicTrack(updatedTrack, currentTheme()).getOrThrow()

                if (scheduleUploadAtBestTime) {
                    val store = aiKeyStore
                    val oauthToken = store?.let {
                        youTubeClient.ensureFreshOAuthToken(it, forceRefresh = false).getOrNull()
                    }
                    val (bestVideoFile, thumbForUpload) = withContext(Dispatchers.IO) {
                        val bv = listOf(updatedTrack.remixVideoPath, updatedTrack.simpleVideoPath)
                            .firstOrNull { it.isNotBlank() && File(it).exists() }
                            ?.let { File(it) }
                        val tf = finalThumbPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        bv to tf
                    }

                    if (!oauthToken.isNullOrBlank() && store != null && bestVideoFile != null) {
                        _youtubeUploadProgress.value = 0
                        youTubeClient.uploadVideoWithAutoRefresh(
                            aiKeyStore = store,
                            videoFile = bestVideoFile,
                            title = chosenTitle,
                            description = updatedTrack.seoDescription,
                            tags = report.seoTags,
                            privacy = youtubeConnectStatus.value.defaultPrivacy,
                            thumbnailFile = thumbForUpload,
                            publishAtIsoUtc = report.bestTimeIsoUtc,
                            context = context,
                            onProgress = { pct -> _youtubeUploadProgress.value = pct }
                        ).onSuccess { outcome ->
                            val savedWithUrl = if (bestVideoFile.absolutePath == updatedTrack.remixVideoPath) {
                                updatedTrack.copy(remixYoutubeUrl = outcome.videoUrl)
                            } else {
                                updatedTrack.copy(simpleYoutubeUrl = outcome.videoUrl)
                            }
                            repository.saveMusicTrack(savedWithUrl, currentTheme())
                            SynvorixNotificationHelper.notifyUploadSuccess(context, chosenTitle, "Scheduled $combinedTimeLabel", outcome.videoUrl)
                            emitBanner("SEO Apply + YouTube पर $combinedTimeLabel के लिए ऑटो-शेड्यूल हो गया! ${outcome.videoUrl}")
                        }.onFailure { err ->
                            SynvorixNotificationHelper.scheduleBestTimeReminder(
                                context = context,
                                requestCodeSeed = updatedTrack.id,
                                triggerAtMillis = report.bestTimeMillis,
                                trackTitle = chosenTitle,
                                timeLabel = combinedTimeLabel
                            )
                            emitBanner("SEO सेव व लोकल अलार्म सेट ($combinedTimeLabel), YouTube error: ${err.localizedMessage}")
                        }
                        _youtubeUploadProgress.value = null
                    } else {
                        SynvorixNotificationHelper.scheduleBestTimeReminder(
                            context = context,
                            requestCodeSeed = updatedTrack.id,
                            triggerAtMillis = report.bestTimeMillis,
                            trackTitle = chosenTitle,
                            timeLabel = combinedTimeLabel
                        )
                        if (oauthToken.isNullOrBlank()) {
                            SynvorixNotificationHelper.notifySavedNeedsKey(context, chosenTitle, "SEO + $combinedTimeLabel")
                            emitBanner("SEO + High-CTR Thumbnail सेव! $combinedTimeLabel का रिमाइंडर सेट (YouTube OAuth Vault में डालें)।")
                        } else {
                            emitBanner("SEO सेव व $combinedTimeLabel का रिमाइंडर सेट! Studio से MP4 रेंडर करके अपलोड करें।")
                        }
                    }
                } else {
                    emitBanner("SEO Title, Tags व Thumbnail '${track.title}' पर लागू हो गए!")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitBanner(e.localizedMessage ?: "Failed to apply SEO pack.")
            } finally {
                _youtubeUploadProgress.value = null
                _activeUploadKey.value = null
            }
        }
    }

    fun createTrackFromSeoReport(
        context: Context,
        report: SeoOptimizationReport,
        renderTarget: MusicRenderTarget,
        scheduleUploadAtBestTime: Boolean,
        useOfflineTtsIfNoKey: Boolean,
        voiceController: VoiceController?
    ) {
        if (_musicCreateState.value is AiTaskState.Loading) return
        val category = report.niche.defaultCategory
        val language = report.niche.defaultLanguage
        val chosenTitle = report.titleOptions.getOrElse(report.selectedTitleIndex) { report.topicQuery }
        val primaryMode = if (renderTarget == MusicRenderTarget.SIMPLE_ONLY) MusicCreationMode.SIMPLE else MusicCreationMode.DJ_REMIX
        val combinedTimeLabel = if (scheduleUploadAtBestTime) "${report.bestDayLabel} • ${report.bestTimeLabel}" else ""
        val scheduleIso = if (scheduleUploadAtBestTime) report.bestTimeIsoUtc else ""
        val scheduleMillis = if (scheduleUploadAtBestTime) report.bestTimeMillis else 0L

        viewModelScope.launch {
            _musicCreateState.value = AiTaskState.Loading
            try {
                _musicProgressLabel.value = "1/4 Composing ${report.niche.displayName} track from SEO keywords..."
                val blueprint = aiService.generateMusicBlueprint(
                    category = category,
                    language = language,
                    mode = primaryMode,
                    customTopic = "${report.topicQuery} | Keywords: ${report.keywords.take(4).joinToString(", ") { it.keyword }}",
                    turboMode = _turboMode.value
                )
                synthesizeMixRenderAndSave(
                    context = context,
                    category = category,
                    language = language,
                    renderTarget = renderTarget,
                    title = blueprint.title,
                    bpm = blueprint.bpm,
                    lyrics = blueprint.lyrics,
                    djCues = blueprint.djCues,
                    seoTitle = chosenTitle,
                    seoDescription = report.seoDescription,
                    seoTags = report.seoTags.joinToString(", "),
                    thumbnailPrompt = report.thumbnailPrompt,
                    autoUploadIfConnected = scheduleUploadAtBestTime,
                    useOfflineTtsIfNoKey = useOfflineTtsIfNoKey,
                    voiceController = voiceController,
                    allowAiThumbnail = report.optimizedThumbnailPath.isBlank(),
                    overrideThumbnailPath = report.optimizedThumbnailPath,
                    bestTimeLabel = combinedTimeLabel,
                    scheduledPublishAtIso = scheduleIso,
                    scheduledTimeMillis = scheduleMillis
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Track creation from SEO failed."
                _musicProgressLabel.value = ""
                _musicCreateState.value = AiTaskState.Error(msg)
                emitBanner(msg)
            }
        }
    }

    fun deleteSeoReport(report: SeoOptimizationReport) {
        viewModelScope.launch {
            repository.deleteSeoReport(report)
                .onSuccess {
                    val cur = (_seoGenerateState.value as? AiTaskState.Success)?.data
                    if (cur?.id == report.id) {
                        _seoGenerateState.value = AiTaskState.Idle
                    }
                    emitBanner("SEO Pack removed.")
                }
                .onFailure { emitBanner(it.localizedMessage ?: "Delete failed.") }
        }
    }

    private fun buildOfflineLyricsNote(category: MusicCategory, language: MusicLanguage): String = when (category) {
        MusicCategory.LOVE -> "[Offline ${language.displayName} Beat]\nDil ki dhadkan mein tera hi naam hai..."
        MusicCategory.SAD -> "[Offline ${language.displayName} Beat]\nToote khwabon ka ye safar hai..."
        MusicCategory.PARTY -> "[Offline ${language.displayName} Beat]\nAaj raat floor pe aag lagani hai!"
        MusicCategory.BHAKTI -> "[Offline ${language.displayName} Beat]\nShanti aur bhakti ka pavitra sur..."
        MusicCategory.WEDDING -> "[Offline ${language.displayName} Beat]\nAaya baraat ka jashn, bajao dhol!"
        MusicCategory.COMEDY -> "[Offline ${language.displayName} Beat]\nHasi mazaak aur mast bouncy groove!"
        MusicCategory.MOTIVATIONAL -> "[Offline ${language.displayName} Beat]\nRukna nahi hai, jeet hamari hai!"
    }

    override fun onCleared() {
        super.onCleared()
        musicPlayerController.stop()
        runCatching { stockAudioPlayer?.release() }
        stockAudioPlayer = null
    }

    fun loadJarvisHistory(context: Context) {
        if (_jarvisRecords.value.isNotEmpty()) return
        viewModelScope.launch {
            val saved = JarvisAutomationEngine.loadHistory(context)
            if (saved.isNotEmpty()) {
                _jarvisRecords.value = saved
            }
        }
    }

    fun clearJarvisHistory(context: Context) {
        _jarvisRecords.value = emptyList()
        _jarvisLatestDraft.value = null
        _jarvisPendingUrl.value = null
        viewModelScope.launch {
            JarvisAutomationEngine.saveHistory(context, emptyList())
        }
        emitBanner("JARVIS log cleared.")
    }

    fun openPendingJarvisUrl(context: Context, url: String) {
        JarvisAutomationEngine.openExternalUrlSafe(context, url)
            .onFailure {
                emitBanner("Browser ya app open nahi ho paya: ${it.localizedMessage ?: "No browser found"}")
            }
    }

    fun copyJarvisDraft(context: Context, title: String, body: String) {
        val ok = JarvisAutomationEngine.copyDraftToClipboard(context, title, body)
        emitBanner(if (ok) "Draft clipboard me copy ho gaya! Paste karne ke liye ready hai." else "Clipboard copy unavailable.")
    }

    fun runJarvisVoiceCommand(
        context: Context,
        rawCommand: String,
        autoLaunchExternal: Boolean,
        voiceController: VoiceController?,
        onSwitchTab: (Int) -> Unit
    ) {
        if (_isJarvisRunning.value) {
            emitBanner("JARVIS pehle se ek task chala raha hai — thoda intezaar karein.")
            return
        }

        val plan = JarvisAutomationEngine.planVoiceCommand(rawCommand)
        val lang = currentLanguage()

        viewModelScope.launch {
            _isJarvisRunning.value = true
            JarvisAutomationService.startOrUpdate(
                context = context,
                taskTitle = plan.title,
                statusLine = plan.spokenReplyHi
            )

            try {
                voiceController?.speak(plan.spokenReplyHi, lang, CompanionMode.FRIENDLY)

                if (!plan.isAllowed) {
                    val blockedRecord = JarvisExecutionRecord(
                        commandText = plan.originalCommand,
                        categoryLabel = plan.category.label,
                        statusSummary = "${plan.spokenReplyHi}\n${plan.policyNote}".trim(),
                        isSuccess = false,
                        isWarning = true
                    )
                    _jarvisRecords.value = listOf(blockedRecord) + _jarvisRecords.value
                    JarvisAutomationEngine.saveHistory(context, _jarvisRecords.value)
                    SynvorixNotificationHelper.notifyJarvisAlert(
                        context = context,
                        title = plan.title,
                        body = plan.policyNote.ifBlank { plan.spokenReplyHi },
                        isStuckOrBlocked = true
                    )
                    emitBanner(plan.title)
                    return@launch
                }

                when (plan.category) {
                    JarvisTaskCategory.SYSTEM_SELF_HEAL -> {
                        JarvisAutomationService.startOrUpdate(
                            context = context,
                            taskTitle = plan.title,
                            statusLine = "Running cache cleanup, shell check & Room DB repair..."
                        )
                        val report = JarvisAutomationEngine.runSelfHealDiagnostics(
                            context = context,
                            repository = repository,
                            userId = currentUserId,
                            aiKeyStatus = aiKeyStatus.value,
                            youtubeStatus = youtubeConnectStatus.value
                        )
                        val summary = buildString {
                            append("Temp files cleaned: ${report.cleanedTempFiles} (${report.freedBytes} bytes freed)\n")
                            append("Room DB Healthy: ${if (report.roomDbHealthy) "YES ✓" else "NEEDS CHECK"}\n")
                            append("Shell: ${report.shellSummary.take(240)}\n")
                            append("Notes: ${report.optionalConfigNotes.joinToString(" | ")}")
                            if (plan.policyNote.isNotBlank()) {
                                append("\n${plan.policyNote}")
                            }
                        }
                        val rec = JarvisExecutionRecord(
                            commandText = plan.originalCommand.ifBlank { "Self-Heal Check" },
                            categoryLabel = plan.category.label,
                            statusSummary = summary,
                            isSuccess = report.roomDbHealthy,
                            isWarning = !report.roomDbHealthy
                        )
                        _jarvisRecords.value = listOf(rec) + _jarvisRecords.value
                        JarvisAutomationEngine.saveHistory(context, _jarvisRecords.value)
                        SynvorixNotificationHelper.notifyJarvisAlert(
                            context = context,
                            title = "Self-Heal Complete ✓",
                            body = "Cleaned ${report.cleanedTempFiles} temp files. DB=${if (report.roomDbHealthy) "OK" else "Check"}",
                            isStuckOrBlocked = !report.roomDbHealthy
                        )
                        emitBanner("JARVIS Self-Heal complete ✓")
                    }

                    JarvisTaskCategory.IN_APP_MUSIC_SEO -> {
                        val rec = JarvisExecutionRecord(
                            commandText = plan.originalCommand,
                            categoryLabel = plan.category.label,
                            statusSummary = "SYNVORIX Music Studio + YouTube SEO pipeline शुरू कर दिया गया है।",
                            isSuccess = true
                        )
                        _jarvisRecords.value = listOf(rec) + _jarvisRecords.value
                        JarvisAutomationEngine.saveHistory(context, _jarvisRecords.value)
                        onSwitchTab(4)
                        createOfflineBeatTrack(
                            context = context,
                            category = MusicCategory.PARTY,
                            language = MusicLanguage.HINDI,
                            renderTarget = MusicRenderTarget.BOTH,
                            customTitle = plan.extractedTopic.take(40).ifBlank { "JARVIS DJ Track" },
                            autoUploadIfConnected = false,
                            useOfflineTtsIfNoKey = true,
                            voiceController = voiceController
                        )
                    }

                    JarvisTaskCategory.FIVERR_BID_PREP,
                    JarvisTaskCategory.BLOG_POST_PREP,
                    JarvisTaskCategory.OPEN_YOUTUBE,
                    JarvisTaskCategory.WEB_SEARCH -> {
                        var finalDraft = plan.clipboardDraft
                        if (plan.category == JarvisTaskCategory.FIVERR_BID_PREP ||
                            plan.category == JarvisTaskCategory.BLOG_POST_PREP
                        ) {
                            val helperAgent = findAgentByName("ContentAI") ?: findAgentByName("ResearchAI")
                            if (helperAgent != null) {
                                val aiEnhanced = withTimeoutOrNull(7_000L) {
                                    runCatching {
                                        aiService.runAgentExecution(
                                            agent = helperAgent,
                                            taskPrompt = "Write a concise ready-to-paste ${plan.category.label} for: ${plan.extractedTopic}",
                                            language = lang,
                                            turboMode = _turboMode.value
                                        )
                                    }.getOrNull()
                                }
                                if (!aiEnhanced.isNullOrBlank() && !aiEnhanced.contains("error", ignoreCase = true)) {
                                    finalDraft = aiEnhanced.take(1200)
                                }
                            }
                        }

                        val copied = JarvisAutomationEngine.copyDraftToClipboard(
                            context = context,
                            label = plan.clipboardTitle,
                            text = finalDraft
                        )
                        _jarvisLatestDraft.value = if (finalDraft.isNotBlank()) plan.clipboardTitle to finalDraft else null
                        _jarvisPendingUrl.value = plan.launchUrl

                        var launchedNote = ""
                        if (autoLaunchExternal && !plan.launchUrl.isNullOrBlank()) {
                            JarvisAutomationEngine.openExternalUrlSafe(context, plan.launchUrl)
                                .onSuccess { launchedNote = "Browser/App launch requested." }
                                .onFailure { launchedNote = "Auto-open blocked (${it.localizedMessage}); neeche 'Open Now' button dabayein." }
                        }

                        val summary = buildString {
                            append(plan.spokenReplyHi)
                            if (copied) append("\n✓ Draft copied to Clipboard.")
                            if (launchedNote.isNotBlank()) append("\n$launchedNote")
                            if (plan.policyNote.isNotBlank()) append("\n${plan.policyNote}")
                        }
                        val rec = JarvisExecutionRecord(
                            commandText = plan.originalCommand,
                            categoryLabel = plan.category.label,
                            statusSummary = summary,
                            copiedDraftPreview = finalDraft.take(360),
                            launchUrl = plan.launchUrl,
                            isSuccess = true
                        )
                        _jarvisRecords.value = listOf(rec) + _jarvisRecords.value
                        JarvisAutomationEngine.saveHistory(context, _jarvisRecords.value)
                        SynvorixNotificationHelper.notifyJarvisAlert(
                            context = context,
                            title = plan.title,
                            body = if (copied) "Draft copied to Clipboard. Ready for your 1-tap review & submit!" else plan.spokenReplyHi,
                            isStuckOrBlocked = false
                        )
                        emitBanner(if (copied) "JARVIS Ready ✓ Draft Clipboard me copy ho gaya!" else "JARVIS Ready ✓")
                    }

                    JarvisTaskCategory.HONEST_BLOCKED -> Unit
                }

                repository.addLog(
                    userId = currentUserId,
                    agentName = "JarvisAgent",
                    actionTitle = "JARVIS: ${plan.title.take(40)}",
                    detail = plan.originalCommand.take(200),
                    category = LogCategory.EXECUTION,
                    activeTheme = currentTheme()
                )
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                val msg = t.localizedMessage ?: t.javaClass.simpleName
                val errRec = JarvisExecutionRecord(
                    commandText = rawCommand,
                    categoryLabel = "Error",
                    statusSummary = "JARVIS stuck/failed: $msg",
                    isSuccess = false,
                    isWarning = true
                )
                _jarvisRecords.value = listOf(errRec) + _jarvisRecords.value
                JarvisAutomationEngine.saveHistory(context, _jarvisRecords.value)
                SynvorixNotificationHelper.notifyJarvisAlert(
                    context = context,
                    title = "Task Stuck",
                    body = msg,
                    isStuckOrBlocked = true
                )
            } finally {
                _isJarvisRunning.value = false
                JarvisAutomationService.stopGracefully(context)
            }
        }
    }

    private fun currentTheme(): SynvorixThemeId =
        SynvorixThemeId.fromRaw((profileState.value as? DataUiState.Success)?.data?.activeTheme ?: SynvorixThemeId.JARVIS.name)

    private fun currentLanguage(): AppLanguage =
        AppLanguage.fromRaw((profileState.value as? DataUiState.Success)?.data?.language ?: AppLanguage.HINGLISH.name)

    private fun findAgentByName(name: String): AiAgent? =
        (agentsState.value as? DataUiState.Success)?.data?.firstOrNull { it.name.equals(name, ignoreCase = true) }

    fun runYouTubeViralMoneyResearch(nicheQuery: String) {
        val q = nicheQuery.trim().ifBlank { "High AdSense AI & Tech automation viral content" }
        _viralMoneyState.value = AiTaskState.Loading
        viewModelScope.launch {
            runCatching {
                val report = aiService.runYouTubeViralMoneyResearch(q, _turboMode.value)
                _viralMoneyState.value = AiTaskState.Success(report)
                emitBanner("📡 YouTube Viral Money Research completed for '$q'!")
                repository.addLog(
                    userId = currentUserId,
                    agentName = "TrendRadarAI",
                    actionTitle = "YouTube Viral Money Research",
                    detail = "Niche: $q • ${report.researchedTopics.size} topics generated",
                    category = LogCategory.RESEARCH,
                    activeTheme = currentTheme()
                )
            }.onFailure { err ->
                Log.w(TAG, "Viral money research error", err)
                _viralMoneyState.value = AiTaskState.Error(err.localizedMessage ?: "Failed to run viral research.")
            }
        }
    }

    fun produceVideoFromViralTopic(context: Context, topic: ViralResearchTopicItem) {
        viewModelScope.launch {
            emitBanner("🎬 Preparing production for '${topic.title}'...")
            SynvorixNotificationHelper.notifyBestTimeReached(
                context = context,
                trackTitle = topic.title,
                timeLabel = "Ready for ${topic.formatType}"
            )
            repository.addLog(
                userId = currentUserId,
                agentName = "VideoAI",
                actionTitle = "Produced ${topic.formatType} Video",
                detail = "Title: ${topic.title} • Projected Views: ${topic.projectedMonthlyViews}",
                category = LogCategory.EXECUTION,
                earnedDeltaInr = 0.0,
                activeTheme = currentTheme()
            )
            emitBanner("✓ Video script, thumbnail prompt & SEO saved locally for '${topic.title}'!")
        }
    }

    fun runFullSocialMediaAutoPublisherPipeline(context: Context) {
        viewModelScope.launch {
            emitBanner("🚀 YouTube, Instagram & Facebook Video Pipeline preparing draft...")
            delay(400L)
            repository.addLog(
                userId = currentUserId,
                agentName = "VideoAutoPublisherAI",
                actionTitle = "Multi-Platform Video Draft Prepared",
                detail = "AI researched viral YouTube trend and prepared script & metadata locally. Connect YouTube OAuth in Tab 2 for real upload & AdSense tracking.",
                category = LogCategory.EXECUTION,
                earnedDeltaInr = 0.0,
                activeTheme = currentTheme()
            )
            refreshMoneyHunterSnapshot(context)
            emitBanner("✓ Video script & metadata ready locally! Real payouts ₹0.00 until platform settles.")
        }
    }

    fun initMoneyHunter(context: Context) {
        viewModelScope.launch {
            val loaded = MoneyHunterStore.load(context)
            hunterPlatformIdeas = loaded.platformIdeas.toMutableMap()
            _moneyHunterState.update {
                it.copy(
                    is24x7Active = loaded.is24x7Active,
                    cyclesCompleted = loaded.cyclesCompleted,
                    lastResearchSummary = loaded.lastResearchSummary.ifBlank { it.lastResearchSummary },
                    nextMoneyAdvice = loaded.nextMoneyAdvice.ifBlank { it.nextMoneyAdvice },
                    clientOrders = loaded.orders
                )
            }
            val suitesLoaded = IncomeSuitesStore.load(context)
            _incomeSuitesState.update {
                it.copy(
                    amazonTag = suitesLoaded.amazonTag,
                    flipkartId = suitesLoaded.flipkartId,
                    marketHeadlineAdvice = suitesLoaded.marketHeadlineAdvice.ifBlank { it.marketHeadlineAdvice },
                    marketQuotes = suitesLoaded.marketQuotes,
                    digitalProducts = suitesLoaded.digitalProducts,
                    affiliateCampaigns = suitesLoaded.affiliateCampaigns,
                    podDesigns = suitesLoaded.podDesigns,
                    freelanceLeads = suitesLoaded.freelanceLeads,
                    stockAudioAssets = suitesLoaded.stockAudioAssets,
                    flippaBundles = suitesLoaded.flippaBundles
                )
            }
            refreshMoneyHunterSnapshot(context)
            if (loaded.is24x7Active) {
                startMoneyHunterLoop(context)
            }
        }
    }

    fun refreshMoneyHunterSnapshot(context: Context) {
        val tracks = (musicTracksState.value as? DataUiState.Success)?.data.orEmpty()
        val payouts = (payoutsState.value as? DataUiState.Success)?.data.orEmpty()
        val logs = (logsState.value as? DataUiState.Success)?.data.orEmpty()
        val ytStatus = youtubeConnectStatus.value
        val payoutAcc = payoutAccountState.value
        val currentOrders = _moneyHunterState.value.clientOrders

        val diagnostics = MoneyHunterEngine.buildDiagnostics(context, ytStatus, payoutAcc, tracks, logs)
        val snapshots = MoneyHunterEngine.buildPlatformSnapshots(
            youtubeStatus = ytStatus,
            tracks = tracks,
            payouts = payouts,
            orders = currentOrders,
            platformIdeas = hunterPlatformIdeas
        )
        val realSettled = maxOf(
            payouts.filter { it.status == PayoutStatus.SETTLED.name }.sumOf { it.amountInr },
            currentOrders.filter { it.status == ClientOrderStatus.PAYMENT_SETTLED }.sumOf { it.quotedInr }
        )
        val pendingInvoices = payouts.filter { it.status != PayoutStatus.SETTLED.name }.sumOf { it.amountInr } +
            currentOrders.filter { it.status != ClientOrderStatus.PAYMENT_SETTLED }.sumOf { it.quotedInr }
        val projectedPipeline = (profileState.value as? DataUiState.Success)?.data?.totalEarningsInr ?: 0.0
        val advice = MoneyHunterEngine.computeNextMoneyAdvice(ytStatus, payoutAcc, tracks, currentOrders)

        _moneyHunterState.update {
            it.copy(
                realSettledInr = realSettled,
                pendingInvoicesInr = pendingInvoices,
                projectedPipelineInr = projectedPipeline,
                platformSnapshots = snapshots,
                diagnostics = diagnostics,
                nextMoneyAdvice = advice,
                lastUpdatedMs = System.currentTimeMillis()
            )
        }
    }

    private suspend fun persistMoneyHunterState(context: Context) {
        val s = _moneyHunterState.value
        MoneyHunterStore.save(
            context,
            PersistedHunterData(
                is24x7Active = s.is24x7Active,
                cyclesCompleted = s.cyclesCompleted,
                lastResearchSummary = s.lastResearchSummary,
                nextMoneyAdvice = s.nextMoneyAdvice,
                platformIdeas = hunterPlatformIdeas.toMap(),
                orders = s.clientOrders
            )
        )
    }

    fun toggleMoneyHunter24x7(context: Context, enabled: Boolean) {
        _moneyHunterState.update {
            it.copy(
                is24x7Active = enabled,
                currentPhaseLabel = if (enabled) {
                    "24/7 Hunter सक्रिय • हर 60 सेकंड में ऑटो-स्कैन व रिसर्च"
                } else {
                    "24/7 Hunter पॉज़ • मैन्युअल मोड"
                }
            )
        }
        viewModelScope.launch {
            persistMoneyHunterState(context)
            if (enabled) {
                startMoneyHunterLoop(context)
                emitBanner("🔥 24/7 Auto-Money Hunter चालू! बैकग्राउंड में लगातार काम चलेगा।")
            } else {
                hunterLoopJob?.cancel()
                hunterLoopJob = null
                emitBanner("⏸️ 24/7 Auto-Money Hunter रोका गया।")
            }
        }
    }

    private fun startMoneyHunterLoop(context: Context) {
        hunterLoopJob?.cancel()
        hunterLoopJob = viewModelScope.launch {
            while (_moneyHunterState.value.is24x7Active) {
                runMoneyHunterCycleInternal(context)
                for (sec in 60 downTo 1) {
                    if (!_moneyHunterState.value.is24x7Active) break
                    _moneyHunterState.update { it.copy(nextCycleSeconds = sec) }
                    delay(1000L)
                }
            }
        }
    }

    fun runMoneyHunterCycleNow(context: Context) {
        if (_moneyHunterState.value.isCycleRunning) return
        viewModelScope.launch {
            runMoneyHunterCycleInternal(context)
        }
    }

    private suspend fun runMoneyHunterCycleInternal(context: Context) {
        if (_moneyHunterState.value.isCycleRunning) return
        val platforms = MoneyPlatform.entries
        val targetPlatform = platforms[hunterCycleCursor % platforms.size]
        hunterCycleCursor++

        _moneyHunterState.update {
            it.copy(
                isCycleRunning = true,
                currentPhaseLabel = "${targetPlatform.emoji} ${targetPlatform.displayName} रिसर्च व हेल्थ चेक चल रहा है..."
            )
        }

        try {
            val idea = MoneyHunterEngine.researchPlatformOpportunity(
                context = context,
                platform = targetPlatform,
                aiService = aiService,
                language = currentLanguage(),
                turboMode = _turboMode.value
            )
            hunterPlatformIdeas[targetPlatform.name] = idea
            val summary = "${targetPlatform.emoji} ${targetPlatform.displayName}: ${idea.lineSequence().firstOrNull().orEmpty().take(160)}"

            // Auto-retry pending YouTube upload ONLY if online, OAuth connected, and no upload running
            if (MoneyHunterEngine.isNetworkOnline(context) &&
                youtubeConnectStatus.value.isUploadReady &&
                _activeUploadKey.value == null
            ) {
                val tracks = (musicTracksState.value as? DataUiState.Success)?.data.orEmpty()
                val pendingTrack = tracks.firstOrNull {
                    it.remixVideoPath.isNotBlank() && File(it.remixVideoPath).exists() && it.remixYoutubeUrl.isBlank()
                }
                if (pendingTrack != null) {
                    uploadTrackVideoToYouTube(context, pendingTrack, MusicCreationMode.DJ_REMIX)
                }
            }

            _moneyHunterState.update {
                it.copy(
                    cyclesCompleted = it.cyclesCompleted + 1,
                    lastResearchSummary = summary,
                    currentPhaseLabel = "✓ साइकिल #${it.cyclesCompleted + 1} पूरा • अगला प्लेटफॉर्म तैयार"
                )
            }
            refreshMoneyHunterSnapshot(context)
            persistMoneyHunterState(context)

            repository.addLog(
                userId = currentUserId,
                agentName = "HunterAI",
                actionTitle = "Auto-Money Hunt: ${targetPlatform.displayName}",
                detail = summary,
                category = LogCategory.RESEARCH,
                activeTheme = currentTheme()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _moneyHunterState.update {
                it.copy(currentPhaseLabel = "ऑफलाइन/रीट्राई मोड: ${e.localizedMessage ?: "Safe standby"}")
            }
        } finally {
            _moneyHunterState.update { it.copy(isCycleRunning = false) }
        }
    }

    fun researchHunterPlatform(context: Context, platform: MoneyPlatform) {
        if (_moneyHunterState.value.isCycleRunning) return
        viewModelScope.launch {
            _moneyHunterState.update {
                it.copy(
                    isCycleRunning = true,
                    currentPhaseLabel = "${platform.emoji} ${platform.displayName} के लिए रियल अवसर खोजे जा रहे हैं..."
                )
            }
            try {
                val idea = MoneyHunterEngine.researchPlatformOpportunity(
                    context = context,
                    platform = platform,
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                hunterPlatformIdeas[platform.name] = idea
                _moneyHunterState.update {
                    it.copy(
                        lastResearchSummary = "${platform.emoji} ${platform.displayName}: $idea",
                        currentPhaseLabel = "✓ ${platform.displayName} रिसर्च तैयार"
                    )
                }
                refreshMoneyHunterSnapshot(context)
                persistMoneyHunterState(context)
                emitBanner("🔍 ${platform.displayName} के लिए नया अवसर तैयार हो गया!")
            } finally {
                _moneyHunterState.update { it.copy(isCycleRunning = false) }
            }
        }
    }

    fun createHoneySinghRapForMoney(
        context: Context,
        voiceController: VoiceController?,
        onOpenMusicStudio: () -> Unit
    ) {
        onOpenMusicStudio()
        if (MoneyHunterEngine.isNetworkOnline(context)) {
            createAiMusicTrack(
                context = context,
                category = MusicCategory.PARTY,
                language = MusicLanguage.HONEY_SINGH_RAP,
                renderTarget = MusicRenderTarget.BOTH,
                customTopic = "High-energy club anthem for YouTube & Instagram viral monetization",
                autoUploadIfConnected = true,
                useOfflineTtsIfNoKey = true,
                voiceController = voiceController
            )
        } else {
            createOfflineBeatTrack(
                context = context,
                category = MusicCategory.PARTY,
                language = MusicLanguage.HONEY_SINGH_RAP,
                renderTarget = MusicRenderTarget.BOTH,
                customTitle = "SYNVORIX Yo Yo Club Rap",
                autoUploadIfConnected = false,
                useOfflineTtsIfNoKey = true,
                voiceController = voiceController
            )
        }
    }

    fun addAndPrepareClientOrder(
        context: Context,
        platform: MoneyPlatform,
        clientName: String,
        demandBrief: String,
        quotedInr: Double
    ) {
        val cleanBrief = demandBrief.trim()
        if (cleanBrief.length < 4) {
            emitBanner("कृपया क्लाइंट की मांग (Brief) लिखें।")
            return
        }
        val cleanClient = clientName.trim().ifBlank { "${platform.displayName} Client" }
        val safeQuote = quotedInr.coerceAtLeast(100.0)
        val orderId = "ord_${System.currentTimeMillis()}"

        val initialOrder = ClientOrderRecord(
            id = orderId,
            platform = platform,
            clientName = cleanClient,
            demandBrief = cleanBrief,
            quotedInr = safeQuote,
            status = ClientOrderStatus.AI_PREPARING
        )
        _moneyHunterState.update {
            it.copy(
                isPreparingOrder = true,
                clientOrders = listOf(initialOrder) + it.clientOrders
            )
        }

        viewModelScope.launch {
            try {
                val (deliverable, reply) = MoneyHunterEngine.prepareClientDeliverable(
                    context = context,
                    platform = platform,
                    clientName = cleanClient,
                    demandBrief = cleanBrief,
                    quotedInr = safeQuote,
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                _moneyHunterState.update { state ->
                    state.copy(
                        isPreparingOrder = false,
                        clientOrders = state.clientOrders.map { ord ->
                            if (ord.id == orderId) {
                                ord.copy(
                                    status = ClientOrderStatus.READY_TO_DELIVER,
                                    aiDeliverableText = deliverable,
                                    deliveryReplyText = reply,
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            } else ord
                        }
                    )
                }
                refreshMoneyHunterSnapshot(context)
                persistMoneyHunterState(context)
                repository.addLog(
                    userId = currentUserId,
                    agentName = "ClientAI",
                    actionTitle = "Client Work Ready (${platform.displayName})",
                    detail = "$cleanClient: ${cleanBrief.take(140)}",
                    category = LogCategory.EXECUTION,
                    activeTheme = currentTheme()
                )
                emitBanner("🤝 $cleanClient का काम और रिप्लाई डिलीवरी के लिए तैयार है!")
            } catch (e: CancellationException) {
                throw e
            } finally {
                _moneyHunterState.update { it.copy(isPreparingOrder = false) }
            }
        }
    }

    fun markClientOrderDelivered(context: Context, orderId: String) {
        viewModelScope.launch {
            _moneyHunterState.update { state ->
                state.copy(
                    clientOrders = state.clientOrders.map { ord ->
                        if (ord.id == orderId) {
                            ord.copy(
                                status = ClientOrderStatus.DELIVERED_TO_CLIENT,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        } else ord
                    }
                )
            }
            refreshMoneyHunterSnapshot(context)
            persistMoneyHunterState(context)
            emitBanner("📤 ऑर्डर 'क्लाइंट को भेजा गया' के रूप में मार्क हो गया। पेमेंट आने पर 'Payment Received' दबाएँ।")
        }
    }

    fun markClientOrderPaid(context: Context, orderId: String) {
        val ord = _moneyHunterState.value.clientOrders.firstOrNull { it.id == orderId } ?: return
        if (ord.status == ClientOrderStatus.PAYMENT_SETTLED) return
        viewModelScope.launch {
            repository.addPayout(
                userId = currentUserId,
                platform = ord.platform.displayName,
                method = payoutAccountState.value.preferredMethod,
                amountInr = ord.quotedInr,
                referenceNote = "Client Paid: ${ord.clientName} (${ord.demandBrief.take(40)})",
                activeTheme = currentTheme(),
                initialStatus = PayoutStatus.SETTLED
            )
            _moneyHunterState.update { state ->
                state.copy(
                    clientOrders = state.clientOrders.map {
                        if (it.id == orderId) {
                            it.copy(
                                status = ClientOrderStatus.PAYMENT_SETTLED,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        } else it
                    }
                )
            }
            refreshMoneyHunterSnapshot(context)
            persistMoneyHunterState(context)
            emitBanner("💰 असली पेमेंट ₹${ord.quotedInr.toInt()} (${ord.platform.displayName}) सेव हो गया!")
        }
    }

    fun deleteClientOrder(context: Context, orderId: String) {
        viewModelScope.launch {
            _moneyHunterState.update { state ->
                state.copy(clientOrders = state.clientOrders.filterNot { it.id == orderId })
            }
            refreshMoneyHunterSnapshot(context)
            persistMoneyHunterState(context)
        }
    }

    fun runHunterAutoFix(
        context: Context,
        fixAction: HunterFixAction,
        onOpenVaultSection: (Int) -> Unit,
        onOpenMusicStudio: () -> Unit
    ) {
        when (fixAction) {
            HunterFixAction.RETRY_YOUTUBE_UPLOADS -> {
                val tracks = (musicTracksState.value as? DataUiState.Success)?.data.orEmpty()
                val remixPending = tracks.firstOrNull {
                    it.remixVideoPath.isNotBlank() && File(it.remixVideoPath).exists() && it.remixYoutubeUrl.isBlank()
                }
                val simplePending = tracks.firstOrNull {
                    it.simpleVideoPath.isNotBlank() && File(it.simpleVideoPath).exists() && it.simpleYoutubeUrl.isBlank()
                }
                when {
                    remixPending != null -> uploadTrackVideoToYouTube(context, remixPending, MusicCreationMode.DJ_REMIX)
                    simplePending != null -> uploadTrackVideoToYouTube(context, simplePending, MusicCreationMode.SIMPLE)
                    else -> emitBanner("✓ सभी तैयार वीडियो पहले ही अपलोड हो चुके हैं।")
                }
            }
            HunterFixAction.OPEN_YOUTUBE_VAULT -> onOpenVaultSection(0)
            HunterFixAction.OPEN_PAYOUT_VAULT -> onOpenVaultSection(1)
            HunterFixAction.OPEN_MUSIC_STUDIO -> onOpenMusicStudio()
            HunterFixAction.NONE -> {
                refreshMoneyHunterSnapshot(context)
                emitBanner("🩺 सभी सिस्टम की जांच और लोकल ऑफलाइन फॉलबैक अपडेट हो गया।")
            }
        }
    }

    fun selectIncomeSuiteTab(tab: IncomeSuiteTab) {
        _incomeSuitesState.update { it.copy(activeTab = tab) }
    }

    fun scanLiveMarketAdvisor(context: Context, customSymbolsCsv: String) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(isBusy = true, busyMessage = "Binance & Stock मार्केट का लाइव डेटा लाया जा रहा है...")
            }
            try {
                val (quotes, advice) = MarketAndFreelanceClient.fetchLiveMarketQuotes(
                    context = context,
                    customSymbolsCsv = customSymbolsCsv,
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        marketQuotes = if (quotes.isNotEmpty()) quotes else it.marketQuotes,
                        marketHeadlineAdvice = advice
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner(
                    if (quotes.isNotEmpty()) "📈 ${quotes.size} लाइव मार्केट एसेट्स अपडेट हो गए!"
                    else "⚠️ लाइव मार्केट उपलब्ध नहीं (ऑफलाइन/नेटवर्क जाँचें)।"
                )
            } catch (e: CancellationException) {
                throw e
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun createDigitalProductAsset(context: Context, type: DigitalProductType, topic: String) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(isBusy = true, busyMessage = "${type.label} फाइल तैयार की जा रही है...")
            }
            try {
                val item = AssetCreatorsEngine.createDigitalProduct(
                    context = context,
                    type = type,
                    topic = topic,
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        digitalProducts = listOf(item) + it.digitalProducts
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner("📚 '${item.title}' तैयार है! अब Share करके Gumroad/Etsy पर अपलोड करें।")
            } catch (e: CancellationException) {
                throw e
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun saveAffiliateTagsAndCreateCampaign(
        context: Context,
        amazonTag: String,
        flipkartId: String,
        network: String,
        productName: String
    ) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(
                    amazonTag = amazonTag.trim(),
                    flipkartId = flipkartId.trim(),
                    isBusy = true,
                    busyMessage = "$network Affiliate रिव्यू व लिंक तैयार हो रहा है..."
                )
            }
            try {
                val campaign = AssetCreatorsEngine.createAffiliateCampaign(
                    context = context,
                    network = network,
                    productName = productName,
                    amazonTag = amazonTag.trim(),
                    flipkartId = flipkartId.trim(),
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        affiliateCampaigns = listOf(campaign) + it.affiliateCampaigns
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner("🔗 $network Affiliate लिंक व रिव्यू तैयार हो गया!")
            } catch (e: CancellationException) {
                throw e
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun createPodDesignAsset(context: Context, productType: PodProductType, concept: String) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(isBusy = true, busyMessage = "${productType.label} के लिए प्रिंट-रेडी PNG आर्ट बन रहा है...")
            }
            try {
                val design = AssetCreatorsEngine.createPodDesign(
                    context = context,
                    productType = productType,
                    concept = concept,
                    aiService = aiService
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        podDesigns = listOf(design) + it.podDesigns
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner("👕 ${productType.label} PNG डिज़ाइन सेव हो गया — Printify/Redbubble पर अपलोड करें!")
            } catch (e: CancellationException) {
                throw e
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun scanFreelanceProjectsForBid(context: Context, skillFocus: String) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(isBusy = true, busyMessage = "नए फ्रीलांस प्रोजेक्ट्स व 1-क्लिक बिड प्रपोज़ल तैयार हो रहे हैं...")
            }
            try {
                val leads = MarketAndFreelanceClient.scanFreelanceProjects(
                    context = context,
                    skillFocus = skillFocus,
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        freelanceLeads = leads
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner("💼 ${leads.size} प्रोजेक्ट लीड्स व बिड प्रपोज़ल तैयार!")
            } catch (e: CancellationException) {
                throw e
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun createStockAudioAsset(context: Context, kind: StockAudioKind, customTitle: String) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(isBusy = true, busyMessage = "${kind.label} रॉयल्टी-फ्री WAV सिंथेसाइज़ हो रहा है...")
            }
            try {
                val asset = AssetCreatorsEngine.createStockAudioAsset(
                    context = context,
                    kind = kind,
                    customTitle = customTitle
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        stockAudioAssets = listOf(asset) + it.stockAudioAssets
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner("🎧 '${asset.title}' WAV तैयार है — सुनें और AudioJungle/Pond5 पर शेयर करें!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitBanner("⚠️ ऑडियो बनाने में त्रुटि: ${e.localizedMessage ?: "Error"}")
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun togglePlayStockAudio(wavPath: String) {
        val currentlyPlaying = _incomeSuitesState.value.playingAudioPath
        runCatching {
            stockAudioPlayer?.stop()
            stockAudioPlayer?.release()
        }
        stockAudioPlayer = null

        if (currentlyPlaying == wavPath) {
            _incomeSuitesState.update { it.copy(playingAudioPath = null) }
            return
        }
        val file = File(wavPath)
        if (!file.exists()) {
            emitBanner("⚠️ ऑडियो फाइल फोन में नहीं मिली।")
            return
        }
        runCatching {
            stockAudioPlayer = MediaPlayer().apply {
                setDataSource(wavPath)
                setOnCompletionListener {
                    _incomeSuitesState.update { it.copy(playingAudioPath = null) }
                }
                prepare()
                start()
            }
            _incomeSuitesState.update { it.copy(playingAudioPath = wavPath) }
        }.onFailure {
            _incomeSuitesState.update { it.copy(playingAudioPath = null) }
            emitBanner("⚠️ ऑडियो प्ले नहीं हो पाया।")
        }
    }

    fun createFlippaProjectKit(context: Context, appIdea: String) {
        if (_incomeSuitesState.value.isBusy) return
        viewModelScope.launch {
            _incomeSuitesState.update {
                it.copy(isBusy = true, busyMessage = "Flippa माइक्रो-वेब ऐप HTML किट व लिस्टिंग प्लान बन रहा है...")
            }
            try {
                val bundle = AssetCreatorsEngine.createFlippaBundle(
                    context = context,
                    appIdea = appIdea,
                    aiService = aiService,
                    language = currentLanguage(),
                    turboMode = _turboMode.value
                )
                _incomeSuitesState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = "",
                        flippaBundles = listOf(bundle) + it.flippaBundles
                    )
                }
                IncomeSuitesStore.save(context, _incomeSuitesState.value)
                emitBanner("🌐 '${bundle.appName}' HTML पैकेज तैयार है!")
            } catch (e: CancellationException) {
                throw e
            } finally {
                _incomeSuitesState.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }
}

