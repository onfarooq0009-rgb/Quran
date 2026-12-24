package com.umarfarooq.quranbook

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Calendar
import kotlin.math.floor
import kotlin.math.roundToInt

data class City(val name: String, val lat: Double, val lon: Double)

object PrayerPlaces {
    val cities = listOf(
        City("Lahore, Pakistan", 31.5204, 74.3587), City("Karachi, Pakistan", 24.8607, 67.0011),
        City("Islamabad, Pakistan", 33.6844, 73.0479), City("Peshawar, Pakistan", 34.0151, 71.5249),
        City("Quetta, Pakistan", 30.1798, 66.9750), City("Makkah, Saudi Arabia", 21.3891, 39.8579),
        City("Madinah, Saudi Arabia", 24.5247, 39.5692), City("Riyadh, Saudi Arabia", 24.7136, 46.6753),
        City("Dubai, UAE", 25.2048, 55.2708), City("London, UK", 51.5074, -0.1278),
        City("New York, USA", 40.7128, -74.0060), City("Toronto, Canada", 43.6532, -79.3832),
    )

    /** The place used for prayer times and Qibla: the saved GPS position or the chosen city. */
    fun current(s: AppSettings): City {
        if (s.useGps && (s.gpsLat != 0f || s.gpsLon != 0f)) return City("Your location", s.gpsLat.toDouble(), s.gpsLon.toDouble())
        return cities[s.cityIndex.coerceIn(0, cities.lastIndex)]
    }
}

object PrayerSchedule {
    val names = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

    fun method(s: AppSettings): CalcMethod = CalcMethod.values()[s.calcMethod.coerceIn(0, CalcMethod.values().size - 1)]

    /** Prayer times (hours) for the day of [cal] at [place]. */
    fun day(s: AppSettings, place: City, cal: Calendar): PrayerDay {
        val tz = cal.timeZone.getOffset(cal.timeInMillis) / 3600000.0
        return PrayerCalc.compute(
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
            place.lat, place.lon, tz, method(s), s.hanafi,
        )
    }

    fun asList(d: PrayerDay): List<Double> = listOf(d.fajr, d.sunrise, d.dhuhr, d.asr, d.maghrib, d.isha)

    /** Wall-clock time [hours] on the same date as [base], as epoch millis. */
    fun millisOf(base: Calendar, hours: Double): Long {
        val c = base.clone() as Calendar
        val h = floor(hours).toInt()
        val m = ((hours - h) * 60.0).roundToInt()
        c.set(Calendar.HOUR_OF_DAY, h)
        c.set(Calendar.MINUTE, m)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    /** The next prayer (not sunrise) that starts after [now], today or tomorrow. */
    fun next(s: AppSettings, now: Long): Pair<String, Long>? {
        val place = PrayerPlaces.current(s)
        for (offset in 0..2) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val d = day(s, place, cal)
            val list = listOf("Fajr" to d.fajr, "Dhuhr" to d.dhuhr, "Asr" to d.asr, "Maghrib" to d.maghrib, "Isha" to d.isha)
            for ((name, h) in list) {
                if (h.isNaN()) continue
                val at = millisOf(cal, h)
                if (at > now + 60_000L) return name to at
            }
        }
        return null
    }
}

object Reminders {
    const val CHANNEL = "prayer_times"
    private const val ACTION = "com.umarfarooq.quranbook.PRAYER_ALARM"
    const val EXTRA_NAME = "name"

    fun canScheduleExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            val ch = NotificationChannel(CHANNEL, "Prayer times", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "A reminder at each prayer time"
            nm.createNotificationChannel(ch)
        }
    }

    private fun pending(ctx: Context, name: String): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).setAction(ACTION).putExtra(EXTRA_NAME, name)
        return PendingIntent.getBroadcast(ctx, 4711, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Sets one alarm for the next prayer. When it fires the receiver shows the notification and sets the next one. */
    fun scheduleNext(ctx: Context, settings: AppSettings) {
        if (!settings.prayerAlerts) return
        ensureChannel(ctx)
        val (name, at) = PrayerSchedule.next(settings, System.currentTimeMillis()) ?: return
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx, name)
        try {
            if (canScheduleExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(ctx, ""))
    }

    @SuppressLint("MissingPermission")
    fun notifyPrayer(ctx: Context, name: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Time for $name")
            .setContentText("It is time for the $name prayer.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(ctx).notify(2000 + name.hashCode() % 1000, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = AppSettings(context)
        if (!settings.prayerAlerts) return
        Reminders.notifyPrayer(context, intent.getStringExtra(Reminders.EXTRA_NAME) ?: "prayer")
        Reminders.scheduleNext(context, settings)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = AppSettings(context)
        if (settings.prayerAlerts) Reminders.scheduleNext(context, settings)
    }
}
