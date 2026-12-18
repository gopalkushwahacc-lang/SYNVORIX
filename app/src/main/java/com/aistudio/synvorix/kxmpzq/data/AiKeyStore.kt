package com.aistudio.synvorix.kxmpzq.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.model.VoiceKeyStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import com.aistudio.synvorix.kxmpzq.security.VaultCrypto
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.aiKeyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "synvorix_ai_studio_keys"
)

data class AiKeyStatus(
    val hasKey: Boolean = false,
    val maskedKey: String = "",
    val activeModel: String = "gemini-3.5-flash-lite",
    val verifiedAtMillis: Long = 0L
)

data class YouTubeRefreshBundle(
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val clientId: String? = null,
    val clientSecret: String? = null,
    val expiresAtMillis: Long = 0L
)

data class DynamicControlSettings(
    val customBgColorHex: Long? = null,
    val customAccentColorHex: Long? = null,
    val customBgLabel: String = "",
    val useVedicTheme: Boolean = true,
    val vedicThemeOverride: String? = null,
    val voicePitchOverride: Float? = null,
    val voiceRateOverride: Float? = null,
    val lastCommandSummary: String = ""
)

data class WorkerPlatformKeysStatus(
    val hasFiverrKey: Boolean = false,
    val maskedFiverrKey: String = "",
    val hasUpworkKey: Boolean = false,
    val maskedUpworkKey: String = "",
    val hasWhatsAppKey: Boolean = false,
    val maskedWhatsAppKey: String = "",
    val hasVideoEditorKey: Boolean = false,
    val maskedVideoEditorKey: String = ""
)

class AiKeyStore(private val context: Context) {
    private val appContext = context.applicationContext

    init {
        VaultCrypto.init(appContext)
    }

