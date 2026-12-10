package ir.shayesteh.agenda

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CalendarContract
import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import com.getcapacitor.annotation.Permission
import com.getcapacitor.annotation.PermissionCallback
import org.json.JSONObject
import java.util.Calendar

/**
 * Reads the phone's calendar so somebody's actual week can become habits
 * without exporting a file from one app and importing it into another.
 *
 * Read only, and nothing is kept: the events are handed to the page, which
 * shows them for picking. Whatever is not picked is forgotten when the sheet
 * closes.
 */
@CapacitorPlugin(
    name = "Agenda",
    permissions = [Permission(alias = "calendar", strings = [Manifest.permission.READ_CALENDAR])]
)
class AgendaPlugin : Plugin() {

    @PluginMethod
    fun check(call: PluginCall) {
        val ret = JSObject()
        ret.put("granted", granted())
        call.resolve(ret)
    }

    @PluginMethod
    fun read(call: PluginCall) {
        if (granted()) { collect(call); return }
        requestPermissionForAlias("calendar", call, "afterPermission")
    }

    @PermissionCallback
    private fun afterPermission(call: PluginCall) {
        if (!granted()) { call.reject("denied"); return }
        collect(call)
    }

    private fun granted(): Boolean {
        val ctx = context ?: return false
        return ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
    }

    /**
     * Instances rather than Events: a weekly meeting is one Event row but many
     * instances, and it is the instances that say what a week actually looks
     * like. A fortnight is enough to see every weekday at least twice.
     */
    private fun collect(call: PluginCall) {
        val ctx = context ?: run { call.reject("no-context"); return }
        val days = call.getInt("days") ?: 14
        val from = Calendar.getInstance().timeInMillis
        val to = from + days.coerceIn(1, 60) * 86_400_000L

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uri, from)
        ContentUris.appendId(uri, to)

        val cols = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.RRULE
        )

        val out = JSArray()
        var cur: Cursor? = null
        try {
            cur = ctx.contentResolver.query(
                uri.build(), cols, null, null, CalendarContract.Instances.BEGIN + " ASC"
            )
            val seen = HashSet<String>()
            while (cur != null && cur.moveToNext() && out.length() < 400) {
                val title = cur.getString(0) ?: continue
                if (title.isBlank()) continue
                val begin = cur.getLong(1)
                val allDay = cur.getInt(3) == 1
                if (allDay) continue      /* no time of day, so nothing to schedule against */

                val c = Calendar.getInstance().apply { timeInMillis = begin }
                val hh = c.get(Calendar.HOUR_OF_DAY)
                val mm = c.get(Calendar.MINUTE)
                /* Calendar.SUNDAY is 1; the page counts days from 0 */
                val dow = c.get(Calendar.DAY_OF_WEEK) - 1
                val time = String.format("%02d:%02d", hh, mm)

                /* the same thing at the same time on the same weekday is one
                   habit, however many times it recurs in the fortnight */
                val key = "$title|$time|$dow"
                if (!seen.add(key)) continue

                out.put(
                    JSONObject()
                        .put("title", title.trim())
                        .put("time", time)
                        .put("day", dow)
                        .put("mins", ((cur.getLong(2) - begin) / 60000L).toInt())
                        .put("calendar", cur.getString(4) ?: "")
                        .put("repeats", !cur.getString(5).isNullOrEmpty())
                )
            }
        } catch (e: Exception) {
            call.reject("read-failed: " + e.message)
            return
        } finally {
            try { cur?.close() } catch (e: Exception) {}
        }

        val ret = JSObject()
        ret.put("events", out)
        call.resolve(ret)
    }
}
