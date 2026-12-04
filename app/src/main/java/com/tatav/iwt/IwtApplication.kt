package com.tatav.iwt

import android.app.Application
import android.os.Build
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.tatav.iwt.ads.AdsManager
import com.tatav.iwt.billing.ProRepository

/**
 * Application entry point. Ensures Firebase (and Crashlytics) is initialized
 * and configures crash reporting with app/device context.
 */
class IwtApplication : Application() {

    /** App-wide Pro state (Play Billing). Created on first use, kept for the life of the process. */
    val proRepository: ProRepository by lazy { ProRepository(this) }

    /** Consent + AdMob. Only used for Free users. */
    val adsManager: AdsManager by lazy { AdsManager(this) }

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        configureCrashlytics()
        proRepository // start billing and read the cached Pro answer right away
    }

    private fun configureCrashlytics() {
        val crashlytics = FirebaseCrashlytics.getInstance()
        crashlytics.setCrashlyticsCollectionEnabled(true)

        // Build & environment (for filtering and reproduction)
        crashlytics.setCustomKey("build_type", if (BuildConfig.DEBUG) "debug" else "release")
        crashlytics.setCustomKey("app_version", BuildConfig.VERSION_NAME ?: "unknown")
        crashlytics.setCustomKey("version_code", BuildConfig.VERSION_CODE)

        // Device context (helps reproduce device-specific crashes)
        crashlytics.setCustomKey("device_manufacturer", Build.MANUFACTURER)
        crashlytics.setCustomKey("device_model", Build.MODEL)
        crashlytics.setCustomKey("os_version", Build.VERSION.RELEASE)
        crashlytics.setCustomKey("sdk_int", Build.VERSION.SDK_INT)
    }
}
