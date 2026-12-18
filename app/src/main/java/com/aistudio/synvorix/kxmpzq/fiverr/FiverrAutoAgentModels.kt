package com.aistudio.synvorix.kxmpzq.fiverr

enum class FiverrLeadStage(val label: String) {
    DISCOVERED("Discovered"),
    ANALYZED("AI Analyzed"),
    PROPOSAL_DRAFTED("Proposal Ready"),
    PROPOSAL_SENT("Proposal Sent"),
    REPLY_TRACKED("Reply Tracked"),
    MANUAL_INTERVENTION("Login/CAPTCHA Needed")
}

data class FiverrClientOpportunity(
    val id: String,
    val title: String,
    val clientName: String,
    val platform: String = "Fiverr",
    val requirementText: String,
    val budgetHint: String = "Market Quote",
    val searchOrGigUrl: String = "https://www.fiverr.com",
    val stage: FiverrLeadStage = FiverrLeadStage.DISCOVERED,
    val matchScore: Int = 0,
    val aiAnalysisSummary: String = "",
    val generatedProposal: String = "",
    val clientReplyNote: String = "",
    val lastErrorOrIntervention: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FiverrInterventionAlert(
    val type: String,
    val messageHi: String,
    val detectedUrl: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class FiverrAutoAgentState(
    val isBusy: Boolean = false,
    val statusMessage: String = "Fiverr Auto-Agent तैयार है — 'Auto Run' दबाएं या क्लाइंट डिमांड जोड़ें।",
    val nicheQuery: String = "AI Automation Android Kotlin YouTube Shorts",
    val opportunities: List<FiverrClientOpportunity> = emptyList(),
    val activeWebUrl: String = "https://www.fiverr.com/categories/programming-tech/ai-development",
    val pendingClipboardDraft: String = "",
    val interventionAlert: FiverrInterventionAlert? = null,
    val autoRunLogs: List<String> = emptyList()
)
