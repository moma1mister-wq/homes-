package com.manara.studyorganizer.utils

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.LocalPrefs
import java.util.Locale

object AppLocale {
    const val MODE_SYSTEM = "system"
    const val MODE_AR = "ar"
    const val MODE_EN = "en"

    fun resolveIsArabic(mode: String): Boolean {
        return when (mode) {
            MODE_AR -> true
            MODE_EN -> false
            else -> {
                val sysLang = Resources.getSystem().configuration.locales.get(0)?.language?.lowercase(Locale.US) ?: "ar"
                sysLang == "ar"
            }
        }
    }

    fun resolveIsArabic(context: Context): Boolean {
        val mode = LocalPrefs(context.applicationContext).loadProfile().languageMode
        return resolveIsArabic(mode)
    }

    fun resolveLocale(mode: String): Locale {
        return if (resolveIsArabic(mode)) Locale("ar") else Locale.ENGLISH
    }

    fun localizedContext(context: Context, modeOverride: String? = null): Context {
        val mode = modeOverride ?: LocalPrefs(context.applicationContext).loadProfile().languageMode
        val locale = resolveLocale(mode)
        Locale.setDefault(locale)
        val cfg = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(cfg)
    }

    fun dayName(ctx: Context, arDay: String): String = when (arDay) {
        "السبت" -> ctx.getString(R.string.day_sat)
        "الأحد" -> ctx.getString(R.string.day_sun)
        "الاثنين" -> ctx.getString(R.string.day_mon)
        "الثلاثاء" -> ctx.getString(R.string.day_tue)
        "الأربعاء" -> ctx.getString(R.string.day_wed)
        "الخميس" -> ctx.getString(R.string.day_thu)
        "الجمعة" -> ctx.getString(R.string.day_fri)
        else -> arDay
    }

    fun frequencyName(ctx: Context, arFreq: String): String = when (arFreq) {
        "مرة واحدة" -> ctx.getString(R.string.freq_once)
        "يومي" -> ctx.getString(R.string.freq_daily)
        "أسبوعي" -> ctx.getString(R.string.freq_weekly)
        else -> arFreq
    }

    fun scheduleType(ctx: Context, arType: String): String = when (arType) {
        "محاضرة" -> ctx.getString(R.string.type_lecture)
        "سكشن" -> ctx.getString(R.string.type_section)
        "مذاكرة" -> ctx.getString(R.string.type_study)
        "أونلاين" -> ctx.getString(R.string.type_online)
        else -> arType
    }

    fun locationLabel(ctx: Context, rawLoc: String): String {
        val isAr = resolveIsArabic(ctx)
        if (isAr) return rawLoc
        return when {
            rawLoc == "أونلاين" -> ctx.getString(R.string.type_online)
            rawLoc == "مذاكرة" -> ctx.getString(R.string.type_study)
            rawLoc.startsWith("مدرج ") -> "Hall " + rawLoc.removePrefix("مدرج ")
            rawLoc.startsWith("معمل ") -> "Lab " + rawLoc.removePrefix("معمل ")
            else -> rawLoc
        }
    }

    fun prayerName(ctx: Context, key: String, fallback: String = key): String = when (key) {
        "fajr" -> ctx.getString(R.string.prayer_fajr)
        "sunrise" -> ctx.getString(R.string.prayer_sunrise)
        "dhuhr" -> ctx.getString(R.string.prayer_dhuhr)
        "asr" -> ctx.getString(R.string.prayer_asr)
        "maghrib" -> ctx.getString(R.string.prayer_maghrib)
        "isha" -> ctx.getString(R.string.prayer_isha)
        else -> fallback
    }

    fun programLevel(ctx: Context, arLevel: String): String = when (arLevel) {
        "مبتدئ" -> ctx.getString(R.string.ex_level_beginner)
        "متوسط" -> ctx.getString(R.string.ex_level_intermediate)
        "متقدم" -> ctx.getString(R.string.ex_level_advanced)
        "جنوني" -> ctx.getString(R.string.ex_level_insane)
        else -> arLevel
    }

    fun programName(ctx: Context, arName: String): String = when (arName) {
        "كامل الجسم" -> ctx.getString(R.string.ex_prog_full_body)
        "البطن" -> ctx.getString(R.string.ex_prog_abs)
        "الصدر" -> ctx.getString(R.string.ex_prog_chest)
        "الذراعين" -> ctx.getString(R.string.ex_prog_arms)
        "الأرجل" -> ctx.getString(R.string.ex_prog_legs)
        "الكتف والظهر" -> ctx.getString(R.string.ex_prog_shoulders_back)
        else -> arName
    }

