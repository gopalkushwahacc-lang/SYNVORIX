package com.aistudio.synvorix.kxmpzq.controlcenter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ControlCenterScreen(
    modifier: Modifier = Modifier,
    initialTabIdx: Int = 0,
    initialApiOptionId: String? = null,
    deepLinkNonce: Long = 0L,
    controlViewModel: ControlCenterViewModel = viewModel()
) {
    val state by controlViewModel.uiState.collectAsStateWithLifecycle()
    var selectedTabIdx by rememberSaveable { mutableIntStateOf(initialTabIdx.coerceIn(0, 9)) }
    var targetApiOptionId by rememberSaveable { mutableStateOf(initialApiOptionId) }

    LaunchedEffect(deepLinkNonce) {
        if (deepLinkNonce > 0L) {
            selectedTabIdx = initialTabIdx.coerceIn(0, 9)
            if (!initialApiOptionId.isNullOrBlank()) {
                targetApiOptionId = initialApiOptionId
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CCBg)
    ) {
        // Header
        Surface(
            color = CCSurface,
            border = BorderStroke(1.dp, CCPrimary.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📊 Control Center",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = CCText
                    )
                    Text(
                        text = "10-Module Command & Verified Ledger",
                        style = MaterialTheme.typography.labelSmall,
                        color = CCMuted
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CCPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CCPrimary.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = formatInr(state.totalVerifiedEarningsInr),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CCPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Scrollable 10-tab selector bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlCenterTab.entries.forEach { tab ->
                val isSelected = selectedTabIdx == tab.index
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) CCPrimary else CCSurface,
                    border = BorderStroke(1.dp, if (isSelected) CCPrimary else CCBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { selectedTabIdx = tab.index }
                        .testTag("cc_tab_${tab.index}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else CCText
                        )
                    }
                }
            }
        }

        // Inline banner if active
        state.bannerMessage?.let { msg ->
            Surface(
                color = CCPrimary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CCPrimary.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = CCText,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = controlViewModel::dismissBanner) {
                        Icon(Icons.Filled.Close, contentDescription = "Dismiss alert", tint = CCPrimary)
                    }
                }
            }
        }

        // Active Tab Body
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTabIdx) {
                0 -> EarningsDashboardTab(
                    state = state,
                    onAutoRunAll = controlViewModel::runFullAutoRunPipeline
                )
                1 -> ApiKeyManagerTab(
                    state = state,
                    preselectedOptionId = targetApiOptionId,
                    onSaveAndConnect = controlViewModel::saveAndConnectApiKey,
                    onDisconnect = controlViewModel::disconnectApiKey
                )
                2 -> SystemHealthTab(
                    state = state,
                    onScanHealth = controlViewModel::scanSwarmHealth,
                    onRunAutoFix = controlViewModel::runNetworkAutoFixNow,
                    onRetryFailedTasks = controlViewModel::retryFailedTasksNow
                )
                3 -> DailyReportTab(
                    state = state,
                    onGenerateReportNow = controlViewModel::generateDailyReportNow,
                    onSaveTomorrowPlan = controlViewModel::updateTomorrowPlan,
                    onDraftTomorrowPlanWithAi = controlViewModel::generateTomorrowPlanWithAi
                )
                4 -> NotificationHistoryTab(
                    state = state,
                    onClearCustomLogs = controlViewModel::clearCustomNotifications,
                    onJumpToApiKeys = { optId ->
                        if (!optId.isNullOrBlank()) targetApiOptionId = optId
                        selectedTabIdx = ControlCenterTab.API_KEYS.index
                    },
                    onApproveSwarmTask = controlViewModel::approveSwarmAlert
                )
                5 -> GrowthChartTab(state = state)
                6 -> PayoutTrackerTab(
                    state = state,
                    onLogVerifiedPayout = controlViewModel::logManualVerifiedPayout,
                    onJumpToApiKeys = {
                        targetApiOptionId = "RAZORPAY_API"
                        selectedTabIdx = ControlCenterTab.API_KEYS.index
                    },
                    onNotifyBanner = controlViewModel::showBanner
                )
                7 -> HighProfitTasksTab(
                    state = state,
                    onFetchHighProfitTasks = controlViewModel::fetchHighProfitTasksWithAi,
                    onQueueTaskToAiWorker = controlViewModel::queueOpportunityToAiWorker
                )
                8 -> ExpenseTrackerTab(
                    state = state,
                    onAddExpense = controlViewModel::addExpense,
                    onDeleteExpense = controlViewModel::deleteExpense
                )
                else -> TrendingOpportunitiesTab(
                    state = state,
                    onScanTrending = controlViewModel::scanTrendingOpportunitiesWithAi,
                    onQueueTaskToAiWorker = controlViewModel::queueOpportunityToAiWorker
                )
            }
        }
    }
}
