package com.aistudio.synvorix.kxmpzq.protocol500

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette

@Composable
internal fun SwarmAgentsOverviewPanel(
    agents: List<SwarmSubAgentState>
) {
    val palette = LocalSynvorixPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "10-Agent Autonomous Swarm (Auto-Failover Enabled)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Har sub-agent 50 tasks manage karta hai. Agar koi agent overload ya fail ho, toh instant backup sub-agent spawn hota hai.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onCardMuted
        )
        agents.forEach { agent ->
            GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = agent.codename,
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = agent.codename,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = agent.specialty,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onCardMuted
                            )
                        }
                    }
                    StatusPill(
                        text = agent.stateLabel,
                        color = palette.successGreen
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Active: ${agent.activeTaskCount} | Pending Key/Login: ${agent.pendingTaskCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.earningGold
                    )
                    Text(
                        text = "Failovers: ${agent.failoverSpawnCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowSecondary
                    )
                }
            }
        }
    }
}

@Composable
internal fun ApiVaultCredentialsPanel(
    slots: List<ApiCredentialSlot>,
    onSaveCredential: (String, String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var editingKey by remember { mutableStateOf<String?>(null) }
    var draftValue by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "External Platform API Keys (Optional & Local)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "Koi bhi API Key add karte hi usse jude sabhi features turant 'Active - Running 24/7' ho jayenge aur continuous follow-up shuru ho jayega.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onCardMuted
        )

        slots.forEach { slot ->
            GlassHudCard(
                borderColor = if (slot.isConfigured) {
                    palette.successGreen.copy(alpha = 0.6f)
                } else {
                    palette.cardBorder
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = slot.displayName,
                            tint = if (slot.isConfigured) palette.successGreen else palette.earningGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = slot.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (slot.isConfigured) slot.maskedValue else slot.hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (slot.isConfigured) palette.successGreen else palette.onCardMuted
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (editingKey == slot.key) {
                                editingKey = null
                            } else {
                                editingKey = slot.key
                                draftValue = ""
                            }
                        },
                        modifier = Modifier.testTag("p500_edit_key_${slot.key}")
                    ) {
                        Text(
                            text = if (slot.isConfigured) "Update" else "Add Key",
                            fontSize = 11.sp
                        )
                    }
                }

                if (editingKey == slot.key) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = draftValue,
                        onValueChange = { draftValue = it },
                        label = { Text("Enter ${slot.displayName}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (draftValue.isNotBlank()) {
                                    onSaveCredential(slot.key, draftValue.trim())
                                    editingKey = null
                                    draftValue = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save & Activate")
                        }
                        if (slot.isConfigured) {
                            OutlinedButton(
                                onClick = {
                                    onSaveCredential(slot.key, "")
                                    editingKey = null
                                    draftValue = ""
                                }
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HumanAlertsAndReportsPanel(
    alerts: List<ProtocolAlertItem>,
    dailyReports: List<DailyVerifiedReport>,
    actualVerifiedEarningsInr: Double,
    onTriggerAlertPush: (Int) -> Unit,
    onApproveTask: (Int) -> Unit,
    onGenerateReportNow: () -> Unit,
    onRecordVerifiedEarning: (Int, Double) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var taskIdInput by remember { mutableStateOf("1") }
    var amountInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 12:00 AM Daily Reports Section
        GlassHudCard(borderColor = palette.glowSecondary.copy(alpha = 0.6f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Assessment,
                        contentDescription = "Daily Report",
                        tint = palette.glowSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Daily 12:00 AM Verified Reports",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                OutlinedButton(onClick = onGenerateReportNow) {
                    Text("Run Now", fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Actual Verified Earnings Total: ₹${"%.2f".format(actualVerifiedEarningsInr)} (Zero fake numbers)",
                style = MaterialTheme.typography.labelMedium,
                color = palette.earningGold,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            dailyReports.take(5).forEach { report ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x28000000),
                    border = BorderStroke(1.dp, palette.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Date: ${report.dateKey} • Verified: ₹${"%.2f".format(report.verifiedEarningsInr)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = report.summaryMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onCardMuted
                        )
                    }
                }
            }
        }

        // Manual Real Verified Earnings Entry (Strict Rule 1: Only real user/API verified earnings)
        GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.5f)) {
            Text(
                text = "Log Real Verified Platform Payout",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.earningGold
            )
            Text(
                text = "Jab kisi platform (jaise Amazon, YouTube, Fiverr, Binance) se asli paisa aaye, tabhi yahan verified payout log karein.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onCardMuted
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = taskIdInput,
                    onValueChange = { taskIdInput = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Task # (1-500)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Verified ₹") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    val tid = taskIdInput.toIntOrNull()?.coerceIn(1, 500) ?: 1
                    val amt = amountInput.toDoubleOrNull() ?: 0.0
                    if (amt > 0.0) {
                        onRecordVerifiedEarning(tid, amt)
                        amountInput = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.earningGold,
                    contentColor = Color(0xFF0F0800)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Verified Earning ✓", fontWeight = FontWeight.Bold)
            }
        }

        // Pending Human Alerts List
        Text(
            text = "High-Priority Action Alerts (${alerts.size} Pending)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        alerts.take(25).forEach { alert ->
            GlassHudCard(borderColor = palette.dangerRed.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = palette.earningGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "#${alert.taskId} ${alert.taskName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = alert.alertText,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onTriggerAlertPush(alert.taskId) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Send Push Alert", fontSize = 11.sp)
                    }
                    if (alert.requirementType != TaskRequirementType.API_KEY_REQUIRED) {
                        Button(
                            onClick = { onApproveTask(alert.taskId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Confirm Login/OTP", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
