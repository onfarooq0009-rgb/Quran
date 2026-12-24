package com.umarfarooq.quranbook

/** One chapter PDF (= one para / juz). [pages] = pages in the PDF, [text] = pages of Quran text, [start] = printed number of its first page. */
data class Chapter(val n: Int, val pages: Int, val text: Int, val start: Int)

/** A page of the book: chapter 1..30 and page 1..pages inside that chapter's PDF. */
data class PageRef(val chapter: Int, val page: Int)

/** Maps between chapter PDFs and the continuous page numbering of the whole Quran. */
class PageIndex(val chapters: List<Chapter>) {
    private val offsets = IntArray(chapters.size + 1)

    init {
        for (i in chapters.indices) offsets[i + 1] = offsets[i] + chapters[i].pages
    }

    /** Number of pages including the appendix pages at the end of the last chapter. */
    val total: Int get() = offsets[chapters.size]

    /** Number of numbered Quran pages (appendix excluded). */
    val textTotal: Int get() = chapters.sumOf { it.text }

    fun chapter(n: Int): Chapter = chapters[n - 1]

    fun first(): PageRef = PageRef(1, 1)
    fun last(): PageRef = PageRef(chapters.size, chapters.last().pages)

    fun next(r: PageRef): PageRef? = when {
        r.page < chapter(r.chapter).pages -> PageRef(r.chapter, r.page + 1)
        r.chapter < chapters.size -> PageRef(r.chapter + 1, 1)
        else -> null
    }

    fun prev(r: PageRef): PageRef? = when {
        r.page > 1 -> PageRef(r.chapter, r.page - 1)
        r.chapter > 1 -> PageRef(r.chapter - 1, chapter(r.chapter - 1).pages)
        else -> null
    }

    /** Position in the whole book, 0-based. */
    fun globalIndex(r: PageRef): Int = offsets[r.chapter - 1] + (r.page - 1)

    fun fromGlobal(index: Int): PageRef {
        val i = index.coerceIn(0, total - 1)
        var c = chapters.size
        while (offsets[c - 1] > i) c--
        return PageRef(c, i - offsets[c - 1] + 1)
    }

    fun isValid(r: PageRef): Boolean =
        r.chapter in 1..chapters.size && r.page in 1..chapter(r.chapter).pages

    /** Printed page label: a number, or "A-n" for appendix pages. */
    fun label(r: PageRef): String {
        val ch = chapter(r.chapter)
        return if (r.page <= ch.text) (ch.start + r.page - 1).toString() else "A-${r.page - ch.text}"
    }

    /** Printed Quran page number (1..textTotal) -> page, or null if out of range. */
    fun fromPrinted(number: Int): PageRef? {
        for (ch in chapters) {
            if (number >= ch.start && number < ch.start + ch.text) return PageRef(ch.n, number - ch.start + 1)
        }
        return null
    }

    /** Printed number of a Quran text page (appendix pages return null). */
    fun printedNumber(r: PageRef): Int? {
        val ch = chapter(r.chapter)
        return if (r.page <= ch.text) ch.start + r.page - 1 else null
    }

    /** Same index but with a corrected page count for one chapter (when a PDF differs from the expected size). */
    fun withPageCount(chapter: Int, pages: Int): PageIndex {
        if (chapters[chapter - 1].pages == pages) return this
        val updated = chapters.toMutableList()
        val old = updated[chapter - 1]
        // every page of a normal chapter is Quran text; only the last chapter has appendix pages after its text
        val newText = if (chapter == chapters.size) minOf(old.text, pages) else pages
        updated[chapter - 1] = old.copy(pages = pages, text = newText)
        var start = 1
        for (i in updated.indices) {
            updated[i] = updated[i].copy(start = start)
            start += updated[i].text
        }
        return PageIndex(updated)
    }
}

data class Juz(val n: Int, val arabic: String, val name: String)

object JuzData {
    val all = listOf(
        Juz(1, "الٓمٓ", "Alif Laam Meem"), Juz(2, "سَيَقُولُ", "Sayaqool"),
        Juz(3, "تِلْكَ الرُّسُلُ", "Tilkal Rusul"), Juz(4, "لَنْ تَنَالُوا", "Lan Tanaaloo"),
        Juz(5, "وَالْمُحْصَنَاتُ", "Wal Muhsanaat"), Juz(6, "لَا يُحِبُّ ٱللَّهُ", "La Yuhibbullah"),
        Juz(7, "وَإِذَا سَمِعُوا", "Wa Iza Samiu"), Juz(8, "وَلَوْ أَنَّنَا", "Wa Law Annana"),
        Juz(9, "قَالَ الْمَلَأُ", "Qalal Mala'u"), Juz(10, "وَاعْلَمُوا", "Wa'lamu"),
        Juz(11, "يَعْتَذِرُونَ", "Ya'taziroon"), Juz(12, "وَمَا مِنْ دَابَّةٍ", "Wa Ma Min Dabbah"),
        Juz(13, "وَمَا أُبَرِّئُ", "Wa Ma Ubarri'u"), Juz(14, "رُبَمَا", "Rubama"),
        Juz(15, "سُبْحَانَ الَّذِي", "Subhanalladhi"), Juz(16, "قَالَ أَلَمْ", "Qal Alam"),
        Juz(17, "اقْتَرَبَ", "Iqtaraba"), Juz(18, "قَدْ أَفْلَحَ", "Qad Aflaha"),
        Juz(19, "وَقَالَ الَّذِينَ", "Wa Qalalladhina"), Juz(20, "أَمَّنْ خَلَقَ", "A'man Khalaq"),
        Juz(21, "اتْلُ مَا أُوحِيَ", "Utlu Ma Oohiya"), Juz(22, "وَمَنْ يَقْنُتْ", "Wa Man Yaqnut"),
        Juz(23, "وَمَا لِيَ", "Wa Ma Liya"), Juz(24, "فَمَنْ أَظْلَمُ", "Faman Azlam"),
        Juz(25, "إِلَيْهِ يُرَدُّ", "Ilayhi Yuraddu"), Juz(26, "حٰمٓ", "Ha Meem"),
        Juz(27, "قَالَ فَمَا خَطْبُكُمْ", "Qala Fama Khatbukum"), Juz(28, "قَدْ سَمِعَ ٱللَّهُ", "Qad Sami Allah"),
        Juz(29, "تَبَارَكَ الَّذِي", "Tabarakalladhi"), Juz(30, "عَمَّ", "Amma"),
    )
}
