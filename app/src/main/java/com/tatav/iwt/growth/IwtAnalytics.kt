package com.tatav.iwt.growth

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Product analytics (Firebase). Counts only: no names, no health data, nothing the user typed.
 * Never throws, so an analytics problem can never break a walk.
 */
object IwtAnalytics {
    fun event(context: Context?, name: String, vararg params: Pair<String, Any>) {
        val ctx = context?.applicationContext ?: return
        try {
            val bundle = Bundle()
            params.forEach { (k, v) ->
                when (v) {
                    is Int -> bundle.putLong(k, v.toLong())
                    is Long -> bundle.putLong(k, v)
                    is Boolean -> bundle.putString(k, v.toString())
                    else -> bundle.putString(k, v.toString())
                }
            }
            FirebaseAnalytics.getInstance(ctx).logEvent(name, bundle)
        } catch (_: Exception) {
        }
    }

    fun userProperty(context: Context?, name: String, value: String) {
        val ctx = context?.applicationContext ?: return
        try {
            FirebaseAnalytics.getInstance(ctx).setUserProperty(name, value)
        } catch (_: Exception) {
        }
    }

    /** Walk count in ranges, so the property stays coarse: 0, 1, 2-5, 6-20, 20+. */
    fun walksBucket(count: Int): String = when {
        count <= 0 -> "0"
        count == 1 -> "1"
        count <= 5 -> "2-5"
        count <= 20 -> "6-20"
        else -> "20+"
    }
}
