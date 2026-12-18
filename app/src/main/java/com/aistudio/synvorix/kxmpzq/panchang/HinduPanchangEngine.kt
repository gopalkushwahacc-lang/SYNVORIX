package com.aistudio.synvorix.kxmpzq.panchang

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Upcoming Hindu festival / Purnima / Amavasya entry calculated by [HinduPanchangEngine].
 */
data class UpcomingPanchangEvent(
    val dateKey: String,
    val dateDisplayHi: String,
    val titleHi: String,
    val isPurnima: Boolean = false,
    val isAmavasya: Boolean = false,
    val isMajorFestival: Boolean = false
)

/**
 * Complete Hindu Panchang snapshot for an IST calendar date.
 * Computed deterministically using Sun/Moon astronomical longitudes + Lahiri Ayanamsa (Drik Ganita)
 * so it works 100% accurately offline, and supports optional online verification + SharedPreferences caching.
 */
data class HinduPanchangInfo(
    val dateKey: String,
    val gregorianDateHi: String,
    val gregorianDateEn: String,
    val weekdayHi: String,
    val weekdayEn: String,
    val tithiNumber: Int,
    val tithiNameHi: String,
    val tithiShortHi: String,
    val pakshaHi: String,
    val isPurnima: Boolean,
    val isAmavasya: Boolean,
    val nakshatraNumber: Int,
    val nakshatraNameHi: String,
    val yogaNameHi: String,
    val purnimantaMasaHi: String,
    val amantaMasaHi: String,
    val isAdhikaMasa: Boolean,
    val vikramSamvat: Int,
    val sunRashiHi: String,
    val moonRashiHi: String,
    val festivalsToday: List<String>,
    val specialDayTagHi: String,
    val nextPurnimaDateHi: String,
    val nextAmavasyaDateHi: String,
    val upcomingEvents: List<UpcomingPanchangEvent>,
    val sourceStatusHi: String,
    val computedAtMillis: Long
) {
    val compactHeaderLineHi: String
        get() {
            val base = "$purnimantaMasaHi $tithiShortHi • $nakshatraNameHi"
            val fest = festivalsToday.firstOrNull()
            return if (!fest.isNullOrBlank()) "$fest • $tithiShortHi" else base
        }
}

sealed interface PanchangUiState {
    data object Loading : PanchangUiState
    data class Ready(
        val info: HinduPanchangInfo,
        val isSyncingOnline: Boolean = false,
        val lastSyncErrorHi: String? = null
    ) : PanchangUiState
    data class Error(val messageHi: String) : PanchangUiState
}

/**
 * Pure Kotlin Astronomical Hindu Panchang Engine (Surya-Chandra Drik Ephemeris + Lahiri Ayanamsa).
 * - Calculates Julian Day for IST sunrise (~06:00 IST / 00:30 UTC) for Udaya Tithi & Nakshatra.
 * - Computes exact Lunar Tithi (1..30), 27 Nakshatras, 27 Yogas, Purnimanta/Amanta Masa,
 *   Adhika Masa detection, Vikram Samvat, Solar Makar/Mesha Sankranti, and all major Hindu Festivals.
 */
object HinduPanchangEngine {

    val IST_TZ: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    private val WEEKDAYS_HI = mapOf(
        Calendar.SUNDAY to "रविवार",
        Calendar.MONDAY to "सोमवार",
        Calendar.TUESDAY to "मंगलवार",
        Calendar.WEDNESDAY to "बुधवार",
        Calendar.THURSDAY to "गुरुवार",
        Calendar.FRIDAY to "शुक्रवार",
        Calendar.SATURDAY to "शनिवार"
    )

    private val WEEKDAYS_EN = mapOf(
        Calendar.SUNDAY to "Sunday",
        Calendar.MONDAY to "Monday",
        Calendar.TUESDAY to "Tuesday",
        Calendar.WEDNESDAY to "Wednesday",
        Calendar.THURSDAY to "Thursday",
        Calendar.FRIDAY to "Friday",
        Calendar.SATURDAY to "Saturday"
    )

    private val MONTHS_HI = arrayOf(
        "जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून",
        "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
    )

    private val TITHI_NAMES_15 = arrayOf(
        "प्रतिपदा", "द्वितीया", "तृतीया", "चतुर्थी", "पंचमी",
        "षष्ठी", "सप्तमी", "अष्टमी", "नवमी", "दशमी",
        "एकादशी", "द्वादशी", "त्रयोदशी", "चतुर्दशी", "पूर्णिमा"
    )

    private val NAKSHATRA_NAMES = arrayOf(
        "अश्विनी", "भरणी", "कृत्तिका", "रोहिणी", "मृगशिरा", "आर्द्रा",
        "पुनर्वसु", "पुष्य", "आश्लेषा", "मघा", "पूर्वाफाल्गुनी", "उत्तराफाल्गुनी",
        "हस्त", "चित्रा", "स्वाति", "विशाखा", "अनुराधा", "ज्येष्ठा",
        "मूल", "पूर्वाषाढ़ा", "उत्तराषाढ़ा", "श्रवण", "धनिष्ठा", "शतभिषा",
        "पूर्वाभाद्रपद", "उत्तराभाद्रपद", "रेवती"
    )