    companion object {
        const val DEFAULT_ELEVENLABS_FEMALE_VOICE = "21m00Tcm4TlvDq8ikWAM"

        private val KEY_CIPHERTEXT = stringPreferencesKey("ai_studio_key_cipher")
        private val KEY_IV = stringPreferencesKey("ai_studio_key_iv")
        private val KEY_MASKED = stringPreferencesKey("ai_studio_key_masked")
        private val KEY_MODEL = stringPreferencesKey("ai_studio_active_model")
        private val KEY_VERIFIED_AT = longPreferencesKey("ai_studio_verified_at")

        private val ELEVEN_CIPHER = stringPreferencesKey("elevenlabs_key_cipher")
        private val ELEVEN_IV = stringPreferencesKey("elevenlabs_key_iv")
        private val ELEVEN_MASKED = stringPreferencesKey("elevenlabs_key_masked")
        private val ELEVEN_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")

        private val GTTS_CIPHER = stringPreferencesKey("gtts_key_cipher")
        private val GTTS_IV = stringPreferencesKey("gtts_key_iv")
        private val GTTS_MASKED = stringPreferencesKey("gtts_key_masked")

        private val YT_API_CIPHER = stringPreferencesKey("yt_api_key_cipher")
        private val YT_API_IV = stringPreferencesKey("yt_api_key_iv")
        private val YT_API_MASKED = stringPreferencesKey("yt_api_key_masked")

        private val YT_OAUTH_CIPHER = stringPreferencesKey("yt_oauth_cipher")
        private val YT_OAUTH_IV = stringPreferencesKey("yt_oauth_iv")
        private val YT_OAUTH_MASKED = stringPreferencesKey("yt_oauth_masked")
        private val YT_REFRESH_CIPHER = stringPreferencesKey("yt_refresh_cipher")
        private val YT_REFRESH_IV = stringPreferencesKey("yt_refresh_iv")
        private val YT_REFRESH_MASKED = stringPreferencesKey("yt_refresh_masked")
        private val YT_CLIENT_ID_CIPHER = stringPreferencesKey("yt_client_id_cipher")
        private val YT_CLIENT_ID_IV = stringPreferencesKey("yt_client_id_iv")
        private val YT_CLIENT_SECRET_CIPHER = stringPreferencesKey("yt_client_secret_cipher")
        private val YT_CLIENT_SECRET_IV = stringPreferencesKey("yt_client_secret_iv")
        private val YT_TOKEN_EXPIRES_AT = longPreferencesKey("yt_token_expires_at")
        private val YT_LAST_REFRESHED_AT = longPreferencesKey("yt_last_refreshed_at")
        private val YT_LAST_REFRESH_STATUS = stringPreferencesKey("yt_last_refresh_status")
        private val YT_CHANNEL_LABEL = stringPreferencesKey("yt_channel_label")
        private val YT_PRIVACY = stringPreferencesKey("yt_default_privacy")

        private val PAYOUT_HOLDER = stringPreferencesKey("payout_account_holder")
        private val PAYOUT_TARGET = stringPreferencesKey("payout_upi_or_bank")
        private val PAYOUT_METHOD = stringPreferencesKey("payout_preferred_method")
        private val PAYOUT_BOUNTY_HANDLE = stringPreferencesKey("payout_bounty_handle")
        private val PAYOUT_AUTO_QUEUE = booleanPreferencesKey("payout_auto_queue")

        private val PREF_TURBO_MODE = booleanPreferencesKey("pref_turbo_mode")
        private val PREF_AUTO_SPEAK = booleanPreferencesKey("pref_auto_speak")

        private val DYN_BG_HEX = longPreferencesKey("dyn_custom_bg_hex")
        private val DYN_ACCENT_HEX = longPreferencesKey("dyn_custom_accent_hex")
        private val DYN_BG_LABEL = stringPreferencesKey("dyn_custom_bg_label")
        private val DYN_USE_VEDIC = booleanPreferencesKey("dyn_use_vedic_theme")
        private val DYN_VEDIC_OVERRIDE = stringPreferencesKey("dyn_vedic_override")
        private val DYN_VEDIC_OVERRIDE_DATE = stringPreferencesKey("dyn_vedic_override_date")
        private val DYN_VOICE_PITCH = floatPreferencesKey("dyn_voice_pitch")
        private val DYN_VOICE_RATE = floatPreferencesKey("dyn_voice_rate")
        private val DYN_LAST_SUMMARY = stringPreferencesKey("dyn_last_summary")

        private val FIVERR_CIPHER = stringPreferencesKey("worker_fiverr_cipher")
        private val FIVERR_IV = stringPreferencesKey("worker_fiverr_iv")
        private val FIVERR_MASKED = stringPreferencesKey("worker_fiverr_masked")

        private val UPWORK_CIPHER = stringPreferencesKey("worker_upwork_cipher")
        private val UPWORK_IV = stringPreferencesKey("worker_upwork_iv")
        private val UPWORK_MASKED = stringPreferencesKey("worker_upwork_masked")

        private val WA_CIPHER = stringPreferencesKey("worker_wa_cipher")
        private val WA_IV = stringPreferencesKey("worker_wa_iv")
        private val WA_MASKED = stringPreferencesKey("worker_wa_masked")

        private val VIDEO_ED_CIPHER = stringPreferencesKey("worker_video_ed_cipher")
        private val VIDEO_ED_IV = stringPreferencesKey("worker_video_ed_iv")
        private val VIDEO_ED_MASKED = stringPreferencesKey("worker_video_ed_masked")

        private val CC_EXTRA_KEYS_JSON = stringPreferencesKey("control_center_extra_keys_json")
    }

    val keyStatusFlow: Flow<AiKeyStatus> = appContext.aiKeyDataStore.data.map { prefs ->
        val cipher = prefs[KEY_CIPHERTEXT].orEmpty()
        val iv = prefs[KEY_IV].orEmpty()
        val masked = prefs[KEY_MASKED].orEmpty()
        val rawModel = prefs[KEY_MODEL].orEmpty()
        val model = when {
            rawModel.isBlank() || rawModel.contains("2.5") -> "gemini-3.5-flash-lite"
            else -> rawModel
        }
        val verifiedAt = prefs[KEY_VERIFIED_AT] ?: 0L
        AiKeyStatus(
            hasKey = cipher.isNotBlank() && iv.isNotBlank(),
            maskedKey = masked,
            activeModel = model,
            verifiedAtMillis = verifiedAt
        )
    }

    val voiceKeyStatusFlow: Flow<VoiceKeyStatus> = appContext.aiKeyDataStore.data.map { prefs ->
        val elCipher = prefs[ELEVEN_CIPHER].orEmpty()
        val elIv = prefs[ELEVEN_IV].orEmpty()
        val gtCipher = prefs[GTTS_CIPHER].orEmpty()
        val gtIv = prefs[GTTS_IV].orEmpty()
        VoiceKeyStatus(
            hasElevenLabsKey = elCipher.isNotBlank() && elIv.isNotBlank(),
            maskedElevenLabsKey = prefs[ELEVEN_MASKED].orEmpty(),
            elevenLabsVoiceId = prefs[ELEVEN_VOICE_ID].orEmpty().ifBlank { DEFAULT_ELEVENLABS_FEMALE_VOICE },
            hasGoogleTtsKey = gtCipher.isNotBlank() && gtIv.isNotBlank(),
            maskedGoogleTtsKey = prefs[GTTS_MASKED].orEmpty()
        )
    }

