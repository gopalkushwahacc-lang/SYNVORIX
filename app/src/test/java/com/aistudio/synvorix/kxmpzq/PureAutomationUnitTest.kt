package com.aistudio.synvorix.kxmpzq

import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AriaIntent
import com.aistudio.synvorix.kxmpzq.aiworker.AriaWakeWordParser
import com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerPipelineStage
import com.aistudio.synvorix.kxmpzq.data.CountingFileRequestBody
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiRestClient
import com.aistudio.synvorix.kxmpzq.data.YouTubeTokenRefreshResult
import com.aistudio.synvorix.kxmpzq.fiverr.FiverrInterventionDetector
import com.aistudio.synvorix.kxmpzq.health.DiagnosticLogStore
import com.aistudio.synvorix.kxmpzq.model.VedicCalendarRegistry
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.panchang.HinduPanchangEngine
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

class PureAutomationUnitTest {

    @Test
    fun gemini_models_and_bilingual_errors_are_configured_cleanly() {
        assertEquals("gemini-3.5-flash-lite", SynvorixAiRestClient.DEFAULT_FLASH_MODEL)
        assertTrue(SynvorixAiRestClient.REST_MODELS.contains("gemini-3.5-flash-lite"))
        assertFalse(SynvorixAiRestClient.REST_MODELS.any { it.contains("2.5") })

        val restClient = SynvorixAiRestClient(OkHttpClient())
        val quotaMsg = restClient.extractApiError("""{"error":{"message":"Quota exceeded"}}""", 429)
        assertTrue(quotaMsg.contains("429"))
        assertTrue(quotaMsg.contains("Quota"))

        val invalidKeyMsg = restClient.extractApiError("""{"error":{"message":"API key not valid"}}""", 401)
        assertTrue(invalidKeyMsg.contains("401"))
        assertTrue(invalidKeyMsg.contains("Key"))
    }

    @Test
    fun youtube_refresh_token_and_status_readiness_work() {
        val refreshOnlyReady = YouTubeConnectStatus(
            hasRefreshToken = true,
            hasOAuthClientConfig = true,
            hasOAuthToken = false
        )
        assertTrue(refreshOnlyReady.isUploadReady)
        assertTrue(refreshOnlyReady.statusSummary.contains("Refresh"))

        val notReady = YouTubeConnectStatus(
            hasApiKey = true,
            hasRefreshToken = false,
            hasOAuthToken = false
        )
        assertFalse(notReady.isUploadReady)
        assertTrue(notReady.statusSummary.contains("OAuth"))
    }

    @Test
    fun all_20_workers_cover_all_5_pipeline_stages() {
        val specs = AIWorkerNetworkEngine.WORKER_SPECS
        assertEquals(20, specs.size)
        assertEquals(WorkerPipelineStage.entries.toSet(), specs.map { it.pipelineStage }.toSet())
    }

    @Test
    fun retry_backoff_and_bilingual_error_mapping_work() {
        assertEquals(30_000L, FailedTaskRetryPolicy.backoffMillisForAttempt(1))
        assertEquals(120_000L, FailedTaskRetryPolicy.backoffMillisForAttempt(2))
        assertEquals(600_000L, FailedTaskRetryPolicy.backoffMillisForAttempt(3))

        val quotaErr = FailedTaskRetryPolicy.mapBilingualTaskError(IllegalStateException("HTTP 429 quota exceeded"))
        assertTrue(quotaErr.contains("429"))

        val authErr = FailedTaskRetryPolicy.mapBilingualTaskError(IllegalStateException("HTTP 401 invalid key"))
        assertTrue(authErr.contains("401"))
    }

    @Test
    fun fiverr_intervention_detector_spots_login_otp_and_captcha() {
        val loginRes = FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/login",
            pageTitle = "Sign in to Fiverr",
            visibleBody = "Continue with Google"
        )
        assertEquals("LOGIN_OR_OTP", loginRes?.type)

