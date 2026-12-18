package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CyberWorkflowPackage
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.SeedCatalog
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@Composable
fun CyberSecurityEarnSection(
    language: AppLanguage,
    payoutAccount: PayoutAccountProfile,
    cyberWorkflowState: AiTaskState<CyberWorkflowPackage>,
    onRunCyberField: (SeedCatalog.CyberFieldSpec, String) -> Unit,
    onRunCyberPowerCombo: (String) -> Unit,
    onOpenPayoutAccountSetup: () -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var scopeInput by rememberSaveable { mutableStateOf("") }
    val isLoading = cyberWorkflowState is AiTaskState.Loading

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.65f)) {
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
                        imageVector = Icons.Filled.Security,
                        contentDescription = "CyberGuardAI Security Empire",
                        tint = palette.glowPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (language == AppLanguage.HI) {
                                "🛡️ टॉप 6 कमाई वाले साइबर सिक्योरिटी फील्ड"
                            } else {
                                "🛡️ Top 6 High-Earning Cyber Fields"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Authorized Bug Bounty • AI/LLM Red-Team • Cloud Audits",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.glowPrimary
                        )
                    }
                }
                StatusPill(text = "6 TRACKS", color = palette.earningGold)
            }

            Spacer(Modifier.height(8.dp))

            // Payout Account Link Status Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (payoutAccount.upiOrBankTarget.isNotBlank()) {
                    palette.successGreen.copy(alpha = 0.12f)
                } else {
                    palette.earningGold.copy(alpha = 0.12f)
                },
                border = BorderStroke(
                    1.dp,
                    if (payoutAccount.upiOrBankTarget.isNotBlank()) {
                        palette.successGreen.copy(alpha = 0.45f)
                    } else {
                        palette.earningGold.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = "Payout Account",
                            tint = if (payoutAccount.upiOrBankTarget.isNotBlank()) palette.successGreen else palette.earningGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (payoutAccount.upiOrBankTarget.isNotBlank()) {
                                "Payout Route: ${payoutAccount.preferredMethod.label} → ${payoutAccount.upiOrBankTarget}"
                            } else {
                                "Account Link बाकी है (UPI / Bank / HackerOne सेट करें)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenPayoutAccountSetup,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("link_payout_account_button")
                    ) {
                        Text(if (payoutAccount.upiOrBankTarget.isNotBlank()) "Edit" else "Link A/C")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Recommended Power Combo Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.earningGold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, palette.earningGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "💡 मेरी सलाह (High-Income Power Combo)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.earningGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "अगर आपका लक्ष्य ज्यादा कमाई है तो AI सिक्योरिटी (#1) + क्लाउड सिक्योरिटी (#2) + बग बाउंटी (#3) का संयोजन सबसे मजबूत है।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = scopeInput,
                        onValueChange = { scopeInput = it.replace("\n", " ") },
                        label = { Text("Authorized Scope / Program / Client App (Optional)") },
                        placeholder = { Text("e.g. HackerOne AI Scope, AWS IAM, Client Website") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                keyboardController?.hide()
                                if (!isLoading) onRunCyberPowerCombo(scopeInput)
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cyber_scope_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            onRunCyberPowerCombo(scopeInput)
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.earningGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("launch_cyber_power_combo_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("CyberGuardAI Building Package...")
                        } else {
                            Icon(Icons.Filled.Bolt, contentDescription = "Launch Power Combo")
                            Spacer(Modifier.width(6.dp))
                            Text("⚡ Auto-Execute Power Combo (1 + 2 + 3)")
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Ranked 6 Fields Table / Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SeedCatalog.topCyberEarningFields.forEach { field ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.bgBottom.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (field.isPowerComboCore) palette.glowPrimary.copy(alpha = 0.45f) else palette.cardBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = "#${field.rank}",
                                        color = if (field.isPowerComboCore) palette.earningGold else palette.glowPrimary
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (language == AppLanguage.EN) field.titleEn else "${field.titleHi} • ${field.titleEn}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${field.indicativeRangeHi}  |  ${field.platforms}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.successGreen
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = {
                                    keyboardController?.hide()
                                    onRunCyberField(field, scopeInput)
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("run_cyber_field_${field.rank}")
                            ) {
                                Text("Run AI")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "नोट: ये अनुभवी विशेषज्ञों के लिए संकेतात्मक आंकड़े हैं, गारंटीड कमाई नहीं। AI केवल अधिकृत (Authorized) audits, bug bounty reports व client invoices तैयार करता है।",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onCardMuted
            )

            if (cyberWorkflowState is AiTaskState.Error) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = cyberWorkflowState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dangerRed
                )
            }
        }

        // Live Generated Deliverable Output Card
        if (cyberWorkflowState is AiTaskState.Success) {
            val pkg = cyberWorkflowState.data
            GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✅ ${pkg.fieldTitle}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.successGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        text = "Est. ${formatInr(pkg.estimatedDeliverableInr)}",
                        color = palette.earningGold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Platforms: ${pkg.recommendedPlatforms.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.glowPrimary
                )

                if (pkg.scopeChecklist.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "AUTHORIZED SECURITY CHECKLIST",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                    pkg.scopeChecklist.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Checklist item",
                                tint = palette.successGreen,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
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
                    Text(
                        text = "AUDIT / BUG BOUNTY REPORT & INVOICE",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.earningGold
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(
                                AnnotatedString("${pkg.auditOrBountyDraft}\n\n---\n\n${pkg.clientPitchAndInvoice}")
                            )
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Full Cyber Package")
                    }
                }
                Text(
                    text = pkg.auditOrBountyDraft,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = pkg.clientPitchAndInvoice,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.glowPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pkg.disclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
            }
        }
    }
}
