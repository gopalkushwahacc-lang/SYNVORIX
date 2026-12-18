package com.aistudio.synvorix.kxmpzq.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId

@Immutable
data class SynvorixPalette(
    val themeId: SynvorixThemeId,
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val earningGold: Color,
    val successGreen: Color,
    val dangerRed: Color,
    val onCardMuted: Color
)

private val DefaultPalette = SynvorixPalette(
    themeId = SynvorixThemeId.JARVIS,
    isDark = true,
    bgTop = Color(0xFF050B18),
    bgBottom = Color(0xFF0B162C),
    cardSurface = Color(0xCC0F1E38),
    cardBorder = Color(0x4D00E5FF),
    glowPrimary = Color(0xFF00E5FF),
    glowSecondary = Color(0xFFFFC857),
    earningGold = Color(0xFFFFD166),
    successGreen = Color(0xFF2CEAA3),
    dangerRed = Color(0xFFFF5C7A),
    onCardMuted = Color(0xFF9CB4D4)
)

val LocalSynvorixPalette = compositionLocalOf { DefaultPalette }

private fun rawPaletteFor(themeId: SynvorixThemeId): SynvorixPalette = when (themeId) {
    SynvorixThemeId.JARVIS -> DefaultPalette
    SynvorixThemeId.MAYA -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF140824),
        bgBottom = Color(0xFF230E3B),
        cardSurface = Color(0xCC24113B),
        cardBorder = Color(0x4DE066FF),
        glowPrimary = Color(0xFFE066FF),
        glowSecondary = Color(0xFFFF75B5),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF3BF4C5),
        dangerRed = Color(0xFFFF5C8A),
        onCardMuted = Color(0xFFC8AFE6)
    )
    SynvorixThemeId.LOVE -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF280414),
        bgBottom = Color(0xFF4D0B28),
        cardSurface = Color(0xD43D0B22),
        cardBorder = Color(0x75FF4D94),
        glowPrimary = Color(0xFFFF3D8B),
        glowSecondary = Color(0xFFFFA6CA),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF38E8A5),
        dangerRed = Color(0xFFFF3358),
        onCardMuted = Color(0xFFF5C0D4)
    )
    SynvorixThemeId.HACKER -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF010804),
        bgBottom = Color(0xFF04170B),
        cardSurface = Color(0xE0051B0C),
        cardBorder = Color(0x6600FF66),
        glowPrimary = Color(0xFF00FF66),
        glowSecondary = Color(0xFF88FFBB),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF00FF66),
        dangerRed = Color(0xFFFF4D5E),
        onCardMuted = Color(0xFF7FD9A2)
    )
    SynvorixThemeId.CYBERPUNK_NEON -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF0E031A),
        bgBottom = Color(0xFF1F0736),
        cardSurface = Color(0xD91A0830),
        cardBorder = Color(0x66FF2AF5),
        glowPrimary = Color(0xFFFF2AF5),
        glowSecondary = Color(0xFF00F5FF),
        earningGold = Color(0xFFFFE047),
        successGreen = Color(0xFF00FF9D),
        dangerRed = Color(0xFFFF3B6B),
        onCardMuted = Color(0xFFD5A8F7)
    )
    SynvorixThemeId.DARK_BLOOD_RED -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF120205),
        bgBottom = Color(0xFF28050B),
        cardSurface = Color(0xDC22060B),
        cardBorder = Color(0x66FF2442),
        glowPrimary = Color(0xFFFF2442),
        glowSecondary = Color(0xFFFF9A3C),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF3BF4A8),
        dangerRed = Color(0xFFFF4D6D),
        onCardMuted = Color(0xFFE6A1AC)
    )
    SynvorixThemeId.COMPUTER_MASTER -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF030A1C),
        bgBottom = Color(0xFF071B3D),
        cardSurface = Color(0xCC0A1D42),
        cardBorder = Color(0x552979FF),
        glowPrimary = Color(0xFF3D9BFF),
        glowSecondary = Color(0xFF00F0FF),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF2CEAA3),
        dangerRed = Color(0xFFFF5C7A),
        onCardMuted = Color(0xFF90B8F8)
    )
    SynvorixThemeId.ENERGY -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF190B02),
        bgBottom = Color(0xFF2E1504),
        cardSurface = Color(0xCC331806),
        cardBorder = Color(0x55FF9F1C),
        glowPrimary = Color(0xFFFF9F1C),
        glowSecondary = Color(0xFFFFE047),
        earningGold = Color(0xFFFFE047),
        successGreen = Color(0xFF34E89E),
        dangerRed = Color(0xFFFF4B5C),
        onCardMuted = Color(0xFFEBC294)
    )
    SynvorixThemeId.NIGHT -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF040510),
        bgBottom = Color(0xFF0C102B),
        cardSurface = Color(0xCC111638),
        cardBorder = Color(0x4D7B8CDE),
        glowPrimary = Color(0xFF8FA4FF),
        glowSecondary = Color(0xFF64DFDF),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF2CEAA3),
        dangerRed = Color(0xFFFF5C7A),
        onCardMuted = Color(0xFFA7B3E0)
    )
    SynvorixThemeId.DAY -> SynvorixPalette(
        themeId = themeId,
        isDark = false,
        bgTop = Color(0xFFF3F7FD),
        bgBottom = Color(0xFFE3ECFA),
        cardSurface = Color(0xF2FFFFFF),
        cardBorder = Color(0x331D5FD6),
        glowPrimary = Color(0xFF1356D6),
        glowSecondary = Color(0xFF0096C7),
        earningGold = Color(0xFFD48806),
        successGreen = Color(0xFF0F9D58),
        dangerRed = Color(0xFFD93025),
        onCardMuted = Color(0xFF536682)
    )
    SynvorixThemeId.STUDIO_GOLD -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF170E02),
        bgBottom = Color(0xFF2C1C04),
        cardSurface = Color(0xDE281804),
        cardBorder = Color(0x80FFD700),
        glowPrimary = Color(0xFFFFD700),
        glowSecondary = Color(0xFFFFB300),
        earningGold = Color(0xFFFFE047),
        successGreen = Color(0xFF2CEAA3),
        dangerRed = Color(0xFFFF5C7A),
        onCardMuted = Color(0xFFE2CFA0)
    )
    SynvorixThemeId.STUDIO_SAPPHIRE -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF040D24),
        bgBottom = Color(0xFF081845),
        cardSurface = Color(0xDE0B1E4E),
        cardBorder = Color(0x8000E5FF),
        glowPrimary = Color(0xFF00E5FF),
        glowSecondary = Color(0xFF2979FF),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF2CEAA3),
        dangerRed = Color(0xFFFF5C7A),
        onCardMuted = Color(0xFFA5C8FD)
    )
    SynvorixThemeId.STUDIO_ROSE_GOLD -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF36051D),
        bgBottom = Color(0xFF630A35),
        cardSurface = Color(0xDB460826),
        cardBorder = Color(0x8CFF4081),
        glowPrimary = Color(0xFFFF3D8B),
        glowSecondary = Color(0xFFFF9EC4),
        earningGold = Color(0xFFFFE047),
        successGreen = Color(0xFF38E8A5),
        dangerRed = Color(0xFFFF3358),
        onCardMuted = Color(0xFFF9C8DC)
    )
    SynvorixThemeId.STUDIO_EMERALD -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF031F10),
        bgBottom = Color(0xFF063D20),
        cardSurface = Color(0xDB07361C),
        cardBorder = Color(0x8C00E676),
        glowPrimary = Color(0xFF00E676),
        glowSecondary = Color(0xFF76FF03),
        earningGold = Color(0xFFFFD740),
        successGreen = Color(0xFF00FF66),
        dangerRed = Color(0xFFFF4D5E),
        onCardMuted = Color(0xFFA8EBC6)
    )
    SynvorixThemeId.STUDIO_AMETHYST -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF1D0433),
        bgBottom = Color(0xFF36085E),
        cardSurface = Color(0xDB2E084E),
        cardBorder = Color(0x8CD500F9),
        glowPrimary = Color(0xFFE040FB),
        glowSecondary = Color(0xFF00E5FF),
        earningGold = Color(0xFFFFE047),
        successGreen = Color(0xFF3BF4C5),
        dangerRed = Color(0xFFFF5C8A),
        onCardMuted = Color(0xFFDAB3FF)
    )
    SynvorixThemeId.STUDIO_CRIMSON_FLORA -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF2B030A),
        bgBottom = Color(0xFF570715),
        cardSurface = Color(0xDB420611),
        cardBorder = Color(0x8CFF2442),
        glowPrimary = Color(0xFFFF2442),
        glowSecondary = Color(0xFFFF7597),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF3BF4A8),
        dangerRed = Color(0xFFFF4D6D),
        onCardMuted = Color(0xFFF5B7C1)
    )
    SynvorixThemeId.STUDIO_RAINBOW_GARDEN -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF2B0622),
        bgBottom = Color(0xFF09321C),
        cardSurface = Color(0xDB240C24),
        cardBorder = Color(0x8CFF4081),
        glowPrimary = Color(0xFFFF4081),
        glowSecondary = Color(0xFF00E676),
        earningGold = Color(0xFFFFD700),
        successGreen = Color(0xFF00FF7F),
        dangerRed = Color(0xFFFF3D5E),
        onCardMuted = Color(0xFFF5CBE0)
    )
    // 7 Vedic Planetary Palace Palettes (No Plain Gray or White)
    SynvorixThemeId.VEDIC_SUN_RUBY -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF220308),
        bgBottom = Color(0xFF400610),
        cardSurface = Color(0xE838050D),
        cardBorder = Color(0x99FF2A42),
        glowPrimary = Color(0xFFFF2A42),
        glowSecondary = Color(0xFFFFB300),
        earningGold = Color(0xFFFFD700),
        successGreen = Color(0xFF2CEAA3),
        dangerRed = Color(0xFFFF334B),
        onCardMuted = Color(0xFFF7BDC7)
    )
    SynvorixThemeId.VEDIC_MOON_PEARL -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF040E1B),
        bgBottom = Color(0xFF091C35),
        cardSurface = Color(0xE80E2648),
        cardBorder = Color(0x9980D8FF),
        glowPrimary = Color(0xFF80D8FF),
        glowSecondary = Color(0xFFE0F7FA),
        earningGold = Color(0xFFFFD166),
        successGreen = Color(0xFF00E676),
        dangerRed = Color(0xFFFF5252),
        onCardMuted = Color(0xFFB3E5FC)
    )
    SynvorixThemeId.VEDIC_MARS_CORAL -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF240406),
        bgBottom = Color(0xFF48080C),
        cardSurface = Color(0xE83A070B),
        cardBorder = Color(0x99FF3D00),
        glowPrimary = Color(0xFFFF3D00),
        glowSecondary = Color(0xFFFF9100),
        earningGold = Color(0xFFFFC107),
        successGreen = Color(0xFF00E676),
        dangerRed = Color(0xFFFF1744),
        onCardMuted = Color(0xFFFFCDD2)
    )
    SynvorixThemeId.VEDIC_MERCURY_EMERALD -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF02160C),
        bgBottom = Color(0xFF052B18),
        cardSurface = Color(0xE807301C),
        cardBorder = Color(0x9900E676),
        glowPrimary = Color(0xFF00E676),
        glowSecondary = Color(0xFF69F0AE),
        earningGold = Color(0xFFFFD700),
        successGreen = Color(0xFF00FF66),
        dangerRed = Color(0xFFFF5252),
        onCardMuted = Color(0xFFA7F3D0)
    )
    SynvorixThemeId.VEDIC_JUPITER_SAPPHIRE -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF180F02),
        bgBottom = Color(0xFF332004),
        cardSurface = Color(0xE82C1B04),
        cardBorder = Color(0x99FFD700),
        glowPrimary = Color(0xFFFFD700),
        glowSecondary = Color(0xFFFFAB00),
        earningGold = Color(0xFFFFE082),
        successGreen = Color(0xFF00E676),
        dangerRed = Color(0xFFFF5252),
        onCardMuted = Color(0xFFFFE082)
    )
    SynvorixThemeId.VEDIC_VENUS_DIAMOND -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF1E0318),
        bgBottom = Color(0xFF3C0730),
        cardSurface = Color(0xE8330628),
        cardBorder = Color(0x99FF4081),
        glowPrimary = Color(0xFFFF4081),
        glowSecondary = Color(0xFFE040FB),
        earningGold = Color(0xFFFFD700),
        successGreen = Color(0xFF00E5FF),
        dangerRed = Color(0xFFFF1744),
        onCardMuted = Color(0xFFF8BBD0)
    )
    SynvorixThemeId.VEDIC_SATURN_BLUE_SAPPHIRE -> SynvorixPalette(
        themeId = themeId,
        isDark = true,
        bgTop = Color(0xFF03081E),
        bgBottom = Color(0xFF07123F),
        cardSurface = Color(0xE80A194D),
        cardBorder = Color(0x992979FF),
        glowPrimary = Color(0xFF2979FF),
        glowSecondary = Color(0xFF00E5FF),
        earningGold = Color(0xFFFFD700),
        successGreen = Color(0xFF00E676),
        dangerRed = Color(0xFFFF5252),
        onCardMuted = Color(0xFFBBDEFB)
    )
}

