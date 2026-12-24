package com.umarfarooq.quranbook

import android.graphics.Bitmap
import android.graphics.Color as AColor
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import android.graphics.Canvas as AndroidCanvas

/** Where the page sits inside the available area (the page keeps its shape and is centred). */
private class PageBox(val ox: Float, val oy: Float, val pw: Float, val ph: Float)

private fun pageBox(cw: Float, ch: Float, bmp: Bitmap?): PageBox {
    if (bmp == null || bmp.width == 0 || bmp.height == 0) return PageBox(0f, 0f, cw, ch)
    val aspect = bmp.width.toFloat() / bmp.height
    var pw = cw
    var ph = pw / aspect
    if (ph > ch) {
        ph = ch
        pw = ph * aspect
    }
    return PageBox((cw - pw) / 2f, (ch - ph) / 2f, pw, ph)
}

/** Reusable drawing objects so a frame does not allocate much. */
private class CurlTools {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val fill = Paint()
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG)
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    val multiply = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY) }
    val path = Path()
    val matrix = Matrix()
    val rect = RectF()

    fun setPath(pts: List<Pt>) {
        path.reset()
        if (pts.isEmpty()) return
        path.moveTo(pts[0].x, pts[0].y)
        for (i in 1 until pts.size) path.lineTo(pts[i].x, pts[i].y)
        path.close()
    }

    fun drawPage(c: AndroidCanvas, bmp: Bitmap?, w: Float, h: Float, paper: Int, alpha: Int = 255) {
        rect.set(0f, 0f, w, h)
        if (bmp == null) {
            fill.color = paper
            c.drawRect(rect, fill)
        } else {
            paint.alpha = alpha
            c.drawBitmap(bmp, null, rect, paint)
            paint.alpha = 255
        }
    }

    fun drawCurl(c: AndroidCanvas, top: Bitmap?, under: Bitmap?, s: CurlShape, w: Float, h: Float, paper: Int, reflection: Boolean) {
        // 1. the page that is being revealed
        drawPage(c, under, w, h, paper)

        // 2. shadow cast by the fold onto the revealed page
        c.save()
        setPath(s.curled)
        c.clipPath(path)
        shadow.shader = LinearGradient(
            s.mx, s.my, s.mx + s.ux * 90f, s.my + s.uy * 90f,
            0x77000000, 0x00000000, Shader.TileMode.CLAMP,
        )
        rect.set(-w, -h, 2 * w, 2 * h)
        c.drawRect(rect, shadow)
        c.restore()

        // 3. the part of the page that is still flat, with a soft shadow along the edge of the flap
        c.save()
        setPath(s.body)
        c.clipPath(path)
        drawPage(c, top, w, h, paper)
        setPath(s.flap)
        stroke.color = AColor.argb(14, 0, 0, 0); stroke.strokeWidth = 24f; c.drawPath(path, stroke)
        stroke.color = AColor.argb(22, 0, 0, 0); stroke.strokeWidth = 15f; c.drawPath(path, stroke)
        stroke.color = AColor.argb(34, 0, 0, 0); stroke.strokeWidth = 8f; c.drawPath(path, stroke)
        stroke.color = AColor.argb(50, 0, 0, 0); stroke.strokeWidth = 3f; c.drawPath(path, stroke)
        c.restore()

        // 4. the folded-over flap: the back of the page, optionally showing the text through it
        c.save()
        setPath(s.flap)
        c.clipPath(path)
        fill.color = paper
        rect.set(-2 * w, -2 * h, 3 * w, 3 * h)
        c.drawRect(rect, fill)
        if (reflection && top != null) {
            c.save()
            matrix.setValues(s.mirror)
            c.concat(matrix)
            drawPage(c, top, w, h, paper, 60)
            c.restore()
        }
        var ext = 1f
        for (q in s.curled) ext = maxOf(ext, (q.x - s.mx) * s.ux + (q.y - s.my) * s.uy)
        shadow.shader = LinearGradient(
            s.mx, s.my, s.mx - s.ux * ext, s.my - s.uy * ext,
            intArrayOf(0x66FFFFFF, 0x00000000, 0x33000000), floatArrayOf(0f, 0.12f, 1f), Shader.TileMode.CLAMP,
        )
        rect.set(-2 * w, -2 * h, 3 * w, 3 * h)
        c.drawRect(rect, shadow)
        c.restore()
    }
}

/**
 * A single page with a realistic page curl. Drag from the right to the left for the next page, from the left to the
 * right for the previous one, or tap the right / left third of the page. A tap in the middle calls [onCenterTap].
 */
