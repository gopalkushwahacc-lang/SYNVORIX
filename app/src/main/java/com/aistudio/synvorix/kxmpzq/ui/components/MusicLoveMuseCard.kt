package com.aistudio.synvorix.kxmpzq.ui.components

import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.synvorix.kxmpzq.R
import com.aistudio.synvorix.kxmpzq.media.MusicPlaybackState
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StudioPhotoAsset(
    val drawableRes: Int,
    val contentDescription: String
)

private val StudioNaturalGallery = listOf(
    StudioPhotoAsset(
        drawableRes = R.drawable.img_studio_red_saree_muse,
        contentDescription = "Natural heritage veranda portrait surrounded by garden blossoms"
    ),
    StudioPhotoAsset(
        drawableRes = R.drawable.img_studio_pink_garden_portraits,
        contentDescription = "Natural sunlit garden portraits amidst pink roses and green foliage"
    ),
    StudioPhotoAsset(
        drawableRes = R.drawable.img_studio_crimson_flora_portrait,
        contentDescription = "Natural outdoor garden arch portrait with red roses and greenery"
    )
)

/**
 * Shared Floral & Colorful Showcase Card for Video Studio, Music Studio, and YouTube Studio:
 * - Auto-rotates vibrant pink, crimson red, lush green, and multi-color floral themes every 30 minutes.
 * - Top line banner clearly displays www.prayag.com.
 * - Authentic DSLR-style outdoor & veranda photography surrounded by fresh colorful floral accents.
 */
