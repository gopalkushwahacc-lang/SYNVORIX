package com.aistudio.synvorix.kxmpzq.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VedicCalendarRegistry
import com.aistudio.synvorix.kxmpzq.model.VedicGrahaInfo
import com.aistudio.synvorix.kxmpzq.panchang.HinduPanchangEngine
import com.aistudio.synvorix.kxmpzq.panchang.HinduPanchangInfo
import com.aistudio.synvorix.kxmpzq.panchang.PanchangRepository
import com.aistudio.synvorix.kxmpzq.panchang.PanchangUiState
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Continuous 360° Planetary Gemstone Header Strip + Live Hindu Panchang Display:
 * - Gemstone spins continuously in a clean 360° circular orbit with diamond rays (no clipping or jitter).
 * - Automatically stays synced with IST Day/Date/Nakshatra/Tithi/Amavasya/Purnima/Festivals.
 * - Opens full Vedic Graha & Hindu Panchang Dialog on tap while keeping the 360° spin active inside.
 */
@Composable
fun VedicRotatingGemstoneWidget(
    activeTheme: SynvorixThemeId,
    onSelectVedicTheme: (SynvorixThemeId?) -> Unit,
    modifier: Modifier = Modifier,
    istDayKey: String = ApexDateTimeUtils.currentIstDateKey()
) {
    val context = LocalContext.current
    val palette = LocalSynvorixPalette.current
    val uiScope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }

    val panchangRepo = remember(context) { PanchangRepository.getInstance(context) }
    val panchangState by panchangRepo.state.collectAsStateWithLifecycle()

    LaunchedEffect(istDayKey) {
        panchangRepo.refreshForTodaySync()
    }

    val currentGraha = remember(activeTheme, istDayKey) {
        VedicCalendarRegistry.getGrahaForTheme(activeTheme) ?: VedicCalendarRegistry.getTodayGraha()
    }
    val todayGraha = remember(istDayKey) { VedicCalendarRegistry.getTodayGraha() }

    val panchangInfo: HinduPanchangInfo = remember(panchangState, istDayKey) {
        when (val st = panchangState) {
            is PanchangUiState.Ready -> st.info
            else -> HinduPanchangEngine.calculateForIstDate()
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Large Circular 360° Spinning Gemstone with Non-Clipping Diamond Rays (2x Size & Glow)
        BoxWithConstraints(
            modifier = Modifier
                .size(152.dp)
                .clickable(role = Role.Button) { showDialog = true }
                .semantics {
                    contentDescription = "${todayGraha.dayNameHi} ${currentGraha.shortGemNameHi} ${panchangInfo.compactHeaderLineHi}"
                }
                .testTag("vedic_gemstone_hero_orb"),
            contentAlignment = Alignment.Center
        ) {
            val dynamicGemDp = minOf(maxWidth, maxHeight).coerceIn(132.dp, 152.dp)
            FacetedGemstoneCanvas(
                graha = currentGraha,
                sizeDp = dynamicGemDp.value.toInt(),
                isInteractive = true
            )
        }

        // Compact Vedic Graha + Live Hindu Panchang Info Capsule
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.cardSurface.copy(alpha = 0.92f),
            border = BorderStroke(
                width = 1.3.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.glowPrimary,
                        palette.earningGold,
                        palette.glowSecondary
                    )
                )
            ),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button) { showDialog = true }
                .testTag("vedic_gemstone_capsule")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = currentGraha.dayNameHi,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "• ${currentGraha.shortGemNameHi}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.glowPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = palette.earningGold,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = panchangInfo.compactHeaderLineHi,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (panchangInfo.isPurnima || panchangInfo.isAmavasya || panchangInfo.festivalsToday.isNotEmpty()) {
                            palette.earningGold
                        } else {
                            palette.glowSecondary
                        },
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("vedic_panchang_header_subtitle")
                    )
                }
            }
        }
    }

    if (showDialog) {
        VedicGemstoneDetailDialog(
            currentGraha = currentGraha,
            todayGraha = todayGraha,
            panchangState = panchangState,
            fallbackPanchang = panchangInfo,
            onRefreshPanchang = {
                uiScope.launch {
                    panchangRepo.refreshAndSync(forceRecalculate = true)
                }
            },
            onDismiss = { showDialog = false },
            onSelectTheme = { theme ->
                onSelectVedicTheme(theme)
            }
        )
    }
}

