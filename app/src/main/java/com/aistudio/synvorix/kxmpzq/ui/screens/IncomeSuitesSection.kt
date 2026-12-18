package com.aistudio.synvorix.kxmpzq.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.aistudio.synvorix.kxmpzq.hunter.DigitalProductType
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuiteTab
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuitesState
import com.aistudio.synvorix.kxmpzq.hunter.MarketSignalType
import com.aistudio.synvorix.kxmpzq.hunter.PodProductType
import com.aistudio.synvorix.kxmpzq.hunter.StockAudioKind
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import java.io.File

@Composable
fun IncomeSuitesSection(
    state: IncomeSuitesState,
    onSelectTab: (IncomeSuiteTab) -> Unit,
    onScanMarket: (String) -> Unit,
    onCreateDigitalProduct: (DigitalProductType, String) -> Unit,
    onCreateAffiliate: (String, String, String, String) -> Unit,
    onCreatePodDesign: (PodProductType, String) -> Unit,
    onScanFreelanceBids: (String) -> Unit,
    onCreateStockAudio: (StockAudioKind, String) -> Unit,
    onTogglePlayStockAudio: (String) -> Unit,
    onCreateFlippaKit: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current

    GlassHudCard(borderColor = palette.glowSecondary.copy(alpha = 0.65f)) {
        Text(
            text = "⚡ 7 PRO AI कमाई टूल्स (एसेट जनरेटर + लाइव मार्केट)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.glowSecondary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "हर टूल असली फाइल/डेटा बनाता है — फिर 1-टैप से अपने असली Binance, Gumroad, Amazon, Printify, Fiverr, AudioJungle या Flippa खाते में उपयोग करें।",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onCardMuted
        )
        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(IncomeSuiteTab.entries, key = { it.name }) { tab ->
                val isSel = state.activeTab == tab
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSel) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
                    border = BorderStroke(
                        width = if (isSel) 1.5.dp else 1.dp,
                        color = if (isSel) palette.glowPrimary else palette.cardBorder
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onSelectTab(tab) }
                        .testTag("income_suite_tab_${tab.name}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${tab.emoji} ${tab.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSel) palette.glowPrimary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (state.isBusy) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.busyMessage.ifBlank { "प्रोसेस चल रहा है..." },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.glowPrimary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        when (state.activeTab) {
            IncomeSuiteTab.MARKET_ADVISOR -> MarketAdvisorPanel(
                state = state,
                onScanMarket = onScanMarket,
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
            IncomeSuiteTab.DIGITAL_PRODUCTS -> DigitalProductsPanel(
                state = state,
                onCreateDigitalProduct = onCreateDigitalProduct,
                onShareFile = { path, mime -> shareLocalAssetFile(context, path, mime, onNotify) },
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
            IncomeSuiteTab.AFFILIATE_PILOT -> AffiliatePilotPanel(
                state = state,
                onCreateAffiliate = onCreateAffiliate,
                onNotify = onNotify,
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
            IncomeSuiteTab.POD_STUDIO -> PodStudioPanel(
                state = state,
                onCreatePodDesign = onCreatePodDesign,
                onShareFile = { path, mime -> shareLocalAssetFile(context, path, mime, onNotify) },
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
            IncomeSuiteTab.FREELANCE_BIDDER -> FreelanceBidderPanel(
                state = state,
                onScanBids = onScanFreelanceBids,
                onNotify = onNotify,
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
            IncomeSuiteTab.STOCK_AUDIO -> StockAudioPanel(
                state = state,
                onCreateStockAudio = onCreateStockAudio,
                onTogglePlay = onTogglePlayStockAudio,
                onShareFile = { path, mime -> shareLocalAssetFile(context, path, mime, onNotify) },
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
            IncomeSuiteTab.APP_FLIPPER -> AppFlipperPanel(
                state = state,
                onCreateFlippaKit = onCreateFlippaKit,
                onShareFile = { path, mime -> shareLocalAssetFile(context, path, mime, onNotify) },
                onNotify = onNotify,
                onOpenUrl = { url -> openExternalUrl(context, url, onNotify) }
            )
        }
    }
}

@Composable
private fun MarketAdvisorPanel(
    state: IncomeSuitesState,
    onScanMarket: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var extraTickers by remember { mutableStateOf("TATAMOTORS.NS, INFY.NS") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "📈 Crypto & Stock AI Advisor (सिर्फ सलाह • खुद ट्रेड नहीं करता)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        OutlinedTextField(
            value = extraTickers,
            onValueChange = { extraTickers = it },
            label = { Text("अतिरिक्त स्टॉक्स (NSE के लिए .NS लगाएँ)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("market_extra_tickers_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onScanMarket(extraTickers) },
                enabled = !state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("scan_live_market_button")
            ) {
                Text("लाइव मार्केट स्कैन करें", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://www.binance.com") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Open Binance", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Binance", maxLines = 1)
            }
        }
        Text(
            text = state.marketHeadlineAdvice,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        state.marketQuotes.forEach { q ->
            val sigColor = when (q.signal) {
                MarketSignalType.ACCUMULATE_ZONE -> palette.successGreen
                MarketSignalType.PROFIT_BOOK_ZONE -> palette.earningGold
                MarketSignalType.HOLD_WATCH -> palette.glowPrimary
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, sigColor.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${q.name} • ${q.priceDisplay}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = "${if (q.change24hPct >= 0) "+" else ""}${q.change24hPct}%",
                            color = if (q.change24hPct >= 0) palette.successGreen else palette.dangerRed
                        )
                    }
                    Text(
                        text = "${q.signal.labelHi} • ${q.sourceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = sigColor
                    )
                    Text(
                        text = q.aiAdvice,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitalProductsPanel(
    state: IncomeSuitesState,
    onCreateDigitalProduct: (DigitalProductType, String) -> Unit,
    onShareFile: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var selectedType by remember { mutableStateOf(DigitalProductType.NOTION_TEMPLATE) }
    var topic by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "📚 Digital Products Auto-Creator (Gumroad / Etsy)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DigitalProductType.entries.forEach { t ->
                val isSel = selectedType == t
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSel) palette.glowPrimary else palette.cardSurface,
                    border = BorderStroke(1.dp, if (isSel) palette.glowPrimary else palette.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { selectedType = t }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = t.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = topic,
            onValueChange = { topic = it },
            label = { Text("प्रोडक्ट का विषय (उदा: Freelancer Expense Tracker)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("digital_product_topic_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onCreateDigitalProduct(selectedType, topic)
                    topic = ""
                },
                enabled = !state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("create_digital_product_button")
            ) {
                Text("प्रोडक्ट तैयार करें", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://app.gumroad.com/products/new") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Open Gumroad", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Gumroad", maxLines = 1)
            }
        }
        state.digitalProducts.forEach { item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "${item.type.label}: ${item.title} (${item.priceHint})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { onShareFile(item.filePath, "text/markdown") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Export File", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("फाइल Export / Share करें (.md)", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AffiliatePilotPanel(
    state: IncomeSuitesState,
    onCreateAffiliate: (String, String, String, String) -> Unit,
    onNotify: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val clipboard = LocalClipboardManager.current
    var amazonTag by remember(state.amazonTag) { mutableStateOf(state.amazonTag) }
    var flipkartId by remember(state.flipkartId) { mutableStateOf(state.flipkartId) }
    var network by remember { mutableStateOf("Amazon") }
    var productName by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "🔗 Affiliate Auto-Pilot (Amazon / Flipkart)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = amazonTag,
                onValueChange = { amazonTag = it },
                label = { Text("Amazon Tag (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = flipkartId,
                onValueChange = { flipkartId = it },
                label = { Text("Flipkart ID (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Amazon", "Flipkart").forEach { net ->
                val isSel = network == net
                OutlinedButton(
                    onClick = { network = net },
                    border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) palette.glowPrimary else palette.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(net, color = if (isSel) palette.glowPrimary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        OutlinedTextField(
            value = productName,
            onValueChange = { productName = it },
            label = { Text("प्रोडक्ट का नाम (उदा: Wireless Mic / Laptop Stand)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("affiliate_product_input")
        )
        Button(
            onClick = {
                onCreateAffiliate(amazonTag, flipkartId, network, productName)
                productName = ""
            },
            enabled = !state.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("create_affiliate_campaign_button")
        ) {
            Text("रिव्यू व Affiliate लिंक बनाएं")
        }
        state.affiliateCampaigns.forEach { camp ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "${camp.network}: ${camp.productName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = camp.trackingUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = camp.promoCopy,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(camp.promoCopy))
                                onNotify("✓ Affiliate रिव्यू व लिंक कॉपी हो गया!")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Copy", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenUrl(camp.trackingUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Open Product", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("खोलें", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

internal fun shareLocalAssetFile(context: Context, path: String, mimeType: String, onNotify: (String) -> Unit) {
    val file = File(path)
    if (!file.exists()) {
        onNotify("⚠️ फाइल अभी उपलब्ध नहीं है।")
        return
    }
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }.onFailure {
        onNotify("⚠️ शेयर नहीं हो पाया: ${it.localizedMessage ?: "Error"}")
    }
}

internal fun openExternalUrl(context: Context, url: String, onNotify: (String) -> Unit) {
    val ok = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.isSuccess
    if (!ok) onNotify("⚠️ लिंक ब्राउज़र में नहीं खुल पाया।")
}
