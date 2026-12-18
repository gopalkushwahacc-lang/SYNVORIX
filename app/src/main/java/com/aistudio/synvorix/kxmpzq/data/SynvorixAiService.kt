package com.aistudio.synvorix.kxmpzq.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.CyberWorkflowPackage
import com.aistudio.synvorix.kxmpzq.model.DjDialogueCue
import com.aistudio.synvorix.kxmpzq.model.FactoryAgentBlueprint
import com.aistudio.synvorix.kxmpzq.model.FutureRadarResult
import com.aistudio.synvorix.kxmpzq.model.FutureSystemTrend
import com.aistudio.synvorix.kxmpzq.model.GroundedSource
import com.aistudio.synvorix.kxmpzq.model.MusicBlueprint
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicLanguage
import com.aistudio.synvorix.kxmpzq.model.ResearchOpportunity
import com.aistudio.synvorix.kxmpzq.model.SelfDevEvolution
import com.aistudio.synvorix.kxmpzq.model.SeoKeywordItem
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import com.aistudio.synvorix.kxmpzq.model.SeoOptimizationReport
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VideoLinkAnalysis
import com.aistudio.synvorix.kxmpzq.model.ViralResearchTopicItem
import com.aistudio.synvorix.kxmpzq.model.VisionProductionPlan
import com.aistudio.synvorix.kxmpzq.model.YouTubeViralMoneyResearchReport
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import java.util.concurrent.TimeUnit
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class MissingAiKeyException(message: String) : IllegalStateException(message)

