package com.aistudio.synvorix.kxmpzq.hunter

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PersistedHunterData(
    val is24x7Active: Boolean = false,
    val cyclesCompleted: Int = 0,
    val lastResearchSummary: String = "",
    val nextMoneyAdvice: String = "",
    val platformIdeas: Map<String, String> = emptyMap(),
    val orders: List<ClientOrderRecord> = emptyList()
)

object MoneyHunterStore {
    private const val FILE_NAME = "alex_money_hunter_store.json"

    suspend fun load(context: Context): PersistedHunterData = withContext(Dispatchers.IO) {
        val file = File(context.applicationContext.filesDir, FILE_NAME)
        if (!file.exists()) return@withContext PersistedHunterData()
        runCatching {
            val root = JSONObject(file.readText())
            val ideasMap = mutableMapOf<String, String>()
            val ideasObj = root.optJSONObject("platformIdeas")
            if (ideasObj != null) {
                val keys = ideasObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    ideasMap[k] = ideasObj.optString(k)
                }
            }
            val ordersArr = root.optJSONArray("orders") ?: JSONArray()
            val orders = (0 until ordersArr.length()).mapNotNull { i ->
                val o = ordersArr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ClientOrderRecord(
                    id = id,
                    platform = MoneyPlatform.fromRaw(o.optString("platform")),
                    clientName = o.optString("clientName", "Client"),
                    demandBrief = o.optString("demandBrief"),
                    quotedInr = o.optDouble("quotedInr", 1500.0),
                    status = ClientOrderStatus.fromRaw(o.optString("status")),
                    aiDeliverableText = o.optString("aiDeliverableText"),
                    deliveryReplyText = o.optString("deliveryReplyText"),
                    createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
                    updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                )
            }
            PersistedHunterData(
                is24x7Active = root.optBoolean("is24x7Active", false),
                cyclesCompleted = root.optInt("cyclesCompleted", 0),
                lastResearchSummary = root.optString("lastResearchSummary"),
                nextMoneyAdvice = root.optString("nextMoneyAdvice"),
                platformIdeas = ideasMap,
                orders = orders
            )
        }.getOrDefault(PersistedHunterData())
    }

    suspend fun save(context: Context, data: PersistedHunterData) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("is24x7Active", data.is24x7Active)
                put("cyclesCompleted", data.cyclesCompleted)
                put("lastResearchSummary", data.lastResearchSummary)
                put("nextMoneyAdvice", data.nextMoneyAdvice)
                put(
                    "platformIdeas",
                    JSONObject().apply {
                        data.platformIdeas.forEach { (k, v) -> put(k, v) }
                    }
                )
                put(
                    "orders",
                    JSONArray().apply {
                        data.orders.take(40).forEach { ord ->
                            put(
                                JSONObject().apply {
                                    put("id", ord.id)
                                    put("platform", ord.platform.name)
                                    put("clientName", ord.clientName)
                                    put("demandBrief", ord.demandBrief)
                                    put("quotedInr", ord.quotedInr)
                                    put("status", ord.status.name)
                                    put("aiDeliverableText", ord.aiDeliverableText)
                                    put("deliveryReplyText", ord.deliveryReplyText)
                                    put("createdAtMs", ord.createdAtMs)
                                    put("updatedAtMs", ord.updatedAtMs)
                                }
                            )
                        }
                    }
                )
            }
            val target = File(context.applicationContext.filesDir, FILE_NAME)
            val tmp = File(context.applicationContext.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(root.toString())
            if (target.exists()) target.delete()
            tmp.renameTo(target)
        }
    }
}
