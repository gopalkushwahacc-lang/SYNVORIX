package com.aistudio.synvorix.kxmpzq.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.media.ExtractedMediaPayload
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.FutureRadarResult
import com.aistudio.synvorix.kxmpzq.model.FutureSystemTrend
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.ViralResearchTopicItem
import com.aistudio.synvorix.kxmpzq.model.VisionProductionPlan
import com.aistudio.synvorix.kxmpzq.model.YouTubeViralMoneyResearchReport
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.MusicLoveMuseCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController

@Composable
fun AiVisionRadarScreen(
    language: AppLanguage,
    companionMode: CompanionMode,
    turboMode: Boolean,
    selectedMedia: ExtractedMediaPayload?,
    visionPlanState: AiTaskState<VisionProductionPlan>,
    thumbnailState: AiTaskState<Bitmap>,
    futureRadarState: AiTaskState<FutureRadarResult>,
    viralMoneyState: AiTaskState<YouTubeViralMoneyResearchReport>,
    voiceController: VoiceController,
    activeStudioLighting: SynvorixThemeId? = null,
    studioSlotIndex: Int = 0,
    studioCountdownSeconds: Int = 1800,
    onSelectStudioLighting: ((SynvorixThemeId?) -> Unit)? = null,
    onToggleTurboMode: (Boolean) -> Unit,
    onPickMedia: (Uri) -> Unit,
    onClearMedia: () -> Unit,
    onAnalyzeWithAiEyes: (String, Boolean) -> Unit,
    onGenerateThumbnail: (String) -> Unit,
    onRunYoutubeRadar: (String) -> Unit,
    onAutoProduceFromTrend: (FutureSystemTrend) -> Unit,
    onRunViralMoneyResearch: (String) -> Unit,
    onProduceViralTopic: (ViralResearchTopicItem) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    var subTab by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = subTab != 0) {
        subTab = 0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Video & YouTube Studio 🌸",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "www.prayag.com • हर 30 मिनट में ऑटो बैकग्राउंड चेंज • Shorts & Long Video AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.glowPrimary
                    )
                }
                StatusPill(
                    text = if (turboMode) "⚡ TURBO" else "🧠 DEEP",
                    color = if (turboMode) palette.earningGold else palette.glowSecondary
                )
            }
        }

        // Colorful 30-Minute Floral Studio Showcase (Video Studio & YouTube Studio)
        item {
            MusicLoveMuseCard(
                isComposing = visionPlanState is AiTaskState.Loading ||
                    thumbnailState is AiTaskState.Loading ||
                    futureRadarState is AiTaskState.Loading ||
                    viralMoneyState is AiTaskState.Loading,
                activeStudioLighting = activeStudioLighting,
                studioSlotIndex = studioSlotIndex,
                studioCountdownSeconds = studioCountdownSeconds,
                studioBadgeTitle = "www.prayag.com",
                studioConsoleSubtitle = "Video & YouTube Studio • Floral Garden Edition",
                onSelectStudioLighting = onSelectStudioLighting
            )
        }

        // Speed Engine Bar
        item {
            GlassHudCard(
                borderColor = if (turboMode) palette.earningGold.copy(alpha = 0.55f) else palette.cardBorder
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
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Turbo Speed Mode",
                            tint = if (turboMode) palette.earningGold else palette.onCardMuted
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (turboMode) "Turbo Parallel Speed: ON" else "Deep Genius Precision: ON",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (turboMode) {
                                    "Low-latency Flash-Lite routing + zero thinking overhead"
                                } else {
                                    "Full reasoning depth for complex strategy & breakdowns"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onCardMuted
                            )
                        }
                    }
                    Switch(
                        checked = turboMode,
                        onCheckedChange = onToggleTurboMode,
                        modifier = Modifier.testTag("vision_turbo_switch")
                    )
                }
            }
        }

        // Studio Mode Switch Pills (3 subtabs)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioModePill(
                    title = "👁️ AI Eyes",
                    icon = Icons.Filled.RemoveRedEye,
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subtab_ai_eyes")
                )
                StudioModePill(
                    title = "📡 Radar",
                    icon = Icons.Filled.Radar,
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subtab_youtube_radar")
                )
                StudioModePill(
                    title = "💰 Viral Money",
                    icon = Icons.Filled.MonetizationOn,
                    selected = subTab == 2,
                    onClick = { subTab = 2 },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("subtab_viral_money")
                )
            }
        }

        when (subTab) {
            0 -> item {
                AiEyesCloneSection(
                    language = language,
                    companionMode = companionMode,
                    selectedMedia = selectedMedia,
                    visionPlanState = visionPlanState,
                    thumbnailState = thumbnailState,
                    voiceController = voiceController,
                    onPickMedia = onPickMedia,
                    onClearMedia = onClearMedia,
                    onAnalyzeWithAiEyes = onAnalyzeWithAiEyes,
                    onGenerateThumbnail = onGenerateThumbnail
                )
            }
            1 -> item {
                YoutubeRadarSection(
                    language = language,
                    futureRadarState = futureRadarState,
                    onRunRadar = onRunYoutubeRadar,
                    onAutoProduceFromTrend = { trend ->
                        onAutoProduceFromTrend(trend)
                        subTab = 0
                    }
                )
            }
            else -> item {
                YoutubeViralMoneySection(
                    language = language,
                    viralMoneyState = viralMoneyState,
                    onRunResearch = onRunViralMoneyResearch,
                    onProduceTopic = onProduceViralTopic
                )
            }
        }
    }
}

@Composable
private fun StudioModePill(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.glowPrimary else palette.cardBorder
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) palette.glowPrimary else palette.onCardMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.glowPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
