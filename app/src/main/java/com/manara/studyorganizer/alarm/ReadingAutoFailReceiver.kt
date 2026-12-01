package com.manara.studyorganizer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.NotificationLogEntry
import com.manara.studyorganizer.data.ReadingDailyLog
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.utils.AppLocale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ReadingAutoFailReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val locCtx = AppLocale.localizedContext(context)
        val planId = intent.getStringExtra("plan_id") ?: return
        val bookName = intent.getStringExtra("book_name") ?: return
        val requiredPages = intent.getIntExtra("required_pages", 1)
        val dateStr = intent.getStringExtra("date_str")
            ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val db = StudyDatabaseHelper(context)
        val eventKey = "reading_autofail_${planId}_$dateStr"
        if (!db.markTriggeredIfNew(eventKey)) return

        if (!db.hasReadingLogForDate(planId, dateStr)) {
            db.upsertReadingDailyLog(
                ReadingDailyLog(
                    id = "${planId}_$dateStr",
                    planId = planId,
                    bookName = bookName,
                    dateStr = dateStr,
                    status = "غير منجز",
                    newPagesCount = 0,
                    duplicateCount = 0,
                    unreadableCount = 0,
                    requiredPages = requiredPages,
                    timestampMs = System.currentTimeMillis()
                )
            )
            db.logNotification(
                NotificationLogEntry(
                    eventKey = eventKey,
                    title = locCtx.getString(R.string.notif_title_read_autofail, bookName),
                    targetTab = "books_log",
                    soundPath = "",
                    status = "غير منجز تلقائياً",
                    reason = locCtx.getString(R.string.notif_reason_read_autofail),
                    timestampMs = System.currentTimeMillis()
                )
            )
        }
    }
}
