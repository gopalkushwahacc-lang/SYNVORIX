package com.aistudio.synvorix.kxmpzq.hunter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.media.AudioRemixEngine
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.MusicCategory
import com.aistudio.synvorix.kxmpzq.model.MusicCreationMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object AssetCreatorsEngine {

    private fun assetSubDir(context: Context, sub: String): File =
        File(File(context.applicationContext.filesDir, "alex_hunter_assets"), sub).apply { mkdirs() }

    private fun safeSlug(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(28).ifBlank { "asset" }

    // 2. Digital Products Auto-Creator (Notion Template / eBook / Presentation)
    suspend fun createDigitalProduct(
        context: Context,
        type: DigitalProductType,
        topic: String,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): DigitalProductItem = withContext(Dispatchers.IO) {
        val cleanTopic = topic.trim().ifBlank { "AI Productivity & Daily Earnings Planner" }
        val platform = if (type == DigitalProductType.NOTION_TEMPLATE) "Gumroad / Etsy" else "Gumroad / Amazon KDP"
        val priceHint = when (type) {
            DigitalProductType.NOTION_TEMPLATE -> "₹499 ($6)"
            DigitalProductType.EBOOK -> "₹399 ($5)"
            DigitalProductType.PRESENTATION -> "₹599 ($7)"
        }

        val contentText = if (MoneyHunterEngine.isNetworkOnline(context)) {
            val agent = AiAgent(
                id = "hunter_digital_prod",
                name = "ProductAI",
                emoji = "📚",
                role = "Digital Product Creator for Gumroad & Etsy",
                category = "DigitalProducts",
                blueprintPrompt = "Generate complete, ready-to-sell Markdown content."
            )
            val prompt = when (type) {
                DigitalProductType.NOTION_TEMPLATE ->
                    "Create a complete, sellable Notion Template structure in Markdown for '$cleanTopic'. Include: Gumroad Sales Title, Product Description, 5 Tags, Database Columns/Properties table, Weekly Tracker template, and Automation Prompts."
                DigitalProductType.EBOOK ->
                    "Write a complete mini-eBook outline + full Chapters 1 to 3 + Action Checklists in Markdown on '$cleanTopic' ready to export as PDF and sell on Gumroad/Etsy. Include Title, Subtitle, Description & 5 Tags."
                DigitalProductType.PRESENTATION ->
                    "Create a complete 10-Slide Sellable Presentation Deck in Markdown on '$cleanTopic' (each slide with Headline, 3 Bullet Points, and Speaker Notes) + Gumroad Title & Description."
            }
            runCatching {
                aiService.runAgentExecution(agent, prompt, language, turboMode)
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()
        } else {
            null
        } ?: buildOfflineDigitalProductMarkdown(type, cleanTopic)

        val outFile = File(
            assetSubDir(context, "digital"),
            "${safeSlug(cleanTopic)}_${System.currentTimeMillis()}.${type.fileExt}"
        )
        outFile.writeText(contentText)

        DigitalProductItem(
            id = "dig_${System.currentTimeMillis()}",
            type = type,
            title = cleanTopic,
            targetPlatform = platform,
            priceHint = priceHint,
            filePath = outFile.absolutePath,
            previewText = contentText.take(360)
        )
    }

    private fun buildOfflineDigitalProductMarkdown(type: DigitalProductType, topic: String): String = """
        # $topic (${type.label})
        
        **Ready for Gumroad / Etsy Listing**
        - Suggested Price: ₹499 / $6
        - Tags: #digitalproduct #notion #productivity #ai #synvorixstudio
        
        ---
        
        ## 1. Sales Listing Copy
        Boost your workflow with this plug-and-play **$topic** kit designed for creators, freelancers, and students.
        
        ## 2. Core Asset Structure
        ${
            when (type) {
                DigitalProductType.NOTION_TEMPLATE -> """
                | Task / Module | Status | Priority | Deadline | Revenue Impact |
                | :--- | :--- | :--- | :--- | :--- |
                | Core Setup | Ready | High | Day 1 | High |
                | Weekly Review | Active | Medium | Day 7 | Medium |
                | Growth Tracker | Pending | High | Day 14 | High |
                """.trimIndent()
                DigitalProductType.EBOOK -> """
                ### Chapter 1: Foundation & Goal Blueprint
                Clear step-by-step roadmap for mastering $topic without guesswork.
                
                ### Chapter 2: 7-Day Action System
                Daily 30-minute execution checklist + real tools list.
                
                ### Chapter 3: Scaling & Monetization Checklist
                Turn this skill into repeatable client or digital income.
                """.trimIndent()
                DigitalProductType.PRESENTATION -> """
                - **Slide 1:** Cover — $topic
                - **Slide 2:** Core Problem & Opportunity
                - **Slide 3:** 3-Step Solution Framework
                - **Slide 4:** Tools & Automation Stack
                - **Slide 5:** 30-Day Execution Roadmap + CTA
                """.trimIndent()
            }
        }
        
        *(Prepared Offline by SYNVORIX Digital Products Creator)*
    """.trimIndent()

    // 3. Affiliate Marketing Auto-Pilot (Amazon / Flipkart)
    suspend fun createAffiliateCampaign(
        context: Context,
        network: String,
        productName: String,
        amazonTag: String,
        flipkartId: String,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): AffiliateCampaignItem = withContext(Dispatchers.IO) {
        val cleanProduct = productName.trim().ifBlank { "Wireless Creator Microphone" }
        val encodedQuery = URLEncoder.encode(cleanProduct, "UTF-8")
        val trackingUrl = if (network.equals("Flipkart", ignoreCase = true)) {
            val base = "https://www.flipkart.com/search?q=$encodedQuery"
            if (flipkartId.isNotBlank()) "$base&affid=${URLEncoder.encode(flipkartId.trim(), "UTF-8")}" else base
        } else {
            val base = "https://www.amazon.in/s?k=$encodedQuery"
            if (amazonTag.isNotBlank()) "$base&tag=${URLEncoder.encode(amazonTag.trim(), "UTF-8")}" else base
        }

        val promoCopy = if (MoneyHunterEngine.isNetworkOnline(context)) {
            val agent = AiAgent(
                id = "hunter_affiliate",
                name = "AffiliateAI",
                emoji = "🔗",
                role = "Amazon & Flipkart Affiliate Copywriter",
                category = "Affiliate",
                blueprintPrompt = "Write honest, high-converting review + promo copy."
            )
            val prompt = """
                Product: "$cleanProduct" on $network
                Affiliate Link: $trackingUrl
                Write in Hinglish/Hindi:
                1. 15-second YouTube Shorts / Reels Review Hook & Script
                2. 3 Top Pros + 1 Honest Limitation
                3. Ready-to-share WhatsApp / Telegram Deal Post ending with: Check Price -> $trackingUrl
            """.trimIndent()
            runCatching {
                aiService.runAgentExecution(agent, prompt, language, turboMode)
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()
        } else {
            null
        } ?: """
            🔥 **$cleanProduct ($network Best Pick)**
            
            🎬 **Reels / Shorts Hook:** "अगर आप कम बजट में $cleanProduct ढूंढ रहे हैं, तो यह 3 बातें ज़रूर देखें!"
            ✅ तेज़ परफॉर्मेंस व वैल्यू-फॉर-मनी बिल्ड
            ✅ क्रिएटर्स व डेली यूज़ के लिए बेहतरीन रेटिंग
            ⚠️ खरीदने से पहले लेटेस्ट बैंक ऑफर्स व रेटिंग जांच लें
            
            👇 **आज का प्राइस चेक करें:**
            $trackingUrl
        """.trimIndent()

        AffiliateCampaignItem(
            id = "aff_${System.currentTimeMillis()}",
            network = network,
            productName = cleanProduct,
            trackingUrl = trackingUrl,
            promoCopy = promoCopy
        )
    }

    // 4. Print-on-Demand (POD) Studio: Real high-res PNG Artwork for Printify / Redbubble
    suspend fun createPodDesign(
        context: Context,
        productType: PodProductType,
        concept: String,
        aiService: SynvorixAiService
    ): PodDesignItem = withContext(Dispatchers.IO) {
        val cleanTitle = concept.trim().ifBlank { "Hustle Mode Neon Wolf" }
        var isAiGenerated = false
        val artBitmap: Bitmap = if (MoneyHunterEngine.isNetworkOnline(context)) {
            val prompt = "Clean bold vector graphic artwork for ${productType.label} print-on-demand merchandise, theme: '$cleanTitle', centered emblem on solid dark background, sharp lines, high contrast, no mockup shirt, artwork only"
            val aiBmp = runCatching { aiService.generateThumbnailImage(prompt) }
                .onFailure { if (it is CancellationException) throw it }
                .getOrNull()
            if (aiBmp != null) {
                isAiGenerated = true
                Bitmap.createScaledBitmap(aiBmp, 1200, if (productType == PodProductType.POSTER) 1500 else 1200, true)
            } else {
                renderOfflinePodGraphic(productType, cleanTitle)
            }
        } else {
            renderOfflinePodGraphic(productType, cleanTitle)
        }

        val outFile = File(
            assetSubDir(context, "pod"),
            "pod_${productType.name.lowercase()}_${safeSlug(cleanTitle)}_${System.currentTimeMillis()}.png"
        )
        FileOutputStream(outFile).use { fos ->
            artBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        val tags = "${cleanTitle.lowercase()}, ${productType.label.lowercase()}, graphic tee, gift idea, minimalist art, trendy print, india streetwear"
        PodDesignItem(
            id = "pod_${System.currentTimeMillis()}",
            productType = productType,
            title = cleanTitle,
            platform = "Printify / Redbubble",
            tags = tags,
            pngPath = outFile.absolutePath,
            isAiArt = isAiGenerated
        )
    }

    private fun renderOfflinePodGraphic(type: PodProductType, title: String): Bitmap {
        val w = 1200
        val h = if (type == PodProductType.POSTER) 1500 else 1200
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.rgb(12, 16, 34), Color.rgb(34, 18, 56), Color.rgb(10, 28, 42)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 18f
            color = Color.rgb(0, 229, 255)
        }
        canvas.drawCircle(w / 2f, h / 2f - 40f, 360f, ringPaint)

        val innerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = Color.rgb(255, 196, 0)
        }
        canvas.drawRoundRect(
            RectF(110f, 110f, w - 110f, h - 110f),
            48f, 48f, innerRing
        )

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 78f
        }
        val words = title.uppercase().split(" ").filter { it.isNotBlank() }
        val lines = words.chunked(2).take(3).map { it.joinToString(" ") }
        val startY = (h / 2f) - ((lines.size - 1) * 48f)
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line.take(18), w / 2f, startY + idx * 96f, textPaint)
        }

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 36f
        }
        canvas.drawText("${type.label.uppercase()} EDITION • SYNVORIX ART", w / 2f, h - 180f, subPaint)
        return bmp
    }

    // 6. Stock Music & SFX Generator (Real 44.1kHz Royalty-Free WAV files)
    suspend fun createStockAudioAsset(
        context: Context,
        kind: StockAudioKind,
        customTitle: String
    ): StockAudioAsset = withContext(Dispatchers.Default) {
        val cleanTitle = customTitle.trim().ifBlank { kind.label }
        val outDir = assetSubDir(context, "stock_audio")
        val id = "stk_${System.currentTimeMillis()}"

        if (kind.isSfx) {
            val wavFile = File(outDir, "${safeSlug(cleanTitle)}_$id.wav")
            synthesizeSciFiWhooshRiserWav(wavFile)
            StockAudioAsset(
                id = id,
                kind = kind,
                title = cleanTitle,
                bpm = kind.bpm,
                durationSec = 6,
                wavPath = wavFile.absolutePath,
                tags = "sfx, whoosh, riser, transition, trailer, royalty free, pond5, audiojungle"
            )
        } else {
            val musicCat = when (kind) {
                StockAudioKind.BGM_CORPORATE -> MusicCategory.MOTIVATIONAL
                StockAudioKind.BGM_AMBIENT -> MusicCategory.BHAKTI
                StockAudioKind.BGM_TRAP -> MusicCategory.PARTY
                StockAudioKind.SFX_WHOOSH_RISER -> MusicCategory.MOTIVATIONAL
            }
            val mixed = AudioRemixEngine.synthesizeAndMixTrack(
                context = context,
                trackId = id,
                category = musicCat,
                mode = MusicCreationMode.SIMPLE,
                bpm = kind.bpm,
                djVoiceClips = emptyList()
            ).getOrThrow()

            val finalFile = File(outDir, "${safeSlug(cleanTitle)}_$id.wav")
            mixed.wavFile.copyTo(finalFile, overwrite = true)
            runCatching { mixed.wavFile.delete() }

            StockAudioAsset(
                id = id,
                kind = kind,
                title = cleanTitle,
                bpm = kind.bpm,
                durationSec = mixed.durationSec,
                wavPath = finalFile.absolutePath,
                tags = "royalty free music, ${kind.label.lowercase()}, background loop, youtube safe, audiojungle, pond5"
            )
        }
    }

    private fun synthesizeSciFiWhooshRiserWav(target: File) {
        val sampleRate = 44100
        val durationSec = 6
        val total = sampleRate * durationSec
        val pcm = FloatArray(total)
        val rng = Random(System.currentTimeMillis())
        var phase = 0.0
        var subPhase = 0.0

        for (i in 0 until total) {
            val t = i.toDouble() / sampleRate
            val env = when {
                t < 3.6 -> (t / 3.6) * 0.72
                t < 3.9 -> 0.95 * exp(-(t - 3.6) * 6.0)
                else -> 0.55 * exp(-(t - 3.9) * 2.2)
            }
            val sweepFreq = if (t < 3.6) 90.0 + (t / 3.6) * 980.0 else 58.0
            phase += 2.0 * PI * sweepFreq / sampleRate
            subPhase += 2.0 * PI * (sweepFreq * 0.5) / sampleRate
            val noise = (rng.nextFloat() * 2f - 1f) * (if (t < 3.7) 0.25f else 0.12f)
            val tone = (sin(phase) * 0.6 + sin(subPhase) * 0.4).toFloat()
            pcm[i] = ((tone + noise) * env.toFloat()).coerceIn(-0.98f, 0.98f)
        }

        val dataSize = total * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        BufferedOutputStream(FileOutputStream(target), 16384).use { out ->
            out.write(header)
            val buf = ByteArray(4096)
            var idx = 0
            while (idx < total) {
                var b = 0
                while (idx < total && b + 1 < buf.size) {
                    val s = (pcm[idx] * 32767f).toInt().coerceIn(-32768, 32767)
                    buf[b++] = (s and 0xFF).toByte()
                    buf[b++] = ((s shr 8) and 0xFF).toByte()
                    idx++
                }
                out.write(buf, 0, b)
            }
        }
    }

    // 7. Website / App Flipping Starter Kit Builder (Flippa)
    suspend fun createFlippaBundle(
        context: Context,
        appIdea: String,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): FlippaProjectBundle = withContext(Dispatchers.IO) {
        val cleanName = appIdea.trim().ifBlank { "AI Invoice & GST Quick Calculator" }
        val htmlContent = buildWorkingMicroToolHtml(cleanName)
        val outFile = File(
            assetSubDir(context, "flippa"),
            "${safeSlug(cleanName)}_${System.currentTimeMillis()}.html"
        )
        outFile.writeText(htmlContent)

        val listingPitch = if (MoneyHunterEngine.isNetworkOnline(context)) {
            val agent = AiAgent(
                id = "hunter_flippa",
                name = "FlippaArchitectAI",
                emoji = "🌐",
                role = "Micro-SaaS & Website Flipping Strategist",
                category = "Flipping",
                blueprintPrompt = "Prepare honest Flippa listing pitch & monetization roadmap."
            )
            val prompt = """
                Micro-Web App built: "$cleanName" (ready single-file HTML/JS bundle).
                Write in Hinglish/Hindi:
                1. Best free hosting deploy step (Netlify/Vercel/Cloudflare Pages)
                2. How to monetize (AdSense + Pro unlock / Gumroad)
                3. Flippa Listing Pitch & realistic starter valuation range once live with traffic.
            """.trimIndent()
            runCatching {
                aiService.runAgentExecution(agent, prompt, language, turboMode)
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()
        } else {
            null
        } ?: """
            🚀 **$cleanName — Flippa Starter Micro-SaaS Kit**
            • **HTML फाइल तैयार है:** इसे मुफ्त में Netlify Drop या Vercel पर 1 मिनट में लाइव करें।
            • **कमाई मॉडल:** AdSense + Sponsor Banner + Pro PDF Export।
            • **Flippa टिप:** ट्रैफिक व शुरुआती कमाई जुड़ने के बाद ही Flippa पर ऊँची वैल्यू मिलती है।
        """.trimIndent()

        FlippaProjectBundle(
            id = "flip_${System.currentTimeMillis()}",
            appName = cleanName,
            niche = "Micro-SaaS Web Tool",
            valuationHint = "Starter Kit Ready (Deploy -> Traffic -> Flippa)",
            htmlFilePath = outFile.absolutePath,
            listingPitch = listingPitch
        )
    }

    private fun buildWorkingMicroToolHtml(appName: String): String = """
        <!DOCTYPE html>
        <html lang="en">
        <head>
          <meta charset="UTF-8" />
          <meta name="viewport" content="width=device-width, initial-scale=1.0" />
          <title>$appName</title>
          <style>
            body { font-family: system-ui, sans-serif; background:#0b1020; color:#eef2ff; margin:0; padding:24px; }
            .card { max-width:540px; margin:auto; background:#141b33; border:1px solid #2b3868; border-radius:16px; padding:22px; }
            h1 { margin-top:0; color:#38bdf8; font-size:1.4rem; }
            label { display:block; margin-top:12px; font-size:0.9rem; color:#94a3b8; }
            input { width:100%; box-sizing:border-box; padding:10px; margin-top:6px; border-radius:10px; border:1px solid #334155; background:#0f172a; color:#fff; }
            button { width:100%; margin-top:16px; padding:12px; border:none; border-radius:10px; background:#38bdf8; color:#020617; font-weight:700; cursor:pointer; }
            .out { margin-top:16px; padding:12px; background:#0f172a; border-radius:10px; border:1px solid #1e293b; }
          </style>
        </head>
        <body>
          <div class="card">
            <h1>$appName</h1>
            <p>Instant interactive micro-tool generated by SYNVORIX Flipping Studio. Deploy free on Netlify/Vercel.</p>
            <label>Base Amount (₹ / $)</label>
            <input id="amt" type="number" value="1000" />
            <label>Margin / Tax (%)</label>
            <input id="pct" type="number" value="18" />
            <button onclick="calc()">Calculate Instant Breakdown</button>
            <div class="out" id="res">Tap Calculate to view total.</div>
          </div>
          <script>
            function calc() {
              const a = parseFloat(document.getElementById('amt').value) || 0;
              const p = parseFloat(document.getElementById('pct').value) || 0;
              const fee = a * (p / 100);
              document.getElementById('res').innerText =
                'Base: ' + a.toFixed(2) + ' | Extra (' + p + '%): ' + fee.toFixed(2) + ' | Final Total: ' + (a + fee).toFixed(2);
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}
