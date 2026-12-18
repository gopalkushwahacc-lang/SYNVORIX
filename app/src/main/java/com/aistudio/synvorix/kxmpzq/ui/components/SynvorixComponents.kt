package com.aistudio.synvorix.kxmpzq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.ui.theme.JetBrainsMonoFontFamily
import com.aistudio.synvorix.kxmpzq.ui.theme.LocalSynvorixPalette
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import kotlinx.coroutines.delay

@Composable
fun GlassHudCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalSynvorixPalette.current
    val baseModifier = modifier.fillMaxWidth()
    val clickableModifier = if (onClick != null) {
        baseModifier.clickable(onClick = onClick)
    } else {
        baseModifier
    }

    val borderStroke = if (borderColor != null) {
        BorderStroke(1.2.dp, borderColor)
    } else {
        BorderStroke(
            1.1.dp,
            Brush.linearGradient(
                colors = listOf(
                    palette.glowPrimary.copy(alpha = 0.55f),
                    palette.glowSecondary.copy(alpha = 0.28f),
                    palette.cardBorder
                )
            )
        )
    }

    Card(
        modifier = clickableModifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.cardSurface
        ),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ThemeSelectorStrip(
    activeTheme: SynvorixThemeId,
    onSelectTheme: (SynvorixThemeId) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(SynvorixThemeId.entries) { theme ->
            val selected = theme == activeTheme
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.glowPrimary.copy(alpha = 0.22f) else palette.cardSurface,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) palette.glowPrimary else palette.cardBorder
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onSelectTheme(theme) }
                    .testTag("theme_chip_${theme.name}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(text = theme.emoji, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = theme.titleEn,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.glowPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun LanguagePillRow(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppLanguage.entries.forEach { lang ->
            val isSel = lang == selected
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSel) palette.glowPrimary else palette.cardSurface,
                border = BorderStroke(1.dp, if (isSel) palette.glowPrimary else palette.cardBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(lang) }
                    .testTag("lang_chip_${lang.name}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = lang.shortCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun PulsingStatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun rememberSyncedEpochMillis(): Long {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            val msIntoSecond = current % 1000L
            val delayMs = (1000L - msIntoSecond).coerceIn(50L, 1000L) + 10L
            delay(delayMs)
        }
    }
    return nowMillis
}

/**
 * Automatically updates the active IST calendar date key ("yyyy-MM-dd")
 * right at 12:00:00 AM IST midnight AND whenever the app resumes from background.
 */
@Composable
fun rememberIstDayKey(): String {
    var dayKey by remember { mutableStateOf(ApexDateTimeUtils.currentIstDateKey()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val fresh = ApexDateTimeUtils.currentIstDateKey()
                if (dayKey != fresh) dayKey = fresh
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val fresh = ApexDateTimeUtils.currentIstDateKey()
            if (dayKey != fresh) dayKey = fresh
            val waitMs = ApexDateTimeUtils.millisUntilNextMidnight(System.currentTimeMillis())
                .coerceIn(1_000L, 30_000L)
            delay(waitMs)
        }
    }
    return dayKey
}

@Composable
fun ApexLiveClockBar(
    language: AppLanguage = AppLanguage.HINGLISH,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val nowMillis = rememberSyncedEpochMillis()
    val timeText = ApexDateTimeUtils.formatTime12Hour(nowMillis)
    val dateText = ApexDateTimeUtils.formatFullDate(nowMillis, language)
    val dayKey = ApexDateTimeUtils.currentIstDateKey(nowMillis)
    val panchangInfo = remember(dayKey) {
        com.aistudio.synvorix.kxmpzq.panchang.PanchangRepository.getInstance(context).refreshForTodaySync(nowMillis)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_clock_bar"),
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSurface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.glowPrimary.copy(alpha = 0.55f),
                    palette.glowSecondary.copy(alpha = 0.45f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = "Current Day and Date",
                        tint = palette.glowSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("live_clock_date")
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.glowPrimary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.45f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "12-Hour Live Clock",
                            tint = palette.glowPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = timeText,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.glowPrimary,
                            maxLines = 1,
                            modifier = Modifier.testTag("live_clock_time")
                        )
                    }
                }
            }

            // Live Hindu Panchang Strip (Month, Paksha/Tithi, Nakshatra & Festival/Purnima/Amavasya)
            val festBanner = panchangInfo.festivalsToday.firstOrNull()
            val panchangSummary = buildString {
                append("🕉️ ${panchangInfo.purnimantaMasaHi} • ${panchangInfo.tithiNameHi} • ${panchangInfo.nakshatraNameHi}")
                if (!festBanner.isNullOrBlank()) {
                    append(" 🎉 $festBanner")
                } else if (panchangInfo.isPurnima) {
                    append(" 🌕 पूर्णिमा")
                } else if (panchangInfo.isAmavasya) {
                    append(" 🌑 अमावस्या")
                }
            }
            Text(
                text = panchangSummary,
                style = MaterialTheme.typography.labelSmall,
                color = if (!festBanner.isNullOrBlank() || panchangInfo.isPurnima || panchangInfo.isAmavasya) {
                    palette.earningGold
                } else {
                    palette.glowSecondary
                },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("live_clock_panchang")
            )
        }
    }
}

@Composable
fun ApexLiveClockPill(
    language: AppLanguage = AppLanguage.HINGLISH,
    modifier: Modifier = Modifier
) {
    val palette = LocalSynvorixPalette.current
    val nowMillis = rememberSyncedEpochMillis()
    val timeText = ApexDateTimeUtils.formatTime12Hour(nowMillis)
    val dateText = ApexDateTimeUtils.formatFullDate(nowMillis, language)

    Text(
        text = "$dateText • $timeText",
        fontFamily = JetBrainsMonoFontFamily,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = palette.glowPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("live_clock_compact")
    )
}

fun formatSecondsToMmSs(totalSeconds: Int): String =
    ApexDateTimeUtils.formatCountdown(totalSeconds)

fun formatInr(amount: Double): String {
    return "₹%,.0f".format(amount)
}
