package com.aistudio.synvorix.kxmpzq.controlcenter

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.paymentreceiver.AutoPaymentReceiverPanel

@Composable
fun GrowthChartTab(state: ControlCenterUiState) {
    var show30Days by rememberSaveable { mutableStateOf(false) }
    val bars = if (show30Days) state.growthLast30Days else state.growthLast7Days
    val maxVal = (bars.maxOfOrNull { it.amountInr } ?: 0.0).coerceAtLeast(100.0)
    val periodSum = bars.sumOf { it.amountInr }
    val periodLabel = if (show30Days) "30-DAY" else "7-DAY"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$periodLabel VERIFIED GROWTH CHART", fontWeight = FontWeight.Bold, color = CCPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !show30Days,
                            onClick = { show30Days = false },
                            label = { Text("7D", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CCPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = CCPrimary,
                                labelColor = CCMuted
                            ),
                            modifier = Modifier.testTag("cc_chart_7d_chip")
                        )
                        FilterChip(
                            selected = show30Days,
                            onClick = { show30Days = true },
                            label = { Text("30D", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CCPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = CCPrimary,
                                labelColor = CCMuted
                            ),
                            modifier = Modifier.testTag("cc_chart_30d_chip")
                        )
                    }
                }
                Text(
                    text = "${if (show30Days) "30-Day" else "7-Day"} Total: ${formatInr(periodSum)}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = CCText
                )
                Text(
                    text = "Bar height reflects real settled payouts only (₹0.00 until APIs pay out).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
                Spacer(Modifier.height(6.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    val count = bars.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * if (show30Days) 0.62f else 0.48f).coerceAtLeast(3.dp.toPx())
                    val chartHeight = size.height - 16.dp.toPx()

                    for (step in 0..3) {
                        val y = chartHeight * (step / 3f)
                        drawLine(
                            color = CCBorder,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    bars.forEachIndexed { idx, point ->
                        val ratio = (point.amountInr / maxVal).toFloat().coerceIn(0f, 1f)
                        val barHeight = maxOf(ratio * chartHeight, 4.dp.toPx())
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = chartHeight - barHeight
                        drawRoundRect(
                            color = if (point.amountInr > 0.0) CCPrimary else CCBorder,
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }

                if (!show30Days) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        bars.forEach { point ->
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = point.dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CCText,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "₹${point.amountInr.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (point.amountInr > 0.0) CCGreen else CCMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else if (bars.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(bars.first().dayLabel, style = MaterialTheme.typography.labelSmall, color = CCMuted)
                        Text(bars[bars.size / 2].dayLabel, style = MaterialTheme.typography.labelSmall, color = CCMuted)
                        Text(bars.last().dayLabel, style = MaterialTheme.typography.labelSmall, color = CCText)
                    }
                }
            }
        }
    }
}

@Composable
fun PayoutTrackerTab(
    state: ControlCenterUiState,
    onLogVerifiedPayout: (platform: String, amountInr: Double, status: String) -> Unit,
    onJumpToApiKeys: () -> Unit = {},
    onNotifyBanner: (String) -> Unit = {}
) {
    var platformInput by rememberSaveable { mutableStateOf("Fiverr") }
    var amountInput by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf("WITHDRAWABLE") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Text("PAYOUT LEDGER SUMMARY", fontWeight = FontWeight.Bold, color = CCPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PayoutSummaryBox("Pending", state.totalPendingInr, CCAmber, Modifier.weight(1f))
                    PayoutSummaryBox("Withdrawable", state.totalWithdrawableInr, CCPrimary, Modifier.weight(1f))
                    PayoutSummaryBox("Paid", state.totalPaidInr, CCGreen, Modifier.weight(1f))
                }
            }
        }

        item {
            AutoPaymentReceiverPanel(
                onJumpToApiKeys = onJumpToApiKeys,
                onNotifyBanner = onNotifyBanner
            )
        }

        item {
            ControlCard {
                Text("Log Platform Settlement", fontWeight = FontWeight.Bold, color = CCText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = platformInput,
                        onValueChange = { platformInput = it },
                        label = { Text("Platform") },
                        singleLine = true,
                        colors = ccTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("INR (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = ccTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PENDING", "WITHDRAWABLE", "SETTLED").forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CCPrimary.copy(alpha = 0.25f),
                                selectedLabelColor = CCPrimary,
                                labelColor = CCMuted
                            )
                        )
                    }
                }
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        onLogVerifiedPayout(platformInput, amt, selectedStatus)
                        if (amt > 0.0) amountInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Record Payout Entry", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(state.payoutRows, key = { it.platform }) { row ->
            ControlCard {
                Text(row.platform, fontWeight = FontWeight.Bold, color = CCText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Pending: ${formatInr(row.pendingInr)}", style = MaterialTheme.typography.bodySmall, color = CCAmber)
                    Text("Ready: ${formatInr(row.withdrawableInr)}", style = MaterialTheme.typography.bodySmall, color = CCPrimary)
                    Text("Paid: ${formatInr(row.paidInr)}", style = MaterialTheme.typography.bodySmall, color = CCGreen)
                }
            }
        }
    }
}

