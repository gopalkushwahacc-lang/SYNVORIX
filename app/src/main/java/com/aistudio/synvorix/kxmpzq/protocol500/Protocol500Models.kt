package com.aistudio.synvorix.kxmpzq.protocol500

enum class ProtocolSection(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val rangeLabel: String
) {
    AFFILIATE_ECOMMERCE("A", "Affiliate & E-Commerce", "एफिलिएट और ई-कॉमर्स", "1–50"),
    CONTENT_SOCIAL_TRAFFIC("B", "Content, Social Media & Traffic", "कंटेंट, सोशल मीडिया व ट्रैफिक", "51–120"),
    FREELANCING_SERVICES("C", "Freelancing & Services", "फ्रीलांसिंग और सर्विसेज", "121–180"),
    CRYPTO_STOCKS_TRADING("D", "Crypto, Stocks & Trading", "क्रिप्टो, स्टॉक्स व ट्रेडिंग", "181–240"),
    WEB3_APPS_TECH("E", "Web3, Apps & Tech", "वेब3, ऐप्स व टेक", "241–300"),
    ADVANCED_GROWTH("F", "Advanced Automation & Growth", "एडवांस्ड ऑटोमेशन", "301–400"),
    PROFIT_MANAGEMENT("G", "Ultimate Money & Management", "मनी मैनेजमेंट व कंपाउंडर", "401–500")
}

enum class TaskRequirementType {
    LOCAL_AUTONOMOUS_PREP,
    API_KEY_REQUIRED,
    EXTERNAL_LOGIN_REQUIRED,
    HUMAN_APPROVAL_OR_OTP
}

enum class LiveTaskStatus(val label: String) {
    ACTIVE_RUNNING("Active - Running 24/7"),
    ACTIVE_LOCAL_PREP("Active - Local Prep & Monitoring"),
    PENDING_API_KEY("Pending - API Key Required"),
    PENDING_LOGIN("Pending - Login Required"),
    PENDING_APPROVAL("Pending - Manual Approval / OTP"),
    FAILOVER_RETRY("Failover - Sub-Agent Retrying")
}

data class ProtocolFeatureSpec(
    val id: Int,
    val name: String,
    val section: ProtocolSection,
    val requirementType: TaskRequirementType,
    val credentialKey: String? = null,
    val credentialLabel: String = ""
)

data class ProtocolFeatureRuntime(
    val spec: ProtocolFeatureSpec,
    val assignedAgentIndex: Int,
    val status: LiveTaskStatus,
    val lastDetail: String,
    val verifiedEarningsInr: Double = 0.0,
    val retryCount: Int = 0,
    val lastUpdatedMillis: Long = 0L
)

data class SwarmSubAgentState(
    val agentIndex: Int,
    val codename: String,
    val specialty: String,
    val stateLabel: String,
    val activeTaskCount: Int,
    val pendingTaskCount: Int,
    val failoverSpawnCount: Int,
    val lastHeartbeatMillis: Long
)

data class ProtocolAlertItem(
    val id: String,
    val taskId: Int,
    val taskName: String,
    val alertText: String,
    val requirementType: TaskRequirementType,
    val credentialKey: String?,
    val credentialLabel: String,
    val timestampMillis: Long,
    val isResolved: Boolean = false
)

data class DailyVerifiedReport(
    val dateKey: String,
    val generatedAtMillis: Long,
    val totalFeatures: Int,
    val activeCount: Int,
    val pendingApiCount: Int,
    val pendingLoginCount: Int,
    val pendingApprovalCount: Int,
    val verifiedEarningsInr: Double,
    val summaryMessage: String
)

data class ApiCredentialSlot(
    val key: String,
    val displayName: String,
    val hint: String,
    val isConfigured: Boolean = false,
    val maskedValue: String = ""
)

data class Protocol500UiState(
    val isSwarmRunning: Boolean = true,
    val swarmCycleCount: Long = 0L,
    val lastCycleMillis: Long = 0L,
    val actualVerifiedEarningsInr: Double = 0.0,
    val features: List<ProtocolFeatureRuntime> = emptyList(),
    val agents: List<SwarmSubAgentState> = emptyList(),
    val alerts: List<ProtocolAlertItem> = emptyList(),
    val credentialSlots: List<ApiCredentialSlot> = emptyList(),
    val dailyReports: List<DailyVerifiedReport> = emptyList(),
    val lastStatusBanner: String = "SYNVORIX Swarm Active — 10 Sub-Agents monitoring 500 tasks honestly."
)
