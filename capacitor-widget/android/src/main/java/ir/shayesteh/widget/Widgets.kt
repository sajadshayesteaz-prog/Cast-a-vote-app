package ir.shayesteh.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Widgets {
    const val ACTION_TICK = "ir.shayesteh.widget.TICK"
    const val EXTRA_ID = "habitId"
    const val EXTRA_DATE = "date"

    /** Immutable where the platform allows it; mutable is only for older ones. */
    private fun flags(): Int =
        if (android.os.Build.VERSION.SDK_INT >= 23)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else PendingIntent.FLAG_UPDATE_CURRENT

    fun openApp(ctx: Context): PendingIntent? {
        val i = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return null
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(ctx, 0, i, flags())
    }

    /**
     * Each row needs its own request code, or the system hands every row the
     * first row's intent and every tap logs the same habit.
     */
    fun tick(ctx: Context, habitId: String, date: String, slot: Int): PendingIntent {
        val i = Intent(ctx, ListWidget::class.java).apply {
            action = ACTION_TICK
            putExtra(EXTRA_ID, habitId)
            putExtra(EXTRA_DATE, date)
            data = android.net.Uri.parse("castavote://tick/$habitId/$date")
        }
        return PendingIntent.getBroadcast(ctx, 1000 + slot, i, flags())
    }

    fun refreshAll(ctx: Context) {
        CountWidget.refresh(ctx)
        ListWidget.refresh(ctx)
    }
}
