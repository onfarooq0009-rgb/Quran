package com.umarfarooq.quranbook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

private fun pageText(pos: SurahPos): String {
    val label = Library.index.label(PageRef(pos.chapter, pos.page))
    return if (pos.exact) "Page $label" else "≈ Page $label"
}

@Composable
private fun SurahRow(s: SurahInfo, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    val pos = Library.position(s.n)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SurahBadge(s.n)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(s.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "(${if (s.makki) "Makki" else "Madani"} • ${s.ayahs} Ayahs)",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Juz ${pos.chapter} • ${pageText(pos)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(s.arabic, fontFamily = ArabicFont, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 6.dp))
        trailing()
    }
}

@Composable
private fun PlayButton(onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.PlayArrow, "Play", tint = MaterialTheme.colorScheme.primary) }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, bg: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(bg), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Text(label, fontSize = 12.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun HomeScreen(
    settings: AppSettings,
    onOpenReader: (PageRef) -> Unit,
    onNavigate: (Route) -> Unit,
    onTab: (Int) -> Unit,
    onPlay: (Int) -> Unit,
) {
    val last = settings.lastRef
    val surah = Library.surahAt(last)
    val index = Library.index
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth().background(
                Brush.verticalGradient(listOf(Palette.GreenDark, Palette.Green)),
                RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp),
            ),
        ) {
            MosqueScene(
                Modifier.align(Alignment.TopEnd).padding(end = 0.dp, top = 24.dp).size(width = 190.dp, height = 110.dp).alpha(0.85f),
            )
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Assalamu Alaikum", color = Color(0xFFD8EBDF), fontSize = 15.sp)
                        Text("Muslim", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onNavigate(Route.Settings) }) { Icon(Icons.Filled.Settings, "Settings", tint = Color.White) }
                }
                Box(
                    Modifier.padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0A4E2C), Color(0xFF148A4D))))
                        .clickable { onOpenReader(last) }.padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BookArt(Modifier.size(width = 84.dp, height = 56.dp))
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text("Continue Reading", color = Color(0xFFD8EBDF), fontSize = 12.sp)
                            Text(surah.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("Para ${last.chapter} • Page ${index.label(last)}", color = Color(0xFFD8EBDF), fontSize = 12.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Color.White)
                    }
                }
            }
        }
        Text(
            "Quick Access", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 18.dp, top = 18.dp, bottom = 10.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            QuickTile("Read\nQuran", Icons.Filled.MenuBook, Color(0xFF29B6F6), Modifier.weight(1f)) { onOpenReader(last) }
            QuickTile("Listen\nAudio", Icons.Filled.Headphones, Color(0xFF9575CD), Modifier.weight(1f)) { onTab(2) }
            QuickTile("Bookmarks", Icons.Filled.Star, Color(0xFFFFA726), Modifier.weight(1f)) { onNavigate(Route.Bookmarks) }
            QuickTile("Downloads", Icons.Filled.Download, Color(0xFF2E9E5B), Modifier.weight(1f)) { onNavigate(Route.Downloads) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Popular Surahs", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text("See All ›", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, modifier = Modifier.clickable { onTab(1) })
        }
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2).forEach { n ->
                val s = Library.surah(n)
                SurahRow(s, onClick = { onOpenReader(Library.refOf(n)) }) { PlayButton { onPlay(n) } }
            }
            // Ayat-ul-Kursi (2:255) is the opening of Para 3, so it is on the first pages of that chapter
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
                    .clickable { onOpenReader(PageRef(3, 1)) }.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SurahBadge(255)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("Ayat-ul-Kursi", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text("(2:255) • Juz 3", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
fun QuranTab(onOpen: (PageRef) -> Unit, onPlay: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var goTo by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar(if (tab == 0) "Surahs" else "Juz Index", onBack = null) {
            if (tab == 0) {
                IconButton(onClick = {
                    searching = !searching
                    if (!searching) query = ""
                }) { Icon(Icons.Filled.Search, "Search", tint = Color.White) }
            }
            IconButton(onClick = { goTo = true }) { Text("#", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Surahs", tab == 0) { tab = 0 }
            Chip("Juz", tab == 1) { tab = 1 }
            if (tab == 0) {
                Spacer(Modifier.weight(1f))
                Chip("All", filter == 0) { filter = 0 }
                Chip("Makki", filter == 1) { filter = 1 }
                Chip("Madani", filter == 2) { filter = 2 }
            }
        }
        if (tab == 0 && searching) {
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true, placeholder = { Text("Search surah") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            )
        }
        if (tab == 0) {
            val q = query.trim()
            val list = Library.surahs.filter { s ->
                (filter == 0 || (filter == 1 && s.makki) || (filter == 2 && !s.makki)) &&
                    (q.isEmpty() || s.name.contains(q, true) || s.meaning.contains(q, true) || s.arabic.contains(q) || s.n.toString() == q)
            }
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { it.n }) { s ->
                    SurahRow(s, onClick = { onOpen(Library.refOf(s.n)) }) { PlayButton { onPlay(s.n) } }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(JuzData.all, key = { it.n }) { j ->
                    val ch = Library.index.chapter(j.n)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface)
                            .clickable { onOpen(PageRef(j.n, 1)) }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SurahBadge(j.n)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text("Juz ${j.n}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(j.name, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Page ${ch.start}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(j.arabic, fontFamily = ArabicFont, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    if (goTo) GoToPageDialog(onDismiss = { goTo = false }, onGo = {
        goTo = false
        onOpen(it)
    })
}

@Composable
fun BookmarksScreen(settings: AppSettings, onBack: () -> Unit, onOpen: (PageRef) -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val list = settings.sortedBookmarks()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Bookmarks", onBack) {
            if (list.isNotEmpty()) IconButton(onClick = { confirmClear = true }) { Icon(Icons.Filled.Delete, "Delete all", tint = Color.White) }
        }
        if (list.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "No bookmarks yet.\nTap the tag icon while reading to save a page.",
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(30.dp),
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                items(list, key = { "${it.chapter}/${it.page}" }) { b ->
                    val ref = PageRef(b.chapter, b.page)
                    val s = Library.surahAt(ref)
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(ref) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SurahBadge(s.n, 48)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(s.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text("Para ${b.chapter} • Page ${Library.index.label(ref)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            if (b.time > 0) {
                                Text(
                                    DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(b.time)),
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { settings.removeBookmark(b) }) { Icon(Icons.Filled.Delete, "Delete", tint = Color(0xFFD32F2F)) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Delete all bookmarks?") },
            text = { Text("This removes every saved page.") },
            confirmButton = {
                TextButton(onClick = {
                    settings.clearBookmarks()
                    confirmClear = false
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}
