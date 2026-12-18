package com.aistudio.synvorix.kxmpzq.aiworker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aistudio.synvorix.kxmpzq.health.DiagnosticLogStore
import com.aistudio.synvorix.kxmpzq.health.DiagnosticSeverity
import com.aistudio.synvorix.kxmpzq.security.VaultCrypto

/**
 * Re-schedules autonomous 24/7 AI Worker sync, hourly YouTube OAuth refresh,
 * and checks pending retries after device reboot or app package update.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            VaultCrypto.init(context)
            AIWorkerEngine.schedule24x7Worker(context)
            AIWorkerEngine.runImmediateBackgroundPass(context)
            DiagnosticLogStore.record(
                context = context,
                module = "BootPersistence",
                severity = DiagnosticSeverity.INFO,
                titleHi = "ऑटो-सिंक रीस्टार्ट हुआ ($action)",
                detailHi = "फोन रीबूट या ऐप अपडेट के बाद 24/7 AI वर्कर्स व YouTube टोकन रीफ्रेश शेड्यूल किए गए।",
                recoveryAction = "WorkManager Re-Scheduled"
            )
        }
    }
}