private fun buildColorScheme(palette: SynvorixPalette): ColorScheme {
    return if (palette.isDark) {
        darkColorScheme(
            primary = palette.glowPrimary,
            onPrimary = Color(0xFF04101B),
            primaryContainer = palette.glowPrimary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = palette.glowSecondary,
            onSecondary = Color(0xFF0B111C),
            secondaryContainer = palette.glowSecondary.copy(alpha = 0.18f),
            onSecondaryContainer = Color.White,
            tertiary = palette.earningGold,
            background = palette.bgTop,
            onBackground = Color(0xFFF4F7FC),
            surface = palette.cardSurface,
            onSurface = Color(0xFFF4F7FC),
            surfaceVariant = palette.bgBottom,
            onSurfaceVariant = palette.onCardMuted,
            outline = palette.cardBorder,
            error = palette.dangerRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.glowPrimary,
            onPrimary = Color.White,
            primaryContainer = palette.glowPrimary.copy(alpha = 0.12f),
            onPrimaryContainer = Color(0xFF0B1E40),
            secondary = palette.glowSecondary,
            onSecondary = Color.White,
            secondaryContainer = palette.glowSecondary.copy(alpha = 0.14f),
            onSecondaryContainer = Color(0xFF092536),
            tertiary = palette.earningGold,
            background = palette.bgTop,
            onBackground = Color(0xFF0E1B30),
            surface = palette.cardSurface,
            onSurface = Color(0xFF0E1B30),
            surfaceVariant = Color(0xFFEAF0FA),
            onSurfaceVariant = palette.onCardMuted,
            outline = palette.cardBorder,
            error = palette.dangerRed,
            onError = Color.White
        )
    }
}