/**
 * Hardware-Accelerated Circular 360° Rotating Planetary Gemstone + Counter-Rotating Diamond Rays:
 * - Zero X/Y distortion or edge clipping: max drawing radius stays strictly <= 0.47 * minDimension.
 * - Uses GPU `graphicsLayer { rotationZ = ... }` on independent layers so animation runs continuously
 *   at full framerate across header strip, sub-tabs, Dark/Light themes, and inside dialogs.
 */
@Composable
fun FacetedGemstoneCanvas(
    graha: VedicGrahaInfo,
    sizeDp: Int = 80,
    isInteractive: Boolean = true,
    modifier: Modifier = Modifier
) {
    var spinAngle by remember { mutableFloatStateOf(0f) }
    var raysAngle by remember { mutableFloatStateOf(360f) }

    // Direct frame-driven rotation loop (bypasses OS developer animation scale = 0x restriction)
    LaunchedEffect(isInteractive) {
        val spinSpeed = if (isInteractive) 112f else 82f // degrees per second
        val raysSpeed = -68f
        var lastTime = System.nanoTime()
        while (true) {
            withFrameNanos { frameTimeNanos ->
                val dt = (frameTimeNanos - lastTime) / 1_000_000_000f
                lastTime = frameTimeNanos
                if (dt > 0f && dt < 0.5f) {
                    spinAngle = (spinAngle + spinSpeed * dt) % 360f
                    raysAngle = (raysAngle + raysSpeed * dt) % 360f
                }
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "gem_infinite_orbit")

    // Gentle diamond brilliance pulse (2x Glow Intensity)
    val shimmerAlpha by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "diamond_shimmer"
    )

    val gemColor = Color(graha.primaryColorHex)
    val secondaryGemColor = remember(graha.themeId) {
        when (graha.themeId) {
            SynvorixThemeId.VEDIC_SUN_RUBY -> Color(0xFFFFD54F)
            SynvorixThemeId.VEDIC_MOON_PEARL -> Color(0xFFE0F7FA)
            SynvorixThemeId.VEDIC_MARS_CORAL -> Color(0xFFFFAB40)
            SynvorixThemeId.VEDIC_MERCURY_EMERALD -> Color(0xFF69F0AE)
            SynvorixThemeId.VEDIC_JUPITER_SAPPHIRE -> Color(0xFFFFF176)
            SynvorixThemeId.VEDIC_VENUS_DIAMOND -> Color(0xFFF8BBD0)
            SynvorixThemeId.VEDIC_SATURN_BLUE_SAPPHIRE -> Color(0xFF40C4FF)
            else -> Color.White
        }
    }

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .testTag("faceted_gemstone_canvas"),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Soft Circular Planetary Cosmic Aura (2x Glow Intensity)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxSafeRadius = (size.minDimension * 0.47f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.72f * shimmerAlpha),
                        secondaryGemColor.copy(alpha = 0.88f * shimmerAlpha),
                        gemColor.copy(alpha = 0.56f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxSafeRadius
                ),
                radius = maxSafeRadius,
                center = center
            )
        }

        // Layer 2: Counter-Rotating 16 Diamond Light Rays & Star Sparks (Hardware rotationZ)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = raysAngle
                    alpha = shimmerAlpha
                }
        ) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxSafeRadius = (size.minDimension * 0.47f).coerceAtLeast(1f)
            val gemRadius = maxSafeRadius * 0.50f

            val rayCount = 16
            for (r in 0 until rayCount) {
                val angle = (r * 2.0 * PI / rayCount)
                val isPrimaryRay = r % 2 == 0
                val innerStart = gemRadius * 0.85f
                val outerEnd = if (isPrimaryRay) maxSafeRadius * 0.96f else maxSafeRadius * 0.78f
                val startPt = Offset(
                    center.x + (innerStart * cos(angle)).toFloat(),
                    center.y + (innerStart * sin(angle)).toFloat()
                )
                val endPt = Offset(
                    center.x + (outerEnd * cos(angle)).toFloat(),
                    center.y + (outerEnd * sin(angle)).toFloat()
                )
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isPrimaryRay) 0.92f else 0.65f),
                            secondaryGemColor.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        start = startPt,
                        end = endPt
                    ),
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isPrimaryRay) 4.4f else 2.4f,
                    cap = StrokeCap.Round
                )

                // Tiny diamond sparkle tip on 4 cardinal rays
                if (r % 4 == 0) {
                    val tipPt = Offset(
                        center.x + (maxSafeRadius * 0.86f * cos(angle)).toFloat(),
                        center.y + (maxSafeRadius * 0.86f * sin(angle)).toFloat()
                    )
                    val starArm = (gemRadius * 0.16f).coerceAtLeast(2.2f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.95f),
                        start = Offset(tipPt.x - starArm, tipPt.y),
                        end = Offset(tipPt.x + starArm, tipPt.y),
                        strokeWidth = 1.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.95f),
                        start = Offset(tipPt.x, tipPt.y - starArm),
                        end = Offset(tipPt.x, tipPt.y + starArm),
                        strokeWidth = 1.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Layer 3: Continuous 360° Spinning Orbital Ring + Faceted Planetary Jewel (Hardware rotationZ)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = spinAngle
                }
        ) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val maxSafeRadius = (size.minDimension * 0.47f).coerceAtLeast(1f)
            val radius = (maxSafeRadius * 0.54f).coerceAtLeast(1f)

            // Outer prism ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.90f),
                        gemColor.copy(alpha = 0.65f),
                        secondaryGemColor.copy(alpha = 0.95f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.90f)
                    ),
                    center = center
                ),
                radius = radius * 1.18f,
                center = center,
                style = Stroke(width = 3.6f)
            )

            when (graha.themeId) {
                SynvorixThemeId.VEDIC_MOON_PEARL -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White,
                                Color(0xFFE0F7FA),
                                Color(0xFF80D8FF),
                                Color(0xFF1565C0)
                            ),
                            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                            radius = (radius * 1.3f).coerceAtLeast(1f)
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = radius * 0.26f,
                        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.78f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 1.6f)
                    )
                }

                SynvorixThemeId.VEDIC_MARS_CORAL -> {
                    val coralPath = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                center.x - radius,
                                center.y - radius * 0.85f,
                                center.x + radius,
                                center.y + radius * 0.85f
                            )
                        )
                    }
                    drawPath(
                        path = coralPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD180),
                                Color(0xFFFF5252),
                                Color(0xFFFF1744),
                                Color(0xFF7F0000)
                            ),
                            center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                            radius = (radius * 1.3f).coerceAtLeast(1f)
                        )
                    )
                    drawPath(
                        path = coralPath,
                        color = Color.White.copy(alpha = 0.78f),
                        style = Stroke(width = 1.8f)
                    )
                }

                else -> {
                    val points = 8
                    val outerPath = Path()
                    val innerPath = Path()
                    val outerR = radius
                    val innerR = radius * 0.56f

                    for (i in 0 until points) {
                        val angle = (i * 2.0 * PI / points) + (PI / 8.0)
                        val ox = center.x + outerR * cos(angle).toFloat()
                        val oy = center.y + outerR * sin(angle).toFloat()
                        val ix = center.x + innerR * cos(angle).toFloat()
                        val iy = center.y + innerR * sin(angle).toFloat()

                        if (i == 0) {
                            outerPath.moveTo(ox, oy)
                            innerPath.moveTo(ix, iy)
                        } else {
                            outerPath.lineTo(ox, oy)
                            innerPath.lineTo(ix, iy)
                        }
                    }
                    outerPath.close()
                    innerPath.close()

                    drawPath(
                        path = outerPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f),
                                secondaryGemColor,
                                gemColor,
                                gemColor.copy(alpha = 0.92f)
                            ),
                            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
                            radius = (radius * 1.32f).coerceAtLeast(1f)
                        )
                    )

                    for (i in 0 until points) {
                        val angle = (i * 2.0 * PI / points) + (PI / 8.0)
                        val ox = center.x + outerR * cos(angle).toFloat()
                        val oy = center.y + outerR * sin(angle).toFloat()
                        val ix = center.x + innerR * cos(angle).toFloat()
                        val iy = center.y + innerR * sin(angle).toFloat()

                        drawLine(
                            color = Color.White.copy(alpha = 0.80f),
                            start = Offset(ix, iy),
                            end = Offset(ox, oy),
                            strokeWidth = 1.4f
                        )
                    }

                    drawPath(
                        path = innerPath,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.92f),
                                secondaryGemColor.copy(alpha = 0.78f),
                                gemColor.copy(alpha = 0.58f)
                            )
                        )
                    )

                    drawPath(
                        path = outerPath,
                        color = Color.White.copy(alpha = 0.90f),
                        style = Stroke(width = 1.7f)
                    )
                    drawPath(
                        path = innerPath,
                        color = Color.White.copy(alpha = 0.82f),
                        style = Stroke(width = 1.3f)
                    )
                }
            }

            // Asymmetric specular diamond flare dot so 360° planetary spin is visually unmistakable
            val flareOffset = Offset(center.x + radius * 0.34f, center.y - radius * 0.22f)
            drawCircle(
                color = Color.White.copy(alpha = 0.95f),
                radius = (radius * 0.17f).coerceAtLeast(2.2f),
                center = flareOffset
            )
        }
    }
}

