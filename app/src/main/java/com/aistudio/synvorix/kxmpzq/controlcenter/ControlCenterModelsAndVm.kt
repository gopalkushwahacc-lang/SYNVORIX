package com.aistudio.synvorix.kxmpzq.controlcenter

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.synvorix.kxmpzq.aiworker.AITask
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerDatabase
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerRepository
import com.aistudio.synvorix.kxmpzq.aiworker.PaymentEntity
import com.aistudio.synvorix.kxmpzq.aiworker.TaskStatus
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerNetworkSnapshot
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerTaskType
import com.aistudio.synvorix.kxmpzq.health.AppStartupSelfTest
import com.aistudio.synvorix.kxmpzq.health.SystemHealthReport
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.data.WorkerPlatformKeysStatus
import com.aistudio.synvorix.kxmpzq.data.local.PayoutRecordEntity
import com.aistudio.synvorix.kxmpzq.data.local.SynvorixDatabase
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.model.VoiceKeyStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import com.aistudio.synvorix.kxmpzq.protocol500.DailyVerifiedReport
import com.aistudio.synvorix.kxmpzq.protocol500.LiveTaskStatus
import com.aistudio.synvorix.kxmpzq.protocol500.Protocol500SwarmEngine
import com.aistudio.synvorix.kxmpzq.protocol500.SwarmSubAgentState
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ControlCenterTab(val index: Int, val label: String) {
    EARNINGS(0, "📊 Earnings"),
    API_KEYS(1, "🔑 API Key Manager"),
    SYSTEM_HEALTH(2, "⚙️ System Health"),
    DAILY_REPORT(3, "📅 Daily Report"),
    NOTIFICATIONS(4, "🔔 Notification History"),
    GROWTH_CHART(5, "📈 Growth Chart"),
    PAYOUT_TRACKER(6, "💰 Payout & QR"),
    HIGH_PROFIT(7, "🎯 High-Profit Tasks"),
    EXPENSE_TRACKER(8, "📉 Expense Tracker"),
    TRENDING(9, "🔥 Trending Opportunities")
}

enum class KeyStorageTarget {
    GEMINI_STUDIO,
    YOUTUBE_API,
    ELEVENLABS,
    GOOGLE_TTS,
    WORKER_FIVERR,
    WORKER_UPWORK,
    WORKER_WHATSAPP,
    WORKER_VIDEO_EDITOR,
    EXTRA_SLOT
}

data class PlatformApiOption(
    val id: String,
    val displayName: String,
    val protocolSlotKey: String?,
    val storageTarget: KeyStorageTarget,
    val hint: String
)

data class PlatformEarningRow(
    val platform: String,
    val isConnected: Boolean,
    val maskedKey: String,
    val verifiedInr: Double
)

data class PayoutTrackerRow(
    val platform: String,
    val pendingInr: Double,
    val withdrawableInr: Double,
    val paidInr: Double
)

data class DayBarPoint(
    val dayLabel: String,
    val dateKey: String,
    val amountInr: Double
)

data class ExpenseEntry(
    val id: String,
    val serviceName: String,
    val amountInr: Double,
    val note: String,
    val timestampMillis: Long
)

data class NotificationHistoryEntry(
    val id: String,
    val title: String,
    val message: String,
    val platformHint: String,
    val timestampMillis: Long,
    val resolved: Boolean,
    val swarmTaskId: Int? = null,
    val apiOptionId: String? = null
)

data class AiOpportunitySuggestion(
    val id: String,
    val title: String,
    val platform: String,
    val taskType: WorkerTaskType,
    val potentialNote: String,
    val actionPlan: String,
    val createdAtMillis: Long
)

data class ControlCenterUiState(
    val totalVerifiedEarningsInr: Double = 0.0,
    val totalPendingInr: Double = 0.0,
    val totalWithdrawableInr: Double = 0.0,
    val totalPaidInr: Double = 0.0,
    val totalExpensesInr: Double = 0.0,
    val netProfitInr: Double = 0.0,
    val platformEarnings: List<PlatformEarningRow> = emptyList(),
    val payoutRows: List<PayoutTrackerRow> = emptyList(),
    val swarmAgents: List<SwarmSubAgentState> = emptyList(),
    val swarmActiveTotal: Int = 0,
    val swarmPendingTotal: Int = 0,
    val swarmFailoverTotal: Int = 0,
    val workerNetwork: WorkerNetworkSnapshot = WorkerNetworkSnapshot(),
    val recentTaskLogs: List<ActivityLog> = emptyList(),
    val workerTasks: List<AITask> = emptyList(),
    val dailyReports: List<DailyVerifiedReport> = emptyList(),
    val tomorrowPlan: String = "",
    val notifications: List<NotificationHistoryEntry> = emptyList(),
    val growthLast7Days: List<DayBarPoint> = emptyList(),
    val growthLast30Days: List<DayBarPoint> = emptyList(),
    val expenses: List<ExpenseEntry> = emptyList(),
    val highProfitSuggestions: List<AiOpportunitySuggestion> = emptyList(),
    val trendingOpportunities: List<AiOpportunitySuggestion> = emptyList(),
    val isAiBusy: Boolean = false,
    val bannerMessage: String? = null,
    val startupHealth: SystemHealthReport? = null,
    val failedTasksCount: Int = 0
)