    val youtubeConnectStatusFlow: Flow<YouTubeConnectStatus> = appContext.aiKeyDataStore.data.map { prefs ->
        val apiCipher = prefs[YT_API_CIPHER].orEmpty()
        val apiIv = prefs[YT_API_IV].orEmpty()
        val oauthCipher = prefs[YT_OAUTH_CIPHER].orEmpty()
        val oauthIv = prefs[YT_OAUTH_IV].orEmpty()
        val refreshCipher = prefs[YT_REFRESH_CIPHER].orEmpty()
        val refreshIv = prefs[YT_REFRESH_IV].orEmpty()
        val clientIdCipher = prefs[YT_CLIENT_ID_CIPHER].orEmpty()
        val clientIdIv = prefs[YT_CLIENT_ID_IV].orEmpty()
        YouTubeConnectStatus(
            hasApiKey = apiCipher.isNotBlank() && apiIv.isNotBlank(),
            maskedApiKey = prefs[YT_API_MASKED].orEmpty(),
            hasOAuthToken = oauthCipher.isNotBlank() && oauthIv.isNotBlank(),
            maskedOAuthToken = prefs[YT_OAUTH_MASKED].orEmpty(),
            channelLabel = prefs[YT_CHANNEL_LABEL].orEmpty(),
            defaultPrivacy = YouTubePrivacy.fromRaw(prefs[YT_PRIVACY].orEmpty()),
            hasRefreshToken = refreshCipher.isNotBlank() && refreshIv.isNotBlank(),
            maskedRefreshToken = prefs[YT_REFRESH_MASKED].orEmpty(),
            hasOAuthClientConfig = clientIdCipher.isNotBlank() && clientIdIv.isNotBlank(),
            tokenExpiresAtMillis = prefs[YT_TOKEN_EXPIRES_AT] ?: 0L,
            lastRefreshedAtMillis = prefs[YT_LAST_REFRESHED_AT] ?: 0L,
            lastRefreshStatus = prefs[YT_LAST_REFRESH_STATUS].orEmpty()
        )
    }

    val payoutAccountFlow: Flow<PayoutAccountProfile> = appContext.aiKeyDataStore.data.map { prefs ->
        PayoutAccountProfile(
            accountHolder = prefs[PAYOUT_HOLDER].orEmpty(),
            upiOrBankTarget = prefs[PAYOUT_TARGET].orEmpty(),
            preferredMethod = PayoutMethod.fromRaw(prefs[PAYOUT_METHOD].orEmpty()),
            bountyPlatformHandle = prefs[PAYOUT_BOUNTY_HANDLE].orEmpty(),
            autoQueuePendingPayout = prefs[PAYOUT_AUTO_QUEUE] ?: true
        )
    }

    val turboModeFlow: Flow<Boolean> = appContext.aiKeyDataStore.data.map { prefs ->
        prefs[PREF_TURBO_MODE] ?: true
    }

    val autoSpeakFlow: Flow<Boolean> = appContext.aiKeyDataStore.data.map { prefs ->
        prefs[PREF_AUTO_SPEAK] ?: true
    }

