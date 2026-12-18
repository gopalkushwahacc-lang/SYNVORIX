package com.aistudio.synvorix.kxmpzq.aiworker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.aistudio.synvorix.kxmpzq.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles high-priority push alerts ("SYNVORIX ALERT"), OTP inline replies,
 * payment alerts, and 12:00 AM daily verified earnings reports.
 */
class AIWorkerNotificationHelper(private val context: Context) {
    private val appContext = context.applicationContext

    companion object {
        const val CHANNEL_ID = "alex_ai_worker_alerts"
        private const val CHANNEL_NAME = "SYNVORIX AI Worker Alerts"
        const val ACTION_PROVIDE_OTP = "com.aistudio.synvorix.kxmpzq.aiworker.ACTION_PROVIDE_OTP"
        const val EXTRA_TASK_ID = "extra_worker_task_id"
        const val EXTRA_OTP_INPUT = "extra_worker_otp_input"
        private const val REPORT_NOTIF_ID = 98500
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "High-priority alerts for OTP/Login, verified payments, and daily reports."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Sends a high-priority push notification with a "Provide OTP" action button.
     */
    fun sendOTPAlert(taskId: String, taskName: String) {
        ensureChannel()
        if (!canPostNotifications()) return

        val notificationId = (taskId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteInput = RemoteInput.Builder(EXTRA_OTP_INPUT)
            .setLabel("Enter OTP / Verification Code")
            .build()

        val otpBroadcastIntent = Intent(appContext, AIWorkerOtpActionReceiver::class.java).apply {
            action = ACTION_PROVIDE_OTP
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId + 1,
            otpBroadcastIntent,
            mutableFlag
        )

        val provideOtpAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_dialog_info,
            "Provide OTP",
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()

        val body = "SYNVORIX ALERT: Action required for $taskName. Please provide OTP / Login verification to resume."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("SYNVORIX ALERT: OTP / Login Required")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(provideOtpAction)
            .build()

        postSafely(notificationId, notification)
    }

    /**
     * Sends a notification when real verified payment is confirmed.
     */
    fun sendPaymentAlert(taskId: String, amount: Double) {
        ensureChannel()
        if (!canPostNotifications()) return

        val notificationId = ((taskId.hashCode() + 77) and 0x7FFFFFFF).coerceAtLeast(2001)
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatted = "₹${"%,.2f".format(amount)}"
        val body = "Verified payment of $formatted received for Task #$taskId."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("SYNVORIX PAYMENT VERIFIED: $formatted")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        postSafely(notificationId, notification)
    }

    /**
     * Sends a daily verified earnings report at 12:00 AM.
     */
    fun sendDailyReport(earnings: Double) {
        ensureChannel()
        if (!canPostNotifications()) return

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            REPORT_NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatted = "₹${"%,.2f".format(earnings)}"
        val body = "12:00 AM Daily Report — Total Verified Earnings: $formatted (Honest verified ledger only)."
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_today)
            .setContentTitle("SYNVORIX Midnight Report • $formatted")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        postSafely(REPORT_NOTIF_ID, notification)
    }

    /**
     * Sends a concise status notification when a background worker completes a task,
     * auto-uploads content, or triggers a 5-minute idle Auto-Fix reassignment.
     */
    fun sendNetworkActivityAlert(tagKey: String, title: String, body: String) {
        ensureChannel()
        if (!canPostNotifications()) return

        val notifId = ((tagKey.hashCode() + 333) and 0x7FFFFFFF).coerceAtLeast(3001)
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        postSafely(notifId, notification)
    }

    private fun postSafely(id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(appContext).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore cleanly.
        }
    }
}

/**
 * Receives inline "Provide OTP" reply from notification action and resumes the paused task.
 */
class AIWorkerOtpActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AIWorkerNotificationHelper.ACTION_PROVIDE_OTP) return
        val taskId = intent.getStringExtra(AIWorkerNotificationHelper.EXTRA_TASK_ID) ?: return
        val results = RemoteInput.getResultsFromIntent(intent)
        val otp = results?.getCharSequence(AIWorkerNotificationHelper.EXTRA_OTP_INPUT)?.toString()?.trim().orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = AIWorkerRepository(AIWorkerDatabase.getInstance(context))
                val task = repo.getTaskById(taskId)
                if (task != null) {
                    val note = if (otp.isNotBlank()) {
                        "OTP verified by user (${otp.take(6)}). Resuming task."
                    } else {
                        "Manual OTP approval confirmed by user. Resuming task."
                    }
                    repo.upsertTask(
                        task.copy(
                            status = TaskStatus.ACTIVE,
                            lastStatusNote = note
                        )
                    )
                }
                val notifId = (taskId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
                NotificationManagerCompat.from(context).cancel(notifId)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/**
 * Firebase Cloud Messaging (FCM) listener for remote SYNVORIX Worker alerts.
 */
class AIWorkerFcmService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("AIWorkerFcmService", "FCM token refreshed (len=${token.length})")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val type = data["type"].orEmpty()
        val taskId = data["taskId"] ?: "remote"
        val taskName = data["taskName"] ?: message.notification?.title ?: "Remote Platform Task"
        val helper = AIWorkerNotificationHelper(applicationContext)

        when (type) {
            "payment_alert" -> {
                val amount = data["amount"]?.toDoubleOrNull() ?: 0.0
                if (amount > 0.0) helper.sendPaymentAlert(taskId, amount)
            }
            "daily_report" -> {
                val earnings = data["earnings"]?.toDoubleOrNull() ?: 0.0
                helper.sendDailyReport(earnings)
            }
            else -> {
                helper.sendOTPAlert(taskId, taskName)
            }
        }
    }
}
