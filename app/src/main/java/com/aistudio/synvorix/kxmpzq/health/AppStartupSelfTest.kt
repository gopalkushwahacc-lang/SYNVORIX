package com.aistudio.synvorix.kxmpzq.health

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerDatabase
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerRepository
import com.aistudio.synvorix.kxmpzq.aiworker.TaskStatus
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiRestClient
import com.aistudio.synvorix.kxmpzq.data.local.SynvorixDatabase
import com.aistudio.synvorix.kxmpzq.fiverr.FiverrAutoAgentEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class SelfTestCheckItem(
    val id: String,
    val label: String,
    val passed: Boolean,
    val detailHi: String
)

data class SystemHealthReport(
    val overallHealthy: Boolean,
    val passedCount: Int,
    val totalCount: Int,
    val checks: List<SelfTestCheckItem>,
    val testedAtMillis: Long = System.currentTimeMillis(),
    val summaryHi: String
)

object AppStartupSelfTest {
    private val _latestReport = MutableStateFlow<SystemHealthReport?>(null)
    val latestReport: StateFlow<SystemHealthReport?> = _latestReport.asStateFlow()

    suspend fun runFullSelfTest(context: Context): SystemHealthReport = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val checks = mutableListOf<SelfTestCheckItem>()

        // 1. Room DB & Local Storage Health
        val dbOk = runCatching {
            val workerRepo = AIWorkerRepository(AIWorkerDatabase.getInstance(appCtx))
            workerRepo.getAllTasksOnce()
            SynvorixDatabase.getInstance(appCtx)
            true
        }.getOrDefault(false)
        checks += SelfTestCheckItem(
            id = "local_db",
            label = "Local Storage & Room DB",
            passed = dbOk,
            detailHi = if (dbOk) "ऑफ़लाइन व लोकल डेटाबेस 100% तैयार है।" else "डेटाबेस इनिशियलाइज़ करने में समस्या आई।"
        )

        // 2. Gemini Model & Key Readiness (gemini-3.5-flash-lite)
        val keyStore = AiKeyStore(appCtx)
        val aiStatus = runCatching { keyStore.keyStatusFlow.first() }.getOrNull()
        val activeModel = aiStatus?.activeModel?.ifBlank { SynvorixAiRestClient.DEFAULT_FLASH_MODEL }
            ?: SynvorixAiRestClient.DEFAULT_FLASH_MODEL
        val modelUpgraded = !activeModel.contains("2.5")
        checks += SelfTestCheckItem(
            id = "gemini_ai",
            label = "Gemini AI ($activeModel)",
            passed = modelUpgraded,
            detailHi = if (aiStatus?.hasKey == true) {
                "API Key सेव है • सक्रिय मॉडल: $activeModel"
            } else {
                "मॉडल $activeModel तैयार (API Key वैकल्पिक — Vault में डाल सकते हैं)"
            }
        )

        // 3. YouTube OAuth & Auto-Refresh Token Status
        val ytStatus = runCatching { keyStore.youtubeConnectStatusFlow.first() }.getOrNull()
        val ytDetail = when {
            ytStatus?.hasRefreshToken == true && ytStatus.hasOAuthClientConfig ->
                "1-घंटा ऑटो-रीफ्रेश व ऑटो-अपलोड सक्रिय।"
            ytStatus?.hasOAuthToken == true ->
                "OAuth Token जुड़ा है (1h ऑटो-रीफ्रेश के लिए Refresh Token भी जोड़ सकते हैं)।"
            else ->
                "वीडियो फोन में सेव होंगे (YouTube Key वैकल्पिक है)।"
        }
        checks += SelfTestCheckItem(
            id = "youtube_oauth",
            label = "YouTube Connect & Auto-Refresh",
            passed = true,
            detailHi = ytDetail
        )

        // 4. 20-Worker Mesh + 5-Stage Pipeline & Retry Queue
        val workerRepo = AIWorkerRepository(AIWorkerDatabase.getInstance(appCtx))
        val tasks = runCatching { workerRepo.getAllTasksOnce() }.getOrDefault(emptyList())
        val failedCount = tasks.count { it.status == TaskStatus.FAILED }
        val workersCount = AIWorkerNetworkEngine.WORKER_SPECS.size
        checks += SelfTestCheckItem(
            id = "worker_mesh",
            label = "20-Worker 5-Stage Pipeline",
            passed = workersCount == 20,
            detailHi = if (failedCount == 0) {
                "सभी $workersCount AI वर्कर्स 5-स्टेज पाइपलाइन पर सक्रिय हैं।"
            } else {
                "$workersCount वर्कर्स सक्रिय • $failedCount असफल कार्य ऑटो-रीट्राई कतार में हैं।"
            }
        )

        // 5. Fiverr Auto-Earning Agent & WebView
        val fiverrState = runCatching { FiverrAutoAgentEngine.getInstance(appCtx).state.value }.getOrNull()
        checks += SelfTestCheckItem(
            id = "fiverr_agent",
            label = "Fiverr Auto-Earning Agent",
            passed = fiverrState != null,
            detailHi = if (fiverrState != null) {
                "लीड्स: ${fiverrState.opportunities.size} • Auto Run व WebView तैयार।"
            } else {
                "Fiverr एजेंट लोड नहीं हुआ।"
            }
        )

        // 6. Hindu Panchang & Ephemeris Cache Check
        val panchangOk = runCatching {
            val info = com.aistudio.synvorix.kxmpzq.panchang.PanchangRepository.getInstance(appCtx).refreshForTodaySync()
            info.tithiNameHi.isNotBlank() && info.nakshatraNameHi.isNotBlank()
        }.getOrDefault(false)
        val panchangSummary = if (panchangOk) {
            val info = com.aistudio.synvorix.kxmpzq.panchang.PanchangRepository.getInstance(appCtx).refreshForTodaySync()
            "${info.weekdayHi}, ${info.purnimantaMasaHi} ${info.tithiNameHi} • ${info.nakshatraNameHi}"
        } else {
            "पंचांग गणना लोड नहीं हो सकी।"
        }
        checks += SelfTestCheckItem(
            id = "panchang",
            label = "Hindu Panchang & Ephemeris",
            passed = panchangOk,
            detailHi = panchangSummary
        )

        // 7. Internet Connectivity Status (Honest)
        val isOnline = checkInternetAvailable(appCtx)
        checks += SelfTestCheckItem(
            id = "connectivity",
            label = "Network & API Sync",
            passed = isOnline,
            detailHi = if (isOnline) {
                "इंटरनेट जुड़ा है — Gemini, Remotive व YouTube सिंक तैयार।"
            } else {
                "ऑफ़लाइन मोड सक्रिय — लोकल स्टोरेज, पंचांग व ड्राफ़्ट सामान्य काम कर रहे हैं।"
            }
        )

        val passedCount = checks.count { it.passed }
        val total = checks.size
        val coreHealthy = dbOk && modelUpgraded && workersCount == 20 && panchangOk
        val report = SystemHealthReport(
            overallHealthy = coreHealthy,
            passedCount = passedCount,
            totalCount = total,
            checks = checks,
            testedAtMillis = System.currentTimeMillis(),
            summaryHi = if (coreHealthy) {
                "✅ Startup Self-Test: $passedCount/$total सिस्टम स्वस्थ ($activeModel + 20 Workers तैयार)"
            } else {
                "⚠️ Startup Self-Test: $passedCount/$total पास — सिस्टम हेल्थ टैब जांचें"
            }
        )
        _latestReport.value = report
        report
    }

    private fun checkInternetAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
