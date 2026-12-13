package com.clarity.wellbeing.system

import android.app.admin.DeviceAdminReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.clarity.wellbeing.R
import com.clarity.wellbeing.data.local.LocaleHelper
import com.clarity.wellbeing.data.local.PrefsManager
import com.clarity.wellbeing.data.local.UninstallGuardMode

class ShieldDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val prefs = PrefsManager(context)
        if (prefs.uninstallProtectionEnabled &&
            prefs.uninstallGuardMode == UninstallGuardMode.ONE_DAY_DELAY &&
            prefs.uninstallUnlockTimestampMs <= 0L
        ) {
            prefs.beginUninstallCoolingOff()
        }
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val localized = LocaleHelper.wrapContext(context)
        val prefs = PrefsManager(context)
        if (prefs.uninstallProtectionEnabled &&
            prefs.uninstallGuardMode == UninstallGuardMode.PASSWORD &&
            prefs.hasUninstallPassword()
        ) {
            return localized.getString(R.string.pw_required_desc)
        }
        val remainingMs = prefs.remainingUninstallLockMs()
        if (remainingMs > 0L) {
            val hours = (remainingMs / 3_600_000L).toInt()
            val mins = ((remainingMs % 3_600_000L) / 60_000L).toInt()
            return localized.getString(R.string.uninstall_guard_body_fmt, hours, mins)
        }
        return localized.getString(R.string.delay_complete_ready)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        val prefs = PrefsManager(context)
        prefs.uninstallProtectionEnabled = false
        prefs.uninstallUnlockTimestampMs = 0L
    }

    companion object {
        fun componentName(context: Context): ComponentName {
            return ComponentName(context, ShieldDeviceAdminReceiver::class.java)
        }
    }
}
