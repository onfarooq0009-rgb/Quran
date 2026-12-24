package com.umarfarooq.quranbook

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object LocationHelper {
    fun hasPermission(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun lastKnown(ctx: Context): Location? {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return try {
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
        } catch (e: SecurityException) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun requestOnce(ctx: Context, onResult: (Location?) -> Unit) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> {
                onResult(null)
                return
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, ContextCompat.getMainExecutor(ctx)) { loc -> onResult(loc) }
            } else {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(
                    provider,
                    object : LocationListener {
                        override fun onLocationChanged(location: Location) = onResult(location)

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    },
                    Looper.getMainLooper(),
                )
            }
        } catch (e: SecurityException) {
            onResult(null)
        }
    }
}

/** Asks for location permission and stores the position as the place used for prayer times and Qibla. */
@Composable
private fun rememberLocationRequest(settings: AppSettings, onDone: () -> Unit): () -> Unit {
    val ctx = LocalContext.current
    fun store(loc: Location?) {
        if (loc == null) {
            Toast.makeText(ctx, "Could not get your location. Turn on location services or choose a city.", Toast.LENGTH_LONG).show()
        } else {
            settings.gpsLat = loc.latitude.toFloat()
            settings.gpsLon = loc.longitude.toFloat()
            settings.useGps = true
            onDone()
        }
    }

    fun fetch() {
        val known = LocationHelper.lastKnown(ctx)
        if (known != null) store(known) else LocationHelper.requestOnce(ctx) { store(it) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) fetch()
        else Toast.makeText(ctx, "Location permission was not granted. You can choose a city instead.", Toast.LENGTH_LONG).show()
    }
    return {
        if (LocationHelper.hasPermission(ctx)) fetch()
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }
}

private fun countdown(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    return if (h > 0) "${h}h ${m}m" else "${m}m ${total % 60}s"
}

@Composable
fun PrayerTimesScreen(settings: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val place = PrayerPlaces.current(settings)
    val today = Calendar.getInstance().apply { timeInMillis = now }
    val day = PrayerSchedule.day(settings, place, today)
    val times = PrayerSchedule.asList(day)
    val next = PrayerSchedule.next(settings, now)
    val requestLocation = rememberLocationRequest(settings) { }

    // keep the reminder alarm in step with the place and method
    LaunchedEffect(place, settings.calcMethod, settings.hanafi, settings.prayerAlerts) {
        if (settings.prayerAlerts) Reminders.scheduleNext(ctx, settings)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Prayer Times", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.GreenDark).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(place.name, color = Color(0xFFD8EBDF), fontSize = 14.sp)
                if (next != null) {
                    Text("Next: ${next.first}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("in ${countdown(next.second - now)}", color = Palette.Gold, fontSize = 18.sp)
                }
            }
            SectionCard {
                val labels = PrayerSchedule.names
                labels.forEachIndexed { i, label ->
                    val isNext = next != null && next.first == label
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label, Modifier.weight(1f), fontSize = 17.sp,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            PrayerCalc.format(times[i], settings.use24h), fontSize = 17.sp,
                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (i < labels.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
            SectionCard {
                if (settings.useGps) {
                    Text("Using your location", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                }
                DropdownField(
                    "City", PrayerPlaces.cities.map { it.name }, if (settings.useGps) -1 else settings.cityIndex,
                    { settings.useGps = false; settings.cityIndex = it },
                    placeholder = "Your location",
                )
                Button(onClick = requestLocation, modifier = Modifier.padding(bottom = 8.dp)) { Text("Use my location") }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                DropdownField(
                    "Calculation method", CalcMethod.values().map { it.label }, settings.calcMethod,
                    { settings.calcMethod = it },
                )
                SwitchRow("Hanafi Asr (later Asr time)", settings.hanafi, { settings.hanafi = it })
                SwitchRow("24-hour clock", settings.use24h, { settings.use24h = it })
            }
            Text(
                "Times are calculated on your device. Check them against your local mosque timetable.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun angleDiff(a: Float, b: Float): Float = ((a - b + 540f) % 360f) - 180f

@Composable
fun QiblaScreen(settings: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val place = PrayerPlaces.current(settings)
    val bearing = Qibla.bearing(place.lat, place.lon).toFloat()
    val distance = Qibla.distanceKm(place.lat, place.lon)
    var heading by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    val requestLocation = rememberLocationRequest(settings) { }

    DisposableEffect(place.lat, place.lon) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            hasSensor = false
            onDispose { }
        } else {
            val declination = GeomagneticField(place.lat.toFloat(), place.lon.toFloat(), 0f, System.currentTimeMillis()).declination
            val rot = FloatArray(9)
            val ori = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(e: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rot, e.values)
                    SensorManager.getOrientation(rot, ori)
                    val az = (Math.toDegrees(ori[0].toDouble()).toFloat() + declination + 360f) % 360f
                    val d = angleDiff(az, heading)
                    if (abs(d) > 0.4f) heading = (heading + d * 0.2f + 360f) % 360f
                }

                override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sm.unregisterListener(listener) }
        }
    }

    val facing by remember(bearing) { derivedStateOf { abs(angleDiff(bearing, heading)) < 4f } }
    val ring = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Qibla Direction", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (!hasSensor) "This device has no compass sensor. Use the direction below with any compass."
                else if (facing) "You are facing the Qibla" else "Turn until the Kaaba points up",
                color = if (facing && hasSensor) accent else MaterialTheme.colorScheme.onBackground,
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            )
            Box(Modifier.padding(vertical = 24.dp).size(290.dp), contentAlignment = Alignment.Center) {
                // compass dial: turns against the phone so N always points to true north
                Box(Modifier.size(290.dp).graphicsLayer { rotationZ = -heading }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(280.dp)) {
                        val c = Offset(size.width / 2, size.height / 2)
                        val r = size.minDimension / 2 - 6f
                        drawCircle(ring, r, c, style = Stroke(3f))
                        for (i in 0 until 72) {
                            val a = Math.toRadians(i * 5.0)
                            val len = if (i % 6 == 0) 22f else 9f
                            drawLine(
                                ring, Offset(c.x + (r - len) * sin(a).toFloat(), c.y - (r - len) * cos(a).toFloat()),
                                Offset(c.x + r * sin(a).toFloat(), c.y - r * cos(a).toFloat()), if (i % 6 == 0) 3f else 1.5f,
                            )
                        }
                    }
                    Text("N", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp))
                    Text("S", color = ring, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp))
                    Text("E", color = ring, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 28.dp))
                    Text("W", color = ring, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 28.dp))
                    // Qibla marker sits on the dial at the Qibla bearing
                    Box(Modifier.size(290.dp).graphicsLayer { rotationZ = bearing }, contentAlignment = Alignment.TopCenter) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 46.dp)) {
                            Text("🕋", fontSize = 34.sp)
                            Box(Modifier.size(width = 4.dp, height = 70.dp).background(accent))
                        }
                    }
                }
                // fixed marker showing where the phone is pointing
                Box(Modifier.size(width = 3.dp, height = 22.dp).align(Alignment.TopCenter).background(MaterialTheme.colorScheme.onBackground))
            }
            Text("Qibla: ${bearing.toInt()}° from true north", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text("${place.name} • ${"%,d".format(distance.toInt())} km to the Kaaba", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            Button(onClick = requestLocation, modifier = Modifier.padding(top = 16.dp)) { Text("Use my location") }
            Text(
                "Hold the phone flat and away from metal or magnets. Move it in a figure 8 if the compass seems off.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}
