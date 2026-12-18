package com.aistudio.synvorix.kxmpzq.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.model.MusicRenderTarget
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import com.aistudio.synvorix.kxmpzq.model.SeoOptimizationReport
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeoOptimizerTab(
    seoReports: List<SeoOptimizationReport>,
    seoGenerateState: AiTaskState<SeoOptimizationReport>,
    seoProgressLabel: String,
    tracks: List<MusicTrackProject>,
    isBusyWithTrack: Boolean,
    hasYoutubeOAuth: Boolean,
    hasYoutubeDataApiKey: Boolean,
    onRunSeoResearch: (SeoMusicNiche, String) -> Unit,
    onSelectTitleOption: (SeoOptimizationReport, Int) -> Unit,
    onRegenerateThumbnail: (SeoOptimizationReport, String, Boolean) -> Unit,
    onApplyToSavedTrack: (SeoOptimizationReport, MusicTrackProject, Boolean) -> Unit,
    onCreateNewTrackFromSeo: (SeoOptimizationReport, MusicRenderTarget, Boolean) -> Unit,
    onSelectSavedReport: (SeoOptimizationReport) -> Unit,
    onDeleteReport: (SeoOptimizationReport) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val clipboard = LocalClipboardManager.current

    var selectedNiche by remember { mutableStateOf(SeoMusicNiche.DJ) }
    var topicInput by remember { mutableStateOf("") }
    var renderMode by remember { mutableStateOf(MusicRenderTarget.BOTH) }
    var scheduleAtBestTime by remember { mutableStateOf(true) }
    var selectedTrackId by remember(tracks) { mutableStateOf(tracks.firstOrNull()?.id.orEmpty()) }

    val isLoading = seoGenerateState is AiTaskState.Loading
    val activeReport = (seoGenerateState as? AiTaskState.Success)?.data ?: seoReports.firstOrNull()

    var headlineDraft by remember(activeReport?.id) {
        mutableStateOf(activeReport?.thumbnailHeadline.orEmpty())
    }
    LaunchedEffect(activeReport?.thumbnailHeadline) {
        if (!activeReport?.thumbnailHeadline.isNullOrBlank()) {
            headlineDraft = activeReport?.thumbnailHeadline.orEmpty()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Keyword Research & Category Controls
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.7f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.TrendingUp, contentDescription = "YouTube SEO Optimizer", tint = palette.glowPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "🌺 YouTube Studio & SEO Optimizer",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                StatusPill(
                    text = if (hasYoutubeDataApiKey) "www.prayag.com • YT v3" else "www.prayag.com • YT AI",
                    color = if (hasYoutubeDataApiKey) palette.successGreen else palette.earningGold
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "YouTube par live search demand dekhein, High-CTR Title/Tags aur chamkeela 16:9 Thumbnail banayein, aur Best Time par Auto-Upload/Schedule karein.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onCardMuted
            )

            Spacer(Modifier.height(10.dp))
            Text("Select Music Category / Niche:", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SeoMusicNiche.entries.forEach { niche ->
                    val selected = selectedNiche == niche
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) palette.glowPrimary else palette.cardSurface,
                        border = BorderStroke(1.dp, if (selected) palette.glowPrimary else palette.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !isLoading) { selectedNiche = niche }
                            .testTag("seo_niche_${niche.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${niche.emoji} ${niche.displayName}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = niche.subLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else palette.onCardMuted
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = topicInput,
                onValueChange = { topicInput = it },
                label = { Text("Song Vibe / Seed Keyword (Optional, e.g. Barsaat DJ Bass)") },
                singleLine = true,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seo_topic_input")
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onRunSeoResearch(selectedNiche, topicInput) },
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("run_seo_optimizer_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(seoProgressLabel.ifBlank { "Researching Keywords & Thumbnail..." })
                } else {
                    Icon(Icons.Filled.Search, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Research Keywords + High-CTR SEO + Thumbnail")
                }
            }

            if (seoGenerateState is AiTaskState.Error) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = seoGenerateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dangerRed
                )
            }
        }

        // 2. Active SEO Optimization Results
        if (activeReport != null) {
            // 2A. Live Keywords
            GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${activeReport.niche.emoji} Keyword Research (${activeReport.keywords.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    StatusPill(text = activeReport.liveSourcesSummary.take(26), color = palette.successGreen)
                }
                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    activeReport.keywords.forEach { kw ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.cardSurface.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = kw.keyword,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Demand: ${kw.searchDemand} • Competition: ${kw.competition}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onCardMuted
                                    )
                                }
                                StatusPill(
                                    text = "RANK ${kw.rankScore}",
                                    color = if (kw.rankScore >= 85) palette.successGreen else palette.earningGold
                                )
                            }
                        }
                    }
                }
            }

            // 2B. High-CTR Titles, Description & Tags
            GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.65f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("High-CTR Titles, Desc & Tags", style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        onClick = {
                            val chosen = activeReport.titleOptions.getOrElse(activeReport.selectedTitleIndex) { "" }
                            val textPack = "Title: $chosen\n\nDescription:\n${activeReport.seoDescription}\n\nTags:\n${activeReport.seoTags.joinToString(", ")}"
                            clipboard.setText(AnnotatedString(textPack))
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy SEO", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Pack")
                    }
                }

                Text(
                    text = "Tap any title to select for upload:",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(6.dp))

                activeReport.titleOptions.forEachIndexed { idx, title ->
                    val isSelected = idx == activeReport.selectedTitleIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) palette.glowPrimary.copy(alpha = 0.16f) else palette.cardSurface,
                        border = BorderStroke(1.dp, if (isSelected) palette.glowPrimary else palette.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .heightIn(min = 48.dp)
                            .clickable { onSelectTitleOption(activeReport, idx) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectTitleOption(activeReport, idx) }
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("SEO Description:", style = MaterialTheme.typography.labelMedium, color = palette.glowPrimary)
                Text(
                    text = activeReport.seoDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(8.dp))
                Text("Ranking Tags (${activeReport.seoTags.size}):", style = MaterialTheme.typography.labelMedium, color = palette.earningGold)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeReport.seoTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.cardSurface,
                            border = BorderStroke(1.dp, palette.cardBorder)
                        ) {
                            Text(
                                text = "#${tag.removePrefix("#")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.glowPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2C. High-CTR 16:9 Thumbnail Preview & Custom Bold Headline
            val thumbImage by produceState<ImageBitmap?>(initialValue = null, activeReport.optimizedThumbnailPath) {
                value = if (activeReport.optimizedThumbnailPath.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val f = File(activeReport.optimizedThumbnailPath)
                            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                        }.getOrNull()
                    }
                } else null
            }

            GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.6f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = palette.earningGold)
                    Spacer(Modifier.width(8.dp))
                    Text("High-CTR 16:9 Thumbnail Optimizer", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))

                if (thumbImage != null) {
                    Image(
                        bitmap = thumbImage!!,
                        contentDescription = "High-CTR Thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = headlineDraft,
                    onValueChange = { headlineDraft = it },
                    label = { Text("Big Bold Thumbnail Text (2-4 punchy words)") },
                    singleLine = true,
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seo_thumb_headline_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onRegenerateThumbnail(activeReport, headlineDraft, false) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Update Bold Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onRegenerateThumbnail(activeReport, headlineDraft, true) },
                        enabled = !isLoading,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("New AI Bg + Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // 2D. Best Time & Auto-Schedule / Create Track
            GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.7f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = palette.successGreen)
                        Spacer(Modifier.width(8.dp))
                        Text("Best Upload Time & Auto-Schedule", style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(text = activeReport.bestTimeLabel, color = palette.earningGold)
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Recommended Slot: ${activeReport.bestDayLabel} • ${activeReport.bestTimeLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.successGreen,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = activeReport.bestTimeReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasYoutubeOAuth) {
                            "YouTube Connected: Schedule Auto-Publish at Best Time"
                        } else {
                            "No OAuth Token: Save locally + Set Best Time Reminder"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.glowPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = scheduleAtBestTime,
                        onCheckedChange = { scheduleAtBestTime = it }
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("Create Brand-New Track Using This SEO Pack:", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MusicRenderTarget.entries.forEach { mode ->
                        val selected = renderMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) palette.successGreen else palette.cardSurface,
                            border = BorderStroke(1.dp, if (selected) palette.successGreen else palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { renderMode = mode }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onCreateNewTrackFromSeo(activeReport, renderMode, scheduleAtBestTime) },
                    enabled = !isLoading && !isBusyWithTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("seo_create_track_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create 100% Copyright-Free Song + Schedule")
                }

                if (tracks.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Or Apply SEO + Thumbnail to Saved Studio Track:", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))

                    val chosenTrack = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.first()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        tracks.take(4).forEach { track ->
                            val isChosen = track.id == chosenTrack.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChosen) palette.glowPrimary.copy(alpha = 0.14f) else palette.cardSurface,
                                border = BorderStroke(1.dp, if (isChosen) palette.glowPrimary else palette.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { selectedTrackId = track.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isChosen) Icons.Filled.CheckCircle else Icons.Filled.LibraryMusic,
                                        contentDescription = null,
                                        tint = if (isChosen) palette.glowPrimary else palette.onCardMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${track.category.emoji} ${track.title} (${track.language.displayName})",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onApplyToSavedTrack(activeReport, chosenTrack, scheduleAtBestTime) },
                        enabled = !isLoading && !isBusyWithTrack,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("seo_apply_track_button")
                    ) {
                        if (isBusyWithTrack) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Updating MP4 Thumbnail & Scheduling...")
                        } else {
                            Text("Apply SEO + Re-Render MP4 & Schedule")
                        }
                    }
                }
            }
        }

        // 3. Saved SEO Reports History (100% Local Room Storage)
        if (seoReports.isNotEmpty()) {
            GlassHudCard {
                Text("Saved SEO Optimization Packs (${seoReports.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    seoReports.take(8).forEach { saved ->
                        val isActive = saved.id == activeReport?.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) palette.glowPrimary.copy(alpha = 0.12f) else palette.cardSurface,
                            border = BorderStroke(1.dp, if (isActive) palette.glowPrimary else palette.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSelectSavedReport(saved) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${saved.niche.emoji} ${saved.titleOptions.firstOrNull() ?: saved.topicQuery}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${saved.keywords.size} keywords • Best: ${saved.bestDayLabel} ${saved.bestTimeLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onCardMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteReport(saved) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete SEO Pack", tint = palette.dangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
