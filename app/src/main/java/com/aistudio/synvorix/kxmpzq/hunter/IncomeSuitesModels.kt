package com.aistudio.synvorix.kxmpzq.hunter

enum class IncomeSuiteTab(val title: String, val emoji: String, val platformHint: String) {
    MARKET_ADVISOR("Crypto & Stocks", "📈", "Binance / NSE Advisor"),
    DIGITAL_PRODUCTS("Digital Products", "📚", "Gumroad / Etsy"),
    AFFILIATE_PILOT("Affiliate", "🔗", "Amazon / Flipkart"),
    POD_STUDIO("Print-on-Demand", "👕", "Printify / Redbubble"),
    FREELANCE_BIDDER("Auto-Bidder", "💼", "Fiverr / Upwork"),
    STOCK_AUDIO("Stock Music & SFX", "🎧", "AudioJungle / Pond5"),
    APP_FLIPPER("App / Web Flip", "🌐", "Flippa")
}

enum class MarketSignalType(val labelHi: String) {
    ACCUMULATE_ZONE("खरीदने का अच्छा ज़ोन (सलाह)"),
    HOLD_WATCH("होल्ड / इंतज़ार ज़ोन"),
    PROFIT_BOOK_ZONE("मुनाफा बुकिंग ज़ोन (सलाह)")
}

data class MarketAssetQuote(
    val symbol: String,
    val name: String,
    val marketType: String,
    val priceDisplay: String,
    val change24hPct: Double,
    val rangeSummary: String,
    val signal: MarketSignalType,
    val aiAdvice: String,
    val sourceLabel: String,
    val isLive: Boolean
)

enum class DigitalProductType(val label: String, val fileExt: String) {
    NOTION_TEMPLATE("Notion टेम्पलेट", "md"),
    EBOOK("eBook गाइड", "md"),
    PRESENTATION("प्रेजेंटेशन डेक", "md");

    companion object {
        fun fromRaw(raw: String): DigitalProductType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOTION_TEMPLATE
    }
}

data class DigitalProductItem(
    val id: String,
    val type: DigitalProductType,
    val title: String,
    val targetPlatform: String,
    val priceHint: String,
    val filePath: String,
    val previewText: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class AffiliateCampaignItem(
    val id: String,
    val network: String,
    val productName: String,
    val trackingUrl: String,
    val promoCopy: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

enum class PodProductType(val label: String, val emoji: String) {
    TSHIRT("T-Shirt", "👕"),
    MUG("Coffee Mug", "☕"),
    POSTER("Wall Poster", "🖼️");

    companion object {
        fun fromRaw(raw: String): PodProductType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TSHIRT
    }
}

data class PodDesignItem(
    val id: String,
    val productType: PodProductType,
    val title: String,
    val platform: String,
    val tags: String,
    val pngPath: String,
    val isAiArt: Boolean,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class FreelanceGigLead(
    val id: String,
    val platform: String,
    val title: String,
    val budgetHint: String,
    val sourceLabel: String,
    val launchUrl: String,
    val generatedProposal: String,
    val isLiveFeed: Boolean
)

enum class StockAudioKind(val label: String, val bpm: Int, val isSfx: Boolean) {
    BGM_CORPORATE("Corporate Tech BGM", 112, false),
    BGM_AMBIENT("Cinematic Ambient Loop", 86, false),
    BGM_TRAP("Hip-Hop / Rap Instrumental", 128, false),
    SFX_WHOOSH_RISER("Sci-Fi Whoosh + Riser SFX", 120, true);

    companion object {
        fun fromRaw(raw: String): StockAudioKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BGM_CORPORATE
    }
}

data class StockAudioAsset(
    val id: String,
    val kind: StockAudioKind,
    val title: String,
    val bpm: Int,
    val durationSec: Int,
    val wavPath: String,
    val tags: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class FlippaProjectBundle(
    val id: String,
    val appName: String,
    val niche: String,
    val valuationHint: String,
    val htmlFilePath: String,
    val listingPitch: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class IncomeSuitesState(
    val activeTab: IncomeSuiteTab = IncomeSuiteTab.MARKET_ADVISOR,
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val amazonTag: String = "",
    val flipkartId: String = "",
    val marketQuotes: List<MarketAssetQuote> = emptyList(),
    val marketHeadlineAdvice: String = "रीयल-टाइम मार्केट डेटा लोड करने के लिए 'लाइव मार्केट स्कैन करें' दबाएँ। (यह ऐप खुद ट्रेड नहीं करता)",
    val digitalProducts: List<DigitalProductItem> = emptyList(),
    val affiliateCampaigns: List<AffiliateCampaignItem> = emptyList(),
    val podDesigns: List<PodDesignItem> = emptyList(),
    val freelanceLeads: List<FreelanceGigLead> = emptyList(),
    val stockAudioAssets: List<StockAudioAsset> = emptyList(),
    val flippaBundles: List<FlippaProjectBundle> = emptyList(),
    val playingAudioPath: String? = null
)
