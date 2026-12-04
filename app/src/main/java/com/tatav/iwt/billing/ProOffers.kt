package com.tatav.iwt.billing

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** One pricing phase of a subscription offer, as plain data. */
data class PhaseInfo(
    val priceMicros: Long,
    val formattedPrice: String,
    val currencyCode: String,
    /** ISO 8601 period such as P1Y, P1M, P7D. */
    val billingPeriod: String,
    /** Play: 1 = infinite recurring, 2 = finite recurring, 3 = non recurring (trial / intro). */
    val recurrenceMode: Int,
)

/** One offer (base plan + optional offer id) of the `iwt_pro` subscription, as plain data. */
data class OfferInfo(
    val basePlanId: String,
    val offerId: String?,
    val offerToken: String,
    val phases: List<PhaseInfo>,
)

/** What the paywall shows for one plan. Prices are Play's own formatted strings. */
data class PlanOption(
    val plan: ProPlan,
    /** The price that repeats (yearly, monthly) or the one-time price (lifetime). */
    val formattedPrice: String,
    /** Free trial length in days, 0 when there is no trial offer for this user. */
    val trialDays: Int,
    /** "About ₹50 / month" for yearly, else null. */
    val perMonth: String?,
    /** Token to pass to the billing flow (subscriptions only). */
    val offerToken: String?,
    /** Yearly only: percent cheaper than twelve monthly payments, 0 when not worth showing. */
    val savePercent: Int = 0,
)

private const val RECURRENCE_NON_RECURRING = 3
private const val MICROS = 1_000_000.0

/** Days in an ISO period like P7D, P1W; 0 when it is not a plain day/week count. */
fun periodDays(iso: String): Int {
    val m = Regex("^P(?:(\\d+)W)?(?:(\\d+)D)?$").matchEntire(iso) ?: return 0
    val weeks = m.groupValues[1].toIntOrNull() ?: 0
    val days = m.groupValues[2].toIntOrNull() ?: 0
    return weeks * 7 + days
}

/**
 * Best offer for a base plan: the free-trial offer when Play returned it (it only returns offers the
 * user may use), else the plain base offer (no offer id).
 */
fun pickOffer(offers: List<OfferInfo>, basePlanId: String): OfferInfo? {
    val forPlan = offers.filter { it.basePlanId == basePlanId }
    val trial = forPlan.firstOrNull { it.offerId == ProIds.OFFER_TRIAL && hasFreeTrial(it) }
    return trial ?: forPlan.firstOrNull { it.offerId == null } ?: forPlan.firstOrNull()
}

private fun hasFreeTrial(o: OfferInfo) = o.phases.any { it.priceMicros == 0L && it.recurrenceMode == RECURRENCE_NON_RECURRING }

/** The phase that repeats: the last one. */
private fun recurring(o: OfferInfo): PhaseInfo? = o.phases.lastOrNull()

fun trialDaysOf(o: OfferInfo): Int =
    o.phases.firstOrNull { it.priceMicros == 0L && it.recurrenceMode == RECURRENCE_NON_RECURRING }
        ?.let { periodDays(it.billingPeriod) } ?: 0

/** "About X / month" from the yearly price, formatted in the price's own currency. */
fun formatPerMonth(yearlyMicros: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String? = try {
    val nf = NumberFormat.getCurrencyInstance(locale)
    nf.currency = Currency.getInstance(currencyCode)
    val monthly = perMonthMicros(yearlyMicros) / MICROS
    if (monthly >= 10) nf.maximumFractionDigits = 0
    nf.format(monthly)
} catch (_: Exception) {
    null
}

/** Percent saved by paying yearly instead of twelve months; 0 under 10 percent or on bad data. */
fun savingPercent(yearlyMicros: Long, monthlyMicros: Long): Int {
    if (yearlyMicros <= 0 || monthlyMicros <= 0) return 0
    val pct = Math.round((1.0 - yearlyMicros.toDouble() / (monthlyMicros * 12.0)) * 100.0).toInt()
    return if (pct >= 10) pct else 0
}

/** Build the three options from Play data. Missing products give a null entry for that plan. */
fun buildOptions(
    offers: List<OfferInfo>,
    lifetimeFormatted: String?,
    locale: Locale = Locale.getDefault(),
): List<PlanOption> {
    val out = ArrayList<PlanOption>(3)
    val monthlyMicros = pickOffer(offers, ProIds.BASE_PLAN_MONTHLY)?.let { recurring(it)?.priceMicros } ?: 0L
    pickOffer(offers, ProIds.BASE_PLAN_YEARLY)?.let { o ->
        val p = recurring(o) ?: return@let
        out += PlanOption(
            ProPlan.YEARLY, p.formattedPrice, trialDaysOf(o), formatPerMonth(p.priceMicros, p.currencyCode, locale),
            o.offerToken, savingPercent(p.priceMicros, monthlyMicros),
        )
    }
    pickOffer(offers, ProIds.BASE_PLAN_MONTHLY)?.let { o ->
        val p = recurring(o) ?: return@let
        out += PlanOption(ProPlan.MONTHLY, p.formattedPrice, trialDaysOf(o), null, o.offerToken)
    }
    if (lifetimeFormatted != null) out += PlanOption(ProPlan.LIFETIME, lifetimeFormatted, 0, null, null)
    return out
}
