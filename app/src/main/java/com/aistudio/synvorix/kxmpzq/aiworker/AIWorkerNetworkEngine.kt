package com.aistudio.synvorix.kxmpzq.aiworker

import android.content.Context
import android.util.Log
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.data.YouTubeClient
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import com.aistudio.synvorix.kxmpzq.paymentreceiver.PaymentReceiverEngine
import com.aistudio.synvorix.kxmpzq.protocol500.Protocol500NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class WorkerLiveStatus(val label: String) {
    WORKING("Working"),
    ONLINE("Online"),
    ALERTING("Alerting"),
    OFFLINE("Offline")
}

enum class WorkerPipelineStage(val label: String, val stepNumber: Int) {
    CONTENT_CREATION("Content Creation", 1),
    CLIENT_SEARCH("Client Search", 2),
    PROPOSAL_WRITING("Proposal Writing", 3),
    UPLOAD("Upload & Publish", 4),
    ANALYTICS("Analytics & Payouts", 5)
}

data class PipelineStageSummary(
    val stage: WorkerPipelineStage,
    val totalWorkers: Int,
    val workingWorkers: Int,
    val queuedTasks: Int
)

data class WorkerNodeSpec(
    val workerIndex: Int,
    val codename: String,
    val platformFocus: String,
    val specialty: String,
    val fallbackPeerCodename: String,
    val pipelineStage: WorkerPipelineStage = WorkerPipelineStage.CONTENT_CREATION
)

data class WorkerNodeState(
    val workerIndex: Int,
    val codename: String,
    val platformFocus: String,
    val specialty: String,
    val status: WorkerLiveStatus,
    val currentTaskTitle: String,
    val lastActiveMillis: Long,
    val idleMinutes: Int,
    val tasksCompleted: Int,
    val autoFixCount: Int,
    val peerAlertNote: String = "",
    val pipelineStage: WorkerPipelineStage = WorkerPipelineStage.CONTENT_CREATION
)

data class InterWorkerAlert(
    val id: String,
    val fromWorker: String,
    val toWorker: String,
    val reason: String,
    val autoFixAction: String,
    val timestampMillis: Long
)

data class ActiveEarningSystemState(
    val id: String,
    val systemName: String,
    val workerLabel: String,
    val isRunning: Boolean = true,
    val currentAction: String
)

data class LiveBrowserAction(
    val workerIndex: Int,
    val workerCodename: String,
    val actionType: String,
    val targetUrlOrApp: String,
    val liveDetail: String,
    val isErrorFixing: Boolean = false
)

data class WorkerNetworkSnapshot(
    val nodes: List<WorkerNodeState> = emptyList(),
    val interWorkerAlerts: List<InterWorkerAlert> = emptyList(),
    val autoFixRuns: Int = 0,
    val lastWatchdogMillis: Long = 0L,
    val lastSummary: String = "20 AI Workers synced.",
    val activeNarrationLine: String = "Hi, I'm Ria. All 20 workers are synced and ready for your command.",
    val narrationNonce: Long = 0L,
    val activeFocusWorkerIndex: Int = 1,
    val activeEarningSystems: List<ActiveEarningSystemState> = emptyList(),
    val liveBrowserActions: List<LiveBrowserAction> = emptyList(),
    val latestQaSummary: String = "Auto-QA Gate Active (Checks quality before client delivery)",
    val pipelineStages: List<PipelineStageSummary> = emptyList(),
    val failedTasksCount: Int = 0,
    val autoRetriedCount: Int = 0
)

object AiWorkerNarrationBuilder {
    fun buildNarrationLine(
        cycleCount: Int,
        focusWorker: WorkerNodeState,
        nextWorker: WorkerNodeState,
        settledPaymentCount: Int,
        alertingWorker: WorkerNodeState? = null
    ): String {
        if (settledPaymentCount > 0) {
            return "Task completed successfully. Payment received."
        }
        if (alertingWorker != null) {
            return "I detected an error in Worker ${alertingWorker.workerIndex}, fixing it now."
        }
        return when (cycleCount % 4) {
            0 -> "Worker ${focusWorker.workerIndex}, please start the ${focusWorker.platformFocus} task now."
            1 -> "I am currently working on the ${focusWorker.platformFocus} task, and my team is handling ${nextWorker.platformFocus}. How can I help you?"
            2 -> "Task completed. Moving to next task automatically with Worker ${nextWorker.workerIndex}."
            else -> "Now moving to the next task. Worker ${nextWorker.workerIndex}, please start the ${nextWorker.platformFocus} workflow."
        }
    }
}

object WorkerIdleWatchdogMath {
    const val DEFAULT_IDLE_THRESHOLD_MS = 5L * 60L * 1000L

    fun findStaleWorkerIndices(
        lastActiveByWorker: Map<Int, Long>,
        nowMillis: Long,
        thresholdMs: Long = DEFAULT_IDLE_THRESHOLD_MS
    ): List<Int> {
        return lastActiveByWorker
            .filter { (_, lastMs) -> lastMs <= 0L || (nowMillis - lastMs) >= thresholdMs }
            .keys
            .sorted()
    }
}

