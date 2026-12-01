package com.manara.studyorganizer.data

data class ScheduleItem(
    val id: String,
    val day: String,
    val title: String,
    val startHour24: Int,
    val startMinute: Int,
    val endHour24: Int,
    val endMinute: Int,
    val location: String,
    val type: String, // محاضرة | سكشن | مذاكرة | أونلاين
    val section: Int? = null, // null = both, 1 or 2
    val frequency: String = "أسبوعي", // مرة واحدة | يومي | أسبوعي
    val customSound: String? = null,
    val enabled: Boolean = true
)

data class EvaluationRecord(
    val id: String,
    val type: String, // study | exercise
    val title: String,
    val rating: Int,
    val note: String,
    val completed: Boolean,
    val timestampMs: Long,
    val dateStr: String
)

data class NotificationLogEntry(
    val id: Long = 0,
    val eventKey: String,
    val title: String,
    val targetTab: String,
    val soundPath: String,
    val status: String,
    val reason: String,
    val timestampMs: Long
)

data class RingtoneConfig(
    val sectionKey: String,
    val sectionLabel: String,
    val assetPath: String, // relative under assets/audio/... or content uri
    val displayName: String,
    val isCustomUri: Boolean = false
)

data class ReadingPlan(
    val id: String,
    val bookName: String,
    val dailyPages: Int, // 1..20
    val hour24: Int,
    val minute: Int,
    val recurrenceDays: String, // "يومي" or comma-separated Arabic day names
    val verifyDelayMinutes: Int = 60, // default 1 hour
    val autoFailMinutes: Int = 120, // default 2 hours after verify alert
    val ringtonePath: String? = null,
    val enabled: Boolean = true
)

data class ReadingDailyLog(
    val id: String,
    val planId: String,
    val bookName: String,
    val dateStr: String,
    val status: String, // "منجز" | "غير منجز"
    val newPagesCount: Int,
    val duplicateCount: Int,
    val unreadableCount: Int,
    val requiredPages: Int,
    val timestampMs: Long
)

data class ReadingStats(
    val streakDays: Int,
    val achievementRatePercent: Int,
    val mostReadBook: String,
    val totalDays: Int,
    val completedDays: Int
)

data class ExerciseWorkoutLog(
    val id: String,
    val programId: String,
    val programName: String,
    val level: String,
    val dayNumber: Int,
    val exercisesCount: Int,
    val durationSec: Int,
    val calories: Int,
    val dateStr: String,
    val timestampMs: Long
)

data class ExerciseOverallStats(
    val streakDays: Int,
    val totalWorkouts: Int,
    val totalExercisesDone: Int,
    val totalMinutes: Int,
    val totalCalories: Int,
    val completedDates: Set<String>
)

data class AthkarSectionInfo(
    val sectionKey: String,
    val titleAr: String,
    val sortOrder: Int,
    val itemsCount: Int
)

data class AthkarScheduleConfig(
    val scheduleKey: String,
    val sectionKey: String,
    val labelAr: String,
    val enabled: Boolean,
    val timeMode: String, // "prayer" | "fixed"
    val hour24: Int,
    val minute: Int,
    val offsetMinutes: Int
)

data class AthkarSessionState(
    val sessionKey: String,
    val dateStr: String,
    val titleAr: String,
    val currentIndex: Int,
    val currentCount: Int,
    val totalItems: Int,
    val status: String, // "جارية" | "منجز" | "غير منجز"
    val updatedAt: Long
)
