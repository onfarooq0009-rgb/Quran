package com.umarfarooq.quranbook

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val starSpots = listOf(
    0.08f to 0.10f, 0.18f to 0.22f, 0.30f to 0.07f, 0.42f to 0.18f, 0.55f to 0.09f, 0.66f to 0.24f,
    0.76f to 0.08f, 0.88f to 0.19f, 0.94f to 0.06f, 0.12f to 0.36f, 0.35f to 0.31f, 0.82f to 0.34f,
)

private fun DrawScope.crescent(cx: Float, cy: Float, r: Float, color: Color) {
    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
    val cut = Path().apply { addOval(Rect(cx - r * 0.62f, cy - r * 1.05f, cx + r * 1.28f, cy + r * 0.85f)) }
    val moon = Path.combine(PathOperation.Difference, outer, cut)
    drawPath(moon, color)
}

private fun DrawScope.dome(cx: Float, baseY: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx - r, baseY)
        arcTo(Rect(cx - r, baseY - r, cx + r, baseY + r), 180f, 180f, false)
        close()
    }
    drawPath(p, color)
    drawRect(color, Offset(cx - 1.5f, baseY - r * 1.28f), Size(3f, r * 0.3f))
    drawCircle(color, 3.5f, Offset(cx, baseY - r * 1.3f))
}

private fun DrawScope.minaret(cx: Float, baseY: Float, w: Float, h: Float, color: Color, glow: Color) {
    drawRect(color, Offset(cx - w / 2, baseY - h), Size(w, h))
    drawRect(color, Offset(cx - w * 0.8f, baseY - h * 0.72f), Size(w * 1.6f, w * 0.45f))
    val cap = Path().apply {
        moveTo(cx - w * 0.75f, baseY - h)
        lineTo(cx, baseY - h - w * 2.4f)
        lineTo(cx + w * 0.75f, baseY - h)
        close()
    }
    drawPath(cap, color)
    drawRect(glow, Offset(cx - w * 0.14f, baseY - h * 0.9f), Size(w * 0.28f, w * 0.7f))
}

/** A night sky with a crescent, stars and a mosque. Drawn with code so the app needs no image files. */
@Composable
fun MosqueScene(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF071B2E), Color(0xFF0E4A4A), Color(0xFF1B7A5A)), 0f, h))
        starSpots.forEachIndexed { i, (x, y) -> drawCircle(Color(0xFFFFF3C4), if (i % 3 == 0) 2.6f else 1.6f, Offset(x * w, y * h)) }
        crescent(w * 0.5f, h * 0.2f, h * 0.11f, Color(0xFFF6D777))
        val dark = Color(0xFF06241C)
        val glow = Color(0xFFFFD66B)
        val base = h * 0.97f
        minaret(w * 0.12f, base, w * 0.04f, h * 0.5f, dark, glow)
        minaret(w * 0.88f, base, w * 0.04f, h * 0.5f, dark, glow)
        minaret(w * 0.27f, base, w * 0.025f, h * 0.3f, dark, glow)
        minaret(w * 0.73f, base, w * 0.025f, h * 0.3f, dark, glow)
        drawRect(dark, Offset(w * 0.3f, base - h * 0.2f), Size(w * 0.4f, h * 0.2f))
        dome(w * 0.5f, base - h * 0.2f, w * 0.14f, dark)
        dome(w * 0.34f, base - h * 0.2f, w * 0.05f, dark)
        dome(w * 0.66f, base - h * 0.2f, w * 0.05f, dark)
        drawRect(dark, Offset(0f, base - h * 0.05f), Size(w, h * 0.08f))
        for (i in 0 until 5) {
            val x = w * (0.35f + i * 0.075f)
            drawRoundRect(glow, Offset(x, base - h * 0.14f), Size(w * 0.03f, h * 0.1f), androidx.compose.ui.geometry.CornerRadius(w * 0.015f))
        }
    }
}

/** An open book on a stand, used on the splash screen and the "continue reading" card. */
@Composable
fun BookArt(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val wood = Color(0xFF6B3F1D)
        val stand = Path().apply {
            moveTo(w * 0.2f, h * 0.98f); lineTo(w * 0.5f, h * 0.7f); lineTo(w * 0.8f, h * 0.98f)
            lineTo(w * 0.72f, h * 0.98f); lineTo(w * 0.5f, h * 0.8f); lineTo(w * 0.28f, h * 0.98f); close()
        }
        drawPath(stand, wood)
        val cover = Path().apply {
            moveTo(w * 0.02f, h * 0.3f); lineTo(w * 0.5f, h * 0.45f); lineTo(w * 0.98f, h * 0.3f)
            lineTo(w * 0.98f, h * 0.78f); lineTo(w * 0.5f, h * 0.9f); lineTo(w * 0.02f, h * 0.78f); close()
        }
        drawPath(cover, Color(0xFF3E2410))
        val left = Path().apply {
            moveTo(w * 0.06f, h * 0.26f); lineTo(w * 0.49f, h * 0.4f); lineTo(w * 0.49f, h * 0.82f); lineTo(w * 0.06f, h * 0.7f); close()
        }
        val right = Path().apply {
            moveTo(w * 0.94f, h * 0.26f); lineTo(w * 0.51f, h * 0.4f); lineTo(w * 0.51f, h * 0.82f); lineTo(w * 0.94f, h * 0.7f); close()
        }
        val paper = Brush.horizontalGradient(listOf(Color(0xFFF4E3B8), Color(0xFFFFF6DA), Color(0xFFF4E3B8)))
        drawPath(left, paper)
        drawPath(right, paper)
        val ink = Color(0x553E2410)
        for (i in 0 until 6) {
            val t = 0.46f + i * 0.045f
            drawLine(ink, Offset(w * 0.11f, h * (t - 0.12f)), Offset(w * 0.45f, h * (t - 0.01f)), 2f)
            drawLine(ink, Offset(w * 0.89f, h * (t - 0.12f)), Offset(w * 0.55f, h * (t - 0.01f)), 2f)
        }
    }
}

@Composable
fun SplashScreen() {
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF03150F), Palette.GreenDark))),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            MosqueScene(
                Modifier.padding(top = 56.dp, start = 40.dp, end = 40.dp).fillMaxWidth().height(300.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 140.dp, topEnd = 140.dp, bottomStart = 14.dp, bottomEnd = 14.dp)),
            )
            BookArt(Modifier.padding(top = 14.dp).size(width = 170.dp, height = 96.dp))
            Text("Quran", color = Color(0xFFFFF3D1), fontSize = 52.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Serif)
            Text("Read • Listen • Learn", color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
            Box(Modifier.padding(top = 16.dp).fillMaxWidth(0.5f).height(2.dp).background(Palette.Gold))
            CircularProgressIndicator(Modifier.padding(top = 22.dp).size(30.dp), color = Palette.Gold, strokeWidth = 3.dp)
            Text("Loading...", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
