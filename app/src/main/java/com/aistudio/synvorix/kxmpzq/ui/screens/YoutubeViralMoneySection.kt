package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.ViralResearchTopicItem
import com.aistudio.synvorix.kxmpzq.model.YouTubeViralMoneyResearchReport
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatInr
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

/**
 * YouTube Viral Money & High-AdSense Research Studio:
 * Redesigned in ultra-luxury Dark Obsidian + 24K Metallic Gold + High-Yield Emerald Green theme.
 * Simulates high-stakes AdSense telemetry, viral topic prediction, and 1-tap auto creation.
 */
@Composable
fun YoutubeViralMoneySection(
    language: AppLanguage,
    viralMoneyState: AiTaskState<YouTubeViralMoneyResearchReport>,
    onRunResearch: (String) -> Unit,
    onProduceTopic: (ViralResearchTopicItem) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var nicheInput by rememberSaveable { mutableStateOf("AI Tools & High CPM Passive Income 2026") }
    var selectedFormatFilter by rememberSaveable { mutableStateOf("ALL") }

    val triggerResearch = {
        keyboardController?.hide()
        onRunResearch(nicheInput)
    }

    val goldColor = palette.earningGold
    val amberGold = Color(0xFFFFB300)
    val emeraldCash = palette.successGreen
    val darkCardBg = palette.cardSurface
    val goldBorderBrush = Brush.horizontalGradient(
        listOf(palette.glowPrimary, emeraldCash, goldColor)
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // High-Yield AdSense Revenue Telemetry Dashboard
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = darkCardBg,
            border = BorderStroke(1.5.dp, goldBorderBrush),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(goldColor.copy(alpha = 0.20f))
                                .border(1.dp, goldColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "YouTube Money",
                                tint = goldColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (language == AppLanguage.HI) "लाखों कमाने वाला YouTube वायरल सिस्टम" else "YouTube Viral Money & AdSense Vault",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "High CPM Shorts (30–60s) • Long Videos (3–10m) • 24K Gold Engine",
                                style = MaterialTheme.typography.labelSmall,
                                color = emeraldCash
                            )
                        }
                    }

                    StatusPill(text = "HIGH ADSENSE ₹", color = emeraldCash)
                }

                // 3-Metric AdSense Scorecards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdSenseMetricPill(
                        label = "अनुमानित कमाई",
                        value = "₹1.5L - ₹6.5L/महीना",
                        tintColor = goldColor,
                        icon = Icons.Filled.CurrencyRupee,
                        modifier = Modifier.weight(1f)
                    )
                    AdSenseMetricPill(
                        label = "टारगेट CPM",
                        value = "₹240 - ₹580",
                        tintColor = emeraldCash,
                        icon = Icons.Filled.LocalAtm,
                        modifier = Modifier.weight(1f)
                    )
                    AdSenseMetricPill(
                        label = "वायरल इंडेक्स",
                        value = "98.4% VIRAL",
                        tintColor = Color(0xFF00E5FF),
                        icon = Icons.Filled.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Query input field with gold/emerald accents
                OutlinedTextField(
                    value = nicheInput,
                    onValueChange = { nicheInput = it.replace("\n", " ") },
                    label = { Text("Topic या Niche दर्ज करें (AdSense Deep Research)") },
                    placeholder = { Text("जैसे: Make Money with AI, Stock Market, Tech Hacks") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerResearch() }),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = goldColor,
                        unfocusedBorderColor = emeraldCash.copy(alpha = 0.5f),
                        focusedLabelColor = goldColor,
                        cursorColor = goldColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Niche Selectors
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "🤖 AI Tools 2026",
                        "💰 Passive Income",
                        "📈 Stock Trading",
                        "⚡ YouTube Automation",
                        "📱 Gadgets Review"
                    ).forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x33000000),
                            border = BorderStroke(1.dp, emeraldCash.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable {
                                nicheInput = chip.replace(Regex("[^a-zA-Z0-9 ]"), "").trim()
                            }
                        ) {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Deep Research Trigger Button
                Button(
                    onClick = triggerResearch,
                    enabled = viralMoneyState !is AiTaskState.Loading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = goldColor,
                        contentColor = Color(0xFF0A0F0D)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_viral_research_button")
                ) {
                    if (viralMoneyState is AiTaskState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = Color(0xFF0A0F0D)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "AI Deep AdSense रिसर्च चल रही है...",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = "Run Research")
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (language == AppLanguage.HI) "🚀 सबसे ज्यादा कमाई वाले टॉपिक्स ढूंढें" else "🚀 Find Highest-Earning Viral Topics",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (viralMoneyState is AiTaskState.Error) {
                    Text(
                        text = viralMoneyState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.dangerRed
                    )
                }
            }
        }

        // Step 2: Research Report & Best Topics Selection
        if (viralMoneyState is AiTaskState.Success) {
            val report = viralMoneyState.data
            val filteredTopics = report.researchedTopics.filter { topic ->
                selectedFormatFilter == "ALL" || topic.formatType.equals(selectedFormatFilter, ignoreCase = true)
            }

            // High-Yield Analysis Summary
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xE608140E),
                border = BorderStroke(1.dp, emeraldCash.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.BarChart, contentDescription = null, tint = emeraldCash, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "📊 AI AdSense & Watch Time इनसाइट्स",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = emeraldCash
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = report.summaryAdSenseAnalysis,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            // Format Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "सभी टॉपिक्स (${report.researchedTopics.size})",
                    "SHORTS_30_60S" to "⚡ Shorts (30–60s)",
                    "LONG_3_10MIN" to "🎬 Long Videos (3–10m)"
                ).forEach { (key, label) ->
                    val sel = selectedFormatFilter == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) goldColor else Color(0x33000000),
                        border = BorderStroke(1.dp, if (sel) goldColor else emeraldCash.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clickable { selectedFormatFilter = key }
                    ) {
                        Box(
                            modifier = Modifier.padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) Color(0xFF0A0F0D) else Color.White
                            )
                        }
                    }
                }
            }

            // Researched High-Earning Topics Cards
            filteredTopics.forEach { topic ->
                val isShort = topic.formatType.contains("SHORT")
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = darkCardBg,
                    border = BorderStroke(
                        1.2.dp,
                        if (isShort) Brush.horizontalGradient(listOf(Color(0xFF00E5FF), emeraldCash))
                        else Brush.horizontalGradient(listOf(goldColor, emeraldCash))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Badges
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (isShort) "⚡ SHORTS (30–60s)" else "🎬 LONG VIDEO (3–10m)",
                                color = if (isShort) Color(0xFF00E5FF) else goldColor
                            )
                            StatusPill(
                                text = "CPM ~${formatInr(topic.estimatedCpmInr)} / 1K",
                                color = emeraldCash
                            )
                        }

                        // Title
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        // Metrics
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = goldColor, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "अनुमानित व्यूज: ${topic.projectedMonthlyViews}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = goldColor
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Whatshot, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "वायरल स्कोर: ${topic.viralScore}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFF8A80)
                                )
                            }
                        }

                        // High Retention Hook & Script Box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x33000000),
                            border = BorderStroke(1.dp, goldColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "वायरल हुक और स्क्रिप्ट:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = goldColor
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = topic.recommendedScript,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }

                        // SEO Title & Tags
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x22FFFFFF),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "SEO Title: ${topic.seoTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = emeraldCash,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Tags: ${topic.seoTags}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.70f)
                                )
                            }
                        }

                        // Action Buttons: Auto-Create + Copy SEO Pack
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onProduceTopic(topic) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = emeraldCash,
                                    contentColor = Color(0xFF04170B)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto-Create")
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Auto-Create Video & SEO",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = {
                                    val pack = "Title:\n${topic.seoTitle}\n\nDescription:\n${topic.seoDescription}\n\nTags:\n${topic.seoTags}\n\nScript:\n${topic.recommendedScript}"
                                    clipboard.setText(AnnotatedString(pack))
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x33000000))
                                    .border(1.dp, goldColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy SEO Pack",
                                    tint = goldColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdSenseMetricPill(
    label: String,
    value: String,
    tintColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x33000000),
        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tintColor, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 10.sp
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tintColor,
                fontSize = 11.sp
            )
        }
    }
}
