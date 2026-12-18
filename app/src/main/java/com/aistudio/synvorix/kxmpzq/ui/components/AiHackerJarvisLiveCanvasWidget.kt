package com.aistudio.synvorix.kxmpzq.ui.components

import android.content.Context
import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class AiScannerScene(
    val modeIndex: Int,
    val scanSequenceId: Int,
    val title: String,
    val qualityTag: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val variationSeed: Int
)

/**
 * Non-repeating 2-second AI visual scanner deck.
 * Ensures every played scan mode is removed from the active queue before reshuffling
 * with a fresh procedural variationSeed so the user never sees an identical scan repeat.
 */
object AiScannerDeckManager {
    private const val PREF_NAME = "alex_ai_scanner_deck"
    private const val KEY_QUEUE_PREFIX = "queue_"
    private const val KEY_SEQ_PREFIX = "seq_"

    private val SCENE_SPECS = listOf(
        Triple("360° LIDAR MATRIX SWEEP", "4K UHD SCAN", Color(0xFF00E5FF) to Color(0xFF00FFA3)),
        Triple("NEURAL SYNAPSE MESH", "DEEP AI NET", Color(0xFF38BDF8) to Color(0xFFA855F7)),
        Triple("QUANTUM ORBITAL CORE", "GYRO HOLO", Color(0xFFFFD700) to Color(0xFF00E5FF)),
        Triple("HEXAGONAL BIO-SHIELD", "CYBER HONEYCOMB", Color(0xFF22C55E) to Color(0xFF14B8A6)),
        Triple("DEEP SONAR PULSE RADAR", "360° ECHO LOCK", Color(0xFF06B6D4) to Color(0xFF3B82F6)),
        Triple("LASER HORIZON GRID", "HYPER VECTOR", Color(0xFFEC4899) to Color(0xFF00FFFF)),
        Triple("SPECTRAL FFT ANALYZER", "HD WAVEFORM", Color(0xFFFF5722) to Color(0xFFFFC107)),
        Triple("HOLOGRAM VOXEL CUBE", "3D WIREFRAME", Color(0xFF00E5FF) to Color(0xFFF472B6)),
        Triple("SATELLITE GEO-LOCK", "ORBITAL TARGET", Color(0xFF10B981) to Color(0xFFF59E0B)),
        Triple("DNA HELIX BIOMETRIC", "STRAND SCAN", Color(0xFF8B5CF6) to Color(0xFF22D3EE)),
        Triple("THERMAL VECTOR RIBBON", "MULTI-BAND IR", Color(0xFFEF4444) to Color(0xFFFBBF24)),
        Triple("WARP TUNNEL TELEMETRY", "HYPERDRIVE 60FPS", Color(0xFFE2E8F0) to Color(0xFF38BDF8)),
        Triple("CIRCUIT TRACE BUS", "SILICON MATRIX", Color(0xFF00FF66) to Color(0xFF0EA5E9)),
        Triple("GRAVITATIONAL WAVEFRONT", "RING HARMONIC", Color(0xFF6366F1) to Color(0xFFFFD700)),
        Triple("LATTICE PRISM GEOMETRY", "CRYSTAL OPTIC", Color(0xFFF97316) to Color(0xFFE879F9)),
        Triple("OPTIC IRIS APERTURE", "VISION AI FOCUS", Color(0xFF22D3EE) to Color(0xFFFFFFFF)),
        Triple("10-WORKER MESH ORBIT", "SWARM TELEMETRY", Color(0xFF22C55E) to Color(0xFFFF5722)),
        Triple("TACTICAL CROSSHAIR LOCK", "PRECISION SCAN", Color(0xFFFF5252) to Color(0xFF00E5FF)),
        Triple("HARMONIC LISSAJOUS", "PHASE OSCILLATOR", Color(0xFF34D399) to Color(0xFF60A5FA)),
        Triple("CHRONO SPIRAL VORTEX", "FIBONACCI FLOW", Color(0xFFFBBF24) to Color(0xFFC084FC)),
        Triple("FIBER-OPTIC DATA STREAM", "10GBPS PULSE", Color(0xFF00FFFF) to Color(0xFF2563EB)),
        Triple("PLASMA HORIZON WAVE", "ENERGY SPECTRUM", Color(0xFFF43F5E) to Color(0xFFFF9800)),
        Triple("ISOMETRIC DEPTH MESH", "TERRAIN LIDAR", Color(0xFF2DD4BF) to Color(0xFFF8FAFC)),
        Triple("LEDGER VERIFICATION BEAM", "CRYPTO AUDIT", Color(0xFFFFD700) to Color(0xFF22C55E))
    )

