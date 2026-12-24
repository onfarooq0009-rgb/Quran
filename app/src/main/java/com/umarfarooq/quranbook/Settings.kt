package com.umarfarooq.quranbook

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import kotlin.reflect.KProperty

class BoolPref(private val sp: SharedPreferences, private val key: String, default: Boolean) {
    private var v by mutableStateOf(sp.getBoolean(key, default))
    operator fun getValue(thisRef: Any?, p: KProperty<*>): Boolean = v
    operator fun setValue(thisRef: Any?, p: KProperty<*>, value: Boolean) {
        v = value
        sp.edit().putBoolean(key, value).apply()
    }
}

class IntPref(private val sp: SharedPreferences, private val key: String, default: Int) {
    private var v by mutableStateOf(sp.getInt(key, default))
    operator fun getValue(thisRef: Any?, p: KProperty<*>): Int = v
    operator fun setValue(thisRef: Any?, p: KProperty<*>, value: Int) {
        v = value
        sp.edit().putInt(key, value).apply()
    }
}

class FloatPref(private val sp: SharedPreferences, private val key: String, default: Float) {
    private var v by mutableStateOf(sp.getFloat(key, default))
    operator fun getValue(thisRef: Any?, p: KProperty<*>): Float = v
    operator fun setValue(thisRef: Any?, p: KProperty<*>, value: Float) {
        v = value
        sp.edit().putFloat(key, value).apply()
    }
}

data class Bookmark(val chapter: Int, val page: Int, val time: Long)

/** Look of a page: the paper colour, the ink colour and how much coloured decoration is dimmed. */
data class PageStyle(val paper: Int, val ink: Int, val dim: Float) {
    val isPlain: Boolean get() = paper == 0xFFFFFFFF.toInt() && ink == 0xFF000000.toInt() && dim >= 1f
    val key: String get() = "$paper/$ink/$dim"
}

class NamedColor(val name: String, val color: Int)

object PageThemes {
    /** "Preset-1" ... "Preset-8": paper colour + ink colour. */
    class Preset(val paper: Int, val ink: Int)

    val presets = listOf(
        Preset(0xFFFFFFFF.toInt(), 0xFF000000.toInt()),
        Preset(0xFFFFF8E1.toInt(), 0xFF3E2723.toInt()),
        Preset(0xFFF4ECD8.toInt(), 0xFF5B4636.toInt()),
        Preset(0xFFF5F5DC.toInt(), 0xFF2B2B2B.toInt()),
        Preset(0xFFEDEDED.toInt(), 0xFF1F1F1F.toInt()),
        Preset(0xFFE8F5E9.toInt(), 0xFF1B3A2A.toInt()),
        Preset(0xFFE3F2FD.toInt(), 0xFF0D2A4A.toInt()),
        Preset(0xFFFCE4EC.toInt(), 0xFF4A1A2B.toInt()),
    )
    val presetNames = presets.indices.map { "Preset-${it + 1}" }

    val fontColors = listOf(
        NamedColor("Black", 0xFF000000.toInt()), NamedColor("Green", 0xFF0B6B3A.toInt()),
        NamedColor("Blue", 0xFF0D47A1.toInt()), NamedColor("Brown", 0xFF5D3A1A.toInt()),
        NamedColor("Red", 0xFFB71C1C.toInt()), NamedColor("Purple", 0xFF4A148C.toInt()),
        NamedColor("Teal", 0xFF00695C.toInt()), NamedColor("Orange", 0xFFE65100.toInt()),
        NamedColor("Gray", 0xFF424242.toInt()), NamedColor("Gold", 0xFF8D6E00.toInt()),
    )

    val overlayColors = listOf(
        NamedColor("Brown", 0xFFB5651D.toInt()), NamedColor("Orange", 0xFFFF9800.toInt()),
        NamedColor("Yellow", 0xFFFFEB3B.toInt()), NamedColor("Green", 0xFF66BB6A.toInt()),
        NamedColor("Blue", 0xFF42A5F5.toInt()), NamedColor("Red", 0xFFEF5350.toInt()),
        NamedColor("Gray", 0xFF9E9E9E.toInt()), NamedColor("Purple", 0xFFAB47BC.toInt()),
    )
}

class AppSettings(ctx: Context) {
    private val sp: SharedPreferences = ctx.applicationContext.getSharedPreferences("quran_book", Context.MODE_PRIVATE)

    // ---- reading ----
    var showToolbar by BoolPref(sp, "toolbar", true)
    var pageSound by BoolPref(sp, "sound", true)
    var nightMode by BoolPref(sp, "night", false)
    var customBrightness by BoolPref(sp, "cust_bright", false)
    var brightness by FloatPref(sp, "bright", 0.6f)
    var pagePreset by BoolPref(sp, "preset_on", false)
    var presetIndex by IntPref(sp, "preset", 4)
    var customFont by BoolPref(sp, "font_on", false)
    var fontColorIndex by IntPref(sp, "font_color", 1)
    var overlay by BoolPref(sp, "overlay_on", false)
    var overlayColorIndex by IntPref(sp, "overlay_color", 0)
    var overlayIntensity by FloatPref(sp, "overlay_int", 0.35f)
    var reflection by BoolPref(sp, "reflection", true)
    var latestBookmarkTop by BoolPref(sp, "bm_top", false)
    var indoPak by BoolPref(sp, "indopak", true)
    var keepScreenOn by BoolPref(sp, "keep_on", true)
    var lastChapter by IntPref(sp, "last_c", 1)
    var lastPage by IntPref(sp, "last_p", 1)

