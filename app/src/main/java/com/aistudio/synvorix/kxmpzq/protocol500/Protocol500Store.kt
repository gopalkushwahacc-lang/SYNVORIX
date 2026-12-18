package com.aistudio.synvorix.kxmpzq.protocol500

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

internal class Protocol500Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "alex_protocol_500_store",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_SWARM_ENABLED = "swarm_enabled"
        private const val KEY_CYCLE_COUNT = "swarm_cycle_count"
        private const val KEY_API_CREDS = "api_credentials_json"
        private const val KEY_APPROVED_TASKS = "approved_tasks_json"
        private const val KEY_VERIFIED_EARNINGS = "verified_earnings_json"
        private const val KEY_LAST_REPORT_DATE = "last_daily_report_date"
        private const val KEY_DAILY_REPORTS = "daily_reports_json"
        private const val KEY_NOTIFIED_KEYS = "notified_task_ids_json"
    }

    fun isSwarmEnabled(): Boolean = prefs.getBoolean(KEY_SWARM_ENABLED, true)

    fun setSwarmEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SWARM_ENABLED, enabled).apply()
    }

    fun getCycleCount(): Long = prefs.getLong(KEY_CYCLE_COUNT, 0L)

    fun setCycleCount(count: Long) {
        prefs.edit().putLong(KEY_CYCLE_COUNT, count).apply()
    }

    fun getApiCredentials(): Map<String, String> {
        val raw = prefs.getString(KEY_API_CREDS, "{}") ?: "{}"
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val v = obj.optString(key, "").trim()
                    if (v.isNotBlank()) put(key, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveApiCredential(key: String, value: String) {
        val current = getApiCredentials().toMutableMap()
        val cleanVal = value.trim()
        if (cleanVal.isBlank()) {
            current.remove(key)
        } else {
            current[key] = cleanVal
        }
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_API_CREDS, obj.toString()).apply()
    }

    fun getApprovedTasks(): Set<Int> {
        val raw = prefs.getString(KEY_APPROVED_TASKS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    add(arr.optInt(i))
                }
            }
        }.getOrDefault(emptySet())
    }

    fun approveTask(taskId: Int) {
        val current = getApprovedTasks().toMutableSet()
        current.add(taskId)
        val arr = JSONArray()
        current.forEach { arr.put(it) }
        prefs.edit().putString(KEY_APPROVED_TASKS, arr.toString()).apply()
    }

    fun revokeTaskApproval(taskId: Int) {
        val current = getApprovedTasks().toMutableSet()
        current.remove(taskId)
        val arr = JSONArray()
        current.forEach { arr.put(it) }
        prefs.edit().putString(KEY_APPROVED_TASKS, arr.toString()).apply()
    }

    fun getVerifiedEarningsMap(): Map<Int, Double> {
        val raw = prefs.getString(KEY_VERIFIED_EARNINGS, "{}") ?: "{}"
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    val id = k.toIntOrNull()
                    if (id != null) {
                        val amt = obj.optDouble(k, 0.0)
                        if (amt > 0.0) put(id, amt)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun addVerifiedEarning(taskId: Int, amountInr: Double) {
        if (amountInr <= 0.0) return
        val current = getVerifiedEarningsMap().toMutableMap()
        current[taskId] = (current[taskId] ?: 0.0) + amountInr
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k.toString(), v) }
        prefs.edit().putString(KEY_VERIFIED_EARNINGS, obj.toString()).apply()
    }

    fun getLastReportDate(): String = prefs.getString(KEY_LAST_REPORT_DATE, "") ?: ""

    fun saveDailyReport(report: DailyVerifiedReport) {
        val list = getDailyReports().toMutableList()
        if (list.none { it.dateKey == report.dateKey }) {
            list.add(0, report)
        }
        val arr = JSONArray()
        list.take(30).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("dateKey", r.dateKey)
                    put("generatedAtMillis", r.generatedAtMillis)
                    put("totalFeatures", r.totalFeatures)
                    put("activeCount", r.activeCount)
                    put("pendingApiCount", r.pendingApiCount)
                    put("pendingLoginCount", r.pendingLoginCount)
                    put("pendingApprovalCount", r.pendingApprovalCount)
                    put("verifiedEarningsInr", r.verifiedEarningsInr)
                    put("summaryMessage", r.summaryMessage)
                }
            )
        }
        prefs.edit()
            .putString(KEY_LAST_REPORT_DATE, report.dateKey)
            .putString(KEY_DAILY_REPORTS, arr.toString())
            .apply()
    }

    fun getDailyReports(): List<DailyVerifiedReport> {
        val raw = prefs.getString(KEY_DAILY_REPORTS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                DailyVerifiedReport(
                    dateKey = obj.optString("dateKey", ""),
                    generatedAtMillis = obj.optLong("generatedAtMillis", 0L),
                    totalFeatures = obj.optInt("totalFeatures", 500),
                    activeCount = obj.optInt("activeCount", 0),
                    pendingApiCount = obj.optInt("pendingApiCount", 0),
                    pendingLoginCount = obj.optInt("pendingLoginCount", 0),
                    pendingApprovalCount = obj.optInt("pendingApprovalCount", 0),
                    verifiedEarningsInr = obj.optDouble("verifiedEarningsInr", 0.0),
                    summaryMessage = obj.optString("summaryMessage", "")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun getNotifiedTaskIds(): Set<Int> {
        val raw = prefs.getString(KEY_NOTIFIED_KEYS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) add(arr.optInt(i))
            }
        }.getOrDefault(emptySet())
    }

    fun markTaskNotified(taskId: Int) {
        val current = getNotifiedTaskIds().toMutableSet()
        if (current.add(taskId)) {
            val arr = JSONArray()
            current.forEach { arr.put(it) }
            prefs.edit().putString(KEY_NOTIFIED_KEYS, arr.toString()).apply()
        }
    }
}