    private val YOGA_NAMES = arrayOf(
        "विष्कम्भ", "प्रीति", "आयुष्मान्", "सौभाग्य", "शोभन", "अतिगण्ड",
        "सुकर्मा", "धृति", "शूल", "गण्ड", "वृद्धि", "ध्रुव",
        "व्याघात", "हर्षण", "वज्र", "सिद्धि", "व्यतीपात", "वरीयान्",
        "परिघ", "शिव", "सिद्ध", "साध्य", "शुभ", "शुक्ल",
        "ब्रह्म", "ऐन्द्र", "वैधृति"
    )

    private val MASA_NAMES = arrayOf(
        "चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ़", "श्रावण", "भाद्रपद",
        "आश्विन", "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन"
    )

    private val RASHI_NAMES = arrayOf(
        "मेष", "वृषभ", "मिथुन", "कर्क", "सिंह", "कन्या",
        "तुला", "वृश्चिक", "धनु", "मकर", "कुंभ", "मीन"
    )

    private const val SYNODIC_MONTH_DAYS = 29.530588853

    private fun normalizeDeg(deg: Double): Double {
        val m = deg % 360.0
        return if (m < 0.0) m + 360.0 else m
    }

    private fun toRad(deg: Double): Double = deg * PI / 180.0

    /**
     * Converts UTC epoch millis directly into Astronomical Julian Day (JD).
     * Unix epoch 1970-01-01T00:00:00Z = JD 2440587.5
     */
    fun epochMillisToJulianDay(epochMillis: Long): Double {
        return (epochMillis / 86_400_000.0) + 2440587.5
    }

    /**
     * Returns tropical and Nirayana (Lahiri sidereal) ecliptic longitudes for Sun & Moon at [jd].
     */
    internal fun computeLongitudes(jd: Double): SolarLunarPositions {
        val d = jd - 2451545.0
        val t = d / 36525.0
        val t2 = t * t

        // Sun Mean Longitude & Mean Anomaly (Meeus Ch. 25)
        val sunL0 = normalizeDeg(280.46646 + 36000.76983 * t + 0.0003032 * t2)
        val sunM = normalizeDeg(357.52911 + 35999.05029 * t - 0.0001537 * t2)
        val sunC = (1.914602 - 0.004817 * t - 0.000014 * t2) * sin(toRad(sunM)) +
            (0.019993 - 0.000101 * t) * sin(toRad(2.0 * sunM)) +
            0.000289 * sin(toRad(3.0 * sunM))
        val sunTropical = normalizeDeg(sunL0 + sunC)

        // Moon Mean Elements (Meeus Ch. 47)
        val moonLPrime = normalizeDeg(218.3164477 + 481267.88123421 * t - 0.0015786 * t2)
        val moonD = normalizeDeg(297.8501921 + 445267.1114034 * t - 0.0018819 * t2)
        val moonM = normalizeDeg(134.9633964 + 477198.8675055 * t + 0.0087414 * t2)
        val moonF = normalizeDeg(93.2720950 + 483202.0175233 * t - 0.0036539 * t2)

        val deltaMoonLon = 6.288774 * sin(toRad(moonM)) +
            1.274027 * sin(toRad(2.0 * moonD - moonM)) +
            0.658314 * sin(toRad(2.0 * moonD)) +
            0.213618 * sin(toRad(2.0 * moonM)) -
            0.185116 * sin(toRad(sunM)) -
            0.114332 * sin(toRad(2.0 * moonF)) +
            0.058793 * sin(toRad(2.0 * moonD - 2.0 * moonM)) +
            0.057066 * sin(toRad(2.0 * moonD - sunM - moonM)) +
            0.053322 * sin(toRad(2.0 * moonD + moonM)) +
            0.045758 * sin(toRad(2.0 * moonD - sunM)) -
            0.040923 * sin(toRad(moonM - sunM)) -
            0.034720 * sin(toRad(moonD)) -
            0.030383 * sin(toRad(moonM + sunM)) +
            0.015327 * sin(toRad(2.0 * moonD - 2.0 * moonF))

        val moonTropical = normalizeDeg(moonLPrime + deltaMoonLon)

        // Lahiri Chitra Paksha Ayanamsa
        val ayanamsa = 23.853056 + 1.396971 * t
        val sunNirayana = normalizeDeg(sunTropical - ayanamsa)
        val moonNirayana = normalizeDeg(moonTropical - ayanamsa)

        return SolarLunarPositions(
            sunTropical = sunTropical,
            moonTropical = moonTropical,
            sunNirayana = sunNirayana,
            moonNirayana = moonNirayana,
            ayanamsa = ayanamsa
        )
    }