object ControlCenterCatalog {
    val apiOptions: List<PlatformApiOption> = listOf(
        PlatformApiOption("GEMINI_STUDIO", "Gemini AI Studio", null, KeyStorageTarget.GEMINI_STUDIO, "AIza..."),
        PlatformApiOption("YOUTUBE_API", "YouTube Data API", "YOUTUBE_API", KeyStorageTarget.YOUTUBE_API, "AIza..."),
        PlatformApiOption("ELEVENLABS_API", "ElevenLabs Voice API", "ELEVENLABS_API", KeyStorageTarget.ELEVENLABS, "sk_..."),
        PlatformApiOption("GOOGLE_TTS", "Google Cloud TTS", null, KeyStorageTarget.GOOGLE_TTS, "AIza..."),
        PlatformApiOption("FIVERR", "Fiverr Seller API", null, KeyStorageTarget.WORKER_FIVERR, "fvr_..."),
        PlatformApiOption("UPWORK", "Upwork Freelance API", null, KeyStorageTarget.WORKER_UPWORK, "upw_..."),
        PlatformApiOption("WHATSAPP_API", "WhatsApp Business Cloud API", "WHATSAPP_API", KeyStorageTarget.WORKER_WHATSAPP, "EAAG..."),
        PlatformApiOption("VIDEO_EDITOR", "Video Render API", null, KeyStorageTarget.WORKER_VIDEO_EDITOR, "vid_..."),
        PlatformApiOption("AMAZON_API", "Amazon Affiliate / PA-API", "AMAZON_API", KeyStorageTarget.EXTRA_SLOT, "AMZN..."),
        PlatformApiOption("FLIPKART_API", "Flipkart Affiliate API", "FLIPKART_API", KeyStorageTarget.EXTRA_SLOT, "FKRT..."),
        PlatformApiOption("CLICKBANK_API", "ClickBank API", "CLICKBANK_API", KeyStorageTarget.EXTRA_SLOT, "CB-..."),
        PlatformApiOption("INSTAGRAM_API", "Instagram Graph API", "INSTAGRAM_API", KeyStorageTarget.EXTRA_SLOT, "IGQV..."),
        PlatformApiOption("FACEBOOK_API", "Facebook Page / Graph API", "FACEBOOK_API", KeyStorageTarget.EXTRA_SLOT, "EAA..."),
        PlatformApiOption("X_TWITTER_API", "X (Twitter) Bearer API", "X_TWITTER_API", KeyStorageTarget.EXTRA_SLOT, "AAAA..."),
        PlatformApiOption("TELEGRAM_BOT_API", "Telegram Bot Token", "TELEGRAM_BOT_API", KeyStorageTarget.EXTRA_SLOT, "123456:ABC..."),
        PlatformApiOption("BINANCE_API", "Binance Exchange API", "BINANCE_API", KeyStorageTarget.EXTRA_SLOT, "bnb_..."),
        PlatformApiOption("BROKER_STOCK_API", "Stock Broker Trading API", "BROKER_STOCK_API", KeyStorageTarget.EXTRA_SLOT, "brk_..."),
        PlatformApiOption("ADSENSE_API", "Google AdSense API", "ADSENSE_API", KeyStorageTarget.EXTRA_SLOT, "pub-..."),
        PlatformApiOption("RAZORPAY_API", "Razorpay Payment Links API", "RAZORPAY_API", KeyStorageTarget.EXTRA_SLOT, "rzp_live_id:key_secret"),
        PlatformApiOption("STRIPE_API", "Stripe Secret API", "STRIPE_API", KeyStorageTarget.EXTRA_SLOT, "sk_live_..."),
        PlatformApiOption("PAYPAL_API", "PayPal Payouts API", "PAYPAL_API", KeyStorageTarget.EXTRA_SLOT, "A21AA..."),
        PlatformApiOption("WORDPRESS_API", "WordPress / WooCommerce API", "WORDPRESS_API", KeyStorageTarget.EXTRA_SLOT, "wp_..."),
        PlatformApiOption("SHOPIFY_API", "Shopify Admin API", "SHOPIFY_API", KeyStorageTarget.EXTRA_SLOT, "shpat_...")
    )
}

