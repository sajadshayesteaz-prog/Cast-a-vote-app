package ir.shayesteh.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import org.json.JSONObject

/** The palette and the measurements every widget needs, in one place. */
class Face(val ctx: Context, val d: JSONObject) {

    val surface = col("surface", "#0B1F19")
    val surface2 = col("surface2", "#142E26")
    val line = col("line", "#1E3B32")
    val ink = col("ink", "#E6F5EE")
    val muted = col("muted", "#6F9287")
    val accent = col("accent", "#34D399")
    val accent2 = col("accent2", "#6EE7B7")
    val pattern = col("pattern", "#9FCDBA")
    val rtl = d.optBoolean("rtl")

    fun col(key: String, fallback: String): Int {
        val s = d.optJSONObject("colors")?.optString(key)
        if (s.isNullOrEmpty()) return Color.parseColor(fallback)
        return try { Color.parseColor(s) } catch (e: Exception) { Color.parseColor(fallback) }
    }

    fun habit(s: String?): Int {
        if (s.isNullOrEmpty()) return accent
        return try { Color.parseColor(s) } catch (e: Exception) { accent }
    }

    /**
     * Persian digits are not decoration: the app shows them everywhere, and a
     * widget counting in Latin beside it looks like a different program. The
     * page sends its own glyphs and the widget counts for itself, so a tap
     * made while the app is closed still updates the number.
     */
    fun digits(n: Int): String {
        val g = d.optString("digits", "")
        if (g.length < 10) return n.toString()
        return n.toString().map { if (it in '0'..'9') g[it - '0'] else it }.joinToString("")
    }

    fun tally(d: JSONObject): String {
        if (!d.optBoolean("tally", true)) return ""
        val rows = d.optJSONArray("rows") ?: return ""
        val n = rows.length()
        if (n == 0) return ""
        val done = (0 until n).count { rows.optJSONObject(it)?.optBoolean("done") == true }
        return digits(done) + "/" + digits(n)
    }

    fun px(dp: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, dp, ctx.resources.displayMetrics).toInt()

    /**
     * Paints the card behind the content. The bitmap is capped: a widget can be
     * wide, and there is a budget for what a RemoteViews may carry.
     */
    fun paintCard(v: RemoteViews, id: Int, wDp: Int, hDp: Int) {
        var w = px(wDp.toFloat()).coerceAtLeast(px(80f))
        var h = px(hDp.toFloat()).coerceAtLeast(px(60f))
        val cap = 460
        val k = minOf(1f, cap.toFloat() / maxOf(w, h))
        w = (w * k).toInt().coerceAtLeast(1)
        h = (h * k).toInt().coerceAtLeast(1)
        v.setImageViewBitmap(id, Ground.card(w, h, surface, surface2, pattern, accent, line))
    }

    companion object {
        /** The widget's own size, which is the only honest basis for drawing it. */
        fun size(mgr: AppWidgetManager, id: Int, fallbackW: Int, fallbackH: Int): Pair<Int, Int> {
            val o: Bundle? = try { mgr.getAppWidgetOptions(id) } catch (e: Exception) { null }
            val w = o?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val h = o?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
            return Pair(if (w > 0) w else fallbackW, if (h > 0) h else fallbackH)
        }
    }
}
