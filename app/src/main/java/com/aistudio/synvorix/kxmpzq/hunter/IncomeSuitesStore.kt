package com.aistudio.synvorix.kxmpzq.hunter

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PersistedSuitesData(
    val amazonTag: String = "",
    val flipkartId: String = "",
    val marketHeadlineAdvice: String = "",
    val marketQuotes: List<MarketAssetQuote> = emptyList(),
    val digitalProducts: List<DigitalProductItem> = emptyList(),
    val affiliateCampaigns: List<AffiliateCampaignItem> = emptyList(),
    val podDesigns: List<PodDesignItem> = emptyList(),
    val freelanceLeads: List<FreelanceGigLead> = emptyList(),
    val stockAudioAssets: List<StockAudioAsset> = emptyList(),
    val flippaBundles: List<FlippaProjectBundle> = emptyList()
)

object IncomeSuitesStore {
    private const val FILE_NAME = "alex_income_suites_store.json"

    suspend fun load(context: Context): PersistedSuitesData = withContext(Dispatchers.IO) {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return@withContext PersistedSuitesData()
        runCatching {
            val root = JSONObject(file.readText())
            PersistedSuitesData(
                amazonTag = root.optString("amazonTag"),
                flipkartId = root.optString("flipkartId"),
                marketHeadlineAdvice = root.optString("marketHeadlineAdvice"),
                marketQuotes = parseQuotes(root.optJSONArray("marketQuotes")),
                digitalProducts = parseDigitalProducts(root.optJSONArray("digitalProducts")),
                affiliateCampaigns = parseAffiliateCampaigns(root.optJSONArray("affiliateCampaigns")),
                podDesigns = parsePodDesigns(root.optJSONArray("podDesigns")),
                freelanceLeads = parseFreelanceLeads(root.optJSONArray("freelanceLeads")),
                stockAudioAssets = parseStockAudio(root.optJSONArray("stockAudioAssets")),
                flippaBundles = parseFlippaBundles(root.optJSONArray("flippaBundles"))
            )
        }.getOrDefault(PersistedSuitesData())
    }

