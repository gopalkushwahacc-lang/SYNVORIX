package com.aistudio.synvorix.kxmpzq.hunter

enum class MoneyPlatform(
    val displayName: String,
    val emoji: String,
    val monetizationType: String,
    val canAutoUploadDirect: Boolean,
    val capabilityNoteHi: String,
    val launchUrl: String
) {
    YOUTUBE(
        displayName = "YouTube",
        emoji = "▶️",
        monetizationType = "AdSense + Music Royalties",
        canAutoUploadDirect = true,
        capabilityNoteHi = "OAuth Token से रियल वीडियो + SEO ऑटो-अपलोड संभव",
        launchUrl = "https://studio.youtube.com"
    ),
    INSTAGRAM(
        displayName = "Instagram",
        emoji = "📸",
        monetizationType = "Reels + Brand Deals",
        canAutoUploadDirect = false,
        capabilityNoteHi = "AI रील/गाना तैयार करता है • शेयर करके पोस्ट करें",
        launchUrl = "https://www.instagram.com"
    ),
    FIVERR(
        displayName = "Fiverr",
        emoji = "🟢",
        monetizationType = "Freelance Gigs & Orders",
        canAutoUploadDirect = false,
        capabilityNoteHi = "क्लाइंट ब्रीफ पेस्ट करें • AI पूरा काम और रिप्लाई तैयार करेगा",
        launchUrl = "https://www.fiverr.com/seller_dashboard"
    ),
    UPWORK(
        displayName = "Upwork",
        emoji = "🟩",
        monetizationType = "Hourly & Fixed Contracts",
        canAutoUploadDirect = false,
        capabilityNoteHi = "क्लाइंट प्रपोज़ल + डिलीवरेबल तुरंत रेडी • 1-टैप कॉपी/शेयर",
        launchUrl = "https://www.upwork.com"
    ),
    FREELANCER(
        displayName = "Freelancer",
        emoji = "🔵",
        monetizationType = "Bidding & Contests",
        canAutoUploadDirect = false,
        capabilityNoteHi = "कॉन्टेस्ट/प्रोजेक्ट बिड और काम का ड्राफ्ट तैयार",
        launchUrl = "https://www.freelancer.com"
    ),
    AMAZON(
        displayName = "Amazon",
        emoji = "📦",
        monetizationType = "KDP Ebooks / Merch / Associates",
        canAutoUploadDirect = false,
        capabilityNoteHi = "ईबुक/लिस्टिंग/रिव्यू कंटेंट AI रेडी करता है",
        launchUrl = "https://kdp.amazon.com"
    ),
    SHOPIFY(
        displayName = "Shopify",
        emoji = "🛍️",
        monetizationType = "Digital Store & Products",
        canAutoUploadDirect = false,
        capabilityNoteHi = "प्रोडक्ट डिस्क्रिप्शन, SEO और ऐड कॉपी AI तैयार करता है",
        launchUrl = "https://admin.shopify.com"
    ),
    ADSENSE(
        displayName = "AdSense",
        emoji = "💰",
        monetizationType = "Blog / YouTube Ad Revenue",
        canAutoUploadDirect = false,
        capabilityNoteHi = "हाई-CPC कीवर्ड और ब्लॉग/वीडियो प्लान AI बनाता है",
        launchUrl = "https://adsense.google.com"
    ),
    AFFILIATE(
        displayName = "Affiliate",
        emoji = "🔗",
        monetizationType = "Commission Links & Reviews",
        canAutoUploadDirect = false,
        capabilityNoteHi = "रिव्यू स्क्रिप्ट, हुक और बायो-लिंक पिच तुरंत तैयार",
        launchUrl = "https://affiliate-program.amazon.in"
    );

    companion object {
        fun fromRaw(raw: String): MoneyPlatform =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: YOUTUBE
    }
}

enum class ClientOrderStatus(val labelHi: String) {
    NEW_BRIEF("नया ऑर्डर"),
    AI_PREPARING("AI काम बना रहा है"),
    READY_TO_DELIVER("डिलीवरी के लिए तैयार"),
    DELIVERED_TO_CLIENT("क्लाइंट को भेजा गया"),
    PAYMENT_SETTLED("असली पेमेंट मिला ✓");

    companion object {
        fun fromRaw(raw: String): ClientOrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW_BRIEF
    }
}

data class ClientOrderRecord(
    val id: String,
    val platform: MoneyPlatform,
    val clientName: String,
    val demandBrief: String,
    val quotedInr: Double,
    val status: ClientOrderStatus,
    val aiDeliverableText: String = "",
    val deliveryReplyText: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class HunterPlatformSnapshot(
    val platform: MoneyPlatform,
    val readinessLabel: String,
    val isDirectConnected: Boolean,
    val readyAssetsCount: Int,
    val settledInr: Double,
    val pendingInr: Double,
    val nextActionHint: String,
    val latestAiIdea: String = ""
)

enum class HunterFixAction {
    NONE,
    OPEN_YOUTUBE_VAULT,
    OPEN_PAYOUT_VAULT,
    RETRY_YOUTUBE_UPLOADS,
    OPEN_MUSIC_STUDIO
}

data class HunterDiagnosticItem(
    val id: String,
    val title: String,
    val detail: String,
    val isHealthy: Boolean,
    val autoFixedNote: String = "",
    val fixAction: HunterFixAction = HunterFixAction.NONE
)

data class MoneyHunterState(
    val is24x7Active: Boolean = false,
    val isCycleRunning: Boolean = false,
    val cyclesCompleted: Int = 0,
    val nextCycleSeconds: Int = 60,
    val currentPhaseLabel: String = "तैयार • ऑफलाइन या ऑनलाइन दोनों में काम करने के लिए रेडी",
    val lastResearchSummary: String = "किसी भी प्लेटफॉर्म पर 'Research' दबाएँ या 24/7 Hunter चालू करें।",
    val nextMoneyAdvice: String = "सबसे तेज़ असली कमाई: 1) Fiverr/Upwork क्लाइंट ऑर्डर पेस्ट करके तुरंत डिलीवर करें, 2) Music Studio में Honey Singh Rap / DJ Remix वीडियो बनाकर YouTube पर डालें।",
    val realSettledInr: Double = 0.0,
    val pendingInvoicesInr: Double = 0.0,
    val projectedPipelineInr: Double = 0.0,
    val platformSnapshots: List<HunterPlatformSnapshot> = emptyList(),
    val diagnostics: List<HunterDiagnosticItem> = emptyList(),
    val clientOrders: List<ClientOrderRecord> = emptyList(),
    val isPreparingOrder: Boolean = false,
    val lastUpdatedMs: Long = System.currentTimeMillis()
)