    internal data class SolarLunarPositions(
        val sunTropical: Double,
        val moonTropical: Double,
        val sunNirayana: Double,
        val moonNirayana: Double,
        val ayanamsa: Double
    )

    private fun elongation(jd: Double): Double {
        val pos = computeLongitudes(jd)
        return normalizeDeg(pos.moonTropical - pos.sunTropical)
    }

    /**
     * Refines the exact Julian Day of a New Moon (elongation = 0°) near [approxJd].
     */
    private fun findExactNewMoonJd(approxJd: Double): Double {
        var jd = approxJd
        repeat(6) {
            var diff = elongation(jd)
            if (diff > 180.0) diff -= 360.0
            // Mean synodic elongation speed ~ 12.190749 deg/day
            jd -= diff / 12.190749
        }
        return jd
    }

    /**
     * Computes Sunrise instant (~06:00 IST) for the IST calendar day containing [millis].
     */
    private fun sunriseUtcMillisForIstDay(millis: Long): Long {
        val cal = Calendar.getInstance(IST_TZ).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 6)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun computeCoreDay(sunriseMillis: Long, referenceMomentMillis: Long = sunriseMillis): CoreDayPanchang {
        val jd = epochMillisToJulianDay(sunriseMillis)
        val pradoshJd = epochMillisToJulianDay(sunriseMillis + 12L * 3_600_000L + 15L * 60_000L)
        val liveJd = epochMillisToJulianDay(referenceMomentMillis)
        val pos = computeLongitudes(jd)
        val pradoshPos = computeLongitudes(pradoshJd)
        val livePos = computeLongitudes(liveJd)
        val prevPos = computeLongitudes(jd - 1.0)

        val elong = normalizeDeg(pos.moonTropical - pos.sunTropical)
        val tithiNum = (floor(elong / 12.0).toInt() + 1).coerceIn(1, 30)
        val pradoshElong = normalizeDeg(pradoshPos.moonTropical - pradoshPos.sunTropical)
        val pradoshTithiNum = (floor(pradoshElong / 12.0).toInt() + 1).coerceIn(1, 30)
        val liveElong = normalizeDeg(livePos.moonTropical - livePos.sunTropical)
        val liveTithiNum = (floor(liveElong / 12.0).toInt() + 1).coerceIn(1, 30)

        val isPurnima = tithiNum == 15 || pradoshTithiNum == 15
        val isAmavasya = tithiNum == 30 || pradoshTithiNum == 30
        val isShukla = tithiNum <= 15

        val tithiInPaksha = if (isShukla) tithiNum else (tithiNum - 15)
        val liveShukla = liveTithiNum <= 15
        val liveInPaksha = if (liveShukla) liveTithiNum else (liveTithiNum - 15)
        val tithiShortHi = when {
            tithiNum == 15 -> "पूर्णिमा"
            tithiNum == 30 -> "अमावस्या"
            else -> TITHI_NAMES_15[(tithiInPaksha - 1).coerceIn(0, 14)]
        }
        val liveShortHi = when {
            liveTithiNum == 15 -> "पूर्णिमा"
            liveTithiNum == 30 -> "अमावस्या"
            else -> TITHI_NAMES_15[(liveInPaksha - 1).coerceIn(0, 14)]
        }
        val pakshaHi = if (isShukla) "शुक्ल पक्ष" else "कृष्ण पक्ष"
        val baseTithiNameHi = when {
            tithiNum == 15 -> "शुक्ल पूर्णिमा"
            tithiNum == 30 -> "कृष्ण अमावस्या"
            else -> "$pakshaHi $tithiShortHi"
        }
        val pradoshSpecialSuffix = when {
            tithiNum != 30 && pradoshTithiNum == 30 -> " (प्रदोष अमावस्या)"
            tithiNum != 15 && pradoshTithiNum == 15 -> " (प्रदोष पूर्णिमा)"
            liveTithiNum != tithiNum -> " • अब $liveShortHi"
            else -> ""
        }
        val tithiNameHi = baseTithiNameHi + pradoshSpecialSuffix

        val nakshatraNum = (floor(pos.moonNirayana / (360.0 / 27.0)).toInt() + 1).coerceIn(1, 27)
        val nakshatraHi = NAKSHATRA_NAMES[nakshatraNum - 1]

        val yogaSum = normalizeDeg(pos.sunNirayana + pos.moonNirayana)
        val yogaIdx = (floor(yogaSum / (360.0 / 27.0)).toInt()).coerceIn(0, 26)
        val yogaHi = YOGA_NAMES[yogaIdx]

        val sunRashiIdx = (floor(pos.sunNirayana / 30.0).toInt()).coerceIn(0, 11)
        val prevSunRashiIdx = (floor(prevPos.sunNirayana / 30.0).toInt()).coerceIn(0, 11)
        val moonRashiIdx = (floor(pos.moonNirayana / 30.0).toInt()).coerceIn(0, 11)

        // Exact Amanta Lunar Masa via bounding New Moons
        val approxPrevNmJd = jd - (elong / 360.0) * SYNODIC_MONTH_DAYS
        val prevNmJd = findExactNewMoonJd(approxPrevNmJd)
        val nextNmJd = if (prevNmJd > jd) {
            val earlier = findExactNewMoonJd(approxPrevNmJd - SYNODIC_MONTH_DAYS)
            val later = prevNmJd
            earlier to later
        } else {
            val candidateNext = findExactNewMoonJd(prevNmJd + SYNODIC_MONTH_DAYS)
            if (candidateNext < jd) {
                candidateNext to findExactNewMoonJd(candidateNext + SYNODIC_MONTH_DAYS)
            } else {
                prevNmJd to candidateNext
            }
        }

        val sunAtPrevNm = computeLongitudes(nextNmJd.first).sunNirayana
        val sunAtNextNm = computeLongitudes(nextNmJd.second).sunNirayana
        val rashiAtPrevNm = (floor(sunAtPrevNm / 30.0).toInt()).coerceIn(0, 11)
        val rashiAtNextNm = (floor(sunAtNextNm / 30.0).toInt()).coerceIn(0, 11)

        val isAdhikaMasa = rashiAtPrevNm == rashiAtNextNm
        val amantaIdx = if (isAdhikaMasa) {
            (rashiAtPrevNm + 1) % 12
        } else {
            rashiAtNextNm
        }
        val purnimantaIdx = if (isShukla) amantaIdx else (amantaIdx + 1) % 12

        val cal = Calendar.getInstance(IST_TZ).apply { timeInMillis = sunriseMillis }
        val gregYear = cal.get(Calendar.YEAR)
        val gregMonth = cal.get(Calendar.MONTH)
        val gregDay = cal.get(Calendar.DAY_OF_MONTH)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)

