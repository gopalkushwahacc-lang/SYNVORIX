package com.aistudio.synvorix.kxmpzq.aiworker

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.synvorix.kxmpzq.fiverr.FiverrAutoAgentEngine
import com.aistudio.synvorix.kxmpzq.ui.components.FiverrAutoRunSheet
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

private val WorkerBgDark = Color(0xFF0D0D0D)
private val WorkerCardDark = Color(0xFF171717)
private val WorkerBorderDark = Color(0xFF2B2B2B)
private val WorkerPrimaryOrange = Color(0xFFFF5722)
private val WorkerGreen = Color(0xFF00E676)
private val WorkerAmber = Color(0xFFFFC107)
private val WorkerRed = Color(0xFFFF5252)
private val WorkerCyan = Color(0xFF29B6F6)

/**
 * Dark-themed Jetpack Compose Dashboard for the standalone AI Worker System.
 * Background: #0D0D0D | Primary Accent: #FF5722
 * Strictly displays real verified earnings (₹0.00 until settled via API/platform).
 */
@Composable
fun AIWorkerScreen(
    modifier: Modifier = Modifier,
    workerViewModel: AIWorkerViewModel = viewModel()
) {
    val tasks by workerViewModel.activeTasks.collectAsStateWithLifecycle()
    val notifications by workerViewModel.notifications.collectAsStateWithLifecycle()
    val verifiedEarnings by workerViewModel.verifiedEarnings.collectAsStateWithLifecycle()
    val isWorking by workerViewModel.isWorking.collectAsStateWithLifecycle()
    val keysStatus by workerViewModel.platformKeysStatus.collectAsStateWithLifecycle()
    val recentMessages by workerViewModel.recentMessages.collectAsStateWithLifecycle()
    val launchKit by workerViewModel.launchKit.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val fiverrEngine = remember(context) { FiverrAutoAgentEngine.getInstance(context) }
    val fiverrState by fiverrEngine.state.collectAsStateWithLifecycle()

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showApiKeysDialog by remember { mutableStateOf(false) }
    var showFiverrAutoRunWeb by remember { mutableStateOf(false) }
    var otpTargetTask by remember { mutableStateOf<AITask?>(null) }
    var chatTargetTask by remember { mutableStateOf<AITask?>(null) }
    var payoutTargetTask by remember { mutableStateOf<AITask?>(null) }
    var kitPlatform by remember { mutableStateOf("Fiverr") }
    var kitNiche by remember { mutableStateOf("YouTube Video Editing, Shorts Scripts & AI Thumbnails") }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(WorkerBgDark),
        containerColor = WorkerBgDark,
        bottomBar = {
            Surface(
                color = WorkerCardDark,
                border = BorderStroke(1.dp, WorkerPrimaryOrange.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total Verified Earnings: ₹${"%,.2f".format(verifiedEarnings)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WorkerPrimaryOrange,
                            modifier = Modifier.testTag("ai_worker_verified_earnings")
                        )
                        Text(
                            text = "Honest ledger: stays ₹0.00 until real payout settles",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9E9E9E)
                        )
                    }
                    if (isWorking) {
                        CircularProgressIndicator(
                            color = WorkerPrimaryOrange,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { workerViewModel.startAllTasks() },
                containerColor = WorkerPrimaryOrange,
                contentColor = Color.White,
                modifier = Modifier.testTag("ai_worker_start_all_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Start All Tasks")
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Start All Tasks",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = WorkerCardDark),
                    border = BorderStroke(1.dp, WorkerPrimaryOrange.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🤖 AI Worker Dashboard",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = WorkerPrimaryOrange.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, WorkerPrimaryOrange)
                            ) {
                                Text(
                                    text = "24/7 WORKER",
                                    color = WorkerPrimaryOrange,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Gemini AI handles drafts, scripts & thumbnails. External delivery & payouts use AiKeyStore APIs with instant OTP alerts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFBDBDBD)
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { showAddTaskDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WorkerPrimaryOrange,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_worker_add_task_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Task", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = { showApiKeysDialog = true },
                                border = BorderStroke(1.dp, WorkerPrimaryOrange.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_worker_keys_btn")
                            ) {
                                Icon(
                                    Icons.Filled.Key,
                                    contentDescription = "API Keys",
                                    tint = WorkerPrimaryOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("AiKeyStore", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Recent live engine notifications banner
            if (notifications.isNotEmpty()) {
                item {
                    Surface(
                        color = Color(0xFF1F1410),
                        border = BorderStroke(1.dp, WorkerPrimaryOrange.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Alert: ${notifications.first()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WorkerAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // AI First-Order Launch Kit + Auto-QA Gate Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = WorkerCardDark),
                    border = BorderStroke(1.dp, WorkerCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "🚀 AI First-Order Pitch & Auto-QA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = WorkerCyan
                        )
                        Text(
                            text = "AI delivers only after Auto-QA checks quality. Generate your Fiverr/Upwork Bio, Gig & Cold Pitch below (Account Signup ke waqt sirf apna OTP/KYC khud complete karein).",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFBDBDBD)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Fiverr", "Upwork").forEach { plat ->
                                val selected = kitPlatform == plat
                                OutlinedButton(
                                    onClick = { kitPlatform = plat },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) WorkerPrimaryOrange else WorkerBorderDark
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = plat,
                                        color = if (selected) WorkerPrimaryOrange else Color.White,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = kitNiche,
                            onValueChange = { kitNiche = it },
                            label = { Text("Your Service Niche") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { workerViewModel.generateLaunchKit(kitPlatform, kitNiche) },
                                enabled = !isWorking,
                                colors = ButtonDefaults.buttonColors(containerColor = WorkerPrimaryOrange),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_worker_generate_kit_btn")
                            ) {
                                Text("✨ Generate Gig & Pitch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val url = if (kitPlatform == "Upwork") {
                                        "https://www.upwork.com/nx/signup/"
                                    } else {
                                        "https://www.fiverr.com/join"
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("ai_worker_open_signup_btn")
                            ) {
                                Text("🌐 $kitPlatform", fontSize = 11.sp, color = Color.White)
                            }
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    fiverrEngine.runFullAutoRunPipeline(kitNiche)
                                    showFiverrAutoRunWeb = true
                                }
                            },
                            enabled = !fiverrState.isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ai_worker_fiverr_auto_run_btn")
                        ) {
                            Text("⚡ Auto Run Fiverr Agent (Search + AI Proposal + WebView)", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        launchKit?.let { kit ->
                            Surface(
                                color = Color(0xFF101010),
                                border = BorderStroke(1.dp, WorkerBorderDark),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${kit.platform} Title: ${kit.gigTitle}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = WorkerAmber
                                    )
                                    Text(
                                        text = "Bio: ${kit.profileBio}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE0E0E0)
                                    )
                                    Text(
                                        text = kit.packagesAndPricing,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFBDBDBD)
                                    )
                                    Text(
                                        text = "Pitch: ${kit.firstOrderPitch}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WorkerGreen
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val allText = "${kit.gigTitle}\n\n${kit.profileBio}\n\n${kit.packagesAndPricing}\n\nPitch:\n${kit.firstOrderPitch}"
                                                clipboard.setText(AnnotatedString(allText))
                                            },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("Copy All", fontSize = 11.sp, color = Color.White)
                                        }
                                        Button(
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, kit.firstOrderPitch)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(sendIntent, "Send First-Order Pitch"))
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = WorkerCyan, contentColor = Color.Black),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("Share Pitch", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = WorkerCardDark),
                        border = BorderStroke(1.dp, WorkerBorderDark),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No Active Client Orders Yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Koi fake client data nahi dikhaya ja raha. Tap '+ New Task' to add a real client project (Fiverr, Upwork, or WhatsApp) so AI Worker can generate scripts, thumbnails, and client replies.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB0B0B0)
                            )
                        }
                    }
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    AIWorkerTaskCard(
                        task = task,
                        onApproveOtp = { otpTargetTask = task },
                        onRunAi = { workerViewModel.executeSingleTask(task) },
                        onAutoQa = { workerViewModel.runAutoQaCheck(task) },
                        onChat = { chatTargetTask = task },
                        onDeliver = { workerViewModel.deliverSingleTask(task) },
                        onCheckPayment = { payoutTargetTask = task },
                        onTriggerOtp = { workerViewModel.triggerOtpPauseAlert(task) },
                        onDelete = { workerViewModel.deleteTask(task.id) }
                    )
                }
            }

            // Recent Client Chat Messages Log
            if (recentMessages.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Client & AI Chat Log",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(recentMessages.take(8), key = { it.id }) { msg ->
                    Surface(
                        color = if (msg.isFromAi) Color(0xFF1A1210) else WorkerCardDark,
                        border = BorderStroke(1.dp, WorkerBorderDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "${msg.sender} • Task ${msg.taskId}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (msg.isFromAi) WorkerPrimaryOrange else WorkerCyan
                            )
                            Text(
                                text = msg.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(72.dp))
            }
        }
    }

    if (showFiverrAutoRunWeb) {
        FiverrAutoRunSheet(
            initialUrl = fiverrState.activeWebUrl,
            prefillText = launchKit?.firstOrderPitch ?: fiverrState.pendingClipboardDraft,
            onDismiss = { showFiverrAutoRunWeb = false }
        )
    }

    if (showAddTaskDialog) {
        AddWorkerTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onAdd = { name, client, message, platform, type, amount ->
                workerViewModel.addClientTask(name, client, message, platform, type, amount)
                showAddTaskDialog = false
            }
        )
    }

    otpTargetTask?.let { task ->
        ApproveOtpDialog(
            task = task,
            onDismiss = { otpTargetTask = null },
            onSubmitOtp = { otp ->
                workerViewModel.approveOTP(task.id, otp)
                otpTargetTask = null
            }
        )
    }

    chatTargetTask?.let { task ->
        ClientChatDialog(
            task = task,
            onDismiss = { chatTargetTask = null },
            onSendClientMsg = { msg ->
                workerViewModel.sendClientChat(task.id, msg)
                chatTargetTask = null
            }
        )
    }

    payoutTargetTask?.let { task ->
        VerifiedPayoutDialog(
            task = task,
            onDismiss = { payoutTargetTask = null },
            onCheckApi = {
                workerViewModel.checkOrRecordPayment(task, null)
                payoutTargetTask = null
            },
            onConfirmManualPayout = { amount ->
                workerViewModel.checkOrRecordPayment(task, amount)
                payoutTargetTask = null
            }
        )
    }

    if (showApiKeysDialog) {
        WorkerApiKeysDialog(
            status = keysStatus,
            onDismiss = { showApiKeysDialog = false },
            onSave = { platform, key ->
                workerViewModel.savePlatformApiKey(platform, key)
            }
        )
    }
}

@Composable
private fun AIWorkerTaskCard(
    task: AITask,
    onApproveOtp: () -> Unit,
    onRunAi: () -> Unit,
    onAutoQa: () -> Unit,
    onChat: () -> Unit,
    onDeliver: () -> Unit,
    onCheckPayment: () -> Unit,
    onTriggerOtp: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = when (task.status) {
        TaskStatus.ACTIVE -> WorkerCyan
        TaskStatus.PENDING_OTP, TaskStatus.PENDING_LOGIN -> WorkerAmber
        TaskStatus.DELIVERED -> WorkerPrimaryOrange
        TaskStatus.PAID -> WorkerGreen
        TaskStatus.FAILED -> WorkerRed
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = WorkerCardDark),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_worker_task_${task.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.taskName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Client: ${task.clientName} • ${task.platform} • Agreed: ₹${"%,.0f".format(task.paymentAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFBDBDBD)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        text = task.status.displayLabel,
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete Task",
                        tint = Color(0xFF757575),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Client: \"${task.clientMessage}\"",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE0E0E0)
            )

            if (task.lastStatusNote.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = task.lastStatusNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor
                )
            }

            if (task.thumbnailPath.isNotBlank()) {
                var thumbBitmap by remember(task.thumbnailPath) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(task.thumbnailPath) {
                    thumbBitmap = withContext(Dispatchers.IO) {
                        val file = File(task.thumbnailPath)
                        if (file.exists()) {
                            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                        } else {
                            null
                        }
                    }
                }
                thumbBitmap?.let { bmp ->
                    Spacer(Modifier.height(6.dp))
                    Image(
                        bitmap = bmp,
                        contentDescription = "Generated AI Thumbnail for ${task.taskName}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }

            if (task.generatedOutput.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = Color(0xFF101010),
                    border = BorderStroke(1.dp, WorkerBorderDark),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = task.generatedOutput,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFC8E6C9),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Approve OTP button strictly shown when status is PENDING_OTP
            if (task.status == TaskStatus.PENDING_OTP) {
                Button(
                    onClick = onApproveOtp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorkerAmber,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ai_worker_approve_otp_${task.id}")
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Approve OTP", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Approve OTP", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onRunAi,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = WorkerPrimaryOrange, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Run AI", color = Color.White, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onAutoQa,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = WorkerGreen, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Auto-QA", color = WorkerGreen, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onChat,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, tint = WorkerCyan, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Chat AI", color = Color.White, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onDeliver,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, tint = WorkerPrimaryOrange, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Deliver", color = Color.White, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onCheckPayment,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Payment", color = WorkerGreen, fontSize = 11.sp)
                }
                if (task.status != TaskStatus.PENDING_OTP) {
                    OutlinedButton(
                        onClick = onTriggerOtp,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Need OTP", color = WorkerAmber, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddWorkerTaskDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, WorkerTaskType, Double) -> Unit
) {
    var taskName by remember { mutableStateOf("") }
    var clientName by remember { mutableStateOf("") }
    var clientMessage by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("Fiverr") }
    var taskType by remember { mutableStateOf(WorkerTaskType.CONTENT) }
    var amountStr by remember { mutableStateOf("1500") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkerCardDark,
        title = { Text("Add Real Client Task", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = taskName,
                    onValueChange = { taskName = it },
                    label = { Text("Task Name (e.g. YouTube Script)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Client Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientMessage,
                    onValueChange = { clientMessage = it },
                    label = { Text("Client Requirement / Message") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Agreed Price (₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Fiverr", "Upwork", "WhatsApp").forEach { plat ->
                        val sel = platform == plat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) WorkerPrimaryOrange.copy(alpha = 0.25f) else WorkerBgDark,
                            border = BorderStroke(1.dp, if (sel) WorkerPrimaryOrange else WorkerBorderDark),
                            modifier = Modifier.clickable { platform = plat }
                        ) {
                            Text(plat, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WorkerTaskType.entries.forEach { t ->
                        val sel = taskType == t
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) WorkerPrimaryOrange.copy(alpha = 0.25f) else WorkerBgDark,
                            border = BorderStroke(1.dp, if (sel) WorkerPrimaryOrange else WorkerBorderDark),
                            modifier = Modifier.clickable { taskType = t }
                        ) {
                            Text(t.label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(
                        taskName,
                        clientName,
                        clientMessage,
                        platform,
                        taskType,
                        amountStr.toDoubleOrNull() ?: 0.0
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = WorkerPrimaryOrange)
            ) {
                Text("Save Task", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBDBDBD)) }
        }
    )
}

@Composable
private fun ApproveOtpDialog(
    task: AITask,
    onDismiss: () -> Unit,
    onSubmitOtp: (String) -> Unit
) {
    var otpInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkerCardDark,
        title = { Text("Approve OTP / Login", color = WorkerAmber, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Task '${task.taskName}' paused waiting for OTP or platform verification.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = otpInput,
                    onValueChange = { otpInput = it },
                    label = { Text("Enter OTP Code (or leave blank if approved on site)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitOtp(otpInput) },
                colors = ButtonDefaults.buttonColors(containerColor = WorkerPrimaryOrange)
            ) {
                Text("Approve & Resume", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBDBDBD)) }
        }
    )
}

@Composable
private fun ClientChatDialog(
    task: AITask,
    onDismiss: () -> Unit,
    onSendClientMsg: (String) -> Unit
) {
    var incomingMsg by remember { mutableStateOf(task.clientMessage) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkerCardDark,
        title = { Text("Client Chat (${task.clientName})", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste client's message below. Gemini AI will draft a professional reply and dispatch via ${task.platform} API if configured.",
                    color = Color(0xFFBDBDBD),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = incomingMsg,
                    onValueChange = { incomingMsg = it },
                    label = { Text("Client Message") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSendClientMsg(incomingMsg) },
                colors = ButtonDefaults.buttonColors(containerColor = WorkerPrimaryOrange)
            ) {
                Text("Generate & Send Reply", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFBDBDBD)) }
        }
    )
}

@Composable
private fun VerifiedPayoutDialog(
    task: AITask,
    onDismiss: () -> Unit,
    onCheckApi: () -> Unit,
    onConfirmManualPayout: (Double) -> Unit
) {
    var amountInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkerCardDark,
        title = { Text("Payment Verification", color = WorkerGreen, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Check ${task.platform} API or log real verified payout ONLY after money settles.",
                    color = Color(0xFFBDBDBD),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Verified Paid Amount (₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onCheckApi) {
                    Text("Check API", color = Color.White)
                }
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) onConfirmManualPayout(amt)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WorkerPrimaryOrange)
                ) {
                    Text("Log Verified ₹", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color(0xFFBDBDBD)) }
        }
    )
}

@Composable
private fun WorkerApiKeysDialog(
    status: com.aistudio.synvorix.kxmpzq.data.WorkerPlatformKeysStatus,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var selectedPlatform by remember { mutableStateOf("FIVERR") }
    var keyDraft by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WorkerCardDark,
        title = { Text("AiKeyStore • Platform APIs", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "All keys are encrypted locally inside AiKeyStore.kt. Optional—tasks run locally without keys.",
                    color = Color(0xFFBDBDBD),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Fiverr: ${if (status.hasFiverrKey) status.maskedFiverrKey else "Not set"}\n" +
                        "Upwork: ${if (status.hasUpworkKey) status.maskedUpworkKey else "Not set"}\n" +
                        "WhatsApp: ${if (status.hasWhatsAppKey) status.maskedWhatsAppKey else "Not set"}\n" +
                        "Video API: ${if (status.hasVideoEditorKey) status.maskedVideoEditorKey else "Not set"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = WorkerGreen
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("FIVERR", "UPWORK", "WHATSAPP", "VIDEO_EDITOR").forEach { plat ->
                        val sel = selectedPlatform == plat
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) WorkerPrimaryOrange.copy(alpha = 0.25f) else WorkerBgDark,
                            border = BorderStroke(1.dp, if (sel) WorkerPrimaryOrange else WorkerBorderDark),
                            modifier = Modifier.clickable { selectedPlatform = plat }
                        ) {
                            Text(plat, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        }
                    }
                }
                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text("Enter $selectedPlatform API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (keyDraft.isNotBlank()) {
                        onSave(selectedPlatform, keyDraft)
                        keyDraft = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WorkerPrimaryOrange)
            ) {
                Text("Encrypt & Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color(0xFFBDBDBD)) }
        }
    )
}
