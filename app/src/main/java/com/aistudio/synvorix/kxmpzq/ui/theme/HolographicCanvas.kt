package com.aistudio.synvorix.kxmpzq.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HolographicBackdrop(
    modifier: Modifier = Modifier,
    patternSeed: Int = 0,
    glitchTriggerKey: Any? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "backdrop_motion")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    var tapOrigin by remember { mutableStateOf<Offset?>(null) }
    val rippleProgress = remember { Animatable(1f) }
    val glitchStrength = remember { Animatable(0f) }

    // Trigger a snappy cyber Glitch burst whenever theme, hourly pattern, or system screen shifts
    LaunchedEffect(palette.themeId, glitchTriggerKey) {
        glitchStrength.snapTo(1f)
        glitchStrength.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
        )
    }

    val rippleStroke = remember { Stroke(width = 3f) }
    val fineRippleStroke = remember { Stroke(width = 1.5f) }
    val patternVariant = (palette.themeId.ordinal + patternSeed) % 5

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press) {
                            val pos = event.changes.firstOrNull()?.position
                            if (pos != null) {
                                tapOrigin = pos
                                scope.launch {
                                    rippleProgress.snapTo(0f)
                                    rippleProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            .drawWithCache {
                if (size.width <= 1f || size.height <= 1f) {
                    return@drawWithCache onDrawBehind { }
                }
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgBottom)
                )
                val topGlowCenter = Offset(size.width * 0.82f, size.height * 0.14f)
                val topGlowRadius = (size.width * 0.72f).coerceAtLeast(1f)
                val topGlowBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.glowPrimary.copy(alpha = if (palette.isDark) 0.18f else 0.10f),
                        Color.Transparent
                    ),
                    center = topGlowCenter,
                    radius = topGlowRadius
                )
                val bottomGlowCenter = Offset(size.width * 0.16f, size.height * 0.86f)
                val bottomGlowRadius = (size.width * 0.62f).coerceAtLeast(1f)
                val bottomGlowBrush = Brush.radialGradient(
                    colors = listOf(
                        palette.glowSecondary.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                        Color.Transparent
                    ),
                    center = bottomGlowCenter,
                    radius = bottomGlowRadius
                )

                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(brush = topGlowBrush, center = topGlowCenter, radius = topGlowRadius)
                    drawCircle(brush = bottomGlowBrush, center = bottomGlowCenter, radius = bottomGlowRadius)

                    val isLoveTheme = palette.themeId == SynvorixThemeId.LOVE
                    val isStudioLightingTheme = palette.themeId in listOf(
                        SynvorixThemeId.STUDIO_GOLD,
                        SynvorixThemeId.STUDIO_SAPPHIRE,
                        SynvorixThemeId.STUDIO_ROSE_GOLD,
                        SynvorixThemeId.STUDIO_EMERALD,
                        SynvorixThemeId.STUDIO_AMETHYST,
                        SynvorixThemeId.STUDIO_CRIMSON_FLORA,
                        SynvorixThemeId.STUDIO_RAINBOW_GARDEN
                    )
                    val isVedicTheme = palette.themeId in listOf(
                        SynvorixThemeId.VEDIC_SUN_RUBY,
                        SynvorixThemeId.VEDIC_MOON_PEARL,
                        SynvorixThemeId.VEDIC_MARS_CORAL,
                        SynvorixThemeId.VEDIC_MERCURY_EMERALD,
                        SynvorixThemeId.VEDIC_JUPITER_SAPPHIRE,
                        SynvorixThemeId.VEDIC_VENUS_DIAMOND,
                        SynvorixThemeId.VEDIC_SATURN_BLUE_SAPPHIRE
                    )

                    // 1) Moving 3D Perspective Cyber Floor Grid (or soft romantic mist horizon in Love/Studio/Vedic Theme)
                    val horizonY = size.height * 0.42f
                    val vanishX = size.width * 0.5f
                    val rayCount = 10
                    val gridAlpha = when {
                        isLoveTheme || isStudioLightingTheme || isVedicTheme -> 0.04f
                        palette.isDark -> 0.13f
                        else -> 0.08f
                    }

                    drawLine(
                        color = palette.glowPrimary.copy(alpha = gridAlpha * 1.6f),
                        start = Offset(0f, horizonY),
                        end = Offset(size.width, horizonY),
                        strokeWidth = 1.5f
                    )
                    for (r in -rayCount..rayCount) {
                        val bottomX = vanishX + (r * size.width * 0.14f)
                        drawLine(
                            color = palette.glowPrimary.copy(alpha = gridAlpha),
                            start = Offset(vanishX, horizonY),
                            end = Offset(bottomX, size.height),
                            strokeWidth = 1f
                        )
                    }
                    val depthBands = 8
                    for (b in 0 until depthBands) {
                        val t = ((b.toFloat() / depthBands) + animPhase) % 1f
                        val curved = t * t
                        val lineY = horizonY + curved * (size.height - horizonY)
                        drawLine(
                            color = palette.glowSecondary.copy(alpha = gridAlpha * (0.35f + curved)),
                            start = Offset(0f, lineY),
                            end = Offset(size.width, lineY),
                            strokeWidth = 1f + curved * 1.4f
                        )
                    }

                    // 2) Theme + Hourly Pattern Layer (Love Theme / Matrix Rain / Neon Lasers / Radar / Particles)
                    when {
                        isLoveTheme -> {
                            // A) Drifting Pink Clouds across upper & mid sky
                            for (c in 0 until 4) {
                                val cloudDrift = ((animPhase * (0.45f + c * 0.12f)) + c * 0.27f) % 1.35f
                                val cx = (cloudDrift - 0.18f) * size.width
                                val cy = size.height * (0.11f + c * 0.085f) + sin((animPhase + c * 0.25f) * Math.PI * 2.0).toFloat() * 10f
                                val baseR = (size.minDimension * (0.16f + (c % 2) * 0.045f)).coerceAtLeast(1f)
                                val cloudColor = if (c % 2 == 0) Color(0xFFFF9EC4) else Color(0xFFFF6CA8)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(cloudColor.copy(alpha = 0.17f), Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = baseR
                                    ),
                                    radius = baseR,
                                    center = Offset(cx, cy)
                                )
                                val rCloudMid = (baseR * 0.78f).coerceAtLeast(1f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(cloudColor.copy(alpha = 0.13f), Color.Transparent),
                                        center = Offset(cx + baseR * 0.55f, cy + baseR * 0.10f),
                                        radius = rCloudMid
                                    ),
                                    radius = rCloudMid,
                                    center = Offset(cx + baseR * 0.55f, cy + baseR * 0.10f)
                                )
                                val rCloudSide = (baseR * 0.70f).coerceAtLeast(1f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFFFFD6E8).copy(alpha = 0.12f), Color.Transparent),
                                        center = Offset(cx - baseR * 0.42f, cy + baseR * 0.08f),
                                        radius = rCloudSide
                                    ),
                                    radius = rCloudSide,
                                    center = Offset(cx - baseR * 0.42f, cy + baseR * 0.08f)
                                )
                            }

                            // B) Beating 3D Heart + Romantic Pink-Crimson Aura
                            val beatCycle = (animPhase * 4f) % 1f
                            val lubDub = when {
                                beatCycle < 0.14f -> 1f + 0.14f * sin((beatCycle / 0.14f) * Math.PI).toFloat()
                                beatCycle in 0.20f..0.38f -> 1f + 0.18f * sin(((beatCycle - 0.20f) / 0.18f) * Math.PI).toFloat()
                                else -> 1f
                            }
                            val heartCenter = Offset(size.width * 0.77f, size.height * 0.22f)
                            val heartSize = (size.minDimension * 0.15f * lubDub).coerceAtLeast(1f)

                            // Outer romantic bloom
                            val heartAuraR = (heartSize * 2.4f).coerceAtLeast(1f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFF2A7A).copy(alpha = 0.28f * lubDub),
                                        Color(0xFFFF85B3).copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    center = heartCenter,
                                    radius = heartAuraR
                                ),
                                radius = heartAuraR,
                                center = heartCenter
                            )

                            val mainHeartPath = buildHeartPath(heartCenter, heartSize)
                            // Volumetric 3D crimson-rose fill
                            drawPath(
                                path = mainHeartPath,
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFF8AB8),
                                        Color(0xFFFF2A7A),
                                        Color(0xFF9E0B3D)
                                    ),
                                    center = Offset(heartCenter.x - heartSize * 0.26f, heartCenter.y - heartSize * 0.28f),
                                    radius = (heartSize * 1.45f).coerceAtLeast(1f)
                                ),
                                alpha = 0.42f
                            )
                            drawPath(
                                path = mainHeartPath,
                                color = Color(0xFFFFB8D4).copy(alpha = 0.34f),
                                style = fineRippleStroke
                            )
                            // Specular 3D sheen lobe
                            drawCircle(
                                color = Color.White.copy(alpha = 0.22f),
                                radius = heartSize * 0.16f,
                                center = Offset(heartCenter.x - heartSize * 0.30f, heartCenter.y - heartSize * 0.22f)
                            )

                            // C) Floating Heart Particles rising smoothly
                            for (h in 0 until 10) {
                                val rise = ((animPhase * (0.75f + (h % 3) * 0.22f)) + h * 0.11f) % 1f
                                val hx = size.width * (0.08f + ((h * 0.092f) % 0.86f)) +
                                    sin((animPhase * Math.PI * 2.0) + h).toFloat() * 14f
                                val hy = size.height * (1.02f - rise * 1.08f)
                                val hSize = 8f + (h % 4) * 3.8f
                                val hPath = buildHeartPath(Offset(hx, hy), hSize)
                                val hColor = if (h % 2 == 0) Color(0xFFFF5C9E) else Color(0xFFFF9EC4)
                                drawPath(
                                    path = hPath,
                                    color = hColor.copy(alpha = (0.34f * (1f - rise * 0.55f)).coerceIn(0.08f, 0.38f))
                                )
                            }

                            // D) Falling Rose Petals with gentle rotation & breeze sway
                            for (p in 0 until 12) {
                                val fall = ((animPhase * (0.65f + (p % 4) * 0.18f)) + p * 0.087f) % 1f
                                val px = size.width * ((p * 0.085f + 0.05f) % 0.94f) +
                                    cos((animPhase * Math.PI * 2.0) + p * 0.8).toFloat() * 22f
                                val py = size.height * (fall * 1.08f - 0.04f)
                                val pScale = 9f + (p % 3) * 3.5f
                                val petalCenter = Offset(px, py)
                                val petalAngle = (animPhase * 360f * (if (p % 2 == 0) 1f else -1f) + p * 35f) % 360f
                                val petalColor = when (p % 3) {
                                    0 -> Color(0xFFE11D48)
                                    1 -> Color(0xFFFF4D8D)
                                    else -> Color(0xFFFB7185)
                                }
                                rotate(degrees = petalAngle, pivot = petalCenter) {
                                    val petalPath = Path().apply {
                                        moveTo(petalCenter.x, petalCenter.y - pScale)
                                        cubicTo(
                                            petalCenter.x + pScale * 0.95f, petalCenter.y - pScale * 0.35f,
                                            petalCenter.x + pScale * 0.65f, petalCenter.y + pScale * 0.85f,
                                            petalCenter.x, petalCenter.y + pScale * 0.95f
                                        )
                                        cubicTo(
                                            petalCenter.x - pScale * 0.70f, petalCenter.y + pScale * 0.65f,
                                            petalCenter.x - pScale * 0.90f, petalCenter.y - pScale * 0.45f,
                                            petalCenter.x, petalCenter.y - pScale
                                        )
                                        close()
                                    }
                                    drawPath(
                                        path = petalPath,
                                        color = petalColor.copy(alpha = 0.42f)
                                    )
                                }
                            }
                        }

                        isStudioLightingTheme -> {
                            // A) Colorful Multi-Tone Botanical Wash (Pink, Crimson Red, Lush Emerald Green, Gold)
                            val sweep = sin(animPhase * Math.PI * 2.0).toFloat() * size.width * 0.14f
                            val pinkCenter = Offset(size.width * 0.20f + sweep, size.height * 0.24f)
                            val greenCenter = Offset(size.width * 0.82f - sweep, size.height * 0.46f)
                            val redCenter = Offset(size.width * 0.50f, size.height * 0.78f)
                            val washRadius = (size.width * 0.64f).coerceAtLeast(1f)

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(palette.glowPrimary.copy(alpha = 0.24f), Color.Transparent),
                                    center = pinkCenter,
                                    radius = washRadius
                                ),
                                center = pinkCenter,
                                radius = washRadius
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFF00E676).copy(alpha = 0.15f), Color.Transparent),
                                    center = greenCenter,
                                    radius = washRadius
                                ),
                                center = greenCenter,
                                radius = washRadius
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(palette.glowSecondary.copy(alpha = 0.18f), Color.Transparent),
                                    center = redCenter,
                                    radius = (washRadius * 0.85f).coerceAtLeast(1f)
                                ),
                                center = redCenter,
                                radius = (washRadius * 0.85f).coerceAtLeast(1f)
                            )

                            // B) Natural Botanical Leaf Vines & Blooming Multi-Color Flowers (No Wedding Stage!)
                            val flowerColors = listOf(
                                Color(0xFFFF4081), // Pink Rose
                                Color(0xFFFF2442), // Crimson Red
                                Color(0xFFFFB300), // Marigold Gold
                                Color(0xFFE040FB), // Magenta Blossom
                                Color(0xFFFF7597)  // Soft Coral Pink
                            )
                            val blossomPoints = listOf(
                                Offset(size.width * 0.09f, size.height * 0.10f),
                                Offset(size.width * 0.91f, size.height * 0.11f),
                                Offset(size.width * 0.14f, size.height * 0.88f),
                                Offset(size.width * 0.87f, size.height * 0.86f),
                                Offset(size.width * 0.50f, size.height * 0.08f)
                            )
                            blossomPoints.forEachIndexed { idx, centerPt ->
                                val swayOffset = Offset(
                                    centerPt.x + sin((animPhase * Math.PI * 2.0) + idx).toFloat() * 5f,
                                    centerPt.y + cos((animPhase * Math.PI * 2.0) + idx).toFloat() * 4f
                                )
                                val fColor = flowerColors[idx % flowerColors.size]
                                val petalDist = 11f + (idx % 2) * 3f
                                // Fresh green leaves behind blossom
                                for (leafIdx in 0 until 4) {
                                    val la = Math.toRadians((leafIdx * 90.0) + 45.0)
                                    val lx = swayOffset.x + cos(la).toFloat() * (petalDist * 1.15f)
                                    val ly = swayOffset.y + sin(la).toFloat() * (petalDist * 1.15f)
                                    drawCircle(
                                        color = Color(0xFF00E676).copy(alpha = 0.34f),
                                        radius = 7f,
                                        center = Offset(lx, ly)
                                    )
                                }
                                // 5 colorful flower petals
                                for (pet in 0 until 5) {
                                    val pa = Math.toRadians((pet * 72.0) + (animPhase * 24.0))
                                    val px = swayOffset.x + cos(pa).toFloat() * (petalDist * 0.68f)
                                    val py = swayOffset.y + sin(pa).toFloat() * (petalDist * 0.68f)
                                    drawCircle(
                                        color = fColor.copy(alpha = 0.42f),
                                        radius = 6.5f,
                                        center = Offset(px, py)
                                    )
                                }
                                // Warm golden center
                                drawCircle(
                                    color = Color(0xFFFFD740).copy(alpha = 0.65f),
                                    radius = 3.5f,
                                    center = swayOffset
                                )
                            }

                            // C) Drifting Colorful Rose & Blossom Petals across the Garden Canvas
                            for (p in 0 until 14) {
                                val fall = ((animPhase * (0.52f + (p % 4) * 0.14f)) + p * 0.075f) % 1f
                                val px = size.width * ((p * 0.078f + 0.04f) % 0.94f) +
                                    sin((animPhase * Math.PI * 2.0) + p * 0.9).toFloat() * 20f
                                val py = size.height * (fall * 1.06f - 0.03f)
                                val pScale = 7.5f + (p % 3) * 3f
                                val petalCenter = Offset(px, py)
                                val petalAngle = (animPhase * 320f * (if (p % 2 == 0) 1f else -1f) + p * 40f) % 360f
                                val petalColor = when (p % 4) {
                                    0 -> Color(0xFFFF3D8B) // Pink
                                    1 -> Color(0xFFFF2442) // Red
                                    2 -> Color(0xFF00E676) // Fresh Green Leaf
                                    else -> Color(0xFFFFB300) // Marigold Gold
                                }
                                rotate(degrees = petalAngle, pivot = petalCenter) {
                                    val petalPath = Path().apply {
                                        moveTo(petalCenter.x, petalCenter.y - pScale)
                                        cubicTo(
                                            petalCenter.x + pScale * 0.90f, petalCenter.y - pScale * 0.30f,
                                            petalCenter.x + pScale * 0.60f, petalCenter.y + pScale * 0.80f,
                                            petalCenter.x, petalCenter.y + pScale * 0.90f
                                        )
                                        cubicTo(
                                            petalCenter.x - pScale * 0.65f, petalCenter.y + pScale * 0.60f,
                                            petalCenter.x - pScale * 0.85f, petalCenter.y - pScale * 0.40f,
                                            petalCenter.x, petalCenter.y - pScale
                                        )
                                        close()
                                    }
                                    drawPath(
                                        path = petalPath,
                                        color = petalColor.copy(alpha = 0.36f)
                                    )
                                }
                            }
                        }

                        isVedicTheme -> {
                            // A) Royal Palace Archway & Vault Dome (शाही महल का मेहराब)
                            val palaceArchPath = Path().apply {
                                moveTo(0f, size.height * 0.22f)
                                cubicTo(
                                    size.width * 0.25f, size.height * 0.05f,
                                    size.width * 0.75f, size.height * 0.05f,
                                    size.width, size.height * 0.22f
                                )
                            }
                            drawPath(
                                path = palaceArchPath,
                                color = palette.glowSecondary.copy(alpha = 0.32f),
                                style = Stroke(width = 2.0f)
                            )
                            val innerArchPath = Path().apply {
                                moveTo(0f, size.height * 0.16f)
                                cubicTo(
                                    size.width * 0.28f, size.height * 0.02f,
                                    size.width * 0.72f, size.height * 0.02f,
                                    size.width, size.height * 0.16f
                                )
                            }
                            drawPath(
                                path = innerArchPath,
                                color = palette.glowPrimary.copy(alpha = 0.22f),
                                style = Stroke(width = 1.4f)
                            )

                            // B) Cosmic Planetary Aura at Palace Zenith (ग्रह की दिव्य आभा)
                            val auraCenter = Offset(size.width * 0.5f, size.height * 0.22f)
                            val auraPulse = 1f + 0.08f * sin(animPhase * Math.PI * 2.0).toFloat()
                            val auraR = (size.width * 0.70f * auraPulse).coerceAtLeast(1f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        palette.glowPrimary.copy(alpha = 0.26f),
                                        palette.glowSecondary.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    center = auraCenter,
                                    radius = auraR
                                ),
                                center = auraCenter,
                                radius = auraR
                            )

                            // C) Planetary Cosmic Orbit Ellipses (परिक्रमा कक्षाएं)
                            for (o in 1..3) {
                                val rx = size.width * (0.28f + o * 0.18f)
                                val ry = rx * 0.30f
                                drawOval(
                                    color = palette.glowPrimary.copy(alpha = (0.16f / o)),
                                    topLeft = Offset(auraCenter.x - rx, auraCenter.y - ry),
                                    size = androidx.compose.ui.geometry.Size(rx * 2f, ry * 2f),
                                    style = Stroke(width = 1.0f)
                                )
                            }

                            // D) Magical Floating Gemstone Shimmer Particles (रत्न धूल व चमकते तारे)
                            for (s in 0 until 18) {
                                val fall = ((animPhase * (0.42f + (s % 4) * 0.12f)) + s * 0.055f) % 1f
                                val sx = size.width * ((s * 0.065f + 0.03f) % 0.95f) +
                                    sin((animPhase * Math.PI * 2.0) + s).toFloat() * 14f
                                val sy = size.height * (fall * 1.05f - 0.02f)
                                val sRad = 2.2f + (s % 3) * 1.6f
                                val twinkle = (0.35f + 0.65f * kotlin.math.abs(sin((animPhase * 5f) + s))).coerceIn(0.2f, 1f)
                                val sCol = if (s % 2 == 0) palette.glowPrimary else palette.earningGold

                                drawCircle(
                                    color = sCol.copy(alpha = 0.40f * twinkle),
                                    radius = sRad,
                                    center = Offset(sx, sy)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.85f * twinkle),
                                    radius = sRad * 0.42f,
                                    center = Offset(sx, sy)
                                )
                            }
                        }

                        palette.themeId == SynvorixThemeId.HACKER || patternVariant == 0 -> {
                            val cols = 16
                            val stepX = size.width / cols
                            for (i in 0 until cols) {
                                val x = i * stepX + stepX * 0.5f
                                val speed = 1f + (i % 3) * 0.45f
                                val headY = (((i * 0.17f) + animPhase * speed) % 1.15f) * size.height
                                val tailLen = 80f + (i % 4) * 38f
                                val startY = (headY - tailLen).coerceAtLeast(0f)
                                val endY = headY.coerceAtMost(size.height)
                                if (endY > startY) {
                                    drawLine(
                                        color = palette.glowPrimary.copy(alpha = 0.24f),
                                        start = Offset(x, startY),
                                        end = Offset(x, endY),
                                        strokeWidth = 2.2f,
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(
                                        color = palette.glowSecondary.copy(alpha = 0.45f),
                                        radius = 2.6f,
                                        center = Offset(x, endY)
                                    )
                                }
                            }
                        }

                        palette.themeId == SynvorixThemeId.CYBERPUNK_NEON || patternVariant == 1 -> {
                            for (i in 0..10) {
                                val angle = Math.toRadians((i * 34.0) + (animPhase * 360.0))
                                val px = size.width * (0.12f + (i * 0.085f))
                                val py = size.height * (((i * 0.13f + animPhase) % 0.92f) + 0.04f)
                                drawCircle(
                                    color = (if (i % 2 == 0) palette.glowPrimary else palette.glowSecondary)
                                        .copy(alpha = 0.26f),
                                    radius = 3f + (i % 3) * 1.8f,
                                    center = Offset(px + cos(angle).toFloat() * 14f, py)
                                )
                            }
                            val sweepY = ((animPhase * 1.5f) % 1f) * size.height
                            drawLine(
                                color = palette.glowSecondary.copy(alpha = 0.18f),
                                start = Offset(0f, sweepY),
                                end = Offset(size.width, sweepY - 36f),
                                strokeWidth = 2f
                            )
                        }

                        palette.themeId == SynvorixThemeId.DARK_BLOOD_RED || patternVariant == 2 -> {
                            val radarCenter = Offset(size.width * 0.5f, size.height * 0.28f)
                            val pulseRadius = (size.minDimension * (0.14f + (animPhase % 0.5f) * 1.3f)).coerceAtLeast(1f)
                            drawCircle(
                                color = palette.glowPrimary.copy(alpha = 0.22f * (1f - (animPhase % 0.5f) * 2f).coerceAtLeast(0f)),
                                radius = pulseRadius,
                                center = radarCenter,
                                style = rippleStroke
                            )
                            val sweepAngle = animPhase * 360f
                            val rad = Math.toRadians(sweepAngle.toDouble())
                            val endPt = Offset(
                                radarCenter.x + (size.minDimension * 0.45f * cos(rad)).toFloat(),
                                radarCenter.y + (size.minDimension * 0.45f * sin(rad)).toFloat()
                            )
                            drawLine(
                                color = palette.glowPrimary.copy(alpha = 0.20f),
                                start = radarCenter,
                                end = endPt,
                                strokeWidth = 2.5f
                            )
                        }

                        else -> {
                            for (i in 0..18) {
                                val angle = Math.toRadians((i * 22.0) + animPhase * 180.0)
                                val rx = size.width * (0.5f + 0.44f * cos(angle).toFloat())
                                val ry = size.height * (((i / 19f) + (1f - animPhase * 0.5f)) % 1f)
                                drawCircle(
                                    color = (if (i % 2 == 0) palette.glowPrimary else palette.glowSecondary)
                                        .copy(alpha = if (i % 3 == 0) 0.28f else 0.14f),
                                    radius = if (i % 3 == 0) 3.8f else 2.2f,
                                    center = Offset(rx, ry)
                                )
                            }
                        }
                    }

                    // 3) Interactive Touch Ripple & Neon Glow
                    val origin = tapOrigin
                    val rProg = rippleProgress.value
                    if (origin != null && rProg < 0.99f) {
                        val fade = (1f - rProg).coerceIn(0f, 1f)
                        val maxR = size.minDimension * 0.36f
                        val radius1 = (16f + maxR * rProg).coerceAtLeast(1f)
                        val radius2 = (8f + maxR * 0.62f * rProg).coerceAtLeast(1f)

                        drawCircle(
                            color = palette.glowPrimary.copy(alpha = 0.48f * fade),
                            radius = radius1,
                            center = origin,
                            style = rippleStroke
                        )
                        drawCircle(
                            color = palette.glowSecondary.copy(alpha = 0.38f * fade),
                            radius = radius2,
                            center = origin,
                            style = fineRippleStroke
                        )
                        drawCircle(
                            color = palette.glowPrimary.copy(alpha = 0.22f * fade),
                            radius = (radius2 * 0.65f).coerceAtLeast(1f),
                            center = origin
                        )
                    }

                    // 4) Cyber Glitch Effect Overlay on Theme / System Transition
                    val glitch = glitchStrength.value
                    if (glitch > 0.02f) {
                        val sliceCount = 7
                        for (s in 0 until sliceCount) {
                            val sy = size.height * (((s * 0.143f) + glitch * 0.37f) % 0.94f)
                            val sliceH = (6f + (s % 3) * 8f) * glitch
                            val xShift = if (s % 2 == 0) -18f * glitch else 22f * glitch
                            val sliceColor = when (s % 3) {
                                0 -> palette.glowPrimary
                                1 -> palette.glowSecondary
                                else -> palette.dangerRed
                            }
                            drawRect(
                                color = sliceColor.copy(alpha = 0.26f * glitch),
                                topLeft = Offset(xShift, sy),
                                size = Size(size.width, sliceH)
                            )
                        }
                    }
                }
            }
    ) {
        content()
    }
}

