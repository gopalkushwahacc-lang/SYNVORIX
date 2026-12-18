package com.aistudio.synvorix.kxmpzq.model

enum class SynvorixThemeId(
    val titleEn: String,
    val titleHi: String,
    val tagline: String,
    val emoji: String
) {
    JARVIS("JARVIS", "जार्विस HUD", "Holographic Cyan-Gold Command", "🚀"),
    HACKER("Matrix Green", "मैट्रिक्स ग्रीन", "Matrix Green Code Rain", "🎯"),
    CYBERPUNK_NEON("Cyberpunk Neon", "साइबरपंक नियॉन", "Electric Magenta-Cyan Matrix", "👾"),
    DARK_BLOOD_RED("Dark Blood Red", "डार्क ब्लड रेड", "Crimson Tactical Override", "🩸"),
    MAYA("MAYA", "माया ऑरा", "Elegant Violet-Rose Intelligence", "🌸"),
    LOVE("Love", "लव ग्लो", "Romantic Crimson-Rose Pulse", "❤️"),
    COMPUTER_MASTER("Cyber Master", "साइबर मास्टर", "Neon Electric Blue Grid", "🖥️"),
    ENERGY("Energy", "एनर्जी कोर", "High-Voltage Amber Surge", "⚡"),
    NIGHT("Night", "नाइट ऑर्बिट", "Deep Midnight Starfield", "🌙"),
    DAY("Daylight", "डे-प्रो", "Crisp Executive Daylight", "☀️"),
    STUDIO_GOLD("Studio Gold", "स्टूडियो स्वर्ण", "Warm Golden Sunlit Floral Glow", "🌻"),
    STUDIO_SAPPHIRE("Studio Sapphire", "स्टूडियो नीलम", "Royal Sapphire & Lotus Glow", "💎"),
    STUDIO_ROSE_GOLD("Pink Blossom", "गुलाबी बहार", "Vibrant Pink & Rose Floral Glow", "🌸"),
    STUDIO_EMERALD("Lush Emerald", "हरी हरियाली", "Fresh Emerald Green Garden Glow", "🌿"),
    STUDIO_AMETHYST("Colorful Violet", "रंग-बिरंगी शाम", "Vibrant Magenta & Violet Bloom", "✨"),
    STUDIO_CRIMSON_FLORA("Crimson Red Flora", "लाल गुलाब बहार", "Deep Crimson Red & Rose Garden", "🌺"),
    STUDIO_RAINBOW_GARDEN("Rainbow Blossom", "गुलज़ार बगीचा", "Pink, Red & Emerald Floral Harmony", "💐"),
    // Vedic Graha & Gemstone Themes (7 Days of the Week)
    VEDIC_SUN_RUBY("Vedic Surya Ruby", "रविवार: सूर्य माणिक्य", "Imperial Ruby Red & Sun Gold Palace", "☀️"),
    VEDIC_MOON_PEARL("Vedic Chandra Pearl", "सोमवार: चंद्र मोती", "Luminous Pearl & Moonstone Silver Palace", "🌕"),
    VEDIC_MARS_CORAL("Vedic Mangal Coral", "मंगलवार: मंगल मूंगा", "Fiery Red Coral & Flaming Copper Palace", "🔥"),
    VEDIC_MERCURY_EMERALD("Vedic Budh Emerald", "बुधवार: बुध पन्ना", "Royal Velvet Emerald & Jade Green Palace", "🌿"),
    VEDIC_JUPITER_SAPPHIRE("Vedic Guru Topaz", "गुरुवार: गुरु पुखराज", "Imperial 24K Saffron & Yellow Sapphire Palace", "👑"),
    VEDIC_VENUS_DIAMOND("Vedic Shukra Diamond", "शुक्रवार: शुक्र हीरा", "Dazzling Prism Diamond & Rose Velvet Palace", "💎"),
    VEDIC_SATURN_BLUE_SAPPHIRE("Vedic Shani Neelam", "शनिवार: शनि नीलम", "Deep Royal Blue & Midnight Sapphire Palace", "🪐");

    companion object {
        fun fromRaw(raw: String): SynvorixThemeId =
            entries.firstOrNull { it.name == raw } ?: JARVIS

        fun nextTheme(current: SynvorixThemeId): SynvorixThemeId {
            val all = entries
            return all[(all.indexOf(current) + 1) % all.size]
        }
    }
}