@Composable
fun MusicLoveMuseCard(
    playbackState: MusicPlaybackState = MusicPlaybackState(),
    activeTrackTitle: String? = null,
    isComposing: Boolean = false,
    activeStudioLighting: SynvorixThemeId? = null,
    studioSlotIndex: Int = 0,
    studioCountdownSeconds: Int = 1800,
    studioBadgeTitle: String = "www.prayag.com",
    studioConsoleSubtitle: String = "HD Studio • Pink, Red & Green Floral Theme",
    onSelectStudioLighting: ((SynvorixThemeId?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val isLive = playbackState.isPlaying || isComposing

    // Null means follow the 30-min slot automatically; tapping switches photo immediately
    var manualPhotoOffset by rememberSaveable { mutableIntStateOf(-1) }
    val activePhotoIndex = if (manualPhotoOffset >= 0) {
        manualPhotoOffset % StudioNaturalGallery.size
    } else {
        studioSlotIndex.mod(StudioNaturalGallery.size)
    }
    val currentPhoto = StudioNaturalGallery[activePhotoIndex]

    val transition = rememberInfiniteTransition(label = "studio_floral_anim")
    val beatPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isLive) 1200 else 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beat_phase"
    )
    val floralPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "floral_sway"
    )

    val subtleBreath = if (isLive) {
        1.01f + 0.015f * kotlin.math.abs(sin(beatPhase * 2f))
    } else {
        1.0f + 0.006f * ((sin(beatPhase) + 1f) / 2f)
    }

    val minsLeft = (studioCountdownSeconds / 60).coerceAtLeast(0)
    val secsLeft = (studioCountdownSeconds % 60).coerceAtLeast(0)
    val countdownText = String.format("%02d:%02d", minsLeft, secsLeft)

    GlassHudCard(
        modifier = modifier
            .testTag("music_real_studio_stage_card")
            .drawBehind {
                if (size.width <= 1f || size.height <= 1f) return@drawBehind
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF3D8B).copy(alpha = 0.14f),
                            Color(0xFF00E676).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = (size.width * 0.85f).coerceAtLeast(1f)
                    )
                )
            },
        borderColor = palette.glowPrimary.copy(alpha = 0.78f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Status & Floral Palette Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0x55FF2442), Color(0x55FF3D8B))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = Color(0xFFFF4081).copy(alpha = 0.85f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    val pulseAlpha = (0.45f + 0.55f * kotlin.math.abs(sin(beatPhase * 2.5f))).coerceIn(0.35f, 1f)
                    Icon(
                        imageVector = Icons.Filled.FiberManualRecord,
                        contentDescription = "Studio Active",
                        tint = Color(0xFFFF2442).copy(alpha = pulseAlpha),
                        modifier = Modifier.size(9.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isLive) "LIVE STUDIO" else "STUDIO ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x3300E676),
                        border = BorderStroke(1.dp, Color(0x8800E676))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Park, contentDescription = null, tint = Color(0xFF69F0AE), modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("हरी बहार", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB9F6CA), fontSize = 10.sp)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x33FF3D8B),
                        border = BorderStroke(1.dp, Color(0x88FF4081))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.LocalFlorist, contentDescription = null, tint = Color(0xFFFF80AB), modifier = Modifier.size(11.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("फूलों की सजावट", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFC1E3), fontSize = 10.sp)
                        }
                    }
                }
            }

            // Main Visual Frame with www.prayag.com on Top Line & Natural Photography
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(226.dp)
                    .graphicsLayer {
                        scaleX = subtleBreath
                        scaleY = subtleBreath
                    }
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        BorderStroke(
                            2.2.dp,
                            Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFF3D8B), // Pink
                                    Color(0xFFFF2442), // Crimson Red
                                    Color(0xFF00E676), // Lush Green
                                    Color(0xFFFFD700), // Gold
                                    Color(0xFFE040FB), // Violet
                                    Color(0xFFFF3D8B)
                                )
                            )
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Crossfade(
                    targetState = currentPhoto,
                    animationSpec = tween(durationMillis = 700),
                    label = "studio_photo_fade"
                ) { photo ->
                    Image(
                        painter = painterResource(id = photo.drawableRes),
                        contentDescription = photo.contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle top and bottom shading for clean contrast without hiding the photo
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xA6140410),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color(0xBD08180E)
                                )
                            )
                        )
                )

                // Top Line Banner: www.prayag.com
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xCC3B061E),
                                    Color(0xCC5E0A26),
                                    Color(0xCC06331B)
                                )
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = studioBadgeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.6.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x44FFFFFF),
                            border = BorderStroke(1.dp, Color(0x88FFD700)),
                            modifier = Modifier
                                .clickable {
                                    manualPhotoOffset = (activePhotoIndex + 1) % StudioNaturalGallery.size
                                }
                                .testTag("switch_studio_photo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = "Switch Portrait",
                                    tint = Color(0xFFFFE082),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${activePhotoIndex + 1}/${StudioNaturalGallery.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                // Fresh Botanical Leaves & Colorful Flower Blooms Framing Corners (No Wedding Stage)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val w = size.width
                    val h = size.height

                    val corners = listOf(
                        Offset(18f, 48f) to Color(0xFFFF3D8B),
                        Offset(w - 18f, 48f) to Color(0xFFFF2442),
                        Offset(20f, h - 52f) to Color(0xFFE040FB),
                        Offset(w - 20f, h - 52f) to Color(0xFFFFB300)
                    )
                    corners.forEachIndexed { idx, (pt, flowerCol) ->
                        val swayX = pt.x + sin(floralPhase * 2f * PI + idx).toFloat() * 2.5f
                        val swayY = pt.y + cos(floralPhase * 2f * PI + idx).toFloat() * 2.0f
                        // Green leaves
                        for (l in 0 until 3) {
                            val la = Math.toRadians((l * 120.0) + (idx * 30.0))
                            drawCircle(
                                color = Color(0xFF00E676).copy(alpha = 0.72f),
                                radius = 5.5f,
                                center = Offset(
                                    swayX + cos(la).toFloat() * 9.5f,
                                    swayY + sin(la).toFloat() * 9.5f
                                )
                            )
                        }
                        // 5 colorful petals
                        for (p in 0 until 5) {
                            val pa = Math.toRadians((p * 72.0) + floralPhase * 30.0)
                            drawCircle(
                                color = flowerCol.copy(alpha = 0.88f),
                                radius = 4.6f,
                                center = Offset(
                                    swayX + cos(pa).toFloat() * 5.8f,
                                    swayY + sin(pa).toFloat() * 5.8f
                                )
                            )
                        }
                        drawCircle(
                            color = Color(0xFFFFE57F),
                            radius = 2.6f,
                            center = Offset(swayX, swayY)
                        )
                    }

                    // Thin glowing vine accent curve under the top bar
                    val vinePath = Path().apply {
                        moveTo(0f, 34f)
                        quadraticBezierTo(w * 0.5f, 40f, w, 34f)
                    }
                    drawPath(
                        path = vinePath,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFF3D8B),
                                Color(0xFF00E676),
                                Color(0xFFFFD700),
                                Color(0xFFFF2442)
                            )
                        ),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                    )
                }

                // Bottom Status & Reactive Equalizer Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (playbackState.isPlaying && !activeTrackTitle.isNullOrBlank()) {
                                "NOW PLAYING: $activeTrackTitle"
                            } else {
                                studioConsoleSubtitle
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF69F0AE),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "48kHz Hi-Fi • Natural Floral Studio",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFD54F),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.height(22.dp)
                    ) {
                        val barColors = listOf(
                            Color(0xFFFF3D8B),
                            Color(0xFFFF2442),
                            Color(0xFF00E676),
                            Color(0xFFFFD700),
                            Color(0xFFE040FB),
                            Color(0xFF00E5FF)
                        )
                        for (bar in 0 until 9) {
                            val wave = sin(beatPhase * (if (isLive) 2.2f else 1f) + bar * 0.65f)
                            val barRatio = if (isLive) {
                                (0.30f + 0.70f * kotlin.math.abs(wave)).coerceIn(0.24f, 1f)
                            } else {
                                (0.22f + 0.28f * ((wave + 1f) / 2f)).coerceIn(0.18f, 0.55f)
                            }
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height((22f * barRatio).dp)
                                    .clip(CircleShape)
                                    .background(barColors[bar % barColors.size])
                            )
                        }
                    }
                }
            }

            // 30-Minute Automatic Background Rotation & Quick Color Selectors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0x3D4A0724),
                                Color(0x3D07331B)
                            )
                        ),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(1.dp, palette.glowPrimary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "30 Minute Auto Background",
                            tint = palette.earningGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "हर 30 मिनट में ऑटो बैकग्राउंड चेंज",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.glowPrimary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (activeStudioLighting == null) "ऑटो • $countdownText" else "मैन्युअल रंग",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "Video, Music और YouTube Studio का रंग-बिरंगा फूलों वाला बैकग्राउंड हर 30 मिनट में अपने आप बदलता है:",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onCardMuted,
                    fontSize = 11.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioLightingChip(
                        title = "🕒 ऑटो (30 मिनट)",
                        glowColor = palette.earningGold,
                        selected = activeStudioLighting == null,
                        onClick = { onSelectStudioLighting?.invoke(null) }
                    )
                    StudioLightingChip(
                        title = "🌸 गुलाबी बहार",
                        glowColor = Color(0xFFFF3D8B),
                        selected = activeStudioLighting == SynvorixThemeId.STUDIO_ROSE_GOLD || activeStudioLighting == SynvorixThemeId.LOVE,
                        onClick = { onSelectStudioLighting?.invoke(SynvorixThemeId.STUDIO_ROSE_GOLD) }
                    )
                    StudioLightingChip(
                        title = "🌺 लाल गुलाब",
                        glowColor = Color(0xFFFF2442),
                        selected = activeStudioLighting == SynvorixThemeId.STUDIO_CRIMSON_FLORA,
                        onClick = { onSelectStudioLighting?.invoke(SynvorixThemeId.STUDIO_CRIMSON_FLORA) }
                    )
                    StudioLightingChip(
                        title = "🌿 हरी हरियाली",
                        glowColor = Color(0xFF00E676),
                        selected = activeStudioLighting == SynvorixThemeId.STUDIO_EMERALD,
                        onClick = { onSelectStudioLighting?.invoke(SynvorixThemeId.STUDIO_EMERALD) }
                    )
                    StudioLightingChip(
                        title = "💐 रंग-बिरंगा",
                        glowColor = Color(0xFFFF4081),
                        selected = activeStudioLighting == SynvorixThemeId.STUDIO_RAINBOW_GARDEN,
                        onClick = { onSelectStudioLighting?.invoke(SynvorixThemeId.STUDIO_RAINBOW_GARDEN) }
                    )
                    StudioLightingChip(
                        title = "🌻 स्वर्ण बहार",
                        glowColor = Color(0xFFFFD700),
                        selected = activeStudioLighting == SynvorixThemeId.STUDIO_GOLD,
                        onClick = { onSelectStudioLighting?.invoke(SynvorixThemeId.STUDIO_GOLD) }
                    )
                    StudioLightingChip(
                        title = "✨ जामुनी",
                        glowColor = Color(0xFFE040FB),
                        selected = activeStudioLighting == SynvorixThemeId.STUDIO_AMETHYST,
                        onClick = { onSelectStudioLighting?.invoke(SynvorixThemeId.STUDIO_AMETHYST) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioLightingChip(
    title: String,
    glowColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) glowColor.copy(alpha = 0.30f) else Color(0x33000000),
        border = BorderStroke(
            1.dp,
            if (selected) glowColor else glowColor.copy(alpha = 0.40f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag("lighting_chip_${title.take(6)}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(glowColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.88f)
            )
        }
    }
}