/**
 * Full-Screen / Modal Portal: "वैदिक ग्रह, रत्न मंडल व हिन्दू पंचांग"
 * Shows the continuous 360° spinning gemstone with diamond rays AND complete Hindu Panchang.
 */
@Composable
private fun VedicGemstoneDetailDialog(
    currentGraha: VedicGrahaInfo,
    todayGraha: VedicGrahaInfo,
    panchangState: PanchangUiState,
    fallbackPanchang: HinduPanchangInfo,
    onRefreshPanchang: () -> Unit,
    onDismiss: () -> Unit,
    onSelectTheme: (SynvorixThemeId?) -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val activePanchang = when (panchangState) {
        is PanchangUiState.Ready -> panchangState.info
        else -> fallbackPanchang
    }
    val isSyncing = (panchangState as? PanchangUiState.Ready)?.isSyncingOnline == true
    val syncError = (panchangState as? PanchangUiState.Ready)?.lastSyncErrorHi

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.bgBottom.copy(alpha = 0.97f),
            border = BorderStroke(1.5.dp, palette.glowPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Close & Title Strip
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
                            imageVector = Icons.Filled.Diamond,
                            contentDescription = null,
                            tint = palette.earningGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "रत्न मंडल व हिन्दू पंचांग 🪐",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vedic_dialog_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }

                // Center Showcase 360° Gemstone (Continuous Spin + Full Non-Clipped Diamond Rays - 2x Size)
                Box(
                    modifier = Modifier
                        .size(328.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    palette.glowPrimary.copy(alpha = 0.38f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    FacetedGemstoneCanvas(
                        graha = currentGraha,
                        sizeDp = 308,
                        isInteractive = true
                    )
                }

                // Today's Complete Hindu Panchang Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, palette.earningGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vedic_dialog_panchang_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Hindu Panchang",
                                    tint = palette.earningGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "आज का हिन्दू पंचांग (संवत् ${activePanchang.vikramSamvat})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.earningGold
                                )
                            }
                            IconButton(
                                onClick = onRefreshPanchang,
                                modifier = Modifier.testTag("panchang_refresh_btn")
                            ) {
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.glowPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh Panchang",
                                        tint = palette.glowPrimary
                                    )
                                }
                            }
                        }

                        PanchangRow("वार एवं दिनांक:", "${activePanchang.weekdayHi}, ${activePanchang.gregorianDateHi}")
                        PanchangRow(
                            "मास व तिथि:",
                            "${activePanchang.purnimantaMasaHi} • ${activePanchang.tithiNameHi}" +
                                if (activePanchang.isAdhikaMasa) " (अधिक मास)" else "",
                            highlight = activePanchang.isPurnima || activePanchang.isAmavasya,
                            highlightColor = palette.earningGold
                        )
                        PanchangRow("नक्षत्र व योग:", "${activePanchang.nakshatraNameHi} नक्षत्र • ${activePanchang.yogaNameHi} योग")
                        PanchangRow("सूर्य / चंद्र राशि:", "${activePanchang.sunRashiHi} / ${activePanchang.moonRashiHi}")

                        if (activePanchang.festivalsToday.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.earningGold.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, palette.earningGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = "🎉 आज का विशेष पर्व: ${activePanchang.festivalsToday.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.earningGold,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            PanchangRow("विशेष दिवस:", activePanchang.specialDayTagHi)
                        }

                        PanchangRow("अगली पूर्णिमा:", activePanchang.nextPurnimaDateHi)
                        PanchangRow("अगली अमावस्या:", activePanchang.nextAmavasyaDateHi)

                        if (activePanchang.upcomingEvents.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "आगामी प्रमुख पर्व व तिथियाँ:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.glowSecondary
                            )
                            activePanchang.upcomingEvents.take(5).forEach { ev ->
                                Text(
                                    text = "• ${ev.dateDisplayHi}: ${ev.titleHi}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                )
                            }
                        }

                        Text(
                            text = "स्रोत: ${activePanchang.sourceStatusHi}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onCardMuted,
                            fontSize = 10.sp
                        )
                        if (!syncError.isNullOrBlank()) {
                            Text(
                                text = "ℹ️ $syncError",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.earningGold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Graha & Gemstone Info Box
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${currentGraha.dayNameHi}: ${currentGraha.grahaNameHi}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.glowPrimary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(1.dp, palette.glowSecondary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "प्रधान रत्न: ${currentGraha.gemstoneNameHi} • उपरत्न: ${currentGraha.upratnaNameHi}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.earningGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "वैदिक महामंत्र: ${currentGraha.mantraHi}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "ग्रह कृपा व फल: ${currentGraha.blessingHi}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onCardMuted,
                        textAlign = TextAlign.Center
                    )
                }

                // 7-Day Quick Selector Strip
                Text(
                    text = "किसी भी दिन के रत्न रंग का प्रीव्यू देखें:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VedicCalendarRegistry.allGrahas.forEach { g ->
                        val isSel = g.themeId == currentGraha.themeId
                        val isToday = g.dayOfWeek == todayGraha.dayOfWeek
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) Color(g.primaryColorHex).copy(alpha = 0.30f) else palette.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSel) Color(g.primaryColorHex) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { onSelectTheme(g.themeId) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isToday) "${g.dayNameHi} (आज)" else g.dayNameHi,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = g.shortGemNameHi,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = Color(g.primaryColorHex),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Reset to Today Auto Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onSelectTheme(null)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.earningGold,
                            contentColor = Color(0xFF0F0800)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "☀️ आज के ग्रह पर रीसेट",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.cardSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("सम्पन्न ✓")
                    }
                }
            }
        }
    }
}

@Composable
private fun PanchangRow(
    label: String,
    value: String,
    highlight: Boolean = false,
    highlightColor: Color = Color.Unspecified
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (highlight && highlightColor != Color.Unspecified) highlightColor else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
