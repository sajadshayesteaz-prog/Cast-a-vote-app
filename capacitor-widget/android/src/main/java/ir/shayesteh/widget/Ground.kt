package ir.shayesteh.widget

import android.graphics.*
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The app's own hand, drawn again on a Canvas.
 *
 * A widget assembled out of stock Android pieces always looks like a settings
 * screen someone shrank. The app's face is a field of shamseh - the sixteen-
 * rayed Persian medallion - over a quiet gradient, and that is what belongs on
 * the home screen. RemoteViews cannot draw any of that, but it can carry a
 * Bitmap, so everything here is painted and handed over as one.
 *
 * The geometry is the same as the page's: a full medallion at the middle of a
 * 132pt tile and a quarter of one at each corner, which is what makes it read
 * as a field rather than as spots.
 */
object Ground {

    private const val TILE = 132f

    /* ---------- the motif ---------- */

    private fun ray(c: Canvas, cx: Float, cy: Float, a: Float, r0: Float, r1: Float, p: Paint) {
        c.drawLine(cx + cos(a) * r0, cy + sin(a) * r0, cx + cos(a) * r1, cy + sin(a) * r1, p)
    }

    private fun star(c: Canvas, cx: Float, cy: Float, ro: Float, ri: Float, p: Paint) {
        val path = Path()
        for (i in 0 until 16) {
            val a = (i / 16f) * (Math.PI * 2).toFloat() - (Math.PI / 2).toFloat()
            val r = if (i % 2 == 1) ri else ro
            val x = cx + cos(a) * r; val y = cy + sin(a) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        c.drawPath(path, p)
    }

    private fun shamseh(c: Canvas, cx: Float, cy: Float, R: Float, heavy: Paint, light: Paint) {
        val step = (Math.PI * 2 / 16).toFloat()
        c.drawCircle(cx, cy, R, heavy)
        for (i in 1..3) c.drawCircle(cx, cy, R * i / 4f, light)
        for (i in 0 until 16) ray(c, cx, cy, i * step, R * 0.75f, R, light)
        for (i in 0 until 8) ray(c, cx, cy, (i + 0.5f) * step * 2f, R * 0.25f, R * 0.5f, light)
        for (i in 0 until 8) {
            val a = (i + 0.5f) * step * 2f
            c.drawCircle(cx + cos(a) * R * 0.875f, cy + sin(a) * R * 0.875f, R * 0.057f, light)
        }
        star(c, cx, cy, R * 0.197f, R * 0.086f, light)
    }

    /* ---------- the card ---------- */

    /**
     * The whole face: a gradient ground, the shamseh field over it, a breath of
     * the accent colour in one corner so the card is not flat, and the app's
     * hairline around the edge.
     */
    fun card(w: Int, h: Int, surface: Int, surface2: Int, pattern: Int, accent: Int, line: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val r = min(w, h) * 0.11f
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())

        val clip = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)

        /* the ground, lit very slightly from the top */
        val g = Paint(Paint.ANTI_ALIAS_FLAG)
        g.shader = LinearGradient(0f, 0f, w * 0.35f, h.toFloat(),
            surface2, surface, Shader.TileMode.CLAMP)
        c.drawRect(rect, g)

        /* a wash of the accent in the far corner, the way the app's panels glow */
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(w * 0.86f, h * 0.1f, min(w, h) * 0.85f,
            intArrayOf(withAlpha(accent, 34), withAlpha(accent, 0)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(rect, glow)

        /*
         * The field, drawn the way the page draws it: very faint, and masked
         * so it is absent across the top and strongest at the foot. The app
         * runs the whole motif layer at 24% for a reason - a pattern that
         * competes with the words is wallpaper, not a ground.
         */
        val layer = c.saveLayer(rect, null)
        val scale = min(w, h) / 125f
        val heavy = strokePaint(pattern, 3.4f * scale, 56)
        val lightP = strokePaint(pattern, 2.2f * scale, 42)
        val t = TILE * scale
        var y = -t * 0.35f
        while (y < h + t) {
            var x = -t * 0.35f
            while (x < w + t) {
                shamsehAt(c, x, y, t, heavy, lightP)
                x += t
            }
            y += t
        }
        /* black hides, white keeps: nothing at the top, all of it at the foot */
        c.drawRect(rect, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT,
                           Color.argb(70, 0, 0, 0), Color.argb(255, 0, 0, 0)),
                floatArrayOf(0f, 0.46f, 0.76f, 1f), Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        })
        c.restoreToCount(layer)
        c.restore()

