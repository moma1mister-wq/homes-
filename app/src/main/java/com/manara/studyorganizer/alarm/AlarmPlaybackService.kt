package com.manara.studyorganizer.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.manara.studyorganizer.MainActivity
import com.manara.studyorganizer.R
import com.manara.studyorganizer.audio.NativeAudioPlayer
import com.manara.studyorganizer.utils.AppLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class ActiveAlarmUi(
    val title: String,
    val targetTab: String,
    val soundPath: String,
    val subjectTitle: String? = null,
    val planId: String? = null
)

object AppForegroundState {
    @Volatile
    var isInForeground: Boolean = false

    private val _pendingVerifyPlanId = MutableStateFlow<String?>(null)
    val pendingVerifyPlanId: StateFlow<String?> = _pendingVerifyPlanId

    fun triggerInAppVerify(planId: String) {
        _pendingVerifyPlanId.value = planId
    }

    fun consumeInAppVerify() {
        _pendingVerifyPlanId.value = null
    }
}

object AlarmStateHolder {
    private val _activeAlarm = MutableStateFlow<ActiveAlarmUi?>(null)
    val activeAlarm: StateFlow<ActiveAlarmUi?> = _activeAlarm

    fun setActive(alarm: ActiveAlarmUi?) {
        _activeAlarm.value = alarm
    }
}

class AlarmPlaybackService : Service() {
    companion object {
        const val CHANNEL_ID = "study_exact_alarms_silent"
        const val NOTIF_ID = 2026
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_TARGET_TAB = "extra_target_tab"
        const val EXTRA_SOUND_PATH = "extra_sound_path"
        const val EXTRA_SUBJECT = "extra_subject"
        const val EXTRA_PLAN_ID = "extra_plan_id"
        const val ACTION_STOP = "com.manara.studyorganizer.STOP_ALARM_SERVICE"
    }

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAlarmAndSelf()
            return START_NOT_STICKY
        }

        val locCtx = AppLocale.localizedContext(this)
        val title = intent?.getStringExtra(EXTRA_TITLE)?.trim().orEmpty().ifEmpty { locCtx.getString(R.string.notif_default_title) }
        val targetTab = intent?.getStringExtra(EXTRA_TARGET_TAB) ?: "home"
        val soundPath = intent?.getStringExtra(EXTRA_SOUND_PATH).orEmpty()
        val subject = intent?.getStringExtra(EXTRA_SUBJECT)
        val planId = intent?.getStringExtra(EXTRA_PLAN_ID)

        acquireWakeLock()
        ensureChannel()

        val openIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("from_alarm_stop", true)
            putExtra("target_tab", targetTab)
            if (subject != null) putExtra("subject_title", subject)
            if (planId != null) putExtra("plan_id", planId)
        }
        val openPi = PendingIntent.getActivity(
            this, 10, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmStopReceiver::class.java)
        val stopPi = PendingIntent.getBroadcast(
            this, 11, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = buildNotification(title, openPi, stopPi)
        startForeground(NOTIF_ID, notif)

        AlarmStateHolder.setActive(ActiveAlarmUi(title, targetTab, soundPath, subject, planId))
        NativeAudioPlayer.play(this, soundPath, loop = true, asAlarm = true)
        startVibration()

        return START_NOT_STICKY
    }

    private fun buildNotification(title: String, openPi: PendingIntent, stopPi: PendingIntent): Notification {
        val locCtx = AppLocale.localizedContext(this)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.drawable.ic_notification_stat)
            .setLargeIcon(BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher))
            .setContentTitle(title)
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .setFullScreenIntent(openPi, true)
            .addAction(Notification.Action.Builder(null, locCtx.getString(R.string.action_stop), stopPi).build())
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val locCtx = AppLocale.localizedContext(this)
            val nm = getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(
                CHANNEL_ID,
                locCtx.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm?.createNotificationChannel(ch)
        }
    }

    private fun startVibration() {
        val pattern = longArrayOf(0, 500, 300, 500, 300)
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopVibration() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.cancel()
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "StudyOrganizer:AlarmWake").apply {
                acquire(2 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopAlarmAndSelf() {
        NativeAudioPlayer.stop()
        stopVibration()
        AlarmStateHolder.setActive(null)
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        NativeAudioPlayer.stop()
        stopVibration()
        super.onDestroy()
    }
}
