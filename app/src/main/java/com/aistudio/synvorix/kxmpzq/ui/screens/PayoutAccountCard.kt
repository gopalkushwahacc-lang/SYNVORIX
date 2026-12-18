package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette

@Composable
fun PayoutAccountSetupCard(
    payoutAccount: PayoutAccountProfile,
    onSavePayoutAccount: (String, String, PayoutMethod, String, Boolean) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var holder by remember(payoutAccount.accountHolder) { mutableStateOf(payoutAccount.accountHolder) }
    var destination by remember(payoutAccount.upiOrBankTarget) { mutableStateOf(payoutAccount.upiOrBankTarget) }
    var method by remember(payoutAccount.preferredMethod) { mutableStateOf(payoutAccount.preferredMethod) }
    var bountyHandle by remember(payoutAccount.bountyPlatformHandle) { mutableStateOf(payoutAccount.bountyPlatformHandle) }
    var autoQueue by remember(payoutAccount.autoQueuePendingPayout) { mutableStateOf(payoutAccount.autoQueuePendingPayout) }

    LaunchedEffect(payoutAccount) {
        if (holder.isBlank() && payoutAccount.accountHolder.isNotBlank()) holder = payoutAccount.accountHolder
        if (destination.isBlank() && payoutAccount.upiOrBankTarget.isNotBlank()) destination = payoutAccount.upiOrBankTarget
    }

    val isConfigured = payoutAccount.upiOrBankTarget.isNotBlank()

    GlassHudCard(
        borderColor = if (isConfigured) palette.successGreen.copy(alpha = 0.6f) else palette.earningGold.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isConfigured) Icons.Filled.CheckCircle else Icons.Filled.AccountBalance,
                    contentDescription = "Payout Account",
                    tint = if (isConfigured) palette.successGreen else palette.earningGold
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "My Payout Account (AI Earnings Route)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isConfigured) {
                            "Active: ${payoutAccount.preferredMethod.label} → ${payoutAccount.upiOrBankTarget}"
                        } else {
                            "Apna UPI ID, Bank / Razorpay ya HackerOne handle save karein"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isConfigured) palette.successGreen else palette.onCardMuted
                    )
                }
            }
            StatusPill(
                text = if (isConfigured) "LINKED" else "SETUP",
                color = if (isConfigured) palette.successGreen else palette.earningGold
            )
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = holder,
            onValueChange = { holder = it.replace("\n", "") },
            label = { Text("Account Holder Name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = destination,
            onValueChange = { destination = it.replace("\n", "") },
            label = { Text("UPI ID / Bank Alias / PayPal / Razorpay Email") },
            placeholder = { Text("e.g. name@okaxis or Razorpay link") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payout_destination_input")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = bountyHandle,
            onValueChange = { bountyHandle = it.replace("\n", "") },
            label = { Text("HackerOne / Bugcrowd / Upwork Handle (Optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PayoutMethod.entries) { m ->
                val sel = m == method
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (sel) palette.glowPrimary else palette.cardSurface,
                    border = BorderStroke(1.dp, if (sel) palette.glowPrimary else palette.cardBorder),
                    modifier = Modifier.clickable { method = m }
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto-Queue AI Deliverables to Payments",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Logs pending invoice until client/bounty settles funds",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
            }
            Switch(
                checked = autoQueue,
                onCheckedChange = { autoQueue = it }
            )
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSavePayoutAccount(holder, destination, method, bountyHandle, autoQueue) },
            enabled = destination.trim().length >= 3,
            colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_payout_account_button")
        ) {
            Text("Save Payout Account")
        }
    }
}
