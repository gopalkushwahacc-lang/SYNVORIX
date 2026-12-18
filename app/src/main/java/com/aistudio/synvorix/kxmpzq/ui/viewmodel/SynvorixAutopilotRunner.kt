package com.aistudio.synvorix.kxmpzq.ui.viewmodel

import com.aistudio.synvorix.kxmpzq.data.MissingAiKeyException
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CyberWorkflowPackage
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.FutureRadarResult
import com.aistudio.synvorix.kxmpzq.model.LiveWorkStep
import com.aistudio.synvorix.kxmpzq.model.LogCategory
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.ResearchOpportunity
import com.aistudio.synvorix.kxmpzq.model.SeedCatalog
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal class SynvorixAutopilotRunner(
    private val repository: SynvorixRepository,
    private val aiService: SynvorixAiService,
    private val currentUserId: String
) {
    fun phaseLabelForCycle(cycleIndex: Int): String = when (cycleIndex % 4) {
        0 -> "⚡ Auto-Sprint (Multi-AI Army)"
        1 -> "🔬 Auto-Research (Unlimited Streams)"
        2 -> "🛡️ CyberGuardAI Security Audit"
        else -> "📡 YouTube Future Tech Radar"
    }

    suspend fun runPhase(
        cycleIndex: Int,
        agents: List<AiAgent>,
        streams: List<EarnStream>,
        payoutAccount: PayoutAccountProfile,
        language: AppLanguage,
        theme: SynvorixThemeId,
        turboMode: Boolean,
        onLiveSteps: (List<LiveWorkStep>) -> Unit,
        onResearch: (List<ResearchOpportunity>) -> Unit,
        onCyber: (CyberWorkflowPackage) -> Unit,
        onRadar: (FutureRadarResult) -> Unit
    ): String {
        return when (cycleIndex % 4) {
            0 -> runSprintPhase(agents, language, theme, turboMode, onLiveSteps)
            1 -> runResearchPhase(streams, agents, theme, onResearch)
            2 -> runCyberPhase(cycleIndex, agents, payoutAccount, language, theme, turboMode, onCyber)
            else -> runRadarPhase(agents, language, theme, onRadar)
        }
    }

    private suspend fun runSprintPhase(
        agents: List<AiAgent>,
        language: AppLanguage,
        theme: SynvorixThemeId,
        turboMode: Boolean,
        onLiveSteps: (List<LiveWorkStep>) -> Unit
    ): String {
        val selected = agents.filter { it.enabled }.take(3)
        if (selected.isEmpty()) return "Enable at least 1 AI Agent for auto-sprint."

        var steps = selected.mapIndexed { idx, ag ->
            LiveWorkStep(
                stepIndex = idx + 1,
                agentName = ag.name,
                taskName = "Autopilot: ${ag.role}",
                etaLabel = if (turboMode) "~2s" else "~4s",
                projectedEarningInr = 380.0 + (idx * 200.0),
                apiCostInr = 0.65,
                activeTheme = theme,
                outputPreview = "Running ${ag.name} automatically...",
                isCompleted = false
            )
        }
        onLiveSteps(steps)

        var successCount = 0
        var firstError: Exception? = null
        for ((idx, agent) in selected.withIndex()) {
            try {
                val output = aiService.runAgentExecution(
                    agent = agent,
                    taskPrompt = "Autopilot Cycle: Execute highest-ROI digital deliverable for ${agent.role}",
                    language = language,
                    turboMode = turboMode
                )
                val earned = 0.0
                repository.recordAgentWork(
                    userId = currentUserId,
                    agent = agent,
                    actionTitle = "Autopilot: ${agent.name}",
                    detail = output,
                    category = LogCategory.EXECUTION,
                    earnedDeltaInr = earned,
                    apiCostInr = 0.65,
                    activeTheme = theme
                )
                successCount++
                steps = steps.mapIndexed { i, step ->
                    if (i == idx) {
                        step.copy(
                            taskName = "Completed: ${agent.name}",
                            projectedEarningInr = 0.0,
                            outputPreview = output,
                            isCompleted = true
                        )
                    } else step
                }
                onLiveSteps(steps)
                if (idx < selected.lastIndex) {
                    kotlinx.coroutines.delay(150L)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (firstError == null) firstError = e
                steps = steps.mapIndexed { i, step ->
                    if (i == idx) {
                        step.copy(
                            taskName = "Waiting: ${agent.name}",
                            outputPreview = e.localizedMessage ?: "Waiting for retry...",
                            isCompleted = false
                        )
                    } else step
                }
                onLiveSteps(steps)
                if (SynvorixAiService.isOfflineFailure(e) || e is com.aistudio.synvorix.kxmpzq.data.MissingAiKeyException) {
                    break
                }
            }
        }
        if (successCount == 0 && firstError != null) {
            throw firstError
        }
        return "⚡ Multi-AI Sprint: $successCount/${selected.size} agents executed & logged"
    }

    private suspend fun runResearchPhase(
        streams: List<EarnStream>,
        agents: List<AiAgent>,
        theme: SynvorixThemeId,
        onResearch: (List<ResearchOpportunity>) -> Unit
    ): String {
        val existingTitles = streams.map { it.title }
        val opps = aiService.researchNewEarningMethods(
            focusArea = "High-automation AI, YouTube monetization & India/Global SaaS",
            existingTitles = existingTitles
        )
        onResearch(opps)
        val top = opps.firstOrNull { cand ->
            existingTitles.none { it.equals(cand.title, ignoreCase = true) }
        }
        val nextNum = (streams.maxOfOrNull { it.streamNumber } ?: 56L) + 1L
        if (top != null) {
            repository.addDiscoveredStream(currentUserId, top, nextNum, theme)
            agents.firstOrNull { it.name.equals("ResearchAI", true) }?.let { ra ->
                repository.recordAgentWork(
                    userId = currentUserId,
                    agent = ra,
                    actionTitle = "Autopilot Research: Stream #$nextNum",
                    detail = "${top.title} on ${top.platform}",
                    category = LogCategory.RESEARCH,
                    earnedDeltaInr = 0.0,
                    apiCostInr = 0.85,
                    activeTheme = theme
                )
            }
            return "🔬 ResearchAI discovered & added #$nextNum: ${top.title}"
        }
        return "🔬 ResearchAI evaluated ${opps.size} opportunities"
    }

    private suspend fun runCyberPhase(
        cycleIndex: Int,
        agents: List<AiAgent>,
        account: PayoutAccountProfile,
        language: AppLanguage,
        theme: SynvorixThemeId,
        turboMode: Boolean,
        onCyber: (CyberWorkflowPackage) -> Unit
    ): String {
        val field = SeedCatalog.topCyberEarningFields[cycleIndex % SeedCatalog.topCyberEarningFields.size]
        val payoutSummary = if (account.upiOrBankTarget.isNotBlank()) {
            "${account.preferredMethod.label}: ${account.upiOrBankTarget}"
        } else {
            "Configure payout target in Vault → Payments"
        }
        val pkg = aiService.runCyberSecurityWorkflow(
            fieldTitle = "${field.titleEn} (${field.titleHi})",
            authorizedScopeOrTarget = field.defaultScopeHint,
            payoutAccountSummary = payoutSummary,
            estimatedHintInr = field.baseDeliverableInr,
            language = language,
            turboMode = turboMode
        )
        onCyber(pkg)

        val agent = agents.firstOrNull { it.name.equals(field.assignedAgent, true) }
            ?: agents.firstOrNull { it.name.equals("CyberGuardAI", true) }
        if (agent != null) {
            repository.recordAgentWork(
                userId = currentUserId,
                agent = agent,
                actionTitle = "Autopilot Cyber: ${field.titleEn.take(40)}",
                detail = pkg.auditOrBountyDraft.take(260),
                category = LogCategory.EXECUTION,
                earnedDeltaInr = 0.0,
                apiCostInr = 0.95,
                activeTheme = theme
            )
        }
        return "🛡️ CyberGuardAI built ${field.titleEn} package"
    }

    private suspend fun runRadarPhase(
        agents: List<AiAgent>,
        language: AppLanguage,
        theme: SynvorixThemeId,
        onRadar: (FutureRadarResult) -> Unit
    ): String {
        val result = aiService.searchYoutubeFutureSystems(
            topicQuery = "Futuristic autonomous AI workflows, YouTube trends & beyond-ordinary automation 2026",
            language = language
        )
        onRadar(result)
        val radarAgent = agents.firstOrNull { it.name.equals("TrendRadarAI", true) }
            ?: agents.firstOrNull { it.name.equals("ResearchAI", true) }
        if (radarAgent != null) {
            repository.recordAgentWork(
                userId = currentUserId,
                agent = radarAgent,
                actionTitle = "Autopilot Radar: ${result.trends.size} Future Trends",
                detail = result.trends.joinToString(" | ") { it.systemName }.take(380),
                category = LogCategory.RESEARCH,
                earnedDeltaInr = 0.0,
                apiCostInr = 0.9,
                activeTheme = theme
            )
        }
        return "📡 YouTube Radar synced ${result.trends.size} futuristic systems"
    }
}
