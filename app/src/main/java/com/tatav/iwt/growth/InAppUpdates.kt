package com.tatav.iwt.growth

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the Home update card shows. */
sealed interface UpdateUi {
    data object Hidden : UpdateUi
    data object Available : UpdateUi
    data class Downloading(val progress: Float) : UpdateUi
    data object Downloaded : UpdateUi
}

/** Offer the update when Play has one, the flexible (background) flow is allowed and "Later" has run out. */
fun shouldOfferUpdate(available: Boolean, flexibleAllowed: Boolean, nowMs: Long, snoozedUntilMs: Long): Boolean =
    available && flexibleAllowed && nowMs >= snoozedUntilMs

/**
 * Play in-app updates, flexible flow: the card on Home asks, Play downloads in the background,
 * then "Restart" installs. Checked on every resume. Without the Play Store (debug, emulator) it stays hidden.
 */
class InAppUpdates(private val activity: ComponentActivity) {
    private val manager: AppUpdateManager = AppUpdateManagerFactory.create(activity.applicationContext)
    private val prefs = GrowthPrefs.of(activity)
    private val _ui = MutableStateFlow<UpdateUi>(UpdateUi.Hidden)
    val ui: StateFlow<UpdateUi> = _ui.asStateFlow()
    private var info: AppUpdateInfo? = null

    private val launcher = activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            // "No thanks" in Play's dialog (or the flow failed): same as Later.
            IwtAnalytics.event(activity, "update_declined")
            snooze()
        }
    }

    private val listener = InstallStateUpdatedListener { s ->
        _ui.value = when (s.installStatus()) {
            InstallStatus.PENDING -> UpdateUi.Downloading(0f)
            InstallStatus.DOWNLOADING -> {
                val total = s.totalBytesToDownload()
                UpdateUi.Downloading(if (total > 0) s.bytesDownloaded().toFloat() / total else 0f)
            }
            InstallStatus.DOWNLOADED -> UpdateUi.Downloaded
            else -> UpdateUi.Hidden
        }
    }

    init {
        manager.registerListener(listener)
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) = check()
            override fun onDestroy(owner: LifecycleOwner) = manager.unregisterListener(listener)
        })
    }

    fun check() {
        try {
            manager.appUpdateInfo
                .addOnSuccessListener { i ->
                    info = i
                    val before = _ui.value
                    _ui.value = when {
                        i.installStatus() == InstallStatus.DOWNLOADED -> UpdateUi.Downloaded
                        i.installStatus() == InstallStatus.DOWNLOADING || i.installStatus() == InstallStatus.PENDING ->
                            before as? UpdateUi.Downloading ?: UpdateUi.Downloading(0f)
                        shouldOfferUpdate(
                            available = i.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE,
                            flexibleAllowed = i.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
                            nowMs = System.currentTimeMillis(),
                            snoozedUntilMs = prefs.getLong(KEY_SNOOZE, 0L),
                        ) -> {
                            if (before != UpdateUi.Available) IwtAnalytics.event(activity, "update_prompt_shown")
                            UpdateUi.Available
                        }
                        else -> UpdateUi.Hidden
                    }
                }
                .addOnFailureListener { _ui.value = UpdateUi.Hidden }
        } catch (_: Exception) {
            _ui.value = UpdateUi.Hidden
        }
    }

    fun update() {
        val i = info ?: return
        if (_ui.value != UpdateUi.Available) return // ignore a second tap while Play's dialog opens
        IwtAnalytics.event(activity, "update_tap")
        try {
            val started = manager.startUpdateFlowForResult(i, launcher, AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build())
            _ui.value = if (started) UpdateUi.Downloading(0f) else UpdateUi.Hidden
        } catch (_: Exception) {
            _ui.value = UpdateUi.Hidden
        }
    }

    fun later() {
        IwtAnalytics.event(activity, "update_later")
        snooze()
    }

    fun restart() {
        IwtAnalytics.event(activity, "update_restart")
        manager.completeUpdate()
    }

    private fun snooze() {
        prefs.edit().putLong(KEY_SNOOZE, System.currentTimeMillis() + SNOOZE_MS).apply()
        _ui.value = UpdateUi.Hidden
    }

    private companion object {
        const val KEY_SNOOZE = "update_snoozed_until"
        const val SNOOZE_MS = 3L * 24 * 60 * 60 * 1000
    }
}
