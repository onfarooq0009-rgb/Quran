package com.umarfarooq.quranbook

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

object Palette {
    val GreenDark = Color(0xFF0B5D34)
    val Green = Color(0xFF0F7A43)
    val GreenSoft = Color(0xFFE3F1E8)
    val Gold = Color(0xFFD4A537)
    val Night = Color(0xFF06291B)
}

val ArabicFont = FontFamily(Font(R.font.amiri_quran))

@Composable
fun QuranTheme(dark: Boolean, content: @Composable () -> Unit) {
    val scheme = if (dark) {
        darkColorScheme(
            primary = Color(0xFF3DBE7A), onPrimary = Color(0xFF00210F),
            primaryContainer = Color(0xFF14412A), onPrimaryContainer = Color(0xFFCFF2DC),
            secondary = Palette.Gold, background = Color(0xFF0F1613), onBackground = Color(0xFFE3EAE5),
            surface = Color(0xFF16211B), onSurface = Color(0xFFE3EAE5),
            surfaceVariant = Color(0xFF1E2B24), onSurfaceVariant = Color(0xFFB8C7BE),
            outline = Color(0xFF4B5C53),
        )
    } else {
        lightColorScheme(
            primary = Palette.Green, onPrimary = Color.White,
            primaryContainer = Palette.GreenSoft, onPrimaryContainer = Palette.GreenDark,
            secondary = Palette.Gold, background = Color(0xFFF5F8F6), onBackground = Color(0xFF14211A),
            surface = Color.White, onSurface = Color(0xFF14211A),
            surfaceVariant = Color(0xFFEEF3F0), onSurfaceVariant = Color(0xFF52615A),
            outline = Color(0xFFC3D0C8),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