@Composable
fun CurlBook(
    current: PageRef,
    prevRef: PageRef?,
    nextRef: PageRef?,
    bitmapFor: (PageRef) -> Bitmap?,
    paperColor: Int,
    reflection: Boolean,
    overlayColor: Int?,
    soundEnabled: Boolean,
    onSound: () -> Unit,
    onTurn: (PageRef) -> Unit,
    onCenterTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var areaSize by remember { mutableStateOf(IntSize.Zero) }
    var mode by remember { mutableIntStateOf(0) } // 0 = flat, 1 = finger down, 2 = animating
    var forward by remember { mutableStateOf(true) }
    var cornerBottom by remember { mutableStateOf(true) }
    var px by remember { mutableFloatStateOf(0f) }
    var py by remember { mutableFloatStateOf(0f) }
    var curlTop by remember { mutableStateOf<PageRef?>(null) }
    var curlUnder by remember { mutableStateOf<PageRef?>(null) }
    val scope = rememberCoroutineScope()
    val tools = remember { CurlTools() }

    val curS = rememberUpdatedState(current)
    val prevS = rememberUpdatedState(prevRef)
    val nextS = rememberUpdatedState(nextRef)
    val bitmapS = rememberUpdatedState(bitmapFor)
    val soundS = rememberUpdatedState(soundEnabled)
    val onSoundS = rememberUpdatedState(onSound)
    val onTurnS = rememberUpdatedState(onTurn)
    val onCenterS = rememberUpdatedState(onCenterTap)

    fun box(): PageBox = pageBox(areaSize.width.toFloat(), areaSize.height.toFloat(), bitmapS.value(curS.value))

    suspend fun animateP(toX: Float, toY: Float, ms: Int) {
        val fx = px
        val fy = py
        val a = Animatable(0f)
        a.animateTo(1f, tween(ms, easing = FastOutSlowInEasing)) {
            px = fx + (toX - fx) * value
            py = fy + (toY - fy) * value
        }
    }

    /** A tap on the page edge: the page turns by itself, lifting from the bottom corner. */
    fun autoFlip(goForward: Boolean) {
        if (mode != 0) return
        val target = (if (goForward) nextS.value else prevS.value) ?: return
        val b = box()
        forward = goForward
        cornerBottom = true
        curlTop = if (goForward) curS.value else target
        curlUnder = if (goForward) target else curS.value
        mode = 2
        scope.launch {
            if (soundS.value) onSoundS.value()
            val end = -1.05f * b.pw
            val a = Animatable(0f)
            a.animateTo(1f, tween(430, easing = FastOutSlowInEasing)) {
                val t = value
                px = if (goForward) b.pw + (end - b.pw) * t else end + (b.pw - end) * t
                py = b.ph - 0.35f * b.ph * sin(PI.toFloat() * t)
            }
            onTurnS.value(target)
            repeat(2) { withFrameNanos { } }
            mode = 0
        }
    }

    Canvas(
        modifier
            .fillMaxSize()
            .onSizeChanged { areaSize = it }
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val w = areaSize.width.toFloat()
                    when {
                        pos.x > w * 0.68f -> autoFlip(true)
                        pos.x < w * 0.32f -> autoFlip(false)
                        else -> onCenterS.value()
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (mode != 0) return@awaitEachGesture
                    val b = box()
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    val slop = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        ?: return@awaitEachGesture
                    val dx0 = slop.position.x - down.position.x
                    val dy0 = slop.position.y - down.position.y
                    if (abs(dx0) < abs(dy0)) return@awaitEachGesture
                    val goForward = dx0 < 0f
                    val target = (if (goForward) nextS.value else prevS.value) ?: return@awaitEachGesture
                    val bottom = down.position.y - b.oy > b.ph / 2f
                    val cy = if (bottom) b.ph else 0f

                    fun moveTo(pos: Offset) {
                        val x = if (goForward) b.pw + 2f * (pos.x - down.position.x) else 2f * (pos.x - b.ox) - b.pw
                        px = x.coerceIn(-1.05f * b.pw, b.pw)
                        py = (cy + 2f * (pos.y - down.position.y)).coerceIn(-0.5f * b.ph, 1.5f * b.ph)
                    }

                    forward = goForward
                    cornerBottom = bottom
                    curlTop = if (goForward) curS.value else target
                    curlUnder = if (goForward) target else curS.value
                    mode = 1
                    moveTo(slop.position)
                    tracker.addPosition(slop.uptimeMillis, slop.position)
                    drag(slop.id) { change ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        moveTo(change.position)
                        change.consume()
                    }
                    val vx = tracker.calculateVelocity().x
                    val end = -1.05f * b.pw
                    val progress = if (goForward) (b.pw - px) / (2.05f * b.pw) else (px - end) / (2.05f * b.pw)
                    val complete = if (goForward) (progress > 0.28f && vx < 600f) || vx < -900f
                    else (progress > 0.4f && vx > -600f) || vx > 900f
                    mode = 2
                    scope.launch {
                        if (complete && soundS.value) onSoundS.value()
                        val toX = if (goForward) (if (complete) end else b.pw) else (if (complete) b.pw else end)
                        animateP(toX, cy, if (complete) 280 else 220)
                        if (complete) {
                            onTurnS.value(target)
                            repeat(2) { withFrameNanos { } }
                        }
                        mode = 0
                    }
                }
            },
    ) {
        drawIntoCanvas { cv ->
            val c = cv.nativeCanvas
            val cw = this.size.width
            val ch = this.size.height
            val curBmp = bitmapFor(current)
            val b = pageBox(cw, ch, curBmp)
            c.drawColor(paperColor)
            c.save()
            c.translate(b.ox, b.oy)
            c.clipRect(0f, 0f, b.pw, b.ph)
            val cy = if (cornerBottom) b.ph else 0f
            val shape = if (mode == 0) null else CurlGeometry.shape(b.pw, b.ph, b.pw, cy, px, py)
            if (shape == null) {
                // flat page: the page itself, or the top page of a curl that has not started yet
                val showing = if (mode == 0) current else (curlTop ?: current)
                tools.drawPage(c, bitmapFor(showing), b.pw, b.ph, paperColor)
            } else {
                val top = curlTop ?: current
                val under = curlUnder ?: current
                tools.drawCurl(c, bitmapFor(top), bitmapFor(under), shape, b.pw, b.ph, paperColor, reflection)
            }
            if (overlayColor != null) {
                tools.multiply.color = overlayColor
                tools.rect.set(0f, 0f, b.pw, b.ph)
                c.drawRect(tools.rect, tools.multiply)
            }
            c.restore()
        }
    }
}
