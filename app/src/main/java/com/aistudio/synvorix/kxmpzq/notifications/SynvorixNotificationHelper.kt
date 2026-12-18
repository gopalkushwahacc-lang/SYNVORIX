package com.aistudio.synvorix.kxmpzq.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aistudio.synvorix.kxmpzq.MainActivity

object SynvorixNotificationHelper {
    internal const val CHANNEL_ID = "synvorix_music_upload_channel"
    private const val CHANNEL_NAME = "SYNVORIX Music & YouTube"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifications for saved music videos and YouTube upload status."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifySavedNeedsKey(context: Context, trackTitle: String, modeLabel: String) {
        postNotification(
            context = context,
            notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
            title = "अपलोड के लिए Key डालें",
            body = "$trackTitle ($modeLabel) फोन में सेव हो गया है। सीधे YouTube अपलोड के लिए Vault → YouTube Connect में Key/Token जोड़ें।"
        )
    }

    fun notifyUploadSuccess(context: Context, trackTitle: String, modeLabel: String, youtubeUrl: String) {
        postNotification(
            context = context,
            notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
            title = "YouTube अपलोड पूरा हुआ!",
            body = "$trackTitle ($modeLabel) सफलतापूर्वक YouTube पर अपलोड हो गया: $youtubeUrl"
        )
    }

    fun notifyBestTimeReached(context: Context, trackTitle: String, timeLabel: String) {
        postNotification(
            context = context,
            notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
            title = "बेस्ट अपलोड टाइम आ गया! ($timeLabel)",
            body = "'$trackTitle' को YouTube पर पब्लिश करने का सबसे अच्छा समय हो गया है। अपलोड करने के लिए खोलें (या Vault में Key डालें)।"
        )
    }


    fun notifyJarvisAlert(
        context: Context,
        title: String,
        body: String,
        isStuckOrBlocked: Boolean
    ) {
        val prefix = if (isStuckOrBlocked) "⚠️ JARVIS Alert: " else "⚡ JARVIS Ready: "
        postNotification(
            context = context,
            notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
            title = "$prefix$title".take(80),
            body = body.take(260)
        )
    }

    fun buildJarvisForegroundNotification(
        context: Context,
        statusLine: String
    ): android.app.Notification {
        ensureChannel(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            901,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("JARVIS Safe Automation Active")
            .setContentText(statusLine)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun scheduleBestTimeReminder(
        context: Context,
        requestCodeSeed: String,
        triggerAtMillis: Long,
        trackTitle: String,
        timeLabel: String
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        val intent = Intent(context, SeoUploadReminderReceiver::class.java).apply {
            putExtra(SeoUploadReminderReceiver.EXTRA_TRACK_TITLE, trackTitle)
            putExtra(SeoUploadReminderReceiver.EXTRA_TIME_LABEL, timeLabel)
        }
        val reqCode = (requestCodeSeed.hashCode() and 0x7FFFFFFF)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 15_000L)
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                android.app.AlarmManager.RTC_WAKEUP,
                safeTrigger,
                pendingIntent
            )
        }
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, 0, launchIntent, pendingFlags)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore cleanly.
        }
    }
}
