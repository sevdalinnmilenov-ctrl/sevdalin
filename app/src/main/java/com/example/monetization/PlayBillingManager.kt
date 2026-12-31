package com.example.monetization

import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.auth.findActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val BILLING_TAG = "PlayBillingManager"

class PlayBillingManager(
    context: Context,
    private val onCoinsPurchased: (coins: Long, productId: String) -> Unit,
    private val onProPurchased: () -> Unit,
    private val onMessage: (String) -> Unit,
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _productDetailsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetailsMap: StateFlow<Map<String, ProductDetails>> = _productDetailsMap.asStateFlow()

    private val _statusText = MutableStateFlow("Google Play bağlantısı kuruluyor…")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enableAutoServiceReconnection()
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            _isConnected.value = true
            queryProducts()
            restorePurchases(silent = true)
            return
        }
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _isConnected.value = true
                    _statusText.value = "Google Play bağlantısı hazır."
                    queryProducts()
                    restorePurchases(silent = true)
                } else {
                    _isConnected.value = false
                    _statusText.value = "Google Play ödeme sistemi şu an kullanılamıyor. Ürünler Play Console'da tanımlandığında aktif olur."
                    Log.w(BILLING_TAG, "Billing setup unavailable: ${result.responseCode} ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                _isConnected.value = false
                Log.w(BILLING_TAG, "Billing service disconnected.")
            }
        })
    }

    fun queryProducts() {
        if (!billingClient.isReady) return
        val productList = MonetizationConfig.ALL_INAPP_PRODUCT_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val map = queryResult.productDetailsList.associateBy { it.productId }
                _productDetailsMap.value = map
                _statusText.value = if (map.isEmpty()) {
                    "Ürünler henüz Google Play Console'da yayınlanmamış."
                } else {
                    "Google Play mağaza fiyatları güncel."
                }
            } else {
                Log.w(BILLING_TAG, "Failed to query products: ${billingResult.debugMessage}")
            }
        }
    }

    fun launchPurchase(context: Context, productId: String) {
        val activity = context.findActivity() ?: run {
            onMessage("Satın alma ekranı açılamadı.")
            return
        }
        if (!billingClient.isReady) {
            onMessage("Google Play Store bağlantısı hazır değil. Yayın öncesi test için Play Console hesabı gerekir.")
            return
        }
        val details = _productDetailsMap.value[productId]
        if (details == null) {
            onMessage("Bu ürün ($productId) henüz Google Play Console'da tanımlanmamış.")
            return
        }
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK &&
            result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            onMessage("Satın alma başlatılamadı (${result.responseCode}).")
        }
    }

    fun restorePurchases(silent: Boolean = false) {
        if (!billingClient.isReady) {
            if (!silent) onMessage("Google Play Store bağlantısı hazır değil.")
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                var foundPro = false
                purchases.forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        handlePurchase(purchase)
                        if (MonetizationConfig.PRODUCT_PRO_LIFETIME in purchase.products) {
                            foundPro = true
                        }
                    }
                }
                if (!silent) {
                    onMessage(
                        if (foundPro) "Pro üyeliğin geri yüklendi!" else "Geri yüklenecek önceki satın alım bulunamadı."
                    )
                }
            } else if (!silent) {
                onMessage("Satın alımlar kontrol edilemedi.")
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: List<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach(::handlePurchase)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                onMessage("Satın alma iptal edildi.")
            }
            else -> {
                Log.w(BILLING_TAG, "Purchase error: ${billingResult.responseCode} ${billingResult.debugMessage}")
                onMessage("Satın alma tamamlanamadı.")
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val productId = purchase.products.firstOrNull() ?: return

        val coinAmount = MonetizationConfig.CONSUMABLE_COIN_AMOUNTS[productId]
        if (coinAmount != null) {
            val consumeParams = ConsumeParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.consumeAsync(consumeParams) { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    onCoinsPurchased(coinAmount, productId)
                } else {
                    Log.w(BILLING_TAG, "Failed to consume $productId: ${result.debugMessage}")
                }
            }
        } else if (productId == MonetizationConfig.PRODUCT_PRO_LIFETIME) {
            if (!purchase.isAcknowledged) {
                val ackParams = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.acknowledgePurchase(ackParams) { result ->
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        onProPurchased()
                    } else {
                        Log.w(BILLING_TAG, "Failed to acknowledge Pro: ${result.debugMessage}")
                    }
                }
            } else {
                onProPurchased()
            }
        }
    }

    fun endConnection() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
        _isConnected.value = false
    }
}