@Composable
fun SynvorixCoreOrb(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val transition = rememberInfiniteTransition(label = "orb")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 7000 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )
    val outerStroke = remember { Stroke(width = 5f, cap = StrokeCap.Round) }
    val midStroke = remember { Stroke(width = 3.5f, cap = StrokeCap.Round) }

    Spacer(
        modifier = modifier.drawWithCache {
            if (size.width <= 1f || size.height <= 1f) {
                return@drawWithCache onDrawBehind { }
            }
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val rOuter = minDim * 0.44f
            val rMid = minDim * 0.34f
            val rInner = minDim * 0.22f
            val coreRadius = (rInner * 1.45f).coerceAtLeast(1f)
            val coreBrush = Brush.radialGradient(
                colors = listOf(
                    palette.glowPrimary.copy(alpha = 0.9f),
                    palette.glowSecondary.copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = center,
                radius = coreRadius
            )
            val outerTopLeft = Offset(center.x - rOuter, center.y - rOuter)
            val outerSize = Size(rOuter * 2, rOuter * 2)
            val midTopLeft = Offset(center.x - rMid, center.y - rMid)
            val midSize = Size(rMid * 2, rMid * 2)
            val wave = Path().apply {
                moveTo(center.x - rInner * 0.7f, center.y)
                lineTo(center.x - rInner * 0.3f, center.y - rInner * 0.35f)
                lineTo(center.x, center.y + rInner * 0.4f)
                lineTo(center.x + rInner * 0.35f, center.y - rInner * 0.28f)
                lineTo(center.x + rInner * 0.7f, center.y)
            }
            val waveColor = if (palette.isDark) Color.White else palette.bgTop

            onDrawBehind {
                rotate(degrees = spin, pivot = center) {
                    drawArc(
                        color = palette.glowPrimary.copy(alpha = 0.85f),
                        startAngle = 0f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerSize,
                        style = outerStroke
                    )
                    drawArc(
                        color = palette.glowSecondary.copy(alpha = 0.75f),
                        startAngle = 180f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerSize,
                        style = outerStroke
                    )
                }

                rotate(degrees = -spin * 1.4f, pivot = center) {
                    drawArc(
                        color = palette.glowSecondary.copy(alpha = 0.7f),
                        startAngle = 40f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = midTopLeft,
                        size = midSize,
                        style = midStroke
                    )
                    drawArc(
                        color = palette.glowPrimary.copy(alpha = 0.6f),
                        startAngle = 220f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = midTopLeft,
                        size = midSize,
                        style = midStroke
                    )
                }

                drawCircle(
                    brush = coreBrush,
                    center = center,
                    radius = coreRadius
                )
                drawPath(
                    path = wave,
                    color = waveColor,
                    style = midStroke
                )
            }
        }
    )
}

private fun buildHeartPath(center: Offset, radius: Float): Path {
    val cx = center.x
    val cy = center.y
    return Path().apply {
        moveTo(cx, cy + radius * 0.85f)
        cubicTo(
            cx - radius * 1.35f, cy + radius * 0.05f,
            cx - radius * 0.95f, cy - radius * 0.95f,
            cx, cy - radius * 0.35f
        )
        cubicTo(
            cx + radius * 0.95f, cy - radius * 0.95f,
            cx + radius * 1.35f, cy + radius * 0.05f,
            cx, cy + radius * 0.85f
        )
        close()
    }
}

