package com.umarfarooq.quranbook

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Calculation methods (same angles as praytimes.org). [ishaMinutes] > 0 means "minutes after Maghrib". */
enum class CalcMethod(val label: String, val fajr: Double, val isha: Double, val ishaMinutes: Int = 0) {
    KARACHI("University of Islamic Sciences, Karachi", 18.0, 18.0),
    MWL("Muslim World League", 18.0, 17.0),
    ISNA("Islamic Society of North America", 15.0, 15.0),
    EGYPT("Egyptian General Authority", 19.5, 17.5),
    MAKKAH("Umm al-Qura, Makkah", 18.5, 0.0, 90),
}

/** Times are hours of the day (0..24, local clock); NaN when the sun never reaches that angle. */
data class PrayerDay(val fajr: Double, val sunrise: Double, val dhuhr: Double, val asr: Double, val maghrib: Double, val isha: Double)

object PrayerCalc {
    private fun rad(d: Double) = d * PI / 180.0
    private fun deg(r: Double) = r * 180.0 / PI
    private fun dsin(d: Double) = sin(rad(d))
    private fun dcos(d: Double) = cos(rad(d))
    private fun dtan(d: Double) = tan(rad(d))
    private fun darcsin(x: Double) = deg(asin(x))
    private fun darccos(x: Double) = deg(acos(x))
    private fun darctan2(y: Double, x: Double) = deg(atan2(y, x))
    private fun darccot(x: Double) = deg(atan(1.0 / x))
    private fun fixAngle(a: Double) = fix(a, 360.0)
    private fun fixHour(a: Double) = fix(a, 24.0)
    private fun fix(a: Double, mode: Double): Double {
        val r = a - mode * floor(a / mode)
        return if (r < 0) r + mode else r
    }

    fun julian(yearIn: Int, monthIn: Int, day: Int): Double {
        var year = yearIn
        var month = monthIn
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = floor(year / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + day + b - 1524.5
    }

    private class Sun(val declination: Double, val equation: Double)

    private fun sunPosition(jd: Double): Sun {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return Sun(decl, eqt)
    }

    /**
     * @param month 1..12
     * @param timeZone hours from UTC for that date (DST included)
     * @param hanafi Asr shadow factor 2 instead of 1
     */
    fun compute(
        year: Int, month: Int, day: Int, lat: Double, lng: Double, timeZone: Double,
        method: CalcMethod, hanafi: Boolean,
    ): PrayerDay {
        val jDate = julian(year, month, day) - lng / (15.0 * 24.0)

        fun midDay(t: Double): Double = fixHour(12.0 - sunPosition(jDate + t).equation)

        fun sunAngleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sunPosition(jDate + t).declination
            val noon = midDay(t)
            val x = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
            val tt = 1.0 / 15.0 * darccos(x)
            return noon + if (ccw) -tt else tt
        }

        fun asrTime(factor: Double, t: Double): Double {
            val decl = sunPosition(jDate + t).declination
            val angle = -darccot(factor + dtan(abs(lat - decl)))
            return sunAngleTime(angle, t, false)
        }

        val riseSet = 0.833
        // two iterations refine the sun position, as in the reference implementation
        var tFajr = 5.0 / 24; var tSunrise = 6.0 / 24; var tDhuhr = 12.0 / 24
        var tAsr = 13.0 / 24; var tSunset = 18.0 / 24; var tMaghrib = 18.0 / 24; var tIsha = 18.0 / 24
        var fajr = 0.0; var sunrise = 0.0; var dhuhr = 0.0; var asr = 0.0; var sunset = 0.0; var maghrib = 0.0; var isha = 0.0
        repeat(2) {
            fajr = sunAngleTime(method.fajr, tFajr, true)
            sunrise = sunAngleTime(riseSet, tSunrise, true)
            dhuhr = midDay(tDhuhr)
            asr = asrTime(if (hanafi) 2.0 else 1.0, tAsr)
            sunset = sunAngleTime(riseSet, tSunset, false)
            maghrib = sunset
            isha = if (method.ishaMinutes > 0) Double.NaN else sunAngleTime(method.isha, tIsha, false)
            tFajr = fajr / 24; tSunrise = sunrise / 24; tDhuhr = dhuhr / 24
            tAsr = asr / 24; tSunset = sunset / 24; tMaghrib = maghrib / 24; tIsha = (if (isha.isNaN()) sunset else isha) / 24
        }
        val shift = timeZone - lng / 15.0
        fajr += shift; sunrise += shift; dhuhr += shift; asr += shift; sunset += shift; maghrib = sunset
        isha = if (method.ishaMinutes > 0) maghrib + method.ishaMinutes / 60.0 else isha + shift

        // high latitudes: "middle of the night" fallback when an angle is not reached
        if (fajr.isNaN() || isha.isNaN()) {
            val night = fixHour(sunrise - sunset)
            val half = night / 2.0
            if (fajr.isNaN() || fixHour(sunrise - fajr) > half) fajr = sunrise - half
            if (isha.isNaN() || fixHour(isha - sunset) > half) isha = sunset + half
        }
        dhuhr += 1.0 / 60.0 // 1 minute after the sun passes the meridian, to be safe
        return PrayerDay(fajr, sunrise, dhuhr, asr, maghrib, isha)
    }

    /** "5:07 AM" / "05:07"; NaN -> "--:--". Rounds to the nearest minute. */
    fun format(hours: Double, use24: Boolean): String {
        if (hours.isNaN()) return "--:--"
        val t = fixHour(hours + 0.5 / 60.0)
        val h = floor(t).toInt()
        val m = floor((t - h) * 60.0).toInt()
        return if (use24) "%02d:%02d".format(h, m) else {
            val h12 = (h + 11) % 12 + 1
            "%d:%02d %s".format(h12, m, if (h < 12) "AM" else "PM")
        }
    }
}

object Qibla {
    const val KAABA_LAT = 21.422487
    const val KAABA_LON = 39.826206

    /** Initial great-circle bearing from the point to the Kaaba, degrees clockwise from true north (0..360). */
    fun bearing(lat: Double, lon: Double): Double {
        val p1 = lat * PI / 180.0
        val p2 = KAABA_LAT * PI / 180.0
        val dl = (KAABA_LON - lon) * PI / 180.0
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        val b = atan2(y, x) * 180.0 / PI
        return (b + 360.0) % 360.0
    }

    /** Great-circle distance to the Kaaba in kilometres. */
    fun distanceKm(lat: Double, lon: Double): Double {
        val r = 6371.0
        val p1 = lat * PI / 180.0
        val p2 = KAABA_LAT * PI / 180.0
        val dp = p2 - p1
        val dl = (KAABA_LON - lon) * PI / 180.0
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
