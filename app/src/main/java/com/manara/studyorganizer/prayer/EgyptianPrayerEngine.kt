package com.manara.studyorganizer.prayer

import android.content.Context
import com.manara.studyorganizer.R
import com.manara.studyorganizer.utils.AppLocale
import com.manara.studyorganizer.utils.TimeFormat12h
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

data class PrayerAdjustment(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
)

data class PrayerSlot(
    val key: String,
    val name: String,
    val minutesFromMidnight: Int,
    val formatted12h: String
)

data class DailyPrayerTimes(
    val slots: List<PrayerSlot>,
    val sunrise: String,
    val sunriseMinutes: Int,
    val nextPrayer: PrayerSlot,
    val minutesRemaining: Int
)

object EgyptianPrayerEngine {
    fun calculate(
        cal: Calendar = Calendar.getInstance(),
        lat: Double = 30.0444,
        lng: Double = 31.2357,
        adj: PrayerAdjustment = PrayerAdjustment(),
        methodFajrAngle: Double = 19.5,
        methodIshaAngle: Double = 17.5,
        isArabic: Boolean = Locale.getDefault().language == "ar"
    ): DailyPrayerTimes {
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val tzOffsetHours = (cal.timeZone.getOffset(cal.timeInMillis) / 3600000.0)

        fun d2r(d: Double) = Math.toRadians(d)
        fun r2d(r: Double) = Math.toDegrees(r)

        val gamma = (2.0 * Math.PI / 365.0) * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)

        val declDeg = r2d(decl)
        val solarNoon = 720.0 - (4.0 * lng) - eqTime + (tzOffsetHours * 60.0)

        fun hourAngleMinutes(angleDeg: Double): Double {
            val cosHa = (sin(d2r(angleDeg)) - sin(d2r(lat)) * sin(d2r(declDeg))) /
                (cos(d2r(lat)) * cos(d2r(declDeg)))
            if (cosHa > 1.0 || cosHa < -1.0) return 0.0
            return r2d(acos(cosHa)) * 4.0
        }

        val fajrHa = hourAngleMinutes(-methodFajrAngle)
        val sunHa = hourAngleMinutes(-0.833)
        val noonAlt = 90.0 - abs(lat - declDeg)
        val asrAlt = r2d(atan(1.0 / (1.0 + tan(d2r(90.0 - noonAlt)))))
        val asrHa = hourAngleMinutes(asrAlt)
        val ishaHa = hourAngleMinutes(-methodIshaAngle)

        fun norm(m: Double, offset: Int): Int {
            var total = Math.round(m + offset).toInt()
            while (total < 0) total += 1440
            return total % 1440
        }

        val fajrMin = norm(solarNoon - fajrHa, adj.fajr)
        val sunriseMin = norm(solarNoon - sunHa, adj.sunrise)
        val dhuhrMin = norm(solarNoon, adj.dhuhr)
        val asrMin = norm(solarNoon + asrHa, adj.asr)
        val maghribMin = norm(solarNoon + sunHa, adj.maghrib)
        val ishaMin = norm(solarNoon + ishaHa, adj.isha)

        val slots = listOf(
            PrayerSlot("fajr", "الفجر", fajrMin, TimeFormat12h.formatTotalMinutes(fajrMin, isArabic)),
            PrayerSlot("dhuhr", "الظهر", dhuhrMin, TimeFormat12h.formatTotalMinutes(dhuhrMin, isArabic)),
            PrayerSlot("asr", "العصر", asrMin, TimeFormat12h.formatTotalMinutes(asrMin, isArabic)),
            PrayerSlot("maghrib", "المغرب", maghribMin, TimeFormat12h.formatTotalMinutes(maghribMin, isArabic)),
            PrayerSlot("isha", "العشاء", ishaMin, TimeFormat12h.formatTotalMinutes(ishaMin, isArabic))
        )

        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val next = slots.firstOrNull { it.minutesFromMidnight > nowMin }
        val (nextSlot, rem) = if (next != null) {
            next to (next.minutesFromMidnight - nowMin)
        } else {
            slots.first() to (1440 - nowMin + slots.first().minutesFromMidnight)
        }

        return DailyPrayerTimes(
            slots = slots,
            sunrise = TimeFormat12h.formatTotalMinutes(sunriseMin, isArabic),
            sunriseMinutes = sunriseMin,
            nextPrayer = nextSlot,
            minutesRemaining = rem
        )
    }

    fun formatCountdown(minutesRemaining: Int, ctx: Context? = null): String {
        val h = floor(minutesRemaining / 60.0).toInt()
        val m = minutesRemaining % 60
        if (ctx != null) {
            val locCtx = AppLocale.localizedContext(ctx)
            return if (h > 0) locCtx.getString(R.string.prayers_countdown_hm, h, m)
            else locCtx.getString(R.string.prayers_countdown_m, m)
        }
        val isAr = Locale.getDefault().language == "ar"
        return if (h > 0) (if (isAr) "$h س $m د" else "$h h $m m") else (if (isAr) "$m د" else "$m m")
    }
}
