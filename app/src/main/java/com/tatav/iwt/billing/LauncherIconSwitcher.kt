package com.tatav.iwt.billing

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log

/**
 * Swaps the launcher icon between the two manifest aliases:
 *  - com.tatav.iwt.MainActivity : default icon (the component old home-screen shortcuts point at)
 *  - com.tatav.iwt.ProLauncher  : Pro icon, off in the manifest
 */
object LauncherIconSwitcher {
    private const val DEFAULT_ALIAS = "com.tatav.iwt.MainActivity"
    private const val PRO_ALIAS = "com.tatav.iwt.ProLauncher"

    private fun isEnabled(pm: PackageManager, c: ComponentName, manifestDefault: Boolean): Boolean =
        when (pm.getComponentEnabledSetting(c)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            else -> manifestDefault
        }

    fun apply(context: Context, isPro: Boolean) {
        val pm = context.packageManager
        val default = ComponentName(context.packageName, DEFAULT_ALIAS)
        val pro = ComponentName(context.packageName, PRO_ALIAS)
        val plan = launcherSwitchPlan(
            wanted = launcherIconFor(isPro),
            defaultEnabled = isEnabled(pm, default, manifestDefault = true),
            proEnabled = isEnabled(pm, pro, manifestDefault = false),
        )
        if (plan.isNoop) return
        try {
            plan.enable?.let { set(pm, if (it == LauncherIcon.PRO) pro else default, true) }
            plan.disable?.let { set(pm, if (it == LauncherIcon.PRO) pro else default, false) }
        } catch (e: Exception) {
            Log.w("IwtIcon", "Launcher icon switch failed", e)
        }
    }

    private fun set(pm: PackageManager, c: ComponentName, on: Boolean) {
        pm.setComponentEnabledSetting(
            c,
            if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}
