package ir.shayesteh.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

/**
 * The list one. Android resizes widgets, so instead of shipping a widget per
 * size this one has six rows and hides the ones that do not fit the height it
 * was given. One widget, every size, no duplicated layouts.
 */
class ListWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { draw(ctx, mgr, it) }
    }

    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        draw(ctx, mgr, id)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Widgets.ACTION_TICK) {
            val hid = intent.getStringExtra(Widgets.EXTRA_ID)
            val date = intent.getStringExtra(Widgets.EXTRA_DATE)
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
        private val ROW_ROOT = intArrayOf(R.id.r0, R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5)
        private val ROW_NAME = intArrayOf(R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5)
        private val ROW_TICK = intArrayOf(R.id.t0, R.id.t1, R.id.t2, R.id.t3, R.id.t4, R.id.t5)

        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, ListWidget::class.java))
                .forEach { draw(ctx, mgr, it) }
        }

        /** Roughly one row per 48dp of the height the launcher handed us. */
        private fun capacityFor(mgr: AppWidgetManager, id: Int): Int {
            val h = try {
                mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            } catch (e: Exception) { 0 }
            if (h <= 0) return 3
            return ((h - 28) / 46).coerceIn(1, ROW_ROOT.size)
        }

        private fun draw(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val d = Store.data(ctx)
            val rows = d.optJSONArray("rows")
            val v = RemoteViews(ctx.packageName, R.layout.widget_list)

            v.setTextViewText(R.id.w_title, d.optString("title", ""))
            v.setTextViewText(R.id.w_tally, d.optInt("done", 0).toString() + "/" + d.optInt("total", 0))
            v.setOnClickPendingIntent(R.id.w_head, Widgets.openApp(ctx))

            val date = d.optString("date", "")
            /* the page can turn the tick buttons off; then the rows are a
               read-only glance and tapping anywhere opens the app */
            val tappable = d.optBoolean("tick", true)
            val cap = capacityFor(mgr, id)
            val n = rows?.length() ?: 0

            for (i in ROW_ROOT.indices) {
                if (i >= cap || i >= n) { v.setViewVisibility(ROW_ROOT[i], View.GONE); continue }
                val r = rows!!.optJSONObject(i)
                if (r == null) { v.setViewVisibility(ROW_ROOT[i], View.GONE); continue }
                val done = r.optBoolean("done")
                v.setViewVisibility(ROW_ROOT[i], View.VISIBLE)
                v.setTextViewText(ROW_NAME[i], r.optString("name"))
                v.setTextViewText(ROW_TICK[i], if (done) "\u2713" else "")
                v.setInt(ROW_TICK[i], "setBackgroundResource",
                    if (done) R.drawable.w_dot_on else R.drawable.w_dot_off)
                /* a tapped row is already done, so it gets no tap target */
                v.setOnClickPendingIntent(
                    ROW_TICK[i],
                    if (done || !tappable) null else Widgets.tick(ctx, r.optString("id"), date, i)
                )
                if (!tappable) v.setOnClickPendingIntent(ROW_ROOT[i], Widgets.openApp(ctx))
            }

            if (n == 0) {
                v.setViewVisibility(R.id.w_empty, View.VISIBLE)
                v.setTextViewText(R.id.w_empty, d.optString("empty", ""))
            } else {
                v.setViewVisibility(R.id.w_empty, View.GONE)
            }
            mgr.updateAppWidget(id, v)
        }
    }
}
