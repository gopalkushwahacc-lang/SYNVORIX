package com.aistudio.synvorix.kxmpzq.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerDatabase
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerRepository
import com.aistudio.synvorix.kxmpzq.aiworker.TaskStatus
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerLiveStatus
import com.aistudio.synvorix.kxmpzq.controlcenter.ControlCenterLocalStore
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.paymentreceiver.InvoiceRecord
import com.aistudio.synvorix.kxmpzq.paymentreceiver.PaymentReceiverEngine
import com.aistudio.synvorix.kxmpzq.paymentreceiver.UpiQrGenerator
import com.aistudio.synvorix.kxmpzq.protocol500.Protocol500SwarmEngine
import com.aistudio.synvorix.kxmpzq.protocol500.TaskRequirementType
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class BalanceBreakdown(
    val verifiedPaidInr: Double = 0.0,
    val withdrawableInr: Double = 0.0,
    val pendingInr: Double = 0.0,
    val expensesInr: Double = 0.0
) {
    val totalVerifiedInr: Double get() = verifiedPaidInr + withdrawableInr
    val netProfitInr: Double get() = totalVerifiedInr - expensesInr
}

@Composable
fun AutoEarnActionDeck(
    payouts: List<PayoutRecord>,
    totalApiCostInr: Double,
    musicTracks: List<MusicTrackProject>,
    onNotify: (String) -> Unit,
    onStartAutopilotAndSwarm: () -> Unit,
    onOpenControlCenterTab: (tabIdx: Int, apiOptionId: String?) -> Unit,
    onCameraPhotoCaptured: (Uri) -> Unit,
    onAutoUploadTrack: (MusicTrackProject, MusicCreationMode) -> Unit,
    onOpenMusicStudio: () -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val swarmEngine = remember(context) { Protocol500SwarmEngine.getInstance(context) }
    val paymentEngine = remember(context) { PaymentReceiverEngine.getInstance(context) }
    val aiKeyStore = remember(context) { AiKeyStore(context) }
    val workerRepo = remember(context) { AIWorkerRepository(AIWorkerDatabase.getInstance(context)) }
    val networkEngine = remember(context) { AIWorkerNetworkEngine.getInstance(context) }
    val ccLocalStore = remember(context) { ControlCenterLocalStore(context) }

    val swarmState by swarmEngine.uiState.collectAsStateWithLifecycle()
    val networkSnapshot by networkEngine.snapshot.collectAsStateWithLifecycle()
    val payoutAccount by aiKeyStore.payoutAccountFlow.collectAsStateWithLifecycle(initialValue = PayoutAccountProfile())
    val workerTasks by workerRepo.tasksFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    val unresolvedAlerts = swarmState.alerts.count { !it.isResolved } +
        workerTasks.count { it.status == TaskStatus.PENDING_OTP || it.status == TaskStatus.PENDING_LOGIN }

    val pulseTransition = rememberInfiniteTransition(label = "alex_alert_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    var showBalanceCard by remember { mutableStateOf(false) }
    var balanceBreakdown by remember { mutableStateOf(BalanceBreakdown()) }
    var showInlineQrCard by remember { mutableStateOf(false) }
    var inlineQrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var inlineUpiUri by remember { mutableStateOf("") }
    var latestInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            onNotify("📷 Photo captured! AI Vision & Thumbnail Engine me load ho rahi hai...")
            onCameraPhotoCaptured(uri)
        } else {
            onNotify("Camera capture cancel hua.")
        }
    }

    LaunchedEffect(showInlineQrCard, payoutAccount.upiOrBankTarget, payoutAccount.accountHolder) {
        if (showInlineQrCard && payoutAccount.upiOrBankTarget.contains("@")) {
            val uri = UpiQrGenerator.buildUpiPayUri(
                upiId = payoutAccount.upiOrBankTarget,
                payeeName = payoutAccount.accountHolder,
                amountInr = null,
                transactionNote = "SYNVORIX Direct Client Payout"
            )
            inlineUpiUri = uri
            inlineQrBitmap = withContext(Dispatchers.Default) {
                UpiQrGenerator.generateQrBitmap(uri, sizePx = 420)
            }
        }
    }

    GlassHudCard(
        borderColor = palette.glowPrimary.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "⚡ AUTO-EARN COMMAND DECK",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.glowPrimary
                )
                Text(
                    text = "Guest Mode • Receive-Only • Zero Spend Buttons",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
            }
            StatusPill(
                text = "ACTIVE ${swarmState.agents.size} SWARM",
                color = if (swarmState.isSwarmRunning) palette.successGreen else palette.earningGold
            )
        }

        Spacer(Modifier.height(10.dp))

        // Row 1: Dashboard Actions (Check Balance + Start AI Swarm)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scope.launch(Dispatchers.IO) {
                        val paid = payouts.filter { it.status.equals("SETTLED", true) }.sumOf { it.amountInr }
                        val withdrawable = payouts.filter {
                            it.status.equals("WITHDRAWABLE", true) || it.status.equals("READY", true)
                        }.sumOf { it.amountInr } + swarmState.actualVerifiedEarningsInr
                        val pending = payouts.filter { it.status.equals("PENDING", true) }.sumOf { it.amountInr }
                        val expenseLogSum = ccLocalStore.getExpenses().sumOf { it.amountInr }
                        val breakdown = BalanceBreakdown(
                            verifiedPaidInr = paid,
                            withdrawableInr = withdrawable,
                            pendingInr = pending,
                            expensesInr = totalApiCostInr + expenseLogSum
                        )
                        withContext(Dispatchers.Main) {
                            balanceBreakdown = breakdown
                            showBalanceCard = !showBalanceCard
                            onNotify(
                                "Verified Balance: ${formatInr(breakdown.totalVerifiedInr)} | Net Profit: ${formatInr(breakdown.netProfitInr)}"
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_check_balance")
            ) {
                Text("💰 Check Balance", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    swarmEngine.setSwarmRunning(true)
                    swarmEngine.triggerImmediateSwarmScan(notifyMissingTopAlert = true)
                    AIWorkerEngine.ensureAutonomousLoopRunning(context)
                    AIWorkerEngine.runImmediateBackgroundPass(context)
                    scope.launch {
                        networkEngine.runNetworkWatchdogAndAutoFix(forceAutoFix = true)
                    }
                    onStartAutopilotAndSwarm()
                    onNotify("⚡ All ${swarmState.agents.size.coerceAtLeast(20)} Swarm Agents + 20-Worker AI Network started!")
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.successGreen, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_start_ai_swarm")
            ) {
                Text("⚡ Start AI Swarm", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Row 2: Earnings Chart + Generate UPI QR
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onOpenControlCenterTab(5, null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_earnings_chart")
            ) {
                Text("📈 Earnings Chart", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = {
                    if (payoutAccount.upiOrBankTarget.contains("@")) {
                        showInlineQrCard = !showInlineQrCard
                        if (showInlineQrCard) {
                            scope.launch {
                                paymentEngine.createOfflineUpiReceiveLink(
                                    title = "SYNVORIX Direct Client Receive",
                                    platform = "Direct UPI",
                                    amountInr = null,
                                    note = "Direct Payment Receive"
                                )
                            }
                        }
                    } else {
                        onNotify("Pehle Payout & QR Tab me apna UPI ID save karein!")
                        onOpenControlCenterTab(6, null)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_generate_upi_qr")
            ) {
                Text("🔲 Generate UPI QR", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Row 3: Withdraw to Bank + Generate Invoice
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val res = paymentEngine.requestWithdrawToBank()
                        onNotify(res.message)
                        if (!res.ok && res.message.contains("Tab 2", ignoreCase = true)) {
                            onOpenControlCenterTab(1, "RAZORPAY_API")
                        } else if (!res.ok && res.message.contains("UPI ID", ignoreCase = true)) {
                            onOpenControlCenterTab(6, null)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_withdraw_to_bank")
            ) {
                Text("🏦 Withdraw to Bank", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val res = paymentEngine.generateClientInvoice(
                            clientName = "Client",
                            serviceTitle = "AI Production & Automation Service",
                            platform = "Direct",
                            amountInr = null
                        )
                        latestInvoice = res.invoice
                        onNotify(res.message)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_generate_invoice")
            ) {
                Text("📄 Generate Invoice", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Row 4: ALEX ALERT (pulsing when pending) + Approve Task
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val hasAlerts = unresolvedAlerts > 0
            Surface(
                onClick = { onOpenControlCenterTab(4, null) },
                shape = RoundedCornerShape(12.dp),
                color = if (hasAlerts) palette.dangerRed.copy(alpha = 0.22f * pulseAlpha) else palette.cardSurface,
                border = BorderStroke(
                    width = if (hasAlerts) 1.5.dp else 1.dp,
                    color = if (hasAlerts) palette.dangerRed.copy(alpha = pulseAlpha) else palette.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_alex_alert")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hasAlerts) "🔔 SYNVORIX ALERT ($unresolvedAlerts)" else "🔔 SYNVORIX ALERT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (hasAlerts) palette.dangerRed else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = {
                    val pendingWorker = workerTasks.firstOrNull {
                        it.status == TaskStatus.PENDING_OTP || it.status == TaskStatus.PENDING_LOGIN
                    }
                    val pendingSwarmApproval = swarmState.alerts.firstOrNull {
                        !it.isResolved && it.requirementType != TaskRequirementType.API_KEY_REQUIRED
                    }
                    val pendingSwarmKey = swarmState.alerts.firstOrNull {
                        !it.isResolved && it.requirementType == TaskRequirementType.API_KEY_REQUIRED
                    }
                    when {
                        pendingWorker != null -> {
                            scope.launch(Dispatchers.IO) {
                                workerRepo.updateStatus(
                                    pendingWorker.id,
                                    TaskStatus.ACTIVE,
                                    "Approved by user — resuming 24/7 execution."
                                )
                                AIWorkerEngine.runImmediateBackgroundPass(context)
                            }
                            onNotify("✅ Task approved: ${pendingWorker.taskName}")
                        }
                        pendingSwarmApproval != null -> {
                            swarmEngine.approveHumanTask(pendingSwarmApproval.taskId)
                            onNotify("✅ Swarm Task #${pendingSwarmApproval.taskId} approved & resumed!")
                        }
                        pendingSwarmKey != null -> {
                            onNotify("Key required: ${pendingSwarmKey.credentialLabel} — API Key Manager khul raha hai.")
                            onOpenControlCenterTab(1, pendingSwarmKey.credentialKey)
                        }
                        else -> {
                            onNotify("Abhi koi pending OTP/Approval task nahi hai. All clear!")
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.earningGold, contentColor = Color.Black),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_approve_task")
            ) {
                Text("✅ Approve Task", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Row 5: Content Creation Buttons (Open Camera + Auto Upload)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val photoUri = runCatching {
                        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
                        val file = File(dir, "alex_cam_${System.currentTimeMillis()}.jpg")
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    }.getOrNull()
                    if (photoUri != null) {
                        pendingCameraUri = photoUri
                        takePictureLauncher.launch(photoUri)
                    } else {
                        onNotify("Camera file URI create karne me issue aaya.")
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_open_camera")
            ) {
                Text("📷 Open Camera", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = {
                    val remixReady = musicTracks.firstOrNull {
                        it.remixVideoPath.isNotBlank() && File(it.remixVideoPath).exists()
                    }
                    val simpleReady = musicTracks.firstOrNull {
                        it.simpleVideoPath.isNotBlank() && File(it.simpleVideoPath).exists()
                    }
                    when {
                        remixReady != null -> onAutoUploadTrack(remixReady, MusicCreationMode.DJ_REMIX)
                        simpleReady != null -> onAutoUploadTrack(simpleReady, MusicCreationMode.SIMPLE)
                        else -> {
                            onNotify("Pehle Music ya Video Studio me ek MP4 render karein, phir 🎬 Auto Upload YouTube par push karega.")
                            onOpenMusicStudio()
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("btn_auto_upload")
            ) {
                Text("🎬 Auto Upload", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Connected 20-AI-Worker Mesh Live Strip + Central Dashboard Jump
        val workingWorkers = networkSnapshot.nodes.count { it.status == WorkerLiveStatus.WORKING }
        val onlineWorkers = networkSnapshot.nodes.count { it.status == WorkerLiveStatus.ONLINE }
        val alertingWorkers = networkSnapshot.nodes.count { it.status == WorkerLiveStatus.ALERTING }
        val offlineWorkers = networkSnapshot.nodes.count { it.status == WorkerLiveStatus.OFFLINE }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.bgBottom.copy(alpha = 0.65f),
            border = BorderStroke(
                1.dp,
                if (alertingWorkers > 0) palette.earningGold.copy(alpha = 0.6f) else palette.cardBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "🔗 ${networkSnapshot.nodes.size.coerceAtLeast(20)}-WORKER MESH & 5M AUTO-FIX",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.glowPrimary
                        )
                        Text(
                            text = "$workingWorkers Working • $onlineWorkers Online • $alertingWorkers Alert • $offlineWorkers Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onCardMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenControlCenterTab(2, null) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("btn_worker_network")
                    ) {
                        Text("🔗 Worker Network", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    networkSnapshot.nodes.forEach { node ->
                        val dotColor = when (node.status) {
                            WorkerLiveStatus.WORKING -> palette.successGreen
                            WorkerLiveStatus.ONLINE -> palette.glowPrimary
                            WorkerLiveStatus.ALERTING -> palette.earningGold
                            WorkerLiveStatus.OFFLINE -> palette.dangerRed
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
                Text(
                    text = networkSnapshot.lastSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Expandable Live Balance Breakdown
        AnimatedVisibility(visible = showBalanceCard) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.bgBottom.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, palette.earningGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "💰 VERIFIED BALANCE & NET PROFIT",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.earningGold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Verified Earnings", style = MaterialTheme.typography.bodySmall, color = palette.onCardMuted)
                        Text(formatInr(balanceBreakdown.totalVerifiedInr), fontWeight = FontWeight.Bold, color = palette.successGreen)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Withdrawable Now", style = MaterialTheme.typography.bodySmall, color = palette.onCardMuted)
                        Text(formatInr(balanceBreakdown.withdrawableInr), fontWeight = FontWeight.Bold, color = palette.glowPrimary)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pending Settlement", style = MaterialTheme.typography.bodySmall, color = palette.onCardMuted)
                        Text(formatInr(balanceBreakdown.pendingInr), color = palette.earningGold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("API / Tool Costs", style = MaterialTheme.typography.bodySmall, color = palette.onCardMuted)
                        Text(formatInr(balanceBreakdown.expensesInr), color = palette.dangerRed)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Profit", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            formatInr(balanceBreakdown.netProfitInr),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (balanceBreakdown.netProfitInr >= 0.0) palette.successGreen else palette.dangerRed
                        )
                    }
                }
            }
        }

        // Expandable Inline UPI QR Card
        AnimatedVisibility(visible = showInlineQrCard && inlineQrBitmap != null) {
            inlineQrBitmap?.let { bmp ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgBottom.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, palette.successGreen.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "🔲 RECEIVE PAYMENT VIA UPI QR (${payoutAccount.upiOrBankTarget})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.successGreen
                        )
                        Box(
                            modifier = Modifier
                                .size(170.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Instant UPI Receive QR",
                                modifier = Modifier.size(158.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(inlineUpiUri))
                                    onNotify("UPI Payment Link copied!")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Copy Link")
                            }
                            Button(
                                onClick = {
                                    val share = paymentEngine.buildShareQrIntent(context, bmp, inlineUpiUri, "SYNVORIX UPI Receive QR")
                                    if (share != null) context.startActivity(share)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Share QR")
                            }
                        }
                    }
                }
            }
        }

        // Expandable Inline Latest Invoice Preview
        AnimatedVisibility(visible = latestInvoice != null) {
            latestInvoice?.let { inv ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.bgBottom.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "📄 ${inv.invoiceId} GENERATED",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.glowPrimary
                        )
                        Text(
                            text = inv.formattedText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(inv.formattedText))
                                    onNotify("Invoice ${inv.invoiceId} copied!")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Copy")
                            }
                            Button(
                                onClick = {
                                    val share = paymentEngine.buildShareInvoiceIntent(context, inv)
                                    if (share != null) context.startActivity(share)
                                    else onNotify("Share intent open karne me error aaya.")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Share Invoice")
                            }
                        }
                    }
                }
            }
        }
    }
}
