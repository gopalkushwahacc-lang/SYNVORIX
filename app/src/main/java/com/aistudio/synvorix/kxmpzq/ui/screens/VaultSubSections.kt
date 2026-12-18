package com.aistudio.synvorix.kxmpzq.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.health.DiagnosticLogStore
import com.aistudio.synvorix.kxmpzq.health.DiagnosticSeverity
import com.aistudio.synvorix.kxmpzq.model.ActivityLog
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.model.LogCategory
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.ThemeSelectorStrip
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils

@Composable
fun LogsAndComplianceSection(logs: List<ActivityLog>) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        DiagnosticLogStore.ensureLoaded(context)
    }
    val diagnosticEvents by DiagnosticLogStore.events.collectAsStateWithLifecycle()
    val palette = LocalSynvorixPalette.current
    var complianceInput by remember { mutableStateOf("") }
    var complianceResult by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

    val categories = remember { listOf("ALL") + LogCategory.entries.map { it.name } }

    val filteredLogs = remember(logs, searchQuery, selectedCategory) {
        logs.filter { log ->
            val catOk = selectedCategory == "ALL" || log.category == selectedCategory
            val qOk = searchQuery.isBlank() ||
                log.actionTitle.contains(searchQuery, ignoreCase = true) ||
                log.detail.contains(searchQuery, ignoreCase = true) ||
                log.agentName.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Compliance", tint = palette.glowPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Compliance & Copyright Checker", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = complianceInput,
                    onValueChange = { complianceInput = it },
                    label = { Text("Paste campaign, script, or scraping workflow to audit") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val lower = complianceInput.lowercase()
                        val issues = mutableListOf<String>()
                        if ("scrape" in lower || "bypass" in lower) issues.add("Verify target platform robots.txt & ToS rate limits.")
                        if ("copyright" in lower || "reupload" in lower) issues.add("Ensure original transformative edits or commercial license.")
                        if ("spam" in lower || "mass dm" in lower) issues.add("Avoid unsolicited bulk messaging; use opt-in funnels.")
                        complianceResult = if (issues.isEmpty()) {
                            "PASS: No ToS, Copyright, or Anti-Spam flags detected."
                        } else {
                            "REVIEW REQUIRED: ${issues.joinToString(" ")}"
                        }
                    },
                    enabled = complianceInput.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Run ToS & Copyright Check")
                }
                if (!complianceResult.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = complianceResult!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (complianceResult!!.startsWith("PASS")) palette.successGreen else palette.earningGold
                    )
                }
            }
        }

        if (diagnosticEvents.isNotEmpty()) {
            item {
                GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("API Errors & Self-Heal Log (${diagnosticEvents.size})", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { DiagnosticLogStore.clear(context) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Clear")
                        }
                    }
                    diagnosticEvents.take(5).forEach { ev ->
                        Spacer(Modifier.height(6.dp))
                        val sevColor = when (ev.severity) {
                            DiagnosticSeverity.RECOVERED -> palette.successGreen
                            DiagnosticSeverity.WARN -> palette.earningGold
                            DiagnosticSeverity.ERROR -> palette.dangerRed
                            DiagnosticSeverity.INFO -> palette.glowPrimary
                        }
                        Text(
                            text = "[${ev.severity.badge}] ${ev.module}: ${ev.titleHi}",
                            style = MaterialTheme.typography.labelMedium,
                            color = sevColor
                        )
                        Text(
                            text = ev.detailHi,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onCardMuted
                        )
                    }
                }
            }
        }

        item {
            Text("Complete Audit Trail (${filteredLogs.size})", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Logs") },
                placeholder = { Text("Search logs by agent, action, or detail...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val selected = cat == selectedCategory
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.glowPrimary else palette.cardSurface,
                        border = BorderStroke(1.dp, if (selected) palette.glowPrimary else palette.cardBorder),
                        modifier = Modifier.clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        items(filteredLogs, key = { it.id }) { log ->
            GlassHudCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(log.actionTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    StatusPill(text = log.category, color = palette.glowPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Text(log.detail, style = MaterialTheme.typography.bodyMedium, color = palette.onCardMuted)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Agent: ${log.agentName} • Theme: ${log.activeTheme} • API Cost: ${formatInr(log.apiCostInr)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.glowSecondary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = ApexDateTimeUtils.formatDateTime12Hour(log.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.glowPrimary.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
fun SettingsAndBackupSection(
    profile: EmpireProfile?,
    backupPreview: String?,
    onSelectTheme: (SynvorixThemeId) -> Unit,
    onToggleHourlyAutoTheme: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val activeTheme = SynvorixThemeId.fromRaw(profile?.activeTheme ?: SynvorixThemeId.JARVIS.name)
    var restoreInput by remember { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassHudCard {
                Text("Theme Studio & Hourly Auto-Refresh", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                ThemeSelectorStrip(activeTheme = activeTheme, onSelectTheme = onSelectTheme)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Rotate Theme Every 60 Min", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = profile?.autoHourlyTheme ?: true,
                        onCheckedChange = onToggleHourlyAutoTheme
                    )
                }
            }
        }

        item {
            GlassHudCard {
                Text("JSON Backup & Restore", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Export your Empire state (Agents, 50+ Streams, Payouts, Profile) as JSON or paste a saved snapshot to restore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        copiedBanner = false
                        onExportBackup()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_backup_button")
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = "Export Backup")
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Backup Snapshot")
                }

                if (!backupPreview.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(backupPreview))
                            copiedBanner = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy JSON")
                        Spacer(Modifier.width(8.dp))
                        Text(if (copiedBanner) "Copied Snapshot to Clipboard!" else "Copy Backup JSON")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = backupPreview,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.successGreen,
                        maxLines = 12
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = restoreInput,
                    onValueChange = { restoreInput = it },
                    label = { Text("Paste Backup JSON to Restore") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onRestoreBackup(restoreInput)
                        restoreInput = ""
                    },
                    enabled = restoreInput.trim().startsWith("{"),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("restore_backup_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = "Restore Backup")
                    Spacer(Modifier.width(8.dp))
                    Text("Restore Empire from JSON")
                }

                Spacer(Modifier.height(12.dp))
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Battery Optimization Settings (24/7 Sync)")
                }
            }
        }
    }
}
