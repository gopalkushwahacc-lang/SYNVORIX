package com.aistudio.synvorix.kxmpzq.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.hunter.IncomeSuitesState
import com.aistudio.synvorix.kxmpzq.hunter.PodProductType
import com.aistudio.synvorix.kxmpzq.hunter.StockAudioKind
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import java.io.File

@Composable
internal fun PodStudioPanel(
    state: IncomeSuitesState,
    onCreatePodDesign: (PodProductType, String) -> Unit,
    onShareFile: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var podType by remember { mutableStateOf(PodProductType.TSHIRT) }
    var concept by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "👕 Print-on-Demand Studio (Printify / Redbubble)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PodProductType.entries.forEach { t ->
                val isSel = podType == t
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSel) palette.glowPrimary else palette.cardSurface,
                    border = BorderStroke(1.dp, if (isSel) palette.glowPrimary else palette.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { podType = t }
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${t.emoji} ${t.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = concept,
            onValueChange = { concept = it },
            label = { Text("डिज़ाइन थीम (उदा: Cyber Tiger / Coffee Coding)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pod_concept_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onCreatePodDesign(podType, concept)
                    concept = ""
                },
                enabled = !state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("create_pod_design_button")
            ) {
                Text("PNG डिज़ाइन बनाएं", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://printify.com") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Open Printify", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Printify", maxLines = 1)
            }
        }
        state.podDesigns.forEach { design ->
            val previewBmp = remember(design.pngPath) {
                val f = File(design.pngPath)
                if (f.exists()) {
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                        BitmapFactory.decodeFile(f.absolutePath, opts)
                    }.getOrNull()
                } else {
                    null
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${design.productType.emoji} ${design.title}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = if (design.isAiArt) "AI ART PNG" else "HD VECTOR PNG",
                            color = palette.glowPrimary
                        )
                    }
                    if (previewBmp != null) {
                        Spacer(Modifier.height(6.dp))
                        Image(
                            bitmap = previewBmp.asImageBitmap(),
                            contentDescription = design.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tags: ${design.tags}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { onShareFile(design.pngPath, "image/png") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share PNG", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("प्रिंट PNG अपलोड/शेयर करें", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun FreelanceBidderPanel(
    state: IncomeSuitesState,
    onScanBids: (String) -> Unit,
    onNotify: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val clipboard = LocalClipboardManager.current
    var skillFocus by remember { mutableStateOf("AI Automation, Video Editing, Rap Beat") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "💼 Freelance Bidding Auto-Pilot (Fiverr / Upwork / Remote)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        OutlinedTextField(
            value = skillFocus,
            onValueChange = { skillFocus = it },
            label = { Text("आपकी स्किल / सर्विस कीवर्ड") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bid_skill_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onScanBids(skillFocus) },
                enabled = !state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("scan_freelance_bids_button")
            ) {
                Text("नए प्रोजेक्ट्स व बिड बनाएं", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://www.upwork.com/nx/find-work/") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Open Upwork", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Upwork", maxLines = 1)
            }
        }
        state.freelanceLeads.forEach { lead ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lead.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = if (lead.isLiveFeed) "LIVE LEAD" else "1-CLICK BID",
                            color = if (lead.isLiveFeed) palette.successGreen else palette.glowPrimary
                        )
                    }
                    Text(
                        text = "${lead.budgetHint} • ${lead.sourceLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.earningGold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = lead.generatedProposal,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(lead.generatedProposal))
                                onNotify("✓ प्रपोज़ल कॉपी हो गया — प्रोजेक्ट पेज पर पेस्ट करें!")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Proposal", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy बिड", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenUrl(lead.launchUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = "Apply Now", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Apply करें", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StockAudioPanel(
    state: IncomeSuitesState,
    onCreateStockAudio: (StockAudioKind, String) -> Unit,
    onTogglePlay: (String) -> Unit,
    onShareFile: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var selectedKind by remember { mutableStateOf(StockAudioKind.BGM_CORPORATE) }
    var customTitle by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "🎧 Stock Music & SFX Generator (AudioJungle / Pond5)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        StockAudioKind.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                pair.forEach { k ->
                    val isSel = selectedKind == k
                    OutlinedButton(
                        onClick = { selectedKind = k },
                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) palette.glowPrimary else palette.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = k.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isSel) palette.glowPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        OutlinedTextField(
            value = customTitle,
            onValueChange = { customTitle = it },
            label = { Text("ट्रैक या SFX का नाम (Optional)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stock_audio_title_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onCreateStockAudio(selectedKind, customTitle)
                    customTitle = ""
                },
                enabled = !state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("create_stock_audio_button")
            ) {
                Text("Royalty-Free WAV बनाएं", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://audiojungle.net") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Open AudioJungle", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("AudioJungle", maxLines = 1)
            }
        }
        state.stockAudioAssets.forEach { asset ->
            val isPlaying = state.playingAudioPath == asset.wavPath
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "${asset.title} (${asset.durationSec}s • ${asset.bpm} BPM)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tags: ${asset.tags}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onTogglePlay(asset.wavPath) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Stop" else "Play",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlaying) "रोकें" else "सुनें", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onShareFile(asset.wavPath, "audio/wav") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share WAV", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share WAV", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppFlipperPanel(
    state: IncomeSuitesState,
    onCreateFlippaKit: (String) -> Unit,
    onShareFile: (String, String) -> Unit,
    onNotify: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val clipboard = LocalClipboardManager.current
    var appIdea by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "🌐 Website / App Flipping Builder (Flippa)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = palette.earningGold
        )
        OutlinedTextField(
            value = appIdea,
            onValueChange = { appIdea = it },
            label = { Text("माइक्रो-टूल आइडिया (उदा: EMI & Tax Calculator)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("flippa_idea_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onCreateFlippaKit(appIdea)
                    appIdea = ""
                },
                enabled = !state.isBusy,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("create_flippa_kit_button")
            ) {
                Text("HTML वेब टूल + पिच बनाएं", maxLines = 1)
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://flippa.com/sell") },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = "Open Flippa", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Flippa", maxLines = 1)
            }
        }
        state.flippaBundles.forEach { bundle ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.cardSurface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, palette.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "${bundle.appName} (${bundle.valuationHint})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = bundle.listingPitch,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onShareFile(bundle.htmlFilePath, "text/html") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Export HTML", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("HTML Export", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(bundle.listingPitch))
                                onNotify("✓ Flippa लिस्टिंग पिच कॉपी हो गई!")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Pitch", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy पिच", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
