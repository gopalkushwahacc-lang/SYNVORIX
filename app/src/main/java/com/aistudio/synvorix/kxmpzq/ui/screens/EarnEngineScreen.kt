package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.aistudio.synvorix.kxmpzq.hunter.DigitalProductType
import com.aistudio.synvorix.kxmpzq.hunter.HunterFixAction
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuiteTab
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuitesState
import com.aistudio.synvorix.kxmpzq.hunter.MoneyHunterState
import com.aistudio.synvorix.kxmpzq.hunter.MoneyPlatform
import com.aistudio.synvorix.kxmpzq.hunter.PodProductType
import com.aistudio.synvorix.kxmpzq.hunter.StockAudioKind
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CyberWorkflowPackage
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.ResearchOpportunity
import com.aistudio.synvorix.kxmpzq.model.SeedCatalog
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerScreen
import com.aistudio.synvorix.kxmpzq.protocol500.Protocol500ModuleSection
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@Composable
fun EarnEngineScreen(
    language: AppLanguage,
    streams: List<EarnStream>,
    researchState: AiTaskState<List<ResearchOpportunity>>,
    payoutAccount: PayoutAccountProfile,
    cyberWorkflowState: AiTaskState<CyberWorkflowPackage>,
    moneyHunterState: MoneyHunterState,
    incomeSuitesState: IncomeSuitesState,
    onToggleStream: (EarnStream, Boolean) -> Unit,
    onRunResearch: (String) -> Unit,
    onAddOpportunity: (ResearchOpportunity) -> Unit,
    onRunCyberField: (SeedCatalog.CyberFieldSpec, String) -> Unit,
    onRunCyberPowerCombo: (String) -> Unit,
    onOpenPayoutAccountSetup: () -> Unit,
    onToggleHunter24x7: (Boolean) -> Unit,
    onRunHunterCycleNow: () -> Unit,
    onResearchHunterPlatform: (MoneyPlatform) -> Unit,
    onCreateHoneySinghRap: () -> Unit,
    onAddClientOrder: (MoneyPlatform, String, String, Double) -> Unit,
    onMarkClientOrderDelivered: (String) -> Unit,
    onMarkClientOrderPaid: (String) -> Unit,
    onDeleteClientOrder: (String) -> Unit,
    onRunHunterAutoFix: (HunterFixAction) -> Unit,
    onNotifyHunterBanner: (String) -> Unit = {},
    onSelectIncomeSuiteTab: (IncomeSuiteTab) -> Unit,
    onScanMarketAdvisor: (String) -> Unit,
    onCreateDigitalProduct: (DigitalProductType, String) -> Unit,
    onCreateAffiliateCampaign: (String, String, String, String) -> Unit,
    onCreatePodDesign: (PodProductType, String) -> Unit,
    onScanFreelanceBids: (String) -> Unit,
    onCreateStockAudio: (StockAudioKind, String) -> Unit,
    onTogglePlayStockAudio: (String) -> Unit,
    onCreateFlippaKit: (String) -> Unit,
    onRunSocialMediaPublisher: () -> Unit = {},
    onOpenPaymentReceiverQr: () -> Unit = {}
) {
    val palette = LocalSynvorixPalette.current
    var selectedEarnSection by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var researchFocus by remember { mutableStateOf("India & Global AI micro-SaaS, Etsy, Whop & RapidAPI") }

    val triggerResearch = {
        if (researchState !is AiTaskState.Loading) {
            onRunResearch(researchFocus)
        }
    }

    val categories = remember(streams) {
        listOf("ALL") + streams.map { it.category }.distinct()
    }

    val filteredStreams = remember(streams, searchQuery, selectedCategory) {
        streams.filter { stream ->
            val matchesCat = selectedCategory == "ALL" || stream.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                stream.title.contains(searchQuery, ignoreCase = true) ||
                stream.platform.contains(searchQuery, ignoreCase = true) ||
                stream.assignedAgent.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AUTO-EARN ENGINE ∞",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${streams.size} Unlimited Methods (${streams.count { it.enabled }} active)",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.earningGold
                    )
                }
                StatusPill(
                    text = "NO 50 LIMIT",
                    color = palette.successGreen
                )
            }
        }

        item {
            GlassHudCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Science,
                                contentDescription = null,
                                tint = palette.earningGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "🚀 YouTube, IG & FB Auto-Publisher Hub",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        StatusPill(text = "24/7 AUTO", color = palette.successGreen)
                    }
                    Text(
                        text = "AI researches viral YouTube trends, creates 4K video scripts & music beats, and auto-publishes across YouTube Shorts, Instagram Reels & Facebook Video with affiliate monetization links.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted
                    )
                    Button(
                        onClick = onRunSocialMediaPublisher,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = palette.earningGold,
                            contentColor = Color(0xFF0F0800)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "⚡ Run Social Media Auto-Publish & Content Pipeline",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            val earnContext = androidx.compose.ui.platform.LocalContext.current
            val earnScope = androidx.compose.runtime.rememberCoroutineScope()
            var isMeshAutoRunning by remember { mutableStateOf(false) }

            GlassHudCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = palette.earningGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "🛡️ SYNVORIX 20-Worker Autonomous Swarm",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill(text = "24/7 AUTO-HEAL", color = palette.successGreen)
                    }
                    Text(
                        text = "20 background Swarm workers prepare Fiverr/Upwork pitches, YouTube/IG scripts, affiliate campaigns & digital products 24/7. Before external logins, OTP, or publishing, SYNVORIX sends an alert with 1-tap Approve.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Verified Ledger: Real Payouts & APIs Only",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.earningGold
                        )
                        StatusPill(text = "EARNING ONLY", color = palette.glowPrimary)
                    }
                    Button(
                        onClick = {
                            if (!isMeshAutoRunning) {
                                isMeshAutoRunning = true
                                earnScope.launch {
                                    val snap = com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
                                        .getInstance(earnContext)
                                        .triggerAutoRunAll(earnContext)
                                    isMeshAutoRunning = false
                                    onNotifyHunterBanner("⚡ Auto Run 20-Worker Swarm: ${snap.lastSummary}")
                                }
                            }
                        },
                        enabled = !isMeshAutoRunning,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = palette.glowPrimary,
                            contentColor = Color(0xFF061018)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("earn_autorun_mesh_btn")
                    ) {
                        Text(
                            text = if (isMeshAutoRunning) "⚡ Running 20-Worker Mesh..." else "⚡ Auto Run All 20 Earning Workers",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = onOpenPaymentReceiverQr,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("earn_open_qr_receiver_btn")
                    ) {
                        Text("💳 Open Auto Payment Receiver (UPI QR & Razorpay)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "🎯 Auto-Money Hunter",
                    1 to "🛡️ Cyber & 56+ Streams",
                    2 to "🌐 500-Swarm",
                    3 to "🤖 AI Worker"
                ).forEach { (idx, title) ->
                    val selected = selectedEarnSection == idx
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) palette.glowPrimary else palette.cardBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { selectedEarnSection = idx }
                            .testTag("earn_section_tab_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) palette.glowPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (selectedEarnSection == 0) {
            item {
                MoneyHunterSection(
                    state = moneyHunterState,
                    onToggle24x7 = onToggleHunter24x7,
                    onRunCycleNow = onRunHunterCycleNow,
                    onResearchPlatform = onResearchHunterPlatform,
                    onCreateHoneySinghRap = onCreateHoneySinghRap,
                    onAddClientOrder = onAddClientOrder,
                    onMarkOrderDelivered = onMarkClientOrderDelivered,
                    onMarkOrderPaid = onMarkClientOrderPaid,
                    onDeleteOrder = onDeleteClientOrder,
                    onRunAutoFix = onRunHunterAutoFix,
                    onNotify = onNotifyHunterBanner
                )
            }
            item {
                IncomeSuitesSection(
                    state = incomeSuitesState,
                    onSelectTab = onSelectIncomeSuiteTab,
                    onScanMarket = onScanMarketAdvisor,
                    onCreateDigitalProduct = onCreateDigitalProduct,
                    onCreateAffiliate = onCreateAffiliateCampaign,
                    onCreatePodDesign = onCreatePodDesign,
                    onScanFreelanceBids = onScanFreelanceBids,
                    onCreateStockAudio = onCreateStockAudio,
                    onTogglePlayStockAudio = onTogglePlayStockAudio,
                    onCreateFlippaKit = onCreateFlippaKit,
                    onNotify = onNotifyHunterBanner
                )
            }
        } else if (selectedEarnSection == 2) {
            item {
                Protocol500ModuleSection()
            }
        } else if (selectedEarnSection == 3) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillParentMaxHeight(0.88f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    AIWorkerScreen()
                }
            }
        } else {
        // Ranked Top 6 Cybersecurity & Authorized Bug Bounty Empire Card
        item {
            CyberSecurityEarnSection(
                language = language,
                payoutAccount = payoutAccount,
                cyberWorkflowState = cyberWorkflowState,
                onRunCyberField = onRunCyberField,
                onRunCyberPowerCombo = onRunCyberPowerCombo,
                onOpenPayoutAccountSetup = onOpenPayoutAccountSetup
            )
        }

        // ResearchAI Auto-Discovery Card
        item {
            GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Science,
                        contentDescription = "ResearchAI",
                        tint = palette.glowPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ResearchAI Auto-Discovery",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Scores new methods on 4 Metrics: 💰 Profit | ⏱️ Time | 🔧 Automation | 📈 Scope",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = researchFocus,
                    onValueChange = { researchFocus = it.replace("\n", "") },
                    label = { Text("Focus niche or platform") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerResearch() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                                triggerResearch()
                                true
                            } else false
                        }
                        .testTag("research_focus_input")
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = triggerResearch,
                    enabled = researchState !is AiTaskState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_research_ai_button")
                ) {
                    if (researchState is AiTaskState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Researching New Methods...")
                    } else {
                        Text("Discover New Earning Methods")
                    }
                }

                when (researchState) {
                    is AiTaskState.Success -> {
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            researchState.data.forEach { opp ->
                                GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.6f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = opp.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.earningGold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(
                                            text = "~${formatInr(opp.estimatedMonthlyInr.toDouble())}/mo",
                                            color = palette.successGreen
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${opp.platform} • Agent: ${opp.assignedAgent}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.glowPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = opp.rationale,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "💰 ${opp.profitScore}/10  ⏱️ ${opp.timeScore}/10  🔧 ${opp.automationScore}/10  📈 ${opp.scopeScore}/10",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onCardMuted
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = { onAddOpportunity(opp) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Add Stream")
                                        Spacer(Modifier.width(6.dp))
                                        Text("Auto-Add to Unlimited Engine")
                                    }
                                }
                            }
                        }
                    }
                    is AiTaskState.Error -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = researchState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerRed
                        )
                    }
                    else -> Unit
                }
            }
        }

        // Search & Category Filters
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                placeholder = { Text("Search 56+ streams, cyber tracks, platforms...") },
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
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Stream Cards
        items(filteredStreams, key = { it.id }) { stream ->
            GlassHudCard(
                borderColor = if (stream.discoveredByAi) palette.glowPrimary.copy(alpha = 0.65f) else palette.cardBorder
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "#${stream.streamNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.earningGold,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stream.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${stream.platform} • ${stream.assignedAgent} • ${stream.category}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onCardMuted
                        )
                    }
                    Switch(
                        checked = stream.enabled,
                        onCheckedChange = { onToggleStream(stream, it) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💰${stream.profitScore}  ⏱️${stream.timeScore}  🔧${stream.automationScore}  📈${stream.scopeScore} (${stream.totalScore}/40)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                    if (stream.discoveredByAi) {
                        StatusPill(text = "AI DISCOVERED", color = palette.glowPrimary)
                    }
                }
            }
        }
        }
    }
}
