package com.aistudio.synvorix.kxmpzq.protocol500

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aistudio.synvorix.kxmpzq.MainActivity
import com.aistudio.synvorix.kxmpzq.util.AlexDeepLinkBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object Protocol500NotificationHelper {
    private const val CHANNEL_ID = "alex_protocol_500_alerts"
    private const val CHANNEL_NAME = "SYNVORIX 500-Protocol Alerts"
    const val ACTION_APPROVE_SWARM_TASK = "com.aistudio.synvorix.kxmpzq.protocol500.ACTION_APPROVE_SWARM_TASK"
    const val EXTRA_SWARM_TASK_ID = "extra_swarm_task_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority alerts when SYNVORIX tasks require an API Key, Login, OTP, or user approval."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun sendHumanActionAlert(
        context: Context,
        taskId: Int,
        taskName: String,
        actionRequiredLabel: String
    ) {
        val message = "SYNVORIX ALERT: Action required for $taskName. Please provide $actionRequiredLabel or tap Approve Now."
        val notifId = 5000 + (taskId % 500)

        val approveIntent = Intent(context, Protocol500AlertActionReceiver::class.java).apply {
            action = ACTION_APPROVE_SWARM_TASK
            putExtra(EXTRA_SWARM_TASK_ID, taskId)
        }
        val approvePending = PendingIntent.getBroadcast(
            context,
            notifId + 10_000,
            approveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val approveAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_input_add,
            "Approve Now",
            approvePending
        ).build()

        val tapIntent = buildDeepLinkIntent(
            context = context,
            navTab = 0,
            homeMode = 1,
            ccTab = 4 // Notification History
        )
        postHighPriorityNotification(
            context = context,
            notificationId = notifId,
            title = "SYNVORIX ALERT: Action Required (#$taskId)",
            body = message,
            launchIntent = tapIntent,
            action = approveAction
        )
    }

    fun sendPreActionAlert(
        context: Context,
        taskId: Int,
        taskName: String,
        actionSummary: String
    ) {
        val notifId = 5500 + (taskId % 400)
        val approveIntent = Intent(context, Protocol500AlertActionReceiver::class.java).apply {
            action = ACTION_APPROVE_SWARM_TASK
            putExtra(EXTRA_SWARM_TASK_ID, taskId)
        }
        val approvePending = PendingIntent.getBroadcast(
            context,
            notifId + 20_000,
            approveIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val approveAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_media_play,
            "Approve & Run",
            approvePending
        ).build()

        val tapIntent = buildDeepLinkIntent(
            context = context,
            navTab = 0,
            homeMode = 1,
            ccTab = 4
        )
        postHighPriorityNotification(
            context = context,
            notificationId = notifId,
            title = "SYNVORIX ALERT (Pre-Action): $taskName",
            body = "AI kaam shuru karne ke liye approval chahiye: $actionSummary",
            launchIntent = tapIntent,
            action = approveAction
        )
    }

    fun sendApiKeyRequiredAlert(
        context: Context,
        taskId: Int,
        taskName: String,
        apiOptionId: String? = null
    ) {
        val message = "SYNVORIX ALERT: API Key required for $taskName. Tap to add key directly in Tab 2."
        val notifId = 5000 + (taskId % 500)
        val tapIntent = buildDeepLinkIntent(
            context = context,
            navTab = 0,
            homeMode = 1,
            ccTab = 1, // API Key Manager
            ccApiOptionId = apiOptionId.orEmpty()
        )
        val tapPending = PendingIntent.getActivity(
            context,
            notifId + 30_000,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val fixKeyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_manage,
            "Add API Key",
            tapPending
        ).build()

        postHighPriorityNotification(
            context = context,
            notificationId = notifId,
            title = "SYNVORIX ALERT: API Key Required (#$taskId)",
            body = message,
            launchIntent = tapIntent,
            action = fixKeyAction
        )
    }

    fun sendPaymentReceivedAlert(
        context: Context,
        title: String,
        platform: String,
        amountInr: Double
    ) {
        val formatted = "₹${"%,.2f".format(amountInr)}"
        val notifId = (6100 + (title.hashCode() and 0xFF))
        val tapIntent = buildDeepLinkIntent(
            context = context,
            navTab = 0,
            homeMode = 1,
            ccTab = 6 // Payout Tracker & QR
        )
        postHighPriorityNotification(
            context = context,
            notificationId = notifId,
            title = "SYNVORIX PAYMENT RECEIVED: $formatted",
            body = "$platform par '$title' ka payment verify aur bank ledger me credit ho gaya hai.",
            launchIntent = tapIntent
        )
    }

    fun sendDailyMidnightReport(
        context: Context,
        report: DailyVerifiedReport
    ) {
        val tapIntent = buildDeepLinkIntent(
            context = context,
            navTab = 0,
            homeMode = 1,
            ccTab = 3 // Daily Report
        )
        postHighPriorityNotification(
            context = context,
            notificationId = 5999,
            title = "SYNVORIX Daily 12:00 AM Report (${report.dateKey})",
            body = report.summaryMessage,
            launchIntent = tapIntent
        )
    }

    private fun buildDeepLinkIntent(
        context: Context,
        navTab: Int,
        homeMode: Int,
        ccTab: Int,
        ccApiOptionId: String = "",
        earnSection: Int = -1
    ): Intent {
        return Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlexDeepLinkBus.EXTRA_NAV_TAB, navTab)
            putExtra(AlexDeepLinkBus.EXTRA_HOME_MODE, homeMode)
            putExtra(AlexDeepLinkBus.EXTRA_CC_TAB, ccTab)
            if (ccApiOptionId.isNotBlank()) {
                putExtra(AlexDeepLinkBus.EXTRA_CC_API_OPTION_ID, ccApiOptionId)
            }
            if (earnSection >= 0) {
                putExtra(AlexDeepLinkBus.EXTRA_EARN_SECTION, earnSection)
            }
        }
    }

    private fun postHighPriorityNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        launchIntent: Intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        action: NotificationCompat.Action? = null
    ) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (action != null) {
            builder.addAction(action)
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Ignored cleanly if permission revoked
        }
    }
}

/**
 * Handles 1-tap "Approve Now" directly from ALEX ALERT push notifications.
 */
class Protocol500AlertActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Protocol500NotificationHelper.ACTION_APPROVE_SWARM_TASK) return
        val taskId = intent.getIntExtra(Protocol500NotificationHelper.EXTRA_SWARM_TASK_ID, -1)
        if (taskId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Protocol500SwarmEngine.getInstance(context).approveHumanTask(taskId)
                NotificationManagerCompat.from(context).cancel(5000 + (taskId % 500))
                NotificationManagerCompat.from(context).cancel(5500 + (taskId % 400))
            } finally {
                pendingResult.finish()
            }
        }
    }
}
