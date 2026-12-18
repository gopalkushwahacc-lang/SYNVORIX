package com.aistudio.synvorix.kxmpzq.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.fiverr.FiverrAutoAgentEngine
import com.aistudio.synvorix.kxmpzq.fiverr.FiverrLeadStage
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import kotlinx.coroutines.launch

@Composable
fun FiverrAutoAgentPanel(
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember(context) { FiverrAutoAgentEngine.getInstance(context) }
    val state by engine.state.collectAsStateWithLifecycle()

    var nicheInput by rememberSaveable(state.nicheQuery) { mutableStateOf(state.nicheQuery) }
    var customBriefTitle by rememberSaveable { mutableStateOf("") }
    var customBriefDesc by rememberSaveable { mutableStateOf("") }
    var replyDraftByOpp by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var showWebSheet by remember { mutableStateOf(false) }
    var sheetUrl by remember { mutableStateOf(state.activeWebUrl) }
    var sheetPrefill by remember { mutableStateOf(state.pendingClipboardDraft) }

    GlassHudCard(
        borderColor = palette.glowPrimary.copy(alpha = 0.72f),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "💼 FIVERR AUTO-EARNING AGENT",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.glowPrimary
                )
                Text(
                    text = "Auto-Search • Gemini Analysis • Proposal & Reply Tracker • WebView",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
            }
            StatusPill(
                text = if (state.isBusy) "RUNNING" else "${state.opportunities.size} LEADS",
                color = if (state.isBusy) palette.earningGold else palette.successGreen
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = state.statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        state.interventionAlert?.let { alert ->
            Spacer(Modifier.height(6.dp))
            Surface(
                color = Color(0xFF3A1A0B),
                border = BorderStroke(1.dp, Color(0xFFFF9800)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = alert.messageHi,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFE0B2),
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = nicheInput,
            onValueChange = { nicheInput = it },
            label = { Text("हमारी सेवा / निच (e.g. Android AI, Video Editing)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fiverr_agent_niche_input")
        )

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        val res = engine.runFullAutoRunPipeline(nicheInput)
                        sheetUrl = res.activeWebUrl
                        sheetPrefill = res.pendingClipboardDraft
                        showWebSheet = true
                        onNotify("⚡ Fiverr Auto Run शुरू! प्रस्ताव तैयार है और WebView खुल रहा है।")
                    }
                },
                enabled = !state.isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = palette.earningGold, contentColor = Color.Black),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("fiverr_auto_run_button")
            ) {
                if (state.isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.Black
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Running...", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                } else {
                    Icon(Icons.Filled.Bolt, contentDescription = "Fiverr Auto Run", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Auto Run", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        val found = engine.searchMatchingProjects(nicheInput)
                        onNotify("🔍 ${found.size} मैचिंग क्लाइंट/प्रोजेक्ट मिले।")
                    }
                },
                enabled = !state.isBusy,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fiverr_search_projects_button")
            ) {
                Icon(Icons.Filled.Search, contentDescription = "Search Fiverr", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Search", fontSize = 12.sp)
            }

            OutlinedButton(
                onClick = {
                    sheetUrl = state.activeWebUrl
                    sheetPrefill = state.pendingClipboardDraft
                    showWebSheet = true
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("fiverr_open_webview_button")
            ) {
                Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open Fiverr WebView", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Web", fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = customBriefTitle,
                onValueChange = { customBriefTitle = it },
                label = { Text("क्लाइंट प्रोजेक्ट शीर्षक") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = customBriefDesc,
                onValueChange = { customBriefDesc = it },
                label = { Text("क्लाइंट की ज़रूरत (पेस्ट करें)") },
                singleLine = true,
                modifier = Modifier.weight(1.3f)
            )
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = {
                val opp = engine.addCustomFiverrClientBrief(customBriefTitle, "Fiverr Client", customBriefDesc)
                customBriefTitle = ""
                customBriefDesc = ""
                scope.launch {
                    engine.analyzeAndDraftProposal(opp.id)
                    onNotify("🧠 Gemini विश्लेषण और प्रस्ताव तैयार हो गया!")
                }
            },
            enabled = customBriefTitle.isNotBlank() || customBriefDesc.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("fiverr_add_analyze_brief_btn")
        ) {
            Text("+ क्लाइंट डिमांड जोड़ें व Gemini से प्रस्ताव बनाएं", fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        if (state.opportunities.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.opportunities.take(4).forEach { opp ->
                    val stageColor = when (opp.stage) {
                        FiverrLeadStage.PROPOSAL_SENT, FiverrLeadStage.REPLY_TRACKED -> palette.successGreen
                        FiverrLeadStage.MANUAL_INTERVENTION -> Color(0xFFFF9800)
                        else -> palette.glowSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, stageColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = opp.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                StatusPill(
                                    text = if (opp.matchScore > 0) "${opp.stage.label} • ${opp.matchScore}%" else opp.stage.label,
                                    color = stageColor
                                )
                            }
                            Text(
                                text = "${opp.clientName} • ${opp.budgetHint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.earningGold
                            )
                            if (opp.aiAnalysisSummary.isNotBlank()) {
                                Text(
                                    text = "Gemini: ${opp.aiAnalysisSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onCardMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (opp.generatedProposal.isNotBlank()) {
                                Text(
                                    text = "Proposal: ${opp.generatedProposal}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.successGreen,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (opp.clientReplyNote.isNotBlank()) {
                                Text(
                                    text = "Reply Tracked: ${opp.clientReplyNote}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF00E5FF)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val updated = engine.analyzeAndDraftProposal(opp.id)
                                            if (updated != null) {
                                                sheetUrl = updated.searchOrGigUrl
                                                sheetPrefill = updated.generatedProposal
                                                showWebSheet = true
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Analyze & Fill", fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            engine.markProposalSentManually(opp.id)
                                            onNotify("📤 '${opp.title}' को Sent मार्क किया गया।")
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text("Mark Sent", fontSize = 11.sp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val rVal = replyDraftByOpp[opp.id].orEmpty()
                                OutlinedTextField(
                                    value = rVal,
                                    onValueChange = { replyDraftByOpp = replyDraftByOpp + (opp.id to it) },
                                    label = { Text("Client Reply नोट करें") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            engine.recordClientReplyAndDraftFollowup(opp.id, rVal)
                                            replyDraftByOpp = replyDraftByOpp - opp.id
                                            onNotify("💬 रिप्लाई ट्रैक हुआ व फॉलो-अप कॉपी हो गया!")
                                        }
                                    },
                                    enabled = rVal.isNotBlank(),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Track", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWebSheet) {
        FiverrAutoRunSheet(
            initialUrl = sheetUrl,
            prefillText = sheetPrefill,
            onDismiss = { showWebSheet = false },
            onNotify = onNotify
        )
    }
}
