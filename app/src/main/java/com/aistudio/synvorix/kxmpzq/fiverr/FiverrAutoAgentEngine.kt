package com.aistudio.synvorix.kxmpzq.fiverr

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import com.aistudio.synvorix.kxmpzq.aiworker.AITask
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerDatabase
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerRepository
import com.aistudio.synvorix.kxmpzq.aiworker.TaskStatus
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerTaskType
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiRestClient
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

object FiverrInterventionDetector {
    private val LOGIN_MARKERS = listOf(
        "/login", "/signin", "/join", "sign in", "log in", "create your account", "two-factor", "2fa", "enter otp", "verification code"
    )
    private val CAPTCHA_MARKERS = listOf(
        "captcha", "px-captcha", "perimeterx", "cloudflare", "verify you are human", "are you a robot", "security challenge", "recaptcha", "hcaptcha"
    )

    fun detect(url: String, pageTitle: String = "", visibleBody: String = ""): FiverrInterventionAlert? {
        val combined = "${url.lowercase()} ${pageTitle.lowercase()} ${visibleBody.lowercase()}"
        if (combined.isBlank()) return null

        val matchedCaptcha = CAPTCHA_MARKERS.firstOrNull { it in combined }
        if (matchedCaptcha != null) {
            return FiverrInterventionAlert(
                type = "CAPTCHA",
                messageHi = "🛡️ CAPTCHA / ह्यूमन वेरिफिकेशन आया है ($matchedCaptcha) — कृपया नीचे WebView में स्वयं वेरिफाई करें, SYNVORIX उसके बाद Auto-Assist फिर शुरू करेगा।",
                detectedUrl = url
            )
        }
        val matchedLogin = LOGIN_MARKERS.firstOrNull { it in combined }
        if (matchedLogin != null) {
            return FiverrInterventionAlert(
                type = "LOGIN_OR_OTP",
                messageHi = "🔐 Fiverr Login / OTP आवश्यक है ($matchedLogin) — कृपया स्वयं साइन-इन पूरा करें; ऐप कभी पासवर्ड या OTP ऑटो-बायपास नहीं करता।",
                detectedUrl = url
            )
        }
        return null
    }
}