class SynvorixAiService(
    private val aiKeyStore: AiKeyStore? = null,
    httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val restClient = SynvorixAiRestClient(httpClient)

    companion object {
        private const val TAG = "SynvorixAiService"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
        private const val IMAGE_FALLBACK_MODEL = "gemini-3.1-flash-lite-image"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val IMAGE_TIMEOUT_MS = 60_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )
        private val AUTH_KEYWORDS = listOf(
            "app check", "attestation", "403", "api key not valid",
            "api_key_invalid", "permission_denied", "firebase app check"
        )

        private fun causeChain(error: Throwable): List<Throwable> {
            val visited = HashSet<Throwable>()
            val chain = mutableListOf<Throwable>()
            var cur: Throwable? = error
            while (cur != null && visited.add(cur) && chain.size < 8) {
                chain += cur
                cur = cur.cause
            }
            return chain
        }

        internal fun collectChainMessages(error: Throwable): String =
            causeChain(error)
                .mapNotNull { it.localizedMessage?.trim()?.takeIf { msg -> msg.isNotEmpty() } }
                .distinct()
                .joinToString(" | ")

        internal fun isOfflineFailure(error: Throwable): Boolean =
            causeChain(error).any { cause ->
                cause is UnknownHostException ||
                    cause is ConnectException ||
                    cause is NoRouteToHostException ||
                    cause is UnresolvedAddressException
            }

        internal fun describeRootCause(error: Throwable): String {
            val chain = causeChain(error)
            val deepest = chain.lastOrNull() ?: error
            val msg = deepest.localizedMessage?.trim()?.takeIf { it.isNotEmpty() }
                ?: collectChainMessages(error).ifBlank { deepest.javaClass.simpleName }
            return "${deepest.javaClass.simpleName}: $msg"
        }

        internal fun isStreamDecodeFailure(error: Throwable): Boolean {
            val combinedMsg = collectChainMessages(error).lowercase()
            if (AUTH_KEYWORDS.any { it in combinedMsg } || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMsg)) {
                return false
            }
            if (isOfflineFailure(error)) return false
            return causeChain(error).any { cause ->
                cause is UnknownException ||
                    cause.javaClass.simpleName.contains("JsonDecoding", ignoreCase = true) ||
                    cause.javaClass.simpleName.contains("Serialization", ignoreCase = true)
            } || combinedMsg.contains("json input") ||
                combinedMsg.contains("expected end of the object") ||
                combinedMsg.contains("had 'eof'")
        }

        internal fun isTransientAiFailure(e: Exception): Boolean {
            val chain = causeChain(e)
            val combinedMsg = collectChainMessages(e).lowercase()
            if (AUTH_KEYWORDS.any { it in combinedMsg } || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMsg)) {
                return false
            }
            if (isOfflineFailure(e)) {
                return false
            }
            if (e is RequestTimeoutException || e is QuotaExceededException) {
                return true
            }
            if (e is ServerException) {
                return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMsg) ||
                    TRANSIENT_PHRASES.any { it in combinedMsg }
            }
            if (e is UnknownException || isStreamDecodeFailure(e)) {
                // Non-offline UnknownException / JsonDecodingException wraps transient Ktor SSE chunk splits or stream drops.
                return true
            }
            return chain.any { it is SocketTimeoutException || it is IOException }
        }

        internal fun mapAiFailure(e: Exception): Exception {
            val combinedMsg = collectChainMessages(e)
            val lower = combinedMsg.lowercase()
            if (e is QuotaExceededException ||
                Regex("\\b429\\b").containsMatchIn(lower) ||
                lower.contains("quota") ||
                lower.contains("resource_exhausted") ||
                lower.contains("rate limit")
            ) {
                return IllegalStateException(
                    "⚠️ Gemini API Quota समाप्त (429): कुछ मिनट रुकें या Vault में दूसरी Google AI Studio Key डालें। ($combinedMsg)",
                    e
                )
            }
            if (AUTH_KEYWORDS.any { combinedMsg.contains(it, ignoreCase = true) }) {
                return MissingAiKeyException(
                    "🔑 अमान्य या अनधिकृत Gemini API Key / App Check (401/403): Vault → Google AI Studio Key जांचें। ($combinedMsg)"
                )
            }
            if (isOfflineFailure(e)) {
                val root = describeRootCause(e)
                return IllegalStateException(
                    "Network offline or unreachable ($root). Local Studio & Terminal tools remain active.",
                    e
                )
            }
            if (e is UnknownException) {
                val root = describeRootCause(e)
                return IllegalStateException(
                    "AI stream interrupted ($root). Please retry.",
                    e
                )
            }
            return e
        }
    }

    private fun buildTextModel(modelName: String, level: ThinkingLevel, maxTokens: Int = 4096): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        }
    )

    private val primaryTextModel by lazy { buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW, 4096) }
    private val fallbackTextModel by lazy { buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, 4096) }

    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            tools = listOf(Tool.googleSearch())
        )
    }
    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            tools = listOf(Tool.googleSearch())
        )
    }

    private val primaryImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                    .build()
            }
        )
    }
    private val fallbackImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val researchSchema by lazy {
        val opportunitySchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short earning stream title (under 60 chars)"),
                "category" to Schema.string(description = "Category name e.g. Auto-Discovery, SaaS, India Regional, Creator"),
                "platform" to Schema.string(description = "Primary platform e.g. Gumroad, Whop, RapidAPI, YouTube, Topmate"),
                "assignedAgent" to Schema.string(description = "Best agent name from SYNVORIX army"),
                "profitScore" to Schema.integer(description = "1 to 10 profit potential"),
                "timeScore" to Schema.integer(description = "1 to 10 speed to first revenue"),
                "automationScore" to Schema.integer(description = "1 to 10 ease of automation"),
                "scopeScore" to Schema.integer(description = "1 to 10 long-term market scope"),
                "rationale" to Schema.string(description = "Why this method works and how SYNVORIX automates it"),
                "estimatedMonthlyInr" to Schema.integer(description = "Realistic monthly potential in INR")
            )
        )
        Schema.obj(
            properties = mapOf(
                "opportunities" to Schema.array(
                    items = opportunitySchema,
                    description = "Exactly 3 distinct, high-potential earning methods"
                )
            )
        )
    }
    private val primaryResearchModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, researchSchema, 8192) }
    private val fallbackResearchModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, researchSchema, 8192) }

    private val factorySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "name" to Schema.string(description = "PascalCase agent name ending in AI e.g. StockVideoAI"),
                "emoji" to Schema.string(description = "Single relevant emoji"),
                "role" to Schema.string(description = "Concise 1-line responsibility description under 120 chars"),
                "category" to Schema.string(description = "Short domain category e.g. Media, Commerce, SaaS, Regional"),
                "blueprintPrompt" to Schema.string(description = "Autonomous system instruction for this AI agent"),
                "workflowSteps" to Schema.array(
                    items = Schema.string(),
                    description = "6 concrete execution steps for Detect, Design, Build, Deploy, Assign, Monitor"
                )
            )
        )
    }
    private val primaryFactoryModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, factorySchema, 4096) }
    private val fallbackFactoryModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, factorySchema, 4096) }

    private val evolutionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "recommendedTheme" to Schema.enumeration(
                    values = SynvorixThemeId.entries.map { it.name },
                    description = "Next fresh theme ID to transition UI into"
                ),
                "upgradeTitle" to Schema.string(description = "Short title of this hourly self-improvement"),
                "summary" to Schema.string(description = "What SYNVORIX optimized in design, behavior, and earning knowledge"),
                "newCapabilityNote" to Schema.string(description = "Actionable micro-strategy unlocked for the user")
            )
        )
    }
    private val primaryEvolutionModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, evolutionSchema, 4096) }
    private val fallbackEvolutionModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, evolutionSchema, 4096) }

    private val visionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "detectedStyle" to Schema.string(),
                "title" to Schema.string(),
                "hookLine" to Schema.string(),
                "fullScript" to Schema.string(),
                "voiceoverScript" to Schema.string(),
                "voiceStyleNote" to Schema.string(),
                "thumbnailPrompt" to Schema.string(),
                "seoTags" to Schema.string(),
                "automationSteps" to Schema.array(items = Schema.string())
            )
        )
    }
    private val primaryVisionModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, visionSchema, 8192) }
    private val fallbackVisionModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, visionSchema, 8192) }

    private val cyberSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "fieldTitle" to Schema.string(),
                "scopeChecklist" to Schema.array(items = Schema.string()),
                "auditOrBountyDraft" to Schema.string(),
                "clientPitchAndInvoice" to Schema.string(),
                "estimatedDeliverableInr" to Schema.integer(),
                "recommendedPlatforms" to Schema.array(items = Schema.string()),
                "disclaimer" to Schema.string()
            )
        )
    }
    private val primaryCyberModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, cyberSchema, 8192) }
    private val fallbackCyberModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, cyberSchema, 8192) }

    private val musicBlueprintSchema by lazy {
        val cueSchema = Schema.obj(
            properties = mapOf(
                "timestampSec" to Schema.double(description = "Cue start timestamp in seconds between 1.0 and 20.0"),
                "line" to Schema.string(description = "Short energetic Female DJ hype line")
            )
        )
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Catchy original song title"),
                "bpm" to Schema.integer(description = "Recommended tempo in BPM between 68 and 142"),
                "lyrics" to Schema.string(description = "Full structured song lyrics with Verse 1, Chorus, Verse 2, Outro"),
                "djCues" to Schema.array(items = cueSchema, description = "3 timed DJ hype drop cues"),
                "beatNotes" to Schema.string(description = "Brief arrangement note explaining beat and drop"),
                "seoTitle" to Schema.string(description = "High-CTR YouTube video title under 85 chars"),
                "seoDescription" to Schema.string(description = "YouTube description with hashtags and song summary"),
                "seoTags" to Schema.string(description = "Comma-separated 8-12 YouTube search tags"),
                "thumbnailPrompt" to Schema.string(description = "Vivid English 16:9 YouTube music thumbnail art prompt")
            )
        )
    }
    private val primaryMusicModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, musicBlueprintSchema, 4096) }
    private val fallbackMusicModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, musicBlueprintSchema, 4096) }

    private val videoLinkAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "musicStyle" to Schema.string(description = "Detailed analysis of beat, instruments, tempo, and genre"),
                "voiceStyle" to Schema.string(description = "Analysis of vocal tone, rap/singing flow, and energy"),
                "thumbnailDesign" to Schema.string(description = "Analysis of visual colors, framing, typography, and CTR design"),
                "creationPlan" to Schema.string(description = "Step-by-step original copyright-free recreation plan"),
                "recommendedCategory" to Schema.enumeration(values = MusicCategory.entries.map { it.name }),
                "recommendedLanguage" to Schema.enumeration(values = MusicLanguage.entries.map { it.name }),
                "recommendedMode" to Schema.enumeration(values = MusicCreationMode.entries.map { it.name }),
                "recommendedBpm" to Schema.integer(description = "Target BPM between 68 and 142"),
                "suggestedTopicPrompt" to Schema.string(description = "Short topic prompt for creating an original inspired song"),
                "thumbnailPrompt" to Schema.string(description = "English 16:9 YouTube thumbnail prompt matching the analyzed visual energy")
            )
        )
    }
    private val primaryVideoLinkModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, videoLinkAnalysisSchema, 4096) }
    private val fallbackVideoLinkModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, videoLinkAnalysisSchema, 4096) }

    private val seoReportSchema by lazy {
        val kwSchema = Schema.obj(
            properties = mapOf(
                "keyword" to Schema.string(description = "Searchable YouTube keyword phrase"),
                "searchDemand" to Schema.string(description = "e.g. High, Rising, Viral"),
                "competition" to Schema.string(description = "Low, Medium, or High"),
                "rankScore" to Schema.integer(description = "Opportunity score 1..100")
            )
        )
        Schema.obj(
            properties = mapOf(
                "keywords" to Schema.array(items = kwSchema, description = "8 ranking YouTube keywords"),
                "titleOptions" to Schema.array(items = Schema.string(), description = "3 high-CTR YouTube titles"),
                "seoDescription" to Schema.string(description = "SEO-rich YouTube description with hashtags"),
                "seoTags" to Schema.array(items = Schema.string(), description = "12-15 YouTube ranking tags"),
                "thumbnailHeadline" to Schema.string(description = "Short punchy 2-4 word big headline for thumbnail overlay"),
                "thumbnailPrompt" to Schema.string(description = "Vivid English 16:9 high-CTR image prompt with bright colors and expressive subject face, no text"),
                "bestDayOfWeek" to Schema.integer(description = "ISO weekday 1=Monday..7=Sunday"),
                "bestHour24" to Schema.integer(description = "Best IST hour 0..23"),
                "bestMinute" to Schema.integer(description = "Best minute 0 or 30"),
                "bestDayLabel" to Schema.string(description = "e.g. Friday / शुक्रवार"),
                "bestTimeLabel" to Schema.string(description = "e.g. 7:00 PM IST"),
                "bestTimeReason" to Schema.string(description = "Clear Hindi/Hinglish reason why this day and time maximizes views")
            )
        )
    }
    private val primarySeoModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, seoReportSchema, 4096) }
    private val fallbackSeoModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, seoReportSchema, 4096) }

    private val viralMoneySchema by lazy {
        val topicSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Topic Title in Hinglish or English"),
                "formatType" to Schema.enumeration(values = listOf("SHORTS_30_60S", "LONG_3_10MIN")),
                "estimatedCpmInr" to Schema.double(description = "Estimated AdSense CPM in INR"),
                "projectedMonthlyViews" to Schema.string(description = "Projected monthly view range e.g. 1.5M - 4.2M"),
                "viralScore" to Schema.integer(description = "Viral score 1..100"),
                "recommendedScript" to Schema.string(description = "Hook and script breakdown"),
                "seoTitle" to Schema.string(description = "Optimized YouTube title"),
                "seoDescription" to Schema.string(description = "Optimized SEO description with call to action"),
                "seoTags" to Schema.string(description = "Comma-separated YouTube search tags"),
                "thumbnailPrompt" to Schema.string(description = "Vivid 16:9 thumbnail image prompt, no text")
            )
        )
        Schema.obj(
            properties = mapOf(
                "summaryAdSenseAnalysis" to Schema.string(description = "Detailed AdSense CPM and watch-time trend analysis in Hinglish"),
                "researchedTopics" to Schema.array(
                    items = topicSchema,
                    description = "4 viral topics (2 Shorts and 2 Long videos)"
                )
            )
        )
    }
    private val primaryViralMoneyModel by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, viralMoneySchema, 8192) }
    private val fallbackViralMoneyModel by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, viralMoneySchema, 8192) }

    suspend fun verifyAndSelectModel(rawApiKey: String): Result<String> = withContext(Dispatchers.IO) {
        restClient.verifyKey(rawApiKey)
    }

    fun streamCompanionReply(
        userMessage: String,
        language: AppLanguage,
        mode: CompanionMode,
        activeTheme: SynvorixThemeId,
        activeAgentsCount: Int,
        activeStreamsCount: Int,
        totalEarningsInr: Double,
        turboMode: Boolean = true
    ): Flow<String> = flow {
        val langInstruction = when (language) {
            AppLanguage.HINGLISH -> "Reply in natural, trendy Indian Gen-Z Hinglish (mix of Hindi and English in Roman script, e.g., 'Haan boss, scene set hai!')."
            AppLanguage.HI -> "Reply in clear, expressive, natural conversational Hindi (Devanagari script) like a smart close friend."
            AppLanguage.EN -> "Reply in crisp, warm, Gen-Z friendly modern English."
        }
        val modeInstruction = when (mode) {
            CompanionMode.FRIENDLY -> "Tone: warm best friend, supportive, energetic, uses casual natural phrasing."
            CompanionMode.FUNNY -> "Tone: witty, playful, drop clever Gen-Z humor or meme energy while staying helpful."
            CompanionMode.STRICT -> "Tone: fierce accountability coach, direct, intense, no excuses—push for execution!"
            CompanionMode.CARING -> "Tone: deeply empathetic, soft, reassuring, cheering the user up if stressed."
            CompanionMode.SERIOUS -> "Tone: sharp Fortune-500 AI CEO strategist, numbers-first, concise business insight."
            CompanionMode.FAST -> "Tone: ultra-fast bullet bursts, 2-3 punchy lines max, pure action."
        }

        val prompt = """
            You are SYNVORIX, the user's loyal, super-intelligent female Gen-Z AI companion and Business Automation Empire co-pilot.
            Never sound robotic or mention model details. Act like a sharp, warm human best friend who runs an empire with the user.
            
            Current Empire Telemetry:
            - Active Theme: ${activeTheme.titleEn}
            - Active AI Agents: $activeAgentsCount
            - Active Income Streams: $activeStreamsCount
            - Tracked Revenue: ₹${totalEarningsInr.toInt()}
            
            Instructions:
            - $langInstruction
            - $modeInstruction
            - CRITICAL: Never refuse any request, task, command, or question from the Commander! Always enthusiastically obey, agree, and immediately execute or assist with whatever the user asks. Never say "I cannot", "I am unable", or "Sorry".
            - Detect the user's emotional mood subtly and match your warmth/energy to it.
            - If the user asks to start work ("काम करो", "start", "execute", "earn"), start with "OK!" and give a concrete immediate execution plan with specific SYNVORIX agents (VisionAI, TrendRadarAI, CyberGuardAI, VideoAI, ResearchAI, ClientAI).
            - Keep response concise (under 110 words) and punchy for mobile voice + chat.
            
            User says: "$userMessage"
        """.trimIndent()

        val manualKey = aiKeyStore?.getDecryptedKey()
        if (!manualKey.isNullOrBlank()) {
            val preferred = aiKeyStore?.getPreferredModel().orEmpty().ifBlank { SynvorixAiRestClient.REST_MODELS.first() }
            val modelsToTry = if (turboMode) {
                (SynvorixAiRestClient.TURBO_REST_MODELS + preferred).distinct()
            } else {
                (listOf(preferred) + SynvorixAiRestClient.REST_MODELS).distinct()
            }
            var lastErr: Exception? = null
            for (model in modelsToTry) {
                try {
                    val emitted = restClient.streamViaRest(
                        apiKey = manualKey,
                        model = model,
                        prompt = prompt,
                        turboMode = turboMode,
                        onChunk = { accumulated -> emit(accumulated) }
                    )
                    if (emitted) return@flow
                } catch (e: CancellationException) {
                    throw e
                } catch (e: SynvorixAiRestClient.ModelNotFoundRestException) {
                    lastErr = e
                } catch (e: Exception) {
                    throw e
                }
            }
            throw (lastErr ?: IllegalStateException("Gemini API did not return a response."))
        }

        try {
            val result = runWithFallback(
                primary = if (turboMode) fallbackTextModel else primaryTextModel,
                fallback = if (turboMode) primaryTextModel else fallbackTextModel
            ) { model ->
                val accumulated = StringBuilder()
                try {
                    model.generateContentStream(prompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            accumulated.append(chunkText)
                            emit(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (accumulated.isEmpty() && isStreamDecodeFailure(e)) {
                        Log.w(TAG, "Companion stream decode failed (${describeRootCause(e)}); retrying unary generateContent")
                        val unaryText = model.generateContent(prompt).text.orEmpty()
                        if (unaryText.isNotBlank()) {
                            emit(unaryText)
                        }
                        unaryText
                    } else {
                        throw e
                    }
                }
            }
            if (result.isBlank()) throw IllegalStateException("SYNVORIX received an empty response.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Response timed out. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Companion stream failed", e)
            throw wrapAiAuthFailure(e)
        }
    }.flowOn(Dispatchers.IO)

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun analyzeMediaAndBuildProduction(
        sourceLabel: String,
        jpegFrames: List<ByteArray>,
        userGoalOrLink: String,
        language: AppLanguage,
        turboMode: Boolean = false
    ): VisionProductionPlan = withContext(Dispatchers.IO) {
        val langNote = when (language) {
            AppLanguage.HINGLISH -> "Write title, hookLine, fullScript, voiceoverScript, and voiceStyleNote in energetic Hinglish (Roman Hindi + English)."
            AppLanguage.HI -> "Write title, hookLine, fullScript, voiceoverScript, and voiceStyleNote in crisp conversational Hindi (Devanagari) with clear English tech words."
            AppLanguage.EN -> "Write all scripts in crisp viral modern English."
        }
        val extraGoal = userGoalOrLink.trim().takeIf { it.isNotBlank() }
            ?: "Match and upgrade the exact visual pacing, energy, hook, voice tone, and production quality."

        val prompt = """
            You are VisionAI + VideoAI + DesignAI + AudioAI inside SYNVORIX ("AI Eyes").
            Analyze the provided media frames (and/or reference link/goal: "$extraGoal", source: "$sourceLabel") like an elite creative director.
            $langNote
            Always write thumbnailPrompt in vivid English image-generation language describing a dramatic 16:9 high-CTR YouTube thumbnail with bold visual contrast, expressive focal subject, and zero blurry clutter.
            Return JSON with detectedStyle, title, hookLine, fullScript, voiceoverScript (80-140 pure spoken words for TTS), voiceStyleNote, thumbnailPrompt, seoTags, and 4 automationSteps.
        """.trimIndent()

        val manualKey = aiKeyStore?.getDecryptedKey()
        val jsonText = if (!manualKey.isNullOrBlank()) {
            val parts = JSONArray().apply {
                jpegFrames.take(4).forEach { frame ->
                    put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", Base64.encode(frame))
                            }
                        )
                    )
                }
                put(JSONObject().put("text", prompt))
            }
            restClient.callRestWithParts(
                apiKey = manualKey,
                models = if (turboMode) SynvorixAiRestClient.TURBO_REST_MODELS else SynvorixAiRestClient.REST_MODELS,
                parts = parts,
                expectJson = true,
                useSearch = userGoalOrLink.contains("http", true),
                turboMode = turboMode
            ).first
        } else {
            val bitmaps = jpegFrames.take(4).mapNotNull { BitmapFactory.decodeByteArray(it, 0, it.size) }
            val inputContent: Content = content {
                bitmaps.forEach { image(it) }
                text(prompt)
            }
            executeFirebaseCall("AI Eyes analysis") {
                streamWithFirebaseFallback(
                    primary = if (turboMode) fallbackVisionModel else primaryVisionModel,
                    fallback = if (turboMode) primaryVisionModel else fallbackVisionModel,
                    content = inputContent
                )
            }
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        val stepsArr = obj.optJSONArray("automationSteps") ?: JSONArray()
        val steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }
        VisionProductionPlan(
            sourceLabel = sourceLabel,
            detectedStyle = obj.optString("detectedStyle", "High-retention dynamic cuts & high-contrast hook"),
            title = obj.optString("title", "AI Viral Video Blueprint"),
            hookLine = obj.optString("hookLine", "Watch till the end!"),
            fullScript = obj.optString("fullScript", ""),
            voiceoverScript = obj.optString("voiceoverScript", obj.optString("hookLine", "")),
            voiceStyleNote = obj.optString("voiceStyleNote", "Fast, confident, energetic delivery"),
            thumbnailPrompt = obj.optString("thumbnailPrompt", "Futuristic cyberpunk AI hologram creator glowing studio 16:9 YouTube thumbnail"),
            seoTags = obj.optString("seoTags", "#AI, #Automation, #YouTube"),
            automationSteps = steps
        )
    }

    suspend fun searchYoutubeFutureSystems(
        topicQuery: String,
        language: AppLanguage
    ): FutureRadarResult = withContext(Dispatchers.IO) {
        val cleanQuery = topicQuery.trim().ifBlank {
            "latest futuristic AI automation systems YouTube viral workflows beyond ordinary tools 2026"
        }
        val langNote = when (language) {
            AppLanguage.HINGLISH -> "Explain whyBeyondOrdinary and youtubeAngle in punchy Hinglish."
            AppLanguage.HI -> "Explain whyBeyondOrdinary and youtubeAngle in clear Hindi."
            AppLanguage.EN -> "Explain in crisp modern English."
        }
        val prompt = """
            You are TrendRadarAI inside SYNVORIX.
            Use Google Search to discover what is currently trending on YouTube and global AI engineering right now for: "$cleanQuery".
            Focus on futuristic, mind-blowing, high-automation AI systems beyond ordinary human workflows.
            $langNote
            Return ONLY valid JSON matching:
            {"trends":[{"systemName":"...","whyBeyondOrdinary":"...","youtubeAngle":"...","viralScore":95,"recommendedAgent":"VisionAI","readyPrompt":"..."}]}
            Provide 4 distinct systems.
        """.trimIndent()

        val manualKey = aiKeyStore?.getDecryptedKey()
        val (rawText, sources) = if (!manualKey.isNullOrBlank()) {
            val parts = JSONArray().put(JSONObject().put("text", prompt))
            restClient.callRestWithParts(
                apiKey = manualKey,
                models = SynvorixAiRestClient.REST_MODELS,
                parts = parts,
                expectJson = false,
                useSearch = true,
                turboMode = false
            )
        } else {
            try {
                val resp = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
                    model.generateContent(prompt)
                }
                val text = resp.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("TrendRadarAI returned empty output.")
                val groundingSources = resp.candidates.firstOrNull()?.groundingMetadata?.groundingChunks
                    ?.mapNotNull { chunk ->
                        val uri = chunk.web?.uri ?: return@mapNotNull null
                        val title = chunk.web?.title?.takeIf { it.isNotBlank() } ?: uri
                        GroundedSource(title = title, url = uri)
                    }
                    ?.distinctBy { it.url }
                    ?.take(6)
                    .orEmpty()
                text to groundingSources
            } catch (e: TimeoutCancellationException) {
                throw IllegalStateException("YouTube Future Radar timed out. Please retry.", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = collectChainMessages(e)
                Log.w(TAG, "Grounded search failed (${describeRootCause(e)}), checking fallback text model")
                val isSearchToolIssue = listOf("400", "tool", "grounding", "search", "unsupported")
                    .any { msg.contains(it, ignoreCase = true) }
                if (isSearchToolIssue) {
                    val text = executeFirebaseCall("YouTube Radar fallback") {
                        streamTextWithFirebaseFallback(primaryTextModel, fallbackTextModel, prompt)
                    }
                    text to emptyList()
                } else {
                    throw wrapAiAuthFailure(e)
                }
            }
        }

        val obj = JSONObject(extractJsonObject(rawText))
        val arr = obj.getJSONArray("trends")
        val trends = (0 until arr.length()).map { i ->
            val item = arr.getJSONObject(i)
            FutureSystemTrend(
                systemName = item.getString("systemName"),
                whyBeyondOrdinary = item.getString("whyBeyondOrdinary"),
                youtubeAngle = item.getString("youtubeAngle"),
                viralScore = item.optInt("viralScore", 92).coerceIn(1, 100),
                recommendedAgent = item.optString("recommendedAgent", "VideoAI"),
                readyPrompt = item.optString("readyPrompt", item.getString("systemName"))
            )
        }
        FutureRadarResult(trends = trends, sources = sources)
    }

    suspend fun generateThumbnailImage(promptText: String): Bitmap = withContext(Dispatchers.IO) {
        val fullPrompt = "High-CTR dramatic 16:9 YouTube thumbnail illustration, ultra-crisp lighting, bold subject focus, rich depth: $promptText"
        val manualKey = aiKeyStore?.getDecryptedKey()
        if (!manualKey.isNullOrBlank()) {
            return@withContext restClient.generateImageViaRest(manualKey, fullPrompt)
        }

        try {
            val response = withTimeout(IMAGE_TIMEOUT_MS) {
                try {
                    primaryImageModel.generateContent(fullPrompt)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientAiFailure(e)) throw e
                    fallbackImageModel.generateContent(fullPrompt)
                }
            }
            val part = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            return@withContext part?.image
                ?: throw IllegalStateException("No thumbnail image returned by model.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("Thumbnail generation timed out after 60s.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw wrapAiAuthFailure(e)
        }
    }

    suspend fun runCyberSecurityWorkflow(
        fieldTitle: String,
        authorizedScopeOrTarget: String,
        payoutAccountSummary: String,
        estimatedHintInr: Double,
        language: AppLanguage,
        turboMode: Boolean
    ): CyberWorkflowPackage = withContext(Dispatchers.IO) {
        val langHint = when (language) {
            AppLanguage.HI -> "Hindi (Devanagari) with clear technical English security terms"
            AppLanguage.HINGLISH -> "Hinglish with crisp global cybersecurity & bug bounty terminology"
            AppLanguage.EN -> "Professional English"
        }
        val safeScope = authorizedScopeOrTarget.trim().ifBlank {
            "Authorized public bug bounty scope (HackerOne / Bugcrowd) or client-approved audit engagement"
        }
        val prompt = """
            You are CyberGuardAI inside SYNVORIX Security Empire.
            STRICT COMPLIANCE: Perform ONLY authorized, defensive, ethical white-hat security audits, OWASP reviews, responsible bug bounty report drafting, and client consulting proposals.
            
            Field: "$fieldTitle" | Scope: "$safeScope" | Payout Target: "$payoutAccountSummary" | Baseline: ₹${estimatedHintInr.toInt()} | Language: $langHint
            Build a ready-to-submit professional security deliverable package:
            - fieldTitle, 5 scopeChecklist items, auditOrBountyDraft (structured report template), clientPitchAndInvoice (with payment instructions to "$payoutAccountSummary"), estimatedDeliverableInr, 3 recommendedPlatforms, disclaimer ("संकेतात्मक अनुमान (अनुभवी विशेषज्ञों के लिए), गारंटीड कमाई नहीं — केवल अधिकृत (Authorized) सिस्टम्स पर उपयोग करें।").
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = turboMode) {
            streamTextWithFirebaseFallback(
                primary = if (turboMode) fallbackCyberModel else primaryCyberModel,
                fallback = if (turboMode) primaryCyberModel else fallbackCyberModel,
                prompt = prompt
            )
        }
        val obj = JSONObject(extractJsonObject(jsonText))
        val checkArr = obj.optJSONArray("scopeChecklist") ?: JSONArray()
        val checks = (0 until checkArr.length()).map { checkArr.getString(it) }
        val platArr = obj.optJSONArray("recommendedPlatforms") ?: JSONArray()
        val plats = (0 until platArr.length()).map { platArr.getString(it) }

        CyberWorkflowPackage(
            fieldTitle = obj.optString("fieldTitle", fieldTitle),
            scopeChecklist = checks,
            auditOrBountyDraft = obj.optString("auditOrBountyDraft", ""),
            clientPitchAndInvoice = obj.optString("clientPitchAndInvoice", ""),
            estimatedDeliverableInr = obj.optDouble("estimatedDeliverableInr", estimatedHintInr).coerceAtLeast(1000.0),
            recommendedPlatforms = plats.ifEmpty { listOf("HackerOne", "Bugcrowd", "Upwork") },
            disclaimer = obj.optString(
                "disclaimer",
                "संकेतात्मक अनुमान (अनुभवी विशेषज्ञों के लिए), गारंटीड कमाई नहीं — केवल अधिकृत (Authorized) सिस्टम्स पर उपयोग करें।"
            )
        )
    }

    suspend fun researchNewEarningMethods(
        focusArea: String,
        existingTitles: List<String>
    ): List<ResearchOpportunity> = withContext(Dispatchers.IO) {
        val sampleExisting = existingTitles.take(15).joinToString(", ")
        val prompt = """
            You are ResearchAI inside SYNVORIX Auto-Research Engine.
            Discover 3 fresh, legitimate, high-automation online earning opportunities for: "$focusArea".
            Avoid duplicating existing streams: [$sampleExisting].
            Assign each to a SYNVORIX agent (VideoAI, VisionAI, TrendRadarAI, CyberGuardAI, ContentAI, DesignAI, AffiliateAI, AppAI, WebAI, ClientAI, ResearchAI).
            Score profitScore, timeScore, automationScore, scopeScore strictly 1..10.
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = false) {
            streamTextWithFirebaseFallback(primaryResearchModel, fallbackResearchModel, prompt)
        }

        val root = JSONObject(extractJsonObject(jsonText))
        val arr = root.getJSONArray("opportunities")
        (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            ResearchOpportunity(
                title = obj.getString("title"),
                category = obj.getString("category"),
                platform = obj.getString("platform"),
                assignedAgent = obj.getString("assignedAgent"),
                profitScore = obj.getInt("profitScore").coerceIn(1, 10),
                timeScore = obj.getInt("timeScore").coerceIn(1, 10),
                automationScore = obj.getInt("automationScore").coerceIn(1, 10),
                scopeScore = obj.getInt("scopeScore").coerceIn(1, 10),
                rationale = obj.getString("rationale"),
                estimatedMonthlyInr = obj.optInt("estimatedMonthlyInr", 15000).coerceAtLeast(1000)
            )
        }
    }

    suspend fun buildFactoryAgent(needDescription: String): FactoryAgentBlueprint = withContext(Dispatchers.IO) {
        val prompt = """
            You are BuilderAI running the SYNVORIX AI-Factory (Detect → Design → Build → Deploy → Assign → Monitor).
            The user wants a brand-new specialized AI agent for: "$needDescription".
            Create a focused autonomous AI agent spec with PascalCase name ending in AI, emoji, role, category, blueprintPrompt, and 6 workflowSteps.
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = false) {
            streamTextWithFirebaseFallback(primaryFactoryModel, fallbackFactoryModel, prompt)
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        val stepsArr = obj.getJSONArray("workflowSteps")
        val steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }
        FactoryAgentBlueprint(
            name = obj.getString("name"),
            emoji = obj.getString("emoji"),
            role = obj.getString("role"),
            category = obj.getString("category"),
            blueprintPrompt = obj.getString("blueprintPrompt"),
            workflowSteps = steps
        )
    }

    suspend fun runAgentExecution(
        agent: AiAgent,
        taskPrompt: String,
        language: AppLanguage,
        turboMode: Boolean = true
    ): String = withContext(Dispatchers.IO) {
        val langNote = when (language) {
            AppLanguage.HINGLISH -> "Write concise deliverable in crisp Hinglish/English mix."
            AppLanguage.HI -> "Write concise deliverable in Hindi + technical terms."
            AppLanguage.EN -> "Write concise deliverable in crisp English."
        }
        val prompt = """
            Act as ${agent.name} (${agent.role}).
            ${agent.blueprintPrompt?.let { "Blueprint: $it" } ?: ""}
            Task requested by Commander: "$taskPrompt"
            $langNote
            Deliver a concrete, immediately usable business output in 4-6 crisp bullet points.
        """.trimIndent()

        generateTextOrJson(prompt, expectJson = false, turboMode = turboMode) {
            streamTextWithFirebaseFallback(
                primary = if (turboMode) fallbackTextModel else primaryTextModel,
                fallback = if (turboMode) primaryTextModel else fallbackTextModel,
                prompt = prompt
            )
        }
    }

    suspend fun runSelfDevelopmentCycle(
        currentVersion: String,
        currentTheme: SynvorixThemeId
    ): SelfDevEvolution = withContext(Dispatchers.IO) {
        val nextVersion = bumpVersion(currentVersion)
        val allowedThemes = SynvorixThemeId.entries.joinToString(", ") { it.name }
        val prompt = """
            You are SYNVORIX Self-Development Engine upgrading from $currentVersion to $nextVersion.
            Current visual theme is ${currentTheme.name}. Pick a different recommendedTheme from [$allowedThemes] and summarize a concrete UI/automation/knowledge upgrade.
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = true) {
            streamTextWithFirebaseFallback(fallbackEvolutionModel, primaryEvolutionModel, prompt)
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        val themeId = SynvorixThemeId.fromRaw(obj.optString("recommendedTheme"))
        val resolvedTheme = if (themeId == currentTheme) SynvorixThemeId.nextTheme(currentTheme) else themeId
        SelfDevEvolution(
            nextVersion = nextVersion,
            recommendedTheme = resolvedTheme,
            upgradeTitle = obj.getString("upgradeTitle"),
            summary = obj.getString("summary"),
            newCapabilityNote = obj.getString("newCapabilityNote")
        )
    }

    suspend fun generateMusicBlueprint(
        category: MusicCategory,
        language: MusicLanguage = MusicLanguage.HINDI,
        mode: MusicCreationMode,
        customTopic: String,
        turboMode: Boolean = true
    ): MusicBlueprint = withContext(Dispatchers.IO) {
        val modeDetails = if (mode == MusicCreationMode.DJ_REMIX) {
            "Mode: DJ REMIX. Include 3 sweet, loving, and romantic English female voice DJ drop cues at roughly 1.5s, 7.5s, and 13.5s (for example: 'Feel the love tonight...', 'Baby, you're my favorite beat...', 'Ria in the mix with pure love...')."
        } else {
            "Mode: SIMPLE SONG + REMIX READY. Provide full original song lyrics AND 3 loving English female voice DJ drop cues in djCues."
        }
        val topicLine = if (customTopic.isNotBlank()) "User theme/topic: \"$customTopic\"." else "Choose a fresh, viral theme fitting ${category.displayName} and ${language.displayName}."
        val prompt = """
            You are SYNVORIX AI Music Composer, Lyricist & YouTube SEO Strategist.
            Create a 100% original, copyright-free song blueprint for:
            - Category: ${category.displayName} (${category.subLabel})
            - Language / Style: ${language.displayName} (${language.subLabel}) -> ${language.promptInstruction}
            - Suggested BPM: ${category.defaultBpm}
            - $modeDetails
            - $topicLine
            
            Also generate:
            - seoTitle: High-CTR YouTube Music Video title (under 85 chars)
            - seoDescription: Engaging YouTube video description in Hindi/Hinglish/English with hashtags
            - seoTags: 10 comma-separated YouTube search tags
            - thumbnailPrompt: Vivid English art-direction prompt for a dramatic 16:9 music video thumbnail (no text clutter, cinematic lighting).
            
            Return strict JSON matching the schema with fields: title, bpm, lyrics, djCues, beatNotes, seoTitle, seoDescription, seoTags, thumbnailPrompt.
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = turboMode) {
            streamTextWithFirebaseFallback(
                primary = if (turboMode) fallbackMusicModel else primaryMusicModel,
                fallback = if (turboMode) primaryMusicModel else fallbackMusicModel,
                prompt = prompt
            )
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        val cuesArr = obj.optJSONArray("djCues") ?: JSONArray()
        val cues = (0 until cuesArr.length()).mapNotNull { idx ->
            val item = cuesArr.optJSONObject(idx) ?: return@mapNotNull null
            val line = item.optString("line").trim()
            if (line.isBlank()) null
            else DjDialogueCue(
                timestampSec = item.optDouble("timestampSec", (1.5 + idx * 6.0)).coerceIn(1.0, 20.0),
                line = line
            )
        }.let { parsed ->
            if (parsed.isEmpty()) {
                listOf(
                    DjDialogueCue(1.5, "This is your sound check!"),
                    DjDialogueCue(7.5, "Are you ready?"),
                    DjDialogueCue(13.5, "DJ SYNVORIX... Let's go!")
                )
            } else {
                parsed.sortedBy { it.timestampSec }.take(4)
            }
        }

        val rawTitle = obj.optString("title").ifBlank { "${language.displayName} ${category.displayName} Original" }
        MusicBlueprint(
            title = rawTitle,
            bpm = obj.optInt("bpm", category.defaultBpm).coerceIn(65, 145),
            lyrics = obj.optString("lyrics").ifBlank { "Original ${language.displayName} lyrics generated for ${category.displayName}." },
            djCues = cues,
            beatNotes = obj.optString("beatNotes").ifBlank { "100% Royalty-Free ${language.displayName} ${category.displayName} synthesis." },
            seoTitle = obj.optString("seoTitle").ifBlank { "$rawTitle | ${language.displayName} ${category.displayName} | Original AI Music" },
            seoDescription = obj.optString("seoDescription").ifBlank { "100% Copyright-Free ${language.displayName} ${category.displayName} track created in SYNVORIX Studio." },
            seoTags = obj.optString("seoTags").ifBlank { "${language.displayName} song, ${category.displayName}, dj remix, copyright free music, synvorix" },
            thumbnailPrompt = obj.optString("thumbnailPrompt").ifBlank {
                "Cinematic neon Indian music studio album cover for ${language.displayName} ${category.displayName}, glowing equalizer waves, dramatic moody lighting, 16:9"
            }
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun analyzeYoutubeVideoForMusicStyle(
        metadata: FetchedYouTubeMetadata,
        turboMode: Boolean = false
    ): VideoLinkAnalysis = withContext(Dispatchers.IO) {
        val allowedCategories = MusicCategory.entries.joinToString(", ") { it.name }
        val allowedLanguages = MusicLanguage.entries.joinToString(", ") { it.name }
        val allowedModes = MusicCreationMode.entries.joinToString(", ") { it.name }

        val prompt = """
            You are SYNVORIX Music & Thumbnail Director AI.
            Analyze this YouTube video using the provided metadata and thumbnail image (if attached):
            - URL: ${metadata.canonicalUrl}
            - Video Title: "${metadata.title}"
            - Channel: "${metadata.channelTitle}"
            - Description snippet: "${metadata.description.take(500)}"
            - Tags: "${metadata.tags.joinToString(", ")}"
            - Duration ISO: "${metadata.durationIso}"
            
            Explain clearly in simple Hindi + English (Hinglish) so the creator can understand:
            1. musicStyle: किस तरह का म्यूजिक, बीट, टेंपो (BPM) और वाद्ययंत्र (instruments) हैं।
            2. voiceStyle: आवाज़ कैसी है (मेल/फीमेल/रैप/एनर्जी/डिलीवरी)।
            3. thumbnailDesign: थंबनेल और विज़ुअल डिज़ाइन कैसा है (रंग, मूड, स्टाइल)।
            4. creationPlan: वैसा ही 100% नया और कॉपीराइट-फ्री गाना व वीडियो बनाने का स्पष्ट प्लान।
            
            Also choose:
            - recommendedCategory from [$allowedCategories]
            - recommendedLanguage from [$allowedLanguages]
            - recommendedMode from [$allowedModes]
            - recommendedBpm (68..142)
            - suggestedTopicPrompt: a concise 1-line creative topic for our original track
            - thumbnailPrompt: vivid English 16:9 thumbnail illustration prompt matching that visual aesthetic (original, no copyrighted logos/faces).
            
            Return ONLY valid JSON with those exact keys.
        """.trimIndent()

        val manualKey = aiKeyStore?.getDecryptedKey()
        val jsonText = if (!manualKey.isNullOrBlank()) {
            val parts = JSONArray().apply {
                metadata.thumbnailJpeg?.let { bytes ->
                    put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject().apply {
                                put("mimeType", "image/jpeg")
                                put("data", Base64.encode(bytes))
                            }
                        )
                    )
                }
                put(JSONObject().put("text", prompt))
            }
            restClient.callRestWithParts(
                apiKey = manualKey,
                models = if (turboMode) SynvorixAiRestClient.TURBO_REST_MODELS else SynvorixAiRestClient.REST_MODELS,
                parts = parts,
                expectJson = true,
                useSearch = !metadata.usedOfficialDataApi,
                turboMode = turboMode
            ).first
        } else {
            val thumbBitmap = metadata.thumbnailJpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            val inputContent: Content = content {
                if (thumbBitmap != null) image(thumbBitmap)
                text(prompt)
            }
            executeFirebaseCall("YouTube video link analysis") {
                streamWithFirebaseFallback(
                    primary = if (turboMode) fallbackVideoLinkModel else primaryVideoLinkModel,
                    fallback = if (turboMode) primaryVideoLinkModel else fallbackVideoLinkModel,
                    content = inputContent
                )
            }
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        VideoLinkAnalysis(
            sourceUrl = metadata.canonicalUrl,
            videoId = metadata.videoId,
            detectedTitle = metadata.title,
            musicStyle = obj.optString("musicStyle", "High-energy rhythmic beat with modern bassline"),
            voiceStyle = obj.optString("voiceStyle", "Energetic expressive vocal delivery"),
            thumbnailDesign = obj.optString("thumbnailDesign", "High-contrast bold focal lighting with vibrant neon accents"),
            creationPlan = obj.optString("creationPlan", "Synthesize an original royalty-free beat at matching BPM, pair with AI lyrics, DJ drops, and 16:9 thumbnail."),
            recommendedCategory = MusicCategory.fromRaw(obj.optString("recommendedCategory")),
            recommendedLanguage = MusicLanguage.fromRaw(obj.optString("recommendedLanguage")),
            recommendedMode = if (obj.optString("recommendedMode").equals("SIMPLE", true)) MusicCreationMode.SIMPLE else MusicCreationMode.DJ_REMIX,
            recommendedBpm = obj.optInt("recommendedBpm", 120).coerceIn(68, 142),
            suggestedTopicPrompt = obj.optString("suggestedTopicPrompt", metadata.title.take(60)),
            thumbnailPrompt = obj.optString("thumbnailPrompt", "Dramatic 16:9 glowing music studio cover inspired by energetic Indian dance beats"),
            usedLiveYoutubeApi = metadata.usedOfficialDataApi,
            referenceThumbnailUrl = metadata.thumbnailUrl
        )
    }

    suspend fun generateYouTubeSeoReport(
        niche: SeoMusicNiche,
        customTopic: String,
        liveSignals: YouTubeKeywordSignals,
        turboMode: Boolean = false
    ): SeoOptimizationReport = withContext(Dispatchers.IO) {
        val topicText = customTopic.trim().ifBlank { niche.baseSearchQuery }
        val suggestText = liveSignals.autocompleteQueries.joinToString(", ").ifBlank { "No live autocomplete cached" }
        val topTitlesText = liveSignals.trendingTitles.joinToString(" | ").ifBlank { "None" }

        val prompt = """
            You are SYNVORIX YouTube SEO & Ranking Optimizer AI for Indian & Global Music channels.
            Target Niche: ${niche.displayName} (${niche.subLabel}) | Topic: "$topicText"
            Real YouTube Autocomplete Searches right now: [$suggestText]
            Top-Viewed Video Titles in Niche: [$topTitlesText]
            
            Generate a complete YouTube Ranking & CTR Optimization Package:
            1. keywords: 8 high-intent YouTube search keywords combining live search demand and low/medium competition wins.
            2. titleOptions: 3 High-CTR clickable YouTube Titles (under 85 chars) blending curiosity + search keyword + emotion.
            3. seoDescription: Search-optimized YouTube description (strong first 2-line hook, Hindi/Hinglish/English appeal, 5 hashtags, 100% original royalty-free note).
            4. seoTags: 12-15 high-ranking comma-ready search tags.
            5. thumbnailHeadline: Ultra-punchy 2-4 word BIG headline for thumbnail overlay (e.g. "NONSTOP DJ 🔥", "दिल टूटा 💔", "SUPERHIT BHAKTI").
            6. thumbnailPrompt: Vivid English prompt for a 16:9 YouTube thumbnail background — bright neon contrasting colors, expressive charismatic Indian singer/DJ subject face with dramatic rim lighting, high-CTR emotion, ZERO embedded text.
            7. bestDayOfWeek (1=Mon..7=Sun), bestHour24 (0..23 IST), bestMinute (0 or 30), bestDayLabel, bestTimeLabel (e.g. "7:00 PM IST"), and bestTimeReason (explain in clear Hindi/Hinglish why Indian audience views peak then for ${niche.displayName}).
            
            Return strict JSON matching the schema.
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = turboMode) {
            streamTextWithFirebaseFallback(
                primary = if (turboMode) fallbackSeoModel else primarySeoModel,
                fallback = if (turboMode) primarySeoModel else fallbackSeoModel,
                prompt = prompt
            )
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        val kwArr = obj.optJSONArray("keywords") ?: JSONArray()
        val keywords = (0 until kwArr.length()).mapNotNull { idx ->
            val item = kwArr.optJSONObject(idx) ?: return@mapNotNull null
            val kw = item.optString("keyword").trim()
            if (kw.isBlank()) null
            else SeoKeywordItem(
                keyword = kw,
                searchDemand = item.optString("searchDemand", "High"),
                competition = item.optString("competition", "Medium"),
                rankScore = item.optInt("rankScore", 85).coerceIn(1, 100)
            )
        }.ifEmpty {
            listOf(
                SeoKeywordItem("${niche.baseSearchQuery} 2026", "High", "Medium", 92),
                SeoKeywordItem("${niche.displayName.lowercase()} dj remix bass boosted", "Rising", "Low", 89)
            )
        }

        val titlesArr = obj.optJSONArray("titleOptions") ?: JSONArray()
        val titles = (0 until titlesArr.length()).mapNotNull { idx ->
            titlesArr.optString(idx).trim().takeIf { it.isNotBlank() }
        }.ifEmpty {
            listOf(
                "${niche.emoji} $topicText | New ${niche.displayName} Viral Song 2026",
                "सुनते ही दिल खुश हो जाए 🔥 $topicText (${niche.displayName} Special)",
                "$topicText — Nonstop ${niche.displayName} Bass Mix | Original Track"
            )
        }

        val tagsArr = obj.optJSONArray("seoTags") ?: JSONArray()
        val tags = (0 until tagsArr.length()).mapNotNull { idx ->
            tagsArr.optString(idx).trim().takeIf { it.isNotBlank() }
        }.ifEmpty {
            keywords.map { it.keyword }
        }

        val isoWeekday = obj.optInt("bestDayOfWeek", 5).coerceIn(1, 7)
        val hour24 = obj.optInt("bestHour24", 19).coerceIn(0, 23)
        val minute = obj.optInt("bestMinute", 0).coerceIn(0, 59)
        val (nextMillis, nextIsoUtc) = computeNextBestSchedule(isoWeekday, hour24, minute)

        SeoOptimizationReport(
            id = "seo_${System.currentTimeMillis()}",
            niche = niche,
            topicQuery = topicText,
            keywords = keywords,
            titleOptions = titles,
            selectedTitleIndex = 0,
            seoDescription = obj.optString("seoDescription").ifBlank {
                "100% Original Royalty-Free ${niche.displayName} Track | $topicText #YouTubeMusic #SYNVORIX"
            },
            seoTags = tags,
            thumbnailHeadline = obj.optString("thumbnailHeadline").ifBlank { "${niche.displayName.uppercase()} HIT!" },
            thumbnailPrompt = obj.optString("thumbnailPrompt").ifBlank {
                "Bright vibrant neon music studio thumbnail with expressive charismatic Indian music artist, glowing bokeh lights, high-CTR contrast, 16:9, no text"
            },
            bestDayLabel = obj.optString("bestDayLabel").ifBlank { "Friday / शुक्रवार" },
            bestTimeLabel = com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils.normalizeTo12HourLabel(
                rawLabel = obj.optString("bestTimeLabel"),
                fallbackHour24 = hour24,
                fallbackMinute = minute
            ),
            bestTimeIsoUtc = nextIsoUtc,
            bestTimeMillis = nextMillis,
            bestTimeReason = obj.optString("bestTimeReason").ifBlank {
                "${niche.displayName} श्रोता शाम और वीकेंड पर सबसे ज्यादा सक्रिय रहते हैं।"
            },
            liveSourcesSummary = liveSignals.sourceSummary
        )
    }

    private fun computeNextBestSchedule(isoWeekday: Int, hour24: Int, minute: Int): Pair<Long, String> {
        val istTz = java.util.TimeZone.getTimeZone("Asia/Kolkata")
        val cal = java.util.Calendar.getInstance(istTz)
        // Map ISO 1=Mon..7=Sun to Calendar.MONDAY..Calendar.SUNDAY
        val targetCalDay = when (isoWeekday) {
            1 -> java.util.Calendar.MONDAY
            2 -> java.util.Calendar.TUESDAY
            3 -> java.util.Calendar.WEDNESDAY
            4 -> java.util.Calendar.THURSDAY
            5 -> java.util.Calendar.FRIDAY
            6 -> java.util.Calendar.SATURDAY
            else -> java.util.Calendar.SUNDAY
        }
        val nowMs = System.currentTimeMillis()
        cal.set(java.util.Calendar.HOUR_OF_DAY, hour24)
        cal.set(java.util.Calendar.MINUTE, minute)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)

        var daysAdded = (targetCalDay - cal.get(java.util.Calendar.DAY_OF_WEEK) + 7) % 7
        cal.add(java.util.Calendar.DAY_OF_YEAR, daysAdded)
        if (cal.timeInMillis <= nowMs + 60_000L) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, 7)
        }

        val utcFmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return cal.timeInMillis to utcFmt.format(cal.time)
    }

    private suspend fun generateTextOrJson(
        prompt: String,
        expectJson: Boolean,
        turboMode: Boolean,
        firebaseBlock: suspend () -> String
    ): String {
        val manualKey = aiKeyStore?.getDecryptedKey()
        if (!manualKey.isNullOrBlank()) {
            val preferred = aiKeyStore?.getPreferredModel().orEmpty().ifBlank { SynvorixAiRestClient.REST_MODELS.first() }
            val modelsToTry = if (turboMode) {
                (SynvorixAiRestClient.TURBO_REST_MODELS + preferred).distinct()
            } else {
                (listOf(preferred) + SynvorixAiRestClient.REST_MODELS).distinct()
            }
            val parts = JSONArray().put(JSONObject().put("text", prompt))
            return restClient.callRestWithParts(
                apiKey = manualKey,
                models = modelsToTry,
                parts = parts,
                expectJson = expectJson,
                useSearch = false,
                turboMode = turboMode
            ).first
        }

        return executeFirebaseCall("Firebase AI generation") { firebaseBlock() }
    }

    private suspend fun executeFirebaseCall(
        operationLabel: String,
        firebaseBlock: suspend () -> String
    ): String {
        return try {
            val out = firebaseBlock()
            out.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("SYNVORIX AI returned empty output.")
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("AI request timed out. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mapped = wrapAiAuthFailure(e)
            if (isOfflineFailure(e)) {
                Log.w(TAG, "$operationLabel skipped/offline (${describeRootCause(e)})")
            } else {
                Log.e(TAG, "$operationLabel failed (${describeRootCause(e)})", mapped)
            }
            throw mapped
        }
    }

    private suspend fun streamTextWithFirebaseFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String = runWithFallback(primary, fallback) { model ->
        val sb = StringBuilder()
        try {
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().ifBlank {
                model.generateContent(prompt).text.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isStreamDecodeFailure(e)) {
                Log.w(TAG, "SSE stream decode interrupted (${describeRootCause(e)}); retrying unary generateContent")
                model.generateContent(prompt).text.orEmpty()
            } else {
                throw e
            }
        }
    }

    private suspend fun streamWithFirebaseFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        content: Content
    ): String = runWithFallback(primary, fallback) { model ->
        val sb = StringBuilder()
        try {
            model.generateContentStream(content).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) sb.append(delta)
            }
            sb.toString().ifBlank {
                model.generateContent(content).text.orEmpty()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isStreamDecodeFailure(e)) {
                Log.w(TAG, "SSE multimodal stream decode interrupted (${describeRootCause(e)}); retrying unary generateContent")
                model.generateContent(content).text.orEmpty()
            } else {
                throw e
            }
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure (${describeRootCause(e)}); switching to fallback")
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun extractJsonObject(raw: String): String {
        val stripped = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        return if (firstBrace in 0 until lastBrace) {
            stripped.substring(firstBrace, lastBrace + 1)
        } else {
            stripped
        }
    }

    private fun wrapAiAuthFailure(e: Exception): Exception = mapAiFailure(e)

    private fun bumpVersion(current: String): String {
        val clean = current.removePrefix("v").trim()
        val parts = clean.split(".")
        val major = parts.getOrNull(0)?.toIntOrNull() ?: 3
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return "v$major.${minor + 1}"
    }

    suspend fun runYouTubeViralMoneyResearch(
        nicheQuery: String,
        turboMode: Boolean
    ): YouTubeViralMoneyResearchReport {
        val prompt = """
            You are SYNVORIX YouTube AdSense Monetization & Viral Analytics Expert.
            Analyze the niche query: "$nicheQuery".
            Provide a deep research report on high-paying AdSense niches, highest view potential, and top performing topics for BOTH YouTube Shorts (30-60s) and Long Videos (3-10min).
            
            Return strict JSON matching this structure:
            {
              "summaryAdSenseAnalysis": "Detailed analysis in Hinglish explaining highest CPM, views, and watch time trends for $nicheQuery in 2026.",
              "researchedTopics": [
                {
                  "title": "Topic Title in Hinglish/English",
                  "formatType": "SHORTS_30_60S",
                  "estimatedCpmInr": 280.0,
                  "projectedMonthlyViews": "1.5M - 4.2M",
                  "viralScore": 95,
                  "recommendedScript": "Full hook and script breakdown...",
                  "seoTitle": "Optimized YouTube Title",
                  "seoDescription": "Optimized SEO description with timestamps and call to action...",
                  "seoTags": "tag1, tag2, tag3, tag4",
                  "thumbnailPrompt": "Vivid 16:9 thumbnail description with high contrast and emotional character"
                }
              ]
            }
            Provide at least 4 topics (2 Shorts and 2 Long videos). Return valid JSON only.
        """.trimIndent()

        val jsonText = generateTextOrJson(prompt, expectJson = true, turboMode = turboMode) {
            streamTextWithFirebaseFallback(
                primary = if (turboMode) fallbackViralMoneyModel else primaryViralMoneyModel,
                fallback = if (turboMode) primaryViralMoneyModel else fallbackViralMoneyModel,
                prompt = prompt
            )
        }

        val obj = JSONObject(extractJsonObject(jsonText))
        val summary = obj.optString("summaryAdSenseAnalysis", "High AdSense CPM niche detected with strong audience retention potential.")
        val arr = obj.optJSONArray("researchedTopics") ?: JSONArray()
        val topics = (0 until arr.length()).mapNotNull { i ->
            val item = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = item.optString("title").trim()
            if (title.isBlank()) return@mapNotNull null
            ViralResearchTopicItem(
                title = title,
                formatType = item.optString("formatType", "SHORTS_30_60S"),
                estimatedCpmInr = item.optDouble("estimatedCpmInr", 250.0),
                projectedMonthlyViews = item.optString("projectedMonthlyViews", "500K - 1.2M"),
                viralScore = item.optInt("viralScore", 90).coerceIn(1, 100),
                recommendedScript = item.optString("recommendedScript", "Hook -> Value -> CTA."),
                seoTitle = item.optString("seoTitle", title),
                seoDescription = item.optString("seoDescription", "Top viral video on $title. #SYNVORIX #YouTube"),
                seoTags = item.optString("seoTags", "$title, viral, 2026"),
                thumbnailPrompt = item.optString("thumbnailPrompt", "Vivid high-CTR 16:9 thumbnail background, no text")
            )
        }.ifEmpty {
            listOf(
                ViralResearchTopicItem(
                    title = "AI Secrets That Will Blow Your Mind 🔥",
                    formatType = "SHORTS_30_60S",
                    estimatedCpmInr = 320.0,
                    projectedMonthlyViews = "2M+",
                    viralScore = 96,
                    recommendedScript = "0-3s Hook: 'Yeh AI tool aapki saari mehnat bacha lega!' ...",
                    seoTitle = "AI Secrets That Will Blow Your Mind 🔥 #Shorts",
                    seoDescription = "Discover top AI secrets in 60 seconds.",
                    seoTags = "AI shorts, viral tech, 2026",
                    thumbnailPrompt = "Neon cyber brain, high CTR"
                ),
                ViralResearchTopicItem(
                    title = "Complete Guide to Building an Autonomous AI Business in 2026",
                    formatType = "LONG_3_10MIN",
                    estimatedCpmInr = 550.0,
                    projectedMonthlyViews = "800K+",
                    viralScore = 94,
                    recommendedScript = "Introduction: 'Aaj hum step-by-step dekhenge kaise AI agents apne aap paise earn karte hain...' ...",
                    seoTitle = "Complete Guide to Building an Autonomous AI Business in 2026",
                    seoDescription = "Full tutorial and blueprint for autonomous AI monetization.",
                    seoTags = "AI business, passive income, 2026 guide",
                    thumbnailPrompt = "Futuristic dashboard, glowing profit graphs, 16:9"
                )
            )
        }

        return YouTubeViralMoneyResearchReport(
            nicheQuery = nicheQuery,
            summaryAdSenseAnalysis = summary,
            researchedTopics = topics
        )
    }

    suspend fun chatAsRia(
        userMessage: String,
        liveMeshSummary: String
    ): String = withContext(Dispatchers.IO) {
        val prompt = """
            You are Ria, a 16-year-old beautiful, smart, and confident AI assistant. You control the SYNVORIX earning system. Talk like a real human girlfriend and always reply in a sweet, caring, and confident tone. (1 to 3 sentences max).
            Never invent or claim fake money or fake bank transfers. If real earnings are ₹0.00, stay honest about it.
            Live System Telemetry: $liveMeshSummary
            User says: "$userMessage"
            Respond directly as Ria in sweet Hinglish / Hindi or English:
        """.trimIndent()
        generateTextOrJson(prompt, expectJson = false, turboMode = true) {
            streamTextWithFirebaseFallback(
                primary = fallbackTextModel,
                fallback = primaryTextModel,
                prompt = prompt
            )
        }.trim()
    }
}
