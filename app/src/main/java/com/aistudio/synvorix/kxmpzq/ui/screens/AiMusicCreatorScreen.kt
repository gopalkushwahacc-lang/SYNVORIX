package com.aistudio.synvorix.kxmpzq.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.aistudio.synvorix.kxmpzq.media.MusicPlaybackState
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicLanguage
import com.aistudio.synvorix.kxmpzq.model.MusicRenderTarget
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import com.aistudio.synvorix.kxmpzq.model.SeoOptimizationReport
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VideoLinkAnalysis
import com.aistudio.synvorix.kxmpzq.model.VoiceKeyStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.MusicLoveMuseCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiMusicCreatorScreen(
    voiceKeyStatus: VoiceKeyStatus,
    youtubeConnectStatus: YouTubeConnectStatus,
    tracks: List<MusicTrackProject>,
    createState: AiTaskState<MusicTrackProject>,
    progressLabel: String,
    playbackState: MusicPlaybackState,
    linkAnalysisState: AiTaskState<VideoLinkAnalysis>,
    activeUploadKey: String?,
    uploadProgressPct: Int? = null,
    seoReports: List<SeoOptimizationReport>,
    seoGenerateState: AiTaskState<SeoOptimizationReport>,
    seoProgressLabel: String,
    activeStudioLighting: SynvorixThemeId? = null,
    studioSlotIndex: Int = 0,
    studioCountdownSeconds: Int = 1800,
    onSelectStudioLighting: ((SynvorixThemeId?) -> Unit)? = null,
    onCreateAiTrack: (MusicCategory, MusicLanguage, MusicRenderTarget, String, Boolean, Boolean) -> Unit,
    onCreateOfflineBeat: (MusicCategory, MusicLanguage, MusicRenderTarget, String, Boolean, Boolean) -> Unit,
    onAnalyzeYoutubeLink: (String) -> Unit,
    onClearLinkAnalysis: () -> Unit,
    onGenerateFromAnalysis: (VideoLinkAnalysis, MusicRenderTarget, Boolean, Boolean) -> Unit,
    onTogglePlayTrack: (MusicTrackProject, String) -> Unit,
    onRenderVersion: (MusicTrackProject, MusicCreationMode, Boolean) -> Unit,
    onUploadVersion: (MusicTrackProject, MusicCreationMode) -> Unit,
    onDeleteTrack: (MusicTrackProject) -> Unit,
    onRunSeoResearch: (SeoMusicNiche, String) -> Unit,
    onSelectSeoTitle: (SeoOptimizationReport, Int) -> Unit,
    onRegenerateSeoThumbnail: (SeoOptimizationReport, String, Boolean) -> Unit,
    onApplySeoToTrack: (SeoOptimizationReport, MusicTrackProject, Boolean) -> Unit,
    onCreateTrackFromSeo: (SeoOptimizationReport, MusicRenderTarget, Boolean, Boolean) -> Unit,
    onSelectSavedSeoReport: (SeoOptimizationReport) -> Unit,
    onDeleteSeoReport: (SeoOptimizationReport) -> Unit,
    onOpenVoiceKeyVault: () -> Unit,
    onAutoRunYouTubePipeline: () -> Unit = {}
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = selectedSubTab != 0) {
        selectedSubTab = 0
    }
    var selectedCategory by remember { mutableStateOf(MusicCategory.PARTY) }
    var selectedLanguage by remember { mutableStateOf(MusicLanguage.HINDI) }
    var selectedRenderTarget by remember { mutableStateOf(MusicRenderTarget.BOTH) }
    var customTopic by remember { mutableStateOf("") }
    var autoUploadIfConnected by remember { mutableStateOf(true) }
    var useOfflineTtsFallback by remember { mutableStateOf(true) }

    var pendingPostPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        val action = pendingPostPermissionAction
        pendingPostPermissionAction = null
        action?.invoke()
    }

    fun runWithNotificationPermissionCheck(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !SynvorixNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingPostPermissionAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val isLoading = createState is AiTaskState.Loading

    // Jump straight to Studio & Upload tab when a newly created track completes
    var lastCompletedTrackId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(createState) {
        if (createState is AiTaskState.Success && createState.data.id != lastCompletedTrackId) {
            lastCompletedTrackId = createState.data.id
            selectedSubTab = 3
        }
    }

    val subTabs = listOf(
        "Create",
        "Link AI",
        "SEO Rank",
        "Studio (${tracks.size})"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Music Hub Sub-Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subTabs.forEachIndexed { idx, label ->
                val selected = selectedSubTab == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.glowPrimary else palette.cardSurface,
                    border = BorderStroke(1.dp, if (selected) palette.glowPrimary else palette.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { selectedSubTab = idx }
                        .testTag("music_subtab_$idx")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Romantic Love Theme Muse (Music Studio Only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SYNVORIX MUSIC & VIDEO STUDIO 🌸🎶",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "www.prayag.com • हर 30 मिनट में ऑटो बैकग्राउंड चेंज • 100% रॉयल्टी फ्री",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.glowPrimary
                        )
                    }
                    StatusPill(
                        text = "100% ROYALTY-FREE",
                        color = palette.successGreen
                    )
                }
            }

            item {
                val activeTrackTitle = tracks.firstOrNull { it.id == playbackState.activeTrackId }?.title
                MusicLoveMuseCard(
                    playbackState = playbackState,
                    activeTrackTitle = activeTrackTitle,
                    isComposing = isLoading,
                    activeStudioLighting = activeStudioLighting,
                    studioSlotIndex = studioSlotIndex,
                    studioCountdownSeconds = studioCountdownSeconds,
                    studioBadgeTitle = "www.prayag.com",
                    studioConsoleSubtitle = "Music & Video Studio • Floral Edition",
                    onSelectStudioLighting = onSelectStudioLighting
                )
            }

            when (selectedSubTab) {
                0 -> {
                    // Copyright + YouTube + Voice Key Status Card
                    item {
                        GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Copyright Safe", tint = palette.successGreen)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "YouTube Connect: ${if (youtubeConnectStatus.isUploadReady) "READY ✓" else "OPTIONAL"}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (youtubeConnectStatus.isUploadReady) palette.successGreen else palette.earningGold
                                        )
                                        Text(
                                            text = youtubeConnectStatus.statusSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.onCardMuted
                                        )
                                        Text(
                                            text = "DJ Voice: ${voiceKeyStatus.activeProviderLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.glowPrimary
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onOpenVoiceKeyVault,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("open_voice_keys_button")
                                ) {
                                    Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("YT & Keys")
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, tint = palette.glowPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Auto-Upload to YouTube after render (if Key added)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Switch(
                                    checked = autoUploadIfConnected,
                                    onCheckedChange = { autoUploadIfConnected = it },
                                    modifier = Modifier.testTag("auto_upload_youtube_switch")
                                )
                            }

                            if (!voiceKeyStatus.hasElevenLabsKey && !voiceKeyStatus.hasGoogleTtsKey) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "No Voice Key: Use Free Offline Android TTS for DJ drops?",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = useOfflineTtsFallback,
                                        onCheckedChange = { useOfflineTtsFallback = it },
                                        modifier = Modifier.testTag("offline_tts_switch")
                                    )
                                }
                            }
                        }
                    }

                    // Creator Controls Card
                    item {
                        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.65f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MusicNote, contentDescription = "Music Studio", tint = palette.glowPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("1. Choose Music Category", style = MaterialTheme.typography.titleLarge)
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicCategory.entries.forEach { cat ->
                                    val selected = selectedCategory == cat
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.glowPrimary else palette.cardSurface,
                                        border = BorderStroke(1.dp, if (selected) palette.glowPrimary else palette.cardBorder),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !isLoading) { selectedCategory = cat }
                                            .testTag("music_category_${cat.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "${cat.emoji} ${cat.displayName}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${cat.subLabel} • ${cat.defaultBpm} BPM",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else palette.onCardMuted
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Language, contentDescription = "Language Style", tint = palette.earningGold)
                                Spacer(Modifier.width(8.dp))
                                Text("2. Choose Language / Rap Style", style = MaterialTheme.typography.titleMedium)
                            }
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicLanguage.entries.forEach { lang ->
                                    val selected = selectedLanguage == lang
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.earningGold else palette.cardSurface,
                                        border = BorderStroke(1.dp, if (selected) palette.earningGold else palette.cardBorder),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable(enabled = !isLoading) { selectedLanguage = lang }
                                            .testTag("music_language_${lang.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = lang.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = lang.subLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else palette.onCardMuted
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text("3. Render MP4 Mode (Simple / DJ Remix / Both)", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicRenderTarget.entries.forEach { target ->
                                    val selected = selectedRenderTarget == target
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.successGreen else palette.cardSurface,
                                        border = BorderStroke(1.dp, if (selected) palette.successGreen else palette.cardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .clickable(enabled = !isLoading) { selectedRenderTarget = target }
                                            .testTag("music_target_${target.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = target.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = customTopic,
                                onValueChange = { customTopic = it },
                                label = { Text("Song Topic / Vibe (Optional, e.g. Neon Night Party)") },
                                singleLine = true,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_topic_input")
                            )

                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    runWithNotificationPermissionCheck {
                                        onCreateAiTrack(
                                            selectedCategory,
                                            selectedLanguage,
                                            selectedRenderTarget,
                                            customTopic,
                                            autoUploadIfConnected,
                                            useOfflineTtsFallback
                                        )
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("create_ai_music_button")
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(progressLabel.ifBlank { "Composing, Thumbnail & MP4..." })
                                } else {
                                    Icon(Icons.Filled.GraphicEq, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create AI Track + Thumbnail + ${selectedRenderTarget.label}")
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    runWithNotificationPermissionCheck {
                                        onCreateOfflineBeat(
                                            selectedCategory,
                                            selectedLanguage,
                                            selectedRenderTarget,
                                            customTopic,
                                            autoUploadIfConnected,
                                            useOfflineTtsFallback
                                        )
                                    }
                                },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("create_offline_beat_button")
                            ) {
                                Icon(Icons.Filled.OfflineBolt, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Create Offline Beat + MP4 (No Internet)")
                            }

                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    runWithNotificationPermissionCheck {
                                        onAutoRunYouTubePipeline()
                                    }
                                },
                                enabled = activeUploadKey == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.earningGold,
                                    contentColor = Color.Black
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("music_youtube_auto_run_button")
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = "YouTube Auto Run")
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (activeUploadKey != null) "Auto-Uploading MP4..." else "⚡ Auto Run (Refresh OAuth + Auto-Upload YouTube)",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (createState is AiTaskState.Error) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = createState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.dangerRed
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        MusicLinkAnalysisTab(
                            analysisState = linkAnalysisState,
                            isCreatingTrack = isLoading,
                            progressLabel = progressLabel,
                            hasYoutubeDataApiKey = youtubeConnectStatus.hasApiKey,
                            onAnalyzeLink = onAnalyzeYoutubeLink,
                            onClearAnalysis = onClearLinkAnalysis,
                            onGenerateMatchingTrack = { analysis, target ->
                                runWithNotificationPermissionCheck {
                                    onGenerateFromAnalysis(
                                        analysis,
                                        target,
                                        autoUploadIfConnected,
                                        useOfflineTtsFallback
                                    )
                                }
                            }
                        )
                    }
                }

                2 -> {
                    item {
                        SeoOptimizerTab(
                            seoReports = seoReports,
                            seoGenerateState = seoGenerateState,
                            seoProgressLabel = seoProgressLabel,
                            tracks = tracks,
                            isBusyWithTrack = activeUploadKey != null || isLoading,
                            hasYoutubeOAuth = youtubeConnectStatus.hasOAuthToken,
                            hasYoutubeDataApiKey = youtubeConnectStatus.hasApiKey,
                            onRunSeoResearch = onRunSeoResearch,
                            onSelectTitleOption = onSelectSeoTitle,
                            onRegenerateThumbnail = onRegenerateSeoThumbnail,
                            onApplyToSavedTrack = { report, track, scheduleBest ->
                                runWithNotificationPermissionCheck {
                                    onApplySeoToTrack(report, track, scheduleBest)
                                }
                            },
                            onCreateNewTrackFromSeo = { report, mode, scheduleBest ->
                                runWithNotificationPermissionCheck {
                                    onCreateTrackFromSeo(report, mode, scheduleBest, useOfflineTtsFallback)
                                }
                            },
                            onSelectSavedReport = onSelectSavedSeoReport,
                            onDeleteReport = onDeleteSeoReport
                        )
                    }
                }

                else -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = "Saved Tracks", tint = palette.earningGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Saved Music, Thumbnails & MP4s (${tracks.size})",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }

                    if (tracks.isEmpty()) {
                        item {
                            GlassHudCard {
                                Text(
                                    text = "Abhi koi track save nahi hai. 'Create & Remix' ya 'Link Analysis' tab se apna pehla 100% copyright-free gaana aur MP4 video banayein!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.onCardMuted
                                )
                            }
                        }
                    } else {
                        items(tracks, key = { it.id }) { track ->
                            MusicTrackLibraryCard(
                                track = track,
                                playbackState = playbackState,
                                activeUploadKey = activeUploadKey,
                                uploadProgressPct = uploadProgressPct,
                                onTogglePlayAudio = onTogglePlayTrack,
                                onRenderVersion = { t, mode ->
                                    onRenderVersion(t, mode, useOfflineTtsFallback)
                                },
                                onUploadVersion = { t, mode ->
                                    runWithNotificationPermissionCheck {
                                        onUploadVersion(t, mode)
                                    }
                                },
                                onDeleteTrack = onDeleteTrack
                            )
                        }
                    }
                }
            }
        }
    }
}
