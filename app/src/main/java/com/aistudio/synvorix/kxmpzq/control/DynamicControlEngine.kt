package com.aistudio.synvorix.kxmpzq.control

import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import java.util.Locale

data class DynamicColorSpec(
    val bgHex: Long,
    val accentHex: Long,
    val labelHi: String
)

data class DynamicControlPlan(
    val rawCommand: String,
    val isSupported: Boolean,
    val isResetAll: Boolean = false,
    val bgColorSpec: DynamicColorSpec? = null,
    val themeId: SynvorixThemeId? = null,
    val enableVedicTheme: Boolean? = null,
    val vedicThemeOverride: SynvorixThemeId? = null,
    val autoSpeak: Boolean? = null,
    val voicePitchDelta: Float? = null,
    val voiceRateDelta: Float? = null,
    val resetVoiceOverrides: Boolean = false,
    val companionMode: CompanionMode? = null,
    val language: AppLanguage? = null,
    val turboMode: Boolean? = null,
    val masterAutomation: Boolean? = null,
    val navigateTab: Int? = null,
    val navigateHomeMode: Int? = null,
    val appliedDescriptions: List<String> = emptyList(),
    val honestNotice: String? = null
)

data class DynamicControlResult(
    val command: String,
    val isApplied: Boolean,
    val message: String,
    val timestampMs: Long = System.currentTimeMillis()
)

object DynamicControlEngine {

    private val colorMap: List<Pair<List<String>, DynamicColorSpec>> = listOf(
        listOf("लाल", "रेड", "red", "crimson", "lal") to
            DynamicColorSpec(0xFF42060E, 0xFFFF3355, "गहरा लाल (Crimson Red)"),
        listOf("नीला", "ब्लू", "blue", "neela", "royal blue") to
            DynamicColorSpec(0xFF061638, 0xFF2997FF, "रॉयल नीला (Royal Blue)"),
        listOf("हरा", "ग्रीन", "green", "hara", "emerald") to
            DynamicColorSpec(0xFF042412, 0xFF00E676, "पन्ना हरा (Emerald Green)"),
        listOf("गुलाबी", "पिंक", "pink", "rose", "gulabi") to
            DynamicColorSpec(0xFF36061F, 0xFFFF4D94, "गुलाबी रोज़ (Rose Pink)"),
        listOf("बैंगनी", "पर्पल", "जामुनी", "purple", "violet") to
            DynamicColorSpec(0xFF1F0638, 0xFFD500F9, "बैंगनी (Royal Purple)"),
        listOf("पीला", "गोल्ड", "गोल्डन", "सुनहरा", "yellow", "gold", "peela") to
            DynamicColorSpec(0xFF2B1C03, 0xFFFFD700, "शाही गोल्डन (Gold)"),
        listOf("नारंगी", "केसरी", "संतरी", "orange") to
            DynamicColorSpec(0xFF2E1203, 0xFFFF8C00, "केसरी नारंगी (Amber Orange)"),
        listOf("आसमानी", "सियान", "cyan", "sky", "aqua") to
            DynamicColorSpec(0xFF03202B, 0xFF00E5FF, "आसमानी सियान (Neon Cyan)"),
        listOf("काला", "डार्क", "अंधेरा", "black", "kala") to
            DynamicColorSpec(0xFF04060A, 0xFF00E5FF, "डीप ब्लैक (Obsidian Black)"),
        listOf("सफेद", "व्हाइट", "उजाला", "लाइट", "white", "safed", "bright") to
            DynamicColorSpec(0xFFF3F7FD, 0xFF1356D6, "साफ सफेद (Daylight White)")
    )

    private val unchangeableKeywords = listOf(
        "कोड बदल", "कोड लिख", "सोर्स कोड", "source code", "kotlin", "gradle",
        "apk बना", "apk बदल", "rebuild", "compile", "नया स्क्रीन", "नया बटन बना",
        "बैंक में पैसे", "पेटीएम में पैसे", "send money", "hack", "हैक"
    )

