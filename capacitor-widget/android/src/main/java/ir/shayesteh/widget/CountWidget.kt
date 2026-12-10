package ir.shayesteh.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** The small one: how much of today is done, and a way in. */
class CountWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { draw(ctx, mgr, it) }
    }

    companion object {
        fun refresh(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, CountWidget::class.java))
            ids.forEach { draw(ctx, mgr, it) }
        }

        private fun draw(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val d = Store.data(ctx)
            val done = d.optInt("done", 0)
            val total = d.optInt("total", 0)
            val v = RemoteViews(ctx.packageName, R.layout.widget_count)
            v.setTextViewText(R.id.w_count, "$done/$total")
            v.setTextViewText(R.id.w_label, d.optString("label", ""))
            v.setOnClickPendingIntent(R.id.w_root, Widgets.openApp(ctx))
            mgr.updateAppWidget(id, v)
        }
    }
}
