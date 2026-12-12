package ir.shayesteh.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject

/**
 * Today's habits, each with a stamp to press. The card behind them is the
 * app's own field, and each stamp carries that habit's colour, so the widget
 * reads as a piece of the app rather than a list that happens to sit near it.
 */
class ListWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) =
        ids.forEach { draw(ctx, mgr, it) }

    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, o: Bundle) =
        draw(ctx, mgr, id)

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Widgets.ACTION_TICK) {
            val hid = intent.getStringExtra("habitId")
            val date = intent.getStringExtra("date")
            if (!hid.isNullOrEmpty() && !date.isNullOrEmpty()) {
                Store.queue(ctx, hid, date)
                Store.markDoneLocally(ctx, hid)
                Widgets.refreshAll(ctx)
            }
            return
        }
        super.onReceive(ctx, intent)
    }

    companion object {
        private val ROWS = intArrayOf(R.id.r0, R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5)
        private val NAMES = intArrayOf(R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5)
        private val HINTS = intArrayOf(R.id.h0, R.id.h1, R.id.h2, R.id.h3, R.id.h4, R.id.h5)
        private val STAMPS = intArrayOf(R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5)

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, ListWidget::class.java))
                .forEach { draw(ctx, mgr, it) }
        }

        /** How many rows the height actually affords, so nothing is ever clipped. */
        private fun capacityFor(hDp: Int): Int = ((hDp - 42) / 36).coerceIn(1, 6)

        private fun draw(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val d = Store.data(ctx)
            val f = Face(ctx, d)
            val v = RemoteViews(ctx.packageName, R.layout.widget_list)
            val (wDp, hDp) = Face.size(mgr, id, 250, 180)

            f.paintCard(v, R.id.w_card, wDp, hDp)
            v.setInt(R.id.w_root, "setLayoutDirection",
                if (f.rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR)

            v.setTextViewText(R.id.w_title, d.optString("title", ""))
            v.setTextColor(R.id.w_title, f.muted)
            v.setTextViewText(R.id.w_tally, f.tally(d))
            v.setTextColor(R.id.w_tally, f.accent)
            v.setInt(R.id.w_rule, "setColorFilter", Ground.withAlpha(f.line, 200))

            val rows = d.optJSONArray("rows")
            val n = rows?.length() ?: 0
            val room = capacityFor(hDp)
            val tickable = d.optBoolean("tick", true)
            val date = d.optString("date", "")
            val stampPx = f.px(30f)

            if (n == 0) {
                v.setViewVisibility(R.id.w_empty, View.VISIBLE)
                v.setTextViewText(R.id.w_empty, d.optString("empty", ""))
                v.setTextColor(R.id.w_empty, f.muted)
            } else {
                v.setViewVisibility(R.id.w_empty, View.GONE)
            }

            for (i in ROWS.indices) {
                if (i >= minOf(n, room)) { v.setViewVisibility(ROWS[i], View.GONE); continue }
                val r: JSONObject = rows!!.optJSONObject(i) ?: continue
                val done = r.optBoolean("done")
                val colour = f.habit(r.optString("color"))

                v.setViewVisibility(ROWS[i], View.VISIBLE)
                v.setTextViewText(NAMES[i], r.optString("name"))
                /* a kept habit steps back rather than disappears */
                v.setTextColor(NAMES[i], if (done) f.muted else f.ink)
                v.setTextViewText(HINTS[i], r.optString("hint", ""))
                v.setTextColor(HINTS[i], Ground.withAlpha(f.muted, 190))
                v.setImageViewBitmap(STAMPS[i], Ground.stamp(stampPx, colour, done))

                val hid = r.optString("id")
                if (tickable && !done && hid.isNotEmpty() && date.isNotEmpty()) {
                    v.setOnClickPendingIntent(STAMPS[i], Widgets.tick(ctx, hid, date, i))
                } else {
                    v.setOnClickPendingIntent(STAMPS[i], Widgets.openApp(ctx))
                }
            }

            /* the last row of a full list would otherwise swallow the whole card */
            v.setOnClickPendingIntent(R.id.w_head, Widgets.openApp(ctx))
            mgr.updateAppWidget(id, v)
        }
    }
}