data class VedicGrahaInfo(
    val dayOfWeek: Int,
    val dayNameHi: String,
    val dayNameEn: String,
    val grahaNameHi: String,
    val grahaNameEn: String,
    val gemstoneNameHi: String,
    val shortGemNameHi: String,
    val upratnaNameHi: String,
    val themeId: SynvorixThemeId,
    val blessingHi: String,
    val mantraHi: String,
    val primaryColorHex: Long
)

object VedicCalendarRegistry {
    val allGrahas = listOf(
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.SUNDAY,
            dayNameHi = "रविवार",
            dayNameEn = "Sunday",
            grahaNameHi = "सूर्य देव (Sun)",
            grahaNameEn = "Surya",
            gemstoneNameHi = "माणिक्य (Ruby)",
            shortGemNameHi = "माणिक्य",
            upratnaNameHi = "गार्नेट / सूर्यकांत मणि",
            themeId = SynvorixThemeId.VEDIC_SUN_RUBY,
            blessingHi = "आत्मबल, तेज, सफलता और राजकीय सम्मान",
            mantraHi = "ॐ सूर्याय नमः",
            primaryColorHex = 0xFFFF2A42
        ),
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.MONDAY,
            dayNameHi = "सोमवार",
            dayNameEn = "Monday",
            grahaNameHi = "चंद्र देव (Moon)",
            grahaNameEn = "Chandra",
            gemstoneNameHi = "सच्चा मोती (Pearl)",
            shortGemNameHi = "मोती",
            upratnaNameHi = "चंद्रकांत मणि (Moonstone)",
            themeId = SynvorixThemeId.VEDIC_MOON_PEARL,
            blessingHi = "मानसिक शांति, अंतर्ज्ञान और शीतलता",
            mantraHi = "ॐ सों सोमाय नमः",
            primaryColorHex = 0xFF80D8FF
        ),
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.TUESDAY,
            dayNameHi = "मंगलवार",
            dayNameEn = "Tuesday",
            grahaNameHi = "मंगल देव (Mars)",
            grahaNameEn = "Mangal",
            gemstoneNameHi = "लाल मूंगा (Red Coral)",
            shortGemNameHi = "मूंगा",
            upratnaNameHi = "कार्नेलियन / लाल अकीक",
            themeId = SynvorixThemeId.VEDIC_MARS_CORAL,
            blessingHi = "अदम्य साहस, विजय, पराक्रम और ऊर्जा",
            mantraHi = "ॐ अं अंगारकाय नमः",
            primaryColorHex = 0xFFFF3D00
        ),
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.WEDNESDAY,
            dayNameHi = "बुधवार",
            dayNameEn = "Wednesday",
            grahaNameHi = "बुध देव (Mercury)",
            grahaNameEn = "Budh",
            gemstoneNameHi = "शाही पन्ना (Emerald)",
            shortGemNameHi = "पन्ना",
            upratnaNameHi = "पेरिडॉट / मरगज़",
            themeId = SynvorixThemeId.VEDIC_MERCURY_EMERALD,
            blessingHi = "प्रखर बुद्धि, व्यापार, वाणी और कौशल",
            mantraHi = "ॐ बुं बुधाय नमः",
            primaryColorHex = 0xFF00E676
        ),
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.THURSDAY,
            dayNameHi = "गुरुवार",
            dayNameEn = "Thursday",
            grahaNameHi = "बृहस्पति देव (Jupiter)",
            grahaNameEn = "Brihaspati",
            gemstoneNameHi = "पीला पुखराज (Yellow Sapphire)",
            shortGemNameHi = "पुखराज",
            upratnaNameHi = "सुनहला (Citrine) / पीला टोपाज",
            themeId = SynvorixThemeId.VEDIC_JUPITER_SAPPHIRE,
            blessingHi = "दिव्य ज्ञान, आध्यात्मिक उन्नति, धन और समृद्धि",
            mantraHi = "ॐ बृं बृहस्पतये नमः",
            primaryColorHex = 0xFFFFD700
        ),
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.FRIDAY,
            dayNameHi = "शुक्रवार",
            dayNameEn = "Friday",
            grahaNameHi = "शुक्र देव (Venus)",
            grahaNameEn = "Shukra",
            gemstoneNameHi = "चमकदार हीरा (Diamond)",
            shortGemNameHi = "हीरा",
            upratnaNameHi = "ओपल / सफेद जरकन / स्फटिक",
            themeId = SynvorixThemeId.VEDIC_VENUS_DIAMOND,
            blessingHi = "ऐश्वर्य, सौन्दर्य, प्रेम, आकर्षण और कला",
            mantraHi = "ॐ शुं शुक्राय नमः",
            primaryColorHex = 0xFFFF4081
        ),
        VedicGrahaInfo(
            dayOfWeek = java.util.Calendar.SATURDAY,
            dayNameHi = "शनिवार",
            dayNameEn = "Saturday",
            grahaNameHi = "शनि देव (Saturn)",
            grahaNameEn = "Shani",
            gemstoneNameHi = "शाही नीलम (Blue Sapphire)",
            shortGemNameHi = "नीलम",
            upratnaNameHi = "नीली (Iolite) / जामुनिया (Amethyst)",
            themeId = SynvorixThemeId.VEDIC_SATURN_BLUE_SAPPHIRE,
            blessingHi = "अटूट अनुशासन, न्याय, स्थिरता और सुरक्षा",
            mantraHi = "ॐ शं शनैश्चराय नमः",
            primaryColorHex = 0xFF2979FF
        )
    )

    fun getTodayGraha(
        millis: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    ): VedicGrahaInfo {
        val cal = java.util.Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
        }
        val day = cal.get(java.util.Calendar.DAY_OF_WEEK)
        return allGrahas.firstOrNull { it.dayOfWeek == day } ?: allGrahas[4]
    }

    fun getGrahaForTheme(themeId: SynvorixThemeId): VedicGrahaInfo? {
        return allGrahas.firstOrNull { it.themeId == themeId }
    }
}

