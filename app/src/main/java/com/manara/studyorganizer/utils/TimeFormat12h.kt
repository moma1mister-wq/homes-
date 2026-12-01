package com.manara.studyorganizer.utils

import java.util.Locale

object TimeFormat12h {
    /**
     * Converts 24-hour (0..23) and minute (0..59) to localized 12-hour string.
     * Arabic: ص / م (e.g. 08:00 ص), English: AM / PM (e.g. 08:00 AM).
     */
    fun format(
        hour24: Int,
        minute: Int,
        isArabic: Boolean = Locale.getDefault().language.lowercase(Locale.US) == "ar"
    ): String {
        val hNorm = ((hour24 % 24) + 24) % 24
        val mNorm = ((minute % 60) + 60) % 60
        val period = periodLabel(hNorm >= 12, isArabic)
        val h12 = if (hNorm % 12 == 0) 12 else hNorm % 12
        return String.format(Locale.US, "%02d:%02d %s", h12, mNorm, period)
    }

    fun periodLabel(
        isPm: Boolean,
        isArabic: Boolean = Locale.getDefault().language.lowercase(Locale.US) == "ar"
    ): String {
        return if (isArabic) (if (isPm) "م" else "ص") else (if (isPm) "PM" else "AM")
    }

    fun formatTotalMinutes(
        totalMinutes: Int,
        isArabic: Boolean = Locale.getDefault().language.lowercase(Locale.US) == "ar"
    ): String {
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        return format(wrapped / 60, wrapped % 60, isArabic)
    }

    fun to24Hour(hour12: Int, isPm: Boolean): Int {
        val h = hour12.coerceIn(1, 12)
        return when {
            !isPm && h == 12 -> 0
            isPm && h == 12 -> 12
            isPm -> h + 12
            else -> h
        }
    }

    fun from24Hour(hour24: Int): Pair<Int, Boolean> {
        val isPm = hour24 >= 12
        val h12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return h12 to isPm
    }
}
