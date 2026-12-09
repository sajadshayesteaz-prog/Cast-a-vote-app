package ir.shayesteh.poolakey

import com.getcapacitor.JSArray
import com.getcapacitor.JSObject
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import ir.cafebazaar.poolakey.Connection
import ir.cafebazaar.poolakey.Payment
import ir.cafebazaar.poolakey.config.PaymentConfiguration
import ir.cafebazaar.poolakey.config.SecurityCheck
import ir.cafebazaar.poolakey.entity.PurchaseState
import ir.cafebazaar.poolakey.request.PurchaseRequest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * The page is one HTML file with no bundler, so this plugin ships no
 * JavaScript of its own: the page reaches it through
 * window.Capacitor.Plugins.Poolakey, which Capacitor registers for us.
 *
 * Nothing here reads a device id. Bazaar's contract forbids tying one purchase
 * to one device, and a household with two phones should see one subscription.
 * What Bazaar says about the signed-in account is the whole answer.
 *
 * The signatures below come from Poolakey's own source, not from its wiki:
 * the wiki still documents a requestCode that PurchaseRequest has not carried
 * for some versions.
 */
@CapacitorPlugin(name = "Poolakey")
class PoolakeyPlugin : Plugin() {

    private var payment: Payment? = null
    private var connection: Connection? = null

    /** connect({ rsaKey }) → { connected: true } once Bazaar's service answers */
    @PluginMethod
    fun connect(call: PluginCall) {
        val rsaKey = call.getString("rsaKey").orEmpty()
        if (rsaKey.isBlank()) {
            // a named refusal beats a security check that quietly passes
            call.reject("no-rsa-key")
            return
        }
        if (connection != null) {
            call.resolve(JSObject().put("connected", true))
            return
        }
        val config = PaymentConfiguration(
            localSecurityCheck = SecurityCheck.Enable(rsaPublicKey = rsaKey)
        )
        val p = Payment(context = context, config = config)
        payment = p

        // the service can reconnect later and call back a second time, and a
        // PluginCall may only be answered once
        val answered = AtomicBoolean(false)
        activity.runOnUiThread {
            connection = p.connect {
                connectionSucceed {
                    if (answered.compareAndSet(false, true)) {
                        call.resolve(JSObject().put("connected", true))
                    }
                }
                connectionFailed { throwable ->
                    connection = null
                    if (answered.compareAndSet(false, true)) {
                        call.reject(throwable.message ?: "connection-failed")
                    }
                }
                disconnected { connection = null }
            }
        }
    }

    /** subscribe({ productId }) → { purchased, canceled, token, productId } */
    @PluginMethod
    fun subscribe(call: PluginCall) {
        val p = payment
        val productId = call.getString("productId").orEmpty()
        if (p == null) { call.reject("not-connected"); return }
        if (productId.isBlank()) { call.reject("no-product-id"); return }

        val request = PurchaseRequest(productId = productId)
        val answered = AtomicBoolean(false)
        activity.runOnUiThread {
            p.subscribeProduct(
                registry = activity.activityResultRegistry,
                request = request
            ) {
                failedToBeginFlow { throwable ->
                    if (answered.compareAndSet(false, true)) {
                        call.reject(throwable.message ?: "flow-failed")
                    }
                }
                purchaseSucceed { info ->
                    if (answered.compareAndSet(false, true)) {
                        call.resolve(
                            JSObject()
                                .put("purchased", true)
                                .put("token", info.purchaseToken)
                                .put("productId", info.productId)
                        )
                    }
                }
                purchaseCanceled {
                    if (answered.compareAndSet(false, true)) {
                        call.resolve(JSObject().put("purchased", false).put("canceled", true))
                    }
                }
                purchaseFailed { throwable ->
                    if (answered.compareAndSet(false, true)) {
                        call.reject(throwable.message ?: "purchase-failed")
                    }
                }
            }
        }
    }

    /**
     * querySubscriptions() → { productIds: [...] }
     *
     * This is the one that matters on every launch: it is how a second phone,
     * or the same phone after a reinstall, learns the account already paid.
     * Refunded rows are dropped - Bazaar returns them, and a refund is not a
     * subscription.
     */
    @PluginMethod
    fun querySubscriptions(call: PluginCall) {
        val p = payment
        if (p == null) { call.reject("not-connected"); return }
        p.getSubscribedProducts {
            querySucceed { products ->
                val ids = JSArray()
                products
                    .filter { it.purchaseState == PurchaseState.PURCHASED }
                    .forEach { ids.put(it.productId) }
                call.resolve(JSObject().put("productIds", ids))
            }
            queryFailed { throwable -> call.reject(throwable.message ?: "query-failed") }
        }
    }

    override fun handleOnDestroy() {
        connection?.disconnect()
        connection = null
        super.handleOnDestroy()
    }
}