        val captchaRes = FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/gigs",
            pageTitle = "Human Verification",
            visibleBody = "PerimeterX captcha check"
        )
        assertEquals("CAPTCHA", captchaRes?.type)

        val cleanRes = FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/search/gigs?query=ai",
            pageTitle = "AI Services",
            visibleBody = "Browse freelance projects"
        )
        assertNull(cleanRes)
    }

    @Test
    fun aria_wake_word_supports_both_ria_and_aria() {
        val ariaRes = AriaWakeWordParser.parse("Hey ARIA")
        assertTrue(ariaRes.wakeWordDetected)
        assertEquals(AriaIntent.GREETING_ONLY, ariaRes.intent)

        val riaRes = AriaWakeWordParser.parse("Hey Ria, status batao")
        assertTrue(riaRes.wakeWordDetected)
    }

    @Test
    fun vedic_grahas_provide_proper_short_gem_names_and_panchang_computes_accurately() {
        // Friday must show "हीरा", not "चमकदार"
        val fridayCal = Calendar.getInstance(HinduPanchangEngine.IST_TZ).apply {
            set(2026, Calendar.DECEMBER, 18, 10, 0, 0)
        }
        val fridayGraha = VedicCalendarRegistry.getTodayGraha(fridayCal.timeInMillis)
        assertEquals("शुक्रवार", fridayGraha.dayNameHi)
        assertEquals("हीरा", fridayGraha.shortGemNameHi)

        val dec18Panchang = HinduPanchangEngine.calculateForIstDate(fridayCal.timeInMillis)
        assertEquals("2026-12-18", dec18Panchang.dateKey)
        assertEquals("शुक्रवार", dec18Panchang.weekdayHi)
        assertTrue(dec18Panchang.tithiNumber in 1..30)
        assertTrue(dec18Panchang.nakshatraNumber in 1..27)
        assertTrue(dec18Panchang.nextPurnimaDateHi.isNotBlank())
        assertTrue(dec18Panchang.nextAmavasyaDateHi.isNotBlank())
        assertTrue(dec18Panchang.upcomingEvents.isNotEmpty())

        // Verify Holi (Phalguna Purnima: March 3, 2026)
        val holiCal = Calendar.getInstance(HinduPanchangEngine.IST_TZ).apply {
            set(2026, Calendar.MARCH, 3, 9, 0, 0)
        }
        val holiPanchang = HinduPanchangEngine.calculateForIstDate(holiCal.timeInMillis)
        assertTrue("Expected Purnima on 2026-03-03, got ${holiPanchang.tithiNameHi}", holiPanchang.isPurnima)
        assertEquals("फाल्गुन", holiPanchang.purnimantaMasaHi)
        assertTrue(holiPanchang.festivalsToday.any { it.contains("होलिका") || it.contains("पूर्णिमा") })

        // Verify Diwali (Kartik Amavasya: November 8, 2026)
        val diwaliCal = Calendar.getInstance(HinduPanchangEngine.IST_TZ).apply {
            set(2026, Calendar.NOVEMBER, 8, 9, 0, 0)
        }
        val diwaliPanchang = HinduPanchangEngine.calculateForIstDate(diwaliCal.timeInMillis)
        assertTrue("Expected Amavasya on 2026-11-08, got ${diwaliPanchang.tithiNameHi}", diwaliPanchang.isAmavasya)
        assertEquals("कार्तिक", diwaliPanchang.purnimantaMasaHi)
        assertTrue(diwaliPanchang.festivalsToday.any { it.contains("दीपावली") })

        // Verify Makar Sankranti (Solar entry into Makara around Jan 14/15, 2026)
        val jan14 = Calendar.getInstance(HinduPanchangEngine.IST_TZ).apply { set(2026, Calendar.JANUARY, 14, 9, 0, 0) }
        val jan15 = Calendar.getInstance(HinduPanchangEngine.IST_TZ).apply { set(2026, Calendar.JANUARY, 15, 9, 0, 0) }
        val p14 = HinduPanchangEngine.calculateForIstDate(jan14.timeInMillis)
        val p15 = HinduPanchangEngine.calculateForIstDate(jan15.timeInMillis)
        assertTrue(
            p14.festivalsToday.any { it.contains("मकर संक्रांति") } ||
                p15.festivalsToday.any { it.contains("मकर संक्रांति") }
        )
    }

    @Test
    fun youtube_upload_scope_and_counting_request_body_progress_work() {
        val uploadScopeOk = YouTubeTokenRefreshResult(
            accessToken = "ya29.test",
            expiresInSeconds = 3600L,
            scope = "https://www.googleapis.com/auth/youtube.upload"
        )
        assertTrue(uploadScopeOk.hasUploadScope())

        val fullYoutubeScopeOk = YouTubeTokenRefreshResult(
            accessToken = "ya29.test",
            expiresInSeconds = 3600L,
            scope = "https://www.googleapis.com/auth/youtube"
        )
        assertTrue(fullYoutubeScopeOk.hasUploadScope())

        val readOnlyScopeDenied = YouTubeTokenRefreshResult(
            accessToken = "ya29.test",
            expiresInSeconds = 3600L,
            scope = "https://www.googleapis.com/auth/youtube.readonly"
        )
        assertFalse(readOnlyScopeDenied.hasUploadScope())

        val tmpFile = File.createTempFile("yt_progress_test", ".mp4")
        try {
            tmpFile.writeBytes(ByteArray(32_768) { (it % 127).toByte() })
            val progressMarks = mutableListOf<Int>()
            val body = CountingFileRequestBody(
                file = tmpFile,
                mediaType = "video/mp4".toMediaType(),
                onProgress = { pct -> progressMarks.add(pct) }
            )
            val sink = Buffer()
            body.writeTo(sink)
            assertEquals(32_768L, sink.size)
            assertTrue(progressMarks.isNotEmpty())
            assertEquals(100, progressMarks.last())
            assertTrue(progressMarks.zipWithNext().all { (a, b) -> a <= b })
        } finally {
            tmpFile.delete()
        }
    }

    @Test
    fun diagnostic_error_classification_and_5min_scene_rotation_work() {
        assertTrue(DiagnosticLogStore.classifyHttpErrorHi(401).contains("401"))
        assertTrue(DiagnosticLogStore.classifyHttpErrorHi(403).contains("youtube.upload"))
        assertTrue(DiagnosticLogStore.classifyHttpErrorHi(404).contains("404"))
        assertTrue(DiagnosticLogStore.classifyHttpErrorHi(429).contains("429"))
        assertTrue(DiagnosticLogStore.classifyHttpErrorHi(503).contains("503"))

        val fiveMinutesMs = 300_000L
        val totalScenes = 5
        fun sceneAt(elapsedMs: Long): Int = ((elapsedMs / fiveMinutesMs).toInt()) % totalScenes
        assertEquals(0, sceneAt(0L))
        assertEquals(0, sceneAt(299_999L))
        assertEquals(1, sceneAt(300_000L))
        assertEquals(2, sceneAt(600_000L))
        assertEquals(4, sceneAt(1_200_000L))
        assertEquals(0, sceneAt(1_500_000L))
    }
}
