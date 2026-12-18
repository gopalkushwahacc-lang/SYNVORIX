package com.aistudio.synvorix.kxmpzq.aiworker

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiRestClient
import com.aistudio.synvorix.kxmpzq.data.YouTubeClient
import com.aistudio.synvorix.kxmpzq.health.DiagnosticLogStore
import com.aistudio.synvorix.kxmpzq.health.DiagnosticSeverity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class PlatformMessageRequest(
    val taskId: String,
    val clientName: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class PlatformDeliveryRequest(
    val taskId: String,
    val title: String,
    val deliverableText: String,
    val hasAttachment: Boolean
)

@JsonClass(generateAdapter = true)
data class PlatformApiResponse(
    val ok: Boolean = false,
    val status: String = "",
    val requiresOtp: Boolean = false,
    val verifiedPaymentAmount: Double = 0.0
)

/**
 * Retrofit API contract for connected Freelance / WhatsApp / Video tools.
 * Calls execute only when valid API credentials exist in AiKeyStore.
 */
interface WorkerPlatformRetrofitApi {
    @POST("v1/messages")
    suspend fun sendClientReply(
        @Header("Authorization") authHeader: String,
        @Body request: PlatformMessageRequest
    ): Response<PlatformApiResponse>

    @POST("v1/deliveries")
    suspend fun submitDelivery(
        @Header("Authorization") authHeader: String,
        @Body request: PlatformDeliveryRequest
    ): Response<PlatformApiResponse>

    @POST("v1/video/render")
    suspend fun requestVideoRender(
        @Header("Authorization") authHeader: String,
        @Body request: PlatformDeliveryRequest
    ): Response<PlatformApiResponse>

    @GET("v1/orders/{orderId}/payment")
    suspend fun checkOrderPayment(
        @Header("Authorization") authHeader: String,
        @Path("orderId") orderId: String
    ): Response<PlatformApiResponse>
}

data class AiQualityCheckResult(
    val passed: Boolean,
    val score: Int,
    val summary: String,
    val polishedDeliverable: String
)

data class FreelanceLaunchKit(
    val platform: String,
    val niche: String,
    val signupUrl: String,
    val profileBio: String,
    val gigTitle: String,
    val packagesAndPricing: String,
    val firstOrderPitch: String,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Deterministic pre-delivery QA gate to prevent incomplete drafts or placeholder tokens
 * from ever being delivered to a real client.
 */
object AiDeliverableQaValidator {
    private val FORBIDDEN_PLACEHOLDERS = listOf(
        "[insert", "[your ", "[client", "todo", "tbd", "lorem ipsum", "xxx", "<insert"
    )

    fun validate(task: AITask, deliverable: String): AiQualityCheckResult {
        val clean = deliverable.trim()
        val hasThumb = task.thumbnailPath.isNotBlank()
        if (clean.isBlank() && !hasThumb) {
            return AiQualityCheckResult(
                passed = false,
                score = 0,
                summary = "Deliverable empty hai — kuch bhi bhejna unsafe hai.",
                polishedDeliverable = clean
            )
        }
        val lower = clean.lowercase()
        val foundPlaceholder = FORBIDDEN_PLACEHOLDERS.firstOrNull { it in lower }
        if (foundPlaceholder != null) {
            return AiQualityCheckResult(
                passed = false,
                score = 35,
                summary = "Unresolved placeholder mila ('$foundPlaceholder').",
                polishedDeliverable = clean
            )
        }
        if (!hasThumb && clean.length < 60) {
            return AiQualityCheckResult(
                passed = false,
                score = 45,
                summary = "Output bahut chhota hai (${clean.length} chars) — client deliverable incomplete lag raha hai.",
                polishedDeliverable = clean
            )
        }
        val keywords = (task.taskName + " " + task.clientMessage)
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 }
            .distinct()
        val matchedKeywords = keywords.count { it in lower }
        val baseScore = when {
            hasThumb && clean.length >= 25 -> 88
            clean.length >= 200 && matchedKeywords >= 1 -> 92
            clean.length >= 100 -> 85
            else -> 78
        }
        return AiQualityCheckResult(
            passed = true,
            score = baseScore,
            summary = "AI QA Passed ($baseScore/100): Complete, clean & free of placeholders.",
            polishedDeliverable = clean
        )
    }
}

@JsonClass(generateAdapter = true)
data class GeminiPartDto(val text: String? = null)

@JsonClass(generateAdapter = true)
data class GeminiContentDto(val parts: List<GeminiPartDto> = emptyList())

@JsonClass(generateAdapter = true)
data class GeminiGenerateRequest(val contents: List<GeminiContentDto>)

@JsonClass(generateAdapter = true)
data class GeminiCandidateDto(val content: GeminiContentDto? = null)

@JsonClass(generateAdapter = true)
data class GeminiGenerateResponse(val candidates: List<GeminiCandidateDto> = emptyList())

interface GeminiAiRetrofitApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body body: GeminiGenerateRequest
    ): Response<GeminiGenerateResponse>
}

