package com.aistudio.synvorix.kxmpzq.hunter

import android.content.Context
import com.aistudio.synvorix.kxmpzq.data.SynvorixAiService
import com.aistudio.synvorix.kxmpzq.model.AiAgent
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

object MarketAndFreelanceClient {

    private fun httpGetString(urlStr: String, timeoutMs: Int = 9000): String? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "SYNVORIX-Android/1.0")
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun classifySignal(changePct: Double, rangePos01: Double): MarketSignalType = when {
        changePct <= -2.0 || rangePos01 <= 0.30 -> MarketSignalType.ACCUMULATE_ZONE
        changePct >= 3.0 || rangePos01 >= 0.78 -> MarketSignalType.PROFIT_BOOK_ZONE
        else -> MarketSignalType.HOLD_WATCH
    }

    suspend fun fetchLiveMarketQuotes(
        context: Context,
        customSymbolsCsv: String,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): Pair<List<MarketAssetQuote>, String> = withContext(Dispatchers.IO) {
        if (!MoneyHunterEngine.isNetworkOnline(context)) {
            val offlineSummary = "इंटरनेट बंद है — लाइव Binance/NSE कीमतें नहीं आ सकीं। ऑनलाइन होते ही दोबारा स्कैन करें (कोई फर्जी कीमत नहीं दिखाई जा रही)।"
            return@withContext emptyList<MarketAssetQuote>() to offlineSummary
        }

        val quotes = mutableListOf<MarketAssetQuote>()

        // 1. Live Crypto via Binance Public API (no key required)
        val cryptoPairs = listOf(
            "BTCUSDT" to "Bitcoin (BTC)",
            "ETHUSDT" to "Ethereum (ETH)",
            "SOLUSDT" to "Solana (SOL)",
            "BNBUSDT" to "BNB (Binance)"
        )
        val encodedSymbols = URLEncoder.encode(
            cryptoPairs.joinToString(prefix = "[\"", postfix = "\"]", separator = "\",\"") { it.first },
            "UTF-8"
        )
        val binanceJson = httpGetString("https://api.binance.com/api/v3/ticker/24hr?symbols=$encodedSymbols")
        if (!binanceJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(binanceJson)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val sym = o.optString("symbol")
                    val last = o.optString("lastPrice").toDoubleOrNull() ?: continue
                    val pct = o.optString("priceChangePercent").toDoubleOrNull() ?: 0.0
                    val low = o.optString("lowPrice").toDoubleOrNull() ?: last
                    val high = o.optString("highPrice").toDoubleOrNull() ?: last
                    val span = (high - low).takeIf { it > 0.0 } ?: 1.0
                    val rangePos = ((last - low) / span).coerceIn(0.0, 1.0)
                    val signal = classifySignal(pct, rangePos)
                    val displayName = cryptoPairs.firstOrNull { it.first == sym }?.second ?: sym
                    quotes += MarketAssetQuote(
                        symbol = sym.removeSuffix("USDT"),
                        name = displayName,
                        marketType = "CRYPTO",
                        priceDisplay = "$${"%,.2f".format(last)}",
                        change24hPct = (pct * 100.0).roundToInt() / 100.0,
                        rangeSummary = "24h Low: $${"%,.2f".format(low)} | High: $${"%,.2f".format(high)}",
                        signal = signal,
                        aiAdvice = ruleBasedAdvice(displayName, pct, rangePos, signal),
                        sourceLabel = "Binance Public API (Live)",
                        isLive = true
                    )
                }
            }
        } else {
            // Fallback to CoinGecko public API
            val cgJson = httpGetString(
                "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana,binancecoin&vs_currencies=inr,usd&include_24hr_change=true"
            )
            if (!cgJson.isNullOrBlank()) {
                runCatching {
                    val root = JSONObject(cgJson)
                    listOf(
                        Triple("bitcoin", "BTC", "Bitcoin (BTC)"),
                        Triple("ethereum", "ETH", "Ethereum (ETH)"),
                        Triple("solana", "SOL", "Solana (SOL)"),
                        Triple("binancecoin", "BNB", "BNB (Binance)")
                    ).forEach { (cgId, sym, title) ->
                        val item = root.optJSONObject(cgId) ?: return@forEach
                        val usd = item.optDouble("usd", 0.0)
                        val inr = item.optDouble("inr", 0.0)
                        val pct = item.optDouble("usd_24h_change", 0.0)
                        val signal = classifySignal(pct, 0.5)
                        quotes += MarketAssetQuote(
                            symbol = sym,
                            name = title,
                            marketType = "CRYPTO",
                            priceDisplay = "₹${"%,.0f".format(inr)} ($${"%,.2f".format(usd)})",
                            change24hPct = (pct * 100.0).roundToInt() / 100.0,
                            rangeSummary = "24h बदला: ${"%.2f".format(pct)}%",
                            signal = signal,
                            aiAdvice = ruleBasedAdvice(title, pct, 0.5, signal),
                            sourceLabel = "CoinGecko Public API (Live)",
                            isLive = true
                        )
                    }
                }
            }
        }

        // 2. Live Stocks via Yahoo Finance Public Chart Endpoint (NSE India + US Tech)
        val extraSymbols = customSymbolsCsv
            .split(",", " ")
            .map { it.trim().uppercase() }
            .filter { it.length in 2..14 }
        val stockTickers = (listOf(
            "RELIANCE.NS" to "Reliance Ind (NSE)",
            "TCS.NS" to "TCS (NSE)",
            "NVDA" to "NVIDIA (US)",
            "AAPL" to "Apple (US)"
        ) + extraSymbols.map { it to it }).distinctBy { it.first }.take(6)

        stockTickers.forEach { (ticker, label) ->
            val raw = httpGetString("https://query1.finance.yahoo.com/v8/finance/chart/$ticker?range=5d&interval=1d", 6500)
                ?: return@forEach
            runCatching {
                val meta = JSONObject(raw)
                    .getJSONObject("chart")
                    .getJSONArray("result")
                    .getJSONObject(0)
                    .getJSONObject("meta")
                val price = meta.optDouble("regularMarketPrice", 0.0)
                val prevClose = meta.optDouble("chartPreviousClose", price)
                if (price <= 0.0) return@runCatching
                val pct = if (prevClose > 0.0) ((price - prevClose) / prevClose) * 100.0 else 0.0
                val currency = if (ticker.endsWith(".NS") || ticker.endsWith(".BO")) "₹" else "$"
                val dayLow = meta.optDouble("regularMarketDayLow", price * 0.98)
                val dayHigh = meta.optDouble("regularMarketDayHigh", price * 1.02)
                val span = (dayHigh - dayLow).takeIf { it > 0.0 } ?: 1.0
                val pos = ((price - dayLow) / span).coerceIn(0.0, 1.0)
                val signal = classifySignal(pct, pos)
                quotes += MarketAssetQuote(
                    symbol = ticker,
                    name = label,
                    marketType = "STOCK",
                    priceDisplay = "$currency${"%,.2f".format(price)}",
                    change24hPct = (pct * 100.0).roundToInt() / 100.0,
                    rangeSummary = "Prev Close: $currency${"%,.2f".format(prevClose)}",
                    signal = signal,
                    aiAdvice = ruleBasedAdvice(label, pct, pos, signal),
                    sourceLabel = "Yahoo Finance Public Feed",
                    isLive = true
                )
            }
        }

        // 3. AI Advisor synthesis based ONLY on fetched live numbers
        val headlineAdvice = if (quotes.isNotEmpty()) {
            val snapshotSummary = quotes.joinToString("\n") {
                "- ${it.name} [${it.marketType}]: ${it.priceDisplay} (${it.change24hPct}%) | Signal=${it.signal.name}"
            }
            val agent = AiAgent(
                id = "hunter_market_advisor",
                name = "MarketAdvisorAI",
                emoji = "📈",
                role = "Crypto & Equity Technical Research Advisor (Advisory Only)",
                category = "Market",
                blueprintPrompt = "Give cautious, data-backed market analysis. Never promise guaranteed profits or auto-trade."
            )
            val prompt = """
                Analyze ONLY these real live quotes fetched right now:
                $snapshotSummary
                
                In simple Hinglish/Hindi (4-5 concise lines):
                1. Which asset looks near support/accumulate zone vs. profit-booking zone.
                2. Suggested stop-loss / risk discipline rule.
                3. Clear reminder that this is educational AI analysis only (user trades manually on Binance/Zerodha/Groww).
            """.trimIndent()
            val aiNote = runCatching {
                aiService.runAgentExecution(agent, prompt, language, turboMode)
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()

            aiNote?.trim().takeIf { !it.isNullOrBlank() }
                ?: "लाइव डेटा अपडेट हो गया (${quotes.size} एसेट्स)। लाल गिरावट वाले ज़ोन में छोटे हिस्सों (SIP/DCA) पर नज़र रखें और तेज़ उछाल में प्रॉफिट बुक करने का नियम अपनाएं। (केवल सलाह — खुद ट्रेड करें)"
        } else {
            "मार्केट डेटा सर्वर अभी जवाब नहीं दे रहा है। कुछ सेकंड बाद दोबारा प्रयास करें।"
        }

        quotes to headlineAdvice
    }

    private fun ruleBasedAdvice(name: String, pct: Double, rangePos01: Double, signal: MarketSignalType): String {
        return when (signal) {
            MarketSignalType.ACCUMULATE_ZONE ->
                "$name अभी निचले ज़ोन (${(rangePos01 * 100).toInt()}% रेंज, ${"%.2f".format(pct)}%) पर है — छोटे स्टॉप-लॉस के साथ धीरे-धीरे एंट्री पर विचार करें।"
            MarketSignalType.PROFIT_BOOK_ZONE ->
                "$name दिन के ऊपरी ज़ोन (+${"%.2f".format(pct)}%) पर है — नया जोखिम लेने के बजाय आंशिक मुनाफा सुरक्षित करना बेहतर।"
            MarketSignalType.HOLD_WATCH ->
                "$name अभी न्यूट्रल रेंज (${"%.2f".format(pct)}%) में है — स्पष्ट ब्रेकआउट या डिप का इंतज़ार करें।"
        }
    }

    suspend fun scanFreelanceProjects(
        context: Context,
        skillFocus: String,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean
    ): List<FreelanceGigLead> = withContext(Dispatchers.IO) {
        val cleanSkill = skillFocus.trim().ifBlank { "AI automation script video" }
        val leads = mutableListOf<FreelanceGigLead>()

        if (MoneyHunterEngine.isNetworkOnline(context)) {
            val encoded = URLEncoder.encode(cleanSkill, "UTF-8")
            val json = httpGetString("https://remotive.com/api/remote-jobs?search=$encoded&limit=5")
            if (!json.isNullOrBlank()) {
                runCatching {
                    val jobs = JSONObject(json).optJSONArray("jobs") ?: JSONArray()
                    for (i in 0 until minOf(4, jobs.length())) {
                        val j = jobs.optJSONObject(i) ?: continue
                        val title = j.optString("title").takeIf { it.isNotBlank() } ?: continue
                        val company = j.optString("company_name", "Remote Client")
                        val salary = j.optString("salary").ifBlank { "Contract / Negotiable" }
                        val url = j.optString("url", "https://remotive.com")
                        val proposal = buildProposalText(
                            platform = "Remote / Upwork Style",
                            title = "$title ($company)",
                            skillFocus = cleanSkill,
                            aiService = aiService,
                            language = language,
                            turboMode = turboMode,
                            allowAi = i == 0
                        )
                        leads += FreelanceGigLead(
                            id = "lead_rem_${j.optInt("id", i)}_${System.currentTimeMillis()}",
                            platform = "Remote Feed",
                            title = "$title — $company",
                            budgetHint = salary,
                            sourceLabel = "Remotive Public Jobs API (Live)",
                            launchUrl = url,
                            generatedProposal = proposal,
                            isLiveFeed = true
                        )
                    }
                }
            }
        }

        // Always append 1-click ready Upwork/Fiverr custom bid pack based on user's skillFocus
        val upworkProposal = buildProposalText(
            platform = "Upwork / Fiverr",
            title = "Custom Project: $cleanSkill",
            skillFocus = cleanSkill,
            aiService = aiService,
            language = language,
            turboMode = turboMode,
            allowAi = MoneyHunterEngine.isNetworkOnline(context)
        )
        leads += FreelanceGigLead(
            id = "lead_upwork_${System.currentTimeMillis()}",
            platform = "Upwork & Fiverr",
            title = "1-क्लिक बिड पैक: $cleanSkill",
            budgetHint = "₹2,500 – ₹18,000 / प्रोजेक्ट",
            sourceLabel = "SYNVORIX Bid Template (Copy -> Fiverr/Upwork पर पेस्ट करें)",
            launchUrl = "https://www.upwork.com/nx/find-work/",
            generatedProposal = upworkProposal,
            isLiveFeed = false
        )
        leads
    }

    private suspend fun buildProposalText(
        platform: String,
        title: String,
        skillFocus: String,
        aiService: SynvorixAiService,
        language: AppLanguage,
        turboMode: Boolean,
        allowAi: Boolean
    ): String {
        if (allowAi) {
            val agent = AiAgent(
                id = "hunter_bidder",
                name = "BidderAI",
                emoji = "💼",
                role = "High-Conversion Freelance Proposal Writer",
                category = "Freelance",
                blueprintPrompt = "Write concise, honest winning client proposals."
            )
            val prompt = "Write a crisp, high-converting 5-line $platform bid proposal for '$title' focusing on '$skillFocus'. Include a quick sample hook + delivery timeline."
            val ai = runCatching {
                aiService.runAgentExecution(agent, prompt, language, turboMode)
            }.onFailure { if (it is CancellationException) throw it }.getOrNull()
            if (!ai.isNullOrBlank()) return ai.trim()
        }
        return """
            Hi there,
            I noticed your requirement for "$title" and can deliver a clean, ready-to-use solution covering $skillFocus within 24–48 hours.
            • Fast turnaround with copyright-free / production-ready assets
            • Clear communication + 2 quick revisions included
            Let's connect for 5 minutes so I can share a tailored sample for your project!
        """.trimIndent()
    }
}
