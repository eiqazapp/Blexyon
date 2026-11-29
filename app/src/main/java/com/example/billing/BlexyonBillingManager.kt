package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class BlexyonBillingManager(
    context: Context,
    private val onPurchaseTokenReady: (purchaseToken: String, productId: String) -> Unit,
    private val onBillingError: (message: String?) -> Unit
) : PurchasesUpdatedListener {

    private val _productDetails = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetails: StateFlow<Map<String, ProductDetails>> = _productDetails.asStateFlow()

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    fun startConnection() {
        if (billingClient.isReady) {
            _isReady.value = true
            querySubscriptionProducts()
            return
        }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _isReady.value = true
                        querySubscriptionProducts()
                    } else {
                        _isReady.value = false
                        Log.w(TAG, "Billing setup failed (${result.responseCode}): ${result.debugMessage}")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _isReady.value = false
                    Log.w(TAG, "Billing service disconnected")
                }
            })
        } catch (e: Exception) {
            _isReady.value = false
            Log.w(TAG, "Billing unavailable: ${e.message}")
        }
    }

    fun endConnection() {
        try {
            billingClient.endConnection()
        } catch (_: Exception) {
        } finally {
            _isReady.value = false
        }
    }

    fun querySubscriptionProducts() {
        if (!billingClient.isReady) return
        val productList = ALL_SUBSCRIPTION_SKUS.map { sku ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(sku)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                _productDetails.value = detailsResult.productDetailsList.associateBy { it.productId }
            } else {
                Log.w(TAG, "queryProductDetailsAsync failed (${result.responseCode}): ${result.debugMessage}")
            }
        }
    }

    fun formattedPrice(productId: String): String? {
        val details = _productDetails.value[productId] ?: return null
        val offer = details.subscriptionOfferDetails?.firstOrNull() ?: return null
        return offer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice
    }

    fun launchSubscriptionFlow(
        activity: Activity,
        productId: String,
        obfuscatedUserId: String
    ): Boolean {
        val details = _productDetails.value[productId] ?: return false
        val offers = details.subscriptionOfferDetails.orEmpty()
        val chosenOffer = offers.firstOrNull { offer ->
            offer.pricingPhases.pricingPhaseList.any { it.priceAmountMicros == 0L }
        } ?: offers.firstOrNull() ?: return false

        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .setOfferToken(chosenOffer.offerToken)
            .build()

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .setObfuscatedAccountId(obfuscatedUserId.take(64))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK &&
            result.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
        ) {
            onBillingError(result.debugMessage.ifBlank { null })
            return false
        }
        return true
    }

    fun restorePurchases(onEmpty: () -> Unit) {
        if (!billingClient.isReady) {
            onEmpty()
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        billingClient.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                onBillingError(result.debugMessage.ifBlank { null })
                return@queryPurchasesAsync
            }
            val activePurchase = purchases.firstOrNull {
                it.purchaseState == Purchase.PurchaseState.PURCHASED
            }
            if (activePurchase == null) {
                onEmpty()
            } else {
                handlePurchase(activePurchase)
            }
        }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { purchase ->
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        handlePurchase(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                // User cancelled gracefully; no error banner needed.
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                restorePurchases {}
            }
            else -> {
                onBillingError(result.debugMessage.ifBlank { null })
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        val productId = purchase.products.firstOrNull() ?: return
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    onPurchaseTokenReady(purchase.purchaseToken, productId)
                } else {
                    Log.w(TAG, "acknowledgePurchase failed: ${ackResult.debugMessage}")
                    onPurchaseTokenReady(purchase.purchaseToken, productId)
                }
            }
        } else {
            onPurchaseTokenReady(purchase.purchaseToken, productId)
        }
    }

    companion object {
        private const val TAG = "BlexyonBilling"

        const val SKU_PRO_MONTHLY = "blexyon_pro_monthly"
        const val SKU_PRO_YEARLY = "blexyon_pro_yearly"
        const val SKU_MAX_MONTHLY = "blexyon_max_monthly"
        const val SKU_MAX_YEARLY = "blexyon_max_yearly"

        val ALL_SUBSCRIPTION_SKUS = listOf(
            SKU_PRO_MONTHLY,
            SKU_PRO_YEARLY,
            SKU_MAX_MONTHLY,
            SKU_MAX_YEARLY
        )
    }
}
