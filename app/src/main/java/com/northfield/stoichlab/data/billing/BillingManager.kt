package com.northfield.stoichlab.data.billing

import android.app.Activity
import android.content.Context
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
import com.northfield.stoichlab.data.prefs.PreferencesRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProPlan(val productId: String, val isSubscription: Boolean, val fallbackPrice: String) {
    MONTHLY("stoichlab_pro_monthly", true, "$4.99 / mo"),
    YEARLY("stoichlab_pro_yearly", true, "$29.99 / yr"),
    LIFETIME("stoichlab_pro_lifetime", false, "$49.99 once"),
}

data class BillingUiState(
    val isConnected: Boolean = false,
    val productsById: Map<String, ProductDetails> = emptyMap(),
    val displayPrices: Map<ProPlan, String> = ProPlan.entries.associateWith { it.fallbackPrice },
    val hasPendingPurchase: Boolean = false,
    val statusMessage: String? = null,
)

class BillingManager(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
) : PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        if (billingClient.isReady) {
            refreshAll()
            return
        }
        runCatching {
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                            _state.update { it.copy(isConnected = true, statusMessage = null) }
                            refreshAll()
                        } else {
                            _state.update {
                                it.copy(
                                    isConnected = false,
                                    statusMessage = result.debugMessage.ifBlank { null },
                                )
                            }
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        _state.update { it.copy(isConnected = false) }
                    }
                },
            )
        }
    }

    fun onResumeReconcile() {
        if (billingClient.isReady) {
            queryActivePurchases()
        } else {
            start()
        }
    }

    fun refreshAll() {
        queryCatalog()
        queryActivePurchases()
    }

    private fun queryCatalog() {
        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(ProPlan.MONTHLY, ProPlan.YEARLY).map { plan ->
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(plan.productId)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                },
            )
            .build()

        val inappParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(ProPlan.LIFETIME.productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()

        billingClient.queryProductDetailsAsync(subsParams) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                mergeProductDetails(detailsResult.productDetailsList)
            }
        }
        billingClient.queryProductDetailsAsync(inappParams) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                mergeProductDetails(detailsResult.productDetailsList)
            }
        }
    }

    private fun mergeProductDetails(details: List<ProductDetails>) {
        if (details.isEmpty()) return
        _state.update { prev ->
            val merged = prev.productsById.toMutableMap()
            details.forEach { merged[it.productId] = it }
            val updatedPrices = ProPlan.entries.associateWith { plan ->
                val pd = merged[plan.productId]
                when {
                    pd == null -> plan.fallbackPrice
                    plan.isSubscription ->
                        pd.subscriptionOfferDetails?.firstOrNull()
                            ?.pricingPhases?.pricingPhaseList?.firstOrNull()
                            ?.formattedPrice ?: plan.fallbackPrice
                    else ->
                        pd.oneTimePurchaseOfferDetails?.formattedPrice ?: plan.fallbackPrice
                }
            }
            prev.copy(productsById = merged, displayPrices = updatedPrices)
        }
    }

    fun queryActivePurchases() {
        if (!billingClient.isReady) return
        scope.launch {
            val subsDeferred = CompletableDeferred<Pair<Boolean, List<Purchase>>>()
            val inappDeferred = CompletableDeferred<Pair<Boolean, List<Purchase>>>()

            val subsQuery = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
            val inappQuery = QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()

            billingClient.queryPurchasesAsync(subsQuery) { result, purchases ->
                subsDeferred.complete((result.responseCode == BillingClient.BillingResponseCode.OK) to purchases)
            }
            billingClient.queryPurchasesAsync(inappQuery) { result, purchases ->
                inappDeferred.complete((result.responseCode == BillingClient.BillingResponseCode.OK) to purchases)
            }

            val (subsOk, subsPurchases) = subsDeferred.await()
            val (inappOk, inappPurchases) = inappDeferred.await()

            val activeEntitlements = mutableSetOf<String>()
            var anyPending = false
            if (subsOk) handlePurchasesList(subsPurchases, activeEntitlements) { anyPending = true }
            if (inappOk) handlePurchasesList(inappPurchases, activeEntitlements) { anyPending = true }

            _state.update { it.copy(hasPendingPurchase = anyPending) }
            val hasPro = activeEntitlements.any { pid -> ProPlan.entries.any { it.productId == pid } }
            if (subsOk && inappOk) {
                preferencesRepository.setBillingProEntitled(hasPro)
            } else if (hasPro) {
                preferencesRepository.setBillingProEntitled(true)
            }
        }
    }

    private fun handlePurchasesList(
        purchases: List<Purchase>,
        activeProductIds: MutableSet<String>,
        onPending: () -> Unit,
    ) {
        purchases.forEach { purchase ->
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    activeProductIds.addAll(purchase.products)
                    if (!purchase.isAcknowledged) {
                        val ackParams = AcknowledgePurchaseParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.acknowledgePurchase(ackParams) { }
                    }
                }
                Purchase.PurchaseState.PENDING -> onPending()
                else -> Unit
            }
        }
    }

    fun launchPurchase(activity: Activity, plan: ProPlan): Boolean {
        val details = _state.value.productsById[plan.productId]
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(statusMessage = "Play Billing unavailable offline — use Debug Preview to test Pro.")
            }
            return false
        }
        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        if (plan.isSubscription) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()
        val result = billingClient.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val active = mutableSetOf<String>()
                var pending = false
                handlePurchasesList(purchases.orEmpty(), active) { pending = true }
                _state.update { it.copy(hasPendingPurchase = pending, statusMessage = null) }
                if (active.isNotEmpty()) {
                    scope.launch { preferencesRepository.setBillingProEntitled(true) }
                }
                queryActivePurchases()
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = null) }
            }
            else -> {
                _state.update { it.copy(statusMessage = result.debugMessage.ifBlank { null }) }
            }
        }
    }

    fun destroy() {
        runCatching { billingClient.endConnection() }
        scope.cancel()
    }
}
