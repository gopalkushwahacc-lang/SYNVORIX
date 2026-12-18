package com.aistudio.synvorix.kxmpzq.data

import android.content.Context
import com.aistudio.synvorix.kxmpzq.health.DiagnosticLogStore
import com.aistudio.synvorix.kxmpzq.health.DiagnosticSeverity
import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class FetchedYouTubeMetadata(
    val videoId: String,
    val canonicalUrl: String,
    val title: String,
    val channelTitle: String,
    val description: String,
    val tags: List<String>,
    val durationIso: String,
    val thumbnailUrl: String?,
    val thumbnailJpeg: ByteArray?,
    val usedOfficialDataApi: Boolean
)

data class YouTubeUploadOutcome(
    val videoId: String,
    val videoUrl: String,
    val thumbnailUploaded: Boolean,
    val note: String
)

data class YouTubeKeywordSignals(
    val autocompleteQueries: List<String>,
    val trendingTitles: List<String>,
    val sourceSummary: String
)

data class YouTubeTokenRefreshResult(
    val accessToken: String,
    val expiresInSeconds: Long,
    val scope: String = "",
    val tokenType: String = "Bearer"
) {
    fun hasUploadScope(): Boolean {
        val clean = scope.trim()
        if (clean.isBlank()) return true // Google omits scope sometimes when unchanged
        val tokens = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        return tokens.any { token ->
            token.equals("https://www.googleapis.com/auth/youtube.upload", ignoreCase = true) ||
                token.equals("https://www.googleapis.com/auth/youtube", ignoreCase = true) ||
                token.equals("https://www.googleapis.com/auth/youtube.force-ssl", ignoreCase = true) ||
                token.equals("youtube.upload", ignoreCase = true)
        }
    }
}

class CountingFileRequestBody(
    private val file: File,
    private val mediaType: MediaType,
    private val onProgress: (Int) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType = mediaType
    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = contentLength().coerceAtLeast(1L)
        val buffer = ByteArray(8192)
        var uploaded = 0L
        var lastPct = -1
        FileInputStream(file).use { input ->
            var read = input.read(buffer)
            while (read != -1) {
                sink.write(buffer, 0, read)
                uploaded += read
                val pct = ((uploaded * 100L) / total).toInt().coerceIn(0, 100)
                if (pct != lastPct) {
                    lastPct = pct
                    onProgress(pct)
                }
                read = input.read(buffer)
            }
        }
        if (lastPct < 100) onProgress(100)
    }
}

class YouTubeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val MP4_MEDIA = "video/mp4".toMediaType()
        private val JPEG_MEDIA = "image/jpeg".toMediaType()
        private val VIDEO_ID_REGEX = Regex(
            "(?:youtube\\.com/(?:watch\\?.*v=|shorts/|embed/|live/)|youtu\\.be/)([A-Za-z0-9_-]{11})"
        )
        private val RAW_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    }

    fun extractVideoId(rawUrlOrId: String): String? {
        val clean = rawUrlOrId.trim()
        if (clean.isBlank()) return null
        if (RAW_ID_REGEX.matches(clean)) return clean
        return VIDEO_ID_REGEX.find(clean)?.groupValues?.getOrNull(1)
    }

    suspend fun fetchVideoMetadata(
        rawUrlOrId: String,
        youtubeDataApiKey: String?
    ): Result<FetchedYouTubeMetadata> = withContext(Dispatchers.IO) {
        try {
            val videoId = extractVideoId(rawUrlOrId)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Valid YouTube link daalein (e.g. https://youtu.be/... ya https://youtube.com/watch?v=...)")
                )
            val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
            val apiKey = youtubeDataApiKey?.trim().orEmpty()

            var title = ""
            var channel = ""
            var description = ""
            var tags = emptyList<String>()
            var durationIso = ""
            var thumbUrl: String? = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"
            var usedDataApi = false

            if (apiKey.isNotBlank()) {
                val url = "https://www.googleapis.com/youtube/v3/videos?part=snippet,contentDetails&id=$videoId&key=$apiKey"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val apiMsg = runCatching {
                            JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
                        }.getOrDefault("")
                        if (resp.code == 400 || resp.code == 403) {
                            throw IllegalStateException(
                                "YouTube API Key error (${resp.code}): ${apiMsg.ifBlank { "Check YouTube Data API v3 key in Vault." }}"
                            )
                        }
                    } else {
                        val items = JSONObject(bodyStr).optJSONArray("items")
                        if (items != null && items.length() > 0) {
                            val item = items.getJSONObject(0)
                            val snippet = item.optJSONObject("snippet")
                            val details = item.optJSONObject("contentDetails")
                            if (snippet != null) {
                                title = snippet.optString("title", "")
                                channel = snippet.optString("channelTitle", "")
                                description = snippet.optString("description", "")
                                val tagArr = snippet.optJSONArray("tags")
                                if (tagArr != null) {
                                    tags = (0 until tagArr.length()).mapNotNull {
                                        tagArr.optString(it).takeIf { t -> t.isNotBlank() }
                                    }.take(15)
                                }
                                val thumbs = snippet.optJSONObject("thumbnails")
                                thumbUrl = thumbs?.optJSONObject("maxres")?.optString("url")
                                    ?: thumbs?.optJSONObject("high")?.optString("url")
                                    ?: thumbs?.optJSONObject("medium")?.optString("url")
                                    ?: thumbUrl
                                usedDataApi = true
                            }
                            durationIso = details?.optString("duration", "").orEmpty()
                        }
                    }
                }
            }

            if (title.isBlank()) {
                val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
                val oembedReq = Request.Builder()
                    .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                    .get()
                    .build()
                runCatching {
                    httpClient.newCall(oembedReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val json = JSONObject(resp.body?.string().orEmpty())
                            title = json.optString("title", title)
                            channel = json.optString("author_name", channel)
                            val oembedThumb = json.optString("thumbnail_url", "")
                            if (oembedThumb.isNotBlank()) thumbUrl = oembedThumb
                        }
                    }
                }
            }

            val thumbBytes = thumbUrl?.let { url ->
                runCatching {
                    httpClient.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.bytes()?.takeIf { it.isNotEmpty() } else null
                    }
                }.getOrNull()
            }

            Result.success(
                FetchedYouTubeMetadata(
                    videoId = videoId,
                    canonicalUrl = canonicalUrl,
                    title = title.ifBlank { "YouTube Video ($videoId)" },
                    channelTitle = channel.ifBlank { "Creator Channel" },
                    description = description.take(1200),
                    tags = tags,
                    durationIso = durationIso,
                    thumbnailUrl = thumbUrl,
                    thumbnailJpeg = thumbBytes,
                    usedOfficialDataApi = usedDataApi
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchYouTubeKeywordSignals(
        query: String,
        youtubeDataApiKey: String?
    ): YouTubeKeywordSignals = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim().ifBlank { "hindi dj remix song" }
        val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
        val suggestions = mutableListOf<String>()
        val trendingTitles = mutableListOf<String>()
        val sourceNotes = mutableListOf<String>()

        runCatching {
            val url = "https://suggestqueries.google.com/complete/search?client=youtube&ds=yt&q=$encoded"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    val jsonStart = raw.indexOf('[')
                    if (jsonStart >= 0) {
                        val rootArr = JSONArray(raw.substring(jsonStart))
                        val sugArr = rootArr.optJSONArray(1)
                        if (sugArr != null) {
                            for (i in 0 until sugArr.length()) {
                                val entry = sugArr.optJSONArray(i)?.optString(0).orEmpty().trim()
                                    .ifBlank { sugArr.optString(i).trim() }
                                if (entry.isNotBlank()) suggestions.add(entry)
                            }
                        }
                    }
                }
            }
            if (suggestions.isNotEmpty()) sourceNotes.add("YouTube Autocomplete (${suggestions.size})")
        }

        val apiKey = youtubeDataApiKey?.trim().orEmpty()
        if (apiKey.isNotBlank()) {
            runCatching {
                val url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&order=viewCount&maxResults=8&q=$encoded&key=$apiKey"
                val req = Request.Builder().url(url).get().build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items")
                        if (items != null) {
                            for (i in 0 until items.length()) {
                                val title = items.optJSONObject(i)?.optJSONObject("snippet")?.optString("title").orEmpty().trim()
                                if (title.isNotBlank()) trendingTitles.add(title)
                            }
                        }
                    }
                }
                if (trendingTitles.isNotEmpty()) sourceNotes.add("YouTube API v3 Top Videos (${trendingTitles.size})")
            }
        }

        YouTubeKeywordSignals(
            autocompleteQueries = suggestions.distinct().take(10),
            trendingTitles = trendingTitles.distinct().take(8),
            sourceSummary = if (sourceNotes.isEmpty()) "Gemini AI Search Trends" else sourceNotes.joinToString(" + ")
        )
    }

    suspend fun uploadVideoResumable(
        oauthAccessToken: String,
        videoFile: File,
        title: String,
        description: String,
        tags: List<String>,
        privacy: YouTubePrivacy,
        thumbnailFile: File?,
        publishAtIsoUtc: String? = null,
        categoryId: String = "10",
        onProgress: (Int) -> Unit = {}
    ): Result<YouTubeUploadOutcome> = withContext(Dispatchers.IO) {
        try {
            val cleanToken = oauthAccessToken.trim().removePrefix("Bearer ").trim()
            if (cleanToken.length < 15) {
                return@withContext Result.failure(
                    IllegalStateException("Valid YouTube OAuth 2.0 Access Token required for video upload.")
                )
            }
            if (!videoFile.exists() || videoFile.length() <= 0L) {
                return@withContext Result.failure(
                    IllegalStateException("Video MP4 file missing on device. Render the MP4 first.")
                )
            }

            onProgress(2)
            val cleanSchedule = publishAtIsoUtc?.trim().orEmpty()
            val useSchedule = cleanSchedule.isNotBlank()

            val metadataJson = JSONObject().apply {
                put(
                    "snippet",
                    JSONObject().apply {
                        put("title", title.trim().take(98).ifBlank { "SYNVORIX Original Music" })
                        put(
                            "description",
                            buildString {
                                append(description.trim())
                                if (description.isNotBlank()) append("\n\n")
                                append("100% Original Royalty-Free AI Music generated with SYNVORIX.")
                            }.take(4900)
                        )
                        if (tags.isNotEmpty()) {
                            put("tags", JSONArray(tags.map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.take(20)))
                        }
                        put("categoryId", categoryId.trim().ifBlank { "10" })
                    }
                )
                put(
                    "status",
                    JSONObject().apply {
                        if (useSchedule) {
                            put("privacyStatus", "private")
                            put("publishAt", cleanSchedule)
                        } else {
                            put("privacyStatus", privacy.apiValue)
                        }
                        put("selfDeclaredMadeForKids", false)
                    }
                )
            }

            val initReq = Request.Builder()
                .url("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status")
                .addHeader("Authorization", "Bearer $cleanToken")
                .addHeader("X-Upload-Content-Length", videoFile.length().toString())
                .addHeader("X-Upload-Content-Type", "video/mp4")
                .post(metadataJson.toString().toRequestBody(JSON_MEDIA))
                .build()

            val uploadUrl = executeWithTransientRetry(initReq) { resp ->
                val errBody = if (!resp.isSuccessful) resp.body?.string().orEmpty() else ""
                if (!resp.isSuccessful) {
                    val msg = extractGoogleError(errBody, resp.code)
                    throw IllegalStateException(
                        if (resp.code == 401 || resp.code == 403) {
                            "YouTube OAuth Token expired or lacks youtube.upload scope (HTTP ${resp.code}): $msg"
                        } else {
                            "YouTube upload init failed (HTTP ${resp.code}): $msg"
                        }
                    )
                }
                resp.header("Location")
                    ?: throw IllegalStateException("YouTube API did not return resumable upload Location header.")
            }

            onProgress(8)
            val progressBody = CountingFileRequestBody(videoFile, MP4_MEDIA) { pct ->
                val scaled = 8 + ((pct * 84) / 100)
                onProgress(scaled.coerceIn(8, 92))
            }

            val putReq = Request.Builder()
                .url(uploadUrl)
                .addHeader("Authorization", "Bearer $cleanToken")
                .put(progressBody)
                .build()

            val uploadedVideoId = httpClient.newCall(putReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = extractGoogleError(bodyStr, resp.code)
                    throw IllegalStateException("YouTube MP4 upload failed (HTTP ${resp.code}): $msg")
                }
                JSONObject(bodyStr).optString("id").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("YouTube upload finished but returned no video ID.")
            }

            onProgress(95)
            var thumbUploaded = false
            var thumbNote = ""
            if (thumbnailFile != null && thumbnailFile.exists() && thumbnailFile.length() > 0L) {
                val thumbReq = Request.Builder()
                    .url("https://www.googleapis.com/upload/youtube/v3/thumbnails/set?videoId=$uploadedVideoId")
                    .addHeader("Authorization", "Bearer $cleanToken")
                    .post(thumbnailFile.asRequestBody(JPEG_MEDIA))
                    .build()
                runCatching {
                    httpClient.newCall(thumbReq).execute().use { tResp ->
                        if (tResp.isSuccessful) {
                            thumbUploaded = true
                        } else {
                            thumbNote = " (Note: Custom thumbnail skipped HTTP ${tResp.code} — channel verification may be needed)"
                        }
                    }
                }
            }
            onProgress(100)

            val watchUrl = "https://youtu.be/$uploadedVideoId"
            val statusMsg = if (useSchedule) {
                "Scheduled on YouTube to auto-publish at $cleanSchedule$thumbNote"
            } else {
                "Uploaded as ${privacy.label}$thumbNote"
            }
            Result.success(
                YouTubeUploadOutcome(
                    videoId = uploadedVideoId,
                    videoUrl = watchUrl,
                    thumbnailUploaded = thumbUploaded,
                    note = statusMsg
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> executeWithTransientRetry(
        request: Request,
        handler: (okhttp3.Response) -> T
    ): T {
        var lastErr: Exception? = null
        for (attempt in 0..1) {
            try {
                return httpClient.newCall(request).execute().use { resp ->
                    if (resp.code in listOf(500, 502, 503, 504) && attempt == 0) {
                        throw IOException("Transient HTTP ${resp.code}")
                    }
                    handler(resp)
                }
            } catch (io: IOException) {
                lastErr = io
                if (attempt == 0) delay(1500L) else throw io
            }
        }
        throw lastErr ?: IOException("YouTube request failed")
    }

    suspend fun refreshAccessToken(
        refreshToken: String,
        clientId: String,
        clientSecret: String = ""
    ): Result<YouTubeTokenRefreshResult> = withContext(Dispatchers.IO) {
        try {
            val cleanRefresh = refreshToken.trim()
            val cleanClientId = clientId.trim()
            val cleanSecret = clientSecret.trim()
            if (cleanRefresh.length < 15 || cleanClientId.length < 10) {
                return@withContext Result.failure(
                    IllegalStateException("🔑 YouTube Refresh Token और OAuth Client ID दोनों Vault → YouTube Connect में डालें।")
                )
            }
            val formBuilder = FormBody.Builder()
                .add("client_id", cleanClientId)
                .add("refresh_token", cleanRefresh)
                .add("grant_type", "refresh_token")
            if (cleanSecret.isNotBlank()) {
                formBuilder.add("client_secret", cleanSecret)
            }
            val req = Request.Builder()
                .url("https://oauth2.googleapis.com/token")
                .post(formBuilder.build())
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    val errCode = json?.optString("error").orEmpty()
                    val errDesc = json?.optString("error_description").orEmpty()
                    val msg = if (resp.code == 400 || resp.code == 401 || errCode == "invalid_grant") {
                        "🔄 YouTube OAuth Token एक्सपायर/अमान्य (${resp.code} $errCode): कृपया नया Refresh Token या Client ID डालें। $errDesc".trim()
                    } else {
                        "⚠️ YouTube Token Refresh विफल (HTTP ${resp.code}): ${errDesc.ifBlank { errCode }}".trim()
                    }
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                parseTokenRefreshJson(bodyStr)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException("⚠️ OAuth Refresh नेटवर्क त्रुटि: ${e.localizedMessage ?: "Connection failed"}", e))
        }
    }

    fun parseTokenRefreshJson(rawJson: String): Result<YouTubeTokenRefreshResult> = runCatching {
        val obj = JSONObject(rawJson)
        val token = obj.optString("access_token").trim()
        require(token.length >= 15) { "OAuth response missing valid access_token" }
        YouTubeTokenRefreshResult(
            accessToken = token,
            expiresInSeconds = obj.optLong("expires_in", 3600L).coerceAtLeast(300L),
            scope = obj.optString("scope"),
            tokenType = obj.optString("token_type", "Bearer")
        )
    }

    suspend fun ensureFreshOAuthToken(
        aiKeyStore: AiKeyStore,
        forceRefresh: Boolean = false,
        context: Context? = null
    ): Result<String> {
        val bundle = aiKeyStore.getYouTubeRefreshBundle()
        val now = System.currentTimeMillis()
        val currentToken = bundle.accessToken
        val hasRefreshCreds = !bundle.refreshToken.isNullOrBlank() && !bundle.clientId.isNullOrBlank()
        val isMissingOrExpiring = currentToken.isNullOrBlank() ||
            (bundle.expiresAtMillis > 0L && (bundle.expiresAtMillis - now) <= 5L * 60_000L)

        if (!forceRefresh && !currentToken.isNullOrBlank() && !isMissingOrExpiring) {
            return Result.success(currentToken)
        }
        if (hasRefreshCreds) {
            val refreshed = refreshAccessToken(
                refreshToken = bundle.refreshToken!!,
                clientId = bundle.clientId!!,
                clientSecret = bundle.clientSecret.orEmpty()
            )
            if (refreshed.isSuccess) {
                val r = refreshed.getOrThrow()
                val scopeOk = r.hasUploadScope()
                val note = if (scopeOk) {
                    "✅ Auto-refreshed via oauth2.googleapis.com (valid ~${r.expiresInSeconds / 60}m, youtube.upload OK)"
                } else {
                    "⚠️ Token refreshed, पर youtube.upload scope नहीं मिला (scope=${r.scope.take(60)})"
                }
                aiKeyStore.updateRefreshedYouTubeAccessToken(
                    newAccessToken = r.accessToken,
                    expiresInSeconds = r.expiresInSeconds,
                    statusNote = note
                )
                context?.let { ctx ->
                    DiagnosticLogStore.record(
                        context = ctx,
                        module = "YouTubeOAuth",
                        severity = if (scopeOk) DiagnosticSeverity.RECOVERED else DiagnosticSeverity.WARN,
                        titleHi = if (scopeOk) "YouTube Access Token ऑटो-रीफ्रेश सफल" else "youtube.upload Scope अनुपस्थित",
                        detailHi = note,
                        recoveryAction = "Hourly OAuth Refresh"
                    )
                }
                if (!scopeOk) {
                    return Result.failure(
                        IllegalStateException("⚠️ OAuth Token में youtube.upload अनुमति नहीं है। Google Cloud OAuth Consent में https://www.googleapis.com/auth/youtube.upload जोड़ें।")
                    )
                }
                return Result.success(r.accessToken)
            } else {
                val errMsg = refreshed.exceptionOrNull()?.message ?: "Refresh failed"
                aiKeyStore.recordYouTubeRefreshStatus(errMsg)
                context?.let { ctx ->
                    DiagnosticLogStore.record(
                        context = ctx,
                        module = "YouTubeOAuth",
                        severity = DiagnosticSeverity.ERROR,
                        httpCode = 401,
                        titleHi = "YouTube Token Refresh विफल",
                        detailHi = errMsg,
                        recoveryAction = "Fallback to valid cached token or await fresh Refresh Token"
                    )
                }
                if (!forceRefresh && !currentToken.isNullOrBlank() &&
                    (bundle.expiresAtMillis == 0L || bundle.expiresAtMillis > now)
                ) {
                    return Result.success(currentToken)
                }
                return Result.failure(refreshed.exceptionOrNull() ?: IllegalStateException(errMsg))
            }
        }
        if (!currentToken.isNullOrBlank()) {
            return Result.success(currentToken)
        }
        return Result.failure(
            IllegalStateException("🔑 YouTube OAuth Token या Refresh Token Vault में सेव नहीं है।")
        )
    }

    suspend fun uploadVideoWithAutoRefresh(
        aiKeyStore: AiKeyStore,
        videoFile: File,
        title: String,
        description: String,
        tags: List<String>,
        privacy: YouTubePrivacy,
        thumbnailFile: File?,
        publishAtIsoUtc: String? = null,
        categoryId: String = "10",
        context: Context? = null,
        onProgress: (Int) -> Unit = {}
    ): Result<YouTubeUploadOutcome> {
        val tokenRes = ensureFreshOAuthToken(aiKeyStore, forceRefresh = false, context = context)
        val token = tokenRes.getOrElse { return Result.failure(it) }
        val firstAttempt = uploadVideoResumable(
            oauthAccessToken = token,
            videoFile = videoFile,
            title = title,
            description = description,
            tags = tags,
            privacy = privacy,
            thumbnailFile = thumbnailFile,
            publishAtIsoUtc = publishAtIsoUtc,
            categoryId = categoryId,
            onProgress = onProgress
        )
        if (firstAttempt.isSuccess) return firstAttempt

        val errMsg = firstAttempt.exceptionOrNull()?.message.orEmpty()
        val isAuthExpired = errMsg.contains("401") || errMsg.contains("expired", ignoreCase = true)
        if (isAuthExpired) {
            val bundle = aiKeyStore.getYouTubeRefreshBundle()
            if (!bundle.refreshToken.isNullOrBlank() && !bundle.clientId.isNullOrBlank()) {
                val refreshed = ensureFreshOAuthToken(aiKeyStore, forceRefresh = true, context = context)
                val newToken = refreshed.getOrNull()
                if (!newToken.isNullOrBlank()) {
                    return uploadVideoResumable(
                        oauthAccessToken = newToken,
                        videoFile = videoFile,
                        title = title,
                        description = description,
                        tags = tags,
                        privacy = privacy,
                        thumbnailFile = thumbnailFile,
                        publishAtIsoUtc = publishAtIsoUtc,
                        categoryId = categoryId,
                        onProgress = onProgress
                    )
                }
            }
        }
        context?.let { ctx ->
            DiagnosticLogStore.record(
                context = ctx,
                module = "YouTubeUpload",
                severity = DiagnosticSeverity.ERROR,
                httpCode = Regex("HTTP (\\d{3})").find(errMsg)?.groupValues?.getOrNull(1)?.toIntOrNull(),
                titleHi = "YouTube अपलोड अटका: ${title.take(40)}",
                detailHi = errMsg.take(260),
                recoveryAction = "MP4 लोकल सेव है — रीट्राई कतार में सुरक्षित"
            )
        }
        return firstAttempt
    }

    private fun extractGoogleError(bodyStr: String, code: Int): String {
        val raw = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        return when {
            code == 401 -> "🔄 YouTube OAuth Token एक्सपायर हो गया है (401) — Refresh Token से रीफ्रेश करें या नया Token डालें। ${raw.take(100)}".trim()
            code == 403 && raw.contains("quota", ignoreCase = true) -> "⚠️ YouTube API Quota समाप्त (403): ${raw.take(100)}".trim()
            raw.isNotBlank() -> raw
            else -> "HTTP $code"
        }
    }
}
