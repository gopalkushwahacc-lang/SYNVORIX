package com.aistudio.synvorix.kxmpzq.jarvis

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.UUID

enum class JarvisTaskCategory(val label: String) {
    OPEN_YOUTUBE("YouTube Launch & SEO Draft"),
    FIVERR_BID_PREP("Fiverr Proposal + Safe Launch"),
    BLOG_POST_PREP("Blog Article Draft + Blogger"),
    WEB_SEARCH("Google Web Search"),
    IN_APP_MUSIC_SEO("SYNVORIX Music + SEO Auto"),
    SYSTEM_SELF_HEAL("System Self-Heal & Diagnostics"),
    HONEST_BLOCKED("Policy / Safety Guardrail")
}

data class JarvisActionPlan(
    val originalCommand: String,
    val category: JarvisTaskCategory,
    val title: String,
    val extractedTopic: String,
    val launchUrl: String? = null,
    val clipboardTitle: String = "",
    val clipboardDraft: String = "",
    val spokenReplyHi: String,
    val policyNote: String = "",
    val isAllowed: Boolean = true
)

data class JarvisExecutionRecord(
    val id: String = "jrv_${UUID.randomUUID()}",
    val timeLabel: String = ApexDateTimeUtils.formatTime12Hour(),
    val commandText: String,
    val categoryLabel: String,
    val statusSummary: String,
    val copiedDraftPreview: String = "",
    val launchUrl: String? = null,
    val isSuccess: Boolean = true,
    val isWarning: Boolean = false
)

data class JarvisSelfHealReport(
    val cleanedTempFiles: Int,
    val freedBytes: Long,
    val shellSummary: String,
    val roomDbHealthy: Boolean,
    val optionalConfigNotes: List<String>
)

object JarvisAutomationEngine {

    private const val HISTORY_FILE = "synvorix_jarvis_history.json"
    private const val MAX_HISTORY = 40

    private val ILLEGAL_OR_UNSAFE_KEYWORDS = listOf(
        "hack", "crack", "fraud", "phishing", "spam", "bot click", "fake view",
        "otp bypass", "bank pin", "upi pin", "carding", "malware", "ddos",
        "हैक", "फ्रॉड", "स्पैम", "फर्जी"
    )

    private val IMPOSSIBLE_PHONE_BUILD_KEYWORDS = listOf(
        "apk build", "build apk", "compile apk", "github push", "git push",
        "एपीके बना", "एपीके बिल्ड", "गिटहब पुश"
    )

    fun planVoiceCommand(rawInput: String): JarvisActionPlan {
        val clean = rawInput.trim()
        val lower = clean.lowercase(Locale.ROOT)

        if (clean.isBlank()) {
            return JarvisActionPlan(
                originalCommand = rawInput,
                category = JarvisTaskCategory.SYSTEM_SELF_HEAL,
                title = "System Health & Auto-Heal Check",
                extractedTopic = "Full SYNVORIX check",
                spokenReplyHi = "बॉस, कोई अलग कमांड नहीं मिला, इसलिए सिस्टम हेल्थ और लोकल डायग्नोस्टिक्स चेक कर रहा हूँ।",
                policyNote = "Safe offline diagnostics ready."
            )
        }

        if (ILLEGAL_OR_UNSAFE_KEYWORDS.any { it in lower }) {
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.HONEST_BLOCKED,
                title = "Blocked: Unsafe / Illegal Request",
                extractedTopic = clean,
                spokenReplyHi = "माफ कीजिए बॉस, हैकिंग, स्पैम, फर्जी क्लिक या बैंकिंग फ्रॉड जैसे काम सुरक्षित और कानूनी नियमों के खिलाफ हैं, इसलिए यह नहीं किया जाएगा।",
                policyNote = "SYNVORIX JARVIS केवल कानूनी कमाई और सुरक्षित ऑटोमेशन ही चलाता है।",
                isAllowed = false
            )
        }

