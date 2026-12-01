package com.manara.studyorganizer.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.NotificationLogEntry
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.utils.AppLocale

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val locCtx = AppLocale.localizedContext(context)
        val eventKey = intent.getStringExtra("event_key") ?: return
        val title = intent.getStringExtra("title")?.trim().orEmpty().ifEmpty { return }
        val targetTab = intent.getStringExtra("target_tab") ?: "home"
        val soundPath = intent.getStringExtra("sound_path").orEmpty()
        val subject = intent.getStringExtra("subject")
        val planId = intent.getStringExtra("plan_id")
        val reason = intent.getStringExtra("reason") ?: locCtx.getString(R.string.notif_default_reason)

        val db = StudyDatabaseHelper(context)
        if (eventKey.startsWith("exercise_missed_")) {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            if (db.hasExerciseWorkoutToday(today)) return
        }
        val isFirstTrigger = db.markTriggeredIfNew(eventKey)
        if (!isFirstTrigger) {
            db.logNotification(
                NotificationLogEntry(
                    eventKey = eventKey,
                    title = title,
                    targetTab = targetTab,
                    soundPath = soundPath,
                    status = "منع التكرار",
                    reason = locCtx.getString(R.string.log_reason_dup_blocked),
                    timestampMs = System.currentTimeMillis()
                )
            )
            return
        }

        // Requirement [2]: If user is inside the app when Reading Verification fires,
        // open upload screen directly without firing a notification.
        if (targetTab == "reading_verify" && AppForegroundState.isInForeground && !planId.isNullOrBlank()) {
            db.logNotification(
                NotificationLogEntry(
                    eventKey = eventKey,
                    title = title,
                    targetTab = targetTab,
                    soundPath = "",
                    status = "فتح مباشر داخل التطبيق",
                    reason = locCtx.getString(R.string.log_reason_opened_in_app),
                    timestampMs = System.currentTimeMillis()
                )
            )
            AppForegroundState.triggerInAppVerify(planId)
            AlarmScheduler.rescheduleAllAsync(context.applicationContext)
            return
        }

        db.logNotification(
            NotificationLogEntry(
                eventKey = eventKey,
                title = title,
                targetTab = targetTab,
                soundPath = soundPath,
                status = "انطلق",
                reason = reason,
                timestampMs = System.currentTimeMillis()
            )
        )

        val svc = Intent(context, AlarmPlaybackService::class.java).apply {
            putExtra(AlarmPlaybackService.EXTRA_TITLE, title)
            putExtra(AlarmPlaybackService.EXTRA_TARGET_TAB, targetTab)
            putExtra(AlarmPlaybackService.EXTRA_SOUND_PATH, soundPath)
            if (subject != null) putExtra(AlarmPlaybackService.EXTRA_SUBJECT, subject)
            if (planId != null) putExtra(AlarmPlaybackService.EXTRA_PLAN_ID, planId)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(svc)
        } else {
            context.startService(svc)
        }

        AlarmScheduler.rescheduleAllAsync(context.applicationContext)
    }
}
