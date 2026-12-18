package com.aistudio.synvorix.kxmpzq.util

import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Centralized 12-hour AM/PM time, 00-59 seconds, countdown, and automatic
 * Day / Date / Month / Year formatting utilities for APEX.
 */
object ApexDateTimeUtils {

    private val HINDI_DAYS = mapOf(
        Calendar.SUNDAY to "रविवार",
        Calendar.MONDAY to "सोमवार",
        Calendar.TUESDAY to "मंगलवार",
        Calendar.WEDNESDAY to "बुधवार",
        Calendar.THURSDAY to "गुरुवार",
        Calendar.FRIDAY to "शुक्रवार",
        Calendar.SATURDAY to "शनिवार"
    )

    private val HINDI_MONTHS = mapOf(
        Calendar.JANUARY to "जनवरी",
        Calendar.FEBRUARY to "फरवरी",
        Calendar.MARCH to "मार्च",
        Calendar.APRIL to "अप्रैल",
        Calendar.MAY to "मई",
        Calendar.JUNE to "जून",
        Calendar.JULY to "जुलाई",
        Calendar.AUGUST to "अगस्त",
        Calendar.SEPTEMBER to "सितंबर",
        Calendar.OCTOBER to "अक्टूबर",
        Calendar.NOVEMBER to "नवंबर",
        Calendar.DECEMBER to "दिसंबर"
    )

    private val LEGACY_24H_HMS_REGEX = Regex("^(\\d{1,2}):(\\d{2}):(\\d{2})$")
    private val LEGACY_24H_HM_REGEX = Regex(".*?(\\d{1,2}):(\\d{2})(?!\\s*(?i)(AM|PM)).*")