    val TOTAL_MODES: Int get() = SCENE_SPECS.size

    @Synchronized
    fun nextScene(context: Context?, channelKey: String, initialOffset: Int = 0): AiScannerScene {
        val prefs = context?.applicationContext?.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val seqKey = "$KEY_SEQ_PREFIX$channelKey"
        val queueKey = "$KEY_QUEUE_PREFIX$channelKey"

        val nextSeq = (prefs?.getInt(seqKey, 0) ?: 0) + 1
        val savedRaw = prefs?.getString(queueKey, null).orEmpty()
        val parsedQueue = savedRaw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in SCENE_SPECS.indices }
            .toMutableList()

        if (parsedQueue.isEmpty()) {
            val all = SCENE_SPECS.indices.toMutableList()
            val rnd = Random(System.nanoTime() + initialOffset * 7919L + nextSeq * 31L)
            all.shuffle(rnd)
            if (initialOffset != 0 && all.size > 1) {
                val shift = (initialOffset % all.size + all.size) % all.size
                repeat(shift) {
                    val first = all.removeAt(0)
                    all.add(first)
                }
            }
            parsedQueue.addAll(all)
        }

        val chosenIdx = parsedQueue.removeAt(0)
        prefs?.edit()
            ?.putInt(seqKey, nextSeq)
            ?.putString(queueKey, parsedQueue.joinToString(","))
            ?.apply()

        return buildScene(
            modeIndex = chosenIdx,
            sequenceId = nextSeq,
            variationSeed = nextSeq * 97 + chosenIdx * 13 + initialOffset
        )
    }

    fun buildScene(modeIndex: Int, sequenceId: Int, variationSeed: Int): AiScannerScene {
        val safeIdx = ((modeIndex % SCENE_SPECS.size) + SCENE_SPECS.size) % SCENE_SPECS.size
        val spec = SCENE_SPECS[safeIdx]
        return AiScannerScene(
            modeIndex = safeIdx,
            scanSequenceId = sequenceId,
            title = spec.first,
            qualityTag = spec.second,
            primaryColor = spec.third.first,
            secondaryColor = spec.third.second,
            variationSeed = variationSeed
        )
    }
}

@Composable
fun rememberNonRepeatingAiScene(
    channelKey: String,
    intervalMs: Long = 2000L,
    initialOffset: Int = 0
): AiScannerScene {
    val context = LocalContext.current
    var scene by remember(channelKey) {
        mutableStateOf(AiScannerDeckManager.nextScene(context, channelKey, initialOffset))
    }
    LaunchedEffect(channelKey, intervalMs) {
        while (true) {
            delay(intervalMs)
            scene = AiScannerDeckManager.nextScene(context, channelKey, initialOffset)
        }
    }
    return scene
}

/**
 * Upgraded 2-Minute AI Control Room Studio Backdrop (switches every 120,000ms silently).
 * Automatically shuffles through unique high-quality studio scenes (no immediate repetition),
 * with smooth crossfade and live holographic telemetry HUD.
 */
