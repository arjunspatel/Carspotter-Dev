package com.example.billing

import android.app.Activity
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
import com.example.model.IapOffer
import com.example.model.SpotEconomyConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "BillingManager"

data class StoreListing(
    val offer: IapOffer,
    val formattedPrice: String,
    val productDetails: ProductDetails? = null
) {
    val isPlayStoreReady: Boolean get() = productDetails != null
}

data class VerifiedPurchaseEvent(
    val productId: String,
    val purchaseToken: String
)

class BillingManager(
    context: Context
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isBillingConnected = MutableStateFlow(false)
    val isBillingConnected: StateFlow<Boolean> = _isBillingConnected.asStateFlow()

    private val _isCatalogLoading = MutableStateFlow(false)
    val isCatalogLoading: StateFlow<Boolean> = _isCatalogLoading.asStateFlow()

    private val _listings = MutableStateFlow<Map<String, StoreListing>>(
        SpotEconomyConfig.allIapOffers.associate { offer ->
            offer.productId to StoreListing(offer = offer, formattedPrice = offer.fallbackPrice)
        }
    )
    val listings: StateFlow<Map<String, StoreListing>> = _listings.asStateFlow()

    private val _billingNotice = MutableStateFlow<String?>(null)
    val billingNotice: StateFlow<String?> = _billingNotice.asStateFlow()

    private val _verifiedPurchases = MutableSharedFlow<VerifiedPurchaseEvent>(extraBufferCapacity = 16)
    val verifiedPurchases: SharedFlow<VerifiedPurchaseEvent> = _verifiedPurchases.asSharedFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    @Volatile
    private var isConnecting = false

    fun connect(notifyOnFailure: Boolean = false) {
        if (billingClient.isReady) {
            _isBillingConnected.value = true
            queryCatalogAndRestore(userInitiatedRestore = false)
            return
        }
        if (isConnecting) return
        isConnecting = true
        _isCatalogLoading.value = true
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isConnecting = false
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _isBillingConnected.value = true
                        queryCatalogAndRestore(userInitiatedRestore = false)
                    } else {
                        _isBillingConnected.value = false
                        _isCatalogLoading.value = false
                        val message = formatBillingError(billingResult)
                        Log.w(TAG, "Billing unavailable: $message")
                        if (notifyOnFailure) {
                            _billingNotice.value = message
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isConnecting = false
                    _isBillingConnected.value = false
                    _isCatalogLoading.value = false
                }
            })
        } catch (e: Exception) {
            isConnecting = false
            _isBillingConnected.value = false
            _isCatalogLoading.value = false
            Log.w(TAG, "Billing initialization warning: ${e.message}")
            if (notifyOnFailure) {
                _billingNotice.value = "Google Play Store is unavailable on this device."
            }
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            connect(notifyOnFailure = true)
            return
        }
        queryCatalogAndRestore(userInitiatedRestore = true)
    }

    private fun queryCatalogAndRestore(userInitiatedRestore: Boolean) {
        _isCatalogLoading.value = true
        val productList = SpotEconomyConfig.allIapOffers.map { offer ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(offer.productId)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { result, detailsList ->
            _isCatalogLoading.value = false
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val byId = detailsList.associateBy { it.productId }
                _listings.value = SpotEconomyConfig.allIapOffers.associate { offer ->
                    val details = byId[offer.productId]
                    val price = details?.oneTimePurchaseOfferDetails?.formattedPrice ?: offer.fallbackPrice
                    offer.productId to StoreListing(
                        offer = offer,
                        formattedPrice = price,
                        productDetails = details
                    )
                }
            } else {
                Log.w(TAG, "Catalog query failed: ${formatBillingError(result)}")
                if (userInitiatedRestore) {
                    _billingNotice.value = formatBillingError(result)
                }
            }
        }

        val purchasesParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        billingClient.queryPurchasesAsync(purchasesParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val purchasedItems = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                val pendingItems = purchases.filter { it.purchaseState == Purchase.PurchaseState.PENDING }
                purchasedItems.forEach { handlePurchase(it) }
                if (userInitiatedRestore) {
                    _billingNotice.value = when {
                        purchasedItems.isNotEmpty() -> "Checking and restoring ${purchasedItems.size} Google Play purchase${if (purchasedItems.size == 1) "" else "s"}..."
                        pendingItems.isNotEmpty() -> "You have a pending Google Play payment awaiting confirmation."
                        else -> "No previous Google Play purchases found for this account."
                    }
                }
            } else if (userInitiatedRestore) {
                _billingNotice.value = formatBillingError(result)
            }
        }
    }

    /**
     * Launches the native Google Play Billing checkout sheet for a live Play Console product.
     * Never simulates or fakes purchases when Play Billing or SKUs are unavailable.
     */
    fun launchPurchase(activity: Activity?, productId: String): Boolean {
        if (!billingClient.isReady) {
            _billingNotice.value = "Google Play Store is not connected. Sign in to Google Play and tap Retry."
            connect(notifyOnFailure = false)
            return false
        }
        val listing = _listings.value[productId]
        val details = listing?.productDetails
        if (listing == null || details == null) {
            _billingNotice.value = "Product \"$productId\" is not live in Google Play Console yet. Create and activate this in-app product to accept real payments."
            return false
        }
        if (activity == null) {
            _billingNotice.value = "Unable to open Google Play checkout right now. Please try again."
            return false
        }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _billingNotice.value = formatBillingError(result)
            return false
        }
        return true
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { handlePurchase(it) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _billingNotice.value = "Purchase cancelled."
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _billingNotice.value = "Item already owned on Google Play. Restoring purchase..."
                queryCatalogAndRestore(userInitiatedRestore = true)
            }
            else -> {
                _billingNotice.value = formatBillingError(billingResult)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                _billingNotice.value = "Your Google Play payment is pending confirmation."
                return
            }
            Purchase.PurchaseState.PURCHASED -> Unit
            else -> return
        }

        val token = purchase.purchaseToken.trim()
        if (token.isEmpty()) {
            Log.w(TAG, "Ignoring purchase with empty token")
            return
        }

        purchase.products.forEach { productId ->
            if (productId == SpotEconomyConfig.PRODUCT_APEX_PRO) {
                if (!purchase.isAcknowledged) {
                    val params = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(token)
                        .build()
                    billingClient.acknowledgePurchase(params) { ackResult ->
                        if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            emitVerifiedPurchase(productId, token)
                        } else {
                            Log.w(TAG, "Acknowledge failed: ${formatBillingError(ackResult)}")
                            _billingNotice.value = "Could not confirm purchase with Google Play. Tap Restore Purchases to retry."
                        }
                    }
                } else {
                    emitVerifiedPurchase(productId, token)
                }
            } else {
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(token)
                    .build()
                billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
                    if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        emitVerifiedPurchase(productId, token)
                    } else {
                        Log.w(TAG, "Consume failed: ${formatBillingError(consumeResult)}")
                        _billingNotice.value = "Could not deliver Spot Coins from Google Play. Tap Restore Purchases to retry."
                    }
                }
            }
        }
    }

    private fun formatBillingError(result: BillingResult): String {
        return result.debugMessage.takeIf { it.isNotBlank() }
            ?: when (result.responseCode) {
                BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
                    "Google Play Billing is unavailable on this device."
                BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
                BillingClient.BillingResponseCode.NETWORK_ERROR ->
                    "Could not reach Google Play. Check your connection and tap Retry."
                BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
                    "This item is not currently available on Google Play."
                BillingClient.BillingResponseCode.DEVELOPER_ERROR ->
                    "Google Play product configuration is pending setup in Play Console."
                else -> "Google Play Billing error (${result.responseCode})."
            }
    }

    private fun emitVerifiedPurchase(productId: String, token: String) {
        scope.launch {
            _verifiedPurchases.emit(
                VerifiedPurchaseEvent(
                    productId = productId,
                    purchaseToken = token
                )
            )
        }
    }

    fun clearNotice() {
        _billingNotice.value = null
    }

    fun release() {
        try {
            billingClient.endConnection()
        } catch (_: Exception) {
        }
        scope.cancel()
    }
}