    fun parse(rawInput: String): DynamicControlPlan {
        val clean = rawInput.trim()
        if (clean.isBlank()) {
            return DynamicControlPlan(
                rawCommand = clean,
                isSupported = false,
                honestNotice = "कृपया कोई कमांड लिखें या बोलें — जैसे: \"बैकग्राउंड लाल करो\" या \"JARVIS थीम चालू करो\"।"
            )
        }

        val norm = clean.lowercase(Locale.ROOT)
        val changes = mutableListOf<String>()

        val mentionsReset = containsAny(norm, listOf("रीसेट", "reset", "डिफॉल्ट", "default", "सामान्य करो", "पहले जैसा"))
        if (mentionsReset && !containsAny(norm, listOf("आवाज़", "voice", "pitch", "speed"))) {
            return DynamicControlPlan(
                rawCommand = clean,
                isSupported = true,
                isResetAll = true,
                appliedDescriptions = listOf("सभी बैकग्राउंड रंग, थीम और आवाज़ डिफ़ॉल्ट पर रीसेट किए गए")
            )
        }

        // 1. Vedic / Navagraha Theme
        var enableVedicTheme: Boolean? = null
        var vedicOverride: SynvorixThemeId? = null
        if (containsAny(norm, listOf("वैदिक", "vedic", "नवग्रह", "navagraha", "रत्न", "gemstone"))) {
            enableVedicTheme = true
            vedicOverride = when {
                containsAny(norm, listOf("सूर्य", "ruby", "sun", "रविवार")) -> SynvorixThemeId.VEDIC_SUN_RUBY
                containsAny(norm, listOf("चंद्र", "मोती", "pearl", "moon", "सोमवार")) -> SynvorixThemeId.VEDIC_MOON_PEARL
                containsAny(norm, listOf("मंगल", "मूंगा", "coral", "mars", "मंगलवार")) -> SynvorixThemeId.VEDIC_MARS_CORAL
                containsAny(norm, listOf("बुध", "पन्ना", "mercury", "बुधवार")) -> SynvorixThemeId.VEDIC_MERCURY_EMERALD
                containsAny(norm, listOf("गुरु", "पुखराज", "jupiter", "गुरुवार")) -> SynvorixThemeId.VEDIC_JUPITER_SAPPHIRE
                containsAny(norm, listOf("शुक्र", "हीरा", "diamond", "venus", "शुक्रवार")) -> SynvorixThemeId.VEDIC_VENUS_DIAMOND
                containsAny(norm, listOf("शनि", "नीलम", "saturn", "शनिवार")) -> SynvorixThemeId.VEDIC_SATURN_BLUE_SAPPHIRE
                else -> null
            }
            changes += if (vedicOverride != null) {
                "नवग्रह वैदिक थीम: ${vedicOverride.titleHi}"
            } else {
                "आज के दिन की नवग्रह रत्न थीम चालू"
            }
        }

        // 2. Named Theme Switching
        val detectedTheme = detectTheme(norm)
        if (detectedTheme != null) {
            enableVedicTheme = false
            changes += "थीम बदली गई: ${detectedTheme.emoji} ${detectedTheme.titleEn}"
        }

        // 3. Direct Background Color Override
        val colorSpec = if (detectedTheme == null && enableVedicTheme == null) {
            detectBackgroundColor(norm)
        } else if (containsAny(norm, listOf("बैकग्राउंड", "background", "रंग", "color", "bg"))) {
            detectBackgroundColor(norm)
        } else {
            null
        }
        if (colorSpec != null) {
            enableVedicTheme = false
            changes += "बैकग्राउंड रंग: ${colorSpec.labelHi}"
        }

        // 4. Voice Controls (Mute, Speed, Pitch, Mood)
        var autoSpeak: Boolean? = null
        var pitchDelta: Float? = null
        var rateDelta: Float? = null
        var resetVoice = false

        val talksAboutVoice = containsAny(norm, listOf("आवाज़", "आवाज", "voice", "speak", "बोल", "साउंड", "sound", "mute", "चुप", "pitch", "रफ़्तार", "speed"))
        if (talksAboutVoice) {
            when {
                containsAny(norm, listOf("बंद", "म्यूट", "mute", "chup", "चुप", "silent", "off")) -> {
                    autoSpeak = false
                    changes += "ऑटो-वॉइस (बोलना) बंद किया गया"
                }
                containsAny(norm, listOf("चालू", "ऑन", "unmute", "on", "बोलो", "शुरू")) -> {
                    autoSpeak = true
                    changes += "ऑटो-वॉइस (बोलना) चालू किया गया"
                }
            }
            when {
                containsAny(norm, listOf("तेज़", "तेज", "fast", "स्पीड बढ़ा", "जल्दी")) -> {
                    rateDelta = 0.16f
                    changes += "आवाज़ की स्पीड तेज़ की गई"
                }
                containsAny(norm, listOf("धीमी", "धीरे", "slow", "आराम", "कम कर")) -> {
                    rateDelta = -0.16f
                    changes += "आवाज़ की स्पीड धीमी की गई"
                }
            }
            when {
                containsAny(norm, listOf("मीठी", "पतली", "sweet", "high pitch", "ऊँची")) -> {
                    pitchDelta = 0.12f
                    changes += "आवाज़ का टोन मीठा/हाई पिच किया गया"
                }
                containsAny(norm, listOf("भारी", "गहरी", "deep", "low pitch", "मोटी")) -> {
                    pitchDelta = -0.12f
                    changes += "आवाज़ का टोन भारी/डीप किया गया"
                }
            }
            if (containsAny(norm, listOf("रीसेट", "reset", "नॉर्मल", "normal", "डिफॉल्ट"))) {
                resetVoice = true
                changes += "आवाज़ की पिच और स्पीड नॉर्मल की गई"
            }
        }

        val detectedMood = when {
            containsAny(norm, listOf("प्यार वाली आवाज़", "रोमांटिक आवाज़", "caring mode", "केयरिंग")) -> CompanionMode.CARING
            containsAny(norm, listOf("मज़ाकिया", "फनी", "funny mode", "हँसाने")) -> CompanionMode.FUNNY
            containsAny(norm, listOf("गुस्से", "सख्त", "strict mode")) -> CompanionMode.STRICT
            containsAny(norm, listOf("सीरियस", "serious mode")) -> CompanionMode.SERIOUS
            containsAny(norm, listOf("दोस्ताना", "friendly mode")) -> CompanionMode.FRIENDLY
            else -> null
        }
        if (detectedMood != null) {
            changes += "वॉइस मूड: ${detectedMood.emoji} ${detectedMood.titleHi}"
        }

        // 5. Language Switch
        val detectedLanguage = when {
            containsAny(norm, listOf("हिंग्लिश", "hinglish")) -> AppLanguage.HINGLISH
            containsAny(norm, listOf("हिंदी", "हिन्दी", "hindi")) -> AppLanguage.HI
            containsAny(norm, listOf("इंग्लिश", "अंग्रेजी", "english")) -> AppLanguage.EN
            else -> null
        }
        if (detectedLanguage != null) {
            changes += "ऐप की भाषा: ${detectedLanguage.label}"
        }

        // 6. Turbo & Autopilot Controls
        val turboMode = when {
            containsAny(norm, listOf("टर्बो चालू", "टर्बो ऑन", "turbo on", "turbo mode on", "फास्ट मोड चालू")) -> true
            containsAny(norm, listOf("टर्बो बंद", "टर्बो ऑफ", "turbo off", "deep mode")) -> false
            else -> null
        }
        if (turboMode != null) {
            changes += if (turboMode) "⚡ Turbo Mode चालू" else "🧠 Deep Reasoning Mode चालू"
        }

        val masterAutomation = when {
            containsAny(norm, listOf("ऑटोपायलट चालू", "मास्टर चालू", "autopilot on", "master on")) -> true
            containsAny(norm, listOf("ऑटोपायलट बंद", "मास्टर बंद", "autopilot off", "pause autopilot")) -> false
            else -> null
        }
        if (masterAutomation != null) {
            changes += if (masterAutomation) "⚡ Master Autopilot चालू" else "⏸️ Master Autopilot रोका गया"
        }

        // 7. In-App Tab Navigation
        var navTab: Int? = null
        var navHomeMode: Int? = null
        if (containsAny(norm, listOf("खोलो", "दिखाओ", "ले जाओ", "open", "show", "go to"))) {
            when {
                containsAny(norm, listOf("कंट्रोल", "control", "control center", "रिपोर्ट", "report")) -> {
                    navTab = 0; navHomeMode = 1; changes += "📊 Control Center खोला गया"
                }
                containsAny(norm, listOf("जार्विस", "jarvis")) && detectedTheme == null -> {
                    navTab = 0; navHomeMode = 2; changes += "JARVIS मोड खोला गया"
                }
                containsAny(norm, listOf("म्यूजिक", "गाना", "स्टूडियो", "music", "studio")) -> {
                    navTab = 4; changes += "AI Music Studio खोला गया"
                }
                containsAny(norm, listOf("वॉल्ट", "vault", "लॉग", "key", "चाबी", "पेमेंट", "payout")) -> {
                    navTab = 6; changes += "Vault & Logs खोला गया"
                }
                containsAny(norm, listOf("कमाई", "अर्न", "earn", "cyber")) -> {
                    navTab = 3; changes += "Earn Engine खोला गया"
                }
                containsAny(norm, listOf("आर्मी", "army", "एजेंट", "agents")) -> {
                    navTab = 2; changes += "AI Army खोला गया"
                }
                containsAny(norm, listOf("आँख", "eyes", "रडार", "radar", "youtube")) -> {
                    navTab = 1; changes += "AI Eyes & Radar खोला गया"
                }
                containsAny(norm, listOf("वॉइस", "चैट", "companion", "बात")) -> {
                    navTab = 5; changes += "Voice Companion खोला गया"
                }
            }
        }

        val asksImpossibleCodeEdit = containsAny(norm, unchangeableKeywords)

        if (changes.isEmpty()) {
            val honestMsg = if (asksImpossibleCodeEdit) {
                "ईमानदार जवाब: ऐप इंस्टॉल (APK) होने के बाद उसका अंदरूनी Kotlin कोड, नए स्क्रीन या APK रीबिल्ड ऐप के अंदर से नहीं बदले जा सकते। " +
                    "लेकिन आप अभी यहीं से बैकग्राउंड रंग, थीम, आवाज़ (तेज़/धीमी/बंद), भाषा, Turbo और टैब तुरंत बदल सकते हैं।"
            } else {
                "यह कमांड समझ नहीं आया। सही उदाहरण: \"बैकग्राउंड लाल करो\", \"JARVIS थीम चालू करो\", \"आवाज़ तेज़ करो\", \"हिंदी भाषा लगाओ\", या \"रीसेट करो\"।"
            }
            return DynamicControlPlan(
                rawCommand = clean,
                isSupported = false,
                honestNotice = honestMsg
            )
        }

        val partialNotice = if (asksImpossibleCodeEdit) {
            "नोट: कोड/APK से जुड़े हिस्से इंस्टॉल होने के बाद नहीं बदल सकते, इसलिए सिर्फ सपोर्टेड सेटिंग्स तुरंत लागू की गई हैं।"
        } else null

        return DynamicControlPlan(
            rawCommand = clean,
            isSupported = true,
            bgColorSpec = colorSpec,
            themeId = detectedTheme,
            enableVedicTheme = enableVedicTheme,
            vedicThemeOverride = vedicOverride,
            autoSpeak = autoSpeak,
            voicePitchDelta = pitchDelta,
            voiceRateDelta = rateDelta,
            resetVoiceOverrides = resetVoice,
            companionMode = detectedMood,
            language = detectedLanguage,
            turboMode = turboMode,
            masterAutomation = masterAutomation,
            navigateTab = navTab,
            navigateHomeMode = navHomeMode,
            appliedDescriptions = changes,
            honestNotice = partialNotice
        )
    }