        /* the hairline, drawn after the clip so it stays crisp */
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.6f; color = withAlpha(line, 210)
        }
        c.drawRoundRect(RectF(0.8f, 0.8f, w - 0.8f, h - 0.8f), r, r, edge)
        return bmp
    }

    private fun shamsehAt(c: Canvas, ox: Float, oy: Float, t: Float, heavy: Paint, light: Paint) {
        val u = t / TILE
        shamseh(c, ox + 66f * u, oy + 66f * u, 56f * u, heavy, light)
        /* the quarter medallions that turn spots into a field */
        for (pt in arrayOf(0f to 0f, TILE to 0f, 0f to TILE, TILE to TILE)) {
            shamseh(c, ox + pt.first * u, oy + pt.second * u, 26f * u, heavy, light)
        }
    }

    /* ---------- the ring ---------- */

    /**
     * How much of today is done, as an arc. A number alone says nothing at a
     * glance; an arc is read before it is counted.
     */
    fun ring(size: Int, done: Int, total: Int, accent: Int, track: Int, glowColor: Int): Bitmap {
        val s = size.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val sw = s * 0.085f
        val pad = sw * 0.8f
        val box = RectF(pad, pad, s - pad, s - pad)

        c.drawArc(box, 0f, 360f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = sw; color = withAlpha(track, 150)
        })
        if (total <= 0 || done <= 0) return bmp

        val sweep = 360f * (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        /* a soft halo under the arc, so the ring glows rather than sits flat */
        c.drawArc(box, -90f, sweep, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = sw * 2.1f
            strokeCap = Paint.Cap.ROUND; color = withAlpha(glowColor, 46)
            maskFilter = BlurMaskFilter(sw * 0.9f, BlurMaskFilter.Blur.NORMAL)
        })
        c.drawArc(box, -90f, sweep, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND
            shader = SweepGradient(s / 2f, s / 2f,
                intArrayOf(accent, glowColor, accent), floatArrayOf(0f, 0.5f, 1f))
        })
        return bmp
    }

    /* ---------- the stamp beside each habit ---------- */

    /** Hollow in the habit's own colour until it is kept, then filled with a tick. */
    fun stamp(size: Int, color: Int, done: Boolean): Bitmap {
        val s = size.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = s / 2f; val r = s * 0.42f

        if (!done) {
            c.drawCircle(cx, cx, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = s * 0.075f
                this.color = withAlpha(color, 120)
            })
            return bmp
        }
        c.drawCircle(cx, cx, r * 1.16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = withAlpha(color, 55)
            maskFilter = BlurMaskFilter(s * 0.09f, BlurMaskFilter.Blur.NORMAL)
        })
        c.drawCircle(cx, cx, r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, s.toFloat(), s.toFloat(),
                lighten(color, 0.22f), color, Shader.TileMode.CLAMP)
        })
        val tick = Path().apply {
            moveTo(s * 0.30f, s * 0.51f); lineTo(s * 0.44f, s * 0.65f); lineTo(s * 0.71f, s * 0.36f)
        }
        c.drawPath(tick, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = s * 0.105f
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
            this.color = Color.WHITE
        })
        return bmp
    }

    /* ---------- helpers ---------- */

    private fun strokePaint(c: Int, w: Float, a: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = w.coerceAtLeast(0.6f); color = withAlpha(c, a)
    }

    fun withAlpha(c: Int, a: Int) = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    fun lighten(c: Int, f: Float): Int {
        val k = f.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(c) + (255 - Color.red(c)) * k).toInt(),
            (Color.green(c) + (255 - Color.green(c)) * k).toInt(),
            (Color.blue(c) + (255 - Color.blue(c)) * k).toInt())
    }
}
