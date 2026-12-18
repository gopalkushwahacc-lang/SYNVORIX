package com.aistudio.synvorix.kxmpzq.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class SeoUploadReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TRACK_TITLE).orEmpty().ifBlank { "SYNVORIX Music Video" }
        val timeLabel = intent.getStringExtra(EXTRA_TIME_LABEL).orEmpty().ifBlank { "Best Upload Time" }
        SynvorixNotificationHelper.notifyBestTimeReached(context, title, timeLabel)
    }

    companion object {
        const val EXTRA_TRACK_TITLE = "extra_track_title"
        const val EXTRA_TIME_LABEL = "extra_time_label"
    }
}
