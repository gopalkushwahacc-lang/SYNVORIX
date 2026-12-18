package com.aistudio.synvorix.kxmpzq.data

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class MusicVoiceClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    suspend fun synthesizeElevenLabsCue(
        context: Context,
        apiKey: String,
        voiceId: String,
        text: String,
        cueIndex: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val cleanVoice = voiceId.trim().ifBlank { AiKeyStore.DEFAULT_ELEVENLABS_FEMALE_VOICE }
            val payload = JSONObject().apply {
                put("text", text)
                put("model_id", "eleven_multilingual_v2")
                put(
                    "voice_settings",
                    JSONObject().apply {
                        put("stability", 0.42)
                        put("similarity_boost", 0.82)
                        put("style", 0.55)
                    }
                )
            }
            val request = Request.Builder()
                .url("https://api.elevenlabs.io/v1/text-to-speech/$cleanVoice")
                .addHeader("xi-api-key", apiKey.trim())
                .addHeader("Accept", "audio/mpeg")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty().take(180)
                    return@withContext Result.failure(
                        IllegalStateException("ElevenLabs HTTP ${response.code}: $errBody")
                    )
                }
                val bytes = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("Empty ElevenLabs audio response."))
                if (bytes.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("ElevenLabs returned 0 audio bytes."))
                }
                val cacheDir = File(context.cacheDir, "dj_cues").apply { mkdirs() }
                val outFile = File(cacheDir, "el_cue_${System.currentTimeMillis()}_$cueIndex.mp3")
                outFile.writeBytes(bytes)
                Result.success(outFile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun synthesizeGoogleTtsCue(
        context: Context,
        apiKey: String,
        text: String,
        cueIndex: Int,
        languageCode: String = "en-IN"
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val resolvedLang = if (languageCode.startsWith("pa", true)) "pa-IN"
            else if (languageCode.startsWith("hi", true)) "hi-IN"
            else "en-IN"
            val payload = JSONObject().apply {
                put("input", JSONObject().put("text", text))
                put(
                    "voice",
                    JSONObject().apply {
                        put("languageCode", resolvedLang)
                        put("ssmlGender", "FEMALE")
                    }
                )
                put(
                    "audioConfig",
                    JSONObject().apply {
                        put("audioEncoding", "LINEAR16")
                        put("speakingRate", 1.06)
                        put("pitch", 2.0)
                    }
                )
            }
            val request = Request.Builder()
                .url("https://texttospeech.googleapis.com/v1/text:synthesize?key=${apiKey.trim()}")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Google TTS HTTP ${response.code}: ${bodyStr.take(180)}")
                    )
                }
                val audioB64 = JSONObject(bodyStr).optString("audioContent")
                if (audioB64.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Google TTS returned empty audioContent."))
                }
                val wavBytes = Base64.decode(audioB64, Base64.DEFAULT)
                val cacheDir = File(context.cacheDir, "dj_cues").apply { mkdirs() }
                val outFile = File(cacheDir, "gtts_cue_${System.currentTimeMillis()}_$cueIndex.wav")
                outFile.writeBytes(wavBytes)
                Result.success(outFile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