    val dynamicControlFlow: Flow<DynamicControlSettings> = appContext.aiKeyDataStore.data.map { prefs ->
        val todayKey = ApexDateTimeUtils.currentIstDateKey()
        val overrideDate = prefs[DYN_VEDIC_OVERRIDE_DATE].orEmpty()
        val activeVedicOverride = if (overrideDate == todayKey) {
            prefs[DYN_VEDIC_OVERRIDE]?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        DynamicControlSettings(
            customBgColorHex = prefs[DYN_BG_HEX],
            customAccentColorHex = prefs[DYN_ACCENT_HEX],
            customBgLabel = prefs[DYN_BG_LABEL].orEmpty(),
            useVedicTheme = prefs[DYN_USE_VEDIC] ?: true,
            vedicThemeOverride = activeVedicOverride,
            voicePitchOverride = prefs[DYN_VOICE_PITCH],
            voiceRateOverride = prefs[DYN_VOICE_RATE],
            lastCommandSummary = prefs[DYN_LAST_SUMMARY].orEmpty()
        )
    }

    val workerPlatformKeysFlow: Flow<WorkerPlatformKeysStatus> = appContext.aiKeyDataStore.data.map { prefs ->
        WorkerPlatformKeysStatus(
            hasFiverrKey = !prefs[FIVERR_CIPHER].isNullOrBlank() && !prefs[FIVERR_IV].isNullOrBlank(),
            maskedFiverrKey = prefs[FIVERR_MASKED].orEmpty(),
            hasUpworkKey = !prefs[UPWORK_CIPHER].isNullOrBlank() && !prefs[UPWORK_IV].isNullOrBlank(),
            maskedUpworkKey = prefs[UPWORK_MASKED].orEmpty(),
            hasWhatsAppKey = !prefs[WA_CIPHER].isNullOrBlank() && !prefs[WA_IV].isNullOrBlank(),
            maskedWhatsAppKey = prefs[WA_MASKED].orEmpty(),
            hasVideoEditorKey = !prefs[VIDEO_ED_CIPHER].isNullOrBlank() && !prefs[VIDEO_ED_IV].isNullOrBlank(),
            maskedVideoEditorKey = prefs[VIDEO_ED_MASKED].orEmpty()
        )
    }

    suspend fun setTurboMode(enabled: Boolean) {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[PREF_TURBO_MODE] = enabled
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[PREF_AUTO_SPEAK] = enabled
        }
    }

    suspend fun updateDynamicColors(
        bgHex: Long?,
        accentHex: Long?,
        bgLabel: String,
        useVedicTheme: Boolean,
        summary: String
    ) {
        appContext.aiKeyDataStore.edit { prefs ->
            if (bgHex != null) prefs[DYN_BG_HEX] = bgHex else prefs.remove(DYN_BG_HEX)
            if (accentHex != null) prefs[DYN_ACCENT_HEX] = accentHex else prefs.remove(DYN_ACCENT_HEX)
            if (bgLabel.isNotBlank()) prefs[DYN_BG_LABEL] = bgLabel else prefs.remove(DYN_BG_LABEL)
            prefs[DYN_USE_VEDIC] = useVedicTheme
            if (summary.isNotBlank()) prefs[DYN_LAST_SUMMARY] = summary
        }
    }