    // ---- app ----
    var darkTheme by BoolPref(sp, "dark", false)

    // ---- audio ----
    var audioSpeed by FloatPref(sp, "audio_speed", 1f)
    var audioAutoNext by BoolPref(sp, "audio_next", true)
    var audioRepeat by BoolPref(sp, "audio_repeat", false)
    var lastAudioSurah by IntPref(sp, "audio_last", 1)

    // ---- prayer ----
    var calcMethod by IntPref(sp, "calc_method", 0)
    var hanafi by BoolPref(sp, "hanafi", true)
    var use24h by BoolPref(sp, "use24h", false)
    var cityIndex by IntPref(sp, "city", 0)
    var useGps by BoolPref(sp, "use_gps", false)
    var gpsLat by FloatPref(sp, "gps_lat", 0f)
    var gpsLon by FloatPref(sp, "gps_lon", 0f)
    var prayerAlerts by BoolPref(sp, "prayer_alerts", false)

    // ---- tasbih ----
    var tasbihCount by IntPref(sp, "tasbih_count", 0)
    var tasbihTarget by IntPref(sp, "tasbih_target", 33)
    var tasbihRounds by IntPref(sp, "tasbih_rounds", 0)

    // ---- bookmarks ----
    var bookmarks by mutableStateOf(loadBookmarks())
        private set

    private fun loadBookmarks(): List<Bookmark> {
        val raw = sp.getString("bookmarks", null) ?: return emptyList()
        return try {
            val a = JSONArray(raw)
            List(a.length()) {
                val o = a.getJSONObject(it)
                Bookmark(o.getInt("c"), o.getInt("p"), o.optLong("t", 0L))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveBookmarks(list: List<Bookmark>) {
        bookmarks = list
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("c", it.chapter).put("p", it.page).put("t", it.time)) }
        sp.edit().putString("bookmarks", a.toString()).apply()
    }

    fun isBookmarked(ref: PageRef) = bookmarks.any { it.chapter == ref.chapter && it.page == ref.page }

    /** Adds or removes the bookmark. Returns true when it was added. */
    fun toggleBookmark(ref: PageRef): Boolean {
        return if (isBookmarked(ref)) {
            saveBookmarks(bookmarks.filterNot { it.chapter == ref.chapter && it.page == ref.page })
            false
        } else {
            saveBookmarks(bookmarks + Bookmark(ref.chapter, ref.page, System.currentTimeMillis()))
            true
        }
    }

    fun removeBookmark(b: Bookmark) = saveBookmarks(bookmarks.filterNot { it == b })

    fun clearBookmarks() = saveBookmarks(emptyList())

    fun sortedBookmarks(): List<Bookmark> =
        if (latestBookmarkTop) bookmarks.sortedByDescending { it.time }
        else bookmarks.sortedWith(compareBy({ it.chapter }, { it.page }))

    // ---- derived values for the reader ----
    val lastRef: PageRef
        get() {
            val r = PageRef(lastChapter, lastPage)
            val idx = Library.index
            return if (idx.chapters.isNotEmpty() && idx.isValid(r)) r else PageRef(1, 1)
        }

    fun remember(ref: PageRef) {
        lastChapter = ref.chapter
        lastPage = ref.page
    }

    val overlayColor: Color
        get() = Color(PageThemes.overlayColors[overlayColorIndex.coerceIn(0, PageThemes.overlayColors.lastIndex)].color)

    /** The colours the page images are repainted with. Night mode wins over presets. */
    fun pageStyle(): PageStyle {
        var paper = 0xFFFFFFFF.toInt()
        var ink = 0xFF000000.toInt()
        var dim = 1f
        if (pagePreset) {
            val p = PageThemes.presets[presetIndex.coerceIn(0, PageThemes.presets.lastIndex)]
            paper = p.paper
            ink = p.ink
        }
        if (nightMode) {
            paper = 0xFF000000.toInt()
            ink = 0xFFEDEDED.toInt()
            dim = 0.78f
        }
        if (customFont) ink = PageThemes.fontColors[fontColorIndex.coerceIn(0, PageThemes.fontColors.lastIndex)].color
        return PageStyle(paper, ink, dim)
    }

    fun restorePageDefaults() {
        showToolbar = true
        pageSound = true
        nightMode = false
        customBrightness = false
        brightness = 0.6f
        pagePreset = false
        presetIndex = 4
        customFont = false
        fontColorIndex = 1
        overlay = false
        overlayColorIndex = 0
        overlayIntensity = 0.35f
        reflection = true
        latestBookmarkTop = false
        indoPak = true
        keepScreenOn = true
    }
}
