package ir.shayesteh.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.widget.RemoteViews

/**
 * The small one. An arc of how far today has come, the count inside it, and
 * the app's own field behind. Meant to be looked at, not read.
 */
class CountWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) =
        ids.forEach { draw(ctx, mgr, it) }

    /** Resizing changes what we should draw, so redraw rather than stretch. */
    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, o: Bundle) =
        draw(ctx, mgr, id)

    companion object {
        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, CountWidget::class.java))
                .forEach { draw(ctx, mgr, it) }
        }

        private fun draw(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val d = Store.data(ctx)
            val f = Face(ctx, d)
            val v = RemoteViews(ctx.packageName, R.layout.widget_count)
            val (wDp, hDp) = Face.size(mgr, id, 110, 110)

            f.paintCard(v, R.id.w_card, wDp, hDp)

            val rows = d.optJSONArray("rows")
            val n = rows?.length() ?: 0
            var done = 0
            for (i in 0 until n) if (rows!!.optJSONObject(i)?.optBoolean("done") == true) done++

            /* the ring is the widget; size it to whatever room the user gave us */
            val side = f.px(minOf(wDp, hDp).toFloat() * 0.74f).coerceIn(80, 300)
            v.setImageViewBitmap(R.id.w_ring,
                Ground.ring(side, done, n, f.accent, f.line, f.accent2))

            v.setTextViewText(R.id.w_count,
                if (n == 0) "" else f.digits(done) + "/" + f.digits(n))
            v.setTextColor(R.id.w_count, if (n > 0 && done >= n) f.accent else f.ink)
            v.setTextViewText(R.id.w_label, d.optString("label", ""))
            v.setTextColor(R.id.w_label, f.muted)

            v.setOnClickPendingIntent(R.id.w_root, Widgets.openApp(ctx))
            mgr.updateAppWidget(id, v)
        }
    }
}
