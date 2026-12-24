package com.umarfarooq.quranbook

import android.content.ComponentName
import android.content.Context
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Plays the recitation in the background with a media notification. */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).setUsage(C.USAGE_MEDIA).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.let {
            it.player.release()
            it.release()
        }
        session = null
        super.onDestroy()
    }
}

object AudioDownloads {
    private fun dir(ctx: Context) = File(ctx.filesDir, "audio").apply { mkdirs() }

    fun file(ctx: Context, surah: Int) = File(dir(ctx), "%03d.mp3".format(surah))

    fun isDownloaded(ctx: Context, surah: Int): Boolean = file(ctx, surah).let { it.exists() && it.length() > 10_000 }

    fun downloadedSurahs(ctx: Context): List<Int> = (1..114).filter { isDownloaded(ctx, it) }

    fun delete(ctx: Context, surah: Int) {
        file(ctx, surah).delete()
    }

    /** Tries each audio source in turn. Call from a background coroutine. */
    suspend fun download(ctx: Context, surah: Int, onProgress: (Float) -> Unit) {
        var last: Exception? = null
        for (url in AppConfig.audioUrls(surah)) {
            val target = file(ctx, surah)
            val tmp = File(target.parentFile, target.name + ".tmp")
            try {
                tmp.delete()
                ChapterStore.download(url, tmp, onProgress)
                if (tmp.length() < 10_000) throw IOException("File too small")
                target.delete()
                if (!tmp.renameTo(target)) throw IOException("Could not save the audio")
                return
            } catch (e: CancellationException) {
                tmp.delete()
                throw e
            } catch (e: Exception) {
                tmp.delete()
                last = e
            }
        }
        throw last ?: IOException("Download failed")
    }
}

/** App-side handle to the playback service. All state is Compose state so screens update by themselves. */
object AudioController {
    private var controller: MediaController? = null
    private var connecting = false
    private val pending = ArrayList<(MediaController) -> Unit>()
    private val handler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var settings: AppSettings? = null
    private var sources: List<String> = emptyList()
    private var sourceIndex = 0
    private var sleepAt = 0L
    private var ticking = false

    var surah by mutableIntStateOf(0)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var buffering by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    var repeatOne by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var sleepRemainingMs by mutableLongStateOf(0L)
        private set

    fun init(ctx: Context, s: AppSettings) {
        appContext = ctx.applicationContext
        settings = s
        speed = s.audioSpeed
        repeatOne = s.audioRepeat
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onPlaybackStateChanged(state: Int) {
            buffering = state == Player.STATE_BUFFERING
            if (state == Player.STATE_READY) {
                error = null
                controller?.duration?.let { if (it > 0) durationMs = it }
            }
            if (state == Player.STATE_ENDED) onEnded()
        }

        override fun onPlayerError(e: PlaybackException) {
            sourceIndex++
            startCurrent()
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            val c = controller
            if (c != null) {
                positionMs = c.currentPosition.coerceAtLeast(0L)
                val d = c.duration
                if (d > 0) durationMs = d
                if (sleepAt > 0L) {
                    val left = sleepAt - System.currentTimeMillis()
                    if (left <= 0L) {
                        c.pause()
                        sleepAt = 0L
                        sleepRemainingMs = 0L
                    } else sleepRemainingMs = left
                }
            }
            handler.postDelayed(this, 500)
        }
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) {
            block(c)
            return
        }
        pending += block
        if (connecting) return
        val ctx = appContext ?: return
        connecting = true
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            connecting = false
            try {
                val mc = future.get()
                controller = mc
                mc.addListener(listener)
                pending.toList().forEach { it(mc) }
            } catch (e: Exception) {
                error = "Audio is not available right now."
            }
            pending.clear()
            if (!ticking) {
                ticking = true
                handler.post(ticker)
            }
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun onEnded() {
        val s = settings
        if (!repeatOne && s != null && s.audioAutoNext && surah in 1..113) play(surah + 1)
    }

    fun play(n: Int) {
        val ctx = appContext ?: return
        surah = n
        settings?.lastAudioSurah = n
        error = null
        positionMs = 0L
        durationMs = 0L
        val list = ArrayList<String>()
        val local = AudioDownloads.file(ctx, n)
        if (AudioDownloads.isDownloaded(ctx, n)) list += Uri.fromFile(local).toString()
        list += AppConfig.audioUrls(n)
        sources = list
        sourceIndex = 0
        startCurrent()
    }

    private fun startCurrent() {
        val n = surah
        val uri = sources.getOrNull(sourceIndex)
        if (uri == null) {
            error = "Could not play this recitation. Check your internet connection."
            isPlaying = false
            buffering = false
            return
        }
        withController { c ->
            val item = MediaItem.Builder()
                .setUri(uri)
                .setMediaId("surah-$n")
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(Library.surah(n).name).setArtist(AppConfig.RECITER).build(),
                )
                .build()
            c.setMediaItem(item)
            c.repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            c.setPlaybackSpeed(speed)
            c.prepare()
            c.play()
        }
    }

    fun toggle() {
        if (surah == 0) {
            play((settings?.lastAudioSurah ?: 1).coerceIn(1, 114))
            return
        }
        withController { c ->
            if (c.isPlaying) c.pause()
            else {
                if (c.mediaItemCount == 0) {
                    startCurrent()
                    return@withController
                }
                if (c.playbackState == Player.STATE_ENDED) c.seekTo(0)
                if (c.playbackState == Player.STATE_IDLE) c.prepare()
                c.play()
            }
        }
    }

    fun seekTo(ms: Long) {
        positionMs = ms
        withController { it.seekTo(ms) }
    }

    fun next() {
        if (surah in 1..113) play(surah + 1)
    }

    fun previous() {
        if (surah > 1) play(surah - 1)
    }

    fun setSpeed(v: Float) {
        speed = v
        controller?.setPlaybackSpeed(v)
    }

    fun setRepeat(on: Boolean) {
        repeatOne = on
        controller?.repeatMode = if (on) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun setSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            sleepAt = 0L
            sleepRemainingMs = 0L
        } else {
            sleepAt = System.currentTimeMillis() + minutes * 60_000L
            sleepRemainingMs = minutes * 60_000L
        }
    }
}