@Composable
fun SynvorixTheme(
    themeId: SynvorixThemeId = SynvorixThemeId.JARVIS,
    customBgColor: Color? = null,
    customAccentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val target = remember(themeId, customBgColor, customAccentColor) {
        val base = rawPaletteFor(themeId)
        val accent = customAccentColor ?: base.glowPrimary
        if (customBgColor != null) {
            val isDarkBg = customBgColor.luminance() < 0.45f
            val derivedBottom = if (isDarkBg) {
                lerp(customBgColor, Color.Black, 0.36f)
            } else {
                lerp(customBgColor, Color(0xFFD5E1F5), 0.35f)
            }
            val derivedSurface = if (isDarkBg) {
                lerp(customBgColor, Color.Black, 0.22f).copy(alpha = 0.88f)
            } else {
                Color(0xF2FFFFFF)
            }
            base.copy(
                isDark = isDarkBg,
                bgTop = customBgColor,
                bgBottom = derivedBottom,
                cardSurface = derivedSurface,
                cardBorder = accent.copy(alpha = 0.52f),
                glowPrimary = accent,
                onCardMuted = if (isDarkBg) Color(0xFFD9E4F5) else Color(0xFF475B75)
            )
        } else if (customAccentColor != null) {
            base.copy(
                glowPrimary = customAccentColor,
                cardBorder = customAccentColor.copy(alpha = 0.52f)
            )
        } else {
            base
        }
    }
    val animSpec = remember {
        tween<Color>(
            durationMillis = 1200,
            easing = androidx.compose.animation.core.FastOutSlowInEasing
        )
    }

    val bgTop by animateColorAsState(target.bgTop, animSpec, label = "bgTop")
    val bgBottom by animateColorAsState(target.bgBottom, animSpec, label = "bgBottom")
    val cardSurface by animateColorAsState(target.cardSurface, animSpec, label = "cardSurface")
    val cardBorder by animateColorAsState(target.cardBorder, animSpec, label = "cardBorder")
    val glowPrimary by animateColorAsState(target.glowPrimary, animSpec, label = "glowPrimary")
    val glowSecondary by animateColorAsState(target.glowSecondary, animSpec, label = "glowSecondary")
    val earningGold by animateColorAsState(target.earningGold, animSpec, label = "earningGold")
    val successGreen by animateColorAsState(target.successGreen, animSpec, label = "successGreen")
    val dangerRed by animateColorAsState(target.dangerRed, animSpec, label = "dangerRed")
    val onCardMuted by animateColorAsState(target.onCardMuted, animSpec, label = "onCardMuted")

    val animatedPalette = remember(
        themeId,
        target.isDark,
        bgTop,
        bgBottom,
        cardSurface,
        cardBorder,
        glowPrimary,
        glowSecondary,
        earningGold,
        successGreen,
        dangerRed,
        onCardMuted
    ) {
        SynvorixPalette(
            themeId = themeId,
            isDark = target.isDark,
            bgTop = bgTop,
            bgBottom = bgBottom,
            cardSurface = cardSurface,
            cardBorder = cardBorder,
            glowPrimary = glowPrimary,
            glowSecondary = glowSecondary,
            earningGold = earningGold,
            successGreen = successGreen,
            dangerRed = dangerRed,
            onCardMuted = onCardMuted
        )
    }

    val colorScheme = remember(animatedPalette) { buildColorScheme(animatedPalette) }

    CompositionLocalProvider(LocalSynvorixPalette provides animatedPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SynvorixTypography,
            content = content
        )
    }
}
