package com.umarfarooq.quranbook

import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private class StyledBmp(val bmp: Bitmap, val key: String)

private fun keyOf(r: PageRef) = r.chapter * 1000L + r.page

private class ToastMsg(val text: String, val positive: Boolean)

@Composable
fun ReaderScreen(settings: AppSettings, start: PageRef, onBack: () -> Unit, onOpenIndex: () -> Unit) {
    val ctx = LocalContext.current
    val index = Library.index
    var cur by remember { mutableStateOf(if (index.isValid(start)) start else PageRef(1, 1)) }
    val pages = remember { mutableStateMapOf<Long, StyledBmp>() }
    val style = settings.pageStyle()
    val widthPx = remember { (ctx.resources.displayMetrics.widthPixels * 1.25f).toInt().coerceIn(900, 1500) }
    var status by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var showBars by remember { mutableStateOf(true) }
    var showPageSettings by remember { mutableStateOf(false) }
    var showGoTo by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<ToastMsg?>(null) }
    val sound = remember { PageSound(ctx) }
    val activity = ctx.findActivity()

    DisposableEffect(Unit) { onDispose { sound.release() } }

    // load the current page and its neighbours in the current style
    LaunchedEffect(cur, style.key, retry) {
        failed = false
        val idx = Library.index
        val wanted = ArrayList<PageRef>()
        wanted += cur
        idx.next(cur)?.let { n1 ->
            wanted += n1
            idx.next(n1)?.let { n2 -> wanted += n2 }
        }
        idx.prev(cur)?.let { wanted += it }
        for (ref in wanted) {
            val have = pages[keyOf(ref)]
            if (have != null && have.key == style.key) continue
            try {
                val file = if (ChapterStore.isReady(ctx, ref.chapter)) {
                    ChapterStore.file(ctx, ref.chapter)
                } else {
                    status = "Getting Para ${ref.chapter}…"
                    ChapterStore.ensure(ctx, ref.chapter) { p -> status = "Downloading Para ${ref.chapter}… ${(p * 100).toInt()}%" }
                }
                status = null
                val count = withContext(Dispatchers.Default) { PageRenderer.pageCount(ref.chapter, file) }
                if (count != Library.index.chapter(ref.chapter).pages) {
                    Library.reportPageCount(ctx, ref.chapter, count)
                    if (!Library.index.isValid(cur)) cur = Library.index.last()
                    if (ref.page > count) continue
                }
                val bmp = withContext(Dispatchers.Default) { PageRenderer.get(ref.chapter, ref.page, file, widthPx, style) }
                pages[keyOf(ref)] = StyledBmp(bmp, style.key)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                status = null
                if (ref == cur) {
                    failed = true
                    break
                }
            }
        }
        val keep = wanted.map { keyOf(it) }.toSet()
        pages.keys.filter { it !in keep }.forEach { pages.remove(it) }
    }

    LaunchedEffect(cur) { settings.remember(cur) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1600)
            toast = null
        }
    }

    DisposableEffect(settings.customBrightness, settings.brightness) {
        val w = activity?.window
        if (w != null) {
            val lp = w.attributes
            lp.screenBrightness = if (settings.customBrightness) settings.brightness.coerceIn(0.02f, 1f)
            else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            w.attributes = lp
        }
        onDispose {
            if (w != null) {
                val lp = w.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = lp
            }
        }
    }

    DisposableEffect(settings.keepScreenOn) {
        val w = activity?.window
        if (settings.keepScreenOn) w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val surah = Library.surahAt(cur)
    val currentBmp = pages[keyOf(cur)]

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            if (showBars) {
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF111111)).padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
                    Column(Modifier.weight(1f)) {
                        Text(surah.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                        Text(
                            "Para ${cur.chapter} • Page ${index.label(cur)} / ${index.textTotal}",
                            color = Color(0xFFB8C7BE), fontSize = 12.sp, maxLines = 1,
                        )
                    }
                    IconButton(onClick = { showGoTo = true }) { Text("#", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                    IconButton(onClick = onOpenIndex) { Icon(Icons.AutoMirrored.Filled.List, "Index", tint = Color.White) }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                CurlBook(
                    current = cur,
                    prevRef = index.prev(cur),
                    nextRef = index.next(cur),
                    bitmapFor = { r -> pages[keyOf(r)]?.bmp },
                    paperColor = style.paper,
                    reflection = settings.reflection,
                    overlayColor = if (settings.overlay) {
                        settings.overlayColor.copy(alpha = settings.overlayIntensity.coerceIn(0.05f, 0.9f)).toArgb()
                    } else null,
                    soundEnabled = settings.pageSound,
                    onSound = { sound.play() },
                    onTurn = { cur = it },
                    onCenterTap = { showBars = !showBars },
                    modifier = Modifier.fillMaxSize(),
                )
                if (currentBmp == null) {
                    Column(
                        Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (failed) {
                            Text(
                                "Could not load this page.\nCheck your internet connection and try again.",
                                color = Color(0xFF222222), textAlign = TextAlign.Center,
                            )
                            TextButton(onClick = { retry++ }) { Text("Retry") }
                        } else {
                            CircularProgressIndicator(color = Palette.Green)
                            if (status != null) Text(status!!, color = Color(0xFF222222), modifier = Modifier.padding(top = 10.dp))
                        }
                    }
                } else if (status != null) {
                    Text(
                        status!!, color = Color.White, fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.TopCenter).background(Color(0xAA000000), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                toast?.let { t ->
                    Text(
                        t.text, color = Color.White, fontSize = 13.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .background(if (t.positive) Color(0xFF1B8A2E) else Color(0xFFB71C1C)).padding(vertical = 9.dp),
                    )
                }
            }
            if (settings.showToolbar) {
                Row(
                    Modifier.fillMaxWidth().background(Color.Black).height(56.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { showPageSettings = true }) { Icon(Icons.Filled.Settings, "Page settings", tint = Color.White) }
                    IconButton(onClick = {
                        settings.overlay = !settings.overlay
                        toast = ToastMsg(if (settings.overlay) "Overlay activated" else "Overlay deactivated", settings.overlay)
                    }) { Icon(Icons.Filled.Layers, "Overlay", tint = if (settings.overlay) Palette.Gold else Color.White) }
                    IconButton(onClick = {
                        settings.pageSound = !settings.pageSound
                        toast = ToastMsg(if (settings.pageSound) "Sound On" else "Sound Off", settings.pageSound)
                    }) {
                        Icon(
                            if (settings.pageSound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            "Page sound", tint = Color.White,
                        )
                    }
                    IconButton(onClick = {
                        settings.nightMode = !settings.nightMode
                        toast = ToastMsg(if (settings.nightMode) "Night Mode activated" else "Night Mode deactivated", settings.nightMode)
                    }) { Icon(Icons.Filled.DarkMode, "Night mode", tint = if (settings.nightMode) Palette.Gold else Color.White) }
                    IconButton(onClick = {
                        val added = settings.toggleBookmark(cur)
                        toast = ToastMsg(if (added) "Bookmark added" else "Bookmark removed", added)
                    }) { Icon(Icons.Filled.LocalOffer, "Bookmark", tint = if (settings.isBookmarked(cur)) Palette.Gold else Color.White) }
                }
            }
        }
    }

    if (showPageSettings) {
        Dialog(onDismissRequest = { showPageSettings = false }) {
            QuranTheme(dark = false) {
                Column(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Palette.GreenDark).padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.Settings, null, tint = Color.White, modifier = Modifier.size(40.dp))
                    Text("Page Settings", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
                    Column(
                        Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE6F2EA)).padding(horizontal = 12.dp, vertical = 4.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        PageOptions(settings, includeExtras = false)
                    }
                }
            }
        }
    }

    if (showGoTo) {
        GoToPageDialog(onDismiss = { showGoTo = false }, onGo = {
            showGoTo = false
            cur = it
        })
    }
}

@Composable
fun GoToPageDialog(onDismiss: () -> Unit, onGo: (PageRef) -> Unit) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val total = Library.index.textTotal

    fun submit() {
        val ref = text.toIntOrNull()?.let { Library.index.fromPrinted(it) }
        if (ref == null) error = true else onGo(ref)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go to page") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter(Char::isDigit).take(4)
                        error = false
                    },
                    singleLine = true,
                    label = { Text("Page (1 – $total)") },
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                )
                if (error) Text("Enter a page from 1 to $total", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = { TextButton(onClick = { submit() }) { Text("Go") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
