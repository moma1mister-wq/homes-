package com.manara.studyorganizer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.manara.studyorganizer.data.NotificationLogEntry
import com.manara.studyorganizer.data.StudyDatabaseHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AthkarWindowEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sessionKey = intent.getStringExtra("session_key") ?: return
        val titleAr = intent.getStringExtra("title_ar") ?: return
        val totalItems = intent.getIntExtra("total_items", 1)
        val dateStr = intent.getStringExtra("date_str")
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val db = StudyDatabaseHelper(context)
        val eventKey = "athkar_window_end_${sessionKey}_$dateStr"
        if (!db.markTriggeredIfNew(eventKey)) return

        val markedMissed = db.markAthkarMissedIfIncomplete(sessionKey, dateStr, titleAr, totalItems)
        if (markedMissed) {
            db.logNotification(
                NotificationLogEntry(
                    eventKey = eventKey,
                    title = titleAr,
                    targetTab = "athkar_session",
                    soundPath = "",
                    status = "غير منجز تلقائياً",
                    reason = "انتهى الوقت المحدد قبل إتمام الجلسة",
                    timestampMs = System.currentTimeMillis()
                )
            )
        }
    }
}