@OptIn(UnstableApi::class)
@Composable
fun ControlRoom5MinBackdrop(
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false,
    intervalMs: Long = 120_000L
) {
    val context = LocalContext.current
    val sceneDrawables = remember {
        listOf(
            R.drawable.img_studio_ctrl_room_1,
            R.drawable.img_studio_ctrl_room_2,
            R.drawable.img_studio_ctrl_room_3,
            R.drawable.img_studio_ctrl_room_4,
            R.drawable.img_studio_ctrl_room_5
        )
    }

    // Shuffled sequence state to ensure no scene repeats until full cycle completes
    var shuffledIndices by remember { mutableStateOf(sceneDrawables.indices.shuffled()) }
    var currentQueuePos by remember { mutableIntStateOf(0) }
    var sceneIndex by remember { mutableIntStateOf(shuffledIndices[0]) }

    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            currentQueuePos++
            if (currentQueuePos >= shuffledIndices.size) {
                shuffledIndices = sceneDrawables.indices.shuffled()
                currentQueuePos = 0
            }
            sceneIndex = shuffledIndices[currentQueuePos]
        }
    }

    val transition = rememberInfiniteTransition(label = "ctrl_room_2min_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 2400 else 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ctrl_room_phase"
    )
    val studioBeat by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 380 else 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ctrl_room_beat"
    )

    Box(modifier = modifier) {
        AnimatedContent(
            targetState = sceneIndex,
            transitionSpec = {
                fadeIn(tween(1200)) togetherWith fadeOut(tween(1200))
            },
            label = "ctrl_room_crossfade"
        ) { activeIdx ->
            val rawVideoId = remember(activeIdx, context) {
                context.resources.getIdentifier("studio_scene_${activeIdx + 1}", "raw", context.packageName)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                if (rawVideoId != 0) {
                    val uri = remember(rawVideoId) {
                        Uri.parse("android.resource://${context.packageName}/$rawVideoId")
                    }
                    val player = remember(uri) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(uri))
                            repeatMode = Player.REPEAT_MODE_ALL
                            volume = 0f
                            playWhenReady = true
                            prepare()
                        }
                    }
                    DisposableEffect(player) {
                        onDispose { player.release() }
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
                                this.player = player
                            }
                        },
                        update = { view ->
                            if (view.player !== player) view.player = player
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = sceneDrawables[activeIdx]),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Live animated holographic HUD telemetry + voice-synced cyber studio aura
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scanY = ((sin(phase.toDouble()) * 0.5 + 0.5) * size.height).toFloat()
                    drawLine(
                        color = Color(0xFF00E5FF).copy(alpha = 0.32f),
                        start = Offset(0f, scanY),
                        end = Offset(size.width, scanY),
                        strokeWidth = 2.2f
                    )
                    val pulseBoost = if (isSpeaking) 0.25f * studioBeat else 0.10f * studioBeat
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF00E5FF).copy(alpha = 0.16f + pulseBoost),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.15f, size.height * 0.20f),
                            radius = size.width * 0.55f
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.20f),
                        radius = size.width * 0.55f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFF5722).copy(alpha = 0.14f + pulseBoost * 0.85f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.18f),
                            radius = size.width * 0.52f
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.18f),
                        radius = size.width * 0.52f
                    )
                }
            }
        }
        // Dark obsidian veil keeps foreground controls, text, and worker cards sharp & high-contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xC8070A12),
                            Color(0xBC070A12),
                            Color(0xDE070A12)
                        )
                    )
                )
        )
    }
}

/**
 * Legacy helper retained for compatibility; delegates to 5-minute ControlRoom5MinBackdrop.
 */
@Composable
fun AiScanner2MinBackdrop(
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false,
    onSceneChanged: (AiScannerScene) -> Unit = {}
) {
    ControlRoom5MinBackdrop(
        modifier = modifier,
        isSpeaking = isSpeaking
    )
}

/**
 * Full-bleed video-like AI scanning backdrop for the Top Hero Balance Card
 * (behind EMPIRE ACTIVE + SynvorixCoreOrb + Real Verified Balance).
 */
