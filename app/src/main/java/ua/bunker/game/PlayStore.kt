package ua.bunker.game

import android.app.Activity
import android.app.Application
import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import java.lang.ref.WeakReference
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/**
 * Покупка розширень через Google Play Billing: одноразові товари (не підписки).
 *
 * - Куплене запам'ятовується на пристрої, щоб розширення працювало й без інтернету.
 * - Під час кожного повернення в гру покупки перечитуються з Google Play: так підтягуються
 *   покупки з інших пристроїв того самого акаунта Google і зникають повернені кошти (refund).
 * - Кожну покупку треба підтвердити (acknowledge) протягом 3 днів, інакше Google поверне гроші.
 * - Якщо у збірку передано відкритий ключ ліцензії (PLAY_LICENSE_KEY), підпис покупки перевіряється.
 */
class PlayStore(app: Application, private val track: (String, Map<String, Any>) -> Unit) : Store, PurchasesUpdatedListener {
    private val prefs = app.getSharedPreferences("store", Context.MODE_PRIVATE)
    private val productIds = Packs.all.map { it.productId }

    override var owned by mutableStateOf(prefs.getStringSet(KEY_OWNED, null)?.toSet().orEmpty())
        private set
    override var message by mutableStateOf<String?>(null)
        private set
    private var details by mutableStateOf<Map<String, ProductDetails>>(emptyMap())

    /** Поточний екран гри — Google Play відкриває над ним вікно оплати. */
    var activity: WeakReference<Activity>? = null

    private val client: BillingClient = BillingClient.newBuilder(app)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()
    private var connecting = false

    /** Підключитися до Google Play, завантажити ціни й перечитати покупки (тихо). */
    fun start() = connect { loadDetails(); refresh(silent = true) }

    override fun price(productId: String): String? = details[productId]?.oneTimePurchaseOfferDetails?.formattedPrice

