package ir.shayesteh.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * The widgets cannot read the WebView's localStorage, so the page mirrors the
 * slice they need into preferences and the widgets read only from here. One
 * file, two keys: what to draw, and what was tapped but not yet applied.
 */
object Store {
    private const val FILE = "cast_a_vote_widget"
    private const val K_DATA = "data"
    private const val K_PENDING = "pending"

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun putData(ctx: Context, json: String) {
        prefs(ctx).edit().putString(K_DATA, json).apply()
    }

    fun data(ctx: Context): JSONObject =
        try { JSONObject(prefs(ctx).getString(K_DATA, "") ?: "") } catch (e: Exception) { JSONObject() }

    /** A tap is queued rather than applied: only the page owns the real log. */
    fun queue(ctx: Context, habitId: String, date: String) {
        val p = prefs(ctx)
        val arr = try { JSONArray(p.getString(K_PENDING, "[]")) } catch (e: Exception) { JSONArray() }
        arr.put(JSONObject().put("id", habitId).put("date", date).put("at", System.currentTimeMillis()))
        p.edit().putString(K_PENDING, arr.toString()).apply()
    }

    /** Read and clear in one step, so a tap can never be applied twice. */
    fun takePending(ctx: Context): String {
        val p = prefs(ctx)
        val out = p.getString(K_PENDING, "[]") ?: "[]"
        p.edit().putString(K_PENDING, "[]").apply()
        return out
    }

    /**
     * Until the app next opens and does the real sums, the widget still has to
     * look like it heard the tap, so the mirrored row is flipped here too.
     */
    fun markDoneLocally(ctx: Context, habitId: String) {
        val d = data(ctx)
        val rows = d.optJSONArray("rows") ?: return
        var changed = false
        for (i in 0 until rows.length()) {
            val r = rows.optJSONObject(i) ?: continue
            if (r.optString("id") == habitId && !r.optBoolean("done")) {
                r.put("done", true); changed = true
            }
        }
        if (!changed) return
        val done = (0 until rows.length()).count { rows.optJSONObject(it)?.optBoolean("done") == true }
        d.put("done", done)
        putData(ctx, d.toString())
    }
}
