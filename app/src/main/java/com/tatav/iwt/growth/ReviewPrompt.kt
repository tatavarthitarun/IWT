package com.tatav.iwt.growth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview

/**
 * Google Play's in-app rating card, shown once from our side after the 2nd walk (on the Finish screen).
 * Google decides whether the card really appears (it has its own quota), so we never show our own
 * "do you like it?" step first: everyone gets the same card (Play policy).
 */
object ReviewPrompt {
    const val MIN_WALKS = 2
    private const val KEY_ASKED = "review_asked"

    fun shouldAsk(walkCount: Int, alreadyAsked: Boolean): Boolean = !alreadyAsked && walkCount >= MIN_WALKS

    suspend fun maybeAsk(activity: Activity, walkCount: Int) {
        val prefs = GrowthPrefs.of(activity)
        if (!shouldAsk(walkCount, prefs.getBoolean(KEY_ASKED, false))) return
        try {
            val manager = ReviewManagerFactory.create(activity)
            val info = manager.requestReview()
            IwtAnalytics.event(activity, "review_prompt_requested", "walks" to walkCount)
            manager.launchReview(activity, info)
            prefs.edit().putBoolean(KEY_ASKED, true).apply()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // No Play Store, no network or quota: try again after a later walk.
        }
    }
}

internal object GrowthPrefs {
    private const val NAME = "iwt_growth"
    fun of(context: Context) = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
}

/** The Activity behind a Compose context (it can be wrapped, for example by the locale wrapper). */
fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
