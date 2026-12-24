package com.umarfarooq.quranbook

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun MoreTile(title: String, bg: Color, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(bg).clickable(onClick = onClick).padding(vertical = 18.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(52.dp), contentAlignment = Alignment.Center) { icon() }
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = Color(0xFF1B2A22), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
fun MoreTab(onNavigate: (Route) -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("More", onBack = null)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MoreTile("Prayer Times", Color(0xFFCFE6F5), Modifier.weight(1f), { onNavigate(Route.Prayer) }) {
                    Icon(Icons.Filled.AccessTime, null, tint = Color(0xFF0F7A43), modifier = Modifier.size(44.dp))
                }
                MoreTile("Qibla Direction", Color(0xFFDDD6F5), Modifier.weight(1f), { onNavigate(Route.Qibla) }) {
                    Icon(Icons.Filled.Explore, null, tint = Color(0xFF3F6FD1), modifier = Modifier.size(46.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MoreTile("Daily Dua", Color(0xFFFBE6B8), Modifier.weight(1f), { onNavigate(Route.Duas) }) { Text("🤲", fontSize = 40.sp) }
                MoreTile("99 Names\nof Allah", Color(0xFFFBE3A6), Modifier.weight(1f), { onNavigate(Route.Names) }) {
                    Text("الأسماء", fontFamily = ArabicFont, fontSize = 34.sp, color = Color(0xFF6B4A00))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MoreTile("Tasbih Counter", Color(0xFFD7E8F6), Modifier.weight(1f), { onNavigate(Route.Tasbih) }) { Text("📿", fontSize = 40.sp) }
                MoreTile("Islamic Quotes", Color(0xFFD9DEF7), Modifier.weight(1f), { onNavigate(Route.Quotes) }) {
                    Text("❝", fontSize = 44.sp, color = Color(0xFF3949AB))
                }
            }
            Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(18.dp))) {
                MosqueScene(Modifier.fillMaxSize())
                Text(
                    "May Allah\naccept our prayers\nAmeen", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 26.dp),
                )
            }
        }
    }
}

@Composable
fun DuaScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val duas = remember { Content.duas(ctx) }
    var openIndex by remember { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Daily Dua", onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(duas.size) { i ->
                val d = duas[i]
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
                        .clickable { openIndex = if (openIndex == i) -1 else i }.padding(16.dp),
                ) {
                    Text(d.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    if (openIndex == i) {
                        Text(
                            d.arabic, fontFamily = ArabicFont, fontSize = 26.sp, lineHeight = 46.sp, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                        )
                        if (d.translit.isNotBlank()) {
                            Text(d.translit, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp))
                        }
                        Text(d.meaning, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 8.dp))
                        Text(d.source, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun NamesScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("99 Names of Allah", onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Content.names, key = { it.n }) { n ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SurahBadge(n.n, 40)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(n.translit, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(n.meaning, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(n.arabic, fontFamily = ArabicFont, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun TasbihScreen(settings: AppSettings, onBack: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val target = settings.tasbihTarget
    val count = settings.tasbihCount
    val ringColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Tasbih Counter", onBack)
        Column(Modifier.weight(1f).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf(33, 99, 100, 1000).forEach { t ->
                    Chip(t.toString(), target == t) {
                        settings.tasbihTarget = t
                        settings.tasbihCount = 0
                    }
                }
            }
            Text("Rounds completed: ${settings.tasbihRounds}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
            Box(
                Modifier.padding(vertical = 22.dp).size(260.dp).clip(CircleShape).clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val next = settings.tasbihCount + 1
                    if (next >= settings.tasbihTarget) {
                        settings.tasbihCount = 0
                        settings.tasbihRounds = settings.tasbihRounds + 1
                    } else settings.tasbihCount = next
                },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 16f
                    val s = Size(size.width - stroke, size.height - stroke)
                    drawArc(trackColor, 0f, 360f, false, Offset(stroke / 2, stroke / 2), s, style = Stroke(stroke))
                    drawArc(ringColor, -90f, 360f * count / target.coerceAtLeast(1), false, Offset(stroke / 2, stroke / 2), s, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(count.toString(), fontSize = 64.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Text("of $target", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("tap", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { settings.tasbihCount = (settings.tasbihCount - 1).coerceAtLeast(0) }) { Text("Undo") }
                OutlinedButton(onClick = {
                    settings.tasbihCount = 0
                    settings.tasbihRounds = 0
                }) { Text("Reset") }
            }
        }
    }
}

@Composable
fun QuotesScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val quotes = remember { Content.quotes(ctx) }
    var i by remember { mutableIntStateOf(0) }
    val q = quotes[i]
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Islamic Quotes", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("❝", fontSize = 40.sp, color = MaterialTheme.colorScheme.primary)
                if (q.arabic.isNotBlank()) {
                    Text(
                        q.arabic, fontFamily = ArabicFont, fontSize = 24.sp, lineHeight = 42.sp, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                Text(q.text, fontSize = 18.sp, lineHeight = 27.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface)
                Text(q.source, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp), textAlign = TextAlign.Center)
            }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { i = (i - 1 + quotes.size) % quotes.size }) { Text("Previous") }
                Button(onClick = { i = (i + 1) % quotes.size }) { Text("Next") }
            }
            Text("${i + 1} / ${quotes.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@Composable
fun DownloadsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    val progress = remember { mutableStateMapOf<Int, Float>() }
    val ready = remember(tick) { (1..30).map { ChapterStore.isReady(ctx, it) } }
    val audio = remember(tick) { AudioDownloads.downloadedSurahs(ctx) }

    fun download(n: Int) {
        if (progress.containsKey(n)) return
        progress[n] = 0f
        scope.launch(Dispatchers.IO) {
            try {
                ChapterStore.ensure(ctx, n) { progress[n] = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { Toast.makeText(ctx, "Could not download Para $n. Check your connection.", Toast.LENGTH_LONG).show() }
            }
            progress.remove(n)
            tick++
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Downloads", onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Quran pages (30 paras)", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    TextButton(onClick = {
                        (1..30).filter { !ChapterStore.isReady(ctx, it) }.forEach { download(it) }
                    }) { Text("Download all") }
                }
            }
            items((1..30).toList()) { n ->
                val isReady = ready[n - 1]
                val p = progress[n]
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Para $n", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                when {
                                    p != null -> "Downloading… ${(p * 100).toInt()}%"
                                    isReady -> "Ready • " + Formatter.formatShortFileSize(ctx, ChapterStore.sizeBytes(ctx, n))
                                    ChapterStore.isBundled(ctx, n) -> "Included in the app"
                                    else -> "Not downloaded"
                                },
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (p == null) {
                            if (isReady) {
                                IconButton(onClick = {
                                    ChapterStore.delete(ctx, n)
                                    tick++
                                }) { Icon(Icons.Filled.Delete, "Delete", tint = Color(0xFFD32F2F)) }
                            } else {
                                IconButton(onClick = { download(n) }) { Icon(Icons.Filled.Download, "Download", tint = MaterialTheme.colorScheme.primary) }
                            }
                        }
                    }
                    if (p != null) LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
            }
            item {
                Text(
                    "Audio recitations", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
                )
                if (audio.isEmpty()) {
                    Text("No audio downloaded yet. Open a surah in the player and tap Download.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(audio) { n ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(Library.surah(n).name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(Formatter.formatShortFileSize(ctx, AudioDownloads.file(ctx, n).length()), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        AudioDownloads.delete(ctx, n)
                        tick++
                    }) { Icon(Icons.Filled.Delete, "Delete", tint = Color(0xFFD32F2F)) }
                }
            }
        }
    }
}