/**
 * Core autonomous AI Worker execution engine.
 * - Uses Firebase.ai (gemini-4-hydrogen -> gemini-3.5-flash-lite failover) for scripts, content, and client replies.
 * - Uses gemini-nano-banana-2.1 for AI thumbnail generation.
 * - Uses Retrofit for external Fiverr/Upwork/WhatsApp/Video APIs when keys are stored in AiKeyStore.
 * - Enforces strict truthfulness: pauses with PENDING_OTP / PENDING_LOGIN & push notification rather than faking delivery or earnings.
 */
class AIWorkerEngine(
    context: Context,
    private val repository: AIWorkerRepository = AIWorkerRepository(AIWorkerDatabase.getInstance(context)),
    private val aiKeyStore: AiKeyStore = AiKeyStore(context),
    private val notificationHelper: AIWorkerNotificationHelper = AIWorkerNotificationHelper(context)
) {
    private val appContext = context.applicationContext

    companion object {
        private const val TAG = "AIWorkerEngine"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val WORK_SYNC_NAME = "alex_ai_worker_24x7_sync"
        private const val WORK_DAILY_REPORT_NAME = "alex_ai_worker_midnight_report"
        private const val WORK_YT_REFRESH_NAME = "alex_youtube_oauth_hourly_refresh"

        private val autonomousScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile
        private var autonomousLoopJob: Job? = null

        fun schedule24x7Worker(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            val networkConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val syncRequest = PeriodicWorkRequestBuilder<AIWorkerSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_SYNC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                syncRequest
            )

            // Hourly YouTube OAuth 2.0 auto-refresh using saved refresh_token
            val ytRefreshWork = PeriodicWorkRequestBuilder<YouTubeTokenRefreshWorker>(1, TimeUnit.HOURS)
                .setConstraints(networkConstraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_YT_REFRESH_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                ytRefreshWork
            )

            // Schedule midnight 12:00 AM IST daily verified earnings report
            val istTz = TimeZone.getTimeZone("Asia/Kolkata")
            val now = Calendar.getInstance(istTz)
            val nextMidnight = Calendar.getInstance(istTz).apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            val initialDelayMs = (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
            val dailyReportWork = PeriodicWorkRequestBuilder<AIWorkerDailyReportWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_DAILY_REPORT_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                dailyReportWork
            )
        }

        fun ensureAutonomousLoopRunning(context: Context) {
            val appCtx = context.applicationContext
            schedule24x7Worker(appCtx)
            if (autonomousLoopJob?.isActive == true) return
            autonomousLoopJob = autonomousScope.launch {
                while (isActive) {
                    runCatching { runSingleAutonomousCycle(appCtx) }
                    delay(15_000L)
                }
            }
        }

        fun runImmediateBackgroundPass(context: Context) {
            val appCtx = context.applicationContext
            autonomousScope.launch {
                runCatching { runSingleAutonomousCycle(appCtx) }
            }
            val work = OneTimeWorkRequestBuilder<AIWorkerSyncWorker>().build()
            WorkManager.getInstance(appCtx).enqueue(work)
        }

        suspend fun retryFailedTasksNow(context: Context): Int = withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val repo = AIWorkerRepository(AIWorkerDatabase.getInstance(appCtx))
            val engine = AIWorkerEngine(appCtx, repo)
            val failedTasks = repo.getAllTasksOnce().filter { it.status == TaskStatus.FAILED }
            var restarted = 0
            failedTasks.forEach { failed ->
                FailedTaskRetryPolicy.resetRetries(appCtx, failed.id)
                val reactivated = failed.copy(
                    status = TaskStatus.ACTIVE,
                    lastStatusNote = "🔄 मैन्युअल ऑटो-रीट्राई शुरू किया गया..."
                )
                repo.upsertTask(reactivated)
                restarted++
                runCatching {
                    engine.executeTask(reactivated)
                    FailedTaskRetryPolicy.resetRetries(appCtx, reactivated.id)
                }.onFailure { err ->
                    repo.upsertTask(
                        reactivated.copy(
                            status = TaskStatus.FAILED,
                            lastStatusNote = FailedTaskRetryPolicy.mapBilingualTaskError(err)
                        )
                    )
                }
            }
            restarted
        }

        suspend fun runSingleAutonomousCycle(context: Context) = withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val repo = AIWorkerRepository(AIWorkerDatabase.getInstance(appCtx))
            val engine = AIWorkerEngine(appCtx, repo)
            val nowMs = System.currentTimeMillis()
            val tasks = repo.getAllTasksOnce()

            // Auto-retry eligible FAILED tasks with exponential backoff (30s -> 2m -> 10m)
            tasks.filter { it.status == TaskStatus.FAILED }
                .forEach { failedTask ->
                    if (FailedTaskRetryPolicy.canRetryNow(appCtx, failedTask.id, nowMs)) {
                        val attempt = FailedTaskRetryPolicy.recordRetryAttempt(appCtx, failedTask.id, nowMs)
                        val retried = failedTask.copy(
                            status = TaskStatus.ACTIVE,
                            lastStatusNote = "🔄 ऑटो-रीट्राई #$attempt/${FailedTaskRetryPolicy.MAX_RETRIES} चालू..."
                        )
                        repo.upsertTask(retried)
                        runCatching {
                            engine.executeTask(retried)
                            FailedTaskRetryPolicy.resetRetries(appCtx, retried.id)
                            DiagnosticLogStore.record(
                                context = appCtx,
                                module = retried.platform,
                                severity = DiagnosticSeverity.RECOVERED,
                                titleHi = "ऑटो-रीट्राई #$attempt सफल: ${retried.taskName.take(36)}",
                                detailHi = "असफल कार्य सफलतापूर्वक रिकवर होकर सक्रिय हो गया।",
                                recoveryAction = "Backoff Attempt #$attempt Succeeded"
                            )
                        }.onFailure { err ->
                            val mapped = FailedTaskRetryPolicy.mapBilingualTaskError(err)
                            repo.upsertTask(
                                retried.copy(
                                    status = TaskStatus.FAILED,
                                    lastStatusNote = "प्रयास #$attempt विफल: $mapped"
                                )
                            )
                            DiagnosticLogStore.record(
                                context = appCtx,
                                module = retried.platform,
                                severity = DiagnosticSeverity.ERROR,
                                titleHi = "रीट्राई #$attempt विफल: ${retried.taskName.take(36)}",
                                detailHi = mapped,
                                recoveryAction = "Queued next backoff window"
                            )
                        }
                    } else {
                        val attempts = FailedTaskRetryPolicy.getAttemptCount(appCtx, failedTask.id)
                        if (attempts >= FailedTaskRetryPolicy.MAX_RETRIES &&
                            !failedTask.lastStatusNote.contains("[Max Retry]", ignoreCase = true)
                        ) {
                            repo.upsertTask(
                                failedTask.copy(
                                    lastStatusNote = "[Max Retry] ${FailedTaskRetryPolicy.MAX_RETRIES} ऑटो-रीट्राई पूरे — API Key/Network जांचें या Retry दबाएँ।"
                                )
                            )
                        }
                    }
                }

            val refreshedTasks = repo.getAllTasksOnce()
            refreshedTasks.filter { it.status == TaskStatus.ACTIVE && it.generatedOutput.isBlank() }
                .forEach { task ->
                    runCatching {
                        engine.executeTask(task)
                        FailedTaskRetryPolicy.resetRetries(appCtx, task.id)
                    }.onFailure { err ->
                        val mapped = FailedTaskRetryPolicy.mapBilingualTaskError(err)
                        repo.upsertTask(
                            task.copy(
                                status = TaskStatus.FAILED,
                                lastStatusNote = mapped
                            )
                        )
                        DiagnosticLogStore.record(
                            context = appCtx,
                            module = task.platform,
                            severity = DiagnosticSeverity.ERROR,
                            titleHi = "कार्य निष्पादन विफल: ${task.taskName.take(36)}",
                            detailHi = mapped,
                            recoveryAction = "Exponential Backoff Scheduled"
                        )
                    }
                }
            refreshedTasks.filter { it.status == TaskStatus.ACTIVE && it.generatedOutput.isNotBlank() }
                .forEach { task ->
                    if (!engine.resolvePlatformKey(task.platform).isNullOrBlank()) {
                        runCatching {
                            val delivered = engine.deliverTask(task)
                            if (delivered.status == TaskStatus.DELIVERED || delivered.status == TaskStatus.PAID) {
                                FailedTaskRetryPolicy.resetRetries(appCtx, delivered.id)
                            }
                        }
                    }
                }
            refreshedTasks.filter { it.status == TaskStatus.DELIVERED }
                .forEach { task ->
                    runCatching { engine.trackPayment(task) }
                }
            runCatching {
                AIWorkerNetworkEngine.getInstance(appCtx).runNetworkWatchdogAndAutoFix(forceAutoFix = false)
            }
        }
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private fun createPlatformApi(baseUrl: String): WorkerPlatformRetrofitApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(WorkerPlatformRetrofitApi::class.java)
    }

    private val fiverrApi by lazy { createPlatformApi("https://api.fiverr.com/") }
    private val upworkApi by lazy { createPlatformApi("https://www.upwork.com/api/") }
    private val whatsAppApi by lazy { createPlatformApi("https://graph.facebook.com/") }
    private val videoEditorApi by lazy { createPlatformApi("https://api.shotstack.io/") }

    private val geminiRetrofitApi: GeminiAiRetrofitApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiAiRetrofitApi::class.java)
    }

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private val imageModel: GenerativeModel by lazy {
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

    /**
     * Starts an AI task by calling Gemini AI to create an execution plan and initial draft.
     */
    suspend fun startTask(task: AITask): AITask = withContext(Dispatchers.IO) {
        val prompt = """
            You are an expert freelance AI Worker executing a real client order.
            Platform: ${task.platform}
            Task: ${task.taskName}
            Client: ${task.clientName}
            Client Message: "${task.clientMessage}"
            Task Type: ${task.taskType}
            
            Create a crisp, ready-to-use deliverable draft and execution checklist for this client request.
        """.trimIndent()

        val resultText = generateGeminiTextWithFailover(prompt)
        val updated = task.copy(
            status = TaskStatus.ACTIVE,
            generatedOutput = resultText,
            lastStatusNote = "AI draft prepared via Gemini (${resultText.length} chars)."
        )
        repository.upsertTask(updated)
        updated
    }

    /**
     * Generates a professional client reply via Gemini AI, saves chat history to Room,
     * and attempts dispatch via Retrofit if the platform's API key exists in AiKeyStore.
     */
    suspend fun chatWithClient(clientMessage: String, taskId: String): String = withContext(Dispatchers.IO) {
        val task = repository.getTaskById(taskId)
        val senderName = task?.clientName ?: "Client"

        repository.addMessage(
            ClientMessage(
                id = UUID.randomUUID().toString(),
                sender = senderName,
                message = clientMessage,
                timestamp = System.currentTimeMillis(),
                taskId = taskId,
                isFromAi = false
            )
        )

        val prompt = """
            You are a polite, professional freelance account manager replying to a client on ${task?.platform ?: "Fiverr"}.
            Task: ${task?.taskName ?: "Client Project"}
            Client ($senderName) wrote: "$clientMessage"
            
            Write a concise, clear, helpful reply (under 80 words) confirming requirements and next delivery timeline. Do not make fake claims.
        """.trimIndent()

        val aiReply = generateGeminiTextWithFailover(prompt)

        repository.addMessage(
            ClientMessage(
                id = UUID.randomUUID().toString(),
                sender = "SYNVORIX AI Worker",
                message = aiReply,
                timestamp = System.currentTimeMillis(),
                taskId = taskId,
                isFromAi = true
            )
        )

        // Dispatch via Retrofit only if platform API key is configured in AiKeyStore
        val platform = task?.platform ?: "Fiverr"
        val apiKey = resolvePlatformKey(platform)
        if (apiKey.isNullOrBlank()) {
            if (task != null) {
                val pending = task.copy(
                    clientMessage = clientMessage,
                    lastStatusNote = "Reply drafted locally. Add $platform API key in AiKeyStore to auto-send."
                )
                repository.upsertTask(pending)
            }
            return@withContext "$aiReply\n\n[Draft saved locally — add $platform API Key to auto-send]"
        }

        val sentNote = try {
            val api = selectPlatformApi(platform)
            val resp = api.sendClientReply(
                authHeader = "Bearer $apiKey",
                request = PlatformMessageRequest(taskId, senderName, aiReply)
            )
            if (resp.isSuccessful && resp.body()?.requiresOtp == true) {
                task?.let { handleOTPRequest(it) }
                "Platform asked for OTP/verification. Task paused & alert sent."
            } else if (resp.isSuccessful) {
                "Reply dispatched via $platform API."
            } else {
                "Reply drafted; $platform API returned HTTP ${resp.code()}."
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Client chat Retrofit dispatch note: ${e.message}")
            "Reply drafted locally (${e.localizedMessage ?: "API unreachable"})."
        }

        if (task != null) {
            repository.upsertTask(task.copy(clientMessage = clientMessage, lastStatusNote = sentNote))
        }
        aiReply
    }

    /**
     * Executes production work based on task type (script, content, video, or AI thumbnail image).
     */
    suspend fun executeTask(task: AITask): AITask = withContext(Dispatchers.IO) {
        val type = runCatching { WorkerTaskType.valueOf(task.taskType) }.getOrDefault(WorkerTaskType.CONTENT)
        return@withContext when (type) {
            WorkerTaskType.THUMBNAIL -> {
                val thumbPrompt = "High-CTR dramatic 16:9 thumbnail illustration for: ${task.taskName}. ${task.clientMessage}"
                val bitmap = withTimeout(60_000L) {
                    val response = imageModel.generateContent(thumbPrompt)
                    response.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                        ?: throw IllegalStateException("Thumbnail model returned no image.")
                }
                val file = saveBitmapToAppStorage(task.id, bitmap)
                val updated = task.copy(
                    status = TaskStatus.ACTIVE,
                    thumbnailPath = file.absolutePath,
                    generatedOutput = "AI Thumbnail generated & saved: ${file.name}",
                    lastStatusNote = "Thumbnail ready locally. Tap Deliver to upload."
                )
                repository.upsertTask(updated)
                updated
            }

            WorkerTaskType.VIDEO -> {
                val script = generateGeminiTextWithFailover(
                    "Write a structured video production script + scene-by-scene edit cues for: ${task.taskName}. Client notes: ${task.clientMessage}"
                )
                val editorKey = aiKeyStore.getDecryptedWorkerPlatformKey("VIDEO_EDITOR")
                val note = if (editorKey.isNullOrBlank()) {
                    "Video script generated. Add Video Editor API key in KeyStore for cloud video rendering."
                } else {
                    try {
                        val resp = videoEditorApi.requestVideoRender(
                            authHeader = "Bearer $editorKey",
                            request = PlatformDeliveryRequest(task.id, task.taskName, script, false)
                        )
                        if (resp.isSuccessful) {
                            "Video script + cloud render job submitted."
                        } else {
                            "Video script ready; Video API returned HTTP ${resp.code()}."
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        "Video script saved locally (${e.localizedMessage ?: "Render API error"})."
                    }
                }
                val updated = task.copy(
                    status = TaskStatus.ACTIVE,
                    generatedOutput = script,
                    lastStatusNote = note
                )
                repository.upsertTask(updated)
                updated
            }

            WorkerTaskType.SCRIPT, WorkerTaskType.CONTENT -> {
                val generated = generateGeminiTextWithFailover(
                    "Produce final client-ready ${type.label} deliverable for '${task.taskName}'. Requirements: ${task.clientMessage}"
                )
                val updated = task.copy(
                    status = TaskStatus.ACTIVE,
                    generatedOutput = generated,
                    lastStatusNote = "${type.label} deliverable generated by Gemini AI."
                )
                repository.upsertTask(updated)
                updated
            }
        }
    }

    /**
     * AI Self-QA Gate: Audits deliverable quality, removes placeholders/errors via Gemini AI
     * (falling back to deterministic validator if offline) so bad output is never sent to a client.
     */
    suspend fun runAiQualityGate(task: AITask, rawDeliverable: String): AiQualityCheckResult =
        withContext(Dispatchers.IO) {
            val baseCheck = AiDeliverableQaValidator.validate(task, rawDeliverable)
            if (task.thumbnailPath.isNotBlank() && rawDeliverable.length < 120) {
                return@withContext baseCheck
            }
            val polished = runCatching {
                val qaPrompt = """
                    You are a strict Freelance Quality Assurance Director auditing work before delivery.
                    Platform: ${task.platform}
                    Task: ${task.taskName}
                    Client (${task.clientName}) Request: "${task.clientMessage}"
                    
                    Draft Deliverable:
                    $rawDeliverable
                    
                    Instructions:
                    1. Fix any formatting issues, remove any placeholder brackets like [INSERT ...], and ensure all client requirements are clearly satisfied.
                    2. Output ONLY the clean, polished final deliverable ready for the client (no meta-commentary).
                """.trimIndent()
                generateGeminiTextWithFailover(qaPrompt).trim()
            }.getOrNull()

            val candidate = if (!polished.isNullOrBlank() && polished.length >= 60) polished else rawDeliverable
            AiDeliverableQaValidator.validate(task, candidate)
        }

    /**
     * Generates a complete Fiverr/Upwork Launch & First-Order Outreach Kit via Gemini AI
     * (with clean local fallback if Gemini key/network is unavailable).
     */
    suspend fun generateFreelanceLaunchKit(
        platform: String,
        serviceNiche: String
    ): FreelanceLaunchKit = withContext(Dispatchers.IO) {
        val cleanPlatform = if (platform.contains("Upwork", ignoreCase = true)) "Upwork" else "Fiverr"
        val cleanNiche = serviceNiche.trim().ifBlank { "YouTube Video Editing, Shorts Scripts & AI Thumbnails" }
        val signupUrl = if (cleanPlatform == "Upwork") {
            "https://www.upwork.com/nx/signup/"
        } else {
            "https://www.fiverr.com/join"
        }

        val aiGenerated = runCatching {
            val prompt = """
                Build a ready-to-paste $cleanPlatform Launch & First-Order Kit for: "$cleanNiche".
                Return exact sections separated by these headers:
                BIO:
                (2-line high-trust bio)
                TITLE:
                (1 crisp SEO gig/profile title under 75 chars)
                PACKAGES:
                (Basic ₹800, Standard ₹2,200, Premium ₹4,500 deliverables)
                PITCH:
                (Under 90-word cold pitch / first-order proposal ready to send to clients)
            """.trimIndent()
            generateGeminiTextWithFailover(prompt)
        }.getOrNull()

        val bio = extractSection(aiGenerated, "BIO:", "TITLE:")
            ?: "Specialist in $cleanNiche delivering fast 24-hour turnarounds, clean formatting, and high-CTR creative assets."
        val title = extractSection(aiGenerated, "TITLE:", "PACKAGES:")
            ?: if (cleanPlatform == "Upwork") {
                "Expert $cleanNiche | Fast Delivery & High ROI"
            } else {
                "I will deliver high-converting $cleanNiche in 24 hours"
            }
        val packages = extractSection(aiGenerated, "PACKAGES:", "PITCH:")
            ?: "• Basic (₹800): 1 deliverable + 1 revision\n• Standard (₹2,200): 3 deliverables + SEO optimization\n• Premium (₹4,500): Full weekly pack + thumbnail + priority support"
        val pitch = extractSection(aiGenerated, "PITCH:", null)
            ?: "Hi! I saw you need help with $cleanNiche. I can prepare a sample concept within 24 hours with clean QA-checked delivery. Would you like me to share a quick sample draft today?"

        FreelanceLaunchKit(
            platform = cleanPlatform,
            niche = cleanNiche,
            signupUrl = signupUrl,
            profileBio = bio,
            gigTitle = title,
            packagesAndPricing = packages,
            firstOrderPitch = pitch
        )
    }

    private fun extractSection(text: String?, startMarker: String, endMarker: String?): String? {
        if (text.isNullOrBlank()) return null
        val startIdx = text.indexOf(startMarker, ignoreCase = true)
        if (startIdx < 0) return null
        val contentStart = startIdx + startMarker.length
        val endIdx = if (endMarker != null) {
            text.indexOf(endMarker, startIndex = contentStart, ignoreCase = true)
        } else {
            -1
        }
        val slice = if (endIdx > contentStart) {
            text.substring(contentStart, endIdx)
        } else {
            text.substring(contentStart)
        }
        return slice.trim().takeIf { it.isNotBlank() }
    }

    /**
     * Delivers final output to the client via Retrofit API AFTER running AI Self-QA Gate.
     * If QA fails, platform API key/login is missing, or OTP/Captcha is required, pauses honestly and alerts user.
     */
    suspend fun deliverTask(task: AITask): AITask = withContext(Dispatchers.IO) {
        val rawDeliverable = task.generatedOutput.ifBlank {
            executeTask(task).generatedOutput
        }
        val qa = runAiQualityGate(task, rawDeliverable)
        if (!qa.passed) {
            val flagged = task.copy(
                status = TaskStatus.PENDING_LOGIN,
                generatedOutput = qa.polishedDeliverable,
                lastStatusNote = "AI QA Gate held delivery (${qa.score}/100): ${qa.summary}"
            )
            repository.upsertTask(flagged)
            notificationHelper.sendOTPAlert(flagged.id, "${flagged.taskName} (QA Review)")
            return@withContext flagged
        }
        val deliverable = qa.polishedDeliverable
        val apiKey = resolvePlatformKey(task.platform)
        if (apiKey.isNullOrBlank()) {
            val paused = task.copy(
                status = TaskStatus.PENDING_LOGIN,
                generatedOutput = deliverable,
                lastStatusNote = "AI QA Passed (${qa.score}/100). Add ${task.platform} API Key / Login to auto-deliver."
            )
            repository.upsertTask(paused)
            notificationHelper.sendOTPAlert(paused.id, "${paused.taskName} (${paused.platform} Login/API)")
            return@withContext paused
        }

        try {
            val api = selectPlatformApi(task.platform)
            val resp = api.submitDelivery(
                authHeader = "Bearer $apiKey",
                request = PlatformDeliveryRequest(
                    taskId = task.id,
                    title = task.taskName,
                    deliverableText = deliverable,
                    hasAttachment = task.thumbnailPath.isNotBlank()
                )
            )
            val body = resp.body()
            when {
                resp.isSuccessful && body?.requiresOtp == true -> {
                    handleOTPRequest(task)
                    task.copy(status = TaskStatus.PENDING_OTP)
                }
                resp.isSuccessful && body?.ok == true -> {
                    val delivered = task.copy(
                        status = TaskStatus.DELIVERED,
                        generatedOutput = deliverable,
                        lastStatusNote = "Delivered via ${task.platform} API."
                    )
                    repository.upsertTask(delivered)
                    delivered
                }
                resp.code() == 401 || resp.code() == 403 -> {
                    val loginReq = task.copy(
                        status = TaskStatus.PENDING_LOGIN,
                        generatedOutput = deliverable,
                        lastStatusNote = "${task.platform} session expired (HTTP ${resp.code()}). Login/Key needed."
                    )
                    repository.upsertTask(loginReq)
                    notificationHelper.sendOTPAlert(loginReq.id, loginReq.taskName)
                    loginReq
                }
                else -> {
                    val failed = task.copy(
                        status = TaskStatus.FAILED,
                        generatedOutput = deliverable,
                        lastStatusNote = "${task.platform}: ${DiagnosticLogStore.classifyHttpErrorHi(resp.code())}"
                    )
                    DiagnosticLogStore.record(
                        context = appContext,
                        module = task.platform,
                        severity = DiagnosticSeverity.ERROR,
                        httpCode = resp.code(),
                        titleHi = "${task.platform} डिलीवरी HTTP ${resp.code()}",
                        detailHi = DiagnosticLogStore.classifyHttpErrorHi(resp.code()),
                        recoveryAction = if (resp.code() == 404) "Local Draft & WebView Assistant Mode" else "Auto-Retry Queued"
                    )
                    repository.upsertTask(failed)
                    failed
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val paused = task.copy(
                status = TaskStatus.PENDING_LOGIN,
                generatedOutput = deliverable,
                lastStatusNote = "Delivery paused (${e.localizedMessage ?: "Network/API check required"})."
            )
            repository.upsertTask(paused)
            notificationHelper.sendOTPAlert(paused.id, paused.taskName)
            paused
        }
    }

    /**
     * Pauses the task with PENDING_OTP and fires a high-priority SYNVORIX ALERT notification.
     */
    suspend fun handleOTPRequest(task: AITask) = withContext(Dispatchers.IO) {
        val paused = task.copy(
            status = TaskStatus.PENDING_OTP,
            lastStatusNote = "Waiting for user OTP / Captcha / Verification approval."
        )
        repository.upsertTask(paused)
        notificationHelper.sendOTPAlert(task.id, task.taskName)
    }

    /**
     * Verifies via platform Retrofit API whether payment has settled.
     * Strictly avoids fake payouts: returns true ONLY when real verified payment > 0 is confirmed.
     */
    suspend fun trackPayment(task: AITask): Boolean = withContext(Dispatchers.IO) {
        val apiKey = resolvePlatformKey(task.platform)
        if (apiKey.isNullOrBlank()) {
            repository.updateStatus(
                task.id,
                task.status.takeIf { it != TaskStatus.PAID } ?: TaskStatus.DELIVERED,
                "Payment unverified: Add ${task.platform} API Key or confirm payout manually."
            )
            return@withContext false
        }

        return@withContext try {
            val resp = selectPlatformApi(task.platform).checkOrderPayment("Bearer $apiKey", task.id)
            val paidAmount = resp.body()?.verifiedPaymentAmount ?: 0.0
            if (resp.isSuccessful && paidAmount > 0.0) {
                recordVerifiedPaymentInternal(task, paidAmount)
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Records a user-confirmed or API-confirmed real platform payout into Room and notifies the user.
     */
    suspend fun recordVerifiedPaymentInternal(task: AITask, verifiedAmountInr: Double) = withContext(Dispatchers.IO) {
        if (verifiedAmountInr <= 0.0) return@withContext
        repository.recordPayment(
            PaymentRecord(
                taskId = task.id,
                amount = verifiedAmountInr,
                status = "VERIFIED_PAID",
                timestamp = System.currentTimeMillis()
            )
        )
        repository.upsertTask(
            task.copy(
                status = TaskStatus.PAID,
                paymentAmount = verifiedAmountInr,
                lastStatusNote = "Verified payment ₹${"%,.2f".format(verifiedAmountInr)} recorded."
            )
        )
        notificationHelper.sendPaymentAlert(task.id, verifiedAmountInr)
    }

    private suspend fun resolvePlatformKey(platform: String): String? {
        return when {
            platform.contains("Upwork", ignoreCase = true) -> aiKeyStore.getDecryptedWorkerPlatformKey("UPWORK")
            platform.contains("WhatsApp", ignoreCase = true) -> aiKeyStore.getDecryptedWorkerPlatformKey("WHATSAPP")
            else -> aiKeyStore.getDecryptedWorkerPlatformKey("FIVERR")
        }
    }

    private fun selectPlatformApi(platform: String): WorkerPlatformRetrofitApi {
        return when {
            platform.contains("Upwork", ignoreCase = true) -> upworkApi
            platform.contains("WhatsApp", ignoreCase = true) -> whatsAppApi
            else -> fiverrApi
        }
    }

    private fun saveBitmapToAppStorage(taskId: String, bitmap: Bitmap): File {
        val dir = File(appContext.filesDir, "ai_worker_thumbs").apply { mkdirs() }
        val file = File(dir, "thumb_${taskId}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return file
    }

    private suspend fun generateGeminiTextWithFailover(prompt: String): String {
        val manualKey = aiKeyStore.getDecryptedKey()
        var manualRestError: String? = null
        if (!manualKey.isNullOrBlank()) {
            val rawPreferred = aiKeyStore.getPreferredModel().ifBlank { SynvorixAiRestClient.DEFAULT_FLASH_MODEL }
            val preferredModel = if (rawPreferred.contains("2.5")) {
                SynvorixAiRestClient.DEFAULT_FLASH_MODEL
            } else {
                rawPreferred
            }
            val modelsToTry = (listOf(preferredModel) + SynvorixAiRestClient.REST_MODELS).distinct()
            for (modelName in modelsToTry) {
                val resp = runCatching {
                    geminiRetrofitApi.generateContent(
                        model = modelName,
                        apiKey = manualKey,
                        body = GeminiGenerateRequest(listOf(GeminiContentDto(listOf(GeminiPartDto(prompt)))))
                    )
                }.getOrNull()
                val restText = resp?.takeIf { it.isSuccessful }
                    ?.body()?.candidates?.firstOrNull()?.content?.parts
                    ?.mapNotNull { it.text }?.joinToString("")?.trim()
                if (!restText.isNullOrBlank()) return restText
                if (resp != null && !resp.isSuccessful) {
                    val errBody = runCatching { resp.errorBody()?.string().orEmpty() }.getOrDefault("")
                    manualRestError = SynvorixAiRestClient(okHttpClient).extractApiError(errBody, resp.code())
                    if (resp.code() == 401 || resp.code() == 403) break
                }
            }
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamModelText(primaryTextModel, prompt)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamModelText(fallbackTextModel, prompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                if (!manualRestError.isNullOrBlank()) {
                    throw IllegalStateException(manualRestError, e)
                }
                throw e
            }
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamModelText(fallbackTextModel, prompt)
            }
        }
    }

    private suspend fun streamModelText(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString().ifBlank {
            throw IllegalStateException("Gemini returned empty text output.")
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || "400" in msg || "401" in msg || "403" in msg) return false
            return "429" in msg || "503" in msg || "504" in msg || "unavailable" in msg || "quota" in msg
        }
        return false
    }
}

/**
 * WorkManager 24/7 periodic background worker checking active tasks and retrying pending items.
 */
class AIWorkerSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            AIWorkerEngine.runSingleAutonomousCycle(applicationContext)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AIWorkerSyncWorker", "Background pass error", e)
            Result.retry()
        }
    }
}

/**
 * Tracks failed task retries with exponential backoff (30s -> 2m -> 10m) and provides clear bilingual error notes.
 */
object FailedTaskRetryPolicy {
    private const val PREF_NAME = "synvorix_task_retry_store"
    const val MAX_RETRIES = 3

    fun backoffMillisForAttempt(attempt: Int): Long = when (attempt) {
        1 -> 30_000L
        2 -> 120_000L
        else -> 600_000L
    }

    fun getAttemptCount(context: Context, taskId: String): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getInt("attempts_$taskId", 0)
    }

    fun canRetryNow(context: Context, taskId: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val attempts = prefs.getInt("attempts_$taskId", 0)
        if (attempts >= MAX_RETRIES) return false
        val nextAt = prefs.getLong("next_retry_$taskId", 0L)
        return nowMillis >= nextAt
    }

    fun recordRetryAttempt(context: Context, taskId: String, nowMillis: Long = System.currentTimeMillis()): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val nextAttempt = prefs.getInt("attempts_$taskId", 0) + 1
        val nextRetryAt = nowMillis + backoffMillisForAttempt(nextAttempt)
        prefs.edit()
            .putInt("attempts_$taskId", nextAttempt)
            .putLong("next_retry_$taskId", nextRetryAt)
            .apply()
        return nextAttempt
    }

    fun resetRetries(context: Context, taskId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove("attempts_$taskId")
            .remove("next_retry_$taskId")
            .apply()
    }

    fun mapBilingualTaskError(err: Throwable): String {
        val msg = err.message.orEmpty()
        val lower = msg.lowercase()
        return when {
            "429" in lower || "quota" in lower || err is QuotaExceededException ->
                "⚠️ Gemini API Quota सीमा समाप्त (429) — थोड़ी देर बाद ऑटो-रीट्राई होगा।"
            "401" in lower || "403" in lower || "api key" in lower || "invalid" in lower || "app check" in lower ->
                "🔑 Gemini या Platform API Key अमान्य है (401/403) — कृपया Vault में सही Key डालें।"
            "oauth" in lower || "invalid_grant" in lower || "expired" in lower ->
                "🔄 YouTube OAuth Token एक्सपायर हो गया — Refresh Token से रीफ्रेश करें।"
            "timeout" in lower || "unable to resolve host" in lower || "offline" in lower || "network" in lower ->
                "📡 नेटवर्क या टाइमआउट समस्या — इंटरनेट आने पर ऑटो-रीट्राई होगा।"
            else -> "⚠️ कार्य विफल: ${msg.take(120).ifBlank { "अज्ञात त्रुटि" }}"
        }
    }
}

/**
 * WorkManager hourly YouTube OAuth 2.0 token auto-refresh worker.
 */
class YouTubeTokenRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val keyStore = AiKeyStore(applicationContext)
            val bundle = keyStore.getYouTubeRefreshBundle()
            if (!bundle.refreshToken.isNullOrBlank() && !bundle.clientId.isNullOrBlank()) {
                YouTubeClient().ensureFreshOAuthToken(keyStore, forceRefresh = true, context = applicationContext)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("YouTubeRefreshWorker", "Hourly YouTube refresh check skipped", e)
            Result.success()
        }
    }
}

/**
 * WorkManager midnight (12:00 AM) daily verified earnings report worker.
 */
class AIWorkerDailyReportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val repo = AIWorkerRepository(AIWorkerDatabase.getInstance(applicationContext))
        val verifiedEarnings = repo.getVerifiedEarningsOnce()
        AIWorkerNotificationHelper(applicationContext).sendDailyReport(verifiedEarnings)
        Result.success()
    }
}
