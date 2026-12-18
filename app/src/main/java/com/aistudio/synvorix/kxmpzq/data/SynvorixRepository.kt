package com.aistudio.synvorix.kxmpzq.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.aistudio.synvorix.kxmpzq.data.local.ActivityLogEntity
import com.aistudio.synvorix.kxmpzq.data.local.AiAgentEntity
import com.aistudio.synvorix.kxmpzq.data.local.EarnStreamEntity
import com.aistudio.synvorix.kxmpzq.data.local.EmpireProfileEntity
import com.aistudio.synvorix.kxmpzq.data.local.MusicTrackProjectEntity
import com.aistudio.synvorix.kxmpzq.data.local.PayoutRecordEntity
import com.aistudio.synvorix.kxmpzq.data.local.SeoReportEntity
import com.aistudio.synvorix.kxmpzq.data.local.SynvorixDao
import com.aistudio.synvorix.kxmpzq.data.local.SynvorixDatabase
import com.aistudio.synvorix.kxmpzq.data.local.VaultKeyEntity
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.AgentStatus
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.model.FactoryAgentBlueprint
import com.aistudio.synvorix.kxmpzq.model.LogCategory
import com.aistudio.synvorix.kxmpzq.model.LogStatus
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.PayoutStatus
import com.aistudio.synvorix.kxmpzq.model.ResearchOpportunity
import com.aistudio.synvorix.kxmpzq.model.SeedCatalog
import com.aistudio.synvorix.kxmpzq.model.SeoOptimizationReport
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VaultKey
import com.aistudio.synvorix.kxmpzq.security.VaultCrypto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class SynvorixRepository(
    private val dao: SynvorixDao,
    private val networkAvailableProvider: () -> Boolean = { true }
) {
    constructor(context: Context) : this(
        dao = SynvorixDatabase.getInstance(context).synvorixDao(),
        networkAvailableProvider = { checkNetworkConnected(context.applicationContext) }
    )

    companion object {
        const val LOCAL_COMMANDER_ID = "commander"

        private fun checkNetworkConnected(appContext: Context): Boolean {
            return try {
                val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return true
                val network = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(network) ?: return false
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } catch (_: Throwable) {
                true
            }
        }
    }

    fun isNetworkAvailable(): Boolean = runCatching { networkAvailableProvider() }.getOrDefault(true)

    fun observeProfile(userId: String = LOCAL_COMMANDER_ID): Flow<EmpireProfile?> =
        dao.observeProfile(userId).map { it?.toDomain() }

    fun observeAgents(userId: String = LOCAL_COMMANDER_ID): Flow<List<AiAgent>> =
        dao.observeAgents(userId).map { list -> list.map { it.toDomain() } }

    fun observeStreams(userId: String = LOCAL_COMMANDER_ID): Flow<List<EarnStream>> =
        dao.observeStreams(userId).map { list -> list.map { it.toDomain() } }

    fun observeLogs(userId: String = LOCAL_COMMANDER_ID): Flow<List<ActivityLog>> =
        dao.observeLogs(userId).map { list -> list.map { it.toDomain() } }

    fun observeVaultKeys(userId: String = LOCAL_COMMANDER_ID): Flow<List<VaultKey>> =
        dao.observeVaultKeys(userId).map { list -> list.map { it.toDomain() } }

    fun observePayouts(userId: String = LOCAL_COMMANDER_ID): Flow<List<PayoutRecord>> =
        dao.observePayouts(userId).map { list -> list.map { it.toDomain() } }

    suspend fun ensureInitialEmpireSeeded(
        userId: String = LOCAL_COMMANDER_ID,
        displayName: String = "Commander"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext try {
            val now = System.currentTimeMillis()
            val existing = dao.getProfile(userId)
            if (existing != null) {
                val missingAgents = SeedCatalog.coreAgents.filter { dao.getAgent(it.id) == null }
                if (missingAgents.isNotEmpty()) {
                    dao.upsertAgents(
                        missingAgents.map { seed ->
                            AiAgentEntity(
                                id = seed.id,
                                userId = userId,
                                name = seed.name,
                                emoji = seed.emoji,
                                role = seed.role,
                                category = seed.category,
                                enabled = true,
                                status = AgentStatus.ACTIVE.name,
                                performanceScore = seed.score,
                                tasksCompleted = 0L,
                                earningsInr = 0.0,
                                customFactory = false,
                                blueprintPrompt = null,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                    )
                }
                val missingStreams = SeedCatalog.initialStreams.filter { dao.getStream("stream_${it.number}") == null }
                if (missingStreams.isNotEmpty()) {
                    dao.upsertStreams(
                        missingStreams.map { seed ->
                            EarnStreamEntity(
                                id = "stream_${seed.number}",
                                userId = userId,
                                streamNumber = seed.number,
                                title = seed.title,
                                category = seed.category,
                                platform = seed.platform,
                                assignedAgent = seed.agent,
                                enabled = seed.number <= 15L || seed.number >= 51L,
                                profitScore = seed.profit,
                                timeScore = seed.time,
                                automationScore = seed.auto,
                                scopeScore = seed.scope,
                                earnedInr = 0.0,
                                discoveredByAi = false,
                                createdAt = now,
                                updatedAt = now
                            )
                        }
                    )
                }
                return@withContext Result.success(Unit)
            }
            val cleanName = displayName.trim().ifBlank { "Commander" }.take(80)

            dao.upsertProfile(
                EmpireProfileEntity(
                    id = userId,
                    userId = userId,
                    displayName = cleanName,
                    activeTheme = SynvorixThemeId.JARVIS.name,
                    autoHourlyTheme = true,
                    language = AppLanguage.HINGLISH.name,
                    companionMode = CompanionMode.FRIENDLY.name,
                    masterAutomationActive = true,
                    engineVersion = "v3.0",
                    totalEarningsInr = 0.0,
                    totalApiCostInr = 0.0,
                    createdAt = now,
                    updatedAt = now
                )
            )

            dao.upsertAgents(
                SeedCatalog.coreAgents.map { seed ->
                    AiAgentEntity(
                        id = seed.id,
                        userId = userId,
                        name = seed.name,
                        emoji = seed.emoji,
                        role = seed.role,
                        category = seed.category,
                        enabled = true,
                        status = AgentStatus.ACTIVE.name,
                        performanceScore = seed.score,
                        tasksCompleted = 0L,
                        earningsInr = 0.0,
                        customFactory = false,
                        blueprintPrompt = null,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            )

            dao.upsertStreams(
                SeedCatalog.initialStreams.map { seed ->
                    EarnStreamEntity(
                        id = "stream_${seed.number}",
                        userId = userId,
                        streamNumber = seed.number,
                        title = seed.title,
                        category = seed.category,
                        platform = seed.platform,
                        assignedAgent = seed.agent,
                        enabled = seed.number <= 15L || seed.number >= 51L,
                        profitScore = seed.profit,
                        timeScore = seed.time,
                        automationScore = seed.auto,
                        scopeScore = seed.scope,
                        earnedInr = 0.0,
                        discoveredByAi = false,
                        createdAt = now,
                        updatedAt = now
                    )
                }
            )

            dao.insertLog(
                ActivityLogEntity(
                    id = "log_boot_v3",
                    userId = userId,
                    agentName = "ManagerAI",
                    actionTitle = "SYNVORIX Empire v3.0 Online",
                    detail = "Autopilot Ready: 17 Multi-AI Agents, 56+ Streams (incl. Top 6 Cyber Security), AI Eyes & YouTube Radar active via Firebase AI Auto-Engine.",
                    category = LogCategory.SELF_DEV.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = SynvorixThemeId.JARVIS.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(
        userId: String = LOCAL_COMMANDER_ID,
        activeTheme: SynvorixThemeId? = null,
        autoHourlyTheme: Boolean? = null,
        language: AppLanguage? = null,
        companionMode: CompanionMode? = null,
        masterAutomationActive: Boolean? = null,
        engineVersion: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            var current = dao.getProfile(userId)
            if (current == null) {
                ensureInitialEmpireSeeded(userId)
                current = dao.getProfile(userId)
                    ?: return@withContext Result.failure(IllegalStateException("Profile not initialized yet."))
            }
            val updated = current.copy(
                activeTheme = activeTheme?.name ?: current.activeTheme,
                autoHourlyTheme = autoHourlyTheme ?: current.autoHourlyTheme,
                language = language?.name ?: current.language,
                companionMode = companionMode?.name ?: current.companionMode,
                masterAutomationActive = masterAutomationActive ?: current.masterAutomationActive,
                engineVersion = engineVersion?.take(20) ?: current.engineVersion,
                updatedAt = System.currentTimeMillis()
            )
            dao.upsertProfile(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleAgent(userId: String, agent: AiAgent, enabled: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val existing = dao.getAgent(agent.id)
                    ?: return@withContext Result.failure(IllegalStateException("Agent not found"))
                dao.upsertAgent(
                    existing.copy(
                        enabled = enabled,
                        status = if (enabled) AgentStatus.ACTIVE.name else AgentStatus.STANDBY.name,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun recordAgentWork(
        userId: String,
        agent: AiAgent,
        actionTitle: String,
        detail: String,
        category: LogCategory,
        earnedDeltaInr: Double,
        apiCostInr: Double,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val safeEarn = earnedDeltaInr.coerceAtLeast(0.0)
            val safeCost = apiCostInr.coerceAtLeast(0.0)

            val existingAgent = dao.getAgent(agent.id)
            if (existingAgent != null) {
                dao.upsertAgent(
                    existingAgent.copy(
                        status = AgentStatus.ACTIVE.name,
                        tasksCompleted = existingAgent.tasksCompleted + 1L,
                        earningsInr = existingAgent.earningsInr + safeEarn,
                        performanceScore = (existingAgent.performanceScore + 1L).coerceAtMost(100L),
                        updatedAt = now
                    )
                )
            }

            val existingProfile = dao.getProfile(userId)
            if (existingProfile != null) {
                dao.upsertProfile(
                    existingProfile.copy(
                        totalEarningsInr = existingProfile.totalEarningsInr + safeEarn,
                        totalApiCostInr = existingProfile.totalApiCostInr + safeCost,
                        updatedAt = now
                    )
                )
            }

            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = agent.name.take(50),
                    actionTitle = actionTitle.take(120),
                    detail = detail.take(1200),
                    category = category.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = safeEarn,
                    apiCostInr = safeCost,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deployFactoryAgent(
        userId: String,
        blueprint: FactoryAgentBlueprint,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val safeName = blueprint.name.trim().take(50).ifBlank { "CustomAgentAI" }
            val docId = "factory_${safeName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(40)}_${now % 10000}"
            dao.upsertAgent(
                AiAgentEntity(
                    id = docId,
                    userId = userId,
                    name = safeName,
                    emoji = blueprint.emoji.trim().ifBlank { "🧬" }.take(12),
                    role = blueprint.role.trim().take(160).ifBlank { "Autonomous specialized AI worker" },
                    category = blueprint.category.trim().take(40).ifBlank { "AI-Factory" },
                    enabled = true,
                    status = AgentStatus.ACTIVE.name,
                    performanceScore = 92L,
                    tasksCompleted = 0L,
                    earningsInr = 0.0,
                    customFactory = true,
                    blueprintPrompt = blueprint.blueprintPrompt.trim().take(1000),
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "BuilderAI",
                    actionTitle = "AI-Factory Deployed $safeName",
                    detail = "6-Step Pipeline (Detect→Design→Build→Deploy→Assign→Monitor): ${blueprint.role}".take(1000),
                    category = LogCategory.FACTORY.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 1.4,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleStream(userId: String, stream: EarnStream, enabled: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
            dao.upsertStream(
                EarnStreamEntity(
                    id = stream.id,
                    userId = userId,
                    streamNumber = stream.streamNumber,
                    title = stream.title,
                    category = stream.category,
                    platform = stream.platform,
                    assignedAgent = stream.assignedAgent,
                    enabled = enabled,
                    profitScore = stream.profitScore,
                    timeScore = stream.timeScore,
                    automationScore = stream.automationScore,
                    scopeScore = stream.scopeScore,
                    earnedInr = stream.earnedInr,
                    discoveredByAi = stream.discoveredByAi,
                    createdAt = stream.createdAt,
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addDiscoveredStream(
        userId: String,
        opportunity: ResearchOpportunity,
        nextStreamNumber: Long,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            dao.upsertStream(
                EarnStreamEntity(
                    id = "stream_ai_$nextStreamNumber",
                    userId = userId,
                    streamNumber = nextStreamNumber,
                    title = opportunity.title.trim().take(80),
                    category = opportunity.category.trim().take(40).ifBlank { "Auto-Discovery" },
                    platform = opportunity.platform.trim().take(60).ifBlank { "Multi-Platform" },
                    assignedAgent = opportunity.assignedAgent.trim().take(50).ifBlank { "ResearchAI" },
                    enabled = true,
                    profitScore = opportunity.profitScore.coerceIn(1, 10).toLong(),
                    timeScore = opportunity.timeScore.coerceIn(1, 10).toLong(),
                    automationScore = opportunity.automationScore.coerceIn(1, 10).toLong(),
                    scopeScore = opportunity.scopeScore.coerceIn(1, 10).toLong(),
                    earnedInr = 0.0,
                    discoveredByAi = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "ResearchAI",
                    actionTitle = "Auto-Added Stream #$nextStreamNumber: ${opportunity.title}".take(120),
                    detail = opportunity.rationale.take(1000).ifBlank { "Scored across Profit, Time, Automation & Scope" },
                    category = LogCategory.RESEARCH.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 1.1,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addLog(
        userId: String,
        agentName: String,
        actionTitle: String,
        detail: String,
        category: LogCategory,
        status: LogStatus = LogStatus.COMPLETED,
        earnedDeltaInr: Double = 0.0,
        apiCostInr: Double = 0.0,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = agentName.trim().take(50).ifBlank { "ManagerAI" },
                    actionTitle = actionTitle.trim().take(120),
                    detail = detail.trim().take(1200).ifBlank { "Logged" },
                    category = category.name,
                    status = status.name,
                    earnedDeltaInr = earnedDeltaInr.coerceAtLeast(0.0),
                    apiCostInr = apiCostInr.coerceAtLeast(0.0),
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addVaultKey(
        userId: String,
        providerName: String,
        keyAlias: String,
        rawSecret: String,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val cleanProvider = providerName.trim().take(60)
            val cleanAlias = keyAlias.trim().take(60)
            require(cleanProvider.length >= 2) { "Provider name must be at least 2 characters." }
            require(cleanAlias.length >= 2) { "Key alias must be at least 2 characters." }

            val existing = dao.findVaultKey(userId, cleanProvider, cleanAlias)
            val encrypted = VaultCrypto.encrypt(rawSecret)
            dao.upsertVaultKey(
                VaultKeyEntity(
                    id = existing?.id ?: "vk_${UUID.randomUUID()}",
                    userId = userId,
                    providerName = cleanProvider,
                    keyAlias = cleanAlias,
                    maskedPreview = encrypted.maskedPreview.take(30),
                    encryptedCiphertext = encrypted.ciphertextBase64.take(2000),
                    ivBase64 = encrypted.ivBase64.take(128),
                    rotationVersion = (existing?.rotationVersion ?: 0L) + 1L,
                    active = true,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "VaultGuard",
                    actionTitle = if (existing != null) "AES-256 Key Updated: $cleanProvider" else "AES-256 Key Stored: $cleanProvider",
                    detail = "Encrypted alias '$cleanAlias' (${encrypted.maskedPreview}) via AES-256-GCM.",
                    category = LogCategory.VAULT.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rotateVaultKey(
        userId: String,
        existingKey: VaultKey,
        newRawSecret: String,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val encrypted = VaultCrypto.encrypt(newRawSecret)
            val nextVersion = existingKey.rotationVersion + 1L
            dao.upsertVaultKey(
                VaultKeyEntity(
                    id = existingKey.id,
                    userId = userId,
                    providerName = existingKey.providerName,
                    keyAlias = existingKey.keyAlias,
                    maskedPreview = encrypted.maskedPreview.take(30),
                    encryptedCiphertext = encrypted.ciphertextBase64.take(2000),
                    ivBase64 = encrypted.ivBase64.take(128),
                    rotationVersion = nextVersion,
                    active = true,
                    createdAt = existingKey.createdAt,
                    updatedAt = now
                )
            )
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "VaultGuard",
                    actionTitle = "Rotated Key: ${existingKey.providerName} (v$nextVersion)".take(120),
                    detail = "Re-encrypted alias '${existingKey.keyAlias}' with fresh 256-bit GCM IV.",
                    category = LogCategory.VAULT.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteVaultKey(
        userId: String,
        existingKey: VaultKey,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.deleteVaultKey(existingKey.id)
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "VaultGuard",
                    actionTitle = "Removed Key: ${existingKey.providerName}",
                    detail = "Removed alias '${existingKey.keyAlias}' from encrypted Vault.",
                    category = LogCategory.VAULT.name,
                    status = LogStatus.WARNING.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = activeTheme.name,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addPayout(
        userId: String,
        platform: String,
        method: PayoutMethod,
        amountInr: Double,
        referenceNote: String?,
        activeTheme: SynvorixThemeId,
        initialStatus: PayoutStatus = PayoutStatus.PENDING
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val cleanPlatform = platform.trim().take(60)
            require(cleanPlatform.length >= 2) { "Platform name must be at least 2 characters." }
            require(amountInr > 0.0) { "Amount must be greater than zero." }
            val taxReserve = (amountInr * 0.10 * 100).toLong() / 100.0

            dao.upsertPayout(
                PayoutRecordEntity(
                    id = "pay_${UUID.randomUUID()}",
                    userId = userId,
                    platform = cleanPlatform,
                    method = method.name,
                    amountInr = amountInr,
                    taxReserveInr = taxReserve,
                    status = initialStatus.name,
                    referenceNote = referenceNote?.trim()?.take(120),
                    createdAt = now,
                    updatedAt = now
                )
            )

            val profile = dao.getProfile(userId)
            if (profile != null) {
                dao.upsertProfile(
                    profile.copy(
                        totalEarningsInr = profile.totalEarningsInr + amountInr,
                        updatedAt = now
                    )
                )
            }

            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "AnalyticsAI",
                    actionTitle = "Payout Logged: ₹${amountInr.toInt()} from $cleanPlatform".take(120),
                    detail = "Method: ${method.label} | 10% Tax Reserve: ₹${taxReserve.toInt()}",
                    category = LogCategory.PAYMENT.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = amountInr,
                    apiCostInr = 0.0,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun settlePayout(userId: String, payout: PayoutRecord): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.upsertPayout(
                PayoutRecordEntity(
                    id = payout.id,
                    userId = userId,
                    platform = payout.platform,
                    method = payout.method,
                    amountInr = payout.amountInr,
                    taxReserveInr = payout.taxReserveInr,
                    status = PayoutStatus.SETTLED.name,
                    referenceNote = payout.referenceNote?.take(90) ?: "Settled via SYNVORIX",
                    createdAt = payout.createdAt,
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildBackupJson(
        profile: EmpireProfile?,
        agents: List<AiAgent>,
        streams: List<EarnStream>,
        payouts: List<PayoutRecord>
    ): String {
        val root = JSONObject()
        root.put("engineVersion", profile?.engineVersion ?: "v3.0")
        root.put("activeTheme", profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)
        root.put("language", profile?.language ?: AppLanguage.HINGLISH.name)
        root.put("companionMode", profile?.companionMode ?: CompanionMode.FRIENDLY.name)
        root.put("totalEarningsInr", profile?.totalEarningsInr ?: 0.0)
        root.put("totalApiCostInr", profile?.totalApiCostInr ?: 0.0)

        val agentsArr = JSONArray()
        agents.forEach { ag ->
            agentsArr.put(
                JSONObject().apply {
                    put("id", ag.id)
                    put("name", ag.name)
                    put("emoji", ag.emoji)
                    put("role", ag.role)
                    put("category", ag.category)
                    put("enabled", ag.enabled)
                    put("performanceScore", ag.performanceScore)
                    put("tasksCompleted", ag.tasksCompleted)
                    put("earningsInr", ag.earningsInr)
                    put("customFactory", ag.customFactory)
                    if (!ag.blueprintPrompt.isNullOrBlank()) {
                        put("blueprintPrompt", ag.blueprintPrompt)
                    }
                }
            )
        }
        root.put("agents", agentsArr)

        val streamsArr = JSONArray()
        streams.forEach { st ->
            streamsArr.put(
                JSONObject().apply {
                    put("id", st.id)
                    put("streamNumber", st.streamNumber)
                    put("title", st.title)
                    put("category", st.category)
                    put("platform", st.platform)
                    put("assignedAgent", st.assignedAgent)
                    put("enabled", st.enabled)
                    put("profitScore", st.profitScore)
                    put("timeScore", st.timeScore)
                    put("automationScore", st.automationScore)
                    put("scopeScore", st.scopeScore)
                    put("discoveredByAi", st.discoveredByAi)
                }
            )
        }
        root.put("streams", streamsArr)

        val payoutsArr = JSONArray()
        payouts.forEach { p ->
            payoutsArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("platform", p.platform)
                    put("method", p.method)
                    put("amountInr", p.amountInr)
                    put("taxReserveInr", p.taxReserveInr)
                    put("status", p.status)
                }
            )
        }
        root.put("payouts", payoutsArr)
        return root.toString(2)
    }

    suspend fun restoreBackupJson(userId: String = LOCAL_COMMANDER_ID, rawJson: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
            val root = JSONObject(rawJson.trim())
            val now = System.currentTimeMillis()
            val profile = dao.getProfile(userId)
            if (profile != null) {
                dao.upsertProfile(
                    profile.copy(
                        engineVersion = root.optString("engineVersion", profile.engineVersion),
                        activeTheme = SynvorixThemeId.fromRaw(root.optString("activeTheme", profile.activeTheme)).name,
                        language = AppLanguage.fromRaw(root.optString("language", profile.language)).name,
                        companionMode = CompanionMode.fromRaw(root.optString("companionMode", profile.companionMode)).name,
                        totalEarningsInr = root.optDouble("totalEarningsInr", profile.totalEarningsInr),
                        totalApiCostInr = root.optDouble("totalApiCostInr", profile.totalApiCostInr),
                        updatedAt = now
                    )
                )
            }

            var restoredAgents = 0
            val agentsArr = root.optJSONArray("agents")
            if (agentsArr != null) {
                val list = (0 until agentsArr.length()).map { i ->
                    val obj = agentsArr.getJSONObject(i)
                    restoredAgents++
                    AiAgentEntity(
                        id = obj.getString("id"),
                        userId = userId,
                        name = obj.getString("name"),
                        emoji = obj.optString("emoji", "🤖"),
                        role = obj.optString("role", ""),
                        category = obj.optString("category", "Core"),
                        enabled = obj.optBoolean("enabled", true),
                        status = if (obj.optBoolean("enabled", true)) AgentStatus.ACTIVE.name else AgentStatus.STANDBY.name,
                        performanceScore = obj.optLong("performanceScore", 90L),
                        tasksCompleted = obj.optLong("tasksCompleted", 0L),
                        earningsInr = obj.optDouble("earningsInr", 0.0),
                        customFactory = obj.optBoolean("customFactory", false),
                        blueprintPrompt = obj.optString("blueprintPrompt").takeIf { it.isNotBlank() },
                        createdAt = now,
                        updatedAt = now
                    )
                }
                if (list.isNotEmpty()) dao.upsertAgents(list)
            }

            var restoredStreams = 0
            val streamsArr = root.optJSONArray("streams")
            if (streamsArr != null) {
                val list = (0 until streamsArr.length()).map { i ->
                    val obj = streamsArr.getJSONObject(i)
                    restoredStreams++
                    EarnStreamEntity(
                        id = obj.getString("id"),
                        userId = userId,
                        streamNumber = obj.optLong("streamNumber", (i + 1).toLong()),
                        title = obj.getString("title"),
                        category = obj.optString("category", "Auto-Discovery"),
                        platform = obj.optString("platform", "Multi-Platform"),
                        assignedAgent = obj.optString("assignedAgent", "ManagerAI"),
                        enabled = obj.optBoolean("enabled", true),
                        profitScore = obj.optLong("profitScore", 8L),
                        timeScore = obj.optLong("timeScore", 8L),
                        automationScore = obj.optLong("automationScore", 8L),
                        scopeScore = obj.optLong("scopeScore", 8L),
                        earnedInr = obj.optDouble("earnedInr", 0.0),
                        discoveredByAi = obj.optBoolean("discoveredByAi", false),
                        createdAt = now,
                        updatedAt = now
                    )
                }
                if (list.isNotEmpty()) dao.upsertStreams(list)
            }

            val payoutsArr = root.optJSONArray("payouts")
            if (payoutsArr != null) {
                val list = (0 until payoutsArr.length()).map { i ->
                    val obj = payoutsArr.getJSONObject(i)
                    PayoutRecordEntity(
                        id = obj.optString("id", "pay_${UUID.randomUUID()}"),
                        userId = userId,
                        platform = obj.getString("platform"),
                        method = PayoutMethod.fromRaw(obj.optString("method")).name,
                        amountInr = obj.optDouble("amountInr", 0.0),
                        taxReserveInr = obj.optDouble("taxReserveInr", 0.0),
                        status = PayoutStatus.fromRaw(obj.optString("status")).name,
                        referenceNote = "Restored from JSON Snapshot",
                        createdAt = now,
                        updatedAt = now
                    )
                }
                if (list.isNotEmpty()) dao.upsertPayouts(list)
            }

            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = userId,
                    agentName = "ManagerAI",
                    actionTitle = "Backup Snapshot Restored",
                    detail = "Restored $restoredAgents agents and $restoredStreams streams from JSON.",
                    category = LogCategory.SELF_DEV.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = SynvorixThemeId.fromRaw(root.optString("activeTheme")).name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success("Restored $restoredAgents agents & $restoredStreams streams.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid backup JSON: ${e.localizedMessage}"))
        }
    }

    fun observeMusicTracks(userId: String = LOCAL_COMMANDER_ID): Flow<List<MusicTrackProject>> =
        dao.observeMusicTracks(userId).map { list -> list.map { it.toDomain() } }

    suspend fun saveMusicTrack(
        track: MusicTrackProject,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.upsertMusicTrack(MusicTrackProjectEntity.fromDomain(track))
            val now = System.currentTimeMillis()
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = track.userId,
                    agentName = "MusicStudioAI",
                    actionTitle = "${track.mode.label} Saved: ${track.title}",
                    detail = "${track.category.displayName} • ${track.bpm} BPM • ${track.voiceProviderUsed} • 100% Royalty-Free",
                    category = LogCategory.EXECUTION.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMusicTrack(track: MusicTrackProject): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.deleteMusicTrack(track.id)
            listOf(
                track.audioFilePath,
                track.simpleAudioPath,
                track.remixAudioPath,
                track.simpleVideoPath,
                track.remixVideoPath,
                track.thumbnailPath
            ).filter { it.isNotBlank() }.distinct().forEach { path ->
                runCatching {
                    val f = java.io.File(path)
                    if (f.exists()) f.delete()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeSeoReports(userId: String = LOCAL_COMMANDER_ID): Flow<List<SeoOptimizationReport>> =
        dao.observeSeoReports(userId).map { list -> list.map { it.toDomain() } }

    suspend fun saveSeoReport(
        report: SeoOptimizationReport,
        activeTheme: SynvorixThemeId
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.upsertSeoReport(SeoReportEntity.fromDomain(report))
            val now = System.currentTimeMillis()
            dao.insertLog(
                ActivityLogEntity(
                    id = "log_${UUID.randomUUID()}",
                    userId = report.userId,
                    agentName = "TrendRadarAI",
                    actionTitle = "YouTube SEO Pack Ready: ${report.niche.displayName}",
                    detail = "${report.keywords.size} keywords • Best Upload: ${report.bestDayLabel} ${report.bestTimeLabel}".take(1000),
                    category = LogCategory.RESEARCH.name,
                    status = LogStatus.COMPLETED.name,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.0,
                    activeTheme = activeTheme.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateSeoReport(report: SeoOptimizationReport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.upsertSeoReport(SeoReportEntity.fromDomain(report))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSeoReport(report: SeoOptimizationReport): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.deleteSeoReport(report.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
