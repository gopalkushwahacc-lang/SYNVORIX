package com.aistudio.synvorix.kxmpzq

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aistudio.synvorix.kxmpzq.data.SynvorixRepository
import com.aistudio.synvorix.kxmpzq.data.YouTubeClient
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.AutopilotStatus
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import com.aistudio.synvorix.kxmpzq.model.CyberWorkflowPackage
import com.aistudio.synvorix.kxmpzq.model.EarnStream
import com.aistudio.synvorix.kxmpzq.model.EmpireProfile
import com.aistudio.synvorix.kxmpzq.model.FutureRadarResult
import com.aistudio.synvorix.kxmpzq.model.FutureSystemTrend
import com.aistudio.synvorix.kxmpzq.model.GroundedSource
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicLanguage
import com.aistudio.synvorix.kxmpzq.model.PayoutAccountProfile
import com.aistudio.synvorix.kxmpzq.model.PayoutMethod
import com.aistudio.synvorix.kxmpzq.model.PayoutRecord
import com.aistudio.synvorix.kxmpzq.model.SeedCatalog
import com.aistudio.synvorix.kxmpzq.model.SeoMusicNiche
import com.aistudio.synvorix.kxmpzq.model.SynvorixThemeId
import com.aistudio.synvorix.kxmpzq.model.VedicCalendarRegistry
import com.aistudio.synvorix.kxmpzq.model.UiBannerEvent
import com.aistudio.synvorix.kxmpzq.model.VisionProductionPlan
import com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus
import com.aistudio.synvorix.kxmpzq.model.YouTubePrivacy
import com.aistudio.synvorix.kxmpzq.security.VaultCrypto
import com.aistudio.synvorix.kxmpzq.data.AiKeyStatus
import com.aistudio.synvorix.kxmpzq.data.MissingAiKeyException
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.aiworker.AITask
import com.aistudio.synvorix.kxmpzq.aiworker.AIWorkerNetworkEngine
import com.aistudio.synvorix.kxmpzq.aiworker.AiDeliverableQaValidator
import com.aistudio.synvorix.kxmpzq.aiworker.AiWorkerNarrationBuilder
import com.aistudio.synvorix.kxmpzq.aiworker.InterWorkerAlert
import com.aistudio.synvorix.kxmpzq.aiworker.PaymentEntity
import com.aistudio.synvorix.kxmpzq.aiworker.TaskStatus
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerIdleWatchdogMath
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerLiveStatus
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerNetworkStore
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerNodeState
import com.aistudio.synvorix.kxmpzq.aiworker.WorkerTaskType
import com.aistudio.synvorix.kxmpzq.controlcenter.ControlCenterCatalog
import com.aistudio.synvorix.kxmpzq.controlcenter.ControlCenterChartBuilder
import com.aistudio.synvorix.kxmpzq.controlcenter.ControlCenterLocalStore
import com.aistudio.synvorix.kxmpzq.controlcenter.ControlCenterTab
import com.aistudio.synvorix.kxmpzq.controlcenter.ExpenseEntry
import com.aistudio.synvorix.kxmpzq.data.local.PayoutRecordEntity
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisAutomationEngine
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisExecutionRecord
import com.aistudio.synvorix.kxmpzq.jarvis.JarvisTaskCategory
import com.aistudio.synvorix.kxmpzq.paymentreceiver.InvoiceGenerator
import com.aistudio.synvorix.kxmpzq.paymentreceiver.InvoiceRecord
import com.aistudio.synvorix.kxmpzq.paymentreceiver.PaymentReceiveLinkRecord
import com.aistudio.synvorix.kxmpzq.paymentreceiver.PaymentReceiveLinkStatus
import com.aistudio.synvorix.kxmpzq.paymentreceiver.PaymentReceiverProvider
import com.aistudio.synvorix.kxmpzq.paymentreceiver.PaymentReceiverStore
import com.aistudio.synvorix.kxmpzq.paymentreceiver.UpiQrGenerator
import com.aistudio.synvorix.kxmpzq.ui.components.AiScannerDeckManager
import com.aistudio.synvorix.kxmpzq.util.AlexDeepLinkBus
import com.aistudio.synvorix.kxmpzq.util.ApexDateTimeUtils
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.UnknownException
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {

    @Test
    fun `seed catalog provides 17 core agents including CyberGuardAI and 56 streams`() {
        assertEquals(17, SeedCatalog.coreAgents.size)
        assertEquals(56, SeedCatalog.initialStreams.size)
        assertEquals("VideoAI", SeedCatalog.coreAgents.first().name)
        assertTrue(SeedCatalog.coreAgents.any { it.name == "VisionAI" })
        assertTrue(SeedCatalog.coreAgents.any { it.name == "TrendRadarAI" })
        assertTrue(SeedCatalog.coreAgents.any { it.name == "CyberGuardAI" })
    }

    @Test
    fun `top cyber earning fields cover ranks 1 to 6 with 3 power combo cores`() {
        val fields = SeedCatalog.topCyberEarningFields
        assertEquals(6, fields.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), fields.map { it.rank })
        assertEquals(3, fields.count { it.isPowerComboCore })
        assertEquals("cyber_ai_llm", fields.first().id)
        assertEquals("cyber_forensics", fields.last().id)
    }

    @Test
    fun `theme rotation cycles through all dynamic themes`() {
        var theme = SynvorixThemeId.JARVIS
        val total = SynvorixThemeId.entries.size
        val visited = mutableSetOf(theme)
        repeat(total) {
            theme = SynvorixThemeId.nextTheme(theme)
            visited.add(theme)
        }
        assertTrue(total >= 10)
        assertEquals(total, visited.size)
        assertEquals(SynvorixThemeId.JARVIS, theme)
    }

    @Test
    fun `language and companion mode enums resolve cleanly`() {
        assertEquals(AppLanguage.HINGLISH, AppLanguage.fromRaw("UNKNOWN"))
        assertEquals(AppLanguage.HI, AppLanguage.fromRaw("HI"))
        assertEquals(CompanionMode.STRICT, CompanionMode.fromRaw("STRICT"))
        assertEquals(6, CompanionMode.entries.size)
    }

    @Test
    fun `music categories, music languages, and seo niches cover all expected presets`() {
        assertEquals(7, MusicCategory.entries.size)
        assertEquals(128, MusicCategory.PARTY.defaultBpm)
        assertEquals(MusicCategory.SAD, MusicCategory.fromRaw("sad"))
        assertEquals(MusicCategory.PARTY, MusicCategory.fromRaw("invalid"))

        assertEquals(6, MusicLanguage.entries.size)
        assertTrue(MusicLanguage.entries.any { it == MusicLanguage.HONEY_SINGH_RAP })
        assertEquals(MusicLanguage.BHOJPURI, MusicLanguage.fromRaw("bhojpuri"))
        assertEquals(MusicLanguage.HINDI, MusicLanguage.fromRaw("unknown"))

        assertEquals(6, SeoMusicNiche.entries.size)
        assertEquals(SeoMusicNiche.DJ, SeoMusicNiche.fromRaw("invalid"))
        assertEquals(SeoMusicNiche.BHAKTI, SeoMusicNiche.fromRaw("BHAKTI"))
    }

    @Test
    fun `youtube client extracts video ids across watch, shorts, youtu_be, and raw formats`() {
        val client = YouTubeClient()
        assertEquals("dQw4w9WgXcQ", client.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", client.extractVideoId("https://youtu.be/dQw4w9WgXcQ?si=test123"))
        assertEquals("dQw4w9WgXcQ", client.extractVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", client.extractVideoId("dQw4w9WgXcQ"))
        assertNull(client.extractVideoId("https://example.com/not-youtube"))
        assertNull(client.extractVideoId("   "))
    }

    @Test
    fun `youtube connect status accurately distinguishes data key vs oauth upload readiness`() {
        val noConnect = YouTubeConnectStatus()
        assertFalse(noConnect.isUploadReady)

        val keyOnly = YouTubeConnectStatus(hasApiKey = true, maskedApiKey = "AIza...1234", defaultPrivacy = YouTubePrivacy.UNLISTED)
        assertFalse(keyOnly.isUploadReady)
        assertTrue(keyOnly.statusSummary.contains("OAuth"))

        val oauthReady = YouTubeConnectStatus(hasApiKey = true, hasOAuthToken = true)
        assertTrue(oauthReady.isUploadReady)
    }

    @Test
    fun `earn stream totalScore sums all four metrics`() {
        val stream = EarnStream(
            id = "s1",
            streamNumber = 1,
            title = "YouTube Auto",
            profitScore = 9,
            timeScore = 8,
            automationScore = 9,
            scopeScore = 10
        )
        assertEquals(36, stream.totalScore)
    }

    @Test
    fun `vault crypto mask and aes gcm round trip works`() {
        val raw = "AIzaSyUnitTestSecret12345"
        val masked = VaultCrypto.maskKey(raw)
        assertTrue(masked.startsWith("AIzaSy"))
        assertTrue(masked.endsWith("2345"))
        val encrypted = VaultCrypto.encrypt(raw)
        val decrypted = VaultCrypto.decrypt(encrypted.ciphertextBase64, encrypted.ivBase64)
        assertEquals(raw, decrypted.getOrNull())
    }

    @Test
    fun `repository buildBackupJson serializes profile, agents, streams, and payouts cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SynvorixRepository(context)
        val profile = EmpireProfile(
            activeTheme = SynvorixThemeId.MAYA.name,
            language = AppLanguage.HI.name,
            companionMode = CompanionMode.SERIOUS.name,
            totalEarningsInr = 12500.5,
            totalApiCostInr = 45.0
        )
        val agents = listOf(
            AiAgent(id = "a1", name = "MusicStudioAI", emoji = "🎵", role = "Composer", category = "Media", earningsInr = 3500.0)
        )
        val streams = listOf(
            EarnStream(id = "st1", streamNumber = 1, title = "Royalty-Free Beats", profitScore = 9, timeScore = 8, automationScore = 9, scopeScore = 9)
        )
        val payouts = listOf(
            PayoutRecord(id = "p1", platform = "YouTube", method = "UPI", amountInr = 2500.0, taxReserveInr = 250.0, status = "SETTLED")
        )

        val jsonStr = repo.buildBackupJson(profile, agents, streams, payouts)
        val root = JSONObject(jsonStr)
        assertEquals("MAYA", root.getString("activeTheme"))
        assertEquals("HI", root.getString("language"))
        assertEquals(12500.5, root.getDouble("totalEarningsInr"), 0.01)
        assertEquals(1, root.getJSONArray("agents").length())
        assertEquals(1, root.getJSONArray("streams").length())
        assertEquals(1, root.getJSONArray("payouts").length())
    }

    @Test
    fun `vision production, cyber workflow, and payout account models hold structured fields cleanly`() {
        val plan = VisionProductionPlan(
            sourceLabel = "sample.mp4",
            detectedStyle = "Fast Cinematic AI",
            title = "Beyond-Human Automation Empire",
            hookLine = "Watch how one AI replaces 10 studios!",
            fullScript = "Scene 1...",
            voiceoverScript = "Welcome to the future.",
            voiceStyleNote = "Energetic Hinglish",
            thumbnailPrompt = "Neon cyber brain 16:9",
            seoTags = "#ai #synvorix",
            automationSteps = listOf("Clone hook", "Render voice", "Upload")
        )
        val radar = FutureRadarResult(
            trends = listOf(
                FutureSystemTrend(
                    systemName = "Autonomous Multi-Agent Factory",
                    whyBeyondOrdinary = "Self-heals & ships products 24/7",
                    youtubeAngle = "Live demo on Android",
                    viralScore = 96,
                    recommendedAgent = "VisionAI + BuilderAI",
                    readyPrompt = "Create AI factory showcase"
                )
            ),
            sources = listOf(GroundedSource("YouTube Trend Report", "https://www.youtube.com"))
        )
        val account = PayoutAccountProfile(
            accountHolder = "Commander",
            upiOrBankTarget = "commander@upi",
            preferredMethod = PayoutMethod.UPI,
            bountyPlatformHandle = "@commander_sec"
        )
        val cyber = CyberWorkflowPackage(
            fieldTitle = "Power Combo: AI Security + Bug Bounty + Cloud Security",
            scopeChecklist = listOf("OWASP LLM01 Check", "IAM Audit"),
            auditOrBountyDraft = "Executive Audit Report...",
            clientPitchAndInvoice = "Payable to commander@upi",
            estimatedDeliverableInr = 45000.0,
            recommendedPlatforms = listOf("HackerOne", "Bugcrowd"),
            disclaimer = "Indicative only"
        )
        assertEquals(3, plan.automationSteps.size)
        assertEquals(96, radar.trends.first().viralScore)
        assertEquals(PayoutMethod.UPI, account.preferredMethod)
        assertEquals(45000.0, cyber.estimatedDeliverableInr, 0.01)
    }

    @Test
    fun `autopilot status and ui banner event track unique cycles cleanly`() {
        val status = AutopilotStatus(
            masterEnabled = true,
            isRunningNow = true,
            currentPhaseLabel = "Multi-AI Parallel Sprint",
            nextCycleSeconds = 90,
            cyclesCompleted = 4,
            lastCycleSummary = "Done"
        )
        val ev1 = UiBannerEvent(id = 1L, message = "Autopilot ON")
        val ev2 = UiBannerEvent(id = 2L, message = "Autopilot ON")
        assertTrue(status.masterEnabled && status.isRunningNow)
        assertEquals(4, status.cyclesCompleted)
        assertTrue(ev1.id != ev2.id)
    }

    @Test
    fun `control center has 10 tabs, platform api catalog, and persists expenses locally`() {
        assertEquals(10, ControlCenterTab.entries.size)
        assertTrue(ControlCenterCatalog.apiOptions.any { it.id == "YOUTUBE_API" })
        assertTrue(ControlCenterCatalog.apiOptions.any { it.id == "FIVERR" })

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = ControlCenterLocalStore(context)
        val expense = ExpenseEntry(
            id = "e1",
            serviceName = "ElevenLabs",
            amountInr = 499.0,
            note = "Monthly starter",
            timestampMillis = 1_700_000_000_000L
        )
        store.saveExpenses(listOf(expense))
        val loaded = store.getExpenses()
        assertEquals(1, loaded.size)
        assertEquals("ElevenLabs", loaded.first().serviceName)
        assertEquals(499.0, loaded.first().amountInr, 0.01)
    }

    @Test
    fun `jarvis engine enforces safety guardrails, plans earning intents, and runs self-heal`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val blocked = JarvisAutomationEngine.planVoiceCommand("Hack bank OTP and spam clicks")
        assertFalse(blocked.isAllowed)
        assertEquals(JarvisTaskCategory.HONEST_BLOCKED, blocked.category)

        val apkBlocked = JarvisAutomationEngine.planVoiceCommand("Phone se apk build aur github push karo")
        assertFalse(apkBlocked.isAllowed)

        val fiverr = JarvisAutomationEngine.planVoiceCommand("Fiverr पर Android app की बिड करो")
        assertTrue(fiverr.isAllowed)
        assertEquals(JarvisTaskCategory.FIVERR_BID_PREP, fiverr.category)
        assertTrue(fiverr.launchUrl?.contains("fiverr.com") == true)
        assertTrue(fiverr.clipboardDraft.isNotBlank())

        val yt = JarvisAutomationEngine.planVoiceCommand("YouTube खोलो AI earning")
        assertEquals(JarvisTaskCategory.OPEN_YOUTUBE, yt.category)
        assertTrue(yt.launchUrl?.contains("youtube.com") == true)

        val blog = JarvisAutomationEngine.planVoiceCommand("ब्लॉग पर पोस्ट डालो AI tools")
        assertEquals(JarvisTaskCategory.BLOG_POST_PREP, blog.category)
        assertEquals("https://www.blogger.com", blog.launchUrl)

        val tempFile = File(context.cacheDir, "stale_test_artifact.tmp").apply { writeText("temp") }
        assertTrue(tempFile.exists())
        val repo = SynvorixRepository(context)
        val report = JarvisAutomationEngine.runSelfHealDiagnostics(
            context = context,
            repository = repo,
            userId = SynvorixRepository.LOCAL_COMMANDER_ID,
            aiKeyStatus = AiKeyStatus(),
            youtubeStatus = YouTubeConnectStatus()
        )
        assertFalse(tempFile.exists())
        assertTrue(report.cleanedTempFiles >= 1)
        assertTrue(report.roomDbHealthy)

        val rec = JarvisExecutionRecord(
            commandText = "Fiverr पर बिड करो",
            categoryLabel = JarvisTaskCategory.FIVERR_BID_PREP.label,
            statusSummary = "Copied & ready"
        )
        JarvisAutomationEngine.saveHistory(context, listOf(rec))
        val loaded = JarvisAutomationEngine.loadHistory(context)
        assertEquals(1, loaded.size)
        assertEquals("Fiverr पर बिड करो", loaded.first().commandText)
    }

    @Test
    fun `firebase ai failure classifier handles UnknownException, offline causes, and app check errors`() {
        fun makeUnknown(cause: Throwable): UnknownException =
            UnknownException::class.java
                .getConstructor(String::class.java, Throwable::class.java)
                .newInstance("Something unexpected happened.", cause)

        fun makeServer(msg: String): ServerException =
            ServerException::class.java
                .getConstructor(String::class.java, Throwable::class.java)
                .newInstance(msg, null)

        val streamDrop = makeUnknown(IOException("Connection reset by peer"))
        assertTrue(SynvorixAiService.isTransientAiFailure(streamDrop))
        assertFalse(SynvorixAiService.isOfflineFailure(streamDrop))
        val mappedDrop = SynvorixAiService.mapAiFailure(streamDrop)
        assertTrue(mappedDrop.message?.contains("Connection reset by peer") == true)

        val timeoutDrop = makeUnknown(SocketTimeoutException("Read timed out"))
        assertTrue(SynvorixAiService.isTransientAiFailure(timeoutDrop))

        val offlineDrop = makeUnknown(UnknownHostException("firebasevertexai.googleapis.com"))
        assertFalse(SynvorixAiService.isTransientAiFailure(offlineDrop))
        assertTrue(SynvorixAiService.isOfflineFailure(offlineDrop))
        val mappedOffline = SynvorixAiService.mapAiFailure(offlineDrop)
        assertTrue(mappedOffline.message?.contains("offline", ignoreCase = true) == true)

        val appCheckWrapped = makeUnknown(IllegalStateException("App check token invalid (403)"))
        assertFalse(SynvorixAiService.isTransientAiFailure(appCheckWrapped))
        assertTrue(SynvorixAiService.mapAiFailure(appCheckWrapped) is MissingAiKeyException)

        val server503 = makeServer("HTTP 503 service unavailable")
        assertTrue(SynvorixAiService.isTransientAiFailure(server503))

        val server403 = makeServer("HTTP 403 App Check attestation failed")
        assertFalse(SynvorixAiService.isTransientAiFailure(server403))
        assertTrue(SynvorixAiService.mapAiFailure(server403) is MissingAiKeyException)
    }

    @Test
    fun `apex date time utils formats 12h AM PM, 00-59 seconds rollover, and automatic day date month year transitions`() {
        val ist = TimeZone.getTimeZone("Asia/Kolkata")
        val cal = Calendar.getInstance(ist).apply {
            set(2026, Calendar.DECEMBER, 31, 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }
        val beforeMidnight = cal.timeInMillis
        assertEquals("11:59:59 PM", ApexDateTimeUtils.formatTime12Hour(beforeMidnight, ist))
        assertEquals("Thursday, 31 Dec 2026", ApexDateTimeUtils.formatFullDate(beforeMidnight, AppLanguage.HINGLISH, ist))
        assertEquals("गुरुवार, 31 दिसंबर 2026", ApexDateTimeUtils.formatFullDate(beforeMidnight, AppLanguage.HI, ist))

        val afterMidnight = beforeMidnight + 1000L
        assertEquals("12:00:00 AM", ApexDateTimeUtils.formatTime12Hour(afterMidnight, ist))
        assertEquals("Friday, 01 Jan 2027", ApexDateTimeUtils.formatFullDate(afterMidnight, AppLanguage.HINGLISH, ist))
        assertEquals("शुक्रवार, 01 जनवरी 2027", ApexDateTimeUtils.formatFullDate(afterMidnight, AppLanguage.HI, ist))

        val noonCal = Calendar.getInstance(ist).apply {
            set(2026, Calendar.DECEMBER, 6, 12, 0, 5)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals("12:00:05 PM", ApexDateTimeUtils.formatTime12Hour(noonCal.timeInMillis, ist))

        val afternoonCal = Calendar.getInstance(ist).apply {
            set(2026, Calendar.DECEMBER, 6, 14, 35, 9)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals("02:35:09 PM", ApexDateTimeUtils.formatTime12Hour(afternoonCal.timeInMillis, ist))

        // Countdown seconds stay strictly 00..59 and never display 60 seconds
        assertEquals("01:00:00", ApexDateTimeUtils.formatCountdown(3600))
        assertEquals("59:59", ApexDateTimeUtils.formatCountdown(3599))
        assertEquals("01:30", ApexDateTimeUtils.formatCountdown(90))
        assertEquals("00:59", ApexDateTimeUtils.formatCountdown(59))
        assertEquals("00:00", ApexDateTimeUtils.formatCountdown(0))

        // Legacy 24-hour timestamps normalize cleanly to 12-hour AM/PM
        assertEquals("07:30:45 PM", ApexDateTimeUtils.normalizeLegacyTimeLabel("19:30:45"))
        assertEquals("12:00:00 AM", ApexDateTimeUtils.normalizeLegacyTimeLabel("00:00:00"))
        assertEquals("07:00 PM IST", ApexDateTimeUtils.normalizeTo12HourLabel("19:00 IST", 19, 0))

        // Engine record defaults must use 12-hour AM/PM
        val jarvisRec = JarvisExecutionRecord(commandText = "cmd", categoryLabel = "cat", statusSummary = "ok")
        assertTrue(jarvisRec.timeLabel.endsWith("AM") || jarvisRec.timeLabel.endsWith("PM"))

        // VedicCalendarRegistry must switch from मंगलवार to बुधवार right at 12:00 AM IST
        val tuesdayNightIst = Calendar.getInstance(ist).apply {
            set(2026, Calendar.DECEMBER, 8, 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val wednesdayMorningIst = tuesdayNightIst + 1000L
        assertEquals("मंगलवार", VedicCalendarRegistry.getTodayGraha(tuesdayNightIst).dayNameHi)
        assertEquals(SynvorixThemeId.VEDIC_MARS_CORAL, VedicCalendarRegistry.getTodayGraha(tuesdayNightIst).themeId)
        assertEquals("बुधवार", VedicCalendarRegistry.getTodayGraha(wednesdayMorningIst).dayNameHi)
        assertEquals(SynvorixThemeId.VEDIC_MERCURY_EMERALD, VedicCalendarRegistry.getTodayGraha(wednesdayMorningIst).themeId)
        assertEquals("2026-12-08", ApexDateTimeUtils.currentIstDateKey(tuesdayNightIst))
        assertEquals("2026-12-09", ApexDateTimeUtils.currentIstDateKey(wednesdayMorningIst))
    }

    @Test
    fun `upi qr generator builds npci uri, generates scannable qr matrix and persists receive links`() {
        val uri = UpiQrGenerator.buildUpiPayUri(
            upiId = "alexowner@okicici",
            payeeName = "ALEX Studio",
            amountInr = 1499.5,
            transactionNote = "AI Thumbnail Pack"
        )
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("pa=alexowner%40okicici"))
        assertTrue(uri.contains("am=1499.50"))
        assertTrue(uri.contains("cu=INR"))

        val matrix = UpiQrGenerator.encodeQrBitMatrix(uri, sizePx = 128)
        assertNotNull(matrix)
        assertEquals(128, matrix!!.width)

        val bmp = UpiQrGenerator.generateQrBitmap(uri, sizePx = 128)
        assertNotNull(bmp)
        assertEquals(128, bmp!!.width)

        assertEquals(
            "https://paypal.me/alexhandle/25.00",
            UpiQrGenerator.buildPayPalReceiveUrl("@alexhandle", 25.0)
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PaymentReceiverStore(context)
        val rec = PaymentReceiveLinkRecord(
            id = "UPI-TEST1",
            title = "Script Package",
            platform = "Fiverr",
            amountInr = 1499.5,
            provider = PaymentReceiverProvider.UPI_QR,
            payUrl = uri,
            status = PaymentReceiveLinkStatus.LOCAL_QR
        )
        store.saveLinks(listOf(rec))
        val loaded = store.getLinks()
        assertEquals(1, loaded.size)
        assertEquals("UPI-TEST1", loaded.first().id)

        val deepIntent = android.content.Intent().apply {
            putExtra(AlexDeepLinkBus.EXTRA_NAV_TAB, 0)
            putExtra(AlexDeepLinkBus.EXTRA_HOME_MODE, 1)
            putExtra(AlexDeepLinkBus.EXTRA_CC_TAB, 6)
            putExtra(AlexDeepLinkBus.EXTRA_CC_API_OPTION_ID, "RAZORPAY_API")
        }
        AlexDeepLinkBus.publishFromIntent(deepIntent)
        val published = AlexDeepLinkBus.pendingTarget.value
        assertNotNull(published)
        assertEquals(6, published!!.ccTab)
        assertEquals("RAZORPAY_API", published.ccApiOptionId)
        AlexDeepLinkBus.consume()
        assertNull(AlexDeepLinkBus.pendingTarget.value)
    }

    @Test
    fun `invoice generator, auto withdraw store, and 30 day growth chart builder work accurately`() {
        val payUrl = UpiQrGenerator.buildUpiPayUri("creator@okaxis", "ALEX Owner", 2500.0, "INV-101")
        val formatted = InvoiceGenerator.buildFormattedInvoice(
            invoiceId = "INV-101",
            clientName = "Rahul Digital",
            serviceTitle = "Shorts Video Pack",
            platform = "Fiverr",
            amountInr = 2500.0,
            payeeUpiId = "creator@okaxis",
            payeeName = "ALEX Owner",
            payUrl = payUrl,
            issuedDateLabel = "Wednesday, 09 Dec 2026"
        )
        assertTrue(formatted.contains("INV-101"))
        assertTrue(formatted.contains("Rahul Digital"))
        assertTrue(formatted.contains("2,500.00"))
        assertTrue(formatted.contains("creator@okaxis"))
        assertTrue(formatted.contains("upi://pay?"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PaymentReceiverStore(context)
        val inv = InvoiceRecord(
            invoiceId = "INV-101",
            clientName = "Rahul Digital",
            serviceTitle = "Shorts Video Pack",
            platform = "Fiverr",
            amountInr = 2500.0,
            payeeUpiId = "creator@okaxis",
            payeeName = "ALEX Owner",
            payUrl = payUrl,
            formattedText = formatted
        )
        store.saveInvoices(listOf(inv))
        assertEquals(1, store.getInvoices().size)
        assertEquals("INV-101", store.getInvoices().first().invoiceId)

        store.saveAutoWithdrawSettings(enabled = true, thresholdInr = 1000.0)
        assertTrue(store.isAutoWithdrawEnabled())
        assertEquals(1000.0, store.getAutoWithdrawThresholdInr(), 0.01)

        val now = 1_796_800_000_000L
        val payments = listOf(
            PaymentEntity(id = "pay1", taskId = "t1", amount = 1200.0, status = "VERIFIED_PAID", timestamp = now),
            PaymentEntity(id = "pay2", taskId = "t2", amount = 9999.0, status = "PENDING", timestamp = now)
        )
        val payouts = listOf(
            PayoutRecordEntity(
                id = "p1",
                userId = "local_commander",
                platform = "UPI",
                method = "UPI",
                amountInr = 800.0,
                taxReserveInr = 0.0,
                status = "SETTLED",
                referenceNote = "Test",
                createdAt = now - 2L * 24L * 60L * 60L * 1000L,
                updatedAt = now
            )
        )
        val bars7 = ControlCenterChartBuilder.buildDaysBars(7, payments, payouts, now)
        val bars30 = ControlCenterChartBuilder.buildDaysBars(30, payments, payouts, now)
        assertEquals(7, bars7.size)
        assertEquals(30, bars30.size)
        assertEquals(2000.0, bars7.sumOf { it.amountInr }, 0.01)
        assertEquals(2000.0, bars30.sumOf { it.amountInr }, 0.01)
    }

    @Test
    fun `ai worker 5-minute idle watchdog and 20-worker network store work accurately`() {
        val specs = AIWorkerNetworkEngine.WORKER_SPECS
        assertEquals(20, specs.size)
        assertEquals((1..20).toList(), specs.map { it.workerIndex })
        assertTrue(specs.all { it.codename.isNotBlank() && it.fallbackPeerCodename.isNotBlank() })

        val swarmSpecs = com.aistudio.synvorix.kxmpzq.protocol500.Protocol500Catalog.swarmAgents
        assertEquals(20, swarmSpecs.size)
        assertEquals((1..20).toList(), swarmSpecs.map { it.index })
        assertEquals(
            (1..20).toSet(),
            (1..40).map { com.aistudio.synvorix.kxmpzq.protocol500.Protocol500Catalog.assignedAgentForFeature(it) }.toSet()
        )

        val now = 1_800_000_000_000L
        val lastActive = mapOf(
            1 to now - 60_000L,       // 1 min ago -> active
            2 to now - 5L * 60_000L,  // exactly 5 min -> stale
            3 to now - 12L * 60_000L, // 12 min ago -> stale
            4 to 0L                   // never active -> stale
        )
        val stale = WorkerIdleWatchdogMath.findStaleWorkerIndices(lastActive, now)
        assertEquals(listOf(2, 3, 4), stale)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = WorkerNetworkStore(context)
        store.saveLastActiveMap(lastActive)
        assertEquals(now - 60_000L, store.getLastActiveMap()[1])

        val beforeRuns = store.getAutoFixRuns()
        val afterRuns = store.incrementAutoFixRuns()
        assertEquals(beforeRuns + 1, afterRuns)

        val alert = InterWorkerAlert(
            id = "iw_test_1",
            fromWorker = "FiverrAI",
            toWorker = "ContentScriptAI",
            reason = "OTP required",
            autoFixAction = "ContentScriptAI picked up draft prep",
            timestampMillis = now
        )
        store.saveInterWorkerAlerts(listOf(alert))
        val loadedAlerts = store.getInterWorkerAlerts()
        assertEquals(1, loadedAlerts.size)
        assertEquals("FiverrAI", loadedAlerts.first().fromWorker)
        assertEquals("ContentScriptAI", loadedAlerts.first().toWorker)
    }

    @Test
    fun `ai deliverable qa gate blocks placeholders and passes clean client work`() {
        val sampleTask = AITask(
            id = "QA-1",
            taskName = "YouTube Shorts Script",
            clientName = "Vikram",
            status = TaskStatus.ACTIVE,
            clientMessage = "Write a 30s YouTube Shorts script on AI automation tools.",
            deadline = 1_800_100_000_000L,
            paymentAmount = 1500.0,
            platform = "Fiverr",
            taskType = WorkerTaskType.SCRIPT.name
        )

        val badPlaceholder = AiDeliverableQaValidator.validate(
            sampleTask,
            "Hi [INSERT CLIENT NAME], here is a TODO draft for your YouTube Shorts script about AI tools."
        )
        assertFalse(badPlaceholder.passed)
        assertTrue(badPlaceholder.score < 70)

        val tooShort = AiDeliverableQaValidator.validate(sampleTask, "Done!")
        assertFalse(tooShort.passed)

        val cleanOutput = AiDeliverableQaValidator.validate(
            sampleTask,
            "Hook (0-3s): Stop wasting 3 hours editing YouTube Shorts manually! " +
                "Body (3-22s): Use these 3 AI automation tools to write scripts, generate thumbnails, and schedule uploads automatically. " +
                "CTA (22-30s): Comment 'AI' for the full workflow checklist and subscribe for daily automation tips."
        )
        assertTrue(cleanOutput.passed)
        assertTrue(cleanOutput.score >= 85)
    }

    @Test
    fun `ai scanner deck manager never repeats any scan mode in a full 24-mode cycle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val total = AiScannerDeckManager.TOTAL_MODES
        assertEquals(24, total)

        val seenModes = mutableListOf<Int>()
        val seenSeqs = mutableListOf<Int>()
        repeat(total) {
            val scene = AiScannerDeckManager.nextScene(context, "unit_test_channel", initialOffset = 3)
            seenModes.add(scene.modeIndex)
            seenSeqs.add(scene.scanSequenceId)
        }
        assertEquals(total, seenModes.toSet().size)
        assertEquals((1..total).toList(), seenSeqs)
    }

    @Test
    fun `live process box narration covers command, active status, error fix, next task, and verified payment`() {
        val w3 = WorkerNodeState(
            workerIndex = 3,
            codename = "YouTubeAI",
            platformFocus = "YouTube",
            specialty = "Video Upload",
            status = WorkerLiveStatus.WORKING,
            currentTaskTitle = "YouTube video upload",
            lastActiveMillis = 1L,
            idleMinutes = 0,
            tasksCompleted = 1,
            autoFixCount = 0
        )
        val w2 = WorkerNodeState(
            workerIndex = 2,
            codename = "FiverrAI",
            platformFocus = "Fiverr",
            specialty = "Gig Proposals",
            status = WorkerLiveStatus.ALERTING,
            currentTaskTitle = "Fiverr proposal prep",
            lastActiveMillis = 1L,
            idleMinutes = 0,
            tasksCompleted = 0,
            autoFixCount = 0
        )

        val cmdLine = AiWorkerNarrationBuilder.buildNarrationLine(0, w3, w2, 0)
        assertTrue(cmdLine.contains("Worker 3, please start"))

        val workLine = AiWorkerNarrationBuilder.buildNarrationLine(1, w3, w2, 0)
        assertTrue(workLine.contains("I am currently working on"))

        val autoMoveLine = AiWorkerNarrationBuilder.buildNarrationLine(2, w3, w2, 0)
        assertTrue(autoMoveLine.contains("Task completed. Moving to next task"))

        val nextLine = AiWorkerNarrationBuilder.buildNarrationLine(3, w3, w2, 0)
        assertTrue(nextLine.contains("Now moving to the next task. Worker 2"))

        val errorLine = AiWorkerNarrationBuilder.buildNarrationLine(1, w3, w2, 0, alertingWorker = w2)
        assertEquals("I detected an error in Worker 2, fixing it now.", errorLine)

        val paidLine = AiWorkerNarrationBuilder.buildNarrationLine(1, w3, w2, 1)
        assertEquals("Task completed successfully. Payment received.", paidLine)
    }

    @Test
    fun `aria wake word parser classifies wake word, status, worker dispatch, and error fixes`() {
        val bareWake = com.aistudio.synvorix.kxmpzq.aiworker.AriaWakeWordParser.parse("Hey ARIA")
        assertTrue(bareWake.wakeWordDetected)
        assertEquals(com.aistudio.synvorix.kxmpzq.aiworker.AriaIntent.GREETING_ONLY, bareWake.intent)

        val statusAsk = com.aistudio.synvorix.kxmpzq.aiworker.AriaWakeWordParser.parse("ARIA, what are you doing?")
        assertTrue(statusAsk.wakeWordDetected)
        assertEquals(com.aistudio.synvorix.kxmpzq.aiworker.AriaIntent.STATUS_CHECK, statusAsk.intent)

        val workerCmd = com.aistudio.synvorix.kxmpzq.aiworker.AriaWakeWordParser.parse("ARIA Worker 4, please start the Fiverr bid now")
        assertTrue(workerCmd.wakeWordDetected)
        assertEquals(com.aistudio.synvorix.kxmpzq.aiworker.AriaIntent.START_WORKER, workerCmd.intent)
        assertEquals(4, workerCmd.targetWorkerNumber)
        assertEquals("Fiverr", workerCmd.targetPlatformHint)

        val noWake = com.aistudio.synvorix.kxmpzq.aiworker.AriaWakeWordParser.parse("Check weather tomorrow")
        assertFalse(noWake.wakeWordDetected)
        assertEquals(com.aistudio.synvorix.kxmpzq.aiworker.AriaIntent.GENERAL_CHAT, noWake.intent)

        val riaHindiWake = com.aistudio.synvorix.kxmpzq.aiworker.AriaWakeWordParser.parse("Hey Ria, status batao")
        assertTrue(riaHindiWake.wakeWordDetected)
    }

    @Test
    fun `gemini default model is upgraded to gemini-3_5-flash-lite and bilingual errors handle 429 and 401`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keyStore = com.aistudio.synvorix.kxmpzq.data.AiKeyStore(context)
        assertEquals("gemini-3.5-flash-lite", keyStore.getPreferredModel())

        val restClient = com.aistudio.synvorix.kxmpzq.data.SynvorixAiRestClient(okhttp3.OkHttpClient())
        val quotaMsg = restClient.extractApiError("""{"error":{"message":"Quota exceeded"}}""", 429)
        assertTrue(quotaMsg.contains("429"))
        assertTrue(quotaMsg.contains("Quota"))

        val invalidKeyMsg = restClient.extractApiError("""{"error":{"message":"API key not valid"}}""", 401)
        assertTrue(invalidKeyMsg.contains("401"))
        assertTrue(invalidKeyMsg.contains("Key"))
    }

    @Test
    fun `youtube refresh token parsing and YouTubeConnectStatus readiness work cleanly`() {
        val ytClient = com.aistudio.synvorix.kxmpzq.data.YouTubeClient()
        val parsed = ytClient.parseTokenRefreshJson(
            """{"access_token":"ya29.a0AfH6SM_REAL_TEST_TOKEN_12345","expires_in":3599,"token_type":"Bearer"}"""
        )
        assertTrue(parsed.isSuccess)
        assertEquals(3599L, parsed.getOrThrow().expiresInSeconds)

        val refreshReadyStatus = com.aistudio.synvorix.kxmpzq.model.YouTubeConnectStatus(
            hasRefreshToken = true,
            hasOAuthClientConfig = true,
            hasOAuthToken = false
        )
        assertTrue(refreshReadyStatus.isUploadReady)
    }

    @Test
    fun `all 20 workers map cleanly across all 5 pipeline stages`() {
        val specs = AIWorkerNetworkEngine.WORKER_SPECS
        assertEquals(20, specs.size)
        val coveredStages = specs.map { it.pipelineStage }.toSet()
        assertEquals(
            com.aistudio.synvorix.kxmpzq.aiworker.WorkerPipelineStage.entries.toSet(),
            coveredStages
        )
    }

    @Test
    fun `failed task retry policy enforces exponential backoff and max 3 retries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val taskId = "test_retry_task_99"
        com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.resetRetries(context, taskId)

        assertEquals(30_000L, com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.backoffMillisForAttempt(1))
        assertEquals(120_000L, com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.backoffMillisForAttempt(2))
        assertEquals(600_000L, com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.backoffMillisForAttempt(3))

        val now = 1_000_000L
        assertTrue(com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.canRetryNow(context, taskId, now))
        assertEquals(1, com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.recordRetryAttempt(context, taskId, now))
        assertFalse(com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.canRetryNow(context, taskId, now + 5_000L))
        assertTrue(com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.canRetryNow(context, taskId, now + 31_000L))

        com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.recordRetryAttempt(context, taskId, now + 31_000L)
        com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.recordRetryAttempt(context, taskId, now + 200_000L)
        assertFalse(com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.canRetryNow(context, taskId, now + 2_000_000L))
        com.aistudio.synvorix.kxmpzq.aiworker.FailedTaskRetryPolicy.resetRetries(context, taskId)
    }

    @Test
    fun `fiverr intervention detector spots login otp and captcha honestly`() {
        val loginRes = com.aistudio.synvorix.kxmpzq.fiverr.FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/login",
            pageTitle = "Sign in to Fiverr",
            visibleBody = "Continue with Google or Email"
        )
        assertEquals("LOGIN_OR_OTP", loginRes?.type)

        val captchaRes = com.aistudio.synvorix.kxmpzq.fiverr.FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/gigs",
            pageTitle = "Human Verification",
            visibleBody = "Please verify you are human via PerimeterX challenge"
        )
        assertEquals("CAPTCHA", captchaRes?.type)

        val otpRes = com.aistudio.synvorix.kxmpzq.fiverr.FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/verify",
            pageTitle = "Two-Factor Verification",
            visibleBody = "Enter OTP verification code sent to your phone"
        )
        assertEquals("LOGIN_OR_OTP", otpRes?.type)

        val cleanRes = com.aistudio.synvorix.kxmpzq.fiverr.FiverrInterventionDetector.detect(
            url = "https://www.fiverr.com/search/gigs?query=youtube+editing",
            pageTitle = "YouTube Editing Services",
            visibleBody = "Browse freelance video editors"
        )
        assertEquals(null, cleanRes)
    }

    @Test
    fun `startup self test completes and verifies core modules`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val report = com.aistudio.synvorix.kxmpzq.health.AppStartupSelfTest.runFullSelfTest(context)
        assertEquals(7, report.totalCount)
        assertTrue(report.overallHealthy)
        assertTrue(report.checks.any { it.id == "gemini_ai" && it.passed })
        assertTrue(report.checks.any { it.id == "worker_mesh" && it.passed })
        assertTrue(report.checks.any { it.id == "panchang" && it.passed })
    }
}
