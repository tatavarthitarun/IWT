package com.tatav.iwt.billing

import com.tatav.iwt.ui.theme.IwtThemeName
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProLogicTest {
    private fun sub(purchased: Boolean = true, pending: Boolean = false) =
        PurchaseInfo(listOf(ProIds.SUBSCRIPTION), purchased, pending)

    private fun life(purchased: Boolean = true, pending: Boolean = false) =
        PurchaseInfo(listOf(ProIds.LIFETIME), purchased, pending)

    // ---- entitlement from purchases
    @Test fun noPurchasesIsFree() = assertEquals(Entitlement.NONE, entitlementFrom(emptyList()))

    @Test fun subscriptionIsProWithCachedPlan() {
        assertEquals(Entitlement(true, ProPlan.MONTHLY, false), entitlementFrom(listOf(sub()), ProPlan.MONTHLY))
    }

    @Test fun subscriptionWithUnknownPlanIsProWithNullPlan() {
        assertEquals(Entitlement(true, null, false), entitlementFrom(listOf(sub()), null))
        // a stale "lifetime" cache never labels a subscription
        assertEquals(Entitlement(true, null, false), entitlementFrom(listOf(sub()), ProPlan.LIFETIME))
    }

    @Test fun lifetimeBeatsSubscription() {
        assertEquals(Entitlement(true, ProPlan.LIFETIME, false), entitlementFrom(listOf(sub(), life()), ProPlan.YEARLY))
    }

    @Test fun pendingIsNotPro() {
        val e = entitlementFrom(listOf(life(purchased = false, pending = true)))
        assertFalse(e.isPro)
        assertTrue(e.pending)
    }

    @Test fun pendingSubscriptionButOwnedLifetimeIsPro() {
        val e = entitlementFrom(listOf(sub(purchased = false, pending = true), life()))
        assertTrue(e.isPro)
        assertFalse(e.pending)
    }

    @Test fun unrelatedProductsAreIgnored() {
        assertEquals(Entitlement.NONE, entitlementFrom(listOf(PurchaseInfo(listOf("something_else"), true))))
    }

    @Test fun pretendProOverrides() {
        assertTrue(effectivePro(real = false, pretend = true))
        assertTrue(effectivePro(real = true, pretend = false))
        assertFalse(effectivePro(real = false, pretend = false))
    }

    // ---- theme fallback on lapse
    @Test fun proThemeFallsBackToWashiWhenProLapses() {
        val back = { t: IwtThemeName -> themeAfterLapse(t, false, { it.isPro }, IwtThemeName.WASHI) }
        assertEquals(IwtThemeName.WASHI, back(IwtThemeName.URUSHI))
        assertEquals(IwtThemeName.WASHI, back(IwtThemeName.SAKURA))
        assertEquals(IwtThemeName.WASHI, back(IwtThemeName.WASHI))
    }

    @Test fun proKeepsItsTheme() {
        assertEquals(IwtThemeName.SAKURA, themeAfterLapse(IwtThemeName.SAKURA, true, { it.isPro }, IwtThemeName.WASHI))
    }

    // ---- Urushi grandfathering
    private val W = IwtThemeName.WASHI
    private val U = IwtThemeName.URUSHI

    @Test fun darkModeWithoutStoredThemeGetsUrushiAndFlag() {
        assertEquals(U to true, grandfatherUrushi(true, null, false, W))
    }

    @Test fun grandfatherLeavesOthersAlone() {
        assertEquals(W to false, grandfatherUrushi(false, null, false, W))
        assertEquals(W to false, grandfatherUrushi(null, null, false, W))
        assertEquals(W to false, grandfatherUrushi(true, "washi", false, W))
        assertEquals(W to true, grandfatherUrushi(true, null, true, W)) // already done: no second gift
    }

    @Test fun grandfatheredFreeUserKeepsUrushi() {
        assertEquals(U, themeAfterLapse(U, false, { it.isPro }, W, keep = U))
    }

    @Test fun grandfatheredFreeUserStillLapsesOtherProThemes() {
        assertEquals(W, themeAfterLapse(IwtThemeName.SAKURA, false, { it.isPro }, W, keep = U))
    }

    @Test fun notGrandfatheredUrushiLapses() {
        assertEquals(W, themeAfterLapse(U, false, { it.isPro }, W, keep = null))
    }

    // ---- icon switching decision
    @Test fun iconFollowsPro() {
        assertEquals(LauncherIcon.PRO, launcherIconFor(true))
        assertEquals(LauncherIcon.DEFAULT, launcherIconFor(false))
    }

    @Test fun noSwitchWhenAlreadyInState() {
        assertTrue(launcherSwitchPlan(LauncherIcon.DEFAULT, defaultEnabled = true, proEnabled = false).isNoop)
        assertTrue(launcherSwitchPlan(LauncherIcon.PRO, defaultEnabled = false, proEnabled = true).isNoop)
    }

    @Test fun enablesNewBeforeDisablingOld() {
        assertEquals(IconSwitchPlan(LauncherIcon.PRO, LauncherIcon.DEFAULT), launcherSwitchPlan(LauncherIcon.PRO, true, false))
        assertEquals(IconSwitchPlan(LauncherIcon.DEFAULT, LauncherIcon.PRO), launcherSwitchPlan(LauncherIcon.DEFAULT, false, true))
    }

    @Test fun repairsBothOnAndBothOff() {
        assertEquals(IconSwitchPlan(null, LauncherIcon.DEFAULT), launcherSwitchPlan(LauncherIcon.PRO, true, true))
        assertEquals(IconSwitchPlan(LauncherIcon.PRO, null), launcherSwitchPlan(LauncherIcon.PRO, false, false))
    }

    // ---- plan parsing
    private fun phase(micros: Long, price: String, period: String, mode: Int) = PhaseInfo(micros, price, "INR", period, mode)
    private val yearlyTrial = OfferInfo("yearly", ProIds.OFFER_TRIAL, "tok-trial", listOf(phase(0, "Free", "P7D", 3), phase(599_000_000, "₹599.00", "P1Y", 1)))
    private val yearlyBase = OfferInfo("yearly", null, "tok-y", listOf(phase(599_000_000, "₹599.00", "P1Y", 1)))
    private val monthlyBase = OfferInfo("monthly", null, "tok-m", listOf(phase(99_000_000, "₹99.00", "P1M", 1)))

    @Test fun periodDaysParses() {
        assertEquals(7, periodDays("P7D"))
        assertEquals(14, periodDays("P2W"))
        assertEquals(0, periodDays("P1Y"))
    }

    @Test fun trialOfferChosenWhenPlayReturnsIt() {
        assertEquals("tok-trial", pickOffer(listOf(yearlyBase, yearlyTrial, monthlyBase), "yearly")?.offerToken)
    }

    @Test fun baseOfferWhenNoTrial() {
        assertEquals("tok-y", pickOffer(listOf(yearlyBase, monthlyBase), "yearly")?.offerToken)
        assertNull(pickOffer(listOf(yearlyBase), "monthly"))
    }

    @Test fun optionsHaveTrialSavingAndPerMonth() {
        val o = buildOptions(listOf(yearlyTrial, yearlyBase, monthlyBase), "₹1,499.00", Locale("en", "IN"))
        assertEquals(listOf(ProPlan.YEARLY, ProPlan.MONTHLY, ProPlan.LIFETIME), o.map { it.plan })
        val y = o[0]
        assertEquals("₹599.00", y.formattedPrice) // price after the trial, never the free phase
        assertEquals(7, y.trialDays)
        assertEquals(50, y.savePercent)
        assertEquals("tok-trial", y.offerToken)
        assertTrue(y.perMonth!!.contains("50"))
        assertEquals(0, o[1].trialDays)
        assertNull(o[2].offerToken)
    }

    @Test fun missingProductsAreSkipped() {
        assertTrue(buildOptions(emptyList(), null).isEmpty())
        assertEquals(listOf(ProPlan.LIFETIME), buildOptions(emptyList(), "₹1,499.00").map { it.plan })
    }

    @Test fun savingIgnoresSmallOrBadData() {
        assertEquals(0, savingPercent(1_000_000_000, 90_000_000)) // 1000 vs 1080 = 7%
        assertEquals(0, savingPercent(0, 99))
        assertEquals(50, savingPercent(599_000_000, 99_000_000))
    }

    @Test fun planKeysRoundTrip() {
        ProPlan.entries.forEach { assertEquals(it, ProPlan.fromKey(it.key)) }
        assertNull(ProPlan.fromKey("nope"))
        assertEquals(ProPlan.YEARLY, ProPlan.fromBasePlan("yearly"))
        assertNull(ProPlan.fromBasePlan("weekly"))
    }

    @Test fun manageLinkHasSkuAndPackage() {
        assertEquals("https://play.google.com/store/account/subscriptions?sku=iwt_pro&package=com.tatav.iwt", manageSubscriptionUrl("com.tatav.iwt"))
    }
}