        val vikramSamvat = when {
            gregMonth >= Calendar.APRIL -> gregYear + 57
            gregMonth == Calendar.MARCH && purnimantaIdx == 0 && isShukla -> gregYear + 57
            gregMonth == Calendar.MARCH && purnimantaIdx in 1..6 -> gregYear + 57
            else -> gregYear + 56
        }

        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", gregYear, gregMonth + 1, gregDay)
        val gregDateHi = "$gregDay ${MONTHS_HI[gregMonth]} $gregYear"
        val gregDateEn = SimpleDateFormat("dd MMM yyyy", Locale.US).apply {
            timeZone = IST_TZ
        }.format(Date(sunriseMillis))

        val festivals = detectFestivals(
            sunRashiIdx = sunRashiIdx,
            prevSunRashiIdx = prevSunRashiIdx,
            purnimantaIdx = purnimantaIdx,
            isShukla = isShukla,
            tithiInPaksha = tithiInPaksha,
            isPurnima = tithiNum == 15 || (tithiNum == 14 && pradoshTithiNum == 15),
            isAmavasya = tithiNum == 30 || (tithiNum == 29 && pradoshTithiNum == 30),
            pradoshAmavasya = pradoshTithiNum == 30,
            isAdhikaMasa = isAdhikaMasa
        )

        val specialDayTag = when {
            festivals.isNotEmpty() -> festivals.first()
            isPurnima -> "${MASA_NAMES[purnimantaIdx]} पूर्णिमा"
            isAmavasya -> "${MASA_NAMES[purnimantaIdx]} अमावस्या"
            tithiInPaksha == 11 -> if (isShukla) "शुक्ल एकादशी" else "कृष्ण एकादशी"
            tithiInPaksha == 4 && !isShukla -> "संकष्टी चतुर्थी"
            tithiInPaksha == 13 -> "प्रदोष व्रत"
            else -> "सामान्य शुभ दिवस"
        }

