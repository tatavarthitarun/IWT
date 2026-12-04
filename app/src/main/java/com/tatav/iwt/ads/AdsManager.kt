package com.tatav.iwt.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Consent (Google UMP) then ads. Rules: no ad request before [canRequestAds]; nothing runs for Pro users
 * (the caller only calls [gatherConsent] when the user is not Pro).
 */
class AdsManager(context: Context) {
    private val app = context.applicationContext
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(app)
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initStarted = AtomicBoolean(false)
    private val gathering = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(false)
    /** True once consent allows ad requests and the SDK is initialised. */
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** Show a "Privacy choices" row in Settings when true. */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /** Runs the consent flow at app start. Safe to call again; it only runs one flow at a time. */
    fun gatherConsent(activity: Activity) {
        if (!gathering.compareAndSet(false, true)) return
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) Log.w(TAG, "Consent form: ${formError.errorCode} ${formError.message}")
                    afterConsent()
                }
            },
            { error ->
                Log.w(TAG, "Consent info update: ${error.errorCode} ${error.message}")
                afterConsent() // consent from an earlier session may still allow ads
            },
        )
        // A returning user with consent already given can start right away.
        if (consent.canRequestAds()) startAds()
    }

    private fun afterConsent() {
        gathering.set(false)
        _privacyOptionsRequired.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (consent.canRequestAds()) startAds()
    }

    /** Settings > Privacy choices. */
    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options: ${error.errorCode} ${error.message}")
            _privacyOptionsRequired.value =
                consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        }
    }

    private fun startAds() {
        if (!initStarted.compareAndSet(false, true)) return
        io.launch {
            @Suppress("DEPRECATION")
            MobileAds.setRequestConfiguration(
                RequestConfiguration.Builder()
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                    .setTagForChildDirectedTreatment(RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_UNSPECIFIED)
                    .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_UNSPECIFIED)
                    .build(),
            )
            MobileAds.initialize(app) { _canRequestAds.value = true }
        }
    }

    private companion object {
        const val TAG = "IwtAds"
    }
}
