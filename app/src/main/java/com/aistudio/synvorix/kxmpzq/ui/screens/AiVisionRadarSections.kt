package com.aistudio.synvorix.kxmpzq.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.core.content.FileProvider
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.media.ExtractedMediaPayload
import com.aistudio.synvorix.kxmpzq.media.MediaVisionExtractor
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.FutureRadarResult
import com.aistudio.synvorix.kxmpzq.model.FutureSystemTrend
import com.aistudio.synvorix.kxmpzq.model.VisionProductionPlan
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.ui.viewmodel.AiTaskState
import com.aistudio.synvorix.kxmpzq.ui.voice.VoiceController
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AiEyesCloneSection(
    language: AppLanguage,
    companionMode: CompanionMode,
    selectedMedia: ExtractedMediaPayload?,
    visionPlanState: AiTaskState<VisionProductionPlan>,
    thumbnailState: AiTaskState<Bitmap>,
    voiceController: VoiceController,
    onPickMedia: (Uri) -> Unit,
    onClearMedia: () -> Unit,
    onAnalyzeWithAiEyes: (String, Boolean) -> Unit,
    onGenerateThumbnail: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var goalInput by rememberSaveable { mutableStateOf("") }
    var generatedWavFile by remember { mutableStateOf<File?>(null) }
    var wavStatusMessage by remember { mutableStateOf<String?>(null) }
    var isSynthesizingWav by remember { mutableStateOf(false) }
    var isPlayingWav by remember { mutableStateOf(false) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickMedia(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = pendingCameraUri
        if (ok && uri != null) {
            onPickMedia(uri)
        }
    }

    val runEyes = {
        keyboardController?.hide()
        generatedWavFile = null
        wavStatusMessage = null
        onAnalyzeWithAiEyes(goalInput, true)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Pick Video / Image + Goal Input Card
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.55f)) {
            Text(
                text = if (language == AppLanguage.HI) "👁️ AI Eyes: वीडियो या फोटो दिखाएं" else "👁️ VisionAI Cloner Studio",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Show any video or image (zero storage permission needed) or paste a YouTube link. VisionAI clones & upgrades the hook, script, voiceover, and 16:9 thumbnail.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onCardMuted
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        mediaPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_media_button")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = "Pick Video or Image")
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedMedia == null) "Pick Media" else "Change Media", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val photoUri = runCatching {
                            val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
                            val file = File(dir, "vision_cam_${System.currentTimeMillis()}.jpg")
                            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        }.getOrNull()
                        if (photoUri != null) {
                            pendingCameraUri = photoUri
                            cameraLauncher.launch(photoUri)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vision_open_camera_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Open Camera")
                    Spacer(Modifier.width(6.dp))
                    Text("📷 Camera", maxLines = 1)
                }
            }

            if (selectedMedia != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.bgBottom.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        selectedMedia.previewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = selectedMedia.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedMedia.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = buildString {
                                    append(if (selectedMedia.isVideo) "Video • ${selectedMedia.durationSec}s" else "Image")
                                    append(" • ${selectedMedia.resolution}")
                                    append(" • ${selectedMedia.jpegFrames.size} key frame(s)")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.glowPrimary
                            )
                        }
                        IconButton(onClick = onClearMedia) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove selected media",
                                tint = palette.dangerRed
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = goalInput,
                onValueChange = { goalInput = it.replace("\n", " ") },
                label = { Text("YouTube Link, Topic, or Style Goal") },
                placeholder = { Text("e.g. Make a faster viral AI news reel in Hindi with punchy hook") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { runEyes() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                            runEyes()
                            true
                        } else false
                    }
                    .testTag("vision_goal_input")
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = runEyes,
                enabled = (selectedMedia != null || goalInput.isNotBlank()) && visionPlanState !is AiTaskState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("analyze_create_all_button")
            ) {
                if (visionPlanState is AiTaskState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("AI Eyes Analyzing & Building...")
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Analyze and Create")
                    Spacer(Modifier.width(8.dp))
                    Text("Analyze & Auto-Create Everything")
                }
            }

            if (visionPlanState is AiTaskState.Error) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = visionPlanState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dangerRed
                )
            }
        }

        // 2. Production Blueprint Output
        if (visionPlanState is AiTaskState.Success) {
            val plan = visionPlanState.data

            // Video Blueprint Card
            GlassHudCard(borderColor = palette.successGreen.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎬 Video Production Blueprint",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(text = plan.detectedStyle, color = palette.glowPrimary)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.earningGold
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.glowPrimary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "SCROLL-STOPPING HOOK (0–3s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.glowPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = plan.hookLine,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "FULL SCENE-BY-SCENE SCRIPT",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = plan.fullScript,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // AudioAI Voiceover Studio Card
            GlassHudCard(borderColor = palette.glowSecondary.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = "AudioAI Voiceover", tint = palette.glowSecondary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "AudioAI Voiceover Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    StatusPill(text = language.shortCode, color = palette.glowSecondary)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Voice Direction: ${plan.voiceStyleNote}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.earningGold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = plan.voiceoverScript,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            voiceController.speak(plan.voiceoverScript, language, companionMode)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak Live")
                        Spacer(Modifier.width(6.dp))
                        Text("Speak Live")
                    }

                    Button(
                        onClick = {
                            if (isPlayingWav) {
                                voiceController.stopAudioPlayback()
                                isPlayingWav = false
                            } else {
                                val existing = generatedWavFile
                                if (existing != null && existing.exists()) {
                                    isPlayingWav = true
                                    voiceController.playAudioFile(existing) { isPlayingWav = false }
                                } else {
                                    scope.launch {
                                        isSynthesizingWav = true
                                        wavStatusMessage = "Synthesizing high-clarity .WAV voiceover..."
                                        voiceController.synthesizeToWavFile(
                                            text = plan.voiceoverScript,
                                            language = language,
                                            mode = companionMode
                                        ).onSuccess { file ->
                                            generatedWavFile = file
                                            wavStatusMessage = "Saved ${file.name} (${file.length() / 1024} KB)"
                                            isPlayingWav = true
                                            voiceController.playAudioFile(file) { isPlayingWav = false }
                                        }.onFailure { err ->
                                            wavStatusMessage = err.localizedMessage ?: "Audio export failed."
                                        }
                                        isSynthesizingWav = false
                                    }
                                }
                            }
                        },
                        enabled = !isSynthesizingWav,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.glowSecondary),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("generate_play_wav_button")
                    ) {
                        if (isSynthesizingWav) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Saving...")
                        } else if (isPlayingWav) {
                            Icon(Icons.Filled.Stop, contentDescription = "Stop Audio")
                            Spacer(Modifier.width(6.dp))
                            Text("Stop .WAV")
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Generate and Play WAV")
                            Spacer(Modifier.width(6.dp))
                            Text(if (generatedWavFile != null) "Play .WAV" else "Build & Play .WAV")
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        val existing = generatedWavFile
                        if (existing != null && existing.exists()) {
                            MediaVisionExtractor.shareFile(
                                context,
                                existing,
                                "audio/wav",
                                "Share AI Voiceover"
                            ).onFailure { err ->
                                wavStatusMessage = err.localizedMessage ?: "Share failed."
                            }
                        } else {
                            scope.launch {
                                isSynthesizingWav = true
                                voiceController.synthesizeToWavFile(
                                    text = plan.voiceoverScript,
                                    language = language,
                                    mode = companionMode
                                ).onSuccess { file ->
                                    generatedWavFile = file
                                    wavStatusMessage = "Ready: ${file.name}"
                                    MediaVisionExtractor.shareFile(
                                        context,
                                        file,
                                        "audio/wav",
                                        "Share AI Voiceover"
                                    ).onFailure { err ->
                                        wavStatusMessage = err.localizedMessage ?: "Share failed."
                                    }
                                }.onFailure { err ->
                                    wavStatusMessage = err.localizedMessage ?: "Audio export failed."
                                }
                                isSynthesizingWav = false
                            }
                        }
                    },
                    enabled = !isSynthesizingWav,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share WAV Voiceover")
                    Spacer(Modifier.width(6.dp))
                    Text("Export / Share .WAV Voiceover")
                }

                if (!wavStatusMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = wavStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onCardMuted
                    )
                }
            }

            // 16:9 AI Thumbnail Studio Card (Strictly Real Image Gen)
            GlassHudCard(borderColor = palette.earningGold.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Image, contentDescription = "AI Thumbnail", tint = palette.earningGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "16:9 AI Thumbnail Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { onGenerateThumbnail(plan.thumbnailPrompt) },
                        enabled = thumbnailState !is AiTaskState.Loading
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Regenerate Thumbnail")
                    }
                }

                Text(
                    text = "Prompt: ${plan.thumbnailPrompt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
                Spacer(Modifier.height(10.dp))

                when (thumbnailState) {
                    is AiTaskState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = palette.earningGold)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Generating crisp 16:9 thumbnail (up to 60s)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.onCardMuted
                                )
                            }
                        }
                    }

                    is AiTaskState.Success -> {
                        Image(
                            bitmap = thumbnailState.data.asImageBitmap(),
                            contentDescription = "Generated 16:9 AI Thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    MediaVisionExtractor.saveThumbnailAndShare(
                                        context,
                                        thumbnailState.data,
                                        plan.title
                                    ).onFailure { err ->
                                        wavStatusMessage = err.localizedMessage ?: "Share unavailable."
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.earningGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("share_thumbnail_button")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share PNG Thumbnail")
                            Spacer(Modifier.width(8.dp))
                            Text("Save / Share 16:9 PNG")
                        }
                    }

                    is AiTaskState.Error -> {
                        Text(
                            text = thumbnailState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.dangerRed
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onGenerateThumbnail(plan.thumbnailPrompt) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Retry Thumbnail Generation")
                        }
                    }

                    AiTaskState.Idle -> {
                        Button(
                            onClick = { onGenerateThumbnail(plan.thumbnailPrompt) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Generate 16:9 Thumbnail")
                        }
                    }
                }
            }

            // SEO + Automation Checklist Card
            GlassHudCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SEO Tags & Execution Steps",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("${plan.title}\n\n${plan.seoTags}"))
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Title and Tags")
                    }
                }
                Text(
                    text = plan.seoTags,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.glowPrimary
                )
                if (plan.automationSteps.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    plan.automationSteps.forEach { step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Step",
                                tint = palette.successGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YoutubeRadarSection(
    language: AppLanguage,
    futureRadarState: AiTaskState<FutureRadarResult>,
    onRunRadar: (String) -> Unit,
    onAutoProduceFromTrend: (FutureSystemTrend) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var queryInput by rememberSaveable {
        mutableStateOf("Futuristic autonomous AI agents, YouTube trends & beyond-ordinary automation")
    }

    val launchRadar = {
        keyboardController?.hide()
        onRunRadar(queryInput)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassHudCard(borderColor = palette.glowPrimary.copy(alpha = 0.55f)) {
            Text(
                text = if (language == AppLanguage.HI) "📡 YouTube & Future Systems Radar" else "📡 Live YouTube & Future Tech Radar",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Uses live Google Search Grounding to find futuristic, beyond-ordinary AI systems trending on YouTube right now—then auto-builds full production with 1 tap.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onCardMuted
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = queryInput,
                onValueChange = { queryInput = it.replace("\n", " ") },
                label = { Text("YouTube & AI Trend Niche") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { launchRadar() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && (ev.key == Key.Enter || ev.key == Key.NumPadEnter)) {
                            launchRadar()
                            true
                        } else false
                    }
                    .testTag("radar_query_input")
            )

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = launchRadar,
                    enabled = futureRadarState !is AiTaskState.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("scan_youtube_radar_button")
                ) {
                    if (futureRadarState is AiTaskState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scanning...")
                    } else {
                        Icon(Icons.Filled.Radar, contentDescription = "Scan Live YouTube")
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Live YouTube")
                    }
                }

                OutlinedButton(
                    onClick = {
                        val encoded = Uri.encode(queryInput.ifBlank { "AI automation future tech" })
                        val ytUrl = "https://www.youtube.com/results?search_query=$encoded"
                        val ytIntent = Intent(Intent.ACTION_VIEW, Uri.parse(ytUrl))
                        runCatching { context.startActivity(ytIntent) }
                            .onFailure { runCatching { uriHandler.openUri(ytUrl) } }
                    },
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("open_youtube_search_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open YouTube")
                    Spacer(Modifier.width(4.dp))
                    Text("YouTube")
                }
            }

            if (futureRadarState is AiTaskState.Error) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = futureRadarState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.dangerRed
                )
            }
        }

        if (futureRadarState is AiTaskState.Success) {
            val result = futureRadarState.data

            if (result.sources.isNotEmpty()) {
                GlassHudCard(borderColor = palette.glowSecondary.copy(alpha = 0.5f)) {
                    Text(
                        text = "🔗 Verified Google Search Sources (${result.sources.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.glowSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    result.sources.forEach { src ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.bgBottom.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, palette.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable {
                                    runCatching { uriHandler.openUri(src.url) }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = src.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.glowPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open source link",
                                    tint = palette.glowPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            result.trends.forEach { trend ->
                GlassHudCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = trend.systemName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = "VIRAL ${trend.viralScore}/100",
                            color = palette.earningGold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = trend.whyBeyondOrdinary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "YouTube Angle: ${trend.youtubeAngle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.glowPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = trend.recommendedAgent, color = palette.successGreen)
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onAutoProduceFromTrend(trend) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.glowPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto Produce Trend")
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Produce Video + Voice + Thumbnail")
                    }
                }
            }
        }
    }
}
