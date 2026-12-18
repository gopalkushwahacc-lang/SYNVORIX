package com.aistudio.synvorix.kxmpzq.controlcenter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerLiveStatus
import com.aistudio.synvorix.kxmpzq.health.DiagnosticLogStore
import com.aistudio.synvorix.kxmpzq.health.DiagnosticSeverity
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val CCBg = Color(0xFF0D0D0D)
internal val CCSurface = Color(0xFF171717)
internal val CCBorder = Color(0xFF2B2B2B)
internal val CCPrimary = Color(0xFFFF5722)
internal val CCGreen = Color(0xFF22C55E)
internal val CCAmber = Color(0xFFF59E0B)
internal val CCRed = Color(0xFFEF4444)
internal val CCText = Color(0xFFF5F5F5)
internal val CCMuted = Color(0xFF9E9E9E)

internal fun formatInr(amount: Double): String = "₹${"%,.2f".format(amount)}"

internal fun formatTs(ms: Long): String {
    if (ms <= 0L) return "Just now"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).apply {
        timeZone = ApexDateTimeUtils.IST_TIMEZONE
    }.format(Date(ms))
}

@Composable
internal fun ControlCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CCBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CCSurface, contentColor = CCText),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
internal fun ccTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = CCText,
    unfocusedTextColor = CCText,
    focusedBorderColor = CCPrimary,
    unfocusedBorderColor = CCBorder,
    focusedLabelColor = CCPrimary,
    unfocusedLabelColor = CCMuted,
    cursorColor = CCPrimary
)

@Composable
fun EarningsDashboardTab(
    state: ControlCenterUiState,
    onAutoRunAll: () -> Unit = {}
) {
    val connectedCount = state.platformEarnings.count { it.isConnected }
    val profitColor = if (state.netProfitInr >= 0.0) CCGreen else CCRed
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.65f)) {
                Text(
                    text = "VERIFIED EARNINGS & NET PROFIT LEDGER",
                    style = MaterialTheme.typography.labelMedium,
                    color = CCPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatInr(state.totalVerifiedEarningsInr),
                    style = MaterialTheme.typography.headlineMedium,
                    color = CCText,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("cc_total_verified_earnings")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("API/Tool Expenses: ${formatInr(state.totalExpensesInr)}", style = MaterialTheme.typography.labelSmall, color = CCRed)
                    Text("Net Profit: ${formatInr(state.netProfitInr)}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = profitColor)
                }
                Text(
                    text = "$connectedCount/${state.platformEarnings.size} platform APIs connected. Stays ₹0.00 until real verified payouts arrive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
                Button(
                    onClick = onAutoRunAll,
                    colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cc_earnings_autorun_btn")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto Run Earning Pipeline", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("⚡ Auto Run (20 Workers + YouTube + Fiverr)", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(state.platformEarnings, key = { it.platform }) { row ->
            ControlCard(
                borderColor = if (row.isConnected) CCGreen.copy(alpha = 0.45f) else CCBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.platform,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CCText
                        )
                        Text(
                            text = if (row.isConnected) {
                                "API Connected (${row.maskedKey.ifBlank { "Configured" }})"
                            } else {
                                "No API Connected — add key in Tab 2"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (row.isConnected) CCGreen else CCMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatInr(row.verifiedInr),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (row.verifiedInr > 0.0) CCGreen else CCText
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeyManagerTab(
    state: ControlCenterUiState,
    preselectedOptionId: String? = null,
    onSaveAndConnect: (PlatformApiOption, String) -> Unit,
    onDisconnect: (PlatformApiOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var selectedOptionId by rememberSaveable(preselectedOptionId) {
        val initial = preselectedOptionId?.takeIf { target ->
            ControlCenterCatalog.apiOptions.any { it.id.equals(target, ignoreCase = true) }
        } ?: ControlCenterCatalog.apiOptions.first().id
        mutableStateOf(initial)
    }
    val selectedOption = remember(selectedOptionId) {
        ControlCenterCatalog.apiOptions.firstOrNull { it.id.equals(selectedOptionId, ignoreCase = true) }
            ?: ControlCenterCatalog.apiOptions.first()
    }
    var keyInput by rememberSaveable { mutableStateOf("") }
    var revealSecret by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Key, contentDescription = "API Key Manager", tint = CCPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Save & Connect Platform API Key",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CCText
                    )
                }
                Text(
                    text = "Keys are encrypted with AES-GCM and stored inside AiKeyStore.kt.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedOption.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Platform") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = ccTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("cc_platform_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        containerColor = CCSurface
                    ) {
                        ControlCenterCatalog.apiOptions.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayName, color = CCText) },
                                onClick = {
                                    selectedOptionId = option.id
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("API Key / Token (${selectedOption.hint})") },
                    singleLine = true,
                    visualTransformation = if (revealSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealSecret = !revealSecret }) {
                            Icon(
                                imageVector = if (revealSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (revealSecret) "Hide key" else "Show key",
                                tint = CCMuted
                            )
                        }
                    },
                    colors = ccTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cc_api_key_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSaveAndConnect(selectedOption, keyInput)
                            keyInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cc_save_api_key_button")
                    ) {
                        Text("Save & Connect", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onDisconnect(selectedOption) },
                        border = BorderStroke(1.dp, CCBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear", color = CCMuted)
                    }
                }
            }
        }

        item {
            Text(
                text = "CONNECTED PLATFORMS (${state.platformEarnings.count { it.isConnected }})",
                style = MaterialTheme.typography.labelMedium,
                color = CCPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.platformEarnings.filter { it.isConnected }, key = { it.platform }) { row ->
            ControlCard(borderColor = CCGreen.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.platform, fontWeight = FontWeight.Bold, color = CCText)
                        Text(
                            text = row.maskedKey.ifBlank { "Encrypted Key Stored" },
                            style = MaterialTheme.typography.bodySmall,
                            color = CCGreen
                        )
                    }
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Connected", tint = CCGreen)
                }
            }
        }
    }
}