@Composable
private fun PayoutSummaryBox(label: String, value: Double, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = CCMuted)
        Text(formatInr(value), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun HighProfitTasksTab(
    state: ControlCenterUiState,
    onFetchHighProfitTasks: () -> Unit,
    onQueueTaskToAiWorker: (AiOpportunitySuggestion) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Text("AI HIGH-PROFIT TASK ADVISOR", fontWeight = FontWeight.Bold, color = CCPrimary)
                Text(
                    "Ask AI for the highest-paying realistic tasks right now based on your connected APIs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
                Button(
                    onClick = onFetchHighProfitTasks,
                    enabled = !state.isAiBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cc_fetch_high_profit_button")
                ) {
                    if (state.isAiBusy) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Suggest tasks", modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isAiBusy) "Analyzing Market..." else "Find Highest-Paying Tasks")
                }
            }
        }

        if (state.highProfitSuggestions.isEmpty()) {
            item {
                ControlCard {
                    Text(
                        "Tap 'Find Highest-Paying Tasks' above to generate realistic, high-margin client & content tasks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CCMuted
                    )
                }
            }
        } else {
            items(state.highProfitSuggestions, key = { it.id }) { item ->
                SuggestionCard(item = item, onQueue = { onQueueTaskToAiWorker(item) })
            }
        }
    }
}