internal class WorkerNetworkStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "alex_worker_network_store",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_LAST_ACTIVE_MAP = "worker_last_active_json"
        private const val KEY_COMPLETED_MAP = "worker_completed_json"
        private const val KEY_AUTOFIX_MAP = "worker_autofix_json"
        private const val KEY_INTER_ALERTS = "inter_worker_alerts_json"
        private const val KEY_AUTOFIX_RUNS = "total_autofix_runs"
        private const val KEY_LAST_IDLE_NOTIF_AT = "last_idle_notif_at"
    }

    fun getLongMap(key: String): MutableMap<Int, Long> {
        val raw = prefs.getString(key, "{}") ?: "{}"
        return runCatching {
            val o = JSONObject(raw)
            val map = mutableMapOf<Int, Long>()
            o.keys().forEach { k ->
                k.toIntOrNull()?.let { idx -> map[idx] = o.optLong(k, 0L) }
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    fun saveLongMap(key: String, map: Map<Int, Long>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs.edit().putString(key, o.toString()).apply()
    }

    fun getIntMap(key: String): MutableMap<Int, Int> {
        val raw = prefs.getString(key, "{}") ?: "{}"
        return runCatching {
            val o = JSONObject(raw)
            val map = mutableMapOf<Int, Int>()
            o.keys().forEach { k ->
                k.toIntOrNull()?.let { idx -> map[idx] = o.optInt(k, 0) }
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    fun saveIntMap(key: String, map: Map<Int, Int>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs.edit().putString(key, o.toString()).apply()
    }

    fun getLastActiveMap(): MutableMap<Int, Long> = getLongMap(KEY_LAST_ACTIVE_MAP)
    fun saveLastActiveMap(map: Map<Int, Long>) = saveLongMap(KEY_LAST_ACTIVE_MAP, map)

    fun getCompletedMap(): MutableMap<Int, Int> = getIntMap(KEY_COMPLETED_MAP)
    fun saveCompletedMap(map: Map<Int, Int>) = saveIntMap(KEY_COMPLETED_MAP, map)

    fun getAutoFixMap(): MutableMap<Int, Int> = getIntMap(KEY_AUTOFIX_MAP)
    fun saveAutoFixMap(map: Map<Int, Int>) = saveIntMap(KEY_AUTOFIX_MAP, map)

    fun getInterWorkerAlerts(): List<InterWorkerAlert> {
        val raw = prefs.getString(KEY_INTER_ALERTS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                InterWorkerAlert(
                    id = o.optString("id"),
                    fromWorker = o.optString("fromWorker"),
                    toWorker = o.optString("toWorker"),
                    reason = o.optString("reason"),
                    autoFixAction = o.optString("autoFixAction"),
                    timestampMillis = o.optLong("timestampMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveInterWorkerAlerts(list: List<InterWorkerAlert>) {
        val arr = JSONArray()
        list.take(30).forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("fromWorker", a.fromWorker)
                put("toWorker", a.toWorker)
                put("reason", a.reason)
                put("autoFixAction", a.autoFixAction)
                put("timestampMillis", a.timestampMillis)
            })
        }
        prefs.edit().putString(KEY_INTER_ALERTS, arr.toString()).apply()
    }

    fun getAutoFixRuns(): Int = prefs.getInt(KEY_AUTOFIX_RUNS, 0)
    fun incrementAutoFixRuns(): Int {
        val next = getAutoFixRuns() + 1
        prefs.edit().putInt(KEY_AUTOFIX_RUNS, next).apply()
        return next
    }

    fun getLastIdleNotifAt(): Long = prefs.getLong(KEY_LAST_IDLE_NOTIF_AT, 0L)
    fun setLastIdleNotifAt(ts: Long) = prefs.edit().putLong(KEY_LAST_IDLE_NOTIF_AT, ts).apply()

    fun nextCycleCounter(): Int {
        val next = prefs.getInt("nonstop_cycle_counter", 0) + 1
        prefs.edit().putInt("nonstop_cycle_counter", next).apply()
        return next
    }
}

/**
 * Connected 10-Worker Mesh, Inter-Worker Alert Bus, Auto-Fix Engine & 5-Minute Idle Watchdog.
 * - Connects all 10 AI Workers so any OTP/API block alerts peer workers to take over fallback prep.
 * - Detects >5 minute idle workers and auto-assigns fresh Fiverr / Affiliate / YouTube / SEO tasks.
 * - Runs autonomous YouTube auto-upload (when OAuth token + MP4 exist) and Bank Auto-Withdraw check.
 */
class AIWorkerNetworkEngine private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val store = WorkerNetworkStore(appContext)
    private val aiKeyStore = AiKeyStore(appContext)
    private val workerDb = AIWorkerDatabase.getInstance(appContext)
    private val workerRepo = AIWorkerRepository(workerDb)
    private val synvorixRepo = SynvorixRepository(appContext)
    private val youTubeClient = YouTubeClient()
    private val notifHelper = AIWorkerNotificationHelper(appContext)
    private val mutex = Mutex()

    companion object {
        val WORKER_SPECS: List<WorkerNodeSpec> = listOf(
            WorkerNodeSpec(1, "YouTubeAI", "YouTube", "Auto Upload & Shorts Publishing", "SeoTrendAI", WorkerPipelineStage.UPLOAD),
            WorkerNodeSpec(2, "FiverrAI", "Fiverr", "Gig Pitching & Order Delivery", "ContentScriptAI", WorkerPipelineStage.PROPOSAL_WRITING),
            WorkerNodeSpec(3, "UpworkAI", "Upwork", "Proposal Drafting & Client Chat", "ContentScriptAI", WorkerPipelineStage.PROPOSAL_WRITING),
            WorkerNodeSpec(4, "AffiliateAI", "Affiliate", "High-Margin Link & Review Packs", "EcommerceOpsAI", WorkerPipelineStage.CLIENT_SEARCH),
            WorkerNodeSpec(5, "ContentScriptAI", "Content", "Scripts, Blogs & Client Copy", "WordPressBlogAI", WorkerPipelineStage.CONTENT_CREATION),
            WorkerNodeSpec(6, "ThumbnailDesignAI", "Thumbnail", "16:9 High-CTR AI Thumbnails", "VisionCameraAI", WorkerPipelineStage.CONTENT_CREATION),
            WorkerNodeSpec(7, "WhatsAppClientAI", "WhatsApp", "Client Support & Delivery Sync", "AutoQaGuardAI", WorkerPipelineStage.PROPOSAL_WRITING),
            WorkerNodeSpec(8, "VideoRenderAI", "Video", "Production Cues & MP4 Rendering", "YouTubeAI", WorkerPipelineStage.CONTENT_CREATION),
            WorkerNodeSpec(9, "SeoTrendAI", "SEO/Trends", "Viral Topic & Keyword Radar", "YouTubeAI", WorkerPipelineStage.CLIENT_SEARCH),
            WorkerNodeSpec(10, "PayoutAuditAI", "Payouts", "UPI QR, Invoices & Bank Withdraw", "AutoQaGuardAI", WorkerPipelineStage.ANALYTICS),
            WorkerNodeSpec(11, "SocialMediaAI", "Social Media", "Instagram, Facebook, X & Reels Auto-Post", "TelegramBotAI", WorkerPipelineStage.UPLOAD),
            WorkerNodeSpec(12, "TelegramBotAI", "Telegram", "Channel Broadcasts & Deal Bots", "SocialMediaAI", WorkerPipelineStage.UPLOAD),
            WorkerNodeSpec(13, "MusicStudioAI", "Music & DJ", "Original Tracks, DJ Remix & Lyrics", "VideoRenderAI", WorkerPipelineStage.CONTENT_CREATION),
            WorkerNodeSpec(14, "CyberGuardAI", "Cyber/Bounty", "VAPT, Bug Bounty & AI Security Audits", "AutoQaGuardAI", WorkerPipelineStage.CLIENT_SEARCH),
            WorkerNodeSpec(15, "WordPressBlogAI", "Blog/AdSense", "WordPress Posts & AdSense SEO", "SeoTrendAI", WorkerPipelineStage.PROPOSAL_WRITING),
            WorkerNodeSpec(16, "EcommerceOpsAI", "E-Commerce", "Shopify, Amazon & Flipkart Listings", "AffiliateAI", WorkerPipelineStage.UPLOAD),
            WorkerNodeSpec(17, "MerchKdpAI", "Merch/KDP", "POD Designs, eBooks & Templates", "ThumbnailDesignAI", WorkerPipelineStage.CONTENT_CREATION),
            WorkerNodeSpec(18, "VisionCameraAI", "Camera/Vision", "Live Camera Scan & Product Studio", "ThumbnailDesignAI", WorkerPipelineStage.CLIENT_SEARCH),
            WorkerNodeSpec(19, "QuantFinanceAI", "Crypto/Quant", "Spot/Grid Signals & Market Radar", "PayoutAuditAI", WorkerPipelineStage.ANALYTICS),
            WorkerNodeSpec(20, "AutoQaGuardAI", "Auto-QA/Apps", "Pre-Delivery Quality & Play Store Ops", "PayoutAuditAI", WorkerPipelineStage.ANALYTICS)
        )

        private val AUTO_ASSIGN_TEMPLATES = listOf(
            Triple("Fiverr", WorkerTaskType.CONTENT, "Create high-converting Fiverr gig proposal + deliverable pack"),
            Triple("YouTube", WorkerTaskType.SCRIPT, "Draft viral Shorts script + SEO title/tags pack"),
            Triple("Affiliate", WorkerTaskType.CONTENT, "Prepare trending product comparison & affiliate disclosure draft"),
            Triple("Upwork", WorkerTaskType.CONTENT, "Build Upwork automation proposal + sample architecture brief"),
            Triple("Thumbnail", WorkerTaskType.THUMBNAIL, "Generate high-CTR 16:9 thumbnail concept for next upload"),
            Triple("Social Media", WorkerTaskType.CONTENT, "Create Instagram Reels hook, caption & hashtag cluster"),
            Triple("Music & DJ", WorkerTaskType.SCRIPT, "Compose Hindi/Punjabi hook lyrics + DJ beat arrangement"),
            Triple("Cyber/Bounty", WorkerTaskType.CONTENT, "Prepare OWASP LLM & Web App authorized audit checklist"),
            Triple("Blog/AdSense", WorkerTaskType.CONTENT, "Draft high-RPM WordPress article with internal SEO links"),
            Triple("E-Commerce", WorkerTaskType.CONTENT, "Optimize Shopify & Amazon product listing bullets & schema")
        )

        @Volatile
        private var INSTANCE: AIWorkerNetworkEngine? = null

        fun getInstance(context: Context): AIWorkerNetworkEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AIWorkerNetworkEngine(context).also { INSTANCE = it }
            }
        }
    }

    private val _snapshot = MutableStateFlow(buildInitialSnapshot())
    val snapshot: StateFlow<WorkerNetworkSnapshot> = _snapshot.asStateFlow()

    private fun buildInitialSnapshot(): WorkerNetworkSnapshot {
        val now = System.currentTimeMillis()
        val lastActive = store.getLastActiveMap()
        val completed = store.getCompletedMap()
        val autoFixes = store.getAutoFixMap()
        val nodes = WORKER_SPECS.map { spec ->
            val lastMs = lastActive[spec.workerIndex] ?: now
            if (!lastActive.containsKey(spec.workerIndex)) {
                lastActive[spec.workerIndex] = now
            }
            WorkerNodeState(
                workerIndex = spec.workerIndex,
                codename = spec.codename,
                platformFocus = spec.platformFocus,
                specialty = spec.specialty,
                status = WorkerLiveStatus.ONLINE,
                currentTaskTitle = "Ready in 20-Worker Mesh",
                lastActiveMillis = lastMs,
                idleMinutes = ((now - lastMs).coerceAtLeast(0L) / 60_000L).toInt(),
                tasksCompleted = completed[spec.workerIndex] ?: 0,
                autoFixCount = autoFixes[spec.workerIndex] ?: 0,
                pipelineStage = spec.pipelineStage
            )
        }
        store.saveLastActiveMap(lastActive)
        return WorkerNetworkSnapshot(
            nodes = nodes,
            interWorkerAlerts = store.getInterWorkerAlerts(),
            autoFixRuns = store.getAutoFixRuns(),
            lastWatchdogMillis = now,
            activeNarrationLine = "Hi, I'm Ria. All 20 workers are synced and ready for your command.",
            narrationNonce = now,
            activeFocusWorkerIndex = 1,
            activeEarningSystems = buildActiveSystemsList(nodes),
            liveBrowserActions = buildLiveBrowserActions(nodes, focusWorkerIndex = 1),
            pipelineStages = buildPipelineStageSummaries(nodes, emptyList())
        )
    }

    private fun buildPipelineStageSummaries(
        nodes: List<WorkerNodeState>,
        tasks: List<AITask>
    ): List<PipelineStageSummary> {
        return WorkerPipelineStage.entries.map { stage ->
            val stageNodes = nodes.filter { it.pipelineStage == stage }
            val stageWorkerIndices = stageNodes.map { it.workerIndex }.toSet()
            val queued = tasks.count {
                it.status == TaskStatus.ACTIVE && specForPlatform(it.platform).workerIndex in stageWorkerIndices
            }
            PipelineStageSummary(
                stage = stage,
                totalWorkers = stageNodes.size,
                workingWorkers = stageNodes.count { it.status == WorkerLiveStatus.WORKING },
                queuedTasks = queued
            )
        }
    }

    private fun buildLiveBrowserActions(
        nodes: List<WorkerNodeState>,
        focusWorkerIndex: Int
    ): List<LiveBrowserAction> {
        fun actionFor(node: WorkerNodeState): LiveBrowserAction {
            if (node.status == WorkerLiveStatus.ALERTING) {
                return LiveBrowserAction(
                    workerIndex = node.workerIndex,
                    workerCodename = node.codename,
                    actionType = "AUTO-FIX",
                    targetUrlOrApp = "${node.platformFocus} Guard",
                    liveDetail = "Worker ${node.workerIndex} resolving ${node.currentTaskTitle}",
                    isErrorFixing = true
                )
            }
            return when (node.workerIndex) {
                1 -> LiveBrowserAction(1, node.codename, "BROWSER", "studio.youtube.com", "Worker 1 is opening YouTube Studio in browser: ${node.currentTaskTitle}")
                2 -> LiveBrowserAction(2, node.codename, "TYPING", "fiverr.com/seller", "Worker 2 is typing on Fiverr: ${node.currentTaskTitle}")
                3 -> LiveBrowserAction(3, node.codename, "TYPING", "upwork.com/nx", "Worker 3 is drafting Upwork client bid: ${node.currentTaskTitle}")
                4 -> LiveBrowserAction(4, node.codename, "SCANNING", "affiliate-radar", "Worker 4 is generating earning Affiliate link pack")
                5 -> LiveBrowserAction(5, node.codename, "TYPING", "ai-script-pad", "Worker 5 is writing high-retention script & copy")
                6 -> LiveBrowserAction(6, node.codename, "SCANNING", "thumb-16x9-lab", "Worker 6 is generating high-CTR 16:9 thumbnail")
                11 -> LiveBrowserAction(11, node.codename, "BROWSER", "instagram.com/reels", "Worker 11 is queueing Reels & social captions in browser")
                13 -> LiveBrowserAction(13, node.codename, "SCANNING", "audio-dj-studio", "Worker 13 is composing music & DJ remix stems")
                14 -> LiveBrowserAction(14, node.codename, "SCANNING", "hackerone-scope", "Worker 14 is scanning authorized cyber & LLM audit checklists")
                20 -> LiveBrowserAction(20, node.codename, "QA GATE", "auto-qa-engine", "Worker 20 is auditing client deliverable quality before send")
                else -> LiveBrowserAction(node.workerIndex, node.codename, "SCANNING", node.platformFocus.lowercase(), "Worker ${node.workerIndex} (${node.codename}) is running ${node.currentTaskTitle}")
            }
        }
        val ordered = buildList {
            nodes.firstOrNull { it.workerIndex == focusWorkerIndex }?.let { add(actionFor(it)) }
            nodes.filter { it.status == WorkerLiveStatus.ALERTING && it.workerIndex != focusWorkerIndex }
                .take(2)
                .forEach { add(actionFor(it)) }
            listOf(1, 2, 4, 6, 11, 14, 20)
                .filter { it != focusWorkerIndex }
                .forEach { idx ->
                    nodes.firstOrNull { it.workerIndex == idx }?.let { add(actionFor(it)) }
                }
        }
        return ordered.distinctBy { it.workerIndex }.take(6)
    }

    private fun buildActiveSystemsList(nodes: List<WorkerNodeState>): List<ActiveEarningSystemState> {
        fun nodeTask(idx: Int, fallback: String): String =
            nodes.firstOrNull { it.workerIndex == idx }?.currentTaskTitle ?: fallback
        return listOf(
            ActiveEarningSystemState("sys_yt", "YouTube Shorts & Auto-Upload", "W1 • YouTubeAI", true, nodeTask(1, "OAuth & SEO Sync")),
            ActiveEarningSystemState("sys_fiverr", "Fiverr & Upwork Freelance", "W2 & W3 • Gig/Bid Ops", true, nodeTask(2, "Gig & Proposal Prep")),
            ActiveEarningSystemState("sys_aff", "Affiliate & E-Com Store", "W4 & W16 • E-Com Ops", true, nodeTask(4, "High-Margin Offers")),
            ActiveEarningSystemState("sys_social", "IG, FB, X & Telegram Bots", "W11 & W12 • Social Graph", true, nodeTask(11, "Reels & Channel Queue")),
            ActiveEarningSystemState("sys_music", "Music, DJ Remix & Video", "W8 & W13 • Studio Engine", true, nodeTask(13, "Audio & MP4 Render")),
            ActiveEarningSystemState("sys_cyber", "Cyber Security & Bug Bounty", "W14 • CyberGuardAI", true, nodeTask(14, "VAPT & LLM Audit Prep")),
            ActiveEarningSystemState("sys_blog", "Blog, AdSense & KDP Merch", "W15 & W17 • Publishing", true, nodeTask(15, "SEO Article & eBook Prep")),
            ActiveEarningSystemState("sys_vision", "Camera Vision & Quant", "W18 & W19 • Vision/Quant", true, nodeTask(18, "Product Scan & Market Radar")),
            ActiveEarningSystemState("sys_qa", "Auto-QA & Play Store Ops", "W7 & W20 • Quality Guard", true, "Pre-Delivery QA Active"),
            ActiveEarningSystemState("sys_payout", "UPI QR, Invoice & Bank Withdraw", "W10 • PayoutAuditAI", true, nodeTask(10, "Verified Ledger Sync"))
        )
    }

    suspend fun runAutoQaPassOnLatestTask(): String = withContext(Dispatchers.IO) {
        val workerEngine = AIWorkerEngine(appContext, workerRepo, aiKeyStore, notifHelper)
        val tasks = workerRepo.getAllTasksOnce()
        val candidate = tasks.firstOrNull { it.status == TaskStatus.ACTIVE && it.generatedOutput.isNotBlank() }
            ?: tasks.firstOrNull { it.status == TaskStatus.ACTIVE }
        if (candidate == null) {
            val msg = "Auto-QA Gate Active: No active task queued yet — ready to audit next deliverable."
            _snapshot.value = _snapshot.value.copy(latestQaSummary = msg)
            return@withContext msg
        }
        val raw = candidate.generatedOutput.ifBlank { workerEngine.executeTask(candidate).generatedOutput }
        val qa = workerEngine.runAiQualityGate(candidate, raw)
        workerRepo.upsertTask(
            candidate.copy(
                generatedOutput = qa.polishedDeliverable,
                lastStatusNote = qa.summary
            )
        )
        _snapshot.value = _snapshot.value.copy(
            latestQaSummary = qa.summary,
            activeNarrationLine = "Auto-QA check finished for ${candidate.taskName}. Score ${qa.score} out of 100.",
            narrationNonce = System.currentTimeMillis()
        )
        qa.summary
    }

    /**
     * Runs one full connected-network watchdog & auto-fix pass:
     * 1. Detects OTP/Login/API key blocks and broadcasts peer handoff alerts.
     * 2. Detects workers idle > 5 minutes (or manual forceAutoFix=true) and auto-assigns new work.
     * 3. Runs autonomous YouTube upload if rendered MP4 + OAuth token exist.
     * 4. Auto-generates client invoice on delivered orders and checks Auto-Withdraw threshold.
     */
    suspend fun runNetworkWatchdogAndAutoFix(forceAutoFix: Boolean = false): WorkerNetworkSnapshot =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val now = System.currentTimeMillis()
                val lastActive = store.getLastActiveMap()
                val completed = store.getCompletedMap()
                val autoFixes = store.getAutoFixMap()
                val alertList = store.getInterWorkerAlerts().toMutableList()
                val workerEngine = AIWorkerEngine(appContext, workerRepo, aiKeyStore, notifHelper)
                val paymentEngine = PaymentReceiverEngine.getInstance(appContext)

                WORKER_SPECS.forEach { spec ->
                    if (!lastActive.containsKey(spec.workerIndex)) {
                        lastActive[spec.workerIndex] = now
                    }
                }

                fun pushInterWorkerAlert(from: String, to: String, reason: String, action: String) {
                    val item = InterWorkerAlert(
                        id = "iw_${UUID.randomUUID().toString().take(8)}",
                        fromWorker = from,
                        toWorker = to,
                        reason = reason,
                        autoFixAction = action,
                        timestampMillis = now
                    )
                    alertList.add(0, item)
                }

                // 1. Check Worker tasks & handle peer handoffs on OTP/Login/API Key blocks
                var tasks = workerRepo.getAllTasksOnce()
                val blockedTasks = tasks.filter {
                    it.status == TaskStatus.PENDING_OTP || it.status == TaskStatus.PENDING_LOGIN
                }
                blockedTasks.take(2).forEach { blocked ->
                    val sourceSpec = specForPlatform(blocked.platform)
                    val alreadyLogged = alertList.any {
                        it.fromWorker == sourceSpec.codename &&
                            it.reason.contains(blocked.taskName.take(20)) &&
                            (now - it.timestampMillis) < 10 * 60_000L
                    }
                    if (!alreadyLogged) {
                        pushInterWorkerAlert(
                            from = sourceSpec.codename,
                            to = sourceSpec.fallbackPeerCodename,
                            reason = "${blocked.status.displayLabel} needed for ${blocked.taskName}",
                            action = "${sourceSpec.fallbackPeerCodename} picked up offline prep while SYNVORIX ALERT awaits user."
                        )
                        autoFixes[sourceSpec.workerIndex] = (autoFixes[sourceSpec.workerIndex] ?: 0) + 1
                    }
                }

                // 2. Auto-Refresh OAuth Token + Auto-Upload rendered Music/Video MP4
                var ytStatus = runCatching { aiKeyStore.youtubeConnectStatusFlow.first() }.getOrNull()
                if (ytStatus?.hasRefreshToken == true && ytStatus.hasOAuthClientConfig &&
                    (!ytStatus.hasOAuthToken || ytStatus.isTokenExpiringSoon)
                ) {
                    runCatching { youTubeClient.ensureFreshOAuthToken(aiKeyStore, forceRefresh = false, context = appContext) }
                    ytStatus = runCatching { aiKeyStore.youtubeConnectStatusFlow.first() }.getOrNull()
                }
                val tracks = runCatching { synvorixRepo.observeMusicTracks().first() }.getOrDefault(emptyList())
                val uploadCandidate = tracks.firstOrNull { t ->
                    (t.remixVideoPath.isNotBlank() && t.remixYoutubeUrl.isBlank() && File(t.remixVideoPath).exists()) ||
                        (t.simpleVideoPath.isNotBlank() && t.simpleYoutubeUrl.isBlank() && File(t.simpleVideoPath).exists())
                }
                var ytWorkerStatus = if (ytStatus?.isUploadReady == true) WorkerLiveStatus.ONLINE else WorkerLiveStatus.ALERTING
                var ytTaskLabel = when {
                    ytStatus?.hasRefreshToken == true && ytStatus.hasOAuthClientConfig ->
                        "YouTube 1h Auto-Refresh Ready"
                    ytStatus?.isUploadReady == true ->
                        "YouTube OAuth Ready"
                    else ->
                        "Waiting for YouTube OAuth / Refresh Token"
                }

                if (uploadCandidate != null) {
                    val useRemix = uploadCandidate.remixVideoPath.isNotBlank() &&
                        uploadCandidate.remixYoutubeUrl.isBlank() &&
                        File(uploadCandidate.remixVideoPath).exists()
                    val mode = if (useRemix) MusicCreationMode.DJ_REMIX else MusicCreationMode.SIMPLE
                    val videoPath = if (useRemix) uploadCandidate.remixVideoPath else uploadCandidate.simpleVideoPath
                    if (ytStatus?.isUploadReady == true) {
                        ytWorkerStatus = WorkerLiveStatus.WORKING
                        ytTaskLabel = "Auto-Uploading: ${uploadCandidate.title}"
                        val thumbFile = uploadCandidate.thumbnailPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                        val uploadRes = runCatching {
                            youTubeClient.uploadVideoWithAutoRefresh(
                                aiKeyStore = aiKeyStore,
                                videoFile = File(videoPath),
                                title = "${uploadCandidate.seoTitle.ifBlank { uploadCandidate.title }} [${mode.label}]",
                                description = uploadCandidate.seoDescription,
                                tags = uploadCandidate.seoTags.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                privacy = ytStatus?.defaultPrivacy ?: com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy.UNLISTED,
                                thumbnailFile = thumbFile,
                                context = appContext
                            )
                        }.getOrNull()
                        if (uploadRes?.isSuccess == true) {
                            val outcome = uploadRes.getOrThrow()
                            val updated = if (useRemix) {
                                uploadCandidate.copy(remixYoutubeUrl = outcome.videoUrl)
                            } else {
                                uploadCandidate.copy(simpleYoutubeUrl = outcome.videoUrl)
                            }
                            synvorixRepo.saveMusicTrack(updated, SynvorixThemeId.JARVIS)
                            SynvorixNotificationHelper.notifyUploadSuccess(appContext, uploadCandidate.title, mode.label, outcome.videoUrl)
                            lastActive[1] = now
                            completed[1] = (completed[1] ?: 0) + 1
                            ytTaskLabel = "Uploaded: ${uploadCandidate.title}"
                        } else {
                            val errDetail = uploadRes?.exceptionOrNull()?.message?.take(90) ?: "Retry needed"
                            pushInterWorkerAlert(
                                from = "YouTubeAI",
                                to = "SeoTrendAI",
                                reason = "YouTube upload retry needed (${uploadCandidate.title}): $errDetail",
                                action = "SeoTrendAI optimizing title & metadata until retry."
                            )
                        }
                    } else {
                        val recentYtAlert = alertList.any {
                            it.fromWorker == "YouTubeAI" && (now - it.timestampMillis) < 15 * 60_000L
                        }
                        if (!recentYtAlert) {
                            Protocol500NotificationHelper.sendApiKeyRequiredAlert(
                                context = appContext,
                                taskId = 407,
                                taskName = "Auto-Upload Video: ${uploadCandidate.title}",
                                apiOptionId = "YOUTUBE_API"
                            )
                            pushInterWorkerAlert(
                                from = "YouTubeAI",
                                to = "SeoTrendAI",
                                reason = "MP4 ready (${uploadCandidate.title}) — YouTube OAuth missing",
                                action = "Sent SYNVORIX ALERT for YouTube key & handed off SEO prep."
                            )
                        }
                    }
                }

                // 3. 5-Minute Idle Watchdog + Auto-Fix Task Assignment
                val staleIndices = WorkerIdleWatchdogMath.findStaleWorkerIndices(lastActive, now)
                val activeTasksCount = tasks.count { it.status == TaskStatus.ACTIVE }
                var autoAssignedNow = 0

                if (staleIndices.isNotEmpty() || forceAutoFix || activeTasksCount < 2) {
                    val targetWorkers = if (staleIndices.isNotEmpty()) {
                        staleIndices.take(3)
                    } else if (forceAutoFix) {
                        listOf(2, 4, 5)
                    } else {
                        listOf(4, 5)
                    }

                    if (activeTasksCount < 6) {
                        targetWorkers.forEachIndexed { idx, workerIdx ->
                            val spec = WORKER_SPECS.firstOrNull { it.workerIndex == workerIdx } ?: return@forEachIndexed
                            val tmpl = AUTO_ASSIGN_TEMPLATES[(workerIdx + idx) % AUTO_ASSIGN_TEMPLATES.size]
                            val newTask = AITask(
                                id = "AF-${UUID.randomUUID().toString().take(6).uppercase()}",
                                taskName = "${spec.codename}: ${tmpl.first} Auto-Task",
                                clientName = "Auto-Fix Pipeline (${tmpl.first})",
                                status = TaskStatus.ACTIVE,
                                clientMessage = tmpl.third,
                                deadline = now + 24L * 60L * 60L * 1000L,
                                paymentAmount = 0.0,
                                platform = tmpl.first,
                                taskType = tmpl.second.name,
                                lastStatusNote = "Assigned by 5-Min Auto-Fix Watchdog."
                            )
                            workerRepo.upsertTask(newTask)
                            runCatching { workerEngine.executeTask(newTask) }
                            lastActive[workerIdx] = now
                            autoFixes[workerIdx] = (autoFixes[workerIdx] ?: 0) + 1
                            autoAssignedNow++

                            pushInterWorkerAlert(
                                from = "AutoFixWatchdog",
                                to = spec.codename,
                                reason = if (workerIdx in staleIndices) {
                                    "${spec.codename} idle > 5 min — reassigned fresh ${tmpl.first} work"
                                } else {
                                    "Pipeline boost for ${spec.codename}"
                                },
                                action = "New task queued & drafted: ${newTask.taskName}"
                            )
                        }
                    } else if (forceAutoFix) {
                        // Refresh worker heartbeats & execute top active task
                        tasks.firstOrNull { it.status == TaskStatus.ACTIVE && it.generatedOutput.isBlank() }
                            ?.let { t ->
                                runCatching { workerEngine.executeTask(t) }
                                val idx = specForPlatform(t.platform).workerIndex
                                lastActive[idx] = now
                                autoFixes[idx] = (autoFixes[idx] ?: 0) + 1
                            }
                    }

                    if (staleIndices.isNotEmpty() && (now - store.getLastIdleNotifAt()) > 10 * 60_000L) {
                        store.setLastIdleNotifAt(now)
                        notifHelper.sendNetworkActivityAlert(
                            tagKey = "watchdog_idle_autofix",
                            title = "SYNVORIX Auto-Fix Watchdog Active",
                            body = "${staleIndices.size} idle AI worker(s) detected (>5m) & reassigned to new earning prep."
                        )
                    }
                }

                // 4. PayoutAuditAI (#10): Sync gateway links, auto-prepare invoices for delivered tasks, & check Auto-Withdraw
                val settledGateway = runCatching { paymentEngine.syncPendingGatewayLinks() }.getOrDefault(0)
                if (settledGateway > 0) {
                    lastActive[10] = now
                    completed[10] = (completed[10] ?: 0) + settledGateway
                }
                val deliveredTasks = tasks.filter { it.status == TaskStatus.DELIVERED }
                val existingInvoices = paymentEngine.invoicesFlow.value
                deliveredTasks.take(2).forEach { del ->
                    if (existingInvoices.none { it.serviceTitle.contains(del.taskName.take(20), ignoreCase = true) }) {
                        runCatching {
                            paymentEngine.generateClientInvoice(
                                clientName = del.clientName,
                                serviceTitle = del.taskName,
                                platform = del.platform,
                                amountInr = del.paymentAmount.takeIf { it > 0.0 }
                            )
                        }
                        lastActive[10] = now
                    }
                }
                val autoWithdrawEnabled = paymentEngine.autoWithdrawSettingsFlow.value.first
                if (autoWithdrawEnabled) {
                    val withdrawCheck = runCatching { paymentEngine.requestWithdrawToBank() }.getOrNull()
                    if (withdrawCheck?.ok == true) {
                        lastActive[10] = now
                        completed[10] = (completed[10] ?: 0) + withdrawCheck.settledCount
                    }
                }

                // Refresh task list after any auto-assignments
                tasks = workerRepo.getAllTasksOnce()
                val workerKeys = runCatching { aiKeyStore.workerPlatformKeysFlow.first() }.getOrNull()
                val extraKeys = runCatching { aiKeyStore.controlCenterExtraKeysFlow.first() }.getOrDefault(emptyMap())

                // Build unified 20-node snapshot
                val nodes = WORKER_SPECS.map { spec ->
                    val matchingTasks = tasks.filter { specForPlatform(it.platform).workerIndex == spec.workerIndex }
                    val activeTask = matchingTasks.firstOrNull { it.status == TaskStatus.ACTIVE }
                    val blockedTask = matchingTasks.firstOrNull {
                        it.status == TaskStatus.PENDING_OTP || it.status == TaskStatus.PENDING_LOGIN
                    }
                    val lastMs = lastActive[spec.workerIndex] ?: now
                    val idleMin = ((now - lastMs).coerceAtLeast(0L) / 60_000L).toInt()
                    val doneCount = maxOf(
                        completed[spec.workerIndex] ?: 0,
                        matchingTasks.count { it.status == TaskStatus.DELIVERED || it.status == TaskStatus.PAID }
                    )

                    val (liveStatus, taskTitle) = when (spec.workerIndex) {
                        1 -> ytWorkerStatus to ytTaskLabel
                        2 -> when {
                            blockedTask != null -> WorkerLiveStatus.ALERTING to "${blockedTask.status.displayLabel}: ${blockedTask.taskName}"
                            activeTask != null -> WorkerLiveStatus.WORKING to activeTask.taskName
                            workerKeys?.hasFiverrKey == true -> WorkerLiveStatus.ONLINE to "Fiverr API Ready"
                            else -> WorkerLiveStatus.ONLINE to "Local Proposal Prep Active"
                        }
                        3 -> when {
                            blockedTask != null -> WorkerLiveStatus.ALERTING to "${blockedTask.status.displayLabel}: ${blockedTask.taskName}"
                            activeTask != null -> WorkerLiveStatus.WORKING to activeTask.taskName
                            workerKeys?.hasUpworkKey == true -> WorkerLiveStatus.ONLINE to "Upwork API Ready"
                            else -> WorkerLiveStatus.ONLINE to "Local Bid Prep Active"
                        }
                        7 -> if (workerKeys?.hasWhatsAppKey == true || extraKeys.containsKey("WHATSAPP_API")) {
                            WorkerLiveStatus.WORKING to "WhatsApp Client Monitor Active"
                        } else {
                            WorkerLiveStatus.ONLINE to "Drafting Client Replies Locally"
                        }
                        8 -> if (workerKeys?.hasVideoEditorKey == true) {
                            WorkerLiveStatus.WORKING to "Cloud Video Editor Connected"
                        } else {
                            WorkerLiveStatus.WORKING to "Local Script & Render Pipeline"
                        }
                        10 -> WorkerLiveStatus.WORKING to "UPI QR, Invoices & Bank Sync ($settledGateway settled)"
                        11 -> if (extraKeys.containsKey("INSTAGRAM_API") || extraKeys.containsKey("FACEBOOK_API") || extraKeys.containsKey("X_TWITTER_API")) {
                            WorkerLiveStatus.WORKING to "Social Auto-Post API Active"
                        } else if (activeTask != null) {
                            WorkerLiveStatus.WORKING to activeTask.taskName
                        } else {
                            WorkerLiveStatus.ONLINE to "Reels, Captions & Social Prep"
                        }
                        12 -> if (extraKeys.containsKey("TELEGRAM_BOT_API")) {
                            WorkerLiveStatus.WORKING to "Telegram Deal Bot Connected"
                        } else {
                            WorkerLiveStatus.ONLINE to "Telegram Broadcast Queue Prep"
                        }
                        13 -> if (tracks.isNotEmpty()) {
                            WorkerLiveStatus.WORKING to "Studio Active (${tracks.size} tracks)"
                        } else {
                            WorkerLiveStatus.ONLINE to "Audio, DJ Remix & Lyrics Ready"
                        }
                        14 -> if (activeTask != null) {
                            WorkerLiveStatus.WORKING to activeTask.taskName
                        } else {
                            WorkerLiveStatus.WORKING to "OWASP, LLM & Bounty Audit Ready"
                        }
                        15 -> if (extraKeys.containsKey("WORDPRESS_API") || extraKeys.containsKey("ADSENSE_API")) {
                            WorkerLiveStatus.WORKING to "WordPress & AdSense Connected"
                        } else {
                            WorkerLiveStatus.ONLINE to "SEO Blog & AdSense Draft Prep"
                        }
                        16 -> if (extraKeys.containsKey("SHOPIFY_API") || extraKeys.containsKey("AMAZON_API") || extraKeys.containsKey("FLIPKART_API")) {
                            WorkerLiveStatus.WORKING to "E-Commerce Store API Synced"
                        } else {
                            WorkerLiveStatus.ONLINE to "Product Listing & Price Prep"
                        }
                        17 -> WorkerLiveStatus.ONLINE to "POD Merch, KDP & Template Prep"
                        18 -> WorkerLiveStatus.ONLINE to "Camera Vision & Product Scan Ready"
                        19 -> if (extraKeys.containsKey("BINANCE_API") || extraKeys.containsKey("BROKER_STOCK_API")) {
                            WorkerLiveStatus.WORKING to "Quant Market Feed Connected"
                        } else {
                            WorkerLiveStatus.ONLINE to "Local Risk & Strategy Watch"
                        }
                        20 -> if (extraKeys.containsKey("PLAY_STORE_API")) {
                            WorkerLiveStatus.WORKING to "Auto-QA & Play Store Synced"
                        } else {
                            WorkerLiveStatus.WORKING to "Auto-QA Deliverable Gate Active"
                        }
                        else -> when {
                            activeTask != null -> WorkerLiveStatus.WORKING to activeTask.taskName
                            else -> WorkerLiveStatus.ONLINE to "Autonomous Prep & Trend Scan"
                        }
                    }

                    if (liveStatus == WorkerLiveStatus.WORKING) {
                        lastActive[spec.workerIndex] = now
                    }

                    val latestPeerNote = alertList.firstOrNull {
                        it.toWorker == spec.codename || it.fromWorker == spec.codename
                    }?.autoFixAction.orEmpty()

                    WorkerNodeState(
                        workerIndex = spec.workerIndex,
                        codename = spec.codename,
                        platformFocus = spec.platformFocus,
                        specialty = spec.specialty,
                        status = if (idleMin >= 15 && liveStatus == WorkerLiveStatus.ONLINE) {
                            WorkerLiveStatus.OFFLINE
                        } else {
                            liveStatus
                        },
                        currentTaskTitle = taskTitle,
                        lastActiveMillis = lastActive[spec.workerIndex] ?: lastMs,
                        idleMinutes = ((now - (lastActive[spec.workerIndex] ?: lastMs)).coerceAtLeast(0L) / 60_000L).toInt(),
                        tasksCompleted = doneCount,
                        autoFixCount = autoFixes[spec.workerIndex] ?: 0,
                        peerAlertNote = latestPeerNote,
                        pipelineStage = spec.pipelineStage
                    )
                }

                store.saveLastActiveMap(lastActive)
                store.saveCompletedMap(completed)
                store.saveAutoFixMap(autoFixes)
                val trimmedAlerts = alertList.take(30)
                store.saveInterWorkerAlerts(trimmedAlerts)
                val totalAutoRuns = if (autoAssignedNow > 0 || forceAutoFix) {
                    store.incrementAutoFixRuns()
                } else {
                    store.getAutoFixRuns()
                }

                val workingCount = nodes.count { it.status == WorkerLiveStatus.WORKING }
                val alertingCount = nodes.count { it.status == WorkerLiveStatus.ALERTING }

                // Non-stop Auto-QA check on top active deliverable not yet stamped
                var latestQaMsg = _snapshot.value.latestQaSummary
                val qaCandidate = tasks.firstOrNull {
                    it.status == TaskStatus.ACTIVE &&
                        it.generatedOutput.isNotBlank() &&
                        !it.lastStatusNote.contains("AI QA", ignoreCase = true)
                }
                if (qaCandidate != null) {
                    val qaRes = runCatching {
                        workerEngine.runAiQualityGate(qaCandidate, qaCandidate.generatedOutput)
                    }.getOrNull()
                    if (qaRes != null) {
                        latestQaMsg = qaRes.summary
                        workerRepo.upsertTask(
                            qaCandidate.copy(
                                generatedOutput = qaRes.polishedDeliverable,
                                lastStatusNote = qaRes.summary
                            )
                        )
                    }
                }

                // Non-stop worker focus rotation + live ARIA narration line
                val cycleNum = store.nextCycleCounter()
                val focusIdx = ((cycleNum - 1) % nodes.size).coerceIn(0, nodes.lastIndex)
                val nextIdx = (focusIdx + 1) % nodes.size
                val focusNode = nodes[focusIdx]
                val nextNode = nodes[nextIdx]
                val alertingNode = nodes.firstOrNull { it.status == WorkerLiveStatus.ALERTING }
                val narrationLine = AiWorkerNarrationBuilder.buildNarrationLine(
                    cycleCount = cycleNum,
                    focusWorker = focusNode,
                    nextWorker = nextNode,
                    settledPaymentCount = settledGateway,
                    alertingWorker = alertingNode
                )

                val failedTasksCount = tasks.count { it.status == TaskStatus.FAILED }
                val autoRetriedCount = tasks.count {
                    it.status == TaskStatus.ACTIVE && it.lastStatusNote.contains("ऑटो-रीट्राई", ignoreCase = true)
                }

                val snap = WorkerNetworkSnapshot(
                    nodes = nodes,
                    interWorkerAlerts = trimmedAlerts,
                    autoFixRuns = totalAutoRuns,
                    lastWatchdogMillis = now,
                    lastSummary = "Mesh Active: $workingCount Working, $alertingCount Alerting, $failedTasksCount Failed | Auto-Fix assigned: $autoAssignedNow",
                    activeNarrationLine = narrationLine,
                    narrationNonce = now,
                    activeFocusWorkerIndex = focusNode.workerIndex,
                    activeEarningSystems = buildActiveSystemsList(nodes),
                    liveBrowserActions = buildLiveBrowserActions(nodes, focusNode.workerIndex),
                    latestQaSummary = latestQaMsg,
                    pipelineStages = buildPipelineStageSummaries(nodes, tasks),
                    failedTasksCount = failedTasksCount,
                    autoRetriedCount = autoRetriedCount
                )
                _snapshot.value = snap
                snap
            }
        }

    /**
     * Triggers full autonomous 20-worker execution across all 5 stages:
     * retries failed tasks, refreshes YouTube OAuth if configured, triggers Fiverr lead search/prep,
     * and forces a 20-worker Auto-Fix watchdog cycle.
     */
    suspend fun triggerAutoRunAll(context: Context): WorkerNetworkSnapshot = withContext(Dispatchers.IO) {
        runCatching { AIWorkerEngine.retryFailedTasksNow(appContext) }
        runCatching { AIWorkerEngine.runSingleAutonomousCycle(appContext) }
        runCatching { youTubeClient.ensureFreshOAuthToken(aiKeyStore, forceRefresh = false, context = appContext) }
        runCatching {
            com.aistudio.synvorix.kxmpzq.fiverr.FiverrAutoAgentEngine.getInstance(appContext)
                .runFullAutoRunPipeline("YouTube Video Editing, Shorts Scripts & AI Automation")
        }
        runNetworkWatchdogAndAutoFix(forceAutoFix = true)
    }

    private fun specForPlatform(platform: String): WorkerNodeSpec {
        return when {
            platform.contains("YouTube", ignoreCase = true) -> WORKER_SPECS[0]
            platform.contains("Fiverr", ignoreCase = true) -> WORKER_SPECS[1]
            platform.contains("Upwork", ignoreCase = true) -> WORKER_SPECS[2]
            platform.contains("Affiliate", ignoreCase = true) || platform.contains("ClickBank", ignoreCase = true) -> WORKER_SPECS[3]
            platform.contains("Thumbnail", ignoreCase = true) -> WORKER_SPECS[5]
            platform.contains("WhatsApp", ignoreCase = true) -> WORKER_SPECS[6]
            platform.contains("Video", ignoreCase = true) -> WORKER_SPECS[7]
            platform.contains("SEO", ignoreCase = true) || platform.contains("Trend", ignoreCase = true) -> WORKER_SPECS[8]
            platform.contains("Payout", ignoreCase = true) || platform.contains("UPI", ignoreCase = true) || platform.contains("Razorpay", ignoreCase = true) -> WORKER_SPECS[9]
            platform.contains("Social", ignoreCase = true) || platform.contains("Instagram", ignoreCase = true) || platform.contains("Facebook", ignoreCase = true) || platform.contains("Twitter", ignoreCase = true) -> WORKER_SPECS[10]
            platform.contains("Telegram", ignoreCase = true) -> WORKER_SPECS[11]
            platform.contains("Music", ignoreCase = true) || platform.contains("DJ", ignoreCase = true) -> WORKER_SPECS[12]
            platform.contains("Cyber", ignoreCase = true) || platform.contains("Bounty", ignoreCase = true) || platform.contains("Security", ignoreCase = true) -> WORKER_SPECS[13]
            platform.contains("Blog", ignoreCase = true) || platform.contains("WordPress", ignoreCase = true) || platform.contains("AdSense", ignoreCase = true) -> WORKER_SPECS[14]
            platform.contains("E-Commerce", ignoreCase = true) || platform.contains("Shopify", ignoreCase = true) || platform.contains("Amazon", ignoreCase = true) || platform.contains("Flipkart", ignoreCase = true) -> WORKER_SPECS[15]
            platform.contains("Merch", ignoreCase = true) || platform.contains("KDP", ignoreCase = true) || platform.contains("POD", ignoreCase = true) -> WORKER_SPECS[16]
            platform.contains("Vision", ignoreCase = true) || platform.contains("Camera", ignoreCase = true) -> WORKER_SPECS[17]
            platform.contains("Crypto", ignoreCase = true) || platform.contains("Stock", ignoreCase = true) || platform.contains("Quant", ignoreCase = true) -> WORKER_SPECS[18]
            platform.contains("QA", ignoreCase = true) || platform.contains("Play Store", ignoreCase = true) || platform.contains("App", ignoreCase = true) -> WORKER_SPECS[19]
            else -> WORKER_SPECS[4]
        }
    }
}