        if (IMPOSSIBLE_PHONE_BUILD_KEYWORDS.any { it in lower }) {
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.HONEST_BLOCKED,
                title = "Honest Limit: Phone APK Build / Git Push",
                extractedTopic = clean,
                spokenReplyHi = "सच्चाई यह है कि फोन के ऐप के अंदर JDK या Gradle न होने से नया APK बिल्ड या GitHub पुश नहीं हो सकता। इसलिए इसका झूठा आउटपुट नहीं दिखाया जाएगा।",
                policyNote = "APK एक्सपोर्ट और कोड बिल्ड केवल कंप्यूटर / AI Studio से ही संभव है।",
                isAllowed = false
            )
        }

        if (listOf("fix", "repair", "heal", "error", "crash", "dependency", "install", "ठीक", "सुधार").any { it in lower }) {
            val installRequested = "dependency" in lower || "install" in lower || "डिपेंडेंसी" in lower || "इंस्टॉल" in lower
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.SYSTEM_SELF_HEAL,
                title = "System Auto Self-Heal & Diagnostics",
                extractedTopic = clean,
                spokenReplyHi = if (installRequested) {
                    "फोन ऐप में बाहरी पैकेज या नई लाइब्रेरी रनटाइम पर इंस्टॉल करना Play Policy से प्रतिबंधित है, लेकिन मैं लोकल कैश, डेटाबेस और स्टोरेज डायग्नोस्टिक्स अभी ऑटो-ठीक कर रहा हूँ।"
                } else {
                    "सिस्टम सेल्फ-हील शुरू हो गया है — कैश क्लीनअप, स्टोरेज चेक और डेटाबेस रिपेयर बैकग्राउंड में चल रहा है।"
                },
                policyNote = if (installRequested) {
                    "Android / Play Policy Note: सभी कोड लाइब्रेरीज़ APK में पहले से शामिल होती हैं; रनटाइम पर बाहरी .dex/.jar/pip पैकेज इंस्टॉल नहीं होते। Self-Heal केवल लोकल स्टोरेज, डेटाबेस और सेटिंग्स चेक करता है।"
                } else {
                    "Safe Local Recovery Active"
                }
            )
        }

        if (listOf("fiverr", "bid", "freelance", "client", "फाइवर", "बिड").any { it in lower }) {
            val topic = extractCleanTopic(clean, listOf("fiverr", "पर", "बिड", "करो", "bid", "open", "खोलो", "for", "on"))
                .ifBlank { "Android Jetpack Compose & AI Automation App" }
            val encoded = encodeQuery(topic)
            val draft = buildFiverrProposalDraft(topic)
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.FIVERR_BID_PREP,
                title = "Fiverr Bid Draft Copied + Safe Open",
                extractedTopic = topic,
                launchUrl = "https://www.fiverr.com/search/gigs?query=$encoded",
                clipboardTitle = "Fiverr Proposal ($topic)",
                clipboardDraft = draft,
                spokenReplyHi = "बॉस, '$topic' के लिए प्रोफेशनल Fiverr प्रपोजल क्लिपबोर्ड में कॉपी कर दिया है। Fiverr खोलने के बाद खुद जांचकर Paste और Bid दबाएं — बिना आपकी मंज़ूरी कोई बटन ऑटो-क्लिक नहीं होगा।",
                policyNote = "Play Policy Safe: दूसरे ऐप के अंदर ऑटो-क्लिक (Accessibility Bot) अकाउंट बैन करा सकता है, इसलिए ड्राफ्ट कॉपी करके सुरक्षित ब्राउज़र लॉन्च किया जाता है।"
            )
        }

        if (listOf("blog", "post", "article", "blogger", "wordpress", "ब्लॉग", "पोस्ट").any { it in lower }) {
            val topic = extractCleanTopic(clean, listOf("blog", "post", "पर", "पोस्ट", "डालो", "लिखो", "ब्लॉग", "create", "write"))
                .ifBlank { "Top Legal AI Tools to Boost Daily Freelance Income" }
            val draft = buildBlogDraft(topic)
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.BLOG_POST_PREP,
                title = "SEO Blog Draft Copied + Blogger Open",
                extractedTopic = topic,
                launchUrl = "https://www.blogger.com",
                clipboardTitle = "SEO Blog Article ($topic)",
                clipboardDraft = draft,
                spokenReplyHi = "बॉस, '$topic' पर SEO ब्लॉग पोस्ट तैयार करके क्लिपबोर्ड में कॉपी कर दी है। अब Blogger खोलकर Paste और Publish खुद कन्फर्म करें।"
            )
        }

        if (listOf("music", "song", "dj", "remix", "गाना", "म्यूजिक").any { it in lower }) {
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.IN_APP_MUSIC_SEO,
                title = "SYNVORIX Music Studio + SEO Auto",
                extractedTopic = clean,
                spokenReplyHi = "SYNVORIX Music Studio और YouTube SEO बैकग्राउंड में चालू कर रहा हूँ। तैयार होने पर नोटिफिकेशन मिल जाएगा।"
            )
        }

        if (listOf("youtube", "yt", "upload", "यूट्यूब", "अपलोड").any { it in lower }) {
            val isUploadIntent = "upload" in lower || "अपलोड" in lower || "studio" in lower
            val topic = extractCleanTopic(clean, listOf("youtube", "yt", "खोलो", "open", "पर", "सर्च", "search", "upload", "अपलोड"))
                .ifBlank { "AI Automation Income India" }
            val url = if (isUploadIntent) {
                "https://studio.youtube.com"
            } else {
                "https://www.youtube.com/results?search_query=${encodeQuery(topic)}"
            }
            val draft = buildYoutubeSeoDraft(topic)
            return JarvisActionPlan(
                originalCommand = clean,
                category = JarvisTaskCategory.OPEN_YOUTUBE,
                title = if (isUploadIntent) "YouTube Studio + Upload Metadata Ready" else "YouTube Search: $topic",
                extractedTopic = topic,
                launchUrl = url,
                clipboardTitle = "YouTube Title & Tags ($topic)",
                clipboardDraft = draft,
                spokenReplyHi = if (isUploadIntent) {
                    "YouTube टाइटल, डिस्क्रिप्शन और टैग्स कॉपी हो गए हैं। अगर Vault में YouTube Key डाली है तो SYNVORIX से सीधे अपलोड भी कर सकते हैं, या YouTube Studio खोलकर Paste करें।"
                } else {
                    "YouTube पर '$topic' की सर्च और तैयार SEO टैग्स लेकर लॉन्च कर रहा हूँ।"
                }
            )
        }

        // Default safe search / earning research intent
        val queryTopic = extractCleanTopic(clean, listOf("search", "google", "सर्च", "खोजो", "करो", "open"))
            .ifBlank { clean }
        return JarvisActionPlan(
            originalCommand = clean,
            category = JarvisTaskCategory.WEB_SEARCH,
            title = "Safe Web Search: $queryTopic",
            extractedTopic = queryTopic,
            launchUrl = "https://www.google.com/search?q=${encodeQuery(queryTopic)}",
            clipboardTitle = "Search Query",
            clipboardDraft = queryTopic,
            spokenReplyHi = "'$queryTopic' को Google सर्च में खोल रहा हूँ और क्वेरी क्लिपबोर्ड में कॉपी कर दी है।"
        )
    }

    fun copyDraftToClipboard(context: Context, label: String, text: String): Boolean {
        if (text.isBlank()) return false
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return false
            clipboard.setPrimaryClip(ClipData.newPlainText(label.ifBlank { "SYNVORIX Draft" }, text))
            true
        }.getOrDefault(false)
    }

    fun openExternalUrlSafe(context: Context, url: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun runSelfHealDiagnostics(
        context: Context,
        repository: SynvorixRepository,
        userId: String,
        aiKeyStatus: AiKeyStatus,
        youtubeStatus: YouTubeConnectStatus
    ): JarvisSelfHealReport {
        val cleanup = withContext(Dispatchers.IO) {
            var count = 0
            var freed = 0L
            val cutoffMs = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
            context.cacheDir.listFiles()?.forEach { f ->
                if (f.isFile && (f.name.endsWith(".tmp") || f.lastModified() < cutoffMs)) {
                    val len = f.length()
                    if (runCatching { f.delete() }.getOrDefault(false)) {
                        count++
                        freed += len
                    }
                }
            }
            count to freed
        }

        val freeMb = (context.filesDir.usableSpace / (1024L * 1024L)).coerceAtLeast(0L)
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "arm64" }
        val shellSummary = "Device ABI: $abi | Free App Storage: $freeMb MB"

        val dbHealthy = repository.ensureInitialEmpireSeeded(userId, "Commander").isSuccess

        val notes = mutableListOf<String>()
        if (!aiKeyStatus.hasKey) {
            notes += "Gemini API Key वैकल्पिक है (अभी कस्टम Key नहीं डाली गई — Control Center में डाल सकते हैं)।"
        }
        if (!youtubeStatus.isUploadReady) {
            notes += "YouTube Auto-Upload OAuth Token नहीं है (बिना Key भी लोकल वीडियो सेव काम करता है)।"
        }
        if (!SynvorixNotificationHelper.hasNotificationPermission(context)) {
            notes += "POST_NOTIFICATIONS अनुमति अभी बंद है — अलर्ट के लिए चालू करें।"
        }
        if (notes.isEmpty()) {
            notes += "सभी वैकल्पिक सेटिंग्स और अनुमतियां सही हैं।"
        }

        return JarvisSelfHealReport(
            cleanedTempFiles = cleanup.first,
            freedBytes = cleanup.second,
            shellSummary = shellSummary,
            roomDbHealthy = dbHealthy,
            optionalConfigNotes = notes
        )
    }

    suspend fun loadHistory(context: Context): List<JarvisExecutionRecord> = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, HISTORY_FILE)
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                JarvisExecutionRecord(
                    id = obj.optString("id", "jrv_$i"),
                    timeLabel = ApexDateTimeUtils.normalizeLegacyTimeLabel(obj.optString("timeLabel", "")),
                    commandText = obj.optString("commandText", ""),
                    categoryLabel = obj.optString("categoryLabel", ""),
                    statusSummary = obj.optString("statusSummary", ""),
                    copiedDraftPreview = obj.optString("copiedDraftPreview", ""),
                    launchUrl = obj.optString("launchUrl", "").takeIf { it.isNotBlank() },
                    isSuccess = obj.optBoolean("isSuccess", true),
                    isWarning = obj.optBoolean("isWarning", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveHistory(context: Context, entries: List<JarvisExecutionRecord>) = withContext(Dispatchers.IO) {
        val file = File(context.filesDir, HISTORY_FILE)
        runCatching {
            val arr = JSONArray()
            entries.take(MAX_HISTORY).forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("timeLabel", entry.timeLabel)
                        put("commandText", entry.commandText)
                        put("categoryLabel", entry.categoryLabel)
                        put("statusSummary", entry.statusSummary)
                        put("copiedDraftPreview", entry.copiedDraftPreview.take(800))
                        put("launchUrl", entry.launchUrl.orEmpty())
                        put("isSuccess", entry.isSuccess)
                        put("isWarning", entry.isWarning)
                    }
                )
            }
            file.writeText(arr.toString())
        }
    }

    private fun extractCleanTopic(raw: String, stopTokens: List<String>): String {
        var result = raw
        stopTokens.forEach { token ->
            result = result.replace(Regex("(^|\\s)${Regex.escape(token)}($|\\s)", RegexOption.IGNORE_CASE), " ")
        }
        return result.replace(Regex("\\s+"), " ").trim()
    }

    private fun encodeQuery(query: String): String =
        runCatching { URLEncoder.encode(query, "UTF-8") }.getOrDefault(query.replace(" ", "+"))

    fun buildFiverrProposalDraft(topic: String): String = """
        Hi there! I carefully reviewed your requirement for "$topic".
        Here is how I will deliver clean, production-ready results:
        1. Clear architecture & fast milestone delivery
        2. Clean, maintainable implementation with full testing
        3. Responsive communication & revisions included
        Let's discuss your exact timeline and goals so we can start right away!
    """.trimIndent()

    fun buildBlogDraft(topic: String): String = """
        # $topic — Complete Practical Guide

        ## Introduction
        Understanding $topic can help creators and freelancers save hours every week while building consistent digital income streams safely.

        ## Key Action Steps
        1. Define one focused problem and target audience.
        2. Use AI workflows for drafting, SEO optimization, and quality review.
        3. Publish consistently and track audience engagement metrics.

        ## Conclusion
        Start small, verify quality manually before publishing, and scale what works best.
    """.trimIndent()

    fun buildYoutubeSeoDraft(topic: String): String = """
        Title: $topic | Step-by-Step Practical Guide (2026)
        Description: Learn how $topic works in simple steps with real examples and zero hype.
        Tags: $topic, ai automation, productivity hindi, freelance guide, synvorix
    """.trimIndent()
}