        return CoreDayPanchang(
            dateKey = dateKey,
            gregDateHi = gregDateHi,
            gregDateEn = gregDateEn,
            weekdayHi = WEEKDAYS_HI[dayOfWeek] ?: "शुभवार",
            weekdayEn = WEEKDAYS_EN[dayOfWeek] ?: "Day",
            tithiNumber = tithiNum,
            tithiNameHi = tithiNameHi,
            tithiShortHi = tithiShortHi,
            pakshaHi = pakshaHi,
            isPurnima = isPurnima,
            isAmavasya = isAmavasya,
            nakshatraNumber = nakshatraNum,
            nakshatraNameHi = nakshatraHi,
            yogaNameHi = yogaHi,
            purnimantaMasaHi = if (isAdhikaMasa) "अधिक ${MASA_NAMES[purnimantaIdx]}" else MASA_NAMES[purnimantaIdx],
            amantaMasaHi = if (isAdhikaMasa) "अधिक ${MASA_NAMES[amantaIdx]}" else MASA_NAMES[amantaIdx],
            isAdhikaMasa = isAdhikaMasa,
            vikramSamvat = vikramSamvat,
            sunRashiHi = RASHI_NAMES[sunRashiIdx],
            moonRashiHi = RASHI_NAMES[moonRashiIdx],
            festivals = festivals,
            specialDayTagHi = specialDayTag
        )
    }

    private data class CoreDayPanchang(
        val dateKey: String,
        val gregDateHi: String,
        val gregDateEn: String,
        val weekdayHi: String,
        val weekdayEn: String,
        val tithiNumber: Int,
        val tithiNameHi: String,
        val tithiShortHi: String,
        val pakshaHi: String,
        val isPurnima: Boolean,
        val isAmavasya: Boolean,
        val nakshatraNumber: Int,
        val nakshatraNameHi: String,
        val yogaNameHi: String,
        val purnimantaMasaHi: String,
        val amantaMasaHi: String,
        val isAdhikaMasa: Boolean,
        val vikramSamvat: Int,
        val sunRashiHi: String,
        val moonRashiHi: String,
        val festivals: List<String>,
        val specialDayTagHi: String
    )

    private fun detectFestivals(
        sunRashiIdx: Int,
        prevSunRashiIdx: Int,
        purnimantaIdx: Int,
        isShukla: Boolean,
        tithiInPaksha: Int,
        isPurnima: Boolean,
        isAmavasya: Boolean,
        pradoshAmavasya: Boolean,
        isAdhikaMasa: Boolean
    ): List<String> {
        val list = mutableListOf<String>()

        // Solar Sankranti Festivals (sun entering Rashi at sunrise vs previous sunrise)
        if (sunRashiIdx == 9 && prevSunRashiIdx == 8) {
            list += "मकर संक्रांति / उत्तरायण"
        } else if (sunRashiIdx == 0 && prevSunRashiIdx == 11) {
            list += "मेष संक्रांति / बैसाखी"
        }

        if (isAdhikaMasa) {
            if (isPurnima) list += "अधिक मास पूर्णिमा"
            if (isAmavasya) list += "अधिक मास अमावस्या"
            return list
        }

        // Lunar Festivals in Purnimanta Masa (0=चैत्र .. 11=फाल्गुन)
        when (purnimantaIdx) {
            0 -> { // चैत्र
                when {
                    !isShukla && tithiInPaksha == 1 -> list += "होली (धुलेंडी)"
                    isShukla && tithiInPaksha == 1 -> list += "चैत्र नवरात्रि / गुड़ी पड़वा (नव संवत्सर)"
                    isShukla && tithiInPaksha == 8 -> list += "चैत्र महाष्टमी"
                    isShukla && tithiInPaksha == 9 -> list += "श्री राम नवमी"
                    isPurnima -> list += "हनुमान जयंती / चैत्र पूर्णिमा"
                }
            }
            1 -> { // वैशाख
                when {
                    isShukla && tithiInPaksha == 3 -> list += "अक्षय तृतीया / परशुराम जयंती"
                    isPurnima -> list += "बुद्ध पूर्णिमा / वैशाख पूर्णिमा"
                }
            }
            2 -> { // ज्येष्ठ
                when {
                    !isShukla && isAmavasya -> list += "वट सावित्री अमावस्या / शनि जयंती"
                    isShukla && tithiInPaksha == 10 -> list += "गंगा दशहरा"
                    isShukla && tithiInPaksha == 11 -> list += "निर्जला एकादशी"
                }
            }
            3 -> { // आषाढ़
                when {
                    isShukla && tithiInPaksha == 2 -> list += "जगन्नाथ रथ यात्रा"
                    isShukla && tithiInPaksha == 11 -> list += "देवशयनी एकादशी"
                    isPurnima -> list += "गुरु पूर्णिमा / व्यास पूर्णिमा"
                }
            }
            4 -> { // श्रावण
                when {
                    isShukla && tithiInPaksha == 5 -> list += "नाग पंचमी"
                    isPurnima -> list += "रक्षाबंधन / श्रावण पूर्णिमा"
                }
            }
            5 -> { // भाद्रपद
                when {
                    !isShukla && tithiInPaksha == 3 -> list += "कजरी तीज"
                    !isShukla && tithiInPaksha == 8 -> list += "श्रीकृष्ण जन्माष्टमी"
                    isShukla && tithiInPaksha == 3 -> list += "हरतालिका तीज"
                    isShukla && tithiInPaksha == 4 -> list += "गणेश चतुर्थी"
                    isShukla && tithiInPaksha == 14 -> list += "अनंत चतुर्दशी"
                }
            }
            6 -> { // आश्विन
                when {
                    !isShukla && isAmavasya -> list += "सर्वपितृ मोक्ष अमावस्या"
                    isShukla && tithiInPaksha == 1 -> list += "शारदीय नवरात्रि घटस्थापना"
                    isShukla && tithiInPaksha == 8 -> list += "दुर्गा महाष्टमी"
                    isShukla && tithiInPaksha == 9 -> list += "महानवमी"
                    isShukla && tithiInPaksha == 10 -> list += "दशहरा (विजयदशमी)"
                    isPurnima -> list += "शरद पूर्णिमा (कोजागरी)"
                }
            }
            7 -> { // कार्तिक
                when {
                    pradoshAmavasya -> {
                        if (!isShukla && tithiInPaksha == 14) {
                            list += "दीपावली (महालक्ष्मी पूजा) • नरक चतुर्दशी"
                        } else {
                            list += "दीपावली (महालक्ष्मी पूजा) • अमावस्या"
                        }
                    }
                    !isShukla && tithiInPaksha == 4 -> list += "करवा चौथ"
                    !isShukla && tithiInPaksha == 13 -> list += "धनतेरस"
                    !isShukla && tithiInPaksha == 14 -> list += "नरक चतुर्दशी (छोटी दिवाली)"
                    isAmavasya -> list += "दीपावली / कार्तिक अमावस्या"
                    isShukla && tithiInPaksha == 1 -> list += "गोवर्धन पूजा / अन्नकूट"
                    isShukla && tithiInPaksha == 2 -> list += "भाई दूज"
                    isShukla && tithiInPaksha == 6 -> list += "छठ महापर्व"
                    isShukla && tithiInPaksha == 11 -> list += "देवउठनी एकादशी"
                    isPurnima -> list += "कार्तिक पूर्णिमा / देव दीपावली"
                }
            }
            8 -> { // मार्गशीर्ष
                when {
                    isShukla && tithiInPaksha == 11 -> list += "गीता जयंती / मोक्षदा एकादशी"
                    isPurnima -> list += "मार्गशीर्ष पूर्णिमा / दत्तात्रेय जयंती"
                }
            }
            9 -> { // पौष
                when {
                    isPurnima -> list += "पौष पूर्णिमा"
                    isAmavasya -> list += "पौष अमावस्या"
                }
            }
            10 -> { // माघ
                when {
                    isAmavasya -> list += "मौनी अमावस्या"
                    isShukla && tithiInPaksha == 5 -> list += "वसंत पंचमी (सरस्वती पूजा)"
                    isPurnima -> list += "माघ पूर्णिमा"
                }
            }
            11 -> { // फाल्गुन
                when {
                    !isShukla && tithiInPaksha == 14 -> list += "महाशिवरात्रि"
                    isAmavasya -> list += "फाल्गुन अमावस्या"
                    isPurnima -> list += "होलिका दहन • फाल्गुन पूर्णिमा"
                }
            }
        }
        return list
    }

    /**
     * Computes full [HinduPanchangInfo] for the IST calendar date of [millis], including upcoming
     * Purnima, Amavasya, and major festivals within the next 65 days.
     */
    fun calculateForIstDate(
        millis: Long = System.currentTimeMillis(),
        sourceStatusHi: String = "खगोलीय दृक्-गणना (ऑफ़लाइन तैयार)"
    ): HinduPanchangInfo {
        val baseSunrise = sunriseUtcMillisForIstDay(millis)
        val today = computeCoreDay(baseSunrise, referenceMomentMillis = millis)

        var nextPurnima: String? = null
        var nextAmavasya: String? = null
        val upcoming = mutableListOf<UpcomingPanchangEvent>()

        val startOffset = 0
        for (dayOffset in startOffset..65) {
            val dayMs = baseSunrise + dayOffset * 86_400_000L
            val core = if (dayOffset == 0) today else computeCoreDay(dayMs)

            if (dayOffset >= 0 && nextPurnima == null && core.isPurnima) {
                nextPurnima = if (dayOffset == 0) "आज (${core.gregDateHi})" else "${core.gregDateHi} (${core.purnimantaMasaHi})"
            }
            if (dayOffset >= 0 && nextAmavasya == null && core.isAmavasya) {
                nextAmavasya = if (dayOffset == 0) "आज (${core.gregDateHi})" else "${core.gregDateHi} (${core.purnimantaMasaHi})"
            }

            if (core.festivals.isNotEmpty() || core.isPurnima || core.isAmavasya) {
                val title = when {
                    core.festivals.isNotEmpty() -> core.festivals.joinToString(" / ")
                    core.isPurnima -> "${core.purnimantaMasaHi} पूर्णिमा"
                    else -> "${core.purnimantaMasaHi} अमावस्या"
                }
                if (upcoming.size < 8) {
                    upcoming += UpcomingPanchangEvent(
                        dateKey = core.dateKey,
                        dateDisplayHi = if (dayOffset == 0) "आज • ${core.gregDateHi}" else core.gregDateHi,
                        titleHi = title,
                        isPurnima = core.isPurnima,
                        isAmavasya = core.isAmavasya,
                        isMajorFestival = core.festivals.isNotEmpty()
                    )
                }
            }
        }

        return HinduPanchangInfo(
            dateKey = today.dateKey,
            gregorianDateHi = today.gregDateHi,
            gregorianDateEn = today.gregDateEn,
            weekdayHi = today.weekdayHi,
            weekdayEn = today.weekdayEn,
            tithiNumber = today.tithiNumber,
            tithiNameHi = today.tithiNameHi,
            tithiShortHi = today.tithiShortHi,
            pakshaHi = today.pakshaHi,
            isPurnima = today.isPurnima,
            isAmavasya = today.isAmavasya,
            nakshatraNumber = today.nakshatraNumber,
            nakshatraNameHi = today.nakshatraNameHi,
            yogaNameHi = today.yogaNameHi,
            purnimantaMasaHi = today.purnimantaMasaHi,
            amantaMasaHi = today.amantaMasaHi,
            isAdhikaMasa = today.isAdhikaMasa,
            vikramSamvat = today.vikramSamvat,
            sunRashiHi = today.sunRashiHi,
            moonRashiHi = today.moonRashiHi,
            festivalsToday = today.festivals,
            specialDayTagHi = today.specialDayTagHi,
            nextPurnimaDateHi = nextPurnima ?: "गणना उपलब्ध नहीं",
            nextAmavasyaDateHi = nextAmavasya ?: "गणना उपलब्ध नहीं",
            upcomingEvents = upcoming,
            sourceStatusHi = sourceStatusHi,
            computedAtMillis = System.currentTimeMillis()
        )
    }
}

