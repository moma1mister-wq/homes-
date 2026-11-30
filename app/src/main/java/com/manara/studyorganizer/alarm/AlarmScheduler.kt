package com.manara.studyorganizer.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.manara.studyorganizer.audio.RingtoneRepository
import com.manara.studyorganizer.data.LocalPrefs
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.prayer.EgyptianPrayerEngine
import com.manara.studyorganizer.prayer.PrayerAdjustment
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object AlarmScheduler {
    private fun dayToCalendarWeek(dayArabic: String): Int {
        return when (dayArabic) {
            "السبت" -> Calendar.SATURDAY
            "الأحد" -> Calendar.SUNDAY
            "الاثنين" -> Calendar.MONDAY
            "الثلاثاء" -> Calendar.TUESDAY
            "الأربعاء" -> Calendar.WEDNESDAY
            "الخميس" -> Calendar.THURSDAY
            else -> Calendar.FRIDAY
        }
    }

    private fun calendarWeekToArabic(dow: Int): String {
        return when (dow) {
            Calendar.SATURDAY -> "السبت"
            Calendar.SUNDAY -> "الأحد"
            Calendar.MONDAY -> "الاثنين"
            Calendar.TUESDAY -> "الثلاثاء"
            Calendar.WEDNESDAY -> "الأربعاء"
            Calendar.THURSDAY -> "الخميس"
            else -> "الجمعة"
        }
    }

    fun rescheduleAll(context: Context) {
        val appCtx = context.applicationContext
        val db = StudyDatabaseHelper(appCtx)
        val prefs = LocalPrefs(appCtx)
        val profile = prefs.loadProfile()
        val now = Calendar.getInstance()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        // 1. Schedule 5 Daily Prayers
        val lat = db.getSectionSetting("prayers", "lat", "30.0444").toDoubleOrNull() ?: 30.0444
        val lng = db.getSectionSetting("prayers", "lng", "31.2357").toDoubleOrNull() ?: 31.2357
        val adj = PrayerAdjustment(
            fajr = db.getSectionSetting("prayers", "adj_fajr", "0").toIntOrNull() ?: 0,
            sunrise = db.getSectionSetting("prayers", "adj_sunrise", "0").toIntOrNull() ?: 0,
            dhuhr = db.getSectionSetting("prayers", "adj_dhuhr", "0").toIntOrNull() ?: 0,
            asr = db.getSectionSetting("prayers", "adj_asr", "0").toIntOrNull() ?: 0,
            maghrib = db.getSectionSetting("prayers", "adj_maghrib", "0").toIntOrNull() ?: 0,
            isha = db.getSectionSetting("prayers", "adj_isha", "0").toIntOrNull() ?: 0
        )
        val prayerTimes = EgyptianPrayerEngine.calculate(now, lat, lng, adj)
        val prayerSound = RingtoneRepository.getSoundForSection(appCtx, db, "prayers")

        prayerTimes.slots.forEachIndexed { idx, slot ->
            val enabled = db.getSectionSetting("prayers", "notify_${slot.key}", "1") == "1"
            val reqCode = 100 + idx
            if (enabled) {
                val target = nextDailyCalendar(slot.minutesFromMidnight / 60, slot.minutesFromMidnight % 60)
                val key = "prayer_${slot.key}_${dateFmt.format(target.time)}"
                scheduleExact(
                    appCtx, reqCode, target.timeInMillis, key,
                    "صلاة ${slot.name}", "athkar_or_prayer", prayerSound, "مواقيت الصلاة"
                )
            } else {
                cancelExact(appCtx, reqCode)
            }
        }

        // 2. Athkar
        val athkarSound = RingtoneRepository.getSoundForSection(appCtx, db, "athkar")
        if (db.getSectionSetting("athkar", "notify_morning", "1") == "1") {
            val fajrMin = prayerTimes.slots.first { it.key == "fajr" }.minutesFromMidnight + 20
            val target = nextDailyCalendar((fajrMin / 60) % 24, fajrMin % 60)
            scheduleExact(appCtx, 201, target.timeInMillis, "athkar_morning_${dateFmt.format(target.time)}", "أذكار الصباح", "athkar", athkarSound, "أذكار الصباح")
        } else cancelExact(appCtx, 201)

        if (db.getSectionSetting("athkar", "notify_evening", "1") == "1") {
            val asrMin = prayerTimes.slots.first { it.key == "asr" }.minutesFromMidnight + 20
            val target = nextDailyCalendar((asrMin / 60) % 24, asrMin % 60)
            scheduleExact(appCtx, 202, target.timeInMillis, "athkar_evening_${dateFmt.format(target.time)}", "أذكار المساء", "athkar", athkarSound, "أذكار المساء")
        } else cancelExact(appCtx, 202)

        if (db.getSectionSetting("athkar", "notify_sleep", "1") == "1") {
            val h = db.getSectionSetting("athkar", "sleep_hour", "22").toIntOrNull() ?: 22
            val m = db.getSectionSetting("athkar", "sleep_min", "30").toIntOrNull() ?: 30
            val target = nextDailyCalendar(h, m)
            scheduleExact(appCtx, 203, target.timeInMillis, "athkar_sleep_${dateFmt.format(target.time)}", "أذكار النوم", "athkar", athkarSound, "أذكار النوم")
        } else cancelExact(appCtx, 203)

        // 3. Daily Exercise Alarm + Optional Missed-Day Reminder
        val exSound = RingtoneRepository.getSoundForSection(appCtx, db, "exercises")
        val exHour = db.getSectionSetting("exercises", "alarm_hour", "17").toIntOrNull() ?: 17
        val exMin = db.getSectionSetting("exercises", "alarm_min", "0").toIntOrNull() ?: 0
        if (db.getSectionSetting("exercises", "notify_enabled", "1") == "1") {
            val target = nextDailyCalendar(exHour, exMin)
            scheduleExact(appCtx, 301, target.timeInMillis, "exercise_daily_${dateFmt.format(target.time)}", "تمرين اليوم", "exercise_today", exSound, "موعد التمرين اليومي")
        } else cancelExact(appCtx, 301)

        if (db.getSectionSetting("exercises", "missed_reminder", "0") == "1") {
            val missedTarget = nextDailyCalendar((exHour + 3) % 24, exMin)
            scheduleExact(appCtx, 302, missedTarget.timeInMillis, "exercise_missed_${dateFmt.format(missedTarget.time)}", "تذكير التمرين", "exercise_today", exSound, "تذكير يوم التمرين الفائت")
        } else cancelExact(appCtx, 302)

        // 4. Schedule & Study Items
        val schNotifyEnabled = db.getSectionSetting("schedule", "notify_enabled", "1") == "1"
        val preMinutes = db.getSectionSetting("schedule", "pre_alert_minutes", "0").toIntOrNull() ?: 0
        val defaultStudySound = RingtoneRepository.getSoundForSection(appCtx, db, "schedule")

        db.getAllScheduleItems().forEach { item ->
            val reqCode = 1000 + (item.id.hashCode() and 0x7FFF)
            val isMySection = item.section == null || item.section == profile.section
            if (schNotifyEnabled && item.enabled && isMySection) {
                val target = nextScheduleCalendar(item.day, item.startHour24, item.startMinute, item.frequency)
                target.add(Calendar.MINUTE, -preMinutes)
                if (target.timeInMillis > System.currentTimeMillis()) {
                    val sound = item.customSound ?: defaultStudySound
                    val shortTitle = if (item.type == "مذاكرة") "مذاكرة ${item.title}" else item.title
                    val key = "sch_${item.id}_${dateFmt.format(target.time)}_${item.startHour24}_${item.startMinute}"
                    val tab = if (item.type == "مذاكرة") "home" else "schedule"
                    scheduleExact(appCtx, reqCode, target.timeInMillis, key, shortTitle, tab, sound, "موعد ${item.type} (${item.day})", item.title)
                }
            } else {
                cancelExact(appCtx, reqCode)
            }
        }

        // 5. Reading Plans: Reading Alert ("قراءة: اسم الكتاب"), Verify Alert ("تحقق: اسم الكتاب"), Auto-Fail Timeout
        val defaultBooksSound = RingtoneRepository.getSoundForSection(appCtx, db, "books")
        db.getReadingPlans().forEach { plan ->
            val baseCode = 4000 + (plan.id.hashCode() and 0x0FFF) * 3
            val readCode = baseCode
            val verifyCode = baseCode + 1
            val failCode = baseCode + 2

            if (plan.enabled) {
                val readSound = plan.ringtonePath ?: defaultBooksSound
                val readCal = nextReadingCalendar(plan.hour24, plan.minute, plan.recurrenceDays)
                val readDateStr = dateFmt.format(readCal.time)
                scheduleExact(
                    appCtx, readCode, readCal.timeInMillis,
                    "reading_start_${plan.id}_${readDateStr}_${plan.hour24}_${plan.minute}",
                    "قراءة: ${plan.bookName}",
                    "books",
                    readSound,
                    "موعد القراءة اليومي",
                    planId = plan.id
                )

                // Verification time = reading time + verifyDelayMinutes
                val verifyCal = (readCal.clone() as Calendar).apply {
                    add(Calendar.MINUTE, plan.verifyDelayMinutes)
                }
                val verifyDateStr = dateFmt.format(verifyCal.time)
                scheduleExact(
                    appCtx, verifyCode, verifyCal.timeInMillis,
                    "reading_verify_${plan.id}_${verifyDateStr}_${plan.verifyDelayMinutes}",
                    "تحقق: ${plan.bookName}",
                    "reading_verify",
                    readSound,
                    "إشعار التحقق من القراءة",
                    planId = plan.id
                )

                // Auto-Fail timeout = verify time + autoFailMinutes
                val failCal = (verifyCal.clone() as Calendar).apply {
                    add(Calendar.MINUTE, plan.autoFailMinutes)
                }
                scheduleReadingAutoFail(
                    appCtx, failCode, failCal.timeInMillis,
                    plan.id, plan.bookName, plan.dailyPages, verifyDateStr
                )
            } else {
                cancelExact(appCtx, readCode)
                cancelExact(appCtx, verifyCode)
                cancelReadingAutoFail(appCtx, failCode)
            }
        }
    }

    fun scheduleTestAlarmIn10Seconds(context: Context) {
        val db = StudyDatabaseHelper(context)
        val sound = RingtoneRepository.getSoundForSection(context, db, "schedule")
        val triggerAt = System.currentTimeMillis() + 10_000L
        scheduleExact(
            context.applicationContext, 9999, triggerAt,
            "test_alarm_${triggerAt}", "اختبار التنبيه", "settings",
            sound, "اختبار يدوي بعد 10 ثوانٍ"
        )
    }

    fun scheduleExact(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        eventKey: String,
        title: String,
        targetTab: String,
        soundPath: String,
        reason: String,
        subject: String? = null,
        planId: String? = null
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("event_key", eventKey)
            putExtra("title", title.trim())
            putExtra("target_tab", targetTab)
            putExtra("sound_path", soundPath)
            putExtra("reason", reason)
            if (subject != null) putExtra("subject", subject)
            if (planId != null) putExtra("plan_id", planId)
        }
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun scheduleReadingAutoFail(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        planId: String,
        bookName: String,
        requiredPages: Int,
        dateStr: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReadingAutoFailReceiver::class.java).apply {
            putExtra("plan_id", planId)
            putExtra("book_name", bookName)
            putExtra("required_pages", requiredPages)
            putExtra("date_str", dateStr)
        }
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    fun cancelReadingAutoFailForPlan(context: Context, planId: String) {
        val failCode = 4000 + (planId.hashCode() and 0x0FFF) * 3 + 2
        cancelReadingAutoFail(context, failCode)
    }

    private fun cancelReadingAutoFail(context: Context, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReadingAutoFailReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pi != null) am.cancel(pi)
    }

    fun cancelExact(context: Context, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        if (pi != null) am.cancel(pi)
    }

    private fun nextDailyCalendar(hour24: Int, minute: Int): Calendar {
        val now = Calendar.getInstance()
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    private fun nextReadingCalendar(hour24: Int, minute: Int, recurrenceDays: String): Calendar {
        if (recurrenceDays == "يومي" || recurrenceDays.isBlank()) {
            return nextDailyCalendar(hour24, minute)
        }
        val allowed = recurrenceDays.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (allowed.isEmpty()) return nextDailyCalendar(hour24, minute)
        val now = Calendar.getInstance()
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            var guard = 0
            while (guard < 8 && (timeInMillis <= now.timeInMillis || !allowed.contains(calendarWeekToArabic(get(Calendar.DAY_OF_WEEK))))) {
                add(Calendar.DAY_OF_YEAR, 1)
                guard++
            }
        }
    }

    private fun nextScheduleCalendar(dayArabic: String, hour24: Int, minute: Int, frequency: String): Calendar {
        if (frequency == "يومي") return nextDailyCalendar(hour24, minute)
        val now = Calendar.getInstance()
        val targetDow = dayToCalendarWeek(dayArabic)
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            while (get(Calendar.DAY_OF_WEEK) != targetDow || timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
    }
}