    private fun detectTheme(norm: String): SynvorixThemeId? {
        val mentionsTheme = containsAny(norm, listOf("थीम", "theme", "मोड", "mode", "लगाओ", "चालू", "activate", "enable", "apply"))
        if (!mentionsTheme) return null
        return when {
            containsAny(norm, listOf("जार्विस", "jarvis")) -> SynvorixThemeId.JARVIS
            containsAny(norm, listOf("लव", "प्यार", "रोमांटिक", "love")) -> SynvorixThemeId.LOVE
            containsAny(norm, listOf("हैकर", "मैट्रिक्स", "hacker", "matrix")) -> SynvorixThemeId.HACKER
            containsAny(norm, listOf("साइबरपंक", "नियॉन", "cyberpunk", "neon")) -> SynvorixThemeId.CYBERPUNK_NEON
            containsAny(norm, listOf("ब्लड", "blood")) -> SynvorixThemeId.DARK_BLOOD_RED
            containsAny(norm, listOf("माया", "maya")) -> SynvorixThemeId.MAYA
            containsAny(norm, listOf("मास्टर", "कंप्यूटर", "cyber master")) -> SynvorixThemeId.COMPUTER_MASTER
            containsAny(norm, listOf("एनर्जी", "energy")) -> SynvorixThemeId.ENERGY
            containsAny(norm, listOf("नाइट", "रात", "night")) -> SynvorixThemeId.NIGHT
            containsAny(norm, listOf("डे", "दिन", "daylight", "day theme", "light theme")) -> SynvorixThemeId.DAY
            containsAny(norm, listOf("गुलाबी", "pink", "rose gold", "रोज गोल्ड")) -> SynvorixThemeId.STUDIO_ROSE_GOLD
            containsAny(norm, listOf("लाल गुलाब", "crimson flora")) -> SynvorixThemeId.STUDIO_CRIMSON_FLORA
            containsAny(norm, listOf("बगीचा", "रंग-बिरंगी", "floral", "flower", "rainbow")) -> SynvorixThemeId.STUDIO_RAINBOW_GARDEN
            containsAny(norm, listOf("गोल्ड थीम", "studio gold", "स्वर्ण")) -> SynvorixThemeId.STUDIO_GOLD
            containsAny(norm, listOf("नीलम", "sapphire")) -> SynvorixThemeId.STUDIO_SAPPHIRE
            containsAny(norm, listOf("पन्ना", "हरियाली", "emerald")) -> SynvorixThemeId.STUDIO_EMERALD
            containsAny(norm, listOf("जामुनी", "amethyst")) -> SynvorixThemeId.STUDIO_AMETHYST
            else -> null
        }
    }

    private fun detectBackgroundColor(norm: String): DynamicColorSpec? {
        return colorMap.firstOrNull { (keywords, _) ->
            containsAny(norm, keywords)
        }?.second
    }

    private fun containsAny(haystack: String, needles: List<String>): Boolean {
        return needles.any { haystack.contains(it) }
    }
}