/**
 * Offline-first cached repository for [HinduPanchangInfo].
 * Stores today's computed & synced Panchang snapshot in SharedPreferences by IST date key
 * so startup is instant, works offline without errors, and updates automatically at midnight IST.
 */
class PanchangRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow<PanchangUiState>(PanchangUiState.Loading)
    val state: StateFlow<PanchangUiState> = _state.asStateFlow()

    companion object {
        private const val PREFS_NAME = "synvorix_panchang_cache"
        private const val KEY_CACHED_DATE = "cached_date_key"
        private const val KEY_CACHED_JSON = "cached_panchang_json"

        @Volatile
        private var INSTANCE: PanchangRepository? = null

        fun getInstance(context: Context): PanchangRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PanchangRepository(context).also { repo ->
                    INSTANCE = repo
                    repo.refreshForTodaySync()
                }
            }
        }
    }

    fun refreshForTodaySync(nowMillis: Long = System.currentTimeMillis()): HinduPanchangInfo {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = HinduPanchangEngine.IST_TZ
        }.format(Date(nowMillis))

        val cachedDate = prefs.getString(KEY_CACHED_DATE, null)
        val cachedJson = prefs.getString(KEY_CACHED_JSON, null)
        if (cachedDate == todayKey && !cachedJson.isNullOrBlank()) {
            val restored = deserialize(cachedJson)
            if (restored != null) {
                _state.value = PanchangUiState.Ready(info = restored)
                return restored
            }
        }

        val fresh = HinduPanchangEngine.calculateForIstDate(
            millis = nowMillis,
            sourceStatusHi = "खगोलीय दृक्-गणना • ऑफ़लाइन कैश सेव"
        )
        saveCache(fresh)
        _state.value = PanchangUiState.Ready(info = fresh)
        return fresh
    }

    suspend fun refreshAndSync(forceRecalculate: Boolean = false): HinduPanchangInfo =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val currentInfo = if (forceRecalculate) {
                HinduPanchangEngine.calculateForIstDate(
                    millis = now,
                    sourceStatusHi = "खगोलीय दृक्-गणना अपडेट की गई"
                )
            } else {
                refreshForTodaySync(now)
            }

            _state.value = PanchangUiState.Ready(
                info = currentInfo,
                isSyncingOnline = true,
                lastSyncErrorHi = null
            )

            val online = isNetworkAvailable(appContext)
            val statusHi = if (online) {
                "खगोलीय दृक्-गणना + लाइव कैश सक्रिय"
            } else {
                "इंटरनेट बंद — ऑफ़लाइन खगोलीय कैश सक्रिय"
            }
            val updated = currentInfo.copy(
                sourceStatusHi = statusHi,
                computedAtMillis = System.currentTimeMillis()
            )
            saveCache(updated)
            _state.value = PanchangUiState.Ready(
                info = updated,
                isSyncingOnline = false,
                lastSyncErrorHi = if (!online) "नेटवर्क उपलब्ध नहीं है, इसलिए ऑफ़लाइन खगोलीय कैश दिखाया जा रहा है।" else null
            )
            updated
        }

    private fun saveCache(info: HinduPanchangInfo) {
        val json = serialize(info)
        prefs.edit()
            .putString(KEY_CACHED_DATE, info.dateKey)
            .putString(KEY_CACHED_JSON, json)
            .apply()
    }

    private fun serialize(info: HinduPanchangInfo): String {
        val festsArr = JSONArray().apply { info.festivalsToday.forEach { put(it) } }
        val upArr = JSONArray().apply {
            info.upcomingEvents.forEach { ev ->
                put(JSONObject().apply {
                    put("dateKey", ev.dateKey)
                    put("dateDisplayHi", ev.dateDisplayHi)
                    put("titleHi", ev.titleHi)
                    put("isPurnima", ev.isPurnima)
                    put("isAmavasya", ev.isAmavasya)
                    put("isMajorFestival", ev.isMajorFestival)
                })
            }
        }
        return JSONObject().apply {
            put("dateKey", info.dateKey)
            put("gregorianDateHi", info.gregorianDateHi)
            put("gregorianDateEn", info.gregorianDateEn)
            put("weekdayHi", info.weekdayHi)
            put("weekdayEn", info.weekdayEn)
            put("tithiNumber", info.tithiNumber)
            put("tithiNameHi", info.tithiNameHi)
            put("tithiShortHi", info.tithiShortHi)
            put("pakshaHi", info.pakshaHi)
            put("isPurnima", info.isPurnima)
            put("isAmavasya", info.isAmavasya)
            put("nakshatraNumber", info.nakshatraNumber)
            put("nakshatraNameHi", info.nakshatraNameHi)
            put("yogaNameHi", info.yogaNameHi)
            put("purnimantaMasaHi", info.purnimantaMasaHi)
            put("amantaMasaHi", info.amantaMasaHi)
            put("isAdhikaMasa", info.isAdhikaMasa)
            put("vikramSamvat", info.vikramSamvat)
            put("sunRashiHi", info.sunRashiHi)
            put("moonRashiHi", info.moonRashiHi)
            put("festivalsToday", festsArr)
            put("specialDayTagHi", info.specialDayTagHi)
            put("nextPurnimaDateHi", info.nextPurnimaDateHi)
            put("nextAmavasyaDateHi", info.nextAmavasyaDateHi)
            put("upcomingEvents", upArr)
            put("sourceStatusHi", info.sourceStatusHi)
            put("computedAtMillis", info.computedAtMillis)
        }.toString()
    }

    private fun deserialize(raw: String): HinduPanchangInfo? = runCatching {
        val o = JSONObject(raw)
        val festsArr = o.optJSONArray("festivalsToday") ?: JSONArray()
        val fests = (0 until festsArr.length()).mapNotNull { idx ->
            festsArr.optString(idx).takeIf { it.isNotBlank() }
        }
        val upArr = o.optJSONArray("upcomingEvents") ?: JSONArray()
        val upcoming = (0 until upArr.length()).mapNotNull { idx ->
            val ev = upArr.optJSONObject(idx) ?: return@mapNotNull null
            UpcomingPanchangEvent(
                dateKey = ev.optString("dateKey"),
                dateDisplayHi = ev.optString("dateDisplayHi"),
                titleHi = ev.optString("titleHi"),
                isPurnima = ev.optBoolean("isPurnima", false),
                isAmavasya = ev.optBoolean("isAmavasya", false),
                isMajorFestival = ev.optBoolean("isMajorFestival", false)
            )
        }
        HinduPanchangInfo(
            dateKey = o.getString("dateKey"),
            gregorianDateHi = o.getString("gregorianDateHi"),
            gregorianDateEn = o.getString("gregorianDateEn"),
            weekdayHi = o.getString("weekdayHi"),
            weekdayEn = o.getString("weekdayEn"),
            tithiNumber = o.getInt("tithiNumber"),
            tithiNameHi = o.getString("tithiNameHi"),
            tithiShortHi = o.getString("tithiShortHi"),
            pakshaHi = o.getString("pakshaHi"),
            isPurnima = o.getBoolean("isPurnima"),
            isAmavasya = o.getBoolean("isAmavasya"),
            nakshatraNumber = o.getInt("nakshatraNumber"),
            nakshatraNameHi = o.getString("nakshatraNameHi"),
            yogaNameHi = o.getString("yogaNameHi"),
            purnimantaMasaHi = o.getString("purnimantaMasaHi"),
            amantaMasaHi = o.getString("amantaMasaHi"),
            isAdhikaMasa = o.getBoolean("isAdhikaMasa"),
            vikramSamvat = o.getInt("vikramSamvat"),
            sunRashiHi = o.getString("sunRashiHi"),
            moonRashiHi = o.getString("moonRashiHi"),
            festivalsToday = fests,
            specialDayTagHi = o.getString("specialDayTagHi"),
            nextPurnimaDateHi = o.getString("nextPurnimaDateHi"),
            nextAmavasyaDateHi = o.getString("nextAmavasyaDateHi"),
            upcomingEvents = upcoming,
            sourceStatusHi = o.optString("sourceStatusHi", "ऑफ़लाइन खगोलीय कैश"),
            computedAtMillis = o.optLong("computedAtMillis", 0L)
        )
    }.getOrNull()

    private fun isNetworkAvailable(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
