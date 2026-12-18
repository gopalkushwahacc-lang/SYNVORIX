package com.aistudio.synvorix.kxmpzq.jarvis

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.aistudio.synvorix.kxmpzq.notifications.SynvorixNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class JarvisServiceStatus(
    val isRunning: Boolean = false,
    val activeTaskTitle: String = "",
    val progressNote: String = "Background Engine Standby"
)

object JarvisServiceBus {
    private val _status = MutableStateFlow(JarvisServiceStatus())
    val status: StateFlow<JarvisServiceStatus> = _status.asStateFlow()

    fun update(isRunning: Boolean, taskTitle: String, progressNote: String) {
        _status.value = JarvisServiceStatus(
            isRunning = isRunning,
            activeTaskTitle = taskTitle,
            progressNote = progressNote
        )
    }
}

class JarvisAutomationService : Service() {

    companion object {
        private const val NOTIFICATION_ID = 7042
        private const val EXTRA_TASK_TITLE = "extra_task_title"
        private const val EXTRA_STATUS_LINE = "extra_status_line"
        private const val ACTION_STOP = "com.aistudio.synvorix.kxmpzq.jarvis.STOP"

        fun startOrUpdate(context: Context, taskTitle: String, statusLine: String) {
            JarvisServiceBus.update(
                isRunning = true,
                taskTitle = taskTitle,
                progressNote = statusLine
            )
            runCatching {
                val intent = Intent(context, JarvisAutomationService::class.java).apply {
                    putExtra(EXTRA_TASK_TITLE, taskTitle)
                    putExtra(EXTRA_STATUS_LINE, statusLine)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stopGracefully(context: Context, finalNote: String = "Background task finished") {
            JarvisServiceBus.update(
                isRunning = false,
                taskTitle = "",
                progressNote = finalNote
            )
            runCatching {
                val intent = Intent(context, JarvisAutomationService::class.java).apply {
                    action = ACTION_STOP
                }
                context.startService(intent)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val statusLine = intent?.getStringExtra(EXTRA_STATUS_LINE)
            ?.takeIf { it.isNotBlank() }
            ?: "Running safe background automation..."

        val notification = SynvorixNotificationHelper.buildJarvisForegroundNotification(
            context = this,
            statusLine = statusLine
        )

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.onFailure {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            runCatching { nm?.notify(NOTIFICATION_ID, notification) }
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }
}
