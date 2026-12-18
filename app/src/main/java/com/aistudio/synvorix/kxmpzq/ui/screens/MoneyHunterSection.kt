package com.aistudio.synvorix.kxmpzq.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.hunter.ClientOrderStatus
import com.aistudio.synvorix.kxmpzq.hunter.HunterFixAction
import com.aistudio.synvorix.kxmpzq.hunter.MoneyHunterState
import com.aistudio.synvorix.kxmpzq.hunter.MoneyPlatform
import com.aistudio.synvorix.kxmpzq.ui.components.FiverrAutoAgentPanel
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.components.formatSecondsToMmSs
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette

@Composable
fun MoneyHunterSection(
    state: MoneyHunterState,
    onToggle24x7: (Boolean) -> Unit,
    onRunCycleNow: () -> Unit,
    onResearchPlatform: (MoneyPlatform) -> Unit,
    onCreateHoneySinghRap: () -> Unit,
    onAddClientOrder: (MoneyPlatform, String, String, Double) -> Unit,
    onMarkOrderDelivered: (String) -> Unit,
    onMarkOrderPaid: (String) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onRunAutoFix: (HunterFixAction) -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedPlatform by remember { mutableStateOf(MoneyPlatform.FIVERR) }
    var clientName by remember { mutableStateOf("") }
    var quotedInrText by remember { mutableStateOf("1500") }
    var demandBrief by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Honest Money Dashboard + Next Money Advice
        GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.72f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "💰 AI AUTO-MONEY HUNTER",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.earningGold,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = if (state.is24x7Active) "24/7 LIVE" else "STANDBY",
                    color = if (state.is24x7Active) palette.successGreen else palette.glowPrimary
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile(
                    label = "असली मिला पैसा",
                    value = formatInr(state.realSettledInr),
                    accent = palette.successGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "बाकी इनवॉइस",
                    value = formatInr(state.pendingInvoicesInr),
                    accent = palette.earningGold,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "अनुमानित पाइपलाइन",
                    value = formatInr(state.projectedPipelineInr),
                    accent = palette.glowPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.glowPrimary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "🧭 अगला पैसा कहाँ से आएगा (AI सलाह):",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.glowPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.nextMoneyAdvice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // 2. 24/7 Never-Stop Control + Honey Singh Rap Shortcut
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.55f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "24/7 ऑटोनॉमस लूप (हर 60s)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.is24x7Active) {
                            "अगली साइकिल: ${formatSecondsToMmSs(state.nextCycleSeconds)} • पूरे हुए: ${state.cyclesCompleted}"
                        } else {
                            "ऑफलाइन व ऑनलाइन दोनों में सुरक्षित • पूरे साइकिल: ${state.cyclesCompleted}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                }
                Switch(
                    checked = state.is24x7Active,
                    onCheckedChange = onToggle24x7,
                    modifier = Modifier.testTag("hunter_24x7_switch")
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = state.currentPhaseLabel,
                style = MaterialTheme.typography.bodySmall,
                color = palette.glowSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.lastResearchSummary,
                style = MaterialTheme.typography.bodySmall,
                color = palette.onCardMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "नोट: यह लूप ऐप खुले रहने तक बैकग्राउंड में लगातार चलता है। YouTube OAuth जुड़ने पर तैयार वीडियो अपने आप अपलोड होते हैं।",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onCardMuted
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRunCycleNow,
                    enabled = !state.isCycleRunning,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hunter_run_cycle_button")
                ) {
                    if (state.isCycleRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("स्कैन हो रहा...", maxLines = 1)
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Run Hunter Cycle")
                        Spacer(Modifier.width(4.dp))
                        Text("अभी स्कैन करें", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onCreateHoneySinghRap,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hunter_honey_singh_button")
                ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = "Create Honey Singh Rap")
                    Spacer(Modifier.width(4.dp))
                    Text("🎤 Honey Rap", maxLines = 1)
                }
            }
        }

        // 3. All 9 Money Platforms Horizontal Tracker
        Text(
            text = "🌐 9 कमाई प्लेटफॉर्म्स (ईमानदार रियल स्टेटस)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(state.platformSnapshots, key = { it.platform.name }) { snap ->
                GlassHudCard(
                    modifier = Modifier.width(276.dp),
                    borderColor = if (snap.isDirectConnected) {
                        palette.successGreen.copy(alpha = 0.7f)
                    } else {
                        palette.cardBorder
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${snap.platform.emoji} ${snap.platform.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        StatusPill(
                            text = if (snap.platform.canAutoUploadDirect && snap.isDirectConnected) {
                                "AUTO UPLOAD"
                            } else {
                                "AI ASSIST"
                            },
                            color = if (snap.isDirectConnected) palette.successGreen else palette.glowPrimary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = snap.readinessLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.earningGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "मिला: ${formatInr(snap.settledInr)}  •  बाकी: ${formatInr(snap.pendingInr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = snap.latestAiIdea.ifBlank { snap.platform.capabilityNoteHi },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onResearchPlatform(snap.platform) },
                            enabled = !state.isCycleRunning,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hunter_research_${snap.platform.name}")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = "Research ${snap.platform.displayName}", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Research", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(snap.platform.launchUrl))
                                    )
                                }.isSuccess
                                if (!opened) onNotify("${snap.platform.displayName} ब्राउज़र नहीं खुल पाया।")
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("hunter_open_${snap.platform.name}")
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Open ${snap.platform.displayName}", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("खोलें", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3B. Dedicated Fiverr Auto-Earning Agent (Auto Run + Gemini Analysis + WebView)
        FiverrAutoAgentPanel(onNotify = onNotify)

        // 4. Client Handling Engine (Fiverr / Upwork / Freelancer / Direct)
        GlassHudCard(borderColor = palette.glowSecondary.copy(alpha = 0.6f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WorkOutline, contentDescription = "Client Manager", tint = palette.glowSecondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "🤝 क्लाइंट हैंडलर (Fiverr / Upwork / Direct)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "क्लाइंट का मैसेज या डिमांड यहाँ डालें — AI पूरा काम और क्लाइंट को भेजने वाला रिप्लाई तैयार कर देगा।",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onCardMuted
            )
            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(MoneyPlatform.entries) { pf ->
                    val isSel = pf == selectedPlatform
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSel) palette.glowPrimary else palette.cardSurface,
                        border = BorderStroke(1.dp, if (isSel) palette.glowPrimary else palette.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { selectedPlatform = pf }
                            .testTag("client_platform_${pf.name}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "${pf.emoji} ${pf.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("क्लाइंट का नाम") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("client_name_input")
                )
                OutlinedTextField(
                    value = quotedInrText,
                    onValueChange = { quotedInrText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("कीमत (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("client_quote_input")
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = demandBrief,
                onValueChange = { demandBrief = it },
                label = { Text("क्लाइंट की मांग / मैसेज पेस्ट करें") },
                placeholder = { Text("उदा: मुझे YouTube के लिए 30s Punjabi Rap Beat या AI Script चाहिए") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_brief_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val amount = quotedInrText.toDoubleOrNull() ?: 1500.0
                    onAddClientOrder(selectedPlatform, clientName, demandBrief, amount)
                    clientName = ""
                    demandBrief = ""
                },
                enabled = !state.isPreparingOrder && demandBrief.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("prepare_client_work_button")
            ) {
                if (state.isPreparingOrder) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("AI काम व रिप्लाई बना रहा है...")
                } else {
                    Text("AI से काम और डिलीवरी रिप्लाई तैयार करें")
                }
            }

            if (state.clientOrders.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.clientOrders.forEach { order ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(
                                1.dp,
                                when (order.status) {
                                    ClientOrderStatus.PAYMENT_SETTLED -> palette.successGreen.copy(alpha = 0.7f)
                                    ClientOrderStatus.READY_TO_DELIVER -> palette.earningGold.copy(alpha = 0.7f)
                                    else -> palette.cardBorder
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${order.platform.emoji} ${order.clientName} (${formatInr(order.quotedInr)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusPill(
                                        text = order.status.labelHi,
                                        color = if (order.status == ClientOrderStatus.PAYMENT_SETTLED) {
                                            palette.successGreen
                                        } else {
                                            palette.earningGold
                                        }
                                    )
                                    IconButton(
                                        onClick = { onDeleteOrder(order.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_order_${order.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete Order",
                                            tint = palette.onCardMuted
                                        )
                                    }
                                }
                                Text(
                                    text = "मांग: ${order.demandBrief}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onCardMuted
                                )
                                if (order.aiDeliverableText.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = order.aiDeliverableText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (order.deliveryReplyText.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "रिप्लाई: ${order.deliveryReplyText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.glowPrimary
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val payload = "${order.aiDeliverableText}\n\n---\n${order.deliveryReplyText}".trim()
                                            clipboard.setText(AnnotatedString(payload))
                                            onNotify("✓ काम और रिप्लाई कॉपी हो गया!")
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Deliverable", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val payload = "${order.aiDeliverableText}\n\n---\n${order.deliveryReplyText}".trim()
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, payload)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(shareIntent, "Deliver to ${order.clientName}"))
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share Deliverable", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Share", maxLines = 1)
                                    }
                                }
                                if (order.status != ClientOrderStatus.PAYMENT_SETTLED) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (order.status != ClientOrderStatus.DELIVERED_TO_CLIENT) {
                                            OutlinedButton(
                                                onClick = { onMarkOrderDelivered(order.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("Delivered मार्क करें", maxLines = 1)
                                            }
                                        }
                                        Button(
                                            onClick = { onMarkOrderPaid(order.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.successGreen),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("mark_paid_${order.id}")
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Payment Received", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Payment मिला ✓", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Auto-Monitor & Self-Healing Diagnostics
        GlassHudCard(borderColor = palette.cardBorder) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.HealthAndSafety, contentDescription = "Auto Diagnostics", tint = palette.successGreen)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "🩺 ऑटो-मॉनिटरिंग और तुरंत ठीक करें (Auto-Fix)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.diagnostics.forEach { diag ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface.copy(alpha = 0.7f),
                        border = BorderStroke(
                            1.dp,
                            if (diag.isHealthy) palette.successGreen.copy(alpha = 0.4f) else palette.earningGold.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (diag.isHealthy) "✓ ${diag.title}" else "⚠️ ${diag.title}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (diag.isHealthy) palette.successGreen else palette.earningGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = diag.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onCardMuted
                                )
                            }
                            if (diag.fixAction != HunterFixAction.NONE) {
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onRunAutoFix(diag.fixAction) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("hunter_fix_${diag.id}")
                                ) {
                                    Icon(Icons.Filled.AutoFixHigh, contentDescription = "Auto Fix", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Fix", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