class FiverrAutoAgentEngine private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("synvorix_fiverr_auto_agent", Context.MODE_PRIVATE)
    private val aiKeyStore = AiKeyStore(appContext)
    private val restClient = SynvorixAiRestClient(
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    )
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val KEY_NICHE = "niche_query"
        private const val KEY_OPPS_JSON = "opportunities_json"
        private const val KEY_LOGS_JSON = "auto_run_logs_json"

        @Volatile
        private var INSTANCE: FiverrAutoAgentEngine? = null

        fun getInstance(context: Context): FiverrAutoAgentEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FiverrAutoAgentEngine(context).also { INSTANCE = it }
            }
        }
    }

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<FiverrAutoAgentState> = _state.asStateFlow()

    private fun loadInitialState(): FiverrAutoAgentState {
        val niche = prefs.getString(KEY_NICHE, null)
            ?.takeIf { it.isNotBlank() }
            ?: "AI Automation Android Kotlin YouTube Shorts"
        val opps = loadOpportunities()
        val logs = loadLogs()
        val encoded = runCatching { URLEncoder.encode(niche, "UTF-8") }.getOrDefault("ai+automation")
        return FiverrAutoAgentState(
            nicheQuery = niche,
            opportunities = opps,
            activeWebUrl = "https://www.fiverr.com/search/gigs?query=$encoded",
            pendingClipboardDraft = opps.firstOrNull { it.generatedProposal.isNotBlank() }?.generatedProposal.orEmpty(),
            autoRunLogs = logs
        )
    }

    fun updateNicheQuery(query: String) {
        val clean = query.trim().take(120)
        prefs.edit().putString(KEY_NICHE, clean).apply()
        val encoded = runCatching { URLEncoder.encode(clean.ifBlank { "AI Automation" }, "UTF-8") }.getOrDefault("ai")
        _state.update {
            it.copy(
                nicheQuery = clean,
                activeWebUrl = "https://www.fiverr.com/search/gigs?query=$encoded"
            )
        }
    }

    fun clearInterventionAlert() {
        _state.update { it.copy(interventionAlert = null) }
    }

    fun onWebPageObserved(url: String, title: String, bodySnippet: String) {
        val alert = FiverrInterventionDetector.detect(url, title, bodySnippet)
        if (alert != null) {
            val prev = _state.value.interventionAlert
            val isNew = prev?.type != alert.type || prev.detectedUrl != alert.detectedUrl
            if (isNew) {
                SynvorixNotificationHelper.notifyJarvisAlert(
                    context = appContext,
                    title = "Fiverr ${alert.type} आवश्यक",
                    body = alert.messageHi,
                    isStuckOrBlocked = true
                )
                appendLog("⚠️ WebView Alert (${alert.type}): ${Uri.parse(url).host ?: url}")
            }
            _state.update {
                it.copy(
                    activeWebUrl = url,
                    interventionAlert = alert,
                    statusMessage = alert.messageHi
                )
            }
        } else {
            _state.update {
                it.copy(
                    activeWebUrl = url,
                    interventionAlert = if (it.interventionAlert != null && !url.contains("login") && !url.contains("captcha")) null else it.interventionAlert
                )
            }
        }
    }

    fun addCustomFiverrClientBrief(
        title: String,
        clientName: String,
        requirementText: String,
        budgetHint: String = "₹1,500 - ₹5,000"
    ): FiverrClientOpportunity {
        val cleanTitle = title.trim().ifBlank { "Fiverr Client Requirement" }
        val cleanClient = clientName.trim().ifBlank { "Fiverr Buyer" }
        val cleanReq = requirementText.trim().ifBlank { "Need help building ${ _state.value.nicheQuery }" }
        val encoded = runCatching { URLEncoder.encode(cleanTitle, "UTF-8") }.getOrDefault("fiverr")
        val opp = FiverrClientOpportunity(
            id = "FVR-${UUID.randomUUID().toString().take(6).uppercase()}",
            title = cleanTitle,
            clientName = cleanClient,
            platform = "Fiverr",
            requirementText = cleanReq,
            budgetHint = budgetHint.trim().ifBlank { "Market Quote" },
            searchOrGigUrl = "https://www.fiverr.com/search/gigs?query=$encoded",
            stage = FiverrLeadStage.DISCOVERED
        )
        val updated = (listOf(opp) + _state.value.opportunities).take(25)
        persistOpportunities(updated)
        _state.update {
            it.copy(
                opportunities = updated,
                statusMessage = "✅ नया Fiverr प्रोजेक्ट जोड़ा गया: ${opp.title}"
            )
        }
        appendLog("Added client brief: ${opp.title}")
        return opp
    }

    suspend fun searchMatchingProjects(niche: String): List<FiverrClientOpportunity> = withContext(Dispatchers.IO) {
        val cleanNiche = niche.trim().ifBlank { _state.value.nicheQuery }.ifBlank { "AI Automation Android" }
        updateNicheQuery(cleanNiche)
        _state.update { it.copy(isBusy = true, statusMessage = "🔍 '$cleanNiche' के लिए क्लाइंट प्रोजेक्ट्स खोजे जा रहे हैं...") }

        val discovered = mutableListOf<FiverrClientOpportunity>()
        val encoded = runCatching { URLEncoder.encode(cleanNiche, "UTF-8") }.getOrDefault("ai")
        val fiverrSearchUrl = "https://www.fiverr.com/search/gigs?query=$encoded"

        // Fetch real open remote freelance/contract listings from Remotive public feed (no API key needed)
        runCatching {
            val apiUrl = "https://remotive.com/api/remote-jobs?limit=5&search=$encoded"
            val req = Request.Builder().url(apiUrl).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val jobs = JSONObject(resp.body?.string().orEmpty()).optJSONArray("jobs")
                    if (jobs != null) {
                        for (i in 0 until minOf(jobs.length(), 4)) {
                            val j = jobs.optJSONObject(i) ?: continue
                            val title = j.optString("title").trim()
                            val company = j.optString("company_name").trim().ifBlank { "Remote Client" }
                            val salary = j.optString("salary").trim().ifBlank { "Contract / Milestone" }
                            val jobUrl = j.optString("url").trim().ifBlank { fiverrSearchUrl }
                            val category = j.optString("category").trim()
                            if (title.isNotBlank()) {
                                discovered += FiverrClientOpportunity(
                                    id = "LEAD-${j.optLong("id", System.currentTimeMillis()).toString().takeLast(6)}",
                                    title = title,
                                    clientName = company,
                                    platform = "Remote / Fiverr Niche Match",
                                    requirementText = "Role: $title ($category) for $company. Deliverable matching our niche: $cleanNiche",
                                    budgetHint = salary,
                                    searchOrGigUrl = jobUrl,
                                    stage = FiverrLeadStage.DISCOVERED
                                )
                            }
                        }
                    }
                }
            }
        }

        // Also create a direct Fiverr Buyer-Match Prep item so user can open Fiverr & pitch immediately even offline
        if (discovered.isEmpty()) {
            discovered += FiverrClientOpportunity(
                id = "FVR-${UUID.randomUUID().toString().take(6).uppercase()}",
                title = "Fiverr Search & Gig Pitch: $cleanNiche",
                clientName = "Fiverr Target Buyers",
                platform = "Fiverr",
                requirementText = "Search live Fiverr buyer briefs & matching service gigs for: $cleanNiche. Prepare custom fast-delivery pitch & pricing packages.",
                budgetHint = "₹1,500 - ₹8,000",
                searchOrGigUrl = fiverrSearchUrl,
                stage = FiverrLeadStage.DISCOVERED
            )
        }

        val merged = (discovered + _state.value.opportunities)
            .distinctBy { it.id }
            .take(25)
        persistOpportunities(merged)
        appendLog("Search found ${discovered.size} matching leads for '$cleanNiche'")
        _state.update {
            it.copy(
                isBusy = false,
                opportunities = merged,
                activeWebUrl = fiverrSearchUrl,
                statusMessage = "✅ ${discovered.size} मैचिंग क्लाइंट/प्रोजेक्ट मिले। अब Gemini विश्लेषण व प्रस्ताव तैयार हो रहा है।"
            )
        }
        discovered
    }

    suspend fun analyzeAndDraftProposal(opportunityId: String): FiverrClientOpportunity? = withContext(Dispatchers.IO) {
        val current = _state.value.opportunities.firstOrNull { it.id == opportunityId } ?: return@withContext null
        _state.update { it.copy(isBusy = true, statusMessage = "🧠 Gemini से क्लाइंट की ज़रूरत का विश्लेषण और प्रस्ताव तैयार हो रहा है...") }

        val prompt = """
            You are a top-rated Fiverr Freelance Strategist helping a creator win this project honestly.
            Client: ${current.clientName}
            Project Title: ${current.title}
            Budget Hint: ${current.budgetHint}
            Client Requirement: "${current.requirementText}"
            Our Skills/Niche: "${_state.value.nicheQuery}"

            Respond strictly as compact JSON with keys:
            {
              "matchScore": 85,
              "analysisSummary": "2 crisp sentences explaining what client wants, key deliverables, and risk/timeline",
              "proposal": "Persuasive 90-130 word ready-to-send Fiverr proposal referencing the exact requirement, clear turnaround, and polite CTA (no fake promises or placeholders)"
            }
        """.trimIndent()

        var matchScore = 82
        var analysisSummary = ""
        var proposalText = ""
        var usedModelNote = "Offline Structured Template"

        val apiKey = aiKeyStore.getDecryptedKey()
        if (!apiKey.isNullOrBlank()) {
            try {
                val prefModel = aiKeyStore.getPreferredModel()
                val models = listOf(prefModel) + SynvorixAiRestClient.REST_MODELS
                val parts = JSONArray().put(JSONObject().put("text", prompt))
                val (rawJson, _) = restClient.callRestWithParts(
                    apiKey = apiKey,
                    models = models,
                    parts = parts,
                    expectJson = true,
                    useSearch = false,
                    turboMode = true
                )
                val cleaned = rawJson.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
                val startIdx = cleaned.indexOf('{')
                val endIdx = cleaned.lastIndexOf('}')
                if (startIdx >= 0 && endIdx > startIdx) {
                    val obj = JSONObject(cleaned.substring(startIdx, endIdx + 1))
                    matchScore = obj.optInt("matchScore", 84).coerceIn(40, 99)
                    analysisSummary = obj.optString("analysisSummary").trim()
                    proposalText = obj.optString("proposal").trim()
                    usedModelNote = prefModel
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                analysisSummary = "Gemini Note: ${e.localizedMessage ?: "Fallback local template used"}"
            }
        }

        if (proposalText.isBlank()) {
            if (analysisSummary.isBlank()) {
                analysisSummary = "क्लाइंट को '${current.title}' के लिए तेज़ डिलीवरी, साफ कम्युनिकेशन और सैंपल प्रीव्यू की ज़रूरत है (${current.budgetHint})."
            }
            proposalText = "Hi ${current.clientName},\n\nI reviewed your requirement for \"${current.title}\". I specialize in ${_state.value.nicheQuery} and can deliver a clean, production-ready solution tailored to your exact scope.\n\nWhat you'll get:\n• Structured milestone plan & quick initial sample\n• Fast turnaround with clear daily updates\n• 100% original work matching your brief\n\nShare your reference or preferred timeline so I can start right away!"
        } else {
            analysisSummary = "[$usedModelNote • Match $matchScore%] $analysisSummary"
        }

        // Optional direct API dispatch if user stored Fiverr API key; otherwise copy to clipboard for WebView Auto-Fill
        val fiverrApiKey = aiKeyStore.getDecryptedWorkerPlatformKey("FIVERR")
        var finalStage = FiverrLeadStage.PROPOSAL_DRAFTED
        var statusNote = "📋 प्रस्ताव तैयार व Clipboard में कॉपी हो गया! Fiverr WebView खोलकर 'Auto-Fill' दबाएं।"

        val taskRepo = AIWorkerRepository(AIWorkerDatabase.getInstance(appContext))
        val syncedTask = AITask(
            id = current.id,
            taskName = current.title.take(64),
            clientName = current.clientName,
            status = TaskStatus.ACTIVE,
            clientMessage = current.requirementText,
            deadline = System.currentTimeMillis() + 24L * 3600_000L,
            paymentAmount = 0.0,
            platform = "Fiverr",
            taskType = WorkerTaskType.CONTENT.name,
            generatedOutput = proposalText,
            lastStatusNote = analysisSummary.take(180)
        )
        runCatching { taskRepo.upsertTask(syncedTask) }

        if (!fiverrApiKey.isNullOrBlank()) {
            val workerEngine = AIWorkerEngine(appContext, taskRepo, aiKeyStore)
            val delivered = runCatching { workerEngine.deliverTask(syncedTask) }.getOrNull()
            if (delivered?.status == TaskStatus.DELIVERED) {
                finalStage = FiverrLeadStage.PROPOSAL_SENT
                statusNote = "🚀 Fiverr API से प्रस्ताव भेजा गया और Worker Queue में ट्रैक हो रहा है!"
            } else if (delivered?.status == TaskStatus.PENDING_OTP || delivered?.status == TaskStatus.PENDING_LOGIN) {
                finalStage = FiverrLeadStage.MANUAL_INTERVENTION
                statusNote = "⚠️ Fiverr OTP/Login सत्यापन ज़रूरी है — WebView में पूरा करें।"
            }
        }

        copyToClipboard(proposalText)

        val updatedOpp = current.copy(
            stage = finalStage,
            matchScore = matchScore,
            aiAnalysisSummary = analysisSummary,
            generatedProposal = proposalText,
            updatedAtMillis = System.currentTimeMillis()
        )
        val newList = _state.value.opportunities.map { if (it.id == updatedOpp.id) updatedOpp else it }
        persistOpportunities(newList)
        appendLog("Analyzed & drafted proposal for ${updatedOpp.title} (${updatedOpp.matchScore}%)")

        _state.update {
            it.copy(
                isBusy = false,
                opportunities = newList,
                pendingClipboardDraft = proposalText,
                activeWebUrl = updatedOpp.searchOrGigUrl,
                statusMessage = statusNote
            )
        }
        updatedOpp
    }

    suspend fun markProposalSentManually(opportunityId: String) = withContext(Dispatchers.IO) {
        val list = _state.value.opportunities.map {
            if (it.id == opportunityId) {
                it.copy(stage = FiverrLeadStage.PROPOSAL_SENT, updatedAtMillis = System.currentTimeMillis())
            } else it
        }
        persistOpportunities(list)
        appendLog("Marked proposal sent: $opportunityId")
        _state.update {
            it.copy(
                opportunities = list,
                statusMessage = "📤 प्रस्ताव 'Sent' मार्क हुआ — अब क्लाइंट रिप्लाई ट्रैक करें।"
            )
        }
    }

    suspend fun recordClientReplyAndDraftFollowup(
        opportunityId: String,
        clientReply: String
    ) = withContext(Dispatchers.IO) {
        val cleanReply = clientReply.trim()
        if (cleanReply.isBlank()) return@withContext
        val target = _state.value.opportunities.firstOrNull { it.id == opportunityId } ?: return@withContext
        val followup = "Thanks ${target.clientName}! Received your message: \"${cleanReply.take(80)}\". I can start immediately — sharing milestone details and sample timeline now."
        copyToClipboard(followup)
        val updated = target.copy(
            stage = FiverrLeadStage.REPLY_TRACKED,
            clientReplyNote = cleanReply,
            generatedProposal = followup,
            updatedAtMillis = System.currentTimeMillis()
        )
        val list = _state.value.opportunities.map { if (it.id == updated.id) updated else it }
        persistOpportunities(list)
        appendLog("Tracked reply for ${target.title} & copied follow-up")
        _state.update {
            it.copy(
                opportunities = list,
                pendingClipboardDraft = followup,
                statusMessage = "💬 क्लाइंट रिप्लाई सेव व फॉलो-अप ड्राफ्ट Clipboard में कॉपी हो गया!"
            )
        }
    }

    suspend fun runFullAutoRunPipeline(niche: String): FiverrAutoAgentState = withContext(Dispatchers.IO) {
        val found = searchMatchingProjects(niche)
        val target = found.firstOrNull() ?: _state.value.opportunities.firstOrNull()
        if (target != null) {
            analyzeAndDraftProposal(target.id)
        }
        _state.value
    }

    fun deleteOpportunity(id: String) {
        val filtered = _state.value.opportunities.filterNot { it.id == id }
        persistOpportunities(filtered)
        _state.update { it.copy(opportunities = filtered) }
    }

    private fun copyToClipboard(text: String) {
        runCatching {
            val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("SYNVORIX Fiverr Proposal", text))
        }
    }

    private fun appendLog(entry: String) {
        val current = _state.value.autoRunLogs
        val next = (listOf(entry) + current).take(25)
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        prefs.edit().putString(KEY_LOGS_JSON, arr.toString()).apply()
        _state.update { it.copy(autoRunLogs = next) }
    }

    private fun loadLogs(): List<String> {
        val raw = prefs.getString(KEY_LOGS_JSON, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    private fun persistOpportunities(list: List<FiverrClientOpportunity>) {
        val arr = JSONArray()
        list.take(25).forEach { o ->
            arr.put(JSONObject().apply {
                put("id", o.id)
                put("title", o.title)
                put("clientName", o.clientName)
                put("platform", o.platform)
                put("requirementText", o.requirementText)
                put("budgetHint", o.budgetHint)
                put("searchOrGigUrl", o.searchOrGigUrl)
                put("stage", o.stage.name)
                put("matchScore", o.matchScore)
                put("aiAnalysisSummary", o.aiAnalysisSummary)
                put("generatedProposal", o.generatedProposal)
                put("clientReplyNote", o.clientReplyNote)
                put("lastErrorOrIntervention", o.lastErrorOrIntervention)
                put("updatedAtMillis", o.updatedAtMillis)
            })
        }
        prefs.edit().putString(KEY_OPPS_JSON, arr.toString()).apply()
    }

    private fun loadOpportunities(): List<FiverrClientOpportunity> {
        val raw = prefs.getString(KEY_OPPS_JSON, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                FiverrClientOpportunity(
                    id = id,
                    title = obj.optString("title"),
                    clientName = obj.optString("clientName", "Fiverr Buyer"),
                    platform = obj.optString("platform", "Fiverr"),
                    requirementText = obj.optString("requirementText"),
                    budgetHint = obj.optString("budgetHint", "Market Quote"),
                    searchOrGigUrl = obj.optString("searchOrGigUrl", "https://www.fiverr.com"),
                    stage = runCatching { FiverrLeadStage.valueOf(obj.optString("stage")) }
                        .getOrDefault(FiverrLeadStage.DISCOVERED),
                    matchScore = obj.optInt("matchScore", 0),
                    aiAnalysisSummary = obj.optString("aiAnalysisSummary"),
                    generatedProposal = obj.optString("generatedProposal"),
                    clientReplyNote = obj.optString("clientReplyNote"),
                    lastErrorOrIntervention = obj.optString("lastErrorOrIntervention"),
                    updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }
}
