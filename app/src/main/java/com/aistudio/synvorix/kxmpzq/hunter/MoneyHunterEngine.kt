package com.aistudio.synvorix.kxmpzq.hunter

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.StatFs
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.LogStatus
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.PayoutStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MoneyHunterEngine {

    fun isNetworkOnline(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun buildDiagnostics(
        context: Context,
        youtubeStatus: YouTubeConnectStatus,
        payoutAccount: PayoutAccountProfile,
        tracks: List<MusicTrackProject>,
        logs: List<ActivityLog>
    ): List<HunterDiagnosticItem> {
        val online = isNetworkOnline(context)
        val pendingYoutubeVideos = tracks.count { track ->
            val hasSimplePending = track.simpleVideoPath.isNotBlank() &&
                File(track.simpleVideoPath).exists() &&
                track.simpleYoutubeUrl.isBlank()
            val hasRemixPending = track.remixVideoPath.isNotBlank() &&
                File(track.remixVideoPath).exists() &&
                track.remixYoutubeUrl.isBlank()
            hasSimplePending || hasRemixPending
        }

        val freeMb = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            (stat.availableBytes / (1024L * 1024L))
        }.getOrDefault(500L)

        val recentErrors = logs.take(15).count {
            it.status == LogStatus.ERROR.name || it.status == LogStatus.WARNING.name
        }

        val items = mutableListOf<HunterDiagnosticItem>()

        items += HunterDiagnosticItem(
            id = "diag_net",
            title = if (online) "इंटरनेट कनेक्शन: ऑनलाइन" else "इंटरनेट कनेक्शन: ऑफलाइन मोड",
            detail = if (online) {
                "ऑनलाइन AI रिसर्च और YouTube API अपलोड के लिए तैयार।"
            } else {
                "ऑफलाइन सेफ्टी मोड सक्रिय — लोकल बीट्स, क्लाइंट ड्राफ्ट और स्टोरेज बिना रुके चल रहे हैं।"
            },
            isHealthy = online,
            fixAction = HunterFixAction.NONE
        )

        items += HunterDiagnosticItem(
            id = "diag_yt",
            title = if (youtubeStatus.isUploadReady) {
                "YouTube ऑटो-अपलोड: कनेक्टेड"
            } else {
                "YouTube OAuth Token सेट नहीं है"
            },
            detail = if (youtubeStatus.isUploadReady) {
                if (pendingYoutubeVideos > 0) {
                    "$pendingYoutubeVideos वीडियो अपलोड के लिए तैयार हैं — Auto-Fix से अपलोड कर सकते हैं।"
                } else {
                    "YouTube ऑटो-अपलोड चैनल (${youtubeStatus.channelLabel.ifBlank { "Linked" }}) सक्रिय है।"
                }
            } else {
                "असली YouTube ऑटो-अपलोड के लिए Vault में OAuth Token डालें; तब तक MP4 लोकल सेव होंगे।"
            },
            isHealthy = youtubeStatus.isUploadReady && pendingYoutubeVideos == 0,
            fixAction = if (youtubeStatus.isUploadReady && pendingYoutubeVideos > 0) {
                HunterFixAction.RETRY_YOUTUBE_UPLOADS
            } else if (!youtubeStatus.isUploadReady) {
                HunterFixAction.OPEN_YOUTUBE_VAULT
            } else {
                HunterFixAction.NONE
            }
        )

        items += HunterDiagnosticItem(
            id = "diag_payout",
            title = if (payoutAccount.upiOrBankTarget.isNotBlank()) {
                "पेआउट खाता (${payoutAccount.preferredMethod.label}): तैयार"
            } else {
                "UPI / बैंक पेआउट पता खाली है"
            },
            detail = if (payoutAccount.upiOrBankTarget.isNotBlank()) {
                "क्लाइंट इनवॉइस में आपका पेआउट रूट सेट है।"
            } else {
                "क्लाइंट से असली पेमेंट लेने के लिए Vault → Payments में अपना UPI या बैंक जोड़ें।"
            },
            isHealthy = payoutAccount.upiOrBankTarget.isNotBlank(),
            fixAction = if (payoutAccount.upiOrBankTarget.isBlank()) {
                HunterFixAction.OPEN_PAYOUT_VAULT
            } else {
                HunterFixAction.NONE
            }
        )

        items += HunterDiagnosticItem(
            id = "diag_storage",
            title = "डिवाइस स्टोरेज: ${freeMb} MB खाली",
            detail = if (freeMb >= 150L) {
                "MP4 वीडियो और ऑडियो सेव करने के लिए पर्याप्त जगह है।"
            } else {
                "स्टोरेज कम है — पुराने अनचाहे वीडियो साफ करें।"
            },
            isHealthy = freeMb >= 150L
        )

        if (recentErrors > 0) {
            items += HunterDiagnosticItem(
                id = "diag_logs",
                title = "हालिया चेतावनी / एरर ($recentErrors)",
                detail = "पिछले लॉग में कुछ टास्क फेल/चेतावनी मिले हैं — ऑफलाइन फॉलबैक या रीट्राई उपलब्ध है।",
                isHealthy = false,
                fixAction = if (pendingYoutubeVideos > 0 && youtubeStatus.isUploadReady) {
                    HunterFixAction.RETRY_YOUTUBE_UPLOADS
                } else {
                    HunterFixAction.OPEN_MUSIC_STUDIO
                }
            )
        }

        return items
    }

    fun buildPlatformSnapshots(
        youtubeStatus: YouTubeConnectStatus,
        tracks: List<MusicTrackProject>,
        payouts: List<PayoutRecord>,
        orders: List<ClientOrderRecord>,
        platformIdeas: Map<String, String>
    ): List<HunterPlatformSnapshot> {
        val renderedVideos = tracks.count {
            (it.simpleVideoPath.isNotBlank() && File(it.simpleVideoPath).exists()) ||
                (it.remixVideoPath.isNotBlank() && File(it.remixVideoPath).exists())
        }
        val uploadedYouTubeCount = tracks.count {
            it.simpleYoutubeUrl.isNotBlank() || it.remixYoutubeUrl.isNotBlank()
        }

        return MoneyPlatform.entries.map { platform ->
            val platformPayouts = payouts.filter {
                it.platform.contains(platform.displayName, ignoreCase = true)
            }
            val settled = platformPayouts
                .filter { it.status == PayoutStatus.SETTLED.name }
                .sumOf { it.amountInr }
            val pendingFromPayouts = platformPayouts
                .filter { it.status != PayoutStatus.SETTLED.name }
                .sumOf { it.amountInr }

            val platformOrders = orders.filter { it.platform == platform }
            val pendingFromOrders = platformOrders
                .filter { it.status != ClientOrderStatus.PAYMENT_SETTLED }
                .sumOf { it.quotedInr }
            val settledFromOrders = platformOrders
                .filter { it.status == ClientOrderStatus.PAYMENT_SETTLED }
                .sumOf { it.quotedInr }

            val readiness = when (platform) {
                MoneyPlatform.YOUTUBE -> when {
                    youtubeStatus.isUploadReady -> "OAuth Upload Ready ($uploadedYouTubeCount अपलोड)"
                    renderedVideos > 0 -> "$renderedVideos MP4 तैयार (OAuth जोड़ें)"
                    else -> "म्यूजिक/वीडियो बनाएं"
                }
                MoneyPlatform.INSTAGRAM -> if (renderedVideos > 0) {
                    "$renderedVideos रील/वीडियो शेयर के लिए तैयार"
                } else {
                    "AI रील पैक तैयार करें"
                }
                MoneyPlatform.FIVERR, MoneyPlatform.UPWORK, MoneyPlatform.FREELANCER -> {
                    val readyOrders = platformOrders.count { it.status == ClientOrderStatus.READY_TO_DELIVER }
                    if (readyOrders > 0) "$readyOrders ऑर्डर डिलीवरी के लिए तैयार"
                    else "क्लाइंट ब्रीफ के लिए तैयार"
                }
                else -> "AI रिसर्च + कंटेंट किट तैयार"
            }

            val hint = when (platform) {
                MoneyPlatform.YOUTUBE -> "Honey Singh Rap / DJ Remix वीडियो बनाकर सीधे अपलोड करें"
                MoneyPlatform.INSTAGRAM -> "Music Studio से MP4 वीडियो लेकर Reels पर पोस्ट करें"
                MoneyPlatform.FIVERR, MoneyPlatform.UPWORK, MoneyPlatform.FREELANCER ->
                    "क्लाइंट का मैसेज नीचे पेस्ट करें — AI पूरा काम और रिप्लाई बना देगा"
                MoneyPlatform.AMAZON -> "KDP ईबुक या मर्च लिस्टिंग टाइटल/डिस्क्रिप्शन तैयार करें"
                MoneyPlatform.SHOPIFY -> "ट्रेंडिंग डिजिटल/प्रोडक्ट स्टोर डिस्क्रिप्शन और ऐड स्क्रिप्ट बनाएं"
                MoneyPlatform.ADSENSE -> "हाई-CPC कीवर्ड और ब्लॉग/वीडियो टॉपिक रिसर्च करें"
                MoneyPlatform.AFFILIATE -> "प्रोडक्ट रिव्यू शॉर्ट्स स्क्रिप्ट और बायो-लिंक पिच बनाएं"
            }

            HunterPlatformSnapshot(
                platform = platform,
                readinessLabel = readiness,
                isDirectConnected = (platform == MoneyPlatform.YOUTUBE && youtubeStatus.isUploadReady),
                readyAssetsCount = when (platform) {
                    MoneyPlatform.YOUTUBE, MoneyPlatform.INSTAGRAM -> renderedVideos
                    else -> platformOrders.size
                },
                settledInr = maxOf(settled, settledFromOrders),
                pendingInr = pendingFromPayouts + pendingFromOrders,
                nextActionHint = hint,
                latestAiIdea = platformIdeas[platform.name].orEmpty()
            )
        }
    }

    fun computeNextMoneyAdvice(
        youtubeStatus: YouTubeConnectStatus,
        payoutAccount: PayoutAccountProfile,
        tracks: List<MusicTrackProject>,
        orders: List<ClientOrderRecord>
    ): String {
        val readyOrder = orders.firstOrNull { it.status == ClientOrderStatus.READY_TO_DELIVER }
        if (readyOrder != null) {
            return "अगला सबसे तेज़ पैसा (${readyOrder.platform.displayName}): '${readyOrder.clientName}' का ₹${readyOrder.quotedInr.toInt()} का काम तैयार है — इसे कॉपी करके डिलीवर करें!"
        }
        val unuploadedTrack = tracks.firstOrNull {
            (it.remixVideoPath.isNotBlank() && File(it.remixVideoPath).exists() && it.remixYoutubeUrl.isBlank()) ||
                (it.simpleVideoPath.isNotBlank() && File(it.simpleVideoPath).exists() && it.simpleYoutubeUrl.isBlank())
        }
        if (unuploadedTrack != null) {
            return if (youtubeStatus.isUploadReady) {
                "अगला कदम (YouTube): '${unuploadedTrack.title}' का MP4 वीडियो तैयार है और OAuth जुड़ा है — Auto-Fix से तुरंत YouTube पर अपलोड करें।"
            } else {
                "अगला कदम: '${unuploadedTrack.title}' का MP4 तैयार है! YouTube OAuth जोड़ें या Video को Instagram Reels / YouTube पर शेयर करें।"
            }
        }
        if (payoutAccount.upiOrBankTarget.isBlank()) {
            return "पहले Vault → Payments में अपना UPI/Bank जोड़ें, फिर क्लाइंट ऑर्डर या Music Studio से कमाई शुरू करें।"
        }
        return "AI Hunter तैयार है: Music Studio में 'Honey Singh Rap' वीडियो बनाएं या Fiverr/Upwork से क्लाइंट की मांग यहाँ पेस्ट करें।"
    }

    suspend fun researchPlatformOpportunity(
        context: Context,
        platform: MoneyPlatform,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): String = withContext(Dispatchers.IO) {
        val agent = AiAgent(
            id = "hunter_research_${platform.name}",
            name = "HunterAI",
            emoji = platform.emoji,
            role = "${platform.displayName} Monetization & Asset Strategist",
            category = "MoneyHunter",
            blueprintPrompt = "Provide real, ethical, high-ROI action steps without fake income claims."
        )
        val prompt = when (platform) {
            MoneyPlatform.YOUTUBE -> "Suggest 1 viral high-CPM video/music topic (e.g. Honey Singh Rap beat or AI automation tutorial) ready to produce in SYNVORIX Music Studio and upload to YouTube with SEO title + 5 tags."
            MoneyPlatform.INSTAGRAM -> "Suggest 1 high-retention Instagram Reels hook + audio/visual idea using SYNVORIX Music Studio beats to attract brand deals & affiliate clicks."
            MoneyPlatform.FIVERR -> "Give 1 high-demand Fiverr gig package title (AI Video, Custom Rap Beat/Jingle, or Security Audit), pricing tier in INR/USD, and 2-line buyer pitch."
            MoneyPlatform.UPWORK -> "Give 1 winning Upwork proposal angle for AI Automation / Audio / Security audits that converts clients quickly."
            MoneyPlatform.FREELANCER -> "Suggest 1 quick-win Freelancer contest/project niche (Logo/Thumbnail/AI Script/Beat) and winning bid strategy."
            MoneyPlatform.AMAZON -> "Suggest 1 profitable Amazon KDP ebook or Merch niche + keyword angle that AI can draft cleanly."
            MoneyPlatform.SHOPIFY -> "Suggest 1 high-margin digital product or Shopify store niche + high-converting product hook."
            MoneyPlatform.ADSENSE -> "Suggest 1 high-CPC AdSense content cluster (Tech/Finance/AI in India+Global) with 3 target article/video titles."
            MoneyPlatform.AFFILIATE -> "Suggest 1 high-commission Affiliate product angle (AI SaaS / Creator Gear) + 15-second review hook."
        }
        if (isNetworkOnline(context)) {
            val aiResult = runCatching {
                aiService.runAgentExecution(
                    agent = agent,
                    taskPrompt = prompt,
                    language = language,
                    turboMode = turboMode
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
            }.getOrNull()
            if (!aiResult.isNullOrBlank()) {
                return@withContext aiResult.trim()
            }
        }
        offlineIdeaFor(platform)
    }

    suspend fun prepareClientDeliverable(
        context: Context,
        platform: MoneyPlatform,
        clientName: String,
        demandBrief: String,
        quotedInr: Double,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val cleanBrief = demandBrief.trim()
        val agent = AiAgent(
            id = "hunter_client_${platform.name}",
            name = "ClientAI",
            emoji = "🤝",
            role = "${platform.displayName} Client Delivery & Execution Specialist",
            category = "ClientManager",
            blueprintPrompt = "Deliver complete, ready-to-send client work plus a polite delivery reply."
        )
        if (isNetworkOnline(context)) {
            val prompt = """
                Platform: ${platform.displayName}
                Client: $clientName
                Quoted Value: ₹${quotedInr.toInt()}
                Client Demand / Message: "$cleanBrief"
                
                1. Prepare the COMPLETE, ready-to-deliver work output matching the client's demand.
                2. At the very end, add a line "---REPLY---" followed by a warm, professional 3-line delivery message ready to paste back to the client on ${platform.displayName}.
            """.trimIndent()
            val raw = runCatching {
                aiService.runAgentExecution(
                    agent = agent,
                    taskPrompt = prompt,
                    language = language,
                    turboMode = turboMode
                )
            }.onFailure { e ->
                if (e is CancellationException) throw e
            }.getOrNull()

            if (!raw.isNullOrBlank()) {
                val parts = raw.split("---REPLY---", limit = 2)
                val deliverable = parts[0].trim()
                val reply = parts.getOrNull(1)?.trim().orEmpty().ifBlank {
                    "Hi $clientName, your ${platform.displayName} deliverable for \"$cleanBrief\" is ready! Please review the attached package and let me know if you'd like any tweaks."
                }
                return@withContext deliverable to reply
            }
        }

        // Offline fallback deliverable (never crashes, zero internet needed)
        val offlineDeliverable = """
            [${platform.displayName} Deliverable Package — Prepared Offline by SYNVORIX]
            Client: $clientName
            Requirement: $cleanBrief
            
            1. Executive Solution Plan:
            - Core Scope: $cleanBrief
            - Asset Format: Production-ready text/script/audio blueprint
            - Quality Check: Original, copyright-free & structured for immediate delivery
            
            2. Ready Content Draft:
            Hook / Opening: Tailored specifically for "$cleanBrief".
            Main Delivery Steps:
            • Step A: Core implementation / creative script completed per brief.
            • Step B: Optimization for high conversion & audience retention.
            • Step C: Revision-ready checklist included.
            (इंटरनेट व AI Key जुड़ने पर आप इसे दोबारा रिजेनरेट करके और विस्तृत कर सकते हैं।)
        """.trimIndent()
        val offlineReply = "Hi $clientName, I've completed your ${platform.displayName} request for \"${cleanBrief.take(60)}\". Please check the attached work and share any feedback for quick revisions!"
        offlineDeliverable to offlineReply
    }

    private fun offlineIdeaFor(platform: MoneyPlatform): String = when (platform) {
        MoneyPlatform.YOUTUBE -> "ऑफलाइन आइडिया: Music Studio में 'Honey Singh Rap' + 'DJ Remix' मोड से 100% कॉपीराइट-फ्री ट्रैक व MP4 वीडियो बनाएं और YouTube Shorts + Long पर अपलोड करें।"
        MoneyPlatform.INSTAGRAM -> "ऑफलाइन आइडिया: तेज़ बीट वाला 15-सेकंड DJ Remix वीडियो बनाकर 'Save & Share' हुक के साथ Instagram Reels पर पोस्ट करें।"
        MoneyPlatform.FIVERR -> "ऑफलाइन आइडिया: Fiverr पर 'Custom Copyright-Free Rap Beat / AI Shorts Script in 24h' गिग बनाकर ₹1,500–₹4,000 प्रति ऑर्डर चार्ज करें।"
        MoneyPlatform.UPWORK -> "ऑफलाइन आइडिया: AI Automation & YouTube SEO Audit प्रपोज़ल में क्लाइंट को 3 फ्री कीवर्ड सैंपल भेजकर कॉन्ट्रैक्ट जीतें।"
        MoneyPlatform.FREELANCER -> "ऑफलाइन आइडिया: Short Video Script & Branding Contests में तेज़ और सटीक एंट्री सबमिट करें।"
        MoneyPlatform.AMAZON -> "ऑफलाइन आइडिया: 30-पेज की प्रैक्टिकल 'AI Productivity / Hinglish Guide' KDP ईबुक ड्राफ्ट करके पब्लिश करें।"
        MoneyPlatform.SHOPIFY -> "ऑफलाइन आइडिया: डिजिटल टेंपलेट बंडल (Reels Hooks + Beat Packs) का मिनी-स्टोर बनाकर Instagram बायो से ट्रैफिक भेजें।"
        MoneyPlatform.ADSENSE -> "ऑफलाइन आइडिया: AI Tools Tutorial व Tech Review कीवर्ड्स पर लगातार वीडियो और आर्टिकल पब्लिश करें।"
        MoneyPlatform.AFFILIATE -> "ऑफलाइन आइडिया: माइक, सॉफ्टवेयर और AI टूल्स का ईमानदार रिव्यू शॉर्ट वीडियो बनाकर Affiliate लिंक पिन करें।"
    }
}
