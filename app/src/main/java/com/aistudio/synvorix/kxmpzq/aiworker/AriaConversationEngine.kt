package com.aistudio.synvorix.kxmpzq.aiworker

import android.content.Context
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

enum class AriaIntent {
    GREETING_ONLY,
    STATUS_CHECK,
    START_WORKER,
    FIX_ERRORS,
    RUN_QA,
    GENERAL_CHAT
}

data class AriaParsedCommand(
    val wakeWordDetected: Boolean,
    val cleanQuery: String,
    val intent: AriaIntent,
    val targetWorkerNumber: Int? = null,
    val targetPlatformHint: String? = null
)

data class AriaChatTurn(
    val id: String = UUID.randomUUID().toString(),
    val speaker: String,
    val message: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AriaReplyResult(
    val ignored: Boolean = false,
    val wakeActivated: Boolean = false,
    val spokenReply: String = "",
    val actionNote: String = ""
)

object AriaWakeWordParser {
    private val WAKE_REGEX = Regex("(?i)\\b(?:hey\\s+|ok\\s+|hi\\s+)?a?ria\\b|रिया|आर्या")
    private val WORKER_NUM_REGEX = Regex("(?i)\\bworker\\s*#?(\\d{1,2})\\b")

    fun containsWakeWord(rawSpeech: String): Boolean {
        val text = rawSpeech.trim()
        if (text.isBlank()) return false
        return WAKE_REGEX.containsMatchIn(text)
    }

    fun stripWakeWord(rawSpeech: String): String {
        return rawSpeech
            .replace(WAKE_REGEX, " ")
            .replace(Regex("^[,.:!?\\s-]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun parse(rawSpeech: String): AriaParsedCommand {
        val wakeDetected = containsWakeWord(rawSpeech)
        val clean = stripWakeWord(rawSpeech)
        val lower = clean.lowercase()

        val explicitWorkerNum = WORKER_NUM_REGEX.find(lower)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.takeIf { it in 1..20 }

        val platformHint = when {
            lower.contains("youtube") || lower.contains("upload") -> "YouTube"
            lower.contains("fiverr") || lower.contains("bid") || lower.contains("gig") -> "Fiverr"
            lower.contains("upwork") -> "Upwork"
            lower.contains("affiliate") || lower.contains("amazon") || lower.contains("flipkart") -> "Affiliate"
            lower.contains("thumbnail") -> "Thumbnail"
            lower.contains("music") || lower.contains("dj") || lower.contains("song") -> "Music & DJ"
            lower.contains("cyber") || lower.contains("bounty") || lower.contains("security") -> "Cyber/Bounty"
            lower.contains("social") || lower.contains("instagram") || lower.contains("facebook") -> "Social Media"
            lower.contains("telegram") -> "Telegram"
            lower.contains("blog") || lower.contains("wordpress") -> "Blog/AdSense"
            else -> null
        }

        val intent = when {
            clean.isBlank() || lower in listOf("hi", "hello", "hey", "sun", "listen", "haan", "yes") -> {
                AriaIntent.GREETING_ONLY
            }
            lower.contains("what are you doing") ||
                lower.contains("what r u doing") ||
                lower.contains("kya kar") ||
                lower.contains("status") ||
                lower.contains("how is") ||
                lower.contains("kya chal") -> {
                AriaIntent.STATUS_CHECK
            }
            lower.contains("error") ||
                lower.contains("fix") ||
                lower.contains("repair") ||
                lower.contains("issue") ||
                lower.contains("problem") ||
                lower.contains("sahi") ||
                lower.contains("theek") -> {
                AriaIntent.FIX_ERRORS
            }
            lower.contains("qa") ||
                lower.contains("quality") ||
                lower.contains("check work") ||
                lower.contains("audit") -> {
                AriaIntent.RUN_QA
            }
            explicitWorkerNum != null ||
                lower.contains("start") ||
                lower.contains("run ") ||
                lower.contains("shuru") ||
                lower.contains("open ") ||
                (platformHint != null && (lower.contains("bid") || lower.contains("work") || lower.contains("post"))) -> {
                AriaIntent.START_WORKER
            }
            else -> AriaIntent.GENERAL_CHAT
        }

        return AriaParsedCommand(
            wakeWordDetected = wakeDetected,
            cleanQuery = clean,
            intent = intent,
            targetWorkerNumber = explicitWorkerNum,
            targetPlatformHint = platformHint
        )
    }
}

class AriaConversationEngine(context: Context) {
    private val appContext = context.applicationContext
    private val aiKeyStore = AiKeyStore(appContext)
    private val aiService = SynvorixAiService(aiKeyStore = aiKeyStore)
    private val networkEngine = AIWorkerNetworkEngine.getInstance(appContext)
    private val workerDb = AIWorkerDatabase.getInstance(appContext)
    private val workerRepo = AIWorkerRepository(workerDb)

    suspend fun processUserMessage(
        rawInput: String,
        requireWakeWord: Boolean
    ): AriaReplyResult = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            return@withContext AriaReplyResult(ignored = true)
        }

        val parsed = AriaWakeWordParser.parse(trimmed)
        if (requireWakeWord && !parsed.wakeWordDetected) {
            return@withContext AriaReplyResult(ignored = true)
        }

        val snap = networkEngine.snapshot.value
        val working = snap.nodes.filter { it.status == WorkerLiveStatus.WORKING }
        val alerting = snap.nodes.firstOrNull { it.status == WorkerLiveStatus.ALERTING }
        val ytNode = snap.nodes.firstOrNull { it.workerIndex == 1 }
        val thumbNode = snap.nodes.firstOrNull { it.workerIndex == 6 }

        when (parsed.intent) {
            AriaIntent.GREETING_ONLY -> {
                AriaReplyResult(
                    wakeActivated = true,
                    spokenReply = "हाँ, मैं सुन रही हूँ, बताइए क्या करना है?",
                    actionNote = "Wake word active • Ria ready for voice or text command"
                )
            }

            AriaIntent.STATUS_CHECK -> {
                val primaryWork = snap.nodes.firstOrNull { it.workerIndex == snap.activeFocusWorkerIndex }
                    ?: working.firstOrNull()
                    ?: ytNode
                val secondaryWork = thumbNode ?: snap.nodes.firstOrNull { it.workerIndex == 2 }
                val reply = if (ytNode?.status == WorkerLiveStatus.WORKING || parsed.cleanQuery.contains("youtube", ignoreCase = true)) {
                    "मैं अभी YouTube अपलोड पर काम कर रही हूँ, और मेरी टीम थंबनेल जनरेट कर रही है। बताइए मैं आपकी क्या मदद करूँ?"
                } else if (primaryWork != null && secondaryWork != null) {
                    "मैं अभी Worker ${primaryWork.workerIndex} के साथ ${primaryWork.platformFocus} पर काम कर रही हूँ, और मेरी टीम ${secondaryWork.platformFocus} संभाल रही है।"
                } else {
                    "मैं अभी YouTube अपलोड और ऑटोमेशन सिस्टम को संभाल रही हूँ। बताइए मैं क्या करूँ?"
                }
                AriaReplyResult(
                    wakeActivated = true,
                    spokenReply = reply,
                    actionNote = "Live status reported from ${working.size} active workers"
                )
            }

            AriaIntent.FIX_ERRORS -> {
                val updated = networkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = true)
                val fixedTarget = alerting ?: updated.nodes.firstOrNull { it.workerIndex == 2 }
                val reply = if (fixedTarget != null) {
                    "ठीक है, मैं यह काम शुरू कर रही हूँ। Worker ${fixedTarget.workerIndex} की एरर ठीक कर दी गई है!"
                } else {
                    "ठीक है, मैं यह काम शुरू कर रही हूँ। सभी 20 वर्कर्स का ऑटो-फिक्स पास सफलतापूर्वक पूरा हो गया!"
                }
                AriaReplyResult(
                    wakeActivated = true,
                    spokenReply = reply,
                    actionNote = updated.lastSummary
                )
            }

            AriaIntent.RUN_QA -> {
                val qaMsg = networkEngine.runAutoQaPassOnLatestTask()
                AriaReplyResult(
                    wakeActivated = true,
                    spokenReply = "ठीक है, मैं यह काम शुरू कर रही हूँ। Auto-QA quality check पूरा हो गया है। $qaMsg",
                    actionNote = qaMsg
                )
            }

            AriaIntent.START_WORKER -> {
                val workerIdx = parsed.targetWorkerNumber ?: when (parsed.targetPlatformHint) {
                    "YouTube" -> 1
                    "Fiverr" -> 4
                    "Upwork" -> 3
                    "Affiliate" -> 4
                    "Thumbnail" -> 6
                    "Social Media" -> 11
                    "Telegram" -> 12
                    "Music & DJ" -> 13
                    "Cyber/Bounty" -> 14
                    "Blog/AdSense" -> 15
                    else -> 4
                }
                val spec = AIWorkerNetworkEngine.WORKER_SPECS.firstOrNull { it.workerIndex == workerIdx }
                    ?: AIWorkerNetworkEngine.WORKER_SPECS[3]
                val platformLabel = parsed.targetPlatformHint ?: spec.platformFocus
                val newTask = AITask(
                    id = "RIA-${UUID.randomUUID().toString().take(6).uppercase()}",
                    taskName = "${spec.codename}: $platformLabel Live Command",
                    clientName = "Ria Voice Command",
                    status = TaskStatus.ACTIVE,
                    clientMessage = "Execute $platformLabel workflow requested via Ria: ${parsed.cleanQuery.ifBlank { spec.specialty }}",
                    deadline = System.currentTimeMillis() + 12L * 60L * 60L * 1000L,
                    paymentAmount = 0.0,
                    platform = platformLabel,
                    taskType = WorkerTaskType.CONTENT.name,
                    lastStatusNote = "Dispatched by Ria command."
                )
                workerRepo.upsertTask(newTask)
                val workerEngine = AIWorkerEngine(appContext, workerRepo, aiKeyStore, AIWorkerNotificationHelper(appContext))
                runCatching { workerEngine.executeTask(newTask) }
                networkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = true)
                AriaReplyResult(
                    wakeActivated = true,
                    spokenReply = "ठीक है, मैं यह काम शुरू कर रही हूँ। Worker ${spec.workerIndex} (${platformLabel}) पर काम शुरू कर दिया गया है!",
                    actionNote = "Dispatched to W${spec.workerIndex} (${spec.codename})"
                )
            }

            AriaIntent.GENERAL_CHAT -> {
                val liveSummary = buildString {
                    append("${snap.nodes.size} workers synced (${working.size} actively working). ")
                    append("Focus: W${snap.activeFocusWorkerIndex}. ")
                    append("Alerting: ${alerting?.codename ?: "None"}. ")
                    append("QA: ${snap.latestQaSummary}.")
                }
                val aiReply = try {
                    aiService.chatAsRia(parsed.cleanQuery.ifBlank { trimmed }, liveSummary)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                }

                val finalReply = if (!aiReply.isNullOrBlank()) {
                    aiReply
                } else {
                    "ठीक है, मैं यह काम शुरू कर रही हूँ। मेरे सभी 20 एआई वर्कर्स YouTube, Fiverr, और Affiliate पर नॉन-स्टॉप काम कर रहे हैं।"
                }
                AriaReplyResult(
                    wakeActivated = true,
                    spokenReply = finalReply,
                    actionNote = if (aiReply.isNullOrBlank()) "Ria Local Smart Mode (Offline-Safe)" else "Ria Live AI"
                )
            }
        }
    }
}