    val IST_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    fun currentIstDateKey(
        millis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = IST_TIMEZONE
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }
        return fmt.format(Date(millis))
    }

    fun millisUntilNextMidnight(
        millis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = IST_TIMEZONE
    ): Long {
        val nextMidnight = Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return (nextMidnight.timeInMillis - millis).coerceAtLeast(1_000L)
    }

    /**
     * Always formats in strict 12-hour clock with seconds 00..59 and AM/PM, e.g. "02:53:09 PM".
     */
    fun formatTime12Hour(
        millis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = IST_TIMEZONE
    ): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale.ENGLISH).apply {
            this.timeZone = timeZone
        }
        return fmt.format(Date(millis)).uppercase(Locale.ENGLISH)
    }

    /**
     * Formats short 12-hour clock without seconds, e.g. "02:53 PM".
     */
    fun formatShortTime12Hour(
        millis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = IST_TIMEZONE
    ): String {
        val fmt = SimpleDateFormat("hh:mm a", Locale.ENGLISH).apply {
            this.timeZone = timeZone
        }
        return fmt.format(Date(millis)).uppercase(Locale.ENGLISH)
    }

    /**
     * Formats full Day, Date, Month, and Year cleanly, e.g.:
     * - EN / HINGLISH: "Sunday, 06 Dec 2026"
     * - HI: "रविवार, 06 दिसंबर 2026"
     */
    fun formatFullDate(
        millis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.HINGLISH,
        timeZone: TimeZone = IST_TIMEZONE
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        if (language == AppLanguage.HI) {
            val dayName = HINDI_DAYS[cal.get(Calendar.DAY_OF_WEEK)] ?: "रविवार"
            val dateNum = "%02d".format(Locale.ENGLISH, cal.get(Calendar.DAY_OF_MONTH))
            val monthName = HINDI_MONTHS[cal.get(Calendar.MONTH)] ?: "जनवरी"
            val yearNum = cal.get(Calendar.YEAR)
            return "$dayName, $dateNum $monthName $yearNum"
        }
        val fmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.ENGLISH).apply {
            this.timeZone = timeZone
        }
        return fmt.format(Date(millis))
    }

    /**
     * Formats Day, Date, Month, Year + 12-hour time with seconds & AM/PM.
     */
    fun formatDateTime12Hour(
        millis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.HINGLISH,
        timeZone: TimeZone = IST_TIMEZONE
    ): String {
        return "${formatFullDate(millis, language, timeZone)} • ${formatTime12Hour(millis, timeZone)}"
    }

    /**
     * Compact date + 12h AM/PM timestamp for log cards, e.g. "Sun, 06 Dec 2026 • 02:53 PM".
     */
    fun formatShortDateTime12Hour(
        millis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = IST_TIMEZONE
    ): String {
        val fmt = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm a", Locale.ENGLISH).apply {
            this.timeZone = timeZone
        }
        return fmt.format(Date(millis))
    }

    /**
     * Formats countdown / playback duration with seconds strictly in 00..59:
     * - >= 3600s -> "HH:MM:SS" (e.g. 3600 -> "01:00:00", never "60:00")
     * - < 3600s  -> "MM:SS"    (e.g. 3599 -> "59:59", 90 -> "01:30", 0 -> "00:00")
     */
    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            "%02d:%02d:%02d".format(Locale.ENGLISH, hours, mins, secs)
        } else {
            "%02d:%02d".format(Locale.ENGLISH, mins, secs)
        }
    }

    /**
     * Converts a 24-hour (0..23) + minute (0..59) slot to 12-hour AM/PM label, e.g. "07:00 PM IST".
     */
    fun format12HourFrom24(hour24: Int, minute: Int, zoneSuffix: String = "IST"): String {
        val h24 = hour24.coerceIn(0, 23)
        val min = minute.coerceIn(0, 59)
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        val base = "%02d:%02d %s".format(Locale.ENGLISH, h12, min, amPm)
        return if (zoneSuffix.isNotBlank()) "$base $zoneSuffix" else base
    }

    /**
     * Ensures SEO / Schedule time labels are always displayed in 12-hour AM/PM format.
     */
    fun normalizeTo12HourLabel(
        rawLabel: String,
        fallbackHour24: Int = 19,
        fallbackMinute: Int = 0,
        zoneSuffix: String = "IST"
    ): String {
        val trimmed = rawLabel.trim()
        if (trimmed.isBlank()) return format12HourFrom24(fallbackHour24, fallbackMinute, zoneSuffix)

        val hasAmPm = trimmed.contains("AM", ignoreCase = true) || trimmed.contains("PM", ignoreCase = true)
        if (hasAmPm) {
            return trimmed
                .replace(Regex("\\bam\\b", RegexOption.IGNORE_CASE), "AM")
                .replace(Regex("\\bpm\\b", RegexOption.IGNORE_CASE), "PM")
        }

        val match24 = LEGACY_24H_HM_REGEX.matchEntire(trimmed)
        if (match24 != null) {
            val h = match24.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: fallbackHour24
            val m = match24.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: fallbackMinute
            return format12HourFrom24(h, m, zoneSuffix)
        }
        return format12HourFrom24(fallbackHour24, fallbackMinute, zoneSuffix)
    }

    /**
     * Converts any legacy persisted 24-hour "HH:mm:ss" label into "hh:mm:ss AM/PM".
     */
    fun normalizeLegacyTimeLabel(rawLabel: String): String {
        val trimmed = rawLabel.trim()
        if (trimmed.isBlank()) return formatTime12Hour()
        if (trimmed.contains("AM", ignoreCase = true) || trimmed.contains("PM", ignoreCase = true)) {
            return trimmed
                .replace(Regex("\\bam\\b", RegexOption.IGNORE_CASE), "AM")
                .replace(Regex("\\bpm\\b", RegexOption.IGNORE_CASE), "PM")
        }
        val match = LEGACY_24H_HMS_REGEX.matchEntire(trimmed) ?: return trimmed
        val h24 = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: return trimmed
        val min = match.groupValues[2].toIntOrNull()?.coerceIn(0, 59) ?: return trimmed
        val sec = match.groupValues[3].toIntOrNull()?.coerceIn(0, 59) ?: return trimmed
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%02d:%02d:%02d %s".format(Locale.ENGLISH, h12, min, sec, amPm)
    }
}
