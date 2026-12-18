package com.aistudio.synvorix.kxmpzq.health

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DiagnosticSeverity(val badge: String) {
    INFO("INFO"),
    WARN("WARN"),
    ERROR("ERROR"),
    RECOVERED("HEALED")
}

data class DiagnosticEvent(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val module: String,
    val severity: DiagnosticSeverity,
    val httpCode: Int? = null,
    val titleHi: String,
    val detailHi: String,
    val recoveryAction: String = ""
)

object DiagnosticLogStore {
    private const val PREF_NAME = "synvorix_diagnostic_logs_v1"
    private const val KEY_EVENTS_JSON = "events_json"
    private const val MAX_EVENTS = 50

    private val lock = Any()
    private var loadedFromPrefs = false
    private val _events = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val events: StateFlow<List<DiagnosticEvent>> = _events.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loadedFromPrefs) return
        synchronized(lock) {
            if (loadedFromPrefs) return
            val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_EVENTS_JSON, null).orEmpty()
            _events.value = parseJson(raw)
            loadedFromPrefs = true
        }
    }

    fun record(
        context: Context,
        module: String,
        severity: DiagnosticSeverity,
        httpCode: Int? = null,
        titleHi: String,
        detailHi: String,
        recoveryAction: String = ""
    ) {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val entry = DiagnosticEvent(
            module = module.trim().ifBlank { "SYNVORIX" },
            severity = severity,
            httpCode = httpCode,
            titleHi = titleHi.trim().take(120),
            detailHi = detailHi.trim().take(360),
            recoveryAction = recoveryAction.trim().take(180)
        )
        synchronized(lock) {
            val updated = (listOf(entry) + _events.value).take(MAX_EVENTS)
            _events.value = updated
            appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_EVENTS_JSON, toJson(updated))
                .apply()
        }
    }

    fun clear(context: Context) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            _events.value = emptyList()
            loadedFromPrefs = true
            appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_EVENTS_JSON)
                .apply()
        }
    }

    fun classifyHttpErrorHi(code: Int?, rawMessage: String = ""): String {
        return when (code) {
            401 -> "Authentication (401): Token या API Key अमान्य/एक्सपायर है — Vault में जांचें।"
            403 -> "Permission Denied (403): आवश्यक YouTube/API अनुमति (youtube.upload scope) नहीं मिली।"
            404 -> "Endpoint Not Found (404): बाहरी प्लेटफॉर्म API एंडपॉइंट उपलब्ध नहीं है; लोकल ड्राफ़्ट/WebView मोड का उपयोग करें।"
            429 -> "Rate Limit (429): अधिक अनुरोध के कारण अस्थायी रोक — ऑटो-बैकऑफ़ सक्रिय।"
            in 500..599 -> "Server Busy ($code): बाहरी सर्वर अस्थायी रूप से व्यस्त है — ऑटो-रीट्राई कतार में।"
            else -> rawMessage.ifBlank { "नेटवर्क या कॉन्फ़िगरेशन त्रुटि।" }
        }
    }

    private fun parseJson(raw: String): List<DiagnosticEvent> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sev = runCatching {
                        DiagnosticSeverity.valueOf(obj.optString("severity", "INFO"))
                    }.getOrDefault(DiagnosticSeverity.INFO)
                    val codeVal = if (obj.has("httpCode") && !obj.isNull("httpCode")) {
                        obj.optInt("httpCode")
                    } else null
                    add(
                        DiagnosticEvent(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                            module = obj.optString("module", "SYNVORIX"),
                            severity = sev,
                            httpCode = codeVal,
                            titleHi = obj.optString("titleHi"),
                            detailHi = obj.optString("detailHi"),
                            recoveryAction = obj.optString("recoveryAction")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun toJson(items: List<DiagnosticEvent>): String {
        val arr = JSONArray()
        items.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("timestampMillis", ev.timestampMillis)
                    put("module", ev.module)
                    put("severity", ev.severity.name)
                    if (ev.httpCode != null) put("httpCode", ev.httpCode)
                    put("titleHi", ev.titleHi)
                    put("detailHi", ev.detailHi)
                    put("recoveryAction", ev.recoveryAction)
                }
            )
        }
        return arr.toString()
    }
}
