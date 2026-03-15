package com.tatav.iwt

import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Helper for logging and recording non-fatal errors to Firebase Crashlytics.
 * Use in catch blocks or when you want to report an error without crashing.
 *
 * Custom keys set here are attached to the next crash/non-fatal report and
 * appear in the Firebase Console under "Keys" for each event.
 */
object CrashlyticsHelper {

    private val crashlytics: FirebaseCrashlytics
        get() = FirebaseCrashlytics.getInstance()

    /**
     * Log a message that will be attached to the next crash or non-fatal report.
     * Useful for breadcrumbs (e.g. "User tapped Start", "Workout paused").
     */
    fun log(message: String) {
        crashlytics.log(message)
    }

    /**
     * Record a non-fatal exception. It will appear in the Crashlytics dashboard
     * without crashing the app. Call from catch blocks for handled errors.
     */
    fun recordException(throwable: Throwable) {
        crashlytics.recordException(throwable)
    }

    /**
     * Set a custom key for the next crash/report (e.g. "workout_state" -> "RUNNING").
     * Useful for debugging context.
     */
    fun setCustomKey(key: String, value: String) {
        crashlytics.setCustomKey(key, value)
    }

    /**
     * Set a custom key (int).
     */
    fun setCustomKey(key: String, value: Int) {
        crashlytics.setCustomKey(key, value)
    }

    /**
     * Set a custom key (boolean).
     */
    fun setCustomKey(key: String, value: Boolean) {
        crashlytics.setCustomKey(key, value)
    }

    /**
     * Set a custom key (long).
     */
    fun setCustomKey(key: String, value: Long) {
        crashlytics.setCustomKey(key, value)
    }

    /**
     * Set a custom key (float).
     */
    fun setCustomKey(key: String, value: Float) {
        crashlytics.setCustomKey(key, value)
    }

    /**
     * Set user identifier for grouping crashes (e.g. hashed user id).
     * Avoid storing PII; use an opaque id.
     */
    fun setUserId(id: String?) {
        crashlytics.setUserId(id ?: "")
    }

    // ---------- Workout context (set from WorkoutViewModel) ----------

    /**
     * Update Crashlytics with current workout context so crashes show what the user
     * was doing (state, time left, phase, duration). Call whenever workout state changes.
     */
    fun setWorkoutContext(
        workoutState: String,
        timeRemainingSec: Int,
        currentActivity: String,
        workoutDurationMin: Int
    ) {
        crashlytics.setCustomKey("workout_state", workoutState)
        crashlytics.setCustomKey("time_remaining_sec", timeRemainingSec)
        crashlytics.setCustomKey("current_activity", currentActivity)
        crashlytics.setCustomKey("workout_duration_min", workoutDurationMin)
    }

    /**
     * Set the last screen/flow the user was on (e.g. "main", "settings", "history").
     * Helps identify where in the app the crash happened.
     */
    fun setScreen(screen: String) {
        crashlytics.setCustomKey("screen", screen)
    }
}