    override fun buy(productId: String) {
        message = null
        val act = activity?.get() ?: return
        val d = details[productId]
        if (d == null) {
            message = tr("The store is still loading. Try again in a moment.", "Магазин ще завантажується. Спробуй за мить.", "Магазин ещё загружается. Попробуй через мгновение.", "Der Shop lädt noch. Versuch es gleich noch einmal.", "La tienda aún se está cargando. Inténtalo en un momento.", "Il negozio si sta ancora caricando. Riprova tra un attimo.", "A loja ainda está carregando. Tente de novo em instantes.")
            start()
            return
        }
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d).build()))
            .build()
        val r = client.launchBillingFlow(act, flow)
        if (r.responseCode != BillingResponseCode.OK) fail(r)
        else track("pack_checkout", mapOf("product" to productId))
    }

    override fun restore() {
        message = null
        connect { refresh(silent = false) }
    }

    override fun onPurchasesUpdated(r: BillingResult, purchases: MutableList<Purchase>?) {
        when (r.responseCode) {
            BillingResponseCode.OK -> purchases.orEmpty().forEach { handle(it, fresh = true) }
            BillingResponseCode.USER_CANCELED -> Unit
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh(silent = true)
            else -> fail(r)
        }
    }

    // ---------------- далі — внутрішнє ----------------

    private fun connect(then: () -> Unit) {
        if (client.isReady) { then(); return }
        if (connecting) return
        connecting = true
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(r: BillingResult) {
                connecting = false
                if (r.responseCode == BillingResponseCode.OK) then() else fail(r)
            }
            override fun onBillingServiceDisconnected() { connecting = false }
        })
    }

    private fun loadDetails() {
        val params = QueryProductDetailsParams.newBuilder().setProductList(
            productIds.map {
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(it).setProductType(BillingClient.ProductType.INAPP).build()
            }
        ).build()
        client.queryProductDetailsAsync(params) { r, result ->
            if (r.responseCode == BillingResponseCode.OK) details = result.productDetailsList.associateBy { it.productId }
        }
    }

    /** Перечитати всі покупки. Те, чого Google Play більше не повертає (повернення коштів), зникає. */
    private fun refresh(silent: Boolean) {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { r, list ->
            if (r.responseCode != BillingResponseCode.OK) { if (!silent) fail(r); return@queryPurchasesAsync }
            val valid = list.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && verified(it) }
            valid.forEach { handle(it, fresh = false) }
            save(valid.flatMap { it.products }.filter { it in productIds }.toSet())
            if (list.any { it.purchaseState == Purchase.PurchaseState.PENDING }) message = pendingText()
            else if (!silent) message =
                if (owned.isEmpty()) tr("No purchases found for this Google account.", "Покупок на цьому акаунті Google не знайдено.", "Покупок на этом аккаунте Google не найдено.", "Für dieses Google-Konto wurden keine Käufe gefunden.", "No hay compras en esta cuenta de Google.", "Nessun acquisto trovato per questo account Google.", "Nenhuma compra encontrada nesta conta Google.")
                else tr("Purchases restored.", "Покупки відновлено.", "Покупки восстановлены.", "Käufe wiederhergestellt.", "Compras restauradas.", "Acquisti ripristinati.", "Compras restauradas.")
        }
    }

    private fun handle(p: Purchase, fresh: Boolean) {
        when (p.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                if (!verified(p)) return
                save(owned + p.products.filter { it in productIds })
                if (!p.isAcknowledged) {
                    client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) { }
                }
                if (fresh) {
                    message = tr("Thank you! The expansion is unlocked.", "Дякуємо! Розширення відкрито.", "Спасибо! Расширение открыто.", "Danke! Die Erweiterung ist freigeschaltet.", "¡Gracias! La expansión está desbloqueada.", "Grazie! L'espansione è sbloccata.", "Obrigado! A expansão foi desbloqueada.")
                    p.products.forEach { track("pack_purchased", mapOf("product" to it)) }
                }
            }
            Purchase.PurchaseState.PENDING -> message = pendingText()
            else -> Unit
        }
    }

    private fun save(set: Set<String>) {
        owned = set
        prefs.edit().putStringSet(KEY_OWNED, set).apply()
    }

    /** Перевірка підпису покупки відкритим ключем із Play Console (якщо ключ вшито у збірку). */
    private fun verified(p: Purchase): Boolean {
        val key = BuildConfig.PLAY_LICENSE_KEY
        if (key.isBlank()) return true
        return runCatching {
            val pub = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.decode(key, Base64.DEFAULT)))
            Signature.getInstance("SHA1withRSA").run {
                initVerify(pub)
                update(p.originalJson.toByteArray())
                verify(Base64.decode(p.signature, Base64.DEFAULT))
            }
        }.getOrDefault(false)
    }

    private fun pendingText() = tr(
        "The payment is still being processed. The expansion will open as soon as Google Play confirms it.",
        "Оплата ще обробляється. Розширення відкриється, щойно Google Play її підтвердить.",
        "Оплата ещё обрабатывается. Расширение откроется, как только Google Play её подтвердит.",
        "Die Zahlung wird noch bearbeitet. Die Erweiterung wird freigeschaltet, sobald Google Play sie bestätigt.",
        "El pago aún se está procesando. La expansión se abrirá en cuanto Google Play lo confirme.",
        "Il pagamento è ancora in elaborazione. L'espansione si aprirà appena Google Play lo conferma.",
        "O pagamento ainda está sendo processado. A expansão será aberta assim que o Google Play confirmar.",
    )

    private fun fail(r: BillingResult) {
        message = when (r.responseCode) {
            BillingResponseCode.BILLING_UNAVAILABLE, BillingResponseCode.FEATURE_NOT_SUPPORTED ->
                tr("Purchases via Google Play aren't available on this device.", "Покупки через Google Play недоступні на цьому пристрої.", "Покупки через Google Play недоступны на этом устройстве.", "Käufe über Google Play sind auf diesem Gerät nicht verfügbar.", "Las compras con Google Play no están disponibles en este dispositivo.", "Gli acquisti tramite Google Play non sono disponibili su questo dispositivo.", "Compras pelo Google Play não estão disponíveis neste aparelho.")
            BillingResponseCode.SERVICE_UNAVAILABLE, BillingResponseCode.SERVICE_DISCONNECTED, BillingResponseCode.NETWORK_ERROR ->
                tr("No connection to Google Play. Check the internet and try again.", "Немає зв'язку з Google Play. Перевір інтернет і спробуй ще раз.", "Нет связи с Google Play. Проверь интернет и попробуй ещё раз.", "Keine Verbindung zu Google Play. Prüfe das Internet und versuch es erneut.", "No hay conexión con Google Play. Revisa internet e inténtalo de nuevo.", "Nessuna connessione a Google Play. Controlla internet e riprova.", "Sem conexão com o Google Play. Verifique a internet e tente de novo.")
            BillingResponseCode.ITEM_UNAVAILABLE ->
                tr("This expansion isn't on sale yet.", "Це розширення ще не продається.", "Это расширение ещё не продаётся.", "Diese Erweiterung ist noch nicht im Verkauf.", "Esta expansión aún no está a la venta.", "Questa espansione non è ancora in vendita.", "Esta expansão ainda não está à venda.")
            else -> tr("Google Play error", "Помилка Google Play", "Ошибка Google Play", "Google-Play-Fehler", "Error de Google Play", "Errore di Google Play", "Erro do Google Play") + " (${r.responseCode})"
        }
    }

    private companion object {
        const val KEY_OWNED = "owned"
    }
}
