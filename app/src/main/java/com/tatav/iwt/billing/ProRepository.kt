package com.tatav.iwt.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.tatav.iwt.BuildConfig
import com.tatav.iwt.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the paywall can show about Google Play. */
sealed interface PlayState {
    data object Loading : PlayState
    /** Play missing, offline, or the app is not on Play yet (debug builds). */
    data object Unavailable : PlayState
    data class Ready(val options: List<PlanOption>) : PlayState
}

/** One-off messages for the UI. */
enum class ProEvent { PURCHASED, PENDING, FAILED, RESTORED_NOTHING }

/**
 * App-wide Pro state. No backend: Play is the source of truth, the last answer is cached so the
 * app starts correctly offline. Known gap: purchases are not verified on a server.
 */
class ProRepository(context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store = app.dataStore

    private val _entitlement = MutableStateFlow(Entitlement.NONE)
    val entitlement: StateFlow<Entitlement> = _entitlement.asStateFlow()

    private val _playState = MutableStateFlow<PlayState>(PlayState.Loading)
    val playState: StateFlow<PlayState> = _playState.asStateFlow()

    private val _events = MutableSharedFlow<ProEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ProEvent> = _events.asSharedFlow()

    /** Debug only: pretend to be Pro. Persisted so it survives restarts. */
    private val _pretend = MutableStateFlow(false)
    val pretendPro: StateFlow<Boolean> = _pretend.asStateFlow()

    private val _cacheLoaded = MutableStateFlow(false)

    /** True when the user has Pro (or Pretend Pro is on). */
    val isPro: StateFlow<Boolean> = combine(_entitlement, _pretend) { e, p -> effectivePro(e.isPro, p) }
        .stateIn(scope, SharingStarted.Eagerly, false)

    /** True until the cached answer has been read, so the UI does not flash a lapse. */
    val ready: StateFlow<Boolean> = _cacheLoaded.asStateFlow()

    private var subDetails: ProductDetails? = null
    private var lifetimeDetails: ProductDetails? = null
    private var lastLaunchedPlan: ProPlan? = null
    private val queryLock = Mutex()

    private val client: BillingClient = BillingClient.newBuilder(app)
        .setListener(PurchasesUpdatedListener { result, purchases -> onPurchasesUpdated(result, purchases) })
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().enablePrepaidPlans().build())
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch {
            val prefs = store.data.first()
            _pretend.value = BuildConfig.DEBUG && prefs[PRETEND] == true
            val cachedPro = prefs[CACHED_PRO] == true
            val plan = ProPlan.fromKey(prefs[CACHED_PLAN])
            _entitlement.value = if (cachedPro) Entitlement(true, plan, false) else Entitlement.NONE
            _cacheLoaded.value = true
        }
        connect()
    }

    private fun connect() {
        if (client.isReady) return
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    scope.launch { loadProducts(); refresh() }
                } else {
                    Log.w(TAG, "Billing setup failed: ${result.responseCode} ${result.debugMessage}")
                    _playState.value = PlayState.Unavailable
                }
            }

            override fun onBillingServiceDisconnected() {
                // enableAutoServiceReconnection() reconnects by itself; onResume() also retries.
            }
        })
    }

    /** Call from onResume: retry the connection if needed and re-check purchases (restore). */
    fun onAppResumed() {
        if (!client.isReady) {
            connect()
        } else {
            scope.launch { refresh() }
        }
    }

    /** Paywall opened or "Try again": reload prices. */
    fun reload() {
        _playState.value = PlayState.Loading
        if (!client.isReady) connect() else scope.launch { loadProducts(); refresh() }
    }

    /** "Restore purchase": ask Play again and tell the user if nothing was found. */
    fun restore() {
        scope.launch {
            if (!client.isReady) {
                connect()
                _events.tryEmit(ProEvent.FAILED)
                return@launch
            }
            refresh()
            if (!_entitlement.value.isPro) _events.tryEmit(ProEvent.RESTORED_NOTHING)
        }
    }

    fun setPretendPro(on: Boolean) {
        if (!BuildConfig.DEBUG) return
        _pretend.value = on
        scope.launch { store.edit { it[PRETEND] = on } }
    }

    private suspend fun loadProducts() {
        val subs = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(listOf(product(ProIds.SUBSCRIPTION, BillingClient.ProductType.SUBS)))
                .build(),
        )
        val inapp = client.queryProductDetails(
            QueryProductDetailsParams.newBuilder()
                .setProductList(listOf(product(ProIds.LIFETIME, BillingClient.ProductType.INAPP)))
                .build(),
        )
        subDetails = subs.productDetailsList?.firstOrNull()
        lifetimeDetails = inapp.productDetailsList?.firstOrNull()
        val offers = subDetails?.subscriptionOfferDetails.orEmpty().map { o ->
            OfferInfo(
                basePlanId = o.basePlanId,
                offerId = o.offerId,
                offerToken = o.offerToken,
                phases = o.pricingPhases.pricingPhaseList.map { ph ->
                    PhaseInfo(ph.priceAmountMicros, ph.formattedPrice, ph.priceCurrencyCode, ph.billingPeriod, ph.recurrenceMode)
                },
            )
        }
        val options = buildOptions(offers, lifetimeDetails?.oneTimePurchaseOfferDetails?.formattedPrice)
        _playState.value = if (options.isEmpty()) PlayState.Unavailable else PlayState.Ready(options)
    }

    private fun product(id: String, type: String) =
        QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(type).build()

    /** Ask Play what the user owns and update the entitlement. Keeps the cache if Play fails. */
    private suspend fun refresh() = queryLock.withLock {
        val subs = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        val inapp = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build())
        val ok = BillingClient.BillingResponseCode.OK
        if (subs.billingResult.responseCode != ok || inapp.billingResult.responseCode != ok) {
            Log.w(TAG, "queryPurchases failed; keeping cached entitlement")
            return@withLock
        }
        applyPurchases(subs.purchasesList + inapp.purchasesList)
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                scope.launch {
                    val list = purchases.orEmpty()
                    val before = _entitlement.value.isPro
                    applyPurchases(list)
                    val now = _entitlement.value
                    when {
                        now.isPro && !before -> {
                            _events.tryEmit(ProEvent.PURCHASED)
                            com.tatav.iwt.growth.IwtAnalytics.event(app, "pro_purchase")
                        }
                        now.pending -> _events.tryEmit(ProEvent.PENDING)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refresh() }
            else -> {
                Log.w(TAG, "Purchase failed: ${result.responseCode} ${result.debugMessage}")
                _events.tryEmit(ProEvent.FAILED)
            }
        }
    }

    private suspend fun applyPurchases(purchases: List<Purchase>) {
        // Acknowledge within 3 days or Play refunds. Only PURCHASED, never PENDING.
        purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }.forEach { p ->
            val r = client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
            if (r.responseCode != BillingClient.BillingResponseCode.OK) Log.w(TAG, "Acknowledge failed: ${r.debugMessage}")
        }
        val prefs = store.data.first()
        val cachedPlan = ProPlan.fromKey(prefs[CACHED_PLAN])
        val infos = purchases.map {
            PurchaseInfo(
                productIds = it.products,
                purchased = it.purchaseState == Purchase.PurchaseState.PURCHASED,
                pending = it.purchaseState == Purchase.PurchaseState.PENDING,
                acknowledged = it.isAcknowledged,
            )
        }
        // A fresh subscription purchase: remember the plan the user just chose.
        val subPlan = lastLaunchedPlan?.takeIf { it != ProPlan.LIFETIME } ?: cachedPlan?.takeIf { it != ProPlan.LIFETIME }
        val e = entitlementFrom(infos, subPlan)
        _entitlement.value = e
        store.edit {
            it[CACHED_PRO] = e.isPro
            if (e.plan != null) it[CACHED_PLAN] = e.plan.key else it.remove(CACHED_PLAN)
        }
    }

    /** Opens Google Play's purchase sheet. Returns false when the plan has no Play data yet. */
    fun launchPurchase(activity: Activity, plan: ProPlan): Boolean {
        val state = _playState.value as? PlayState.Ready ?: return false
        val option = state.options.firstOrNull { it.plan == plan } ?: return false
        val details = if (plan == ProPlan.LIFETIME) lifetimeDetails else subDetails
        details ?: return false
        val pdp = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).apply {
            if (plan != ProPlan.LIFETIME) setOfferToken(option.offerToken ?: return false)
        }.build()
        lastLaunchedPlan = plan
        val result = client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(pdp)).build())
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "launchBillingFlow failed: ${result.responseCode} ${result.debugMessage}")
            _events.tryEmit(ProEvent.FAILED)
        }
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    companion object {
        private const val TAG = "IwtBilling"
        private val CACHED_PRO = booleanPreferencesKey("pro_cached")
        private val CACHED_PLAN = stringPreferencesKey("pro_cached_plan")
        private val PRETEND = booleanPreferencesKey("pro_pretend_debug")
    }
}
