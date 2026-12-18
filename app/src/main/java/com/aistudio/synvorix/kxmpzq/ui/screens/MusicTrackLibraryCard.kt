package com.aistudio.synvorix.kxmpzq.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.aistudio.synvorix.kxmpzq.media.MusicPlaybackState
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import com.aistudio.synvorix.kxmpzq.model.MusicTrackProject
import com.aistudio.synvorix.kxmpzq.ui.components.GlassHudCard
import com.aistudio.synvorix.kxmpzq.ui.components.StatusPill
import com.aistudio.synvorix.kxmpzq.ui.components.formatSecondsToMmSs
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MusicTrackLibraryCard(
    track: MusicTrackProject,
    playbackState: MusicPlaybackState,
    activeUploadKey: String?,
    uploadProgressPct: Int? = null,
    onTogglePlayAudio: (MusicTrackProject, String) -> Unit,
    onRenderVersion: (MusicTrackProject, MusicCreationMode) -> Unit,
    onUploadVersion: (MusicTrackProject, MusicCreationMode) -> Unit,
    onDeleteTrack: (MusicTrackProject) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var showDetails by remember { mutableStateOf(false) }

    val isThisTrackActive = playbackState.activeTrackId == track.id
    val isPlayingThis = isThisTrackActive && playbackState.isPlaying
    val currentSec = if (isThisTrackActive) playbackState.positionMs / 1000.0 else -1.0
    val isDuckingNow = isPlayingThis && track.djCueStartTimesSec.indices.any { idx ->
        val s = track.djCueStartTimesSec.getOrElse(idx) { -1.0 }
        val e = track.djCueEndTimesSec.getOrElse(idx) { -1.0 }
        currentSec in s..e
    }
    val isBeatDropMoment = isPlayingThis && track.djCueEndTimesSec.any { dropSec ->
        currentSec in dropSec..(dropSec + 1.4)
    }

    val thumbImage by produceState<ImageBitmap?>(initialValue = null, track.thumbnailPath) {
        value = if (track.thumbnailPath.isNotBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(track.thumbnailPath)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                }.getOrNull()
            }
        } else null
    }

    GlassHudCard(borderColor = if (isPlayingThis) palette.glowPrimary else palette.cardBorder) {
        if (thumbImage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                Image(
                    bitmap = thumbImage!!,
                    contentDescription = "${track.title} 16:9 Thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(androidx.compose.ui.graphics.Color(0xA830061C))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "www.prayag.com",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${track.category.emoji} ${track.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${track.language.displayName} • ${track.category.displayName} • ${track.bpm} BPM • ${formatSecondsToMmSs(track.durationSec)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.glowPrimary
                )
            }
            StatusPill(
                text = if (track.copyrightVerified) "SAFE ✓" else "CHECK",
                color = palette.successGreen
            )
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Voice: ${track.voiceProviderUsed}",
            style = MaterialTheme.typography.bodySmall,
            color = palette.onCardMuted
        )
        if (track.bestTimeLabel.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            StatusPill(
                text = "⏰ Best Upload: ${ApexDateTimeUtils.normalizeTo12HourLabel(track.bestTimeLabel)}",
                color = palette.earningGold
            )
        }

        if (isThisTrackActive) {
            Spacer(Modifier.height(8.dp))
            val progress = (playbackState.positionMs.toFloat() / playbackState.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
                color = if (isDuckingNow) palette.earningGold else palette.glowPrimary
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatSecondsToMmSs(playbackState.positionMs / 1000)} / ${formatSecondsToMmSs(playbackState.durationMs / 1000)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onCardMuted
                )
                if (isDuckingNow) {
                    Text(
                        text = "🔊 AUDIO DUCKING ACTIVE (Music 20%, DJ Speaking)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.earningGold,
                        fontWeight = FontWeight.Bold
                    )
                } else if (isBeatDropMoment) {
                    Text(
                        text = "🔥 BEAT DROP! (Music 100%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.successGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        // Audio playback + Lyrics/SEO + Delete row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { onTogglePlayAudio(track, track.audioFilePath) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("play_music_${track.id}")
            ) {
                Icon(
                    imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlayingThis) "Pause" else "Play"
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isPlayingThis) "Pause" else "Play Audio")
            }

            OutlinedButton(
                onClick = { showDetails = !showDetails },
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Filled.Lyrics, contentDescription = "Lyrics & SEO", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (showDetails) "Hide" else "SEO & Lyrics")
            }

            IconButton(
                onClick = { onDeleteTrack(track) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Track", tint = palette.dangerRed)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Dual Simple Song MP4 + DJ Remix MP4 Upload / Share / Render Controls
        VersionMp4Row(
            label = "Simple Song MP4",
            videoPath = track.simpleVideoPath,
            audioPath = track.simpleAudioPath,
            youtubeUrl = track.simpleYoutubeUrl,
            isBusy = activeUploadKey == "${track.id}_${MusicCreationMode.SIMPLE.name}",
            uploadProgressPct = uploadProgressPct,
            anyBusy = activeUploadKey != null,
            onPlayAudio = { onTogglePlayAudio(track, track.simpleAudioPath) },
            onRenderMp4 = { onRenderVersion(track, MusicCreationMode.SIMPLE) },
            onUploadYouTube = { onUploadVersion(track, MusicCreationMode.SIMPLE) },
            onShareMp4 = { path ->
                runCatching {
                    val f = File(path)
                    if (f.exists()) {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "${track.title} [Simple]")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Simple Song Video"))
                    }
                }
            }
        )

        Spacer(Modifier.height(8.dp))

        VersionMp4Row(
            label = "DJ Remix MP4",
            videoPath = track.remixVideoPath,
            audioPath = track.remixAudioPath,
            youtubeUrl = track.remixYoutubeUrl,
            isBusy = activeUploadKey == "${track.id}_${MusicCreationMode.DJ_REMIX.name}",
            uploadProgressPct = uploadProgressPct,
            anyBusy = activeUploadKey != null,
            onPlayAudio = { onTogglePlayAudio(track, track.remixAudioPath) },
            onRenderMp4 = { onRenderVersion(track, MusicCreationMode.DJ_REMIX) },
            onUploadYouTube = { onUploadVersion(track, MusicCreationMode.DJ_REMIX) },
            onShareMp4 = { path ->
                runCatching {
                    val f = File(path)
                    if (f.exists()) {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "${track.title} [DJ Remix]")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share DJ Remix Video"))
                    }
                }
            }
        )

        AnimatedVisibility(visible = showDetails) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                if (track.seoTitle.isNotBlank() || track.seoTags.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.cardSurface.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Auto YouTube SEO:", style = MaterialTheme.typography.labelLarge, color = palette.glowPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Title: ${track.seoTitle}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            if (track.seoDescription.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text("Desc: ${track.seoDescription}", style = MaterialTheme.typography.bodySmall, color = palette.onCardMuted)
                            }
                            if (track.seoTags.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text("Tags: ${track.seoTags}", style = MaterialTheme.typography.labelSmall, color = palette.earningGold)
                            }
                            TextButton(
                                onClick = {
                                    val seoPack = "Title: ${track.seoTitle}\n\nDescription:\n${track.seoDescription}\n\nTags:\n${track.seoTags}"
                                    clipboard.setText(AnnotatedString(seoPack))
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy YouTube SEO Pack")
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                if (track.djScript.isNotBlank()) {
                    Text(
                        text = "DJ Remix Drops & Audio Ducking Cues:",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.earningGold
                    )
                    Text(
                        text = track.djScript,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                }

                Text(
                    text = "Original AI Lyrics (${track.language.displayName}):",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.glowPrimary
                )
                Text(
                    text = track.lyrics,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString("${track.title}\n\n${track.lyrics}"))
                        }
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Lyrics")
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionMp4Row(
    label: String,
    videoPath: String,
    audioPath: String,
    youtubeUrl: String,
    isBusy: Boolean,
    uploadProgressPct: Int? = null,
    anyBusy: Boolean,
    onPlayAudio: () -> Unit,
    onRenderMp4: () -> Unit,
    onUploadYouTube: () -> Unit,
    onShareMp4: (String) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val hasVideo by produceState(initialValue = false, videoPath) {
        value = videoPath.isNotBlank() && withContext(Dispatchers.IO) { File(videoPath).exists() }
    }
    val hasAudio by produceState(initialValue = false, audioPath) {
        value = audioPath.isNotBlank() && withContext(Dispatchers.IO) { File(audioPath).exists() }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.cardSurface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (youtubeUrl.isNotBlank()) palette.successGreen.copy(alpha = 0.55f) else palette.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VideoFile, contentDescription = label, tint = palette.glowPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
                if (youtubeUrl.isNotBlank()) {
                    StatusPill(text = "UPLOADED ✓", color = palette.successGreen)
                } else if (hasVideo) {
                    StatusPill(text = "MP4 SAVED", color = palette.earningGold)
                } else {
                    StatusPill(text = "NOT RENDERED", color = palette.onCardMuted)
                }
            }

            if (youtubeUrl.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "YouTube: $youtubeUrl",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.successGreen
                )
            }

            if (isBusy && uploadProgressPct != null) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (uploadProgressPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.glowPrimary
                )
                Text(
                    text = "Uploading to YouTube: $uploadProgressPct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.glowPrimary
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!hasVideo) {
                    OutlinedButton(
                        onClick = onRenderMp4,
                        enabled = !anyBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                            Text("Rendering MP4...")
                        } else {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Render $label")
                        }
                    }
                } else {
                    if (hasAudio) {
                        IconButton(
                            onClick = onPlayAudio,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play $label audio", tint = palette.glowPrimary)
                        }
                    }
                    Button(
                        onClick = onUploadYouTube,
                        enabled = !anyBusy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (uploadProgressPct != null) "Uploading $uploadProgressPct%" else "Uploading...")
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (youtubeUrl.isNotBlank()) "Re-Upload YT" else "Upload to YouTube")
                        }
                    }
                    IconButton(
                        onClick = { onShareMp4(videoPath) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share $label", tint = palette.earningGold)
                    }
                }
            }
        }
    }
}