enum class AppLanguage(val label: String, val shortCode: String) {
    HINGLISH("Hinglish", "HI+EN"),
    HI("हिंदी", "हिंदी"),
    EN("English", "EN");

    companion object {
        fun fromRaw(raw: String): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: HINGLISH
    }
}

enum class CompanionMode(
    val titleEn: String,
    val titleHi: String,
    val emoji: String,
    val ttsPitch: Float,
    val ttsRate: Float
) {
    FRIENDLY("Friendly", "दोस्ताना", "💬", 1.12f, 1.04f),
    FUNNY("Funny", "हँसाने वाला", "😂", 1.20f, 1.10f),
    STRICT("Strict", "गुस्से वाला", "😡", 0.94f, 1.12f),
    CARING("Caring", "प्यार वाला", "❤️", 1.16f, 0.94f),
    SERIOUS("Serious", "सीरियस", "🧠", 1.00f, 1.00f),
    FAST("Fast", "फास्ट", "⚡", 1.14f, 1.24f);

    companion object {
        fun fromRaw(raw: String): CompanionMode =
            entries.firstOrNull { it.name == raw } ?: FRIENDLY
    }
}

enum class AgentStatus(val label: String) {
    ACTIVE("ACTIVE"),
    WORKING("WORKING"),
    STANDBY("STANDBY"),
    BACKUP_READY("BACKUP READY");

