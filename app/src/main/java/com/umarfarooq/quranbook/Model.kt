package com.umarfarooq.quranbook

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray

data class SurahInfo(val n: Int, val arabic: String, val name: String, val meaning: String, val makki: Boolean, val ayahs: Int)

/** Where a surah begins: chapter PDF + page inside it. [exact] is false for estimated pages. */
data class SurahPos(val surah: Int, val chapter: Int, val page: Int, val exact: Boolean)

object Library {
    var surahs: List<SurahInfo> = emptyList()
        private set
    var positions: List<SurahPos> = emptyList()
        private set

    /** Current page layout (chapter sizes). Replaced when a PDF turns out to have a different page count. */
    var index by mutableStateOf(PageIndex(emptyList()))
        private set

    private var loaded = false

    @Synchronized
    fun load(ctx: Context) {
        if (loaded) return
        fun read(name: String) = ctx.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val s = JSONArray(read("surahs.json"))
        surahs = List(s.length()) {
            val o = s.getJSONObject(it)
            SurahInfo(o.getInt("n"), o.getString("ar"), o.getString("en"), o.getString("m"), o.getString("t") == "Makki", o.getInt("a"))
        }
        val p = JSONArray(read("surah_pages.json"))
        positions = List(p.length()) {
            val o = p.getJSONObject(it)
            SurahPos(o.getInt("s"), o.getInt("c"), o.getInt("p"), o.optInt("x", 0) == 1)
        }
        val c = JSONArray(read("chapters.json"))
        val chapters = List(c.length()) {
            val o = c.getJSONObject(it)
            Chapter(o.getInt("n"), o.getInt("pages"), o.getInt("text"), o.getInt("start"))
        }
        val saved = ctx.getSharedPreferences("quran_book", Context.MODE_PRIVATE).getString("page_counts", null)
        index = applySavedCounts(PageIndex(chapters), saved)
        loaded = true
    }

    /** Page counts measured from the real PDFs are remembered so numbering stays right on the next start. */
    private fun applySavedCounts(base: PageIndex, saved: String?): PageIndex {
        if (saved.isNullOrBlank()) return base
        var idx = base
        for (part in saved.split(",")) {
            val kv = part.split(":")
            val ch = kv.getOrNull(0)?.toIntOrNull() ?: continue
            val pages = kv.getOrNull(1)?.toIntOrNull() ?: continue
            if (ch in 1..30 && pages in 1..200) idx = idx.withPageCount(ch, pages)
        }
        return idx
    }

    fun reportPageCount(ctx: Context, chapter: Int, pages: Int) {
        val updated = index.withPageCount(chapter, pages)
        if (updated === index) return
        index = updated
        val sp = ctx.getSharedPreferences("quran_book", Context.MODE_PRIVATE)
        val old = sp.getString("page_counts", "").orEmpty().split(",").filter { it.isNotBlank() && !it.startsWith("$chapter:") }
        sp.edit().putString("page_counts", (old + "$chapter:$pages").joinToString(",")).apply()
    }

    fun surah(n: Int): SurahInfo = surahs[n - 1]

    fun position(n: Int): SurahPos = positions[n - 1]

    fun refOf(n: Int): PageRef {
        val p = position(n)
        return PageRef(p.chapter, p.page.coerceAtMost(index.chapter(p.chapter).pages))
    }

    /** The surah that is being read at the start of this page (the last surah that begins on or before it). */
    fun surahAt(ref: PageRef): SurahInfo {
        var found = 1
        for (p in positions) {
            if (p.chapter < ref.chapter || (p.chapter == ref.chapter && p.page <= ref.page)) found = p.surah else break
        }
        return surah(found)
    }
}