internal class ControlCenterLocalStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "alex_control_center_store",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_EXPENSES = "cc_expenses_json"
        private const val KEY_TOMORROW_PLAN = "cc_tomorrow_plan"
        private const val KEY_HIGH_PROFIT = "cc_high_profit_json"
        private const val KEY_TRENDING = "cc_trending_json"
        private const val KEY_NOTIF_LOG = "cc_notif_history_json"
    }

    fun getExpenses(): List<ExpenseEntry> {
        val raw = prefs.getString(KEY_EXPENSES, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ExpenseEntry(
                    id = o.optString("id"),
                    serviceName = o.optString("serviceName"),
                    amountInr = o.optDouble("amountInr", 0.0),
                    note = o.optString("note"),
                    timestampMillis = o.optLong("timestampMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveExpenses(list: List<ExpenseEntry>) {
        val arr = JSONArray()
        list.take(100).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("serviceName", e.serviceName)
                put("amountInr", e.amountInr)
                put("note", e.note)
                put("timestampMillis", e.timestampMillis)
            })
        }
        prefs.edit().putString(KEY_EXPENSES, arr.toString()).apply()
    }

    fun getTomorrowPlan(): String = prefs.getString(
        KEY_TOMORROW_PLAN,
        "1. Connect pending platform API keys in Tab 2.\n2. Run AI Worker content & client proposal tasks.\n3. Verify all deliveries before payout cutoff."
    ) ?: ""

    fun saveTomorrowPlan(plan: String) {
        prefs.edit().putString(KEY_TOMORROW_PLAN, plan).apply()
    }

    fun getSuggestions(isTrending: Boolean): List<AiOpportunitySuggestion> {
        val key = if (isTrending) KEY_TRENDING else KEY_HIGH_PROFIT
        val raw = prefs.getString(key, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                AiOpportunitySuggestion(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    platform = o.optString("platform", "Fiverr"),
                    taskType = runCatching { WorkerTaskType.valueOf(o.optString("taskType")) }
                        .getOrDefault(WorkerTaskType.CONTENT),
                    potentialNote = o.optString("potentialNote"),
                    actionPlan = o.optString("actionPlan"),
                    createdAtMillis = o.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveSuggestions(isTrending: Boolean, list: List<AiOpportunitySuggestion>) {
        val key = if (isTrending) KEY_TRENDING else KEY_HIGH_PROFIT
        val arr = JSONArray()
        list.take(20).forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("platform", s.platform)
                put("taskType", s.taskType.name)
                put("potentialNote", s.potentialNote)
                put("actionPlan", s.actionPlan)
                put("createdAtMillis", s.createdAtMillis)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    fun getNotificationLog(): List<NotificationHistoryEntry> {
        val raw = prefs.getString(KEY_NOTIF_LOG, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                NotificationHistoryEntry(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    message = o.optString("message"),
                    platformHint = o.optString("platformHint"),
                    timestampMillis = o.optLong("timestampMillis"),
                    resolved = o.optBoolean("resolved", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveNotificationLog(list: List<NotificationHistoryEntry>) {
        val arr = JSONArray()
        list.take(100).forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("message", n.message)
                put("platformHint", n.platformHint)
                put("timestampMillis", n.timestampMillis)
                put("resolved", n.resolved)
            })
        }
        prefs.edit().putString(KEY_NOTIF_LOG, arr.toString()).apply()
    }
}

class ControlCenterViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val aiKeyStore = AiKeyStore(appContext)
    private val workerDb = AIWorkerDatabase.getInstance(appContext)
    private val workerRepo = AIWorkerRepository(workerDb)
    private val synvorixDb = SynvorixDatabase.getInstance(appContext)
    private val synvorixDao = synvorixDb.synvorixDao()
    private val swarmEngine = Protocol500SwarmEngine.getInstance(appContext)
    private val workerNetworkEngine = AIWorkerNetworkEngine.getInstance(appContext)
    private val localStore = ControlCenterLocalStore(appContext)

    private val _expenses = MutableStateFlow(localStore.getExpenses())
    private val _tomorrowPlan = MutableStateFlow(localStore.getTomorrowPlan())
    private val _highProfitList = MutableStateFlow(localStore.getSuggestions(isTrending = false))
    private val _trendingList = MutableStateFlow(localStore.getSuggestions(isTrending = true))
    private val _customNotifications = MutableStateFlow(localStore.getNotificationLog())
    private val _isAiBusy = MutableStateFlow(false)
    private val _bannerMessage = MutableStateFlow<String?>(null)

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val searchTrendingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            tools = listOf(Tool.googleSearch())
        )
    }

    private data class KeyBundle(
        val aiKey: AiKeyStatus,
        val voiceKey: VoiceKeyStatus,
        val ytKey: YouTubeConnectStatus,
        val workerKeys: WorkerPlatformKeysStatus,
        val extraKeys: Map<String, String>
    )

    private val keysBundleFlow = combine(
        aiKeyStore.keyStatusFlow,
        aiKeyStore.voiceKeyStatusFlow,
        aiKeyStore.youtubeConnectStatusFlow,
        aiKeyStore.workerPlatformKeysFlow,
        aiKeyStore.controlCenterExtraKeysFlow
    ) { aiKey, voiceKey, ytKey, workerKeys, extraKeys ->
        KeyBundle(aiKey, voiceKey, ytKey, workerKeys, extraKeys)
    }

    private data class DbBundle(
        val workerTasks: List<AITask>,
        val workerPayments: List<PaymentEntity>,
        val synvorixPayouts: List<PayoutRecordEntity>,
        val synvorixLogs: List<ActivityLog>,
        val synvorixApiCostInr: Double
    )

    private val dbBundleFlow = combine(
        workerRepo.tasksFlow,
        workerDb.paymentDao().observeAllPayments(),
        synvorixDao.observePayouts(SynvorixRepository.LOCAL_COMMANDER_ID),
        synvorixDao.observeLogs(SynvorixRepository.LOCAL_COMMANDER_ID),
        synvorixDao.observeProfile(SynvorixRepository.LOCAL_COMMANDER_ID)
    ) { tasks, payments, payouts, logs, profile ->
        DbBundle(
            workerTasks = tasks,
            workerPayments = payments,
            synvorixPayouts = payouts,
            synvorixLogs = logs.map { it.toDomain() },
            synvorixApiCostInr = profile?.totalApiCostInr ?: 0.0
        )
    }

    private data class LocalBundle(
        val expenses: List<ExpenseEntry>,
        val tomorrowPlan: String,
        val highProfit: List<AiOpportunitySuggestion>,
        val trending: List<AiOpportunitySuggestion>,
        val customNotifs: List<NotificationHistoryEntry>,
        val isAiBusy: Boolean,
        val banner: String?
    )

    private val localBundleFlow = combine(
        _expenses,
        _tomorrowPlan,
        _highProfitList,
        _trendingList,
        combine(_customNotifications, _isAiBusy, _bannerMessage) { notifs, busy, banner ->
            Triple(notifs, busy, banner)
        }
    ) { expenses, plan, highProfit, trending, triple ->
        LocalBundle(
            expenses = expenses,
            tomorrowPlan = plan,
            highProfit = highProfit,
            trending = trending,
            customNotifs = triple.first,
            isAiBusy = triple.second,
            banner = triple.third
        )
    }

    private val istDayFlow = flow {
        while (true) {
            emit(ApexDateTimeUtils.currentIstDateKey())
            val waitMs = ApexDateTimeUtils.millisUntilNextMidnight(System.currentTimeMillis())
                .coerceIn(1_000L, 60_000L)
            delay(waitMs)
        }
    }

    val uiState: StateFlow<ControlCenterUiState> = combine(
        keysBundleFlow,
        dbBundleFlow,
        swarmEngine.uiState,
        localBundleFlow,
        combine(istDayFlow, workerNetworkEngine.snapshot, AppStartupSelfTest.latestReport) { dayKey, netSnap, healthReport ->
            Triple(dayKey, netSnap, healthReport)
        }
    ) { keys, db, swarm, local, dayNetHealth ->
        val networkSnap = dayNetHealth.second
        val startupHealth = dayNetHealth.third
        val taskMap = db.workerTasks.associateBy { it.id }

        // Verified earnings grouped by platform (strictly 0.0 if none)
        val paidByPlatform = mutableMapOf<String, Double>()
        val pendingByPlatform = mutableMapOf<String, Double>()
        val withdrawableByPlatform = mutableMapOf<String, Double>()

        db.workerPayments.forEach { pay ->
            val plat = taskMap[pay.taskId]?.platform?.ifBlank { "Fiverr" } ?: "Fiverr"
            when (pay.status.uppercase(Locale.US)) {
                "VERIFIED_PAID" -> paidByPlatform[plat] = (paidByPlatform[plat] ?: 0.0) + pay.amount
                "WITHDRAWABLE" -> withdrawableByPlatform[plat] = (withdrawableByPlatform[plat] ?: 0.0) + pay.amount
                else -> pendingByPlatform[plat] = (pendingByPlatform[plat] ?: 0.0) + pay.amount
            }
        }

        db.workerTasks.filter { it.status == TaskStatus.DELIVERED }.forEach { t ->
            if (db.workerPayments.none { it.taskId == t.id }) {
                pendingByPlatform[t.platform] = (pendingByPlatform[t.platform] ?: 0.0) + t.paymentAmount
            }
        }

        db.synvorixPayouts.forEach { p ->
            when (p.status.uppercase(Locale.US)) {
                "SETTLED" -> paidByPlatform[p.platform] = (paidByPlatform[p.platform] ?: 0.0) + p.amountInr
                "WITHDRAWABLE", "READY" -> withdrawableByPlatform[p.platform] = (withdrawableByPlatform[p.platform] ?: 0.0) + p.amountInr
                else -> pendingByPlatform[p.platform] = (pendingByPlatform[p.platform] ?: 0.0) + p.amountInr
            }
        }

        // Map Swarm verified platform earnings if any exist
        swarm.features.filter { it.verifiedEarningsInr > 0.0 }.forEach { f ->
            val plat = f.spec.credentialLabel.substringBefore(" ").ifBlank { f.spec.section.titleEn }
            withdrawableByPlatform[plat] = (withdrawableByPlatform[plat] ?: 0.0) + f.verifiedEarningsInr
        }

        val platformRows = ControlCenterCatalog.apiOptions
            .filter { it.id != "GEMINI_STUDIO" && it.id != "GOOGLE_TTS" && it.id != "VIDEO_EDITOR" }
            .map { opt ->
                val (connected, masked) = resolveConnectionStatus(opt, keys, swarm.credentialSlots)
                val shortName = opt.displayName
                    .replace(" Data API", "")
                    .replace(" Voice API", "")
                    .replace(" Seller API", "")
                    .replace(" Freelance API", "")
                    .replace(" Business Cloud API", "")
                    .replace(" Affiliate / PA-API", "")
                    .replace(" Affiliate API", "")
                    .replace(" Exchange API", "")
                    .replace(" Graph API", "")
                    .replace(" Page / Graph API", "")
                    .replace(" Bearer API", "")
                    .replace(" Bot Token", "")
                    .replace(" Secret API", "")
                    .replace(" Payouts API", "")
                    .replace(" Admin API", "")
                    .replace(" / WooCommerce API", "")
                    .replace(" X / UPI API", "")
                    .replace(" Trading API", "")
                    .replace(" API", "")
                    .trim()
                val verified = (paidByPlatform[shortName] ?: 0.0) + (withdrawableByPlatform[shortName] ?: 0.0)
                PlatformEarningRow(
                    platform = shortName,
                    isConnected = connected,
                    maskedKey = masked,
                    verifiedInr = verified
                )
            }

        val allPayoutPlatforms = (platformRows.map { it.platform } +
            paidByPlatform.keys + pendingByPlatform.keys + withdrawableByPlatform.keys).distinct()
        val payoutRows = allPayoutPlatforms.map { plat ->
            PayoutTrackerRow(
                platform = plat,
                pendingInr = pendingByPlatform[plat] ?: 0.0,
                withdrawableInr = withdrawableByPlatform[plat] ?: 0.0,
                paidInr = paidByPlatform[plat] ?: 0.0
            )
        }

        val totalPaid = paidByPlatform.values.sum()
        val totalWithdrawable = withdrawableByPlatform.values.sum()
        val totalPending = pendingByPlatform.values.sum()
        val totalVerified = totalPaid + totalWithdrawable

        val loggedExpensesSum = local.expenses.sumOf { it.amountInr }
        val logsApiCost = db.synvorixLogs.sumOf { it.apiCostInr }
        val totalExpenses = loggedExpensesSum + maxOf(db.synvorixApiCostInr, logsApiCost)
        val netProfit = totalVerified - totalExpenses

        val growthBars7 = ControlCenterChartBuilder.buildDaysBars(7, db.workerPayments, db.synvorixPayouts)
        val growthBars30 = ControlCenterChartBuilder.buildDaysBars(30, db.workerPayments, db.synvorixPayouts)

        val workerAlertEntries = db.workerTasks
            .filter { it.status == TaskStatus.PENDING_OTP || it.status == TaskStatus.PENDING_LOGIN }
            .map { t ->
                NotificationHistoryEntry(
                    id = "worker_${t.id}",
                    title = "SYNVORIX ALERT: ${t.status.displayLabel}",
                    message = "${t.taskName} (${t.platform}) needs human OTP / Login.",
                    platformHint = t.platform,
                    timestampMillis = System.currentTimeMillis(),
                    resolved = false
                )
            }

        val swarmAlertEntries = swarm.alerts.take(25).map { a ->
            NotificationHistoryEntry(
                id = a.id,
                title = "SYNVORIX ALERT #${a.taskId}",
                message = a.alertText,
                platformHint = a.credentialLabel,
                timestampMillis = a.timestampMillis,
                resolved = a.isResolved,
                swarmTaskId = a.taskId,
                apiOptionId = if (a.requirementType == com.aistudio.synvorix.kxmpzq.protocol500.TaskRequirementType.API_KEY_REQUIRED) {
                    a.credentialKey
                } else {
                    null
                }
            )
        }

        val combinedNotifs = (local.customNotifs + workerAlertEntries + swarmAlertEntries)
            .distinctBy { it.id }
            .sortedByDescending { it.timestampMillis }

        ControlCenterUiState(
            totalVerifiedEarningsInr = totalVerified,
            totalPendingInr = totalPending,
            totalWithdrawableInr = totalWithdrawable,
            totalPaidInr = totalPaid,
            totalExpensesInr = totalExpenses,
            netProfitInr = netProfit,
            platformEarnings = platformRows,
            payoutRows = payoutRows,
            swarmAgents = swarm.agents,
            swarmActiveTotal = swarm.agents.sumOf { it.activeTaskCount },
            swarmPendingTotal = swarm.agents.sumOf { it.pendingTaskCount },
            swarmFailoverTotal = swarm.agents.sumOf { it.failoverSpawnCount },
            workerNetwork = networkSnap,
            recentTaskLogs = db.synvorixLogs.take(25),
            workerTasks = db.workerTasks,
            dailyReports = swarm.dailyReports,
            tomorrowPlan = local.tomorrowPlan,
            notifications = combinedNotifs,
            growthLast7Days = growthBars7,
            growthLast30Days = growthBars30,
            expenses = local.expenses,
            highProfitSuggestions = local.highProfit,
            trendingOpportunities = local.trending,
            isAiBusy = local.isAiBusy,
            bannerMessage = local.banner,
            startupHealth = startupHealth,
            failedTasksCount = db.workerTasks.count { it.status == TaskStatus.FAILED }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ControlCenterUiState()
    )

    init {
        swarmEngine.ensureStarted()
        viewModelScope.launch {
            AppStartupSelfTest.runFullSelfTest(appContext)
        }
    }

    private fun resolveConnectionStatus(
        opt: PlatformApiOption,
        keys: KeyBundle,
        swarmSlots: List<com.aistudio.synvorix.kxmpzq.protocol500.ApiCredentialSlot>
    ): Pair<Boolean, String> {
        return when (opt.storageTarget) {
            KeyStorageTarget.GEMINI_STUDIO -> keys.aiKey.hasKey to keys.aiKey.maskedKey
            KeyStorageTarget.YOUTUBE_API -> (keys.ytKey.hasApiKey || keys.ytKey.hasOAuthToken) to
                keys.ytKey.maskedApiKey.ifBlank { keys.ytKey.maskedOAuthToken }
            KeyStorageTarget.ELEVENLABS -> keys.voiceKey.hasElevenLabsKey to keys.voiceKey.maskedElevenLabsKey
            KeyStorageTarget.GOOGLE_TTS -> keys.voiceKey.hasGoogleTtsKey to keys.voiceKey.maskedGoogleTtsKey
            KeyStorageTarget.WORKER_FIVERR -> keys.workerKeys.hasFiverrKey to keys.workerKeys.maskedFiverrKey
            KeyStorageTarget.WORKER_UPWORK -> keys.workerKeys.hasUpworkKey to keys.workerKeys.maskedUpworkKey
            KeyStorageTarget.WORKER_WHATSAPP -> keys.workerKeys.hasWhatsAppKey to keys.workerKeys.maskedWhatsAppKey
            KeyStorageTarget.WORKER_VIDEO_EDITOR -> keys.workerKeys.hasVideoEditorKey to keys.workerKeys.maskedVideoEditorKey
            KeyStorageTarget.EXTRA_SLOT -> {
                val maskedExtra = keys.extraKeys[opt.id].orEmpty()
                if (maskedExtra.isNotBlank()) {
                    true to maskedExtra
                } else {
                    val slot = swarmSlots.firstOrNull { it.key == opt.protocolSlotKey }
                    (slot?.isConfigured == true) to (slot?.maskedValue.orEmpty())
                }
            }
        }
    }

    private fun buildLast7DaysBars(
        payments: List<PaymentEntity>,
        payouts: List<PayoutRecordEntity>
    ): List<DayBarPoint> = ControlCenterChartBuilder.buildDaysBars(7, payments, payouts)

    fun saveAndConnectApiKey(option: PlatformApiOption, rawKey: String) {
        val clean = rawKey.trim()
        if (clean.length < 6) {
            _bannerMessage.value = "${option.displayName} key is too short (minimum 6 characters)."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                when (option.storageTarget) {
                    KeyStorageTarget.GEMINI_STUDIO -> aiKeyStore.saveKey(clean)
                    KeyStorageTarget.YOUTUBE_API -> aiKeyStore.saveYouTubeConnect(
                        apiKey = clean,
                        oauthToken = "",
                        channelLabel = "Connected via Control Center",
                        privacy = YouTubePrivacy.UNLISTED
                    )
                    KeyStorageTarget.ELEVENLABS -> aiKeyStore.saveElevenLabsKey(clean)
                    KeyStorageTarget.GOOGLE_TTS -> aiKeyStore.saveGoogleTtsKey(clean)
                    KeyStorageTarget.WORKER_FIVERR -> aiKeyStore.saveWorkerPlatformKey("FIVERR", clean)
                    KeyStorageTarget.WORKER_UPWORK -> aiKeyStore.saveWorkerPlatformKey("UPWORK", clean)
                    KeyStorageTarget.WORKER_WHATSAPP -> aiKeyStore.saveWorkerPlatformKey("WHATSAPP", clean)
                    KeyStorageTarget.WORKER_VIDEO_EDITOR -> aiKeyStore.saveWorkerPlatformKey("VIDEO_EDITOR", clean)
                    KeyStorageTarget.EXTRA_SLOT -> aiKeyStore.saveControlCenterExtraKey(option.id, clean)
                }
                option.protocolSlotKey?.let { slotKey ->
                    swarmEngine.saveApiCredential(slotKey, clean)
                }
                appendNotification(
                    title = "API Connected: ${option.displayName}",
                    message = "Encrypted key saved to AiKeyStore and synced to Swarm.",
                    platformHint = option.displayName,
                    resolved = true
                )
                _bannerMessage.value = "${option.displayName} connected & encrypted in AiKeyStore."
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to save ${option.displayName} key."
            }
        }
    }

    fun disconnectApiKey(option: PlatformApiOption) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                when (option.storageTarget) {
                    KeyStorageTarget.GEMINI_STUDIO -> aiKeyStore.clearKey()
                    KeyStorageTarget.YOUTUBE_API -> aiKeyStore.clearYouTubeConnect()
                    KeyStorageTarget.ELEVENLABS -> aiKeyStore.clearElevenLabsKey()
                    KeyStorageTarget.GOOGLE_TTS -> aiKeyStore.clearGoogleTtsKey()
                    KeyStorageTarget.WORKER_FIVERR -> aiKeyStore.clearWorkerPlatformKey("FIVERR")
                    KeyStorageTarget.WORKER_UPWORK -> aiKeyStore.clearWorkerPlatformKey("UPWORK")
                    KeyStorageTarget.WORKER_WHATSAPP -> aiKeyStore.clearWorkerPlatformKey("WHATSAPP")
                    KeyStorageTarget.WORKER_VIDEO_EDITOR -> aiKeyStore.clearWorkerPlatformKey("VIDEO_EDITOR")
                    KeyStorageTarget.EXTRA_SLOT -> aiKeyStore.clearControlCenterExtraKey(option.id)
                }
                option.protocolSlotKey?.let { slotKey ->
                    swarmEngine.saveApiCredential(slotKey, "")
                }
                _bannerMessage.value = "${option.displayName} disconnected from AiKeyStore."
            }
        }
    }

    fun scanSwarmHealth() {
        swarmEngine.triggerImmediateSwarmScan(notifyMissingTopAlert = false)
        viewModelScope.launch {
            val report = AppStartupSelfTest.runFullSelfTest(appContext)
            val snap = workerNetworkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = false)
            _bannerMessage.value = "${report.summaryHi} | ${snap.lastSummary}"
        }
    }

    fun runNetworkAutoFixNow() {
        viewModelScope.launch {
            val snap = workerNetworkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = true)
            _bannerMessage.value = "Auto-Fix complete: ${snap.lastSummary}"
        }
    }

    fun runFullAutoRunPipeline() {
        viewModelScope.launch {
            _bannerMessage.value = "⚡ सभी 20 AI वर्कर्स व कमाई पाइपलाइन शुरू हो रही है..."
            val snap = workerNetworkEngine.triggerAutoRunAll(appContext)
            AppStartupSelfTest.runFullSelfTest(appContext)
            _bannerMessage.value = "⚡ Auto Run पूर्ण: ${snap.lastSummary}"
        }
    }

    fun retryFailedTasksNow() {
        viewModelScope.launch {
            val count = AIWorkerEngine.retryFailedTasksNow(appContext)
            workerNetworkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = false)
            AppStartupSelfTest.runFullSelfTest(appContext)
            _bannerMessage.value = if (count > 0) {
                "🔄 $count असफल कार्यों को ऑटो-रीट्राई पर चलाया गया।"
            } else {
                "✅ कोई असफल कार्य (Failed Task) लंबित नहीं है।"
            }
        }
    }

    fun generateDailyReportNow() {
        swarmEngine.generateMidnightReportNow()
        _bannerMessage.value = "Daily verified summary generated."
    }

    fun updateTomorrowPlan(planText: String) {
        localStore.saveTomorrowPlan(planText)
        _tomorrowPlan.value = planText
        _bannerMessage.value = "Tomorrow's plan saved locally."
    }

    fun generateTomorrowPlanWithAi() {
        if (_isAiBusy.value) return
        viewModelScope.launch {
            _isAiBusy.value = true
            try {
                val snap = uiState.value
                val connected = snap.platformEarnings.filter { it.isConnected }.joinToString { it.platform }
                    .ifBlank { "None yet (local prep only)" }
                val prompt = """
                    Create a short, honest, realistic 4-step Tomorrow Action Plan in Hinglish/English for the SYNVORIX user.
                    Facts right now:
                    - Connected APIs: $connected
                    - Queued Worker Tasks: ${snap.workerTasks.size}
                    - Active Swarm Ops: ${snap.swarmActiveTotal}/500
                    - Verified Earnings: ₹${"%.2f".format(snap.totalVerifiedEarningsInr)}
                    Never make fake profit promises. Give concrete actions for tomorrow (under 90 words).
                """.trimIndent()
                val text = generateAiTextWithFailover(prompt, useSearch = false)
                localStore.saveTomorrowPlan(text)
                _tomorrowPlan.value = text
                _bannerMessage.value = "AI drafted tomorrow's plan."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _bannerMessage.value = "AI offline or unavailable (${e.localizedMessage ?: "retry"})."
            } finally {
                _isAiBusy.value = false
            }
        }
    }

    fun fetchHighProfitTasksWithAi() {
        if (_isAiBusy.value) return
        viewModelScope.launch {
            _isAiBusy.value = true
            try {
                val connected = uiState.value.platformEarnings.filter { it.isConnected }.joinToString { it.platform }
                    .ifBlank { "None connected yet" }
                val prompt = """
                    Suggest 4 realistic, high-paying freelance or digital tasks the user can execute right now using AI Worker + their phone.
                    Connected APIs: $connected.
                    Respond ONLY as a JSON array of objects with fields:
                    title, platform (e.g. Fiverr, Upwork, YouTube, Gumroad), taskType (CONTENT, SCRIPT, VIDEO, or THUMBNAIL), potentialNote (realistic client rate range, NO guarantees), actionPlan.
                """.trimIndent()
                val raw = generateAiTextWithFailover(prompt, useSearch = false)
                val parsed = parseSuggestionsJson(raw, fallbackPlatform = "Upwork")
                localStore.saveSuggestions(isTrending = false, parsed)
                _highProfitList.value = parsed
                _bannerMessage.value = "Loaded ${parsed.size} high-profit task suggestions."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _bannerMessage.value = "Could not load AI tasks (${e.localizedMessage ?: "check network"})."
            } finally {
                _isAiBusy.value = false
            }
        }
    }

    fun scanTrendingOpportunitiesWithAi() {
        if (_isAiBusy.value) return
        viewModelScope.launch {
            _isAiBusy.value = true
            try {
                val prompt = """
                    Scan current trending online freelancing, YouTube creator, and digital micro-service opportunities right now.
                    Respond ONLY as a JSON array of 4 objects with fields:
                    title, platform (e.g. YouTube, Fiverr, Instagram, Shopify), taskType (CONTENT, SCRIPT, VIDEO, or THUMBNAIL), potentialNote (why it is trending right now), actionPlan (concrete steps).
                    Be honest and realistic. No fake income claims.
                """.trimIndent()
                val raw = generateAiTextWithFailover(prompt, useSearch = true)
                val parsed = parseSuggestionsJson(raw, fallbackPlatform = "YouTube")
                localStore.saveSuggestions(isTrending = true, parsed)
                _trendingList.value = parsed
                _bannerMessage.value = "Scanned ${parsed.size} live trending opportunities."
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _bannerMessage.value = "Trend scan failed (${e.localizedMessage ?: "check network"})."
            } finally {
                _isAiBusy.value = false
            }
        }
    }

    fun queueOpportunityToAiWorker(item: AiOpportunitySuggestion) {
        viewModelScope.launch(Dispatchers.IO) {
            val task = AITask(
                id = "CC-" + UUID.randomUUID().toString().take(6).uppercase(),
                taskName = item.title.take(64),
                clientName = "Self-Initiated (${item.platform})",
                status = TaskStatus.ACTIVE,
                clientMessage = "${item.actionPlan} | ${item.potentialNote}",
                deadline = System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
                paymentAmount = 0.0,
                platform = item.platform,
                taskType = item.taskType.name,
                lastStatusNote = "Queued from Control Center."
            )
            workerRepo.upsertTask(task)
            appendNotification(
                title = "Queued to AI Worker",
                message = "'${task.taskName}' added for ${task.platform}.",
                platformHint = task.platform,
                resolved = true
            )
            _bannerMessage.value = "Added '${task.taskName}' to AI Worker."
        }
    }

    fun addExpense(serviceName: String, amountInr: Double, note: String) {
        if (serviceName.isBlank() || amountInr <= 0.0) {
            _bannerMessage.value = "Enter a valid service name and amount > ₹0."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val entry = ExpenseEntry(
                id = UUID.randomUUID().toString().take(8),
                serviceName = serviceName.trim(),
                amountInr = amountInr,
                note = note.trim(),
                timestampMillis = System.currentTimeMillis()
            )
            val updated = listOf(entry) + _expenses.value
            localStore.saveExpenses(updated)
            _expenses.value = updated
            _bannerMessage.value = "Logged expense ₹${"%.2f".format(amountInr)} for ${entry.serviceName}."
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = _expenses.value.filterNot { it.id == id }
            localStore.saveExpenses(updated)
            _expenses.value = updated
        }
    }

    fun logManualVerifiedPayout(platform: String, amountInr: Double, status: String) {
        if (platform.isBlank() || amountInr <= 0.0) {
            _bannerMessage.value = "Enter platform name and verified amount > ₹0."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val record = PayoutRecordEntity(
                id = "CCPAY-" + UUID.randomUUID().toString().take(8),
                userId = SynvorixRepository.LOCAL_COMMANDER_ID,
                platform = platform.trim(),
                method = PayoutMethod.UPI.name,
                amountInr = amountInr,
                taxReserveInr = 0.0,
                status = status,
                referenceNote = "Logged in Control Center",
                createdAt = now,
                updatedAt = now
            )
            synvorixDao.upsertPayout(record)
            appendNotification(
                title = "Payout Logged ($status)",
                message = "${record.platform}: ₹${"%.2f".format(amountInr)}",
                platformHint = record.platform,
                resolved = true
            )
            _bannerMessage.value = "Recorded $status payout ₹${"%.2f".format(amountInr)} for ${record.platform}."
        }
    }

    fun approveSwarmAlert(taskId: Int) {
        swarmEngine.approveHumanTask(taskId)
        appendNotification(
            title = "Approved Task #$taskId",
            message = "User confirmed action for Swarm Task #$taskId.",
            platformHint = "Swarm",
            resolved = true
        )
        _bannerMessage.value = "Swarm Task #$taskId approved — agent resuming automatically."
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun clearCustomNotifications() {
        localStore.saveNotificationLog(emptyList())
        _customNotifications.value = emptyList()
        _bannerMessage.value = "Custom notification log cleared."
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    private fun appendNotification(
        title: String,
        message: String,
        platformHint: String,
        resolved: Boolean
    ) {
        val entry = NotificationHistoryEntry(
            id = "cc_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            title = title,
            message = message,
            platformHint = platformHint,
            timestampMillis = System.currentTimeMillis(),
            resolved = resolved
        )
        val updated = (listOf(entry) + _customNotifications.value).take(100)
        localStore.saveNotificationLog(updated)
        _customNotifications.value = updated
    }

    private suspend fun generateAiTextWithFailover(prompt: String, useSearch: Boolean): String =
        withContext(Dispatchers.IO) {
            val modelList = if (useSearch) {
                listOf(searchTrendingModel to 30_000L, primaryTextModel to 25_000L, fallbackTextModel to 35_000L)
            } else {
                listOf(primaryTextModel to 25_000L, fallbackTextModel to 35_000L)
            }
            var lastError: Throwable? = null
            for ((model, timeoutMs) in modelList) {
                try {
                    val response = withTimeout(timeoutMs) { model.generateContent(prompt) }
                    val txt = response.text?.trim().orEmpty()
                    if (txt.isNotBlank()) return@withContext txt
                } catch (e: CancellationException) {
                    if (e is TimeoutCancellationException) {
                        lastError = e
                    } else {
                        throw e
                    }
                } catch (e: Exception) {
                    Log.w("ControlCenterVM", "AI attempt failed: ${e.message}")
                    lastError = e
                }
            }
            throw (lastError ?: IllegalStateException("AI response empty"))
        }

    private fun parseSuggestionsJson(raw: String, fallbackPlatform: String): List<AiOpportunitySuggestion> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val startIdx = cleaned.indexOf('[')
        val endIdx = cleaned.lastIndexOf(']')
        if (startIdx >= 0 && endIdx > startIdx) {
            val jsonSlice = cleaned.substring(startIdx, endIdx + 1)
            runCatching {
                val arr = JSONArray(jsonSlice)
                val now = System.currentTimeMillis()
                val list = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val title = o.optString("title").trim()
                    if (title.isBlank()) return@mapNotNull null
                    AiOpportunitySuggestion(
                        id = UUID.randomUUID().toString().take(8),
                        title = title,
                        platform = o.optString("platform", fallbackPlatform).ifBlank { fallbackPlatform },
                        taskType = runCatching { WorkerTaskType.valueOf(o.optString("taskType").uppercase()) }
                            .getOrDefault(WorkerTaskType.CONTENT),
                        potentialNote = o.optString("potentialNote", "Market rate varies by client scope."),
                        actionPlan = o.optString("actionPlan", "Prepare sample & pitch directly."),
                        createdAtMillis = now
                    )
                }
                if (list.isNotEmpty()) return list
            }
        }
        return listOf(
            AiOpportunitySuggestion(
                id = UUID.randomUUID().toString().take(8),
                title = "AI Opportunity Brief",
                platform = fallbackPlatform,
                taskType = WorkerTaskType.CONTENT,
                potentialNote = "Market rate varies by deliverables",
                actionPlan = cleaned.take(280),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }
}

object ControlCenterChartBuilder {
    fun buildDaysBars(
        daysCount: Int,
        payments: List<PaymentEntity>,
        payouts: List<PayoutRecordEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<DayBarPoint> {
        val count = daysCount.coerceIn(1, 60)
        val istTz = ApexDateTimeUtils.IST_TIMEZONE
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = istTz }
        val dayFmt = SimpleDateFormat(if (count <= 7) "EEE" else "dd MMM", Locale.US).apply {
            timeZone = istTz
        }
        val totalsByKey = mutableMapOf<String, Double>()

        payments.filter {
            it.status.equals("VERIFIED_PAID", ignoreCase = true) ||
                it.status.equals("WITHDRAWABLE", ignoreCase = true)
        }.forEach { p ->
            val k = keyFmt.format(Date(p.timestamp))
            totalsByKey[k] = (totalsByKey[k] ?: 0.0) + p.amount
        }

        payouts.filter {
            it.status.equals("SETTLED", ignoreCase = true) ||
                it.status.equals("WITHDRAWABLE", ignoreCase = true)
        }.forEach { p ->
            val k = keyFmt.format(Date(p.createdAt))
            totalsByKey[k] = (totalsByKey[k] ?: 0.0) + p.amountInr
        }

        return ((count - 1) downTo 0).map { offset ->
            val cal = Calendar.getInstance(istTz).apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val date = cal.time
            val key = keyFmt.format(date)
            DayBarPoint(
                dayLabel = dayFmt.format(date),
                dateKey = key,
                amountInr = totalsByKey[key] ?: 0.0
            )
        }
    }
}