    companion object {
        fun fromRaw(raw: String): AgentStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class LogCategory {
    EXECUTION, RESEARCH, FACTORY, SELF_DEV, VAULT, PAYMENT, COMPLIANCE;

    companion object {
        fun fromRaw(raw: String): LogCategory =
            entries.firstOrNull { it.name == raw } ?: EXECUTION
    }
}

enum class LogStatus {
    RUNNING, COMPLETED, WARNING, ERROR;

    companion object {
        fun fromRaw(raw: String): LogStatus =
            entries.firstOrNull { it.name == raw } ?: COMPLETED
    }
}

enum class PayoutMethod(val label: String) {
    UPI("UPI"),
    BANK("Bank Transfer"),
    PAYPAL("PayPal"),
    STRIPE("Stripe"),
    RAZORPAY("Razorpay");

    companion object {
        fun fromRaw(raw: String): PayoutMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class PayoutStatus {
    SETTLED, PENDING, PROCESSING;

    companion object {
        fun fromRaw(raw: String): PayoutStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

data class EmpireProfile(
    val id: String = "commander",
    val userId: String = "commander",
    val displayName: String = "Commander",
    val activeTheme: String = SynvorixThemeId.JARVIS.name,
    val autoHourlyTheme: Boolean = true,
    val language: String = AppLanguage.HINGLISH.name,
    val companionMode: String = CompanionMode.FRIENDLY.name,
    val masterAutomationActive: Boolean = true,
    val engineVersion: String = "v3.0",
    val totalEarningsInr: Double = 0.0,
    val totalApiCostInr: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class AiAgent(
    val id: String = "",
    val userId: String = "commander",
    val name: String = "",
    val emoji: String = "🤖",
    val role: String = "",
    val category: String = "Core",
    val enabled: Boolean = true,
    val status: String = AgentStatus.ACTIVE.name,
    val performanceScore: Long = 90L,
    val tasksCompleted: Long = 0L,
    val earningsInr: Double = 0.0,
    val customFactory: Boolean = false,
    val blueprintPrompt: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class EarnStream(
    val id: String = "",
    val userId: String = "commander",
    val streamNumber: Long = 1L,
    val title: String = "",
    val category: String = "",
    val platform: String = "",
    val assignedAgent: String = "",
    val enabled: Boolean = true,
    val profitScore: Long = 8L,
    val timeScore: Long = 7L,
    val automationScore: Long = 8L,
    val scopeScore: Long = 9L,
    val earnedInr: Double = 0.0,
    val discoveredByAi: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val totalScore: Int
        get() = (profitScore + timeScore + automationScore + scopeScore).toInt()
}

data class ActivityLog(
    val id: String = "",
    val userId: String = "commander",
    val agentName: String = "",
    val actionTitle: String = "",
    val detail: String = "",
    val category: String = LogCategory.EXECUTION.name,
    val status: String = LogStatus.COMPLETED.name,
    val earnedDeltaInr: Double = 0.0,
    val apiCostInr: Double = 0.0,
    val activeTheme: String = SynvorixThemeId.JARVIS.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class VaultKey(
    val id: String = "",
    val userId: String = "commander",
    val providerName: String = "",
    val keyAlias: String = "",
    val maskedPreview: String = "",
    val encryptedCiphertext: String = "",
    val ivBase64: String = "",
    val rotationVersion: Long = 1L,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class PayoutRecord(
    val id: String = "",
    val userId: String = "commander",
    val platform: String = "",
    val method: String = PayoutMethod.UPI.name,
    val amountInr: Double = 0.0,
    val taxReserveInr: Double = 0.0,
    val status: String = PayoutStatus.PENDING.name,
    val referenceNote: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val mode: CompanionMode,
    val detectedMood: String = "",
    val executedCommand: String? = null
)

data class ResearchOpportunity(
    val title: String,
    val category: String,
    val platform: String,
    val assignedAgent: String,
    val profitScore: Int,
    val timeScore: Int,
    val automationScore: Int,
    val scopeScore: Int,
    val rationale: String,
    val estimatedMonthlyInr: Int
)

data class FactoryAgentBlueprint(
    val name: String,
    val emoji: String,
    val role: String,
    val category: String,
    val blueprintPrompt: String,
    val workflowSteps: List<String>
)

data class SelfDevEvolution(
    val nextVersion: String,
    val recommendedTheme: SynvorixThemeId,
    val upgradeTitle: String,
    val summary: String,
    val newCapabilityNote: String
)

data class LiveWorkStep(
    val stepIndex: Int,
    val agentName: String,
    val taskName: String,
    val etaLabel: String,
    val projectedEarningInr: Double,
    val apiCostInr: Double,
    val activeTheme: SynvorixThemeId,
    val outputPreview: String,
    val isCompleted: Boolean
)

data class VisionProductionPlan(
    val sourceLabel: String,
    val detectedStyle: String,
    val title: String,
    val hookLine: String,
    val fullScript: String,
    val voiceoverScript: String,
    val voiceStyleNote: String,
    val thumbnailPrompt: String,
    val seoTags: String,
    val automationSteps: List<String>
)

data class GroundedSource(
    val title: String,
    val url: String
)

data class FutureSystemTrend(
    val systemName: String,
    val whyBeyondOrdinary: String,
    val youtubeAngle: String,
    val viralScore: Int,
    val recommendedAgent: String,
    val readyPrompt: String
)

data class FutureRadarResult(
    val trends: List<FutureSystemTrend>,
    val sources: List<GroundedSource>
)

data class PayoutAccountProfile(
    val accountHolder: String = "",
    val upiOrBankTarget: String = "",
    val preferredMethod: PayoutMethod = PayoutMethod.UPI,
    val bountyPlatformHandle: String = "",
    val autoQueuePendingPayout: Boolean = true
)

data class CyberWorkflowPackage(
    val fieldTitle: String,
    val scopeChecklist: List<String>,
    val auditOrBountyDraft: String,
    val clientPitchAndInvoice: String,
    val estimatedDeliverableInr: Double,
    val recommendedPlatforms: List<String>,
    val disclaimer: String
)

data class AutopilotStatus(
    val masterEnabled: Boolean = true,
    val isRunningNow: Boolean = false,
    val currentPhaseLabel: String = "Standing by",
    val nextCycleSeconds: Int = 90,
    val cyclesCompleted: Int = 0,
    val lastCycleSummary: String = "Autopilot warming up..."
)

data class UiBannerEvent(
    val id: Long,
    val message: String
)

enum class MusicCategory(
    val displayName: String,
    val subLabel: String,
    val emoji: String,
    val defaultBpm: Int,
    val isMinorScale: Boolean
) {
    LOVE("Love Song", "रोमांटिक / लव", "❤️", 84, false),
    SAD("Sad Song", "जख्मी दिल", "💔", 74, true),
    PARTY("Party/Dance", "पार्टी / डांस", "💃", 128, true),
    BHAKTI("Bhakti", "भक्ति / सुकून", "🙏", 88, false),
    WEDDING("Wedding", "शादी / बारात", "🎊", 120, false),
    COMEDY("Comedy/Funny", "कॉमेडी / फनी", "😂", 114, false),
    MOTIVATIONAL("Motivational/Energy", "मोटिवेशनल / एनर्जी", "⚡", 126, false);

    companion object {
        fun fromRaw(raw: String): MusicCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PARTY
    }
}

enum class MusicCreationMode(val label: String, val desc: String) {
    SIMPLE("Simple Song", "Clean Melody + Full Lyrics"),
    DJ_REMIX("DJ Remix", "Beat Drop + Audio Ducking + Lady DJ")
}

enum class MusicRenderTarget(val label: String) {
    SIMPLE_ONLY("Simple MP4"),
    REMIX_ONLY("DJ Remix MP4"),
    BOTH("Both (Simple + Remix)")
}

enum class MusicLanguage(
    val displayName: String,
    val subLabel: String,
    val ttsLocaleTag: String,
    val promptInstruction: String
) {
    HINDI(
        displayName = "Hindi",
        subLabel = "हिंदी",
        ttsLocaleTag = "hi-IN",
        promptInstruction = "Write catchy, emotional/melodious Hindi lyrics (mix of soulful Devanagari or easy Roman Hindi) with memorable chorus hook."
    ),
    BHOJPURI(
        displayName = "Bhojpuri",
        subLabel = "भोजपुरी",
        ttsLocaleTag = "hi-IN",
        promptInstruction = "Write high-energy, authentic Desi Bhojpuri lyrics with vibrant UP/Bihar folk-pop flavor, catchy rhythm words, and joyful dance hook."
    ),
    PUNJABI(
        displayName = "Punjabi",
        subLabel = "पंजाबी",
        ttsLocaleTag = "pa-IN",
        promptInstruction = "Write energetic Punjabi Urban-Desi / Bhangra lyrics with bold swag, rhythmic rhymes, and punchy chorus."
    ),
    HARYANVI(
        displayName = "Haryanvi",
        subLabel = "हरियाणवी",
        ttsLocaleTag = "hi-IN",
        promptInstruction = "Write bold Haryanvi Desi swagger lyrics with modern ragni-meets-bass attitude and crisp punchlines."
    ),
    ENGLISH(
        displayName = "English",
        subLabel = "English",
        ttsLocaleTag = "en-US",
        promptInstruction = "Write modern international pop/EDM English lyrics with crisp imagery and viral hook."
    ),
    HONEY_SINGH_RAP(
        displayName = "Honey Singh Rap",
        subLabel = "हनी सिंह रैप",
        ttsLocaleTag = "hi-IN",
        promptInstruction = "Write 100% original Yo Yo Honey Singh-inspired party hip-hop & Punjabi-Hindi rap bars with punchy 808 cadence, catchy hook, and hype DJ ad-libs."
    );

    companion object {
        fun fromRaw(raw: String): MusicLanguage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HINDI
    }
}

enum class YouTubePrivacy(val apiValue: String, val label: String) {
    PRIVATE("private", "Private"),
    UNLISTED("unlisted", "Unlisted"),
    PUBLIC("public", "Public");

    companion object {
        fun fromRaw(raw: String): YouTubePrivacy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.apiValue.equals(raw, ignoreCase = true) }
                ?: UNLISTED
    }
}

data class DjDialogueCue(
    val timestampSec: Double,
    val line: String
)

data class MusicBlueprint(
    val title: String,
    val bpm: Int,
    val lyrics: String,
    val djCues: List<DjDialogueCue>,
    val beatNotes: String,
    val seoTitle: String = "",
    val seoDescription: String = "",
    val seoTags: String = "",
    val thumbnailPrompt: String = ""
)

data class VoiceKeyStatus(
    val hasElevenLabsKey: Boolean = false,
    val maskedElevenLabsKey: String = "",
    val elevenLabsVoiceId: String = "21m00Tcm4TlvDq8ikWAM",
    val hasGoogleTtsKey: Boolean = false,
    val maskedGoogleTtsKey: String = ""
) {
    val activeProviderLabel: String
        get() = when {
            hasElevenLabsKey -> "ElevenLabs Female DJ Ready"
            hasGoogleTtsKey -> "Google Cloud TTS Female DJ Ready"
            else -> "No Voice Key (Lyrics & Script + Free Offline Beat/TTS)"
        }
}

data class YouTubeConnectStatus(
    val hasApiKey: Boolean = false,
    val maskedApiKey: String = "",
    val hasOAuthToken: Boolean = false,
    val maskedOAuthToken: String = "",
    val channelLabel: String = "",
    val defaultPrivacy: YouTubePrivacy = YouTubePrivacy.UNLISTED,
    val hasRefreshToken: Boolean = false,
    val maskedRefreshToken: String = "",
    val hasOAuthClientConfig: Boolean = false,
    val tokenExpiresAtMillis: Long = 0L,
    val lastRefreshedAtMillis: Long = 0L,
    val lastRefreshStatus: String = ""
) {
    val isUploadReady: Boolean get() = hasOAuthToken || (hasRefreshToken && hasOAuthClientConfig)
    val isTokenExpiringSoon: Boolean
        get() = hasOAuthToken && tokenExpiresAtMillis > 0L && (tokenExpiresAtMillis - System.currentTimeMillis()) <= 5L * 60_000L
    val statusSummary: String
        get() = when {
            hasOAuthToken && hasRefreshToken && hasOAuthClientConfig && hasApiKey ->
                "Full Auto-Refresh Ready (Analysis Key + OAuth + Hourly Refresh)"
            hasOAuthToken && hasRefreshToken && hasOAuthClientConfig ->
                "Auto-Upload + Hourly OAuth Auto-Refresh Active"
            hasOAuthToken && hasApiKey ->
                "Full Connect Ready (Analysis Key + OAuth Upload)"
            hasOAuthToken ->
                "Direct Upload Ready (OAuth Connected)"
            hasRefreshToken && hasOAuthClientConfig ->
                "OAuth Refresh Token Ready (Auto-fetches Access Token before upload)"
            hasApiKey ->
                "Link Analysis Key Connected (Add OAuth Token for Direct Upload)"
            else ->
                "Not Connected (Videos save locally + Alert Notification)"
        }
}

data class VideoLinkAnalysis(
    val sourceUrl: String,
    val videoId: String,
    val detectedTitle: String,
    val musicStyle: String,
    val voiceStyle: String,
    val thumbnailDesign: String,
    val creationPlan: String,
    val recommendedCategory: MusicCategory,
    val recommendedLanguage: MusicLanguage,
    val recommendedMode: MusicCreationMode,
    val recommendedBpm: Int,
    val suggestedTopicPrompt: String,
    val thumbnailPrompt: String,
    val usedLiveYoutubeApi: Boolean,
    val referenceThumbnailUrl: String? = null
)

data class MusicTrackProject(
    val id: String,
    val userId: String = "local_commander",
    val title: String,
    val category: MusicCategory,
    val language: MusicLanguage = MusicLanguage.HINDI,
    val mode: MusicCreationMode,
    val bpm: Int,
    val lyrics: String,
    val djScript: String,
    val djCueStartTimesSec: List<Double> = emptyList(),
    val djCueEndTimesSec: List<Double> = emptyList(),
    val voiceProviderUsed: String,
    val audioFilePath: String,
    val simpleAudioPath: String = "",
    val remixAudioPath: String = "",
    val simpleVideoPath: String = "",
    val remixVideoPath: String = "",
    val thumbnailPath: String = "",
    val seoTitle: String = "",
    val seoDescription: String = "",
    val seoTags: String = "",
    val simpleYoutubeUrl: String = "",
    val remixYoutubeUrl: String = "",
    val bestTimeLabel: String = "",
    val scheduledPublishAtIso: String = "",
    val durationSec: Int,
    val copyrightVerified: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

enum class SeoMusicNiche(
    val displayName: String,
    val subLabel: String,
    val emoji: String,
    val defaultCategory: MusicCategory,
    val defaultLanguage: MusicLanguage,
    val baseSearchQuery: String
) {
    LOVE("Love", "लव / रोमांटिक", "❤️", MusicCategory.LOVE, MusicLanguage.HINDI, "hindi romantic love song"),
    SAD("Sad", "सैड / जख्मी दिल", "💔", MusicCategory.SAD, MusicLanguage.HINDI, "sad breakup heart touching hindi song"),
    DJ("DJ", "डीजे / पार्टी", "🎧", MusicCategory.PARTY, MusicLanguage.HINDI, "hindi dj remix dance party song"),
    BHAKTI("Bhakti", "भक्ति / भजन", "🙏", MusicCategory.BHAKTI, MusicLanguage.HINDI, "bhakti bhajan dj song"),
    PUNJABI("Punjabi", "पंजाबी", "🔥", MusicCategory.PARTY, MusicLanguage.PUNJABI, "new punjabi party bass song"),
    BHOJPURI("Bhojpuri", "भोजपुरी", "💃", MusicCategory.PARTY, MusicLanguage.BHOJPURI, "bhojpuri dj dance hit song");

    companion object {
        fun fromRaw(raw: String): SeoMusicNiche =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DJ
    }
}

data class SeoKeywordItem(
    val keyword: String,
    val searchDemand: String,
    val competition: String,
    val rankScore: Int
)

data class SeoOptimizationReport(
    val id: String,
    val userId: String = "local_commander",
    val niche: SeoMusicNiche,
    val topicQuery: String,
    val keywords: List<SeoKeywordItem>,
    val titleOptions: List<String>,
    val selectedTitleIndex: Int = 0,
    val seoDescription: String,
    val seoTags: List<String>,
    val thumbnailHeadline: String,
    val thumbnailPrompt: String,
    val optimizedThumbnailPath: String = "",
    val bestDayLabel: String,
    val bestTimeLabel: String,
    val bestTimeIsoUtc: String,
    val bestTimeMillis: Long,
    val bestTimeReason: String,
    val liveSourcesSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ViralResearchTopicItem(
    val id: String = "vtop_${System.currentTimeMillis()}_${(0..999).random()}",
    val title: String,
    val formatType: String, // "SHORTS_30_60S" or "LONG_3_10MIN"
    val estimatedCpmInr: Double,
    val projectedMonthlyViews: String,
    val viralScore: Int,
    val recommendedScript: String,
    val seoTitle: String,
    val seoDescription: String,
    val seoTags: String,
    val thumbnailPrompt: String,
    val isCreated: Boolean = false,
    val youtubeVideoUrl: String = ""
)

data class YouTubeViralMoneyResearchReport(
    val id: String = "yvm_${System.currentTimeMillis()}",
    val nicheQuery: String,
    val summaryAdSenseAnalysis: String,
    val researchedTopics: List<ViralResearchTopicItem>,
    val createdAt: Long = System.currentTimeMillis()
)