    suspend fun save(context: Context, state: IncomeSuitesState) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("amazonTag", state.amazonTag)
                put("flipkartId", state.flipkartId)
                put("marketHeadlineAdvice", state.marketHeadlineAdvice)
                put("marketQuotes", JSONArray().apply {
                    state.marketQuotes.take(16).forEach { q ->
                        put(JSONObject().apply {
                            put("symbol", q.symbol)
                            put("name", q.name)
                            put("marketType", q.marketType)
                            put("priceDisplay", q.priceDisplay)
                            put("change24hPct", q.change24hPct)
                            put("rangeSummary", q.rangeSummary)
                            put("signal", q.signal.name)
                            put("aiAdvice", q.aiAdvice)
                            put("sourceLabel", q.sourceLabel)
                            put("isLive", false) // Restored from disk cache
                        })
                    }
                })
                put("digitalProducts", JSONArray().apply {
                    state.digitalProducts.take(25).forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("type", p.type.name)
                            put("title", p.title)
                            put("targetPlatform", p.targetPlatform)
                            put("priceHint", p.priceHint)
                            put("filePath", p.filePath)
                            put("previewText", p.previewText)
                            put("createdAtMs", p.createdAtMs)
                        })
                    }
                })
                put("affiliateCampaigns", JSONArray().apply {
                    state.affiliateCampaigns.take(25).forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("network", c.network)
                            put("productName", c.productName)
                            put("trackingUrl", c.trackingUrl)
                            put("promoCopy", c.promoCopy)
                            put("createdAtMs", c.createdAtMs)
                        })
                    }
                })
                put("podDesigns", JSONArray().apply {
                    state.podDesigns.take(25).forEach { d ->
                        put(JSONObject().apply {
                            put("id", d.id)
                            put("productType", d.productType.name)
                            put("title", d.title)
                            put("platform", d.platform)
                            put("tags", d.tags)
                            put("pngPath", d.pngPath)
                            put("isAiArt", d.isAiArt)
                            put("createdAtMs", d.createdAtMs)
                        })
                    }
                })
                put("freelanceLeads", JSONArray().apply {
                    state.freelanceLeads.take(25).forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("platform", l.platform)
                            put("title", l.title)
                            put("budgetHint", l.budgetHint)
                            put("sourceLabel", l.sourceLabel)
                            put("launchUrl", l.launchUrl)
                            put("generatedProposal", l.generatedProposal)
                            put("isLiveFeed", l.isLiveFeed)
                        })
                    }
                })
                put("stockAudioAssets", JSONArray().apply {
                    state.stockAudioAssets.take(25).forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("kind", a.kind.name)
                            put("title", a.title)
                            put("bpm", a.bpm)
                            put("durationSec", a.durationSec)
                            put("wavPath", a.wavPath)
                            put("tags", a.tags)
                            put("createdAtMs", a.createdAtMs)
                        })
                    }
                })
                put("flippaBundles", JSONArray().apply {
                    state.flippaBundles.take(20).forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id)
                            put("appName", f.appName)
                            put("niche", f.niche)
                            put("valuationHint", f.valuationHint)
                            put("htmlFilePath", f.htmlFilePath)
                            put("listingPitch", f.listingPitch)
                            put("createdAtMs", f.createdAtMs)
                        })
                    }
                })
            }
            val target = File(context.applicationContext.filesDir, FILE_NAME)
            val tmp = File(context.applicationContext.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(root.toString())
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }
    }

    private fun parseQuotes(arr: JSONArray?): List<MarketAssetQuote> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val sym = o.optString("symbol").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val sig = runCatching { MarketSignalType.valueOf(o.optString("signal")) }
                .getOrDefault(MarketSignalType.HOLD_WATCH)
            MarketAssetQuote(
                symbol = sym,
                name = o.optString("name", sym),
                marketType = o.optString("marketType", "CRYPTO"),
                priceDisplay = o.optString("priceDisplay", "--"),
                change24hPct = o.optDouble("change24hPct", 0.0),
                rangeSummary = o.optString("rangeSummary"),
                signal = sig,
                aiAdvice = o.optString("aiAdvice"),
                sourceLabel = o.optString("sourceLabel", "Local Cache"),
                isLive = false
            )
        }
    }

    private fun parseDigitalProducts(arr: JSONArray?): List<DigitalProductItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            DigitalProductItem(
                id = id,
                type = DigitalProductType.fromRaw(o.optString("type")),
                title = o.optString("title"),
                targetPlatform = o.optString("targetPlatform", "Gumroad / Etsy"),
                priceHint = o.optString("priceHint", "₹499"),
                filePath = o.optString("filePath"),
                previewText = o.optString("previewText"),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
            )
        }
    }

    private fun parseAffiliateCampaigns(arr: JSONArray?): List<AffiliateCampaignItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            AffiliateCampaignItem(
                id = id,
                network = o.optString("network", "Amazon"),
                productName = o.optString("productName"),
                trackingUrl = o.optString("trackingUrl"),
                promoCopy = o.optString("promoCopy"),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
            )
        }
    }

    private fun parsePodDesigns(arr: JSONArray?): List<PodDesignItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            PodDesignItem(
                id = id,
                productType = PodProductType.fromRaw(o.optString("productType")),
                title = o.optString("title"),
                platform = o.optString("platform", "Printify / Redbubble"),
                tags = o.optString("tags"),
                pngPath = o.optString("pngPath"),
                isAiArt = o.optBoolean("isAiArt", false),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
            )
        }
    }

    private fun parseFreelanceLeads(arr: JSONArray?): List<FreelanceGigLead> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            FreelanceGigLead(
                id = id,
                platform = o.optString("platform", "Upwork / Fiverr"),
                title = o.optString("title"),
                budgetHint = o.optString("budgetHint"),
                sourceLabel = o.optString("sourceLabel"),
                launchUrl = o.optString("launchUrl", "https://www.upwork.com"),
                generatedProposal = o.optString("generatedProposal"),
                isLiveFeed = o.optBoolean("isLiveFeed", false)
            )
        }
    }

    private fun parseStockAudio(arr: JSONArray?): List<StockAudioAsset> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            StockAudioAsset(
                id = id,
                kind = StockAudioKind.fromRaw(o.optString("kind")),
                title = o.optString("title"),
                bpm = o.optInt("bpm", 112),
                durationSec = o.optInt("durationSec", 12),
                wavPath = o.optString("wavPath"),
                tags = o.optString("tags"),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
            )
        }
    }

    private fun parseFlippaBundles(arr: JSONArray?): List<FlippaProjectBundle> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            FlippaProjectBundle(
                id = id,
                appName = o.optString("appName"),
                niche = o.optString("niche"),
                valuationHint = o.optString("valuationHint"),
                htmlFilePath = o.optString("htmlFilePath"),
                listingPitch = o.optString("listingPitch"),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
            )
        }
    }
}
