package com.umarfarooq.quranbook

class Pt(val x: Float, val y: Float)

/**
 * Geometry of a page curl. The page is the rectangle (0,0)-(w,h). The corner [c] is dragged to [p].
 * The fold line is the perpendicular bisector of c-p; everything on the side of c is folded over.
 */
class CurlShape(
    /** Part of the page that is folded away (the page underneath shows here). */
    val curled: List<Pt>,
    /** Part of the page that is still flat. */
    val body: List<Pt>,
    /** The folded part, mirrored across the fold line. */
    val flap: List<Pt>,
    /** Row-major 3x3 matrix (for android.graphics.Matrix.setValues) that mirrors page coordinates across the fold line. */
    val mirror: FloatArray,
    /** A point on the fold line and the unit normal pointing to the folded side. */
    val mx: Float, val my: Float, val ux: Float, val uy: Float,
    /** Distance from the fold line to the dragged corner. */
    val flapDepth: Float,
)

object CurlGeometry {
    private fun clip(poly: List<Pt>, mx: Float, my: Float, ux: Float, uy: Float, keepPositive: Boolean): List<Pt> {
        val sign = if (keepPositive) 1f else -1f
        fun side(q: Pt) = ((q.x - mx) * ux + (q.y - my) * uy) * sign
        val out = ArrayList<Pt>()
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            val sa = side(a)
            val sb = side(b)
            if (sa >= 0f) out.add(a)
            if ((sa >= 0f) != (sb >= 0f)) {
                val t = sa / (sa - sb)
                out.add(Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
            }
        }
        return out
    }

    fun area(poly: List<Pt>): Float {
        var s = 0f
        for (i in poly.indices) {
            val a = poly[i]
            val b = poly[(i + 1) % poly.size]
            s += a.x * b.y - b.x * a.y
        }
        return kotlin.math.abs(s) / 2f
    }

    /** Returns null when the page is flat (corner not moved) so the caller just draws the page. */
    fun shape(w: Float, h: Float, cx: Float, cy: Float, px: Float, py: Float): CurlShape? {
        val dx = cx - px
        val dy = cy - py
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        if (len < 1f) return null
        val ux = dx / len
        val uy = dy / len
        val mx = (cx + px) / 2f
        val my = (cy + py) / 2f
        val rect = listOf(Pt(0f, 0f), Pt(w, 0f), Pt(w, h), Pt(0f, h))
        val curled = clip(rect, mx, my, ux, uy, true)
        val body = clip(rect, mx, my, ux, uy, false)
        val um = ux * mx + uy * my
        val a = 1f - 2f * ux * ux
        val b = -2f * ux * uy
        val d = b
        val e = 1f - 2f * uy * uy
        val tx = 2f * ux * um
        val ty = 2f * uy * um
        val flap = curled.map { q -> Pt(a * q.x + b * q.y + tx, d * q.x + e * q.y + ty) }
        return CurlShape(curled, body, flap, floatArrayOf(a, b, tx, d, e, ty, 0f, 0f, 1f), mx, my, ux, uy, len / 2f)
    }
}