@Composable
fun ExpenseTrackerTab(
    state: ControlCenterUiState,
    onAddExpense: (serviceName: String, amountInr: Double, note: String) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    var serviceName by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            val profitColor = if (state.netProfitInr >= 0.0) CCGreen else CCRed
            val loggedManualCost = state.expenses.sumOf { it.amountInr }
            val apiUsageCost = (state.totalExpensesInr - loggedManualCost).coerceAtLeast(0.0)
            val incomeSources = state.platformEarnings.filter { it.verifiedInr > 0.0 }
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Text("EARNINGS vs EXPENSES & NET PROFIT", fontWeight = FontWeight.Bold, color = CCPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Verified Income (Paid + Ready)", color = CCMuted)
                    Text(formatInr(state.totalVerifiedEarningsInr), color = CCGreen, fontWeight = FontWeight.Bold)
                }
                if (state.totalPendingInr > 0.0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pending Client / Payout Settlement", color = CCMuted)
                        Text(formatInr(state.totalPendingInr), color = CCAmber, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Logged Tool / API Subscriptions", color = CCMuted)
                    Text(formatInr(loggedManualCost), color = CCRed, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Measured AI / API Usage Cost", color = CCMuted)
                    Text(formatInr(apiUsageCost), color = CCRed, fontWeight = FontWeight.SemiBold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total Expenses", color = CCMuted)
                    Text(formatInr(state.totalExpensesInr), color = CCRed, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Net Profit (Income - Expenses)", color = CCText, fontWeight = FontWeight.Bold)
                    Text(formatInr(state.netProfitInr), color = profitColor, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        item {
            val incomeSources = state.platformEarnings.filter { it.verifiedInr > 0.0 }
            ControlCard {
                Text("VERIFIED INCOME SOURCES BREAKDOWN", fontWeight = FontWeight.Bold, color = CCPrimary)
                if (incomeSources.isEmpty()) {
                    Text(
                        text = "अभी तक कोई सत्यापित आय दर्ज नहीं है (₹0.00)। Fiverr/YouTube/Payout सेटल होते ही यहाँ स्रोत-वार आय दिखेगी।",
                        style = MaterialTheme.typography.bodySmall,
                        color = CCMuted
                    )
                } else {
                    incomeSources.forEach { src ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(src.platform, color = CCText, fontWeight = FontWeight.SemiBold)
                            Text(formatInr(src.verifiedInr), color = CCGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            ControlCard {
                Text("Log API / Tool Expense", fontWeight = FontWeight.Bold, color = CCText)
                OutlinedTextField(
                    value = serviceName,
                    onValueChange = { serviceName = it },
                    label = { Text("Service (e.g. ElevenLabs, Domain, Gemini)") },
                    singleLine = true,
                    colors = ccTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Cost (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = ccTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note") },
                        singleLine = true,
                        colors = ccTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        onAddExpense(serviceName, amt, noteText)
                        if (serviceName.isNotBlank() && amt > 0.0) {
                            serviceName = ""
                            amountText = ""
                            noteText = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cc_add_expense_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add expense", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Expense", fontWeight = FontWeight.Bold)
                }
            }
        }

        items(state.expenses, key = { it.id }) { exp ->
            ControlCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(exp.serviceName, fontWeight = FontWeight.Bold, color = CCText)
                        Text(
                            text = "${exp.note.ifBlank { "API / Tool Cost" }} • ${formatTs(exp.timestampMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CCMuted
                        )
                    }
                    Text(formatInr(exp.amountInr), color = CCRed, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { onDeleteExpense(exp.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete expense", tint = CCMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun TrendingOpportunitiesTab(
    state: ControlCenterUiState,
    onScanTrending: () -> Unit,
    onQueueTaskToAiWorker: (AiOpportunitySuggestion) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ControlCard(borderColor = CCPrimary.copy(alpha = 0.6f)) {
                Text("LIVE TRENDING OPPORTUNITIES", fontWeight = FontWeight.Bold, color = CCPrimary)
                Text(
                    "Scan real-time digital & YouTube/freelance trends and push directly to AI Worker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CCMuted
                )
                Button(
                    onClick = onScanTrending,
                    enabled = !state.isAiBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cc_scan_trending_button")
                ) {
                    if (state.isAiBusy) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.TrendingUp, contentDescription = "Scan trends", modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isAiBusy) "Scanning Trends..." else "Scan Trending Opportunities")
                }
            }
        }

        if (state.trendingOpportunities.isEmpty()) {
            item {
                ControlCard {
                    Text(
                        "Tap 'Scan Trending Opportunities' to discover live market demand.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CCMuted
                    )
                }
            }
        } else {
            items(state.trendingOpportunities, key = { it.id }) { item ->
                SuggestionCard(item = item, onQueue = { onQueueTaskToAiWorker(item) })
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    item: AiOpportunitySuggestion,
    onQueue: () -> Unit
) {
    ControlCard(borderColor = CCBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(item.title, fontWeight = FontWeight.Bold, color = CCText, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(item.platform, style = MaterialTheme.typography.labelMedium, color = CCPrimary, fontWeight = FontWeight.Bold)
        }
        Text(item.potentialNote, style = MaterialTheme.typography.bodySmall, color = CCGreen)
        Text(item.actionPlan, style = MaterialTheme.typography.bodySmall, color = CCMuted)
        Button(
            onClick = onQueue,
            colors = ButtonDefaults.buttonColors(containerColor = CCPrimary, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            Text("+ Queue to AI Worker", fontWeight = FontWeight.Bold)
        }
    }
}