    fun exercisePartLabel(ctx: Context, enVal: String): String {
        val isAr = resolveIsArabic(ctx)
        if (!isAr) return enVal.replaceFirstChar { it.uppercaseChar() }
        return when (enVal.lowercase(Locale.US)) {
            "back" -> "الظهر"
            "cardio" -> "كارديو"
            "chest" -> "الصدر"
            "lower arms" -> "الساعدين"
            "lower legs" -> "الساقين"
            "neck" -> "الرقبة"
            "shoulders" -> "الأكتاف"
            "upper arms" -> "الذراعين"
            "upper legs" -> "الأفخاذ"
            "waist" -> "البطن والخصر"
            "abs" -> "عضلات البطن"
            "biceps" -> "البايسبس"
            "triceps" -> "الترايسبس"
            "pectorals" -> "الصدر"
            "quads" -> "الفخذ الأمامي"
            "hamstrings" -> "الفخذ الخلفي"
            "glutes" -> "الأرداف"
            "calves" -> "السمانة"
            "lats" -> "المجنص"
            "delts" -> "الدالية"
            "traps" -> "الترابيس"
            "body weight" -> "وزن الجسم"
            "dumbbell" -> "دمبل"
            "barbell" -> "بار"
            else -> enVal
        }
    }

    fun athkarSectionTitle(ctx: Context, sectionKey: String, fallbackAr: String): String {
        val isAr = resolveIsArabic(ctx)
        if (isAr) return when (sectionKey) {
            "morning" -> ctx.getString(R.string.athkar_morning)
            "evening" -> ctx.getString(R.string.athkar_evening)
            else -> fallbackAr
        }
        return when (sectionKey) {
            "morning" -> "Morning Azkar"
            "evening" -> "Evening Azkar"
            "morning_evening" -> "Morning & Evening Azkar"
            "sleep" -> "Sleep Azkar"
            "wakeup" -> "Waking Up Azkar"
            "travel" -> "Travel Azkar"
            "home" -> "Entering & Leaving Home"
            "food" -> "Food & Drink Azkar"
            "toilet" -> "Restroom Azkar"
            "wudu_prayer" -> "Wudu & After Prayer Azkar"
            "distress" -> "Anger, Fear & Worry Azkar"
            "sick" -> "Visiting the Sick Azkar"
            "sneeze" -> "Sneezing & Yawning Azkar"
            "clothes" -> "Wearing New Clothes"
            "weather" -> "Rain, Thunder & Wind"
            "mosque" -> "Entering & Leaving Mosque"
            "comprehensive" -> "Comprehensive Azkar"
            else -> fallbackAr
        }
    }

    fun sectionLabel(ctx: Context, sectionKey: String): String = when (sectionKey) {
        "prayers" -> ctx.getString(R.string.sec_prayers)
        "athkar" -> ctx.getString(R.string.nav_athkar)
        "exercises" -> ctx.getString(R.string.nav_exercises)
        "schedule" -> ctx.getString(R.string.sec_study_schedule)
        "quran" -> ctx.getString(R.string.sec_quran_kareem)
        "books" -> ctx.getString(R.string.nav_books)
        "evaluation" -> ctx.getString(R.string.sec_evaluation)
        "zakat" -> ctx.getString(R.string.sec_zakat)
        else -> sectionKey
    }

    fun statusLabel(ctx: Context, dbStatus: String): String = when (dbStatus) {
        "منجز" -> ctx.getString(R.string.status_completed)
        "غير منجز" -> ctx.getString(R.string.status_missed)
        "جارية" -> ctx.getString(R.string.status_in_progress)
        "انطلق" -> ctx.getString(R.string.log_status_fired)
        "منع التكرار" -> ctx.getString(R.string.log_status_dup_blocked)
        "فتح مباشر داخل التطبيق" -> ctx.getString(R.string.log_status_opened_in_app)
        "غير منجز تلقائياً" -> ctx.getString(R.string.log_status_auto_missed)
        else -> dbStatus
    }

    fun surahTypeLabel(ctx: Context, arType: String): String = when (arType) {
        "مكية" -> ctx.getString(R.string.quran_meccan)
        "مدنية" -> ctx.getString(R.string.quran_medinan)
        else -> arType
    }

    fun countLabel(ctx: Context, count: Int, rawLabel: String): String {
        if (resolveIsArabic(ctx)) return rawLabel.ifBlank { if (count == 1) "مرة واحدة" else "$count مرات" }
        return if (count == 1) ctx.getString(R.string.athkar_count_once) else ctx.getString(R.string.athkar_count_times, count)
    }