@Composable
fun SystemHealthTab(
    state: ControlCenterUiState,
    onScanHealth: () -> Unit,
    onRunAutoFix: () -> Unit = {},
    onRetryFailedTasks: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        DiagnosticLogStore.ensureLoaded(context)
    }
    val diagnosticEvents by DiagnosticLogStore.events.collectAsStateWithLifecycle()

    val net = state.workerNetwork
    val workingCnt = net.nodes.count { it.status == WorkerLiveStatus.WORKING }
    val onlineCnt = net.nodes.count { it.status == WorkerLiveStatus.ONLINE }
    val alertingCnt = net.nodes.count { it.status == WorkerLiveStatus.ALERTING }
    val offlineCnt = net.nodes.count { it.status == WorkerLiveStatus.OFFLINE }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCAmber.copy(alpha = 0.55f)) {
                Text(
                    text = "🔋 24/7 BACKGROUND RELIABILITY (BATTERY SETTINGS)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = CCAmber
                )
                Text(
                    text = "अगर फोन Doze/Battery Saver में बैकग्राउंड टास्क रोकता है, तो नीचे क्लिक कर 'Unrestricted / Ignore Battery Optimization' चुनें।",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }.onFailure {
                            val appDetails = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(appDetails) }
                        }
                    },
                    border = BorderStroke(1.dp, CCAmber),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cc_battery_optimization_btn")
                ) {
                    Text("Open Battery Optimization Settings", fontWeight = FontWeight.Bold, color = CCAmber)
                }
            }
        }

        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🩺 ERROR & AUTO-HEAL DIAGNOSTICS (${diagnosticEvents.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = CCPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (diagnosticEvents.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { DiagnosticLogStore.clear(context) },
                            border = BorderStroke(1.dp, CCBorder),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Clear", color = CCMuted)
                        }
                    }
                }
                if (diagnosticEvents.isEmpty()) {
                    Text(
                        text = "कोई HTTP/OAuth/API त्रुटि दर्ज नहीं — सभी मॉड्यूल सामान्य चल रहे हैं।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CCGreen
                    )
                } else {
                    diagnosticEvents.take(6).forEach { ev ->
                        val evColor = when (ev.severity) {
                            DiagnosticSeverity.RECOVERED -> CCGreen
                            DiagnosticSeverity.WARN -> CCAmber
                            DiagnosticSeverity.ERROR -> CCRed
                            DiagnosticSeverity.INFO -> CCPrimary
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CCBg,
                            border = BorderStroke(1.dp, evColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "[${ev.severity.badge}] ${ev.module}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = evColor
                                    )
                                    Text(
                                        text = formatTs(ev.timestampMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CCMuted
                                    )
                                }
                                Text(ev.titleHi, style = MaterialTheme.typography.labelMedium, color = CCText, fontWeight = FontWeight.Bold)
                                Text(ev.detailHi, style = MaterialTheme.typography.bodySmall, color = CCMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                if (ev.recoveryAction.isNotBlank()) {
                                    Text("↪ ${ev.recoveryAction}", style = MaterialTheme.typography.labelSmall, color = CCGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
        // Startup Self-Test & Core Diagnostics Card
        state.startupHealth?.let { report ->
            item {
                val badgeColor = if (report.overallHealthy) CCGreen else CCAmber
                ControlCard(borderColor = badgeColor.copy(alpha = 0.65f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "🩺 STARTUP SELF-TEST (${report.passedCount}/${report.totalCount} PASS)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor
                            )
                            Text(
                                text = report.summaryHi,
                                style = MaterialTheme.typography.bodySmall,
                                color = CCText
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onScanHealth,
                            colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cc_rerun_selftest_button")
                        ) {
                            Text("Re-Test", fontWeight = FontWeight.Bold)
                        }
                    }
                    report.checks.forEach { chk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = if (chk.passed) "✅" else "⚠️",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chk.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (chk.passed) CCGreen else CCAmber
                                )
                                Text(
                                    text = chk.detailHi,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CCMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Central 20-Worker Network + 5-Stage Pipeline + Failed Task Auto-Retry Card
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.7f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🔗 CENTRAL AI WORKER NETWORK",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CCPrimary
                        )
                        Text(
                            text = "${net.nodes.size.coerceAtLeast(20)} Connected Workers • 5-Min Idle Auto-Fix (${net.autoFixRuns} runs)",
                            style = MaterialTheme.typography.bodySmall,
                            color = CCMuted
                        )
                    }
                    Button(
                        onClick = onRunAutoFix,
                        colors = ButtonDefaults.buttonColors(containerColor = CCGreen, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cc_run_autofix_button")
                    ) {
                        Text("🔧 Auto-Fix", fontWeight = FontWeight.Bold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HealthStatChip("Working", workingCnt.toString(), CCGreen, Modifier.weight(1f))
                    HealthStatChip("Online", onlineCnt.toString(), CCPrimary, Modifier.weight(1f))
                    HealthStatChip("Alerting", alertingCnt.toString(), CCAmber, Modifier.weight(1f))
                    HealthStatChip("Failed", state.failedTasksCount.toString(), CCRed, Modifier.weight(1f))
                }
                if (net.pipelineStages.isNotEmpty()) {
                    Text(
                        text = "5-STAGE PIPELINE:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CCPrimary
                    )
                    net.pipelineStages.forEach { st ->
                        Text(
                            text = "• Stage ${st.stage.stepNumber}: ${st.stage.label} — ${st.workingWorkers}/${st.totalWorkers} workers active (${st.queuedTasks} queued)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CCText
                        )
                    }
                }
                Button(
                    onClick = onRetryFailedTasks,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.failedTasksCount > 0) CCAmber else CCSurface,
                        contentColor = if (state.failedTasksCount > 0) Color.Black else CCText
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cc_retry_failed_btn")
                ) {
                    Text(
                        text = if (state.failedTasksCount > 0) {
                            "🔄 Retry ${state.failedTasksCount} Failed Task(s) Now"
                        } else {
                            "🔄 Check & Retry Failed Tasks (${offlineCnt} offline nodes)"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = net.lastSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = CCText
                )
            }
        }

        // All 10 Connected Worker Nodes with Status Indicator
        items(net.nodes, key = { "node_${it.workerIndex}" }) { node ->
            val statusColor = when (node.status) {
                WorkerLiveStatus.WORKING -> CCGreen
                WorkerLiveStatus.ONLINE -> CCPrimary
                WorkerLiveStatus.ALERTING -> CCAmber
                WorkerLiveStatus.OFFLINE -> CCRed
            }
            ControlCard(borderColor = statusColor.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${node.workerIndex} ${node.codename} (${node.platformFocus})",
                            fontWeight = FontWeight.Bold,
                            color = CCText
                        )
                        Text(
                            text = node.currentTaskTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "● ${node.status.label.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "Idle: ${node.idleMinutes}m | Done: ${node.tasksCompleted} | Auto-Fixes: ${node.autoFixCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CCMuted
                )
                if (node.peerAlertNote.isNotBlank()) {
                    Text(
                        text = "↪ ${node.peerAlertNote}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CCAmber,
                        maxLines = 2
                    )
                }
            }
        }

        // Inter-Worker Alert & Peer Handoff Feed
        if (net.interWorkerAlerts.isNotEmpty()) {
            item {
                Text(
                    text = "INTER-WORKER ALERTS & AUTO-FIX HANDOFFS (${net.interWorkerAlerts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = CCAmber,
                    fontWeight = FontWeight.Bold
                )
            }
            items(net.interWorkerAlerts.take(8), key = { it.id }) { alert ->
                ControlCard(borderColor = CCAmber.copy(alpha = 0.45f)) {
                    Text(
                        text = "${alert.fromWorker} → ${alert.toWorker}",
                        fontWeight = FontWeight.Bold,
                        color = CCAmber
                    )
                    Text(alert.reason, style = MaterialTheme.typography.bodySmall, color = CCText)
                    Text(alert.autoFixAction, style = MaterialTheme.typography.labelSmall, color = CCGreen)
                }
            }
        }

        // Swarm Overview Header
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${state.swarmAgents.size.coerceAtLeast(20)} SWARM AGENTS HEALTH",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CCText
                    )
                    Button(
                        onClick = onScanHealth,
                        colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cc_scan_health_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Scan health", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthStatChip("Active", state.swarmActiveTotal.toString(), CCGreen, Modifier.weight(1f))
                    HealthStatChip("Pending", state.swarmPendingTotal.toString(), CCAmber, Modifier.weight(1f))
                    HealthStatChip("Failover", state.swarmFailoverTotal.toString(), CCRed, Modifier.weight(1f))
                }
            }
        }

        items(state.swarmAgents, key = { it.agentIndex }) { agent ->
            ControlCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(agent.codename, fontWeight = FontWeight.Bold, color = CCText)
                        Text(agent.specialty, style = MaterialTheme.typography.bodySmall, color = CCMuted)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CCGreen.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CCGreen.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = agent.stateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = CCGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "Active: ${agent.activeTaskCount}  |  Pending API/OTP: ${agent.pendingTaskCount}  |  Failovers: ${agent.failoverSpawnCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CCMuted
                )
            }
        }

        item {
            Text(
                text = "RECENT TASK LOGS (${state.recentTaskLogs.size})",
                style = MaterialTheme.typography.labelMedium,
                color = CCPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.recentTaskLogs.isEmpty() && state.workerTasks.isEmpty()) {
            item {
                ControlCard {
                    Text("No task logs recorded yet.", color = CCMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            items(state.recentTaskLogs.take(10), key = { it.id }) { log ->
                ControlCard {
                    Text("${log.agentName}: ${log.actionTitle}", fontWeight = FontWeight.SemiBold, color = CCText)
                    Text(log.detail, style = MaterialTheme.typography.bodySmall, color = CCMuted, maxLines = 2)
                    Text("${log.status} • ${formatTs(log.createdAt)}", style = MaterialTheme.typography.labelSmall, color = CCPrimary)
                }
            }
        }
    }
}

@Composable
private fun HealthStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontWeight = FontWeight.ExtraBold, color = color, style = MaterialTheme.typography.titleMedium)
            Text(label, color = CCText, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun DailyReportTab(
    state: ControlCenterUiState,
    onGenerateReportNow: () -> Unit,
    onSaveTomorrowPlan: (String) -> Unit,
    onDraftTomorrowPlanWithAi: () -> Unit
) {
    var planDraft by remember(state.tomorrowPlan) { mutableStateOf(state.tomorrowPlan) }
    val activeWorkerCount = state.workerTasks.count { it.status.name == "ACTIVE" }
    val doneWorkerCount = state.workerTasks.count { it.status.name == "DELIVERED" || it.status.name == "PAID" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TODAY'S VERIFIED SUMMARY", fontWeight = FontWeight.Bold, color = CCPrimary)
                    Button(
                        onClick = onGenerateReportNow,
                        colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cc_generate_report_button")
                    ) {
                        Text("Generate Now")
                    }
                }
                Text("Verified Earnings: ${formatInr(state.totalVerifiedEarningsInr)}", fontWeight = FontWeight.Bold, color = CCText)
                Text(
                    "Swarm Ops Active: ${state.swarmActiveTotal}/500 | AI Worker Active: $activeWorkerCount | Delivered/Paid: $doneWorkerCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
            }
        }

        item {
            ControlCard {
                Text("TOMORROW'S ACTION PLAN", fontWeight = FontWeight.Bold, color = CCText)
                OutlinedTextField(
                    value = planDraft,
                    onValueChange = { planDraft = it },
                    minLines = 3,
                    maxLines = 6,
                    colors = ccTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveTomorrowPlan(planDraft) },
                        colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cc_save_tomorrow_plan_button")
                    ) {
                        Text("Save Plan")
                    }
                    OutlinedButton(
                        onClick = onDraftTomorrowPlanWithAi,
                        enabled = !state.isAiBusy,
                        border = BorderStroke(1.dp, CCPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cc_ai_tomorrow_plan_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "AI Draft", tint = CCPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (state.isAiBusy) "Drafting..." else "AI Draft", color = CCPrimary)
                    }
                }
            }
        }

        items(state.dailyReports, key = { it.dateKey }) { rep ->
            ControlCard {
                Text("Date: ${rep.dateKey}", fontWeight = FontWeight.Bold, color = CCPrimary)
                Text(rep.summaryMessage, style = MaterialTheme.typography.bodySmall, color = CCText)
            }
        }
    }
}

@Composable
fun NotificationHistoryTab(
    state: ControlCenterUiState,
    onClearCustomLogs: () -> Unit,
    onJumpToApiKeys: (String?) -> Unit,
    onApproveSwarmTask: (Int) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCAmber.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = CCAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("SYNVORIX ALERT HISTORY (${state.notifications.size})", fontWeight = FontWeight.Bold, color = CCText)
                    }
                    IconButton(onClick = onClearCustomLogs) {
                        Icon(Icons.Filled.Delete, contentDescription = "Clear custom alerts", tint = CCMuted)
                    }
                }
                Text(
                    "All API key requests, pre-action approvals, OTP pauses, and verified payout alerts appear here with 1-tap actions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
            }
        }

        items(state.notifications, key = { it.id }) { alert ->
            ControlCard(borderColor = if (alert.resolved) CCGreen.copy(alpha = 0.4f) else CCAmber.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (alert.resolved) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = alert.title,
                            tint = if (alert.resolved) CCGreen else CCAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(alert.title, fontWeight = FontWeight.Bold, color = CCText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(formatTs(alert.timestampMillis), style = MaterialTheme.typography.labelSmall, color = CCMuted)
                }
                Text(alert.message, style = MaterialTheme.typography.bodySmall, color = CCMuted)
                if (!alert.resolved) {
                    val taskId = alert.swarmTaskId
                    if (taskId != null && alert.apiOptionId.isNullOrBlank()) {
                        Button(
                            onClick = { onApproveSwarmTask(taskId) },
                            colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("1-Tap Approve & Resume Task #$taskId", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onJumpToApiKeys(alert.apiOptionId) },
                            border = BorderStroke(1.dp, CCPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("1-Tap Fix in API Key Manager →", color = CCPrimary)
                        }
                    }
                }
            }
        }
    }
}
