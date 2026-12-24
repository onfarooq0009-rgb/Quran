package com.umarfarooq.quranbook

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

@Composable
private fun SliderField(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 4.dp))
    Slider(
        value = value, onValueChange = onChange, valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

/**
 * The page options. [includeExtras] = true gives the full list used on the Reading Settings screen,
 * false gives the shorter list shown in the reader's "Page Settings" dialog.
 */
@Composable
fun PageOptions(settings: AppSettings, includeExtras: Boolean) {
    val line = MaterialTheme.colorScheme.outline
    Column {
        if (includeExtras) {
            SwitchRow("Show Quick Toolbar", settings.showToolbar, { settings.showToolbar = it })
            HorizontalDivider(color = line)
            SwitchRow("Page Sound", settings.pageSound, { settings.pageSound = it })
            HorizontalDivider(color = line)
            SwitchRow("Night Mode", settings.nightMode, { settings.nightMode = it })
            HorizontalDivider(color = line)
        }
        SwitchRow("Custom Brightness", settings.customBrightness, { settings.customBrightness = it })
        if (settings.customBrightness) {
            SliderField("Adjust Page Brightness", settings.brightness, 0.02f..1f) { settings.brightness = it }
        }
        HorizontalDivider(color = line)
        if (!includeExtras) {
            SwitchRow("Night Mode", settings.nightMode, { settings.nightMode = it })
            HorizontalDivider(color = line)
        }
        SwitchRow("Page Preset", settings.pagePreset, { settings.pagePreset = it })
        DropdownField("Select Page Preset", PageThemes.presetNames, settings.presetIndex, { settings.presetIndex = it }, enabled = settings.pagePreset)
        HorizontalDivider(color = line)
        SwitchRow("Custom Font Color", settings.customFont, { settings.customFont = it })
        DropdownField("Select font color", PageThemes.fontColors.map { it.name }, settings.fontColorIndex, { settings.fontColorIndex = it }, enabled = settings.customFont)
        HorizontalDivider(color = line)
        if (includeExtras) {
            SwitchRow("Page Reflection", settings.reflection, { settings.reflection = it })
            HorizontalDivider(color = line)
        }
        SwitchRow("Page Overlay", settings.overlay, { settings.overlay = it })
        if (settings.overlay) {
            DropdownField("Select overlay color", PageThemes.overlayColors.map { it.name }, settings.overlayColorIndex, { settings.overlayColorIndex = it })
            SliderField("Select overlay intensity", settings.overlayIntensity, 0.05f..0.9f) { settings.overlayIntensity = it }
        }
        if (!includeExtras) {
            HorizontalDivider(color = line)
            SwitchRow("Page Reflection", settings.reflection, { settings.reflection = it })
        }
    }
}

@Composable
fun ReadingSettingsScreen(settings: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Reading Settings", onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Settings will affect \"only the pages\" of The Holy Quran",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            SectionCard { PageOptions(settings, includeExtras = true) }
            SectionCard {
                SwitchRow("Show Latest Bookmark on Top", settings.latestBookmarkTop, { settings.latestBookmarkTop = it })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SwitchRow("Keep Screen On While Reading", settings.keepScreenOn, { settings.keepScreenOn = it })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SwitchRow(
                    "Indo Pak Edition", settings.indoPak,
                    { on ->
                        if (on) settings.indoPak = true
                        else Toast.makeText(ctx, "Only the Indo-Pak edition is available in this version.", Toast.LENGTH_LONG).show()
                    },
                    subtitle = "Some words have different writing style. Both styles are correct and the meaning remains same. Please select your region accordingly.",
                )
            }
            Button(
                onClick = {
                    settings.restorePageDefaults()
                    Toast.makeText(ctx, "Defaults restored", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("Restore Defaults") }
        }
    }
}

@Composable
fun SettingsScreen(settings: AppSettings, onBack: () -> Unit, onNavigate: (Route) -> Unit) {
    val ctx = LocalContext.current
    var showLanguage by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {
            SectionCard {
                NavRow(Icons.Filled.Language, "App Language", "English") { showLanguage = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.Headphones, "Audio Settings") { onNavigate(Route.AudioSettings) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.MenuBook, "Reading Settings") { onNavigate(Route.ReadingSettings) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.Notifications, "Notifications") { onNavigate(Route.Notifications) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SwitchRow("Dark Mode", settings.darkTheme, { settings.darkTheme = it })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.Info, "About Quran App") { onNavigate(Route.About) }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.Share, "Share App") {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Read, listen and learn the Holy Quran: https://play.google.com/store/apps/details?id=${ctx.packageName}")
                    }
                    ctx.startActivity(Intent.createChooser(send, "Share App"))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.StarRate, "Rate Us") {
                    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${ctx.packageName}"))
                    try {
                        ctx.startActivity(market)
                    } catch (e: Exception) {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${ctx.packageName}")))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                NavRow(Icons.Filled.PrivacyTip, "Privacy Policy") {
                    if (AppConfig.PRIVACY_URL.isNotBlank()) {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppConfig.PRIVACY_URL)))
                    } else onNavigate(Route.Privacy)
                }
            }
        }
    }
    if (showLanguage) {
        AlertDialog(
            onDismissRequest = { showLanguage = false },
            title = { Text("App Language") },
            text = { Text("English is selected.\nUrdu will be added in a future update.") },
            confirmButton = { TextButton(onClick = { showLanguage = false }) { Text("OK") } },
        )
    }
}

