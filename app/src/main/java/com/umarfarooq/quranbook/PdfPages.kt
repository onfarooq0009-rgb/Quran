package com.umarfarooq.quranbook

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Finds, copies or downloads the 30 chapter PDFs and keeps them in the app's private storage. */
object ChapterStore {
    private fun dir(ctx: Context) = File(ctx.filesDir, "pdf").apply { mkdirs() }

    fun file(ctx: Context, chapter: Int) = File(dir(ctx), AppConfig.pdfName(chapter))

    fun isBundled(ctx: Context, chapter: Int): Boolean = try {
        ctx.assets.list("pdf")?.contains(AppConfig.pdfName(chapter)) == true
    } catch (e: IOException) {
        false
    }

    private fun looksLikePdf(f: File): Boolean {
        if (!f.exists() || f.length() < 1024) return false
        return try {
            f.inputStream().use { s ->
                val head = ByteArray(5)
                s.read(head) == 5 && String(head, Charsets.ISO_8859_1) == "%PDF-"
            }
        } catch (e: IOException) {
            false
        }
    }

    fun isReady(ctx: Context, chapter: Int) = looksLikePdf(file(ctx, chapter))

    fun sizeBytes(ctx: Context, chapter: Int): Long = file(ctx, chapter).let { if (it.exists()) it.length() else 0L }

    fun delete(ctx: Context, chapter: Int) {
        PageRenderer.closeChapter(chapter)
        file(ctx, chapter).delete()
    }

    /** Returns the local file for this chapter, copying it from the app or downloading it first when needed. */
    suspend fun ensure(ctx: Context, chapter: Int, onProgress: (Float) -> Unit = {}): File = withContext(Dispatchers.IO) {
        val target = file(ctx, chapter)
        if (looksLikePdf(target)) return@withContext target
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.delete()
        if (isBundled(ctx, chapter)) {
            ctx.assets.open("pdf/" + AppConfig.pdfName(chapter)).use { input ->
                tmp.outputStream().use { out -> input.copyTo(out) }
            }
        } else {
            download(AppConfig.PDF_BASE_URL + AppConfig.pdfName(chapter), tmp, onProgress)
        }
        if (!looksLikePdf(tmp)) {
            tmp.delete()
            throw IOException("Downloaded file is not a PDF")
        }
        target.delete()
        if (!tmp.renameTo(target)) throw IOException("Could not save the chapter")
        onProgress(1f)
        target
    }

    suspend fun download(url: String, out: File, onProgress: (Float) -> Unit) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) QuranBook")
            val code = conn.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("Server returned $code")
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                out.outputStream().use { os ->
                    val buf = ByteArray(32 * 1024)
                    var done = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        os.write(buf, 0, n)
                        done += n
                        if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
        } catch (e: Exception) {
            out.delete()
            throw e
        } finally {
            conn.disconnect()
        }
    }
}

/** One opened chapter PDF. Not thread-safe; [PageRenderer] serialises access. */
class ChapterDoc(file: File) {
    private val pfd: ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    private val renderer = PdfRenderer(pfd)
    val pageCount: Int get() = renderer.pageCount

    fun render(pageIndex: Int, widthPx: Int): Bitmap {
        val page = renderer.openPage(pageIndex)
        try {
            val h = max(1, (widthPx.toFloat() * page.height / page.width).roundToInt())
            val bmp = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bmp
        } finally {
            page.close()
        }
    }

    fun close() {
        try {
            renderer.close()
        } catch (e: Exception) {
        }
        try {
            pfd.close()
        } catch (e: Exception) {
        }
    }
}

/** Renders PDF pages to bitmaps and applies the page style (night mode, preset, font colour). */
object PageRenderer {
    private val docs = object : LinkedHashMap<Int, ChapterDoc>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ChapterDoc>): Boolean {
            return if (size > 3) {
                eldest.value.close()
                true
            } else false
        }
    }

    private val maxMem = Runtime.getRuntime().maxMemory()

    private val rawCache = object : LruCache<String, Bitmap>((maxMem / 10).toInt().coerceAtLeast(8 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private val styledCache = object : LruCache<String, Bitmap>((maxMem / 6).toInt().coerceAtLeast(12 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    @Synchronized
    private fun doc(chapter: Int, file: File): ChapterDoc = docs.getOrPut(chapter) { ChapterDoc(file) }

    @Synchronized
    fun closeChapter(chapter: Int) {
        docs.remove(chapter)?.close()
        rawCache.evictAll()
        styledCache.evictAll()
    }

    @Synchronized
    fun pageCount(chapter: Int, file: File): Int = doc(chapter, file).pageCount

    /** Returns the page bitmap in the requested style. Call from a background thread. */
    fun get(chapter: Int, page: Int, file: File, widthPx: Int, style: PageStyle): Bitmap {
        val rawKey = "$chapter/$page/$widthPx"
        val raw = synchronized(this) {
            rawCache.get(rawKey) ?: doc(chapter, file).render(page - 1, widthPx).also { rawCache.put(rawKey, it) }
        }
        if (style.isPlain) return raw
        val key = "$rawKey/${style.key}"
        styledCache.get(key)?.let { return it }
        val styled = PageFilter.apply(raw, style)
        styledCache.put(key, styled)
        return styled
    }
}

/** Repaints black-on-white page scans: grey pixels are re-mapped between ink and paper colours, coloured decoration is kept. */
object PageFilter {
    fun apply(src: Bitmap, style: PageStyle): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        val pr = Color.red(style.paper)
        val pg = Color.green(style.paper)
        val pb = Color.blue(style.paper)
        val ir = Color.red(style.ink)
        val ig = Color.green(style.ink)
        val ib = Color.blue(style.ink)
        val dim = style.dim
        for (i in px.indices) {
            val c = px[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val sat = max(r, max(g, b)) - min(r, min(g, b))
            if (sat < 40) {
                val t = (r * 77 + g * 151 + b * 28) shr 8 // brightness 0 (ink) .. 255 (paper)
                val nr = ir + ((pr - ir) * t) / 255
                val ng = ig + ((pg - ig) * t) / 255
                val nb = ib + ((pb - ib) * t) / 255
                px[i] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
            } else if (dim < 1f) {
                px[i] = (0xFF shl 24) or ((r * dim).toInt() shl 16) or ((g * dim).toInt() shl 8) or (b * dim).toInt()
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }
}
