package com.aistudio.synvorix.kxmpzq.aiworker

/**
 * Lifecycle states for an autonomous AI Worker freelance/client task.
 */
enum class TaskStatus(val displayLabel: String) {
    ACTIVE("ACTIVE"),
    PENDING_OTP("PENDING_OTP"),
    PENDING_LOGIN("PENDING_LOGIN"),
    DELIVERED("DELIVERED"),
    PAID("PAID"),
    FAILED("FAILED")
}

/**
 * Supported AI production task types inside executeTask().
 */
enum class WorkerTaskType(val label: String) {
    CONTENT("Content Writer"),
    SCRIPT("Video Script"),
    VIDEO("Video Production"),
    THUMBNAIL("AI Thumbnail")
}

/**
 * Core domain model for a client task managed by the AI Worker module.
 */
data class AITask(
    val id: String,
    val taskName: String,
    val clientName: String,
    val status: TaskStatus,
    val clientMessage: String,
    val deadline: Long,
    val paymentAmount: Double,
    val platform: String = "Fiverr",
    val taskType: String = WorkerTaskType.CONTENT.name,
    val generatedOutput: String = "",
    val thumbnailPath: String = "",
    val lastStatusNote: String = ""
)

/**
 * Domain model for a client or AI-generated chat message.
 */
data class ClientMessage(
    val id: String,
    val sender: String,
    val message: String,
    val timestamp: Long,
    val taskId: String = "",
    val isFromAi: Boolean = false
)

/**
 * Domain model for verified or pending platform payment tracking.
 * Verified earnings only count entries whose status == "VERIFIED_PAID".
 */
data class PaymentRecord(
    val taskId: String,
    val amount: Double,
    val status: String,
    val timestamp: Long
)
