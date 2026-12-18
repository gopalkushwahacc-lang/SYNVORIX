package com.aistudio.synvorix.kxmpzq.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.model.MusicRenderTarget
import com.aistudio.synvorix.kxmpzq.model.VideoLinkAnalysis
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicLinkAnalysisTab(
    analysisState: AiTaskState<VideoLinkAnalysis>,
    isCreatingTrack: Boolean,
    progressLabel: String,
    hasYoutubeDataApiKey: Boolean,
    onAnalyzeLink: (String) -> Unit,
    onClearAnalysis: () -> Unit,
    onGenerateMatchingTrack: (VideoLinkAnalysis, MusicRenderTarget) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var urlInput by remember { mutableStateOf("") }
    var selectedTarget by remember { mutableStateOf(MusicRenderTarget.BOTH) }
    val isAnalyzing = analysisState is AiTaskState.Loading

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.65f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Link, contentDescription = "Video Link Analysis", tint = palette.glowPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("YouTube Video Link Analysis", style = MaterialTheme.typography.titleLarge)
                }
                StatusPill(
                    text = if (hasYoutubeDataApiKey) "YT API ON" else "GEMINI + OEMBED",
                    color = if (hasYoutubeDataApiKey) palette.successGreen else palette.earningGold
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Kisi bhi YouTube song ya video ka link daalein. AI uske Music, Voice, aur Thumbnail design ko analyze karke waisa hi 100% copyright-free gaana aur MP4 video banane ka plan dega.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onCardMuted
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it.replace("\n", "") },
                label = { Text("Paste YouTube Video Link (e.g. https://youtu.be/...)") },
                singleLine = true,
                enabled = !isAnalyzing && !isCreatingTrack,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("youtube_link_analysis_input")
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { onAnalyzeLink(urlInput) },
                    enabled = urlInput.trim().length >= 8 && !isAnalyzing && !isCreatingTrack,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("analyze_youtube_link_button")
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analyzing Video...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Analyze Video Style")
                    }
                }
                if (analysisState is AiTaskState.Success || analysisState is AiTaskState.Error) {
                    OutlinedButton(
                        onClick = {
                            urlInput = ""
                            onClearAnalysis()
                        },
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Reset")
                    }
                }
            }
            if (analysisState is AiTaskState.Error) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = analysisState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.dangerRed
                )
            }
        }

        if (analysisState is AiTaskState.Success) {
            val analysis = analysisState.data
            GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.65f)) {
                Text(
                    text = analysis.detectedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(text = analysis.recommendedCategory.displayName, color = palette.glowPrimary)
                    StatusPill(text = analysis.recommendedLanguage.displayName, color = palette.earningGold)
                    StatusPill(text = "${analysis.recommendedBpm} BPM", color = palette.successGreen)
                    StatusPill(
                        text = if (analysis.usedLiveYoutubeApi) "Live YT Metadata" else "Public + AI Vision",
                        color = palette.glowSecondary
                    )
                }

                Spacer(Modifier.height(12.dp))
                AnalysisDetailRow(
                    icon = Icons.Filled.MusicNote,
                    title = "Music & Beat Style",
                    body = analysis.musicStyle,
                    accent = palette.glowPrimary
                )
                Spacer(Modifier.height(8.dp))
                AnalysisDetailRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = "Voice & Delivery Vibe",
                    body = analysis.voiceStyle,
                    accent = palette.earningGold
                )
                Spacer(Modifier.height(8.dp))
                AnalysisDetailRow(
                    icon = Icons.Filled.Palette,
                    title = "Thumbnail & Visual Design",
                    body = analysis.thumbnailDesign,
                    accent = palette.glowSecondary
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "AI Creation Plan (100% Copyright-Free):",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.successGreen
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = analysis.creationPlan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(12.dp))
                Text("Select Version to Generate:", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    MusicRenderTarget.entries.forEach { target ->
                        val selected = selectedTarget == target
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.earningGold else palette.cardSurface,
                            border = BorderStroke(1.dp, if (selected) palette.earningGold else palette.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !isCreatingTrack) { selectedTarget = target }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = target.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onGenerateMatchingTrack(analysis, selectedTarget) },
                    enabled = !isCreatingTrack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_from_link_analysis_button")
                ) {
                    if (isCreatingTrack) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(progressLabel.ifBlank { "Building Inspired Track & MP4..." })
                    } else {
                        Icon(Icons.Filled.RocketLaunch, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("1-Click: Create Matching Song & MP4")
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    accent: androidx.compose.ui.graphics.Color
) {
    val palette = LocalSynvorixPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.cardSurface.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, color = accent)
                Spacer(Modifier.height(2.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}
