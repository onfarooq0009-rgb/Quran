package com.umarfarooq.quranbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val settings = AppSettings(this)
        AudioController.init(this, settings)
        Reminders.ensureChannel(this)
        if (settings.prayerAlerts) Reminders.scheduleNext(this, settings)
        setContent {
            QuranTheme(dark = settings.darkTheme) { AppRoot(settings) }
        }
    }
}