@Composable
fun AiScannerHeroBackdrop(
    modifier: Modifier = Modifier
) {
    val scene = rememberNonRepeatingAiScene(
        channelKey = "hero_backdrop",
        intervalMs = 2000L,
        initialOffset = 0
    )
    val transition = rememberInfiniteTransition(label = "hero_scanner_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_scanner_phase"
    )

    Box(modifier = modifier) {
        AnimatedContent(
            targetState = scene,
            transitionSpec = {
                fadeIn(tween(350)) togetherWith fadeOut(tween(350))
            },
            label = "hero_scene_swap"
        ) { activeScene ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAiScannerScene(activeScene, phase)
            }
        }
        // Subtle readability scrim so text & orb pop cleanly over bright scan beams
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xBB070B14),
                            Color(0x99070B14),
                            Color(0xBB070B14)
                        )
                    )
                )
        )
    }
}

/**
 * Big Video-Like Live AI Scanner Showcase (middle card below Hero balance):
 * - Changes every 2 seconds across 24 distinct non-repeating AI scanning qualities.
 * - Shows ONLY real verified earnings (₹0.00 until actual payouts arrive — zero fake numbers).
 */
@Composable
fun AiHackerJarvisLiveCanvasWidget(
    modifier: Modifier = Modifier,
    verifiedEarningsInr: Double = 0.0
) {
    val palette = LocalSynvorixPalette.current
    val scene = rememberNonRepeatingAiScene(
        channelKey = "main_scanner",
        intervalMs = 2000L,
        initialOffset = 7
    )
    val transition = rememberInfiniteTransition(label = "ai_video_anim")
    val pulsePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ai_video_phase"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF0070B14),
        border = BorderStroke(
            1.5.dp,
            Brush.linearGradient(
                listOf(scene.primaryColor, scene.secondaryColor, palette.glowPrimary)
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = scene,
                transitionSpec = {
                    fadeIn(tween(320)) togetherWith fadeOut(tween(320))
                },
                label = "main_scene_swap"
            ) { activeScene ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawAiScannerScene(activeScene, pulsePhase)
                }
            }

            // Readability overlay gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x66050810),
                                Color(0x33050810),
                                Color(0xCC050810)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xAA050A14),
                        border = BorderStroke(1.dp, scene.primaryColor.copy(alpha = 0.75f)),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = scene.primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "SCAN #${scene.scanSequenceId.toString().padStart(3, '0')} • ${scene.qualityTag}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = scene.primaryColor,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Surface(
                        color = Color(0xAA050A14),
                        border = BorderStroke(1.dp, scene.secondaryColor.copy(alpha = 0.65f)),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "2s UNIQUE STREAM",
                            color = scene.secondaryColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = scene.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "▶ VERIFIED EARNINGS: ${formatInr(verifiedEarningsInr)} (REAL PAYOUTS ONLY)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (verifiedEarningsInr > 0.0) palette.successGreen else scene.secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawAiScannerScene(scene: AiScannerScene, phase: Float) {
    if (size.minDimension <= 1f) return
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val c1 = scene.primaryColor
    val c2 = scene.secondaryColor
    val seedOffset = (scene.variationSeed % 360) * (PI / 180.0)
    val t = phase.toDouble()

    // Base deep atmospheric glow
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(c1.copy(alpha = 0.24f), Color(0xFF04070F)),
            center = center,
            radius = w * 0.7f
        )
    )

    when (scene.modeIndex % 8) {
        0 -> {
            // Big Radar / Lidar 360 Sweep + Multi-Ring Target Blips
            val maxR = minOf(w, h) * 0.46f
            for (r in 1..4) {
                drawCircle(
                    color = c1.copy(alpha = 0.22f + r * 0.08f),
                    radius = maxR * (r / 4f),
                    center = center,
                    style = Stroke(width = 1.6f)
                )
            }
            val sweepAngle = t * 1.5 + seedOffset
            for (trail in 0..10) {
                val ang = sweepAngle - trail * 0.09
                val alpha = (1f - trail / 11f) * 0.85f
                drawLine(
                    color = c1.copy(alpha = alpha),
                    start = center,
                    end = Offset(
                        center.x + (maxR * cos(ang)).toFloat(),
                        center.y + (maxR * sin(ang)).toFloat()
                    ),
                    strokeWidth = if (trail == 0) 3.5f else 2f
                )
            }
            for (b in 0..6) {
                val bAng = b * (2 * PI / 7.0) + seedOffset
                val bRad = maxR * (0.35f + ((b * 37 + scene.variationSeed) % 55) / 100f)
                drawCircle(
                    color = c2.copy(alpha = (0.4f + 0.6f * sin(t * 2 + b)).toFloat().coerceIn(0.2f, 1f)),
                    radius = 5.5f,
                    center = Offset(
                        center.x + (bRad * cos(bAng)).toFloat(),
                        center.y + (bRad * sin(bAng)).toFloat()
                    )
                )
            }
        }

        1 -> {
            // Neural Synapse Network / Swarm Mesh
            val nodeCount = 12
            val pts = (0 until nodeCount).map { i ->
                val ang = i * (2 * PI / nodeCount) + t * 0.35 + seedOffset
                val rx = w * (0.28f + 0.14f * sin(t + i).toFloat())
                val ry = h * (0.28f + 0.14f * cos(t * 1.2 + i).toFloat())
                Offset(
                    center.x + (rx * cos(ang)).toFloat(),
                    center.y + (ry * sin(ang)).toFloat()
                )
            }
            pts.forEachIndexed { idx, p1 ->
                val p2 = pts[(idx + 3) % pts.size]
                val p3 = pts[(idx + 5) % pts.size]
                drawLine(c1.copy(alpha = 0.45f), p1, p2, strokeWidth = 1.8f)
                drawLine(c2.copy(alpha = 0.35f), p1, p3, strokeWidth = 1.4f)
                drawLine(c1.copy(alpha = 0.28f), center, p1, strokeWidth = 1.2f)
                drawCircle(Color.White.copy(alpha = 0.9f), radius = 4.5f, center = p1)
            }
            drawCircle(c2.copy(alpha = 0.85f), radius = 12f + 4f * sin(phase), center = center)
        }

        2 -> {
            // Big Vertical & Horizontal Cyber Laser Sweep + Perspective Grid
            val cols = 12
            for (i in 0..cols) {
                val x = i * (w / cols)
                drawLine(c1.copy(alpha = 0.22f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)
            }
            val rows = 7
            for (j in 0..rows) {
                val y = j * (h / rows)
                drawLine(c2.copy(alpha = 0.20f), Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
            }
            val scanX = ((sin(t + seedOffset) * 0.5 + 0.5) * w).toFloat()
            val scanY = ((cos(t * 1.3 + seedOffset) * 0.5 + 0.5) * h).toFloat()
            drawLine(c1.copy(alpha = 0.9f), Offset(scanX, 0f), Offset(scanX, h), strokeWidth = 3.5f)
            drawLine(c2.copy(alpha = 0.85f), Offset(0f, scanY), Offset(w, scanY), strokeWidth = 3.0f)
            drawCircle(Color.White, radius = 7f, center = Offset(scanX, scanY))
        }

        3 -> {
            // Spectral Equalizer + Dual Harmonic Waves
            val bars = 26
            val barW = w / bars
            for (i in 0 until bars) {
                val norm = 0.25f + 0.7f * ((sin(t * 2.5 + i * 0.55 + seedOffset) * 0.5 + 0.5).toFloat())
                val bh = h * 0.62f * norm
                drawRoundRect(
                    color = if (i % 2 == 0) c1.copy(alpha = 0.65f) else c2.copy(alpha = 0.55f),
                    topLeft = Offset(i * barW + 2f, h - bh),
                    size = Size((barW - 4f).coerceAtLeast(2f), bh),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            val wave = Path()
            for (i in 0..36) {
                val x = i * (w / 36f)
                val y = center.y + (sin(t * 2.2 + i * 0.35 + seedOffset) * h * 0.26f).toFloat()
                if (i == 0) wave.moveTo(x, y) else wave.lineTo(x, y)
            }
            drawPath(wave, color = Color.White.copy(alpha = 0.85f), style = Stroke(2.6f, cap = StrokeCap.Round))
        }

        4 -> {
            // Rotating 3D Hologram Polygons & Concentric Shockwaves
            for (ring in 1..4) {
                val radiusProgress = ((phase / (2f * PI.toFloat())) + ring * 0.25f) % 1f
                val r = minOf(w, h) * 0.52f * radiusProgress
                drawCircle(
                    color = c1.copy(alpha = (1f - radiusProgress) * 0.75f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 2.6f)
                )
            }
            val sides = 6 + (scene.modeIndex % 3)
            val polyPath = Path()
            val polyR = minOf(w, h) * 0.36f
            for (k in 0..sides) {
                val ang = k * (2 * PI / sides) + t + seedOffset
                val px = center.x + (polyR * cos(ang)).toFloat()
                val py = center.y + (polyR * sin(ang)).toFloat()
                if (k == 0) polyPath.moveTo(px, py) else polyPath.lineTo(px, py)
            }
            drawPath(polyPath, color = c2.copy(alpha = 0.88f), style = Stroke(width = 2.8f))
        }

        5 -> {
            // High-Speed Matrix / Fiber-Optic Digital Rain
            val cols = 22
            for (c in 0 until cols) {
                val x = (c + 0.5f) * (w / cols)
                val speed = 1.0 + (c % 4) * 0.35
                val y = (((t * speed * 0.6 + c * 0.37 + seedOffset) % 1.0) * (h + 40f)).toFloat() - 20f
                val len = 24f + (c % 3) * 14f
                drawLine(
                    color = (if (c % 2 == 0) c1 else c2).copy(alpha = 0.78f),
                    start = Offset(x, y - len),
                    end = Offset(x, y),
                    strokeWidth = 3.0f,
                    cap = StrokeCap.Round
                )
                drawCircle(Color.White.copy(alpha = 0.9f), radius = 2.5f, center = Offset(x, y))
            }
        }

        6 -> {
            // DNA Double-Helix / Lissajous Biometric Scanner
            val steps = 32
            for (i in 0 until steps) {
                val x = (i + 0.5f) * (w / steps)
                val y1 = center.y + (sin(t * 2.0 + i * 0.32 + seedOffset) * h * 0.32f).toFloat()
                val y2 = center.y + (sin(t * 2.0 + i * 0.32 + seedOffset + PI) * h * 0.32f).toFloat()
                drawLine(Color.White.copy(alpha = 0.28f), Offset(x, y1), Offset(x, y2), strokeWidth = 1.5f)
                drawCircle(c1.copy(alpha = 0.9f), radius = 4.2f, center = Offset(x, y1))
                drawCircle(c2.copy(alpha = 0.9f), radius = 4.2f, center = Offset(x, y2))
            }
        }

        else -> {
            // Warp Tunnel Starfield + Tactical Target Crosshairs
            val rays = 20
            for (i in 0 until rays) {
                val ang = i * (2 * PI / rays) + seedOffset
                val pNorm = ((t * 0.75 + i * 0.13) % 1.0).toFloat()
                val rStart = w * 0.08f + w * 0.45f * pNorm
                val rEnd = rStart + 32f
                drawLine(
                    color = (if (i % 2 == 0) c1 else c2).copy(alpha = (1f - pNorm) * 0.9f),
                    start = Offset(center.x + (rStart * cos(ang)).toFloat(), center.y + (rStart * sin(ang)).toFloat()),
                    end = Offset(center.x + (rEnd * cos(ang)).toFloat(), center.y + (rEnd * sin(ang)).toFloat()),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round
                )
            }
            val boxR = minOf(w, h) * 0.28f
            drawCircle(c1.copy(alpha = 0.7f), radius = boxR, center = center, style = Stroke(2.2f))
            drawLine(c2.copy(alpha = 0.65f), Offset(center.x - boxR * 1.4f, center.y), Offset(center.x + boxR * 1.4f, center.y), 1.6f)
            drawLine(c2.copy(alpha = 0.65f), Offset(center.x, center.y - boxR * 1.2f), Offset(center.x, center.y + boxR * 1.2f), 1.6f)
        }
    }
}
