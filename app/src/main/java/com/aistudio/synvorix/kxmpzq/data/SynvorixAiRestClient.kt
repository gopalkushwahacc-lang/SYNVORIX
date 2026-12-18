package com.aistudio.synvorix.kxmpzq.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.aistudio.synvorix.kxmpzq.model.GroundedSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

internal class SynvorixAiRestClient(
    private val httpClient: OkHttpClient
) {
    companion object {
        const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
        const val DEFAULT_FLASH_MODEL = "gemini-3.5-flash-lite"
        val REST_MODELS = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")
        val TURBO_REST_MODELS = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")
        val IMAGE_REST_MODELS = listOf("gemini-3.1-flash-lite-image", "gemini-nano-banana-2.1")
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val REST_TIMEOUT_MS = 60_000L
    }

    fun verifyKey(rawApiKey: String): Result<String> {
        val key = rawApiKey.trim()
        if (key.length < 15) {
            return Result.failure(
                IllegalArgumentException("API key is too short. Paste your full Google AI Studio key (starts with AIza...).")
            )
        }

        var lastError: String? = null
        for (model in REST_MODELS) {
            try {
                val payload = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", "Reply with OK")))
                        )
                    )
                    put("generationConfig", JSONObject().put("maxOutputTokens", 16))
                }
                val req = Request.Builder()
                    .url("$GEMINI_BASE_URL/$model:generateContent?key=$key")
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        val text = extractTextFromGeminiJson(bodyStr)
                        if (text.isNotBlank()) return Result.success(model)
                    } else {
                        val msg = extractApiError(bodyStr, resp.code)
                        lastError = msg
                        if (resp.code != 404) return Result.failure(IllegalStateException(msg))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Network error while verifying key"
            }
        }
        return Result.failure(IllegalStateException(lastError ?: "Could not verify Google AI Studio API key."))
    }

    fun callRestWithParts(
        apiKey: String,
        models: List<String>,
        parts: JSONArray,
        expectJson: Boolean,
        useSearch: Boolean,
        turboMode: Boolean
    ): Pair<String, List<GroundedSource>> {
        var lastErr: Exception? = null
        for (model in models.distinct()) {
            try {
                val payload = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                    if (useSearch) {
                        put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
                    }
                    val genCfg = JSONObject()
                    if (expectJson && !useSearch) {
                        genCfg.put("responseMimeType", "application/json")
                    }
                    if (turboMode && model.contains("flash-lite", ignoreCase = true)) {
                        genCfg.put("maxOutputTokens", 4096)
                    }
                    if (genCfg.length() > 0) {
                        put("generationConfig", genCfg)
                    }
                }

                val req = Request.Builder()
                    .url("$GEMINI_BASE_URL/$model:generateContent?key=$apiKey")
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = extractApiError(bodyStr, resp.code)
                        if (resp.code == 404 || (useSearch && resp.code == 400)) {
                            lastErr = ModelNotFoundRestException(msg)
                            return@use
                        }
                        throw IllegalStateException(msg)
                    }
                    val text = extractTextFromGeminiJson(bodyStr)
                    if (text.isBlank()) throw IllegalStateException("Gemini API returned empty content.")
                    return text to extractGroundingSources(bodyStr)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ModelNotFoundRestException) {
                lastErr = e
            }
        }
        throw (lastErr ?: IllegalStateException("Gemini API did not return output."))
    }

    suspend fun streamViaRest(
        apiKey: String,
        model: String,
        prompt: String,
        turboMode: Boolean,
        onChunk: suspend (String) -> Unit
    ): Boolean {
        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            )
            if (turboMode && model.contains("flash-lite", ignoreCase = true)) {
                put("generationConfig", JSONObject().put("maxOutputTokens", 4096))
            }
        }
        val req = Request.Builder()
            .url("$GEMINI_BASE_URL/$model:streamGenerateContent?alt=sse&key=$apiKey")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty()
                val msg = extractApiError(errBody, resp.code)
                if (resp.code == 404) throw ModelNotFoundRestException(msg)
                throw IllegalStateException(msg)
            }

            val bodyStream = resp.body?.byteStream()
                ?: throw IllegalStateException("Empty stream body from Gemini API.")
            val accumulated = StringBuilder()
            BufferedReader(InputStreamReader(bodyStream)).use { br ->
                var line = br.readLine()
                while (line != null) {
                    if (line.startsWith("data:")) {
                        val jsonPart = line.removePrefix("data:").trim()
                        if (jsonPart.isNotEmpty() && jsonPart != "[DONE]") {
                            val chunkText = extractTextFromGeminiJson(jsonPart)
                            if (chunkText.isNotEmpty()) {
                                accumulated.append(chunkText)
                                onChunk(accumulated.toString())
                            }
                        }
                    }
                    line = br.readLine()
                }
            }
            if (accumulated.isNotBlank()) return true
        }
        return false
    }

    suspend fun generateImageViaRest(apiKey: String, fullPrompt: String): Bitmap {
        var lastErr: String? = null
        for (model in IMAGE_REST_MODELS) {
            try {
                val payload = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", fullPrompt)))
                        )
                    )
                    put(
                        "generationConfig",
                        JSONObject().apply {
                            put("responseModalities", JSONArray().put("IMAGE").put("TEXT"))
                            put("imageConfig", JSONObject().put("aspectRatio", "16:9"))
                        }
                    )
                }

                val req = Request.Builder()
                    .url("$GEMINI_BASE_URL/$model:generateContent?key=$apiKey")
                    .post(payload.toString().toRequestBody(JSON_MEDIA))
                    .build()

                val decoded = withTimeout(REST_TIMEOUT_MS) {
                    httpClient.newCall(req).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            val msg = extractApiError(bodyStr, resp.code)
                            lastErr = msg
                            if (resp.code == 404 || resp.code == 400) return@use null
                            throw IllegalStateException(msg)
                        }
                        val imgBytes = extractImageBytesFromGeminiJson(bodyStr)
                        if (imgBytes != null) {
                            BitmapFactory.decodeByteArray(imgBytes, 0, imgBytes.size)
                        } else {
                            lastErr = "Model $model returned no image bytes."
                            null
                        }
                    }
                }
                if (decoded != null) return decoded
            } catch (e: TimeoutCancellationException) {
                throw IllegalStateException("Thumbnail generation timed out after 60s.", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastErr = e.localizedMessage ?: "Thumbnail generation failed."
            }
        }
        throw IllegalStateException(lastErr ?: "Gemini image generation did not return a thumbnail.")
    }

    fun extractTextFromGeminiJson(rawJson: String): String = try {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            sb.append(parts.getJSONObject(i).optString("text", ""))
        }
        sb.toString()
    } catch (_: Exception) {
        ""
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun extractImageBytesFromGeminiJson(rawJson: String): ByteArray? = try {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val inlineData = parts.getJSONObject(i).optJSONObject("inlineData")
                ?: parts.getJSONObject(i).optJSONObject("inline_data")
            val b64 = inlineData?.optString("data").orEmpty()
            if (b64.isNotBlank()) return Base64.decode(b64)
        }
        null
    } catch (_: Exception) {
        null
    }

    fun extractGroundingSources(rawJson: String): List<GroundedSource> = try {
        val root = JSONObject(rawJson)
        val candidates = root.optJSONArray("candidates") ?: return emptyList()
        if (candidates.length() == 0) return emptyList()
        val grounding = candidates.getJSONObject(0).optJSONObject("groundingMetadata") ?: return emptyList()
        val chunks = grounding.optJSONArray("groundingChunks") ?: return emptyList()
        val results = mutableListOf<GroundedSource>()
        for (i in 0 until chunks.length()) {
            val web = chunks.getJSONObject(i).optJSONObject("web") ?: continue
            val uri = web.optString("uri", "")
            val title = web.optString("title", uri).ifBlank { uri }
            if (uri.isNotBlank()) results.add(GroundedSource(title = title, url = uri))
        }
        results.distinctBy { it.url }.take(6)
    } catch (_: Exception) {
        emptyList()
    }

    fun extractApiError(bodyStr: String, statusCode: Int): String {
        val rawMsg = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val lower = rawMsg.lowercase()
        return when {
            statusCode == 429 || lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("rate limit") -> {
                "⚠️ Gemini API Quota समाप्त (429): कुछ मिनट रुकें या Vault में नई Google AI Studio Key जोड़ें। ${rawMsg.take(120)}".trim()
            }
            statusCode == 401 || statusCode == 403 || lower.contains("api_key_invalid") || lower.contains("api key not valid") -> {
                "🔑 अमान्य Gemini API Key ($statusCode): कृपया Vault या API Key Manager में सही Google AI Studio Key जांचें। ${rawMsg.take(120)}".trim()
            }
            statusCode == 400 && lower.contains("key") -> {
                "🔑 गलत Gemini API Key फॉर्मेट (400): सही 'AIza...' Key डालें। ${rawMsg.take(120)}".trim()
            }
            statusCode == 404 -> {
                "🤖 Gemini मॉडल ($DEFAULT_FLASH_MODEL) अभी उपलब्ध नहीं (404): फ़ॉलबैक मॉडल आज़माया जा रहा है।".trim()
            }
            statusCode >= 500 -> {
                "🌐 Gemini सर्वर अस्थायी रूप से व्यस्त ($statusCode): ऑटो-रीट्राई जारी है।"
            }
            rawMsg.isNotBlank() -> "Gemini API ($statusCode): $rawMsg"
            else -> "Gemini API त्रुटि (HTTP $statusCode)"
        }
    }

    class ModelNotFoundRestException(message: String) : IllegalStateException(message)
}
