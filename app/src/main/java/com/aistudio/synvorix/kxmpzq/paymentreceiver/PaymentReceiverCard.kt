package com.aistudio.synvorix.kxmpzq.paymentreceiver

import android.graphics.Bitmap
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.data.AiKeyStore
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PRCardBg = Color(0xFF171717)
private val PRBorder = Color(0xFF2B2B2B)
private val PRPrimary = Color(0xFFFF5722)
private val PRGreen = Color(0xFF22C55E)
private val PRGold = Color(0xFFF59E0B)
private val PRText = Color(0xFFF5F5F5)
private val PRMuted = Color(0xFF9E9E9E)

/**
 * Earning-Only Auto Payment Receiver & Live UPI/Razorpay QR Code Generator.
 * Never requests money from the app user — strictly routes incoming client/platform payouts to user's bank/UPI.
 */
@Composable
fun AutoPaymentReceiverPanel(
    modifier: Modifier = Modifier,
    onJumpToApiKeys: (() -> Unit)? = null,
    onNotifyBanner: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val aiKeyStore = remember(context) { AiKeyStore(context) }
    val engine = remember(context) { PaymentReceiverEngine.getInstance(context) }

    val payoutAccount by aiKeyStore.payoutAccountFlow.collectAsStateWithLifecycle(initialValue = PayoutAccountProfile())
    val extraKeys by aiKeyStore.controlCenterExtraKeysFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val links by engine.linksFlow.collectAsStateWithLifecycle()
    val invoices by engine.invoicesFlow.collectAsStateWithLifecycle()
    val autoWithdrawSettings by engine.autoWithdrawSettingsFlow.collectAsStateWithLifecycle()

    var upiInput by rememberSaveable(payoutAccount.upiOrBankTarget) {
        mutableStateOf(payoutAccount.upiOrBankTarget)
    }
    var holderInput by rememberSaveable(payoutAccount.accountHolder) {
        mutableStateOf(payoutAccount.accountHolder)
    }
    var invoiceTitle by rememberSaveable { mutableStateOf("AI Freelance / Digital Service") }
    var clientNameInput by rememberSaveable { mutableStateOf("Direct Client") }
    var platformInput by rememberSaveable { mutableStateOf("Direct Client") }
    var amountInput by rememberSaveable { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }

    val activeUpi = payoutAccount.upiOrBankTarget.trim()
    val hasValidUpi = activeUpi.contains("@") && activeUpi.length >= 5
    val parsedAmount = amountInput.toDoubleOrNull()?.takeIf { it > 0.0 }
    val liveUpiUri = remember(activeUpi, payoutAccount.accountHolder, parsedAmount, invoiceTitle) {
        if (hasValidUpi) {
            UpiQrGenerator.buildUpiPayUri(
                upiId = activeUpi,
                payeeName = payoutAccount.accountHolder,
                amountInr = parsedAmount,
                transactionNote = invoiceTitle
            )
        } else {
            ""
        }
    }

    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(liveUpiUri) {
        qrBitmap = if (liveUpiUri.isNotBlank()) {
            withContext(Dispatchers.Default) {
                UpiQrGenerator.generateQrBitmap(liveUpiUri, sizePx = 520)
            }
        } else {
            null
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = PRText,
        unfocusedTextColor = PRText,
        focusedBorderColor = PRPrimary,
        unfocusedBorderColor = PRBorder,
        focusedLabelColor = PRPrimary,
        unfocusedLabelColor = PRMuted,
        cursorColor = PRPrimary
    )

    val hasRazorpayKey = extraKeys.containsKey("RAZORPAY_API")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = PRCardBg, contentColor = PRText),
            border = BorderStroke(1.dp, PRPrimary.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.QrCode2, contentDescription = "Payment Receiver QR", tint = PRPrimary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "AUTO PAYMENT RECEIVER (EARNING ONLY)",
                                style = MaterialTheme.typography.labelMedium,
                                color = PRPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Direct Bank / UPI QR & Razorpay Payout Links",
                                style = MaterialTheme.typography.titleSmall,
                                color = PRText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = (if (hasValidUpi) PRGreen else PRGold).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, (if (hasValidUpi) PRGreen else PRGold).copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (hasValidUpi) "BANK LINKED" else "ADD UPI ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasValidUpi) PRGreen else PRGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = "Aapko kabhi koi payment nahi dena hai. Apna UPI ID save karein—client scan ya link pay karega to paisa seedha aapke bank khate me aayega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PRMuted
                )

                // Quick Bank / UPI setup fields
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = holderInput,
                        onValueChange = { holderInput = it.replace("\n", "") },
                        label = { Text("Account Holder Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it.replace("\n", "") },
                        label = { Text("UPI ID (name@upi)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pr_upi_id_input")
                    )
                }

                Button(
                    onClick = {
                        val cleanUpi = upiInput.trim()
                        if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
                            val msg = "Valid UPI ID daalein (jaise yourname@okicici ya yourname@ybl)."
                            statusText = msg
                            onNotifyBanner?.invoke(msg)
                        } else {
                            scope.launch {
                                aiKeyStore.savePayoutAccount(
                                    payoutAccount.copy(
                                        accountHolder = holderInput.trim().ifBlank { "ALEX Owner" },
                                        upiOrBankTarget = cleanUpi,
                                        preferredMethod = PayoutMethod.UPI
                                    )
                                )
                                val msg = "UPI Bank Route saved ($cleanUpi). Live QR generate ho gaya!"
                                statusText = msg
                                onNotifyBanner?.invoke(msg)
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PRPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("pr_save_upi_button")
                ) {
                    Text("Save Receive UPI / Bank Route", fontWeight = FontWeight.Bold)
                }

                // Live Scannable UPI QR Code Display
                qrBitmap?.let { bmp ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF101010),
                        border = BorderStroke(1.dp, PRGreen.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(196.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "UPI Payment Receive QR Code for $activeUpi",
                                    modifier = Modifier
                                        .size(180.dp)
                                        .testTag("pr_qr_image")
                                )
                            }
                            Text(
                                text = "Payee: ${payoutAccount.accountHolder.ifBlank { "ALEX Owner" }} ($activeUpi)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PRGreen
                            )
                            Text(
                                text = if (parsedAmount != null) {
                                    "Request Amount: ₹${"%,.2f".format(parsedAmount)}"
                                } else {
                                    "Open Amount QR (Client koi bhi amount pay kar sakta hai)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = PRMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(liveUpiUri))
                                        val msg = "UPI Payment Link clipboard par copy ho gaya!"
                                        statusText = msg
                                        onNotifyBanner?.invoke(msg)
                                    },
                                    border = BorderStroke(1.dp, PRPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI Link", tint = PRPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copy Link", color = PRText)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = engine.buildShareQrIntent(context, bmp, liveUpiUri, invoiceTitle)
                                        if (shareIntent != null) {
                                            context.startActivity(shareIntent)
                                        } else {
                                            onNotifyBanner?.invoke("QR share karne me error aaya.")
                                        }
                                    },
                                    border = BorderStroke(1.dp, PRGreen),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share QR", tint = PRGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share QR", color = PRText)
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = clientNameInput,
                        onValueChange = { clientNameInput = it },
                        label = { Text("Client Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("INR (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("pr_amount_input")
                    )
                }

                OutlinedTextField(
                    value = invoiceTitle,
                    onValueChange = { invoiceTitle = it },
                    label = { Text("Service / Invoice Title") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = engine.createOfflineUpiReceiveLink(
                                    title = invoiceTitle,
                                    platform = platformInput,
                                    amountInr = parsedAmount,
                                    note = invoiceTitle
                                )
                                statusText = res.message
                                onNotifyBanner?.invoke(res.message)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PRPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pr_generate_qr_record_button")
                    ) {
                        Text("🔲 Generate UPI QR", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = engine.createRazorpayReceiveLink(
                                    title = invoiceTitle,
                                    platform = platformInput,
                                    amountInr = parsedAmount ?: 0.0,
                                    description = invoiceTitle
                                )
                                statusText = res.message
                                onNotifyBanner?.invoke(res.message)
                            }
                        },
                        border = BorderStroke(1.dp, if (hasRazorpayKey) PRGreen else PRGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pr_razorpay_link_button")
                    ) {
                        Text(
                            text = if (hasRazorpayKey) "Razorpay Link" else "Razorpay (Key?)",
                            color = if (hasRazorpayKey) PRGreen else PRGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                val res = engine.requestWithdrawToBank()
                                statusText = res.message
                                onNotifyBanner?.invoke(res.message)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PRGreen, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pr_withdraw_to_bank_button")
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = "Withdraw to Bank", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("🏦 Withdraw to Bank", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = engine.generateClientInvoice(
                                    clientName = clientNameInput,
                                    serviceTitle = invoiceTitle,
                                    platform = platformInput,
                                    amountInr = parsedAmount
                                )
                                statusText = res.message
                                onNotifyBanner?.invoke(res.message)
                            }
                        },
                        border = BorderStroke(1.dp, PRPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pr_generate_invoice_button")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = "Generate Invoice", tint = PRPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("📄 Generate Invoice", color = PRText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Auto-Withdraw rule switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Withdraw Threshold (≥ ₹${autoWithdrawSettings.second.toInt()})",
                            style = MaterialTheme.typography.labelMedium,
                            color = PRText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Verified balance ≥ threshold hone par auto bank withdrawal check",
                            style = MaterialTheme.typography.labelSmall,
                            color = PRMuted
                        )
                    }
                    Switch(
                        checked = autoWithdrawSettings.first,
                        onCheckedChange = { enabled ->
                            engine.setAutoWithdrawSettings(enabled, autoWithdrawSettings.second)
                        },
                        modifier = Modifier.testTag("pr_auto_withdraw_switch")
                    )
                }

                if (!hasRazorpayKey && onJumpToApiKeys != null) {
                    OutlinedButton(
                        onClick = onJumpToApiKeys,
                        border = BorderStroke(1.dp, PRBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Connect Razorpay / PayPal API Key in Tab 2 →", color = PRGold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val synced = engine.syncPendingGatewayLinks()
                            val msg = if (synced > 0) {
                                "$synced Razorpay payout(s) verified aur bank ledger me credit ho gaye!"
                            } else {
                                "Gateway sync complete — koi naya settled Razorpay link abhi pending nahi mila."
                            }
                            statusText = msg
                            onNotifyBanner?.invoke(msg)
                        }
                    },
                    border = BorderStroke(1.dp, PRPrimary.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Verify Gateway Settlements", tint = PRPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sync & Verify Gateway Payouts", color = PRText)
                }

                statusText?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = PRGold
                    )
                }

                // Latest Client Invoice Card
                invoices.firstOrNull()?.let { latestInv ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF101010),
                        border = BorderStroke(1.dp, PRPrimary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "LATEST INVOICE: ${latestInv.invoiceId}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PRPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = latestInv.formattedText,
                                style = MaterialTheme.typography.bodySmall,
                                color = PRText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(latestInv.formattedText))
                                        onNotifyBanner?.invoke("Invoice ${latestInv.invoiceId} copied!")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Copy Invoice", color = PRText)
                                }
                                Button(
                                    onClick = {
                                        val share = engine.buildShareInvoiceIntent(context, latestInv)
                                        if (share != null) {
                                            context.startActivity(share)
                                        } else {
                                            onNotifyBanner?.invoke("Invoice share karne me error aaya.")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PRPrimary, contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("Share Invoice", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved / Generated Receive Links List
        if (links.isNotEmpty()) {
            Text(
                text = "ACTIVE PAYMENT RECEIVE LINKS (${links.size})",
                style = MaterialTheme.typography.labelMedium,
                color = PRPrimary,
                fontWeight = FontWeight.Bold
            )
            links.take(10).forEach { rec ->
                val isPaid = rec.status == PaymentReceiveLinkStatus.PAID
                Card(
                    colors = CardDefaults.cardColors(containerColor = PRCardBg, contentColor = PRText),
                    border = BorderStroke(1.dp, if (isPaid) PRGreen.copy(alpha = 0.6f) else PRBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.title, fontWeight = FontWeight.Bold, color = PRText)
                                Text(
                                    text = "${rec.provider.label} • ${rec.status.label}" +
                                        if (rec.amountInr > 0.0) " • ₹${"%,.2f".format(rec.amountInr)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPaid) PRGreen else PRGold
                                )
                            }
                            IconButton(onClick = { engine.deleteReceiveLink(rec.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete link", tint = PRMuted)
                            }
                        }
                        Text(
                            text = rec.payUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = PRMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(rec.payUrl))
                                    onNotifyBanner?.invoke("Link copied!")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("Copy", color = PRText)
                            }
                            if (!isPaid && rec.amountInr > 0.0) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val res = engine.confirmManualUpiReceipt(rec.id)
                                            statusText = res.message
                                            onNotifyBanner?.invoke(res.message)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PRGreen, contentColor = Color.Black),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark Paid", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