    suspend fun setUseVedicTheme(useVedic: Boolean, vedicOverride: String? = null, summary: String = "") {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[DYN_USE_VEDIC] = useVedic
            if (useVedic) {
                prefs.remove(DYN_BG_HEX)
                prefs.remove(DYN_ACCENT_HEX)
                prefs.remove(DYN_BG_LABEL)
                if (vedicOverride != null) {
                    prefs[DYN_VEDIC_OVERRIDE] = vedicOverride
                    prefs[DYN_VEDIC_OVERRIDE_DATE] = ApexDateTimeUtils.currentIstDateKey()
                } else {
                    prefs.remove(DYN_VEDIC_OVERRIDE)
                    prefs.remove(DYN_VEDIC_OVERRIDE_DATE)
                }
            }
            if (summary.isNotBlank()) prefs[DYN_LAST_SUMMARY] = summary
        }
    }

    suspend fun updateDynamicVoiceOverrides(
        pitch: Float?,
        rate: Float?,
        summary: String = ""
    ) {
        appContext.aiKeyDataStore.edit { prefs ->
            if (pitch != null) prefs[DYN_VOICE_PITCH] = pitch.coerceIn(0.6f, 1.6f) else prefs.remove(DYN_VOICE_PITCH)
            if (rate != null) prefs[DYN_VOICE_RATE] = rate.coerceIn(0.6f, 1.8f) else prefs.remove(DYN_VOICE_RATE)
            if (summary.isNotBlank()) prefs[DYN_LAST_SUMMARY] = summary
        }
    }

    suspend fun setDynamicSummary(summary: String) {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[DYN_LAST_SUMMARY] = summary
        }
    }

    suspend fun resetDynamicControls() {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs.remove(DYN_BG_HEX)
            prefs.remove(DYN_ACCENT_HEX)
            prefs.remove(DYN_BG_LABEL)
            prefs[DYN_USE_VEDIC] = true
            prefs.remove(DYN_VEDIC_OVERRIDE)
            prefs.remove(DYN_VEDIC_OVERRIDE_DATE)
            prefs.remove(DYN_VOICE_PITCH)
            prefs.remove(DYN_VOICE_RATE)
            prefs[DYN_LAST_SUMMARY] = "सभी रंग, थीम और आवाज़ डिफ़ॉल्ट पर रीसेट हो गए हैं।"
        }
    }

    suspend fun savePayoutAccount(profile: PayoutAccountProfile) {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[PAYOUT_HOLDER] = profile.accountHolder.trim().take(80)
            prefs[PAYOUT_TARGET] = profile.upiOrBankTarget.trim().take(120)
            prefs[PAYOUT_METHOD] = profile.preferredMethod.name
            prefs[PAYOUT_BOUNTY_HANDLE] = profile.bountyPlatformHandle.trim().take(80)
            prefs[PAYOUT_AUTO_QUEUE] = profile.autoQueuePendingPayout
        }
    }

    suspend fun saveKey(rawKey: String, verifiedModel: String = "gemini-3.5-flash-lite") {
        val clean = rawKey.trim()
        require(clean.length >= 10) { "Google AI Studio key appears too short." }
        val normalizedModel = if (verifiedModel.isBlank() || verifiedModel.contains("2.5")) {
            "gemini-3.5-flash-lite"
        } else {
            verifiedModel
        }
        VaultCrypto.saveMirrorSecret(appContext, "gemini_api_key", clean)
        val encrypted = VaultCrypto.encrypt(clean)
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[KEY_CIPHERTEXT] = encrypted.ciphertextBase64
            prefs[KEY_IV] = encrypted.ivBase64
            prefs[KEY_MASKED] = encrypted.maskedPreview
            prefs[KEY_MODEL] = normalizedModel
            prefs[KEY_VERIFIED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun getDecryptedKey(): String? {
        val prefs = appContext.aiKeyDataStore.data.first()
        val cipher = prefs[KEY_CIPHERTEXT]
        val iv = prefs[KEY_IV]
        val fromStore = if (cipher != null && iv != null) {
            VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
        } else null
        return fromStore ?: VaultCrypto.readMirrorSecret(appContext, "gemini_api_key")
    }

    suspend fun getPreferredModel(): String {
        val prefs = appContext.aiKeyDataStore.data.first()
        val raw = prefs[KEY_MODEL].orEmpty()
        return if (raw.isBlank() || raw.contains("2.5")) "gemini-3.5-flash-lite" else raw
    }

    suspend fun clearKey() {
        VaultCrypto.removeMirrorSecret(appContext, "gemini_api_key")
        appContext.aiKeyDataStore.edit { prefs ->
            prefs.remove(KEY_CIPHERTEXT)
            prefs.remove(KEY_IV)
            prefs.remove(KEY_MASKED)
            prefs.remove(KEY_VERIFIED_AT)
        }
    }

    suspend fun saveElevenLabsKey(rawKey: String, voiceId: String = DEFAULT_ELEVENLABS_FEMALE_VOICE) {
        val clean = rawKey.trim()
        require(clean.length >= 8) { "ElevenLabs API key is too short." }
        val encrypted = VaultCrypto.encrypt(clean)
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[ELEVEN_CIPHER] = encrypted.ciphertextBase64
            prefs[ELEVEN_IV] = encrypted.ivBase64
            prefs[ELEVEN_MASKED] = encrypted.maskedPreview
            prefs[ELEVEN_VOICE_ID] = voiceId.trim().ifBlank { DEFAULT_ELEVENLABS_FEMALE_VOICE }
        }
    }

    suspend fun getDecryptedElevenLabsKey(): Pair<String, String>? {
        val prefs = appContext.aiKeyDataStore.data.first()
        val cipher = prefs[ELEVEN_CIPHER] ?: return null
        val iv = prefs[ELEVEN_IV] ?: return null
        val key = VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val voiceId = prefs[ELEVEN_VOICE_ID].orEmpty().ifBlank { DEFAULT_ELEVENLABS_FEMALE_VOICE }
        return key to voiceId
    }

    suspend fun clearElevenLabsKey() {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs.remove(ELEVEN_CIPHER)
            prefs.remove(ELEVEN_IV)
            prefs.remove(ELEVEN_MASKED)
        }
    }

    suspend fun saveGoogleTtsKey(rawKey: String) {
        val clean = rawKey.trim()
        require(clean.length >= 10) { "Google Cloud TTS API key is too short." }
        val encrypted = VaultCrypto.encrypt(clean)
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[GTTS_CIPHER] = encrypted.ciphertextBase64
            prefs[GTTS_IV] = encrypted.ivBase64
            prefs[GTTS_MASKED] = encrypted.maskedPreview
        }
    }

    suspend fun getDecryptedGoogleTtsKey(): String? {
        val prefs = appContext.aiKeyDataStore.data.first()
        val cipher = prefs[GTTS_CIPHER] ?: return null
        val iv = prefs[GTTS_IV] ?: return null
        return VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun clearGoogleTtsKey() {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs.remove(GTTS_CIPHER)
            prefs.remove(GTTS_IV)
            prefs.remove(GTTS_MASKED)
        }
    }

    suspend fun saveYouTubeConnect(
        apiKey: String,
        oauthToken: String,
        channelLabel: String,
        privacy: YouTubePrivacy,
        refreshToken: String = "",
        oauthClientId: String = "",
        oauthClientSecret: String = "",
        expiresInSeconds: Long = 0L
    ) {
        val cleanApi = apiKey.trim()
        val cleanToken = oauthToken.trim().removePrefix("Bearer ").trim()
        val cleanRefresh = refreshToken.trim()
        val cleanClientId = oauthClientId.trim()
        val cleanClientSecret = oauthClientSecret.trim()
        require(
            cleanApi.isNotBlank() ||
                cleanToken.isNotBlank() ||
                cleanRefresh.isNotBlank() ||
                cleanClientId.isNotBlank()
        ) {
            "YouTube Data API Key, OAuth Token, या Refresh Token में से कम से कम एक डालें।"
        }
        if (cleanApi.isNotBlank()) {
            require(cleanApi.length >= 12) { "YouTube Data API Key looks too short." }
        }
        if (cleanToken.isNotBlank()) {
            require(cleanToken.length >= 15) { "YouTube OAuth Access Token looks too short." }
        }
        if (cleanRefresh.isNotBlank()) {
            require(cleanRefresh.length >= 15) { "YouTube Refresh Token looks too short." }
        }

        if (cleanApi.isNotBlank()) VaultCrypto.saveMirrorSecret(appContext, "yt_api_key", cleanApi)
        if (cleanToken.isNotBlank()) VaultCrypto.saveMirrorSecret(appContext, "yt_oauth_token", cleanToken)
        if (cleanRefresh.isNotBlank()) VaultCrypto.saveMirrorSecret(appContext, "yt_refresh_token", cleanRefresh)
        if (cleanClientId.isNotBlank()) VaultCrypto.saveMirrorSecret(appContext, "yt_client_id", cleanClientId)
        if (cleanClientSecret.isNotBlank()) VaultCrypto.saveMirrorSecret(appContext, "yt_client_secret", cleanClientSecret)

        val encApi = if (cleanApi.isNotBlank()) VaultCrypto.encrypt(cleanApi) else null
        val encOAuth = if (cleanToken.isNotBlank()) VaultCrypto.encrypt(cleanToken) else null
        val encRefresh = if (cleanRefresh.isNotBlank()) VaultCrypto.encrypt(cleanRefresh) else null
        val encClientId = if (cleanClientId.isNotBlank()) VaultCrypto.encrypt(cleanClientId) else null
        val encClientSecret = if (cleanClientSecret.isNotBlank()) VaultCrypto.encrypt(cleanClientSecret) else null

        appContext.aiKeyDataStore.edit { prefs ->
            if (encApi != null) {
                prefs[YT_API_CIPHER] = encApi.ciphertextBase64
                prefs[YT_API_IV] = encApi.ivBase64
                prefs[YT_API_MASKED] = encApi.maskedPreview
            }
            if (encOAuth != null) {
                prefs[YT_OAUTH_CIPHER] = encOAuth.ciphertextBase64
                prefs[YT_OAUTH_IV] = encOAuth.ivBase64
                prefs[YT_OAUTH_MASKED] = encOAuth.maskedPreview
                if (expiresInSeconds > 0L) {
                    prefs[YT_TOKEN_EXPIRES_AT] = System.currentTimeMillis() + (expiresInSeconds * 1000L)
                }
            }
            if (encRefresh != null) {
                prefs[YT_REFRESH_CIPHER] = encRefresh.ciphertextBase64
                prefs[YT_REFRESH_IV] = encRefresh.ivBase64
                prefs[YT_REFRESH_MASKED] = encRefresh.maskedPreview
                prefs[YT_LAST_REFRESH_STATUS] = "Refresh Token saved (Hourly auto-refresh active)"
            }
            if (encClientId != null) {
                prefs[YT_CLIENT_ID_CIPHER] = encClientId.ciphertextBase64
                prefs[YT_CLIENT_ID_IV] = encClientId.ivBase64
            }
            if (encClientSecret != null) {
                prefs[YT_CLIENT_SECRET_CIPHER] = encClientSecret.ciphertextBase64
                prefs[YT_CLIENT_SECRET_IV] = encClientSecret.ivBase64
            }
            if (channelLabel.trim().isNotBlank()) {
                prefs[YT_CHANNEL_LABEL] = channelLabel.trim().take(60)
            }
            prefs[YT_PRIVACY] = privacy.name
        }
    }

    suspend fun setYouTubePrivacy(privacy: YouTubePrivacy) {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[YT_PRIVACY] = privacy.name
        }
    }

    suspend fun getDecryptedYouTubeApiKey(): String? {
        val prefs = appContext.aiKeyDataStore.data.first()
        val cipher = prefs[YT_API_CIPHER] ?: return null
        val iv = prefs[YT_API_IV] ?: return null
        return VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun getDecryptedYouTubeOAuthToken(): String? {
        val prefs = appContext.aiKeyDataStore.data.first()
        val cipher = prefs[YT_OAUTH_CIPHER] ?: return null
        val iv = prefs[YT_OAUTH_IV] ?: return null
        return VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun getYouTubeRefreshBundle(): YouTubeRefreshBundle {
        val prefs = appContext.aiKeyDataStore.data.first()
        fun dec(cKey: Preferences.Key<String>, iKey: Preferences.Key<String>): String? {
            val c = prefs[cKey] ?: return null
            val i = prefs[iKey] ?: return null
            return VaultCrypto.decrypt(c, i).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
        }
        return YouTubeRefreshBundle(
            accessToken = dec(YT_OAUTH_CIPHER, YT_OAUTH_IV),
            refreshToken = dec(YT_REFRESH_CIPHER, YT_REFRESH_IV),
            clientId = dec(YT_CLIENT_ID_CIPHER, YT_CLIENT_ID_IV),
            clientSecret = dec(YT_CLIENT_SECRET_CIPHER, YT_CLIENT_SECRET_IV),
            expiresAtMillis = prefs[YT_TOKEN_EXPIRES_AT] ?: 0L
        )
    }

    suspend fun updateRefreshedYouTubeAccessToken(
        newAccessToken: String,
        expiresInSeconds: Long,
        statusNote: String
    ) {
        val cleanToken = newAccessToken.trim().removePrefix("Bearer ").trim()
        require(cleanToken.length >= 15) { "Refreshed access token appears invalid." }
        val enc = VaultCrypto.encrypt(cleanToken)
        val now = System.currentTimeMillis()
        val ttlMs = expiresInSeconds.coerceIn(300L, 86_400L) * 1000L
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[YT_OAUTH_CIPHER] = enc.ciphertextBase64
            prefs[YT_OAUTH_IV] = enc.ivBase64
            prefs[YT_OAUTH_MASKED] = enc.maskedPreview
            prefs[YT_TOKEN_EXPIRES_AT] = now + ttlMs
            prefs[YT_LAST_REFRESHED_AT] = now
            prefs[YT_LAST_REFRESH_STATUS] = statusNote.take(180)
        }
    }

    suspend fun recordYouTubeRefreshStatus(statusNote: String) {
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[YT_LAST_REFRESH_STATUS] = statusNote.take(180)
        }
    }

    suspend fun clearYouTubeConnect() {
        listOf("yt_api_key", "yt_oauth_token", "yt_refresh_token", "yt_client_id", "yt_client_secret")
            .forEach { VaultCrypto.removeMirrorSecret(appContext, it) }
        appContext.aiKeyDataStore.edit { prefs ->
            prefs.remove(YT_API_CIPHER)
            prefs.remove(YT_API_IV)
            prefs.remove(YT_API_MASKED)
            prefs.remove(YT_OAUTH_CIPHER)
            prefs.remove(YT_OAUTH_IV)
            prefs.remove(YT_OAUTH_MASKED)
            prefs.remove(YT_REFRESH_CIPHER)
            prefs.remove(YT_REFRESH_IV)
            prefs.remove(YT_REFRESH_MASKED)
            prefs.remove(YT_CLIENT_ID_CIPHER)
            prefs.remove(YT_CLIENT_ID_IV)
            prefs.remove(YT_CLIENT_SECRET_CIPHER)
            prefs.remove(YT_CLIENT_SECRET_IV)
            prefs.remove(YT_TOKEN_EXPIRES_AT)
            prefs.remove(YT_LAST_REFRESHED_AT)
            prefs.remove(YT_LAST_REFRESH_STATUS)
            prefs.remove(YT_CHANNEL_LABEL)
        }
    }

    suspend fun saveWorkerPlatformKey(platform: String, rawKey: String) {
        val clean = rawKey.trim()
        require(clean.length >= 6) { "$platform API key appears too short." }
        val encrypted = VaultCrypto.encrypt(clean)
        val (cipherKey, ivKey, maskedKey) = workerKeyTriple(platform)
        appContext.aiKeyDataStore.edit { prefs ->
            prefs[cipherKey] = encrypted.ciphertextBase64
            prefs[ivKey] = encrypted.ivBase64
            prefs[maskedKey] = encrypted.maskedPreview
        }
    }

    suspend fun getDecryptedWorkerPlatformKey(platform: String): String? {
        val (cipherKey, ivKey, _) = workerKeyTriple(platform)
        val prefs = appContext.aiKeyDataStore.data.first()
        val cipher = prefs[cipherKey] ?: return null
        val iv = prefs[ivKey] ?: return null
        return VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun clearWorkerPlatformKey(platform: String) {
        val (cipherKey, ivKey, maskedKey) = workerKeyTriple(platform)
        appContext.aiKeyDataStore.edit { prefs ->
            prefs.remove(cipherKey)
            prefs.remove(ivKey)
            prefs.remove(maskedKey)
        }
    }

    private fun workerKeyTriple(platform: String): Triple<Preferences.Key<String>, Preferences.Key<String>, Preferences.Key<String>> {
        return when (platform.uppercase()) {
            "FIVERR" -> Triple(FIVERR_CIPHER, FIVERR_IV, FIVERR_MASKED)
            "UPWORK" -> Triple(UPWORK_CIPHER, UPWORK_IV, UPWORK_MASKED)
            "WHATSAPP" -> Triple(WA_CIPHER, WA_IV, WA_MASKED)
            "VIDEO_EDITOR" -> Triple(VIDEO_ED_CIPHER, VIDEO_ED_IV, VIDEO_ED_MASKED)
            else -> Triple(FIVERR_CIPHER, FIVERR_IV, FIVERR_MASKED)
        }
    }

    val controlCenterExtraKeysFlow: Flow<Map<String, String>> = appContext.aiKeyDataStore.data.map { prefs ->
        val raw = prefs[CC_EXTRA_KEYS_JSON].orEmpty()
        if (raw.isBlank()) return@map emptyMap()
        runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { key ->
                    val obj = root.optJSONObject(key)
                    val masked = obj?.optString("masked").orEmpty()
                    if (masked.isNotBlank()) put(key, masked)
                }
            }
        }.getOrDefault(emptyMap())
    }

    suspend fun saveControlCenterExtraKey(slotKey: String, rawKey: String) {
        val clean = rawKey.trim()
        require(clean.length >= 6) { "$slotKey API key appears too short." }
        val encrypted = VaultCrypto.encrypt(clean)
        appContext.aiKeyDataStore.edit { prefs ->
            val currentRaw = prefs[CC_EXTRA_KEYS_JSON].orEmpty().ifBlank { "{}" }
            val root = runCatching { JSONObject(currentRaw) }.getOrElse { JSONObject() }
            val entry = JSONObject().apply {
                put("cipher", encrypted.ciphertextBase64)
                put("iv", encrypted.ivBase64)
                put("masked", encrypted.maskedPreview)
                put("updatedAt", System.currentTimeMillis())
            }
            root.put(slotKey, entry)
            prefs[CC_EXTRA_KEYS_JSON] = root.toString()
        }
    }

    suspend fun getDecryptedControlCenterExtraKey(slotKey: String): String? {
        val prefs = appContext.aiKeyDataStore.data.first()
        val raw = prefs[CC_EXTRA_KEYS_JSON].orEmpty()
        if (raw.isBlank()) return null
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val entry = root.optJSONObject(slotKey) ?: return null
        val cipher = entry.optString("cipher")
        val iv = entry.optString("iv")
        if (cipher.isBlank() || iv.isBlank()) return null
        return VaultCrypto.decrypt(cipher, iv).getOrNull()?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun clearControlCenterExtraKey(slotKey: String) {
        appContext.aiKeyDataStore.edit { prefs ->
            val currentRaw = prefs[CC_EXTRA_KEYS_JSON].orEmpty()
            if (currentRaw.isBlank()) return@edit
            val root = runCatching { JSONObject(currentRaw) }.getOrNull() ?: return@edit
            root.remove(slotKey)
            prefs[CC_EXTRA_KEYS_JSON] = root.toString()
        }
    }
}