@Composable
fun AudioSettingsScreen(settings: AppSettings, onBack: () -> Unit) {
    val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Audio Settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionCard {
                Text("Reciter", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
                Text(AppConfig.RECITER, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                DropdownField(
                    "Playback speed", speeds.map { "${it}x" }, speeds.indexOf(settings.audioSpeed).let { if (it < 0) 1 else it },
                    { settings.audioSpeed = speeds[it]; AudioController.setSpeed(speeds[it]) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SwitchRow("Play next surah automatically", settings.audioAutoNext, { settings.audioAutoNext = it })
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SwitchRow("Repeat current surah", settings.audioRepeat, { settings.audioRepeat = it; AudioController.setRepeat(it) })
            }
        }
    }
}

@Composable
fun NotificationsScreen(settings: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var exactOk by remember { mutableStateOf(Reminders.canScheduleExact(ctx)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            settings.prayerAlerts = true
            Reminders.scheduleNext(ctx, settings)
        } else {
            Toast.makeText(ctx, "Notifications are turned off for this app in system settings.", Toast.LENGTH_LONG).show()
        }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Notifications", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionCard {
                SwitchRow(
                    "Prayer time reminders", settings.prayerAlerts,
                    { on ->
                        if (!on) {
                            settings.prayerAlerts = false
                            Reminders.cancel(ctx)
                        } else if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            settings.prayerAlerts = true
                            Reminders.scheduleNext(ctx, settings)
                        }
                    },
                    subtitle = "A notification at each prayer time for the city or location chosen on the Prayer Times screen.",
                )
            }
            if (settings.prayerAlerts && !exactOk) {
                SectionCard {
                    Text(
                        "For on-time alerts, allow \"Alarms & reminders\" for this app. Without it Android may delay reminders by a few minutes.",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 10.dp),
                    )
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 31) {
                            ctx.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")),
                            )
                        }
                        exactOk = Reminders.canScheduleExact(ctx)
                    }) { Text("Open alarm settings") }
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val version = remember {
        try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
        } catch (e: Exception) {
            ""
        }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("About Quran App", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionCard {
                Text("Quran Book", fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                Text("Version $version", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Read the Holy Quran page by page in the Indo-Pak script, listen to the recitation of Mishary Rashid Alafasy, " +
                        "check prayer times and the Qibla direction, and keep your daily dhikr.",
                    fontSize = 15.sp, modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            SectionCard {
                Text("Credits", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
                Text(
                    "Quran pages: quran-online.ca (13-line Indo-Pak Quran).\n" +
                        "Recitation: Mishary Rashid Alafasy, streamed from the Islamic Network audio CDN.\n" +
                        "Arabic font: Amiri Quran (SIL Open Font License).",
                    fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            SectionCard {
                NavRow(Icons.Filled.Info, "Contact: ${AppConfig.CONTACT_EMAIL}") {
                    ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AppConfig.CONTACT_EMAIL}")))
                }
            }
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Privacy Policy", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp)) {
            SectionCard {
                val body = listOf(
                    "This app does not require an account and the developer does not collect, store or sell your personal information.",
                    "Your bookmarks, reading position and settings are stored only on your device.",
                    "Location (optional): if you allow it, your approximate location is used on your device to calculate prayer times and the Qibla direction. It is not sent to the developer.",
                    "Internet: the app downloads Quran page files and streams or downloads recitation audio from third-party servers. Those servers may see your IP address as with any web request.",
                    "Notifications (optional): prayer time reminders are scheduled on your device.",
                    "Contact: ${AppConfig.CONTACT_EMAIL}",
                )
                body.forEach { Text(it, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp)) }
            }
        }
    }
}