private fun fmt(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}

@Composable
fun AudioTab(onOpenPlayer: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Audio Quran", onBack = null)
        Text(
            "Reciter: ${AppConfig.RECITER}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp, 0.dp, 14.dp, 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Library.surahs, key = { it.n }) { s ->
                val current = AudioController.surah == s.n
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .clickable {
                            if (!current) AudioController.play(s.n)
                            onOpenPlayer()
                        }.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SurahBadge(s.n)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(s.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text("${s.ayahs} Ayahs", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(s.arabic, fontFamily = ArabicFont, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 8.dp))
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable {
                            if (current) AudioController.toggle() else AudioController.play(s.n)
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (current && AudioController.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            "Play", tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniPlayer(onClick: () -> Unit) {
    if (AudioController.surah == 0) return
    val s = Library.surah(AudioController.surah)
    Row(
        Modifier.fillMaxWidth().background(Palette.GreenDark).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(s.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
            Text(
                if (AudioController.error != null) "Playback problem" else AppConfig.RECITER,
                color = Color(0xFFD8EBDF), fontSize = 12.sp, maxLines = 1,
            )
        }
        if (AudioController.buffering) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        IconButton(onClick = { AudioController.toggle() }) {
            Icon(if (AudioController.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play or pause", tint = Color.White)
        }
    }
}

@Composable
fun PlayerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val n = AudioController.surah.coerceAtLeast(1)
    val s = Library.surah(n)
    var dragging by remember { mutableStateOf<Float?>(null) }
    var showSleep by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    val downloaded = remember(n, tick) { AudioDownloads.isDownloaded(ctx, n) }
    val duration = AudioController.durationMs.coerceAtLeast(1L)
    val position = dragging ?: AudioController.positionMs.toFloat()

    // Android 13+ needs this permission to show the media notification (playback works without it)
    val notifyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GreenTopBar("Audio Player", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            MosqueScene(Modifier.padding(top = 16.dp).fillMaxWidth().height(230.dp).clip(RoundedCornerShape(16.dp)))
            Text(s.name, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(top = 16.dp))
            Text(s.arabic, fontFamily = ArabicFont, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
            Text(AppConfig.RECITER, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AudioController.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            }
            Slider(
                value = position.coerceIn(0f, duration.toFloat()),
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    dragging?.let { AudioController.seekTo(it.toLong()) }
                    dragging = null
                },
                valueRange = 0f..duration.toFloat(),
                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(top = 10.dp),
            )
            Row(Modifier.fillMaxWidth()) {
                Text(fmt(position.toLong()), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(if (AudioController.durationMs > 0) fmt(AudioController.durationMs) else "--:--", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                IconButton(onClick = { AudioController.previous() }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Previous", modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onBackground)
                }
                Box(
                    Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable { AudioController.toggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (AudioController.buffering && !AudioController.isPlaying) {
                        CircularProgressIndicator(Modifier.size(34.dp), color = Color.White, strokeWidth = 3.dp)
                    } else {
                        Icon(
                            if (AudioController.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play or pause",
                            tint = Color.White, modifier = Modifier.size(42.dp),
                        )
                    }
                }
                IconButton(onClick = { AudioController.next() }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Filled.SkipNext, "Next", modifier = Modifier.size(34.dp), tint = MaterialTheme.colorScheme.onBackground)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionCard(
                    if (AudioController.repeatOne) Icons.Filled.RepeatOne else Icons.Filled.Repeat, "Repeat",
                    active = AudioController.repeatOne, modifier = Modifier.weight(1f),
                ) {
                    val on = !AudioController.repeatOne
                    AudioController.setRepeat(on)
                }
                ActionCard(
                    Icons.Filled.Timer,
                    if (AudioController.sleepRemainingMs > 0) fmt(AudioController.sleepRemainingMs) else "Sleep Timer",
                    active = AudioController.sleepRemainingMs > 0, modifier = Modifier.weight(1f),
                ) { showSleep = true }
                ActionCard(
                    if (downloaded) Icons.Filled.Check else Icons.Filled.Download,
                    when {
                        progress != null -> "${((progress ?: 0f) * 100).toInt()}%"
                        downloaded -> "Downloaded"
                        else -> "Download"
                    },
                    active = downloaded, modifier = Modifier.weight(1f),
                ) {
                    if (progress != null) return@ActionCard
                    if (downloaded) {
                        AudioDownloads.delete(ctx, n)
                        tick++
                    } else {
                        progress = 0f
                        scope.launch(Dispatchers.IO) {
                            try {
                                AudioDownloads.download(ctx, n) { progress = it }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) { Toast.makeText(ctx, "Download failed. Check your connection.", Toast.LENGTH_LONG).show() }
                            }
                            progress = null
                            tick++
                        }
                    }
                }
            }
        }
    }
    if (showSleep) {
        AlertDialog(
            onDismissRequest = { showSleep = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "1 hour").forEach { (m, label) ->
                        Text(
                            label, fontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth().clickable {
                                AudioController.setSleepTimer(m)
                                showSleep = false
                            }.padding(vertical = 12.dp),
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleep = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun ActionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
    }
}
