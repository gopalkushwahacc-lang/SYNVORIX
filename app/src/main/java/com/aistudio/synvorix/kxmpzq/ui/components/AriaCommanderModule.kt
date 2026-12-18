package com.aistudio.synvorix.kxmpzq.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.aistudio.synvorix.kxmpzq.R
import com.aistudio.synvorix.kxmpzq.aiworker.AriaChatTurn
import com.aistudio.synvorix.kxmpzq.aiworker.LiveBrowserAction
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun AriaYoutubeCinemaStage(
    narrationLine: String,
    isSpeaking: Boolean,
    voiceEnabled: Boolean,
    wakeWordEnabled: Boolean,
    isListeningNow: Boolean,
    handRaisedActive: Boolean,
    chatInput: String,
    isSendingChat: Boolean,
    chatHistory: List<AriaChatTurn>,
    liveBrowserActions: List<LiveBrowserAction> = emptyList(),
    onChatInputChange: (String) -> Unit,
    onSubmitChat: (String) -> Unit,
    onToggleVoiceOutput: () -> Unit,
    onToggleWakeWord: () -> Unit,
    onPushToTalk: () -> Unit,
    onToggleHandRaised: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val anim = rememberInfiniteTransition(label = "aria_cinema_anim")

    val lipPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 240 else 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aria_cinema_lip"
    )
    val breathPulse by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aria_cinema_breath"
    )
    val holoSweep by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aria_holo_sweep"
    )

    val mouthOpenFactor = if (isSpeaking) {
        (0.4f + 0.6f * abs(sin(lipPhase.toDouble()).toFloat())).coerceIn(0.2f, 1f)
    } else {
        0.05f
    }
    val headScale = if (isSpeaking) 1.0f + 0.02f * abs(sin(lipPhase.toDouble()).toFloat()) else 1.0f + 0.006f * breathPulse
    val headTilt = if (isSpeaking) 1.8f * sin(lipPhase.toDouble() * 0.5).toFloat() else 0.3f * (breathPulse - 0.5f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF07090E),
        border = BorderStroke(
            width = 2.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color(0xFF00E5FF),
                    Color(0xFFFF5722),
                    Color(0xFF9333EA),
                    Color(0xFF00E5FF)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("aria_youtube_cinema_stage")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(Color(0xFF04060A))
            ) {
                RiaTalkingVideoView(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            scaleX = headScale
                            scaleY = headScale
                            rotationZ = headTilt
                        }
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    val ringAlpha = 0.25f + 0.2f * breathPulse
                    drawCircle(
                        color = Color(0xFF00E5FF).copy(alpha = ringAlpha),
                        center = Offset(w * 0.5f, h * 0.35f),
                        radius = (w * 0.28f) * (0.95f + 0.05f * breathPulse),
                        style = Stroke(width = 1.5f)
                    )
                    drawCircle(
                        color = Color(0xFF9333EA).copy(alpha = ringAlpha * 0.8f),
                        center = Offset(w * 0.5f, h * 0.35f),
                        radius = (w * 0.36f) * (0.92f + 0.08f * breathPulse),
                        style = Stroke(width = 1.0f)
                    )

                    if (handRaisedActive) {
                        val holoBoxWidth = w * 0.65f
                        val holoBoxHeight = h * 0.60f
                        val holoLeft = (w - holoBoxWidth) * 0.5f
                        val holoTop = h * 0.18f

                        drawRoundRect(
                            color = Color(0xFF00E5FF).copy(alpha = 0.85f),
                            topLeft = Offset(holoLeft, holoTop),
                            size = Size(holoBoxWidth, holoBoxHeight),
                            cornerRadius = CornerRadius(12f, 12f),
                            style = Stroke(width = 2f)
                        )
                        drawRoundRect(
                            color = Color(0xFF00E5FF).copy(alpha = 0.12f),
                            topLeft = Offset(holoLeft, holoTop),
                            size = Size(holoBoxWidth, holoBoxHeight),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                        val sweepY = holoTop + holoBoxHeight * holoSweep
                        drawLine(
                            color = Color(0xFFFF5722),
                            start = Offset(holoLeft, sweepY),
                            end = Offset(holoLeft + holoBoxWidth, sweepY),
                            strokeWidth = 2.5f
                        )
                    }

                    if (isSpeaking) {
                        val mouthCenter = Offset(w * 0.50f, h * 0.53f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF1744).copy(alpha = 0.35f * mouthOpenFactor),
                                    Color.Transparent
                                ),
                                center = mouthCenter,
                                radius = w * 0.12f
                            ),
                            center = mouthCenter,
                            radius = w * 0.12f
                        )
                        val lipH = 3f + 8f * mouthOpenFactor
                        drawRoundRect(
                            color = Color(0xFFFF1744).copy(alpha = 0.82f),
                            topLeft = Offset(w * 0.46f, h * 0.525f - lipH * 0.5f),
                            size = Size(w * 0.08f, lipH),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                    }
                }

                Surface(
                    color = Color(0xCC0D0D0D),
                    shape = RoundedCornerShape(bottomEnd = 10.dp),
                    modifier = Modifier.align(Alignment.TopStart)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        ) {
                            if (isSpeaking) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF5722))
                                )
                            }
                        }
                        Text(
                            text = if (isSpeaking) "👑 RIA / ARIA • CHIEF (20 WORKERS)" else "👑 RIA / ARIA • COMMANDER",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isSpeaking) Color(0xFFFF5722) else Color(0xFF00E5FF)
                        )
                    }
                }

                Surface(
                    onClick = onToggleHandRaised,
                    color = if (handRaisedActive) Color(0xFF00E5FF) else Color(0xCC11141D),
                    shape = RoundedCornerShape(bottomStart = 10.dp),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("aria_hand_raised_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PanTool,
                            contentDescription = "Hand Raised Hologram Mode",
                            tint = if (handRaisedActive) Color.Black else Color(0xFF00E5FF),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (handRaisedActive) "✋ Hologram Active" else "🖐️ Raise Hand",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (handRaisedActive) Color.Black else Color.White
                        )
                    }
                }

                Surface(
                    color = Color(0xB307090E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF22C55E))
                                    )
                                    Text(
                                        text = "RIA / ARIA • LIVE COMMANDER",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF00E5FF)
                                    )
                                }
                                Text(
                                    text = "\"$narrationLine\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                (0..7).forEach { idx ->
                                    val barH = if (isSpeaking || isListeningNow) {
                                        (4f + 14f * abs(sin(lipPhase.toDouble() + idx * 0.7).toFloat())).dp
                                    } else {
                                        (4.dp + (idx % 3).dp * 3)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(barH)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (isSpeaking) Color(0xFFFF5722) else Color(0xFF00E5FF))
                                    )
                                }
                            }

                            IconButton(
                                onClick = onToggleVoiceOutput,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("live_box_voice_toggle")
                            ) {
                                Icon(
                                    imageVector = if (voiceEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                    contentDescription = "Toggle Ria Voice",
                                    tint = if (voiceEnabled) Color(0xFFFF5722) else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Live Worker Ticker fed directly from AIWorkerNetworkEngine liveBrowserActions
                        val liveTickerItems = remember(liveBrowserActions) {
                            val fromNetwork = liveBrowserActions.map { act ->
                                "${act.actionType}: ${act.liveDetail}"
                            }.filter { it.isNotBlank() }
                            if (fromNetwork.isNotEmpty()) {
                                fromNetwork
                            } else {
                                listOf("⚙️ 20 SYNVORIX AI Workers — 5-Stage Pipeline Ready")
                            }
                        }
                        var tickerIdx by remember(liveTickerItems) { mutableIntStateOf(0) }
                        LaunchedEffect(liveTickerItems) {
                            tickerIdx = 0
                            while (true) {
                                delay(3500L)
                                if (liveTickerItems.isNotEmpty()) {
                                    tickerIdx = (tickerIdx + 1) % liveTickerItems.size
                                }
                            }
                        }
                        Surface(
                            color = Color(0xFF141923),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = liveTickerItems.getOrElse(tickerIdx) { liveTickerItems.first() },
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF22C55E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onToggleWakeWord,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (wakeWordEnabled) Color(0xFF00E5FF) else Color(0xFF171A23),
                            contentColor = if (wakeWordEnabled) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("aria_wake_word_toggle")
                    ) {
                        Icon(
                            imageVector = if (wakeWordEnabled) Icons.Filled.Mic else Icons.Filled.MicOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (wakeWordEnabled) "🎙️ Wake 'Ria/ARIA' ON" else "🎙️ Wake 'Ria/ARIA' OFF",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onPushToTalk,
                        border = BorderStroke(1.dp, if (isListeningNow) palette.successGreen else Color(0xFFFF5722)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("aria_push_to_talk_btn")
                    ) {
                        Text(
                            text = if (isListeningNow) "🔴 Listening..." else "🗣️ Talk to Ria",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isListeningNow) palette.successGreen else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "Ria, what are you doing?",
                        "Worker 1 start YouTube",
                        "Worker 2 start Fiverr",
                        "Fix errors now",
                        "Run Auto-QA check"
                    ).forEach { quickCmd ->
                        Surface(
                            onClick = { onSubmitChat(quickCmd) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF141822),
                            border = BorderStroke(1.dp, Color(0xFF282F40)),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = quickCmd,
                                    fontSize = 11.sp,
                                    color = Color(0xFFE0E0E0),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = onChatInputChange,
                        placeholder = { Text("Talk directly to Ria / ARIA...", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (chatInput.isNotBlank() && !isSendingChat) onSubmitChat(chatInput)
                        }),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("aria_chat_input")
                    )
                    Button(
                        onClick = { if (chatInput.isNotBlank() && !isSendingChat) onSubmitChat(chatInput) },
                        enabled = chatInput.isNotBlank() && !isSendingChat,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("aria_chat_send_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = chatHistory.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF04060A))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        chatHistory.takeLast(2).forEach { turn ->
                            val isAria = turn.speaker == "ARIA" || turn.speaker == "RIA"
                            Text(
                                text = "${if (turn.speaker == "ARIA") "Ria" else turn.speaker}: ${turn.message}",
                                fontSize = 11.sp,
                                color = if (isAria) Color(0xFF00E5FF) else Color(0xFFE2E8F0),
                                fontWeight = if (isAria) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Media3 ExoPlayer looping video stage for Ria (`res/raw/ria_video.mp4` or `res/raw/ria_talk.mp4`).
 * When no MP4 asset is bundled yet, cleanly displays the studio visual with an honest Hindi banner.
 */
@OptIn(UnstableApi::class)
@Composable
fun RiaTalkingVideoView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rawId = remember(context) {
        val primary = context.resources.getIdentifier("ria_video", "raw", context.packageName)
        if (primary != 0) primary else context.resources.getIdentifier("ria_talk", "raw", context.packageName)
    }

    if (rawId != 0) {
        val videoUri = remember(rawId) {
            Uri.parse("android.resource://${context.packageName}/$rawId")
        }
        val exoPlayer = remember(videoUri) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(videoUri))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                playWhenReady = true
                prepare()
            }
        }
        DisposableEffect(exoPlayer) {
            onDispose {
                exoPlayer.release()
            }
        }
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    player = exoPlayer
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) view.player = exoPlayer
            },
            modifier = modifier
        )
    } else {
        Box(modifier = modifier) {
            Image(
                painter = painterResource(id = R.drawable.img_aria_cinema_stage),
                contentDescription = "Ria Studio Visual",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                color = Color(0xB8090D16),
                border = BorderStroke(1.dp, Color(0x6600E5FF)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp, start = 10.dp, end = 10.dp)
            ) {
                Text(
                    text = "🎬 res/raw/ria_video.mp4 जोड़ें — अभी विज़ुअल स्टूडियो मोड सक्रिय है",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFE2E8F0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun LiveBrowserActivityPanel(
    actions: List<LiveBrowserAction>,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val lead = actions.firstOrNull()
    val leadText = lead?.liveDetail ?: "Worker 1 is preparing YouTube Studio publishing workflow..."

    var typedCount by remember(leadText) { mutableIntStateOf(0) }
    LaunchedEffect(leadText) {
        typedCount = 0
        while (typedCount < leadText.length) {
            delay(28L)
            typedCount += 1
        }
    }
    val visibleLead = leadText.take(typedCount.coerceIn(0, leadText.length))

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xCC0A0D13),
        border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = "Live Browser & Task Tracking",
                        tint = Color(0xFF00E5FF),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "🖥️ LIVE BROWSER & TASK TRACKING",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF00E5FF)
                    )
                }
                if (lead != null) {
                    Surface(
                        color = Color(0xFF1A222E),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = lead.targetUrlOrApp,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.successGreen,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                color = Color(0xFF06080C),
                border = BorderStroke(1.dp, Color(0xFF232B38)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "> $visibleLead▌",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.successGreen,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                actions.drop(1).take(4).forEach { act ->
                    val badgeColor = when {
                        act.isErrorFixing -> palette.earningGold
                        act.actionType == "BROWSER" -> Color(0xFF00E5FF)
                        act.actionType == "TYPING" -> palette.successGreen
                        act.actionType == "QA GATE" -> Color(0xFFFF5722)
                        else -> Color(0xFFA855F7)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = badgeColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = act.actionType,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = act.liveDetail,
                            fontSize = 10.sp,
                            color = Color(0xFFD1D5DB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
