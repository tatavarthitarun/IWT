package com.tatav.iwt.billing

import com.tatav.iwt.ui.theme.IwtThemeName

/** Product ids exactly as created in Play Console. */
object ProIds {
    const val SUBSCRIPTION = "iwt_pro"
    const val LIFETIME = "iwt_pro_lifetime"
    const val BASE_PLAN_YEARLY = "yearly"
    const val BASE_PLAN_MONTHLY = "monthly"
    const val OFFER_TRIAL = "free-trial-7d"
    const val MANAGE_URL = "https://play.google.com/store/account/subscriptions"
}

/** The three ways to own Pro. [key] is what we store on the phone. */
enum class ProPlan(val key: String) {
    YEARLY("yearly"), MONTHLY("monthly"), LIFETIME("lifetime");

    companion object {
        fun fromKey(key: String?): ProPlan? = entries.firstOrNull { it.key == key }

        /** Subscription base plan id from Play -> plan. Unknown ids give null. */
        fun fromBasePlan(basePlanId: String?): ProPlan? = when (basePlanId) {
            ProIds.BASE_PLAN_YEARLY -> YEARLY
            ProIds.BASE_PLAN_MONTHLY -> MONTHLY
            else -> null
        }
    }
}

/** A purchase boiled down to plain data so entitlement logic runs in JVM tests. */
data class PurchaseInfo(
    val productIds: List<String>,
    /** True when Play says PURCHASED (not PENDING / unspecified). */
    val purchased: Boolean,
    val pending: Boolean = false,
    val acknowledged: Boolean = true,
)

/** What the app knows about ownership. */
data class Entitlement(val isPro: Boolean, val plan: ProPlan?, val pending: Boolean) {
    companion object {
        val NONE = Entitlement(isPro = false, plan = null, pending = false)
    }
}

/**
 * Entitlement from the purchases Play returns. Lifetime wins over a subscription.
 * Play's Purchase object does not say which base plan a subscription is on, so [cachedSubPlan]
 * (the plan chosen on this phone) fills the Settings label; null means "subscription, plan unknown".
 */
fun entitlementFrom(purchases: List<PurchaseInfo>, cachedSubPlan: ProPlan? = null): Entitlement {
    val owned = purchases.filter { it.purchased }
    val lifetime = owned.any { ProIds.LIFETIME in it.productIds }
    if (lifetime) return Entitlement(true, ProPlan.LIFETIME, pending = false)
    val sub = owned.firstOrNull { ProIds.SUBSCRIPTION in it.productIds }
    if (sub != null) {
        val plan = cachedSubPlan?.takeIf { it != ProPlan.LIFETIME }
        return Entitlement(true, plan, pending = false)
    }
    val pending = purchases.any { it.pending && (ProIds.SUBSCRIPTION in it.productIds || ProIds.LIFETIME in it.productIds) }
    return Entitlement(false, null, pending)
}

/** Final answer the UI uses: Pretend Pro (debug only) beats everything. */
fun effectivePro(real: Boolean, pretend: Boolean): Boolean = real || pretend

/** Pro lapsed: a Pro theme falls back to Washi. Free themes stay. */
fun <T> themeAfterLapse(theme: T, isPro: Boolean, isProTheme: (T) -> Boolean, fallback: T, keep: T? = null): T =
    if (!isPro && isProTheme(theme) && theme != keep) fallback else theme

/**
 * One-time gift for people who used dark mode in the old app (before themes): they get Urushi (dark) for free.
 * Only when they had dark mode on and never stored a theme, and only once. Returns the theme and the "grandfathered" flag to store.
 */
fun grandfatherUrushi(isDarkMode: Boolean?, storedTheme: String?, alreadyGrandfathered: Boolean, current: IwtThemeName): Pair<IwtThemeName, Boolean> =
    if (!alreadyGrandfathered && isDarkMode == true && storedTheme == null) IwtThemeName.URUSHI to true
    else current to alreadyGrandfathered

/** The two launcher entries (activity-aliases in the manifest). */
enum class LauncherIcon { DEFAULT, PRO }

/** What to change in PackageManager: enable first, then disable, so the app never has zero launcher icons. */
data class IconSwitchPlan(val enable: LauncherIcon?, val disable: LauncherIcon?) {
    val isNoop get() = enable == null && disable == null
}

/**
 * Plan for showing [wanted]. Touches nothing when the phone is already in that state, so we never
 * poke PackageManager (and never make the launcher redraw) without a real change.
 */
fun launcherSwitchPlan(wanted: LauncherIcon, defaultEnabled: Boolean, proEnabled: Boolean): IconSwitchPlan {
    val other = if (wanted == LauncherIcon.PRO) LauncherIcon.DEFAULT else LauncherIcon.PRO
    val wantedOn = if (wanted == LauncherIcon.PRO) proEnabled else defaultEnabled
    val otherOn = if (other == LauncherIcon.PRO) proEnabled else defaultEnabled
    return IconSwitchPlan(enable = if (wantedOn) null else wanted, disable = if (otherOn) other else null)
}

fun launcherIconFor(isPro: Boolean): LauncherIcon = if (isPro) LauncherIcon.PRO else LauncherIcon.DEFAULT

/** Per-month price in micros for the yearly plan (for the "about X / month" line). */
fun perMonthMicros(yearlyMicros: Long): Long = yearlyMicros / 12

/** Link to the user's subscription page in Google Play. */
fun manageSubscriptionUrl(packageName: String): String =
    "${ProIds.MANAGE_URL}?sku=${ProIds.SUBSCRIPTION}&package=$packageName"
