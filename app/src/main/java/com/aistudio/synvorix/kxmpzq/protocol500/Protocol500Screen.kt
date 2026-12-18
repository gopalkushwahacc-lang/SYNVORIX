package com.aistudio.synvorix.kxmpzq.protocol500

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette

/**
 * SEPARATE MODULE: ALEX COMMAND 500-Feature Autonomous Multi-Agent Protocol.
 * - Strict Truthfulness: Shows ₹0.00 verified earnings unless real verified revenue is logged.
 * - 10 Sub-Agents Swarm with automatic failover recovery.
 * - No new login/sign-up portal; marks third-party logins as Pending - Login Required & sends push alert.
 */
@Composable
fun Protocol500ModuleSection() {
    val context = LocalContext.current
    val palette = LocalSynvorixPalette.current
    val engine = remember(context) { Protocol500SwarmEngine.getInstance(context) }

    LaunchedEffect(engine) {
        engine.ensureStarted()
    }

    val uiState by engine.uiState.collectAsStateWithLifecycle()

    var innerTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf<ProtocolSection?>(null) }
    var statusFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Active, 2=Pending API, 3=Pending Login/OTP
    var displayLimit by remember { mutableIntStateOf(40) }

    val activeCount = remember(uiState.features) {
        uiState.features.count {
            it.status == LiveTaskStatus.ACTIVE_RUNNING || it.status == LiveTaskStatus.ACTIVE_LOCAL_PREP
        }
    }
    val pendingApiCount = remember(uiState.features) {
        uiState.features.count { it.status == LiveTaskStatus.PENDING_API_KEY }
    }
    val pendingHumanCount = remember(uiState.features) {
        uiState.features.count {
            it.status == LiveTaskStatus.PENDING_LOGIN || it.status == LiveTaskStatus.PENDING_APPROVAL
        }
    }

    val filteredFeatures = remember(uiState.features, searchQuery, selectedSection, statusFilter) {
        uiState.features.filter { item ->
            val matchSec = selectedSection == null || item.spec.section == selectedSection
            val matchStatus = when (statusFilter) {
                1 -> item.status == LiveTaskStatus.ACTIVE_RUNNING || item.status == LiveTaskStatus.ACTIVE_LOCAL_PREP
                2 -> item.status == LiveTaskStatus.PENDING_API_KEY
                3 -> item.status == LiveTaskStatus.PENDING_LOGIN || item.status == LiveTaskStatus.PENDING_APPROVAL
                else -> true
            }
            val matchQuery = searchQuery.isBlank() ||
                item.spec.name.contains(searchQuery, ignoreCase = true) ||
                item.spec.id.toString() == searchQuery.trim()
            matchSec && matchStatus && matchQuery
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Honest Truth Header Card
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.65f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "SYNVORIX 500 Protocol",
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "SYNVORIX 500-Protocol Swarm",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "10 Sub-Agents • Cycle #${uiState.swarmCycleCount} • Honest Mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowSecondary
                    )
                }

                Switch(
                    checked = uiState.isSwarmRunning,
                    onCheckedChange = { engine.setSwarmRunning(it) },
                    modifier = Modifier.testTag("p500_swarm_switch")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Actual Verified Earnings (Strictly ₹0.00 until verified revenue is earned)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x33000000),
                border = BorderStroke(1.dp, palette.earningGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "ACTUAL VERIFIED EARNINGS (REAL ONLY)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.onCardMuted
                    )
                    Text(
                        text = "₹${"%,.2f".format(uiState.actualVerifiedEarningsInr)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.earningGold
                    )
                    Text(
                        text = "No fake numbers: Jab tak APIs/platforms se real earning verify nahi hoti, yeh ₹0.00 rahega.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Real Status Counts Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = "Active: $activeCount",
                    color = palette.successGreen,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = "Need API: $pendingApiCount",
                    color = palette.earningGold,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    text = "Login/OTP: $pendingHumanCount",
                    color = palette.dangerRed,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = uiState.lastStatusBanner,
                style = MaterialTheme.typography.bodySmall,
                color = palette.glowSecondary
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { engine.triggerImmediateSwarmScan(notifyMissingTopAlert = true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.glowPrimary,
                        contentColor = Color(0xFF031018)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("p500_scan_now_btn")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan 500 & Alert", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = { engine.generateMidnightReportNow() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("12 AM Report", fontSize = 12.sp)
                }
            }
        }

        // Sub-navigation inside Separate 500-Protocol Module
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "All 500 Tasks",
                1 to "20 Swarm Agents",
                2 to "API Keys (${uiState.credentialSlots.count { it.isConfigured }}/21)",
                3 to "Alerts & Reports (${uiState.alerts.size})"
            ).forEach { (idx, label) ->
                val isSel = innerTab == idx
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSel) palette.glowPrimary.copy(alpha = 0.24f) else palette.cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSel) palette.glowPrimary else palette.cardBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { innerTab = idx }
                        .testTag("p500_inner_tab_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSel) palette.glowPrimary else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (innerTab) {
            1 -> SwarmAgentsOverviewPanel(agents = uiState.agents)
            2 -> ApiVaultCredentialsPanel(
                slots = uiState.credentialSlots,
                onSaveCredential = { key, value -> engine.saveApiCredential(key, value) }
            )
            3 -> HumanAlertsAndReportsPanel(
                alerts = uiState.alerts,
                dailyReports = uiState.dailyReports,
                actualVerifiedEarningsInr = uiState.actualVerifiedEarningsInr,
                onTriggerAlertPush = { id -> engine.triggerSingleTaskFollowUp(id) },
                onApproveTask = { id -> engine.approveHumanTask(id) },
                onGenerateReportNow = { engine.generateMidnightReportNow() },
                onRecordVerifiedEarning = { tid, amt -> engine.recordVerifiedPlatformEarning(tid, amt) }
            )
            else -> {
                // Search & Filters for All 500 Tasks
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        displayLimit = 40
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search 500") },
                    label = { Text("Search 1–500 features (e.g. Amazon, Binance, 64)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Status Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to "All (${uiState.features.size})",
                        1 to "Active ($activeCount)",
                        2 to "Pending API ($pendingApiCount)",
                        3 to "Pending Login/OTP ($pendingHumanCount)"
                    ).forEach { (fIdx, label) ->
                        val sel = statusFilter == fIdx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) palette.earningGold.copy(alpha = 0.22f) else palette.cardSurface,
                            border = BorderStroke(1.dp, if (sel) palette.earningGold else palette.cardBorder),
                            modifier = Modifier.clickable {
                                statusFilter = fIdx
                                displayLimit = 40
                            }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) palette.earningGold else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Sections A–G Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selectedSection == null) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
                        border = BorderStroke(1.dp, if (selectedSection == null) palette.glowPrimary else palette.cardBorder),
                        modifier = Modifier.clickable {
                            selectedSection = null
                            displayLimit = 40
                        }
                    ) {
                        Text(
                            text = "All Sections A–G",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    ProtocolSection.entries.forEach { sec ->
                        val sel = selectedSection == sec
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
                            border = BorderStroke(1.dp, if (sel) palette.glowPrimary else palette.cardBorder),
                            modifier = Modifier.clickable {
                                selectedSection = sec
                                displayLimit = 40
                            }
                        ) {
                            Text(
                                text = "${sec.code}: ${sec.rangeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) palette.glowPrimary else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Showing ${minOf(displayLimit, filteredFeatures.size)} of ${filteredFeatures.size} tasks",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )

                filteredFeatures.take(displayLimit).forEach { item ->
                    val statusColor = when (item.status) {
                        LiveTaskStatus.ACTIVE_RUNNING, LiveTaskStatus.ACTIVE_LOCAL_PREP -> palette.successGreen
                        LiveTaskStatus.PENDING_API_KEY -> palette.earningGold
                        LiveTaskStatus.PENDING_LOGIN, LiveTaskStatus.PENDING_APPROVAL -> palette.dangerRed
                        LiveTaskStatus.FAILOVER_RETRY -> palette.glowSecondary
                    }
                    GlassHudCard(borderColor = statusColor.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${item.spec.id} • ${item.spec.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Section ${item.spec.section.code} • Agent: Swarm-${item.assignedAgentIndex.toString().padStart(2, '0')} • Verified: ₹${"%.2f".format(item.verifiedEarningsInr)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.glowSecondary
                                )
                            }
                            StatusPill(text = item.status.label, color = statusColor)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.lastDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onCardMuted
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { engine.triggerSingleTaskFollowUp(item.spec.id) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (item.status == LiveTaskStatus.ACTIVE_RUNNING || item.status == LiveTaskStatus.ACTIVE_LOCAL_PREP) {
                                        "Follow Up 24/7"
                                    } else {
                                        "Send Alert"
                                    },
                                    fontSize = 11.sp
                                )
                            }
                            if (item.status == LiveTaskStatus.PENDING_API_KEY) {
                                Button(
                                    onClick = { innerTab = 2 },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add API Key", fontSize = 11.sp)
                                }
                            } else if (item.status == LiveTaskStatus.PENDING_LOGIN || item.status == LiveTaskStatus.PENDING_APPROVAL) {
                                Button(
                                    onClick = { engine.approveHumanTask(item.spec.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Confirm Action", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                if (filteredFeatures.size > displayLimit) {
                    OutlinedButton(
                        onClick = { displayLimit += 60 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Load More Tasks (${filteredFeatures.size - displayLimit} remaining)")
                    }
                }
            }
        }
    }
}