    fun speedLabel(ctx: Context, speedKey: String): String = when (speedKey) {
        "slow" -> ctx.getString(R.string.ex_speed_slow)
        "fast" -> ctx.getString(R.string.ex_speed_fast)
        else -> ctx.getString(R.string.ex_speed_normal)
    }

    fun matchesBilingual(rawQuery: String, vararg candidates: String): Boolean {
        val q = rawQuery.trim()
        if (q.isEmpty()) return true
        val qLower = q.lowercase(Locale.US)
        val qNorm = ArabicNormalizer.normalize(q)
        return candidates.any { cand ->
            if (cand.isBlank()) false
            else cand.lowercase(Locale.US).contains(qLower) ||
                (qNorm.isNotEmpty() && ArabicNormalizer.normalize(cand).contains(qNorm))
        }
    }

    private val SURAH_EN_NAMES = listOf(
        "Al-Fatihah Fatiha", "Al-Baqarah Baqara", "Ali Imran Aal Imran", "An-Nisa Nisa", "Al-Ma'idah Maida",
        "Al-An'am Anam", "Al-A'raf Araf", "Al-Anfal Anfal", "At-Tawbah Tawba Tauba", "Yunus",
        "Hud", "Yusuf", "Ar-Ra'd Rad", "Ibrahim", "Al-Hijr Hijr",
        "An-Nahl Nahl", "Al-Isra Isra", "Al-Kahf Kahf", "Maryam", "Taha Ta-Ha",
        "Al-Anbya Anbiya", "Al-Hajj Hajj", "Al-Mu'minun Muminun", "An-Nur Nur", "Al-Furqan Furqan",
        "Ash-Shu'ara Shuara", "An-Naml Naml", "Al-Qasas Qasas", "Al-'Ankabut Ankabut", "Ar-Rum Rum",
        "Luqman", "As-Sajdah Sajda", "Al-Ahzab Ahzab", "Saba", "Fatir",
        "Ya-Sin Yasin Yaseen", "As-Saffat Saffat", "Sad", "Az-Zumar Zumar", "Ghafir",
        "Fussilat", "Ash-Shuraa Shura", "Az-Zukhruf Zukhruf", "Ad-Dukhan Dukhan", "Al-Jathiyah Jathiya",
        "Al-Ahqaf Ahqaf", "Muhammad", "Al-Fath Fath", "Al-Hujurat Hujurat", "Qaf",
        "Adh-Dhariyat Dhariyat", "At-Tur Tur", "An-Najm Najm", "Al-Qamar Qamar", "Ar-Rahman Rahman",
        "Al-Waqi'ah Waqiah Waqia", "Al-Hadid Hadid", "Al-Mujadila Mujadila", "Al-Hashr Hashr", "Al-Mumtahanah Mumtahana",
        "As-Saf Saff", "Al-Jumu'ah Jumuah Jumua", "Al-Munafiqun Munafiqun", "At-Taghabun Taghabun", "At-Talaq Talaq",
        "At-Tahrim Tahrim", "Al-Mulk Mulk", "Al-Qalam Qalam", "Al-Haqqah Haqqa", "Al-Ma'arij Maarij",
        "Nuh", "Al-Jinn Jinn", "Al-Muzzammil Muzzammil", "Al-Muddaththir Muddaththir", "Al-Qiyamah Qiyama",
        "Al-Insan Insan", "Al-Mursalat Mursalat", "An-Naba Naba", "An-Nazi'at Naziat", "Abasa",
        "At-Takwir Takwir", "Al-Infitar Infitar", "Al-Mutaffifin Mutaffifin", "Al-Inshiqaq Inshiqaq", "Al-Buruj Buruj",
        "At-Tariq Tariq", "Al-A'la Ala", "Al-Ghashiyah Ghashiya", "Al-Fajr Fajr", "Al-Balad Balad",
        "Ash-Shams Shams", "Al-Layl Layl Lail", "Ad-Duhaa Duha", "Ash-Sharh Sharh Inshirah", "At-Tin Tin",
        "Al-'Alaq Alaq", "Al-Qadr Qadr", "Al-Bayyinah Bayyina", "Az-Zalzalah Zalzala", "Al-'Adiyat Adiyat",
        "Al-Qari'ah Qaria", "At-Takathur Takathur", "Al-'Asr Asr", "Al-Humazah Humaza", "Al-Fil Fil",
        "Quraysh Quraish", "Al-Ma'un Maun", "Al-Kawthar Kawthar", "Al-Kafirun Kafirun", "An-Nasr Nasr",
        "Al-Masad Masad", "Al-Ikhlas Ikhlas", "Al-Falaq Falaq", "An-Nas Nas"
    )

    fun surahSearchAliases(id: Int): String = SURAH_EN_NAMES.getOrElse(id - 1) { "" }
}
