package com.manara.studyorganizer.utils

object TimeFormat12h {
    /**
     * Converts 24-hour (0..23) and minute (0..59) to 12-hour string with ص/م.
     * 00:00 -> "12:00 ص", 12:00 -> "12:00 م".
     */
    fun format(hour24: Int, minute: Int): String {
        val hNorm = ((hour24 % 24) + 24) % 24
        val mNorm = ((minute % 60) + 60) % 60
        val period = if (hNorm >= 12) "م" else "ص"
        val h12 = if (hNorm % 12 == 0) 12 else hNorm % 12
        return "${h12.toString().padStart(2, '0')}:${mNorm.toString().padStart(2, '0')} $period"
    }

    fun formatTotalMinutes(totalMinutes: Int): String {
        val wrapped = ((totalMinutes % 1440) + 1440) % 1440
        return format(wrapped / 60, wrapped % 60)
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
