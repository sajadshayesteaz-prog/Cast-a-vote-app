package ir.shayesteh.widget

import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin

@CapacitorPlugin(name = "Widget")
class WidgetPlugin : Plugin() {

    /** The page hands over what the widgets should show. */
    @PluginMethod
    fun sync(call: PluginCall) {
        val payload = call.getString("payload")
        if (payload.isNullOrEmpty()) { call.reject("no-payload"); return }
        val ctx = context ?: run { call.reject("no-context"); return }
        Store.putData(ctx, payload)
        Widgets.refreshAll(ctx)
        call.resolve()
    }

    /** Taps made on the home screen, handed over once and then forgotten. */
    @PluginMethod
    fun takePending(call: PluginCall) {
        val ctx = context ?: run { call.reject("no-context"); return }
        val ret = JSObject()
        ret.put("pending", Store.takePending(ctx))
        call.resolve(ret)
    }
}
