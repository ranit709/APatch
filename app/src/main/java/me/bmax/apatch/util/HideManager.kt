package me.bmax.apatch.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Switches the launcher entry between the normal icon/name and a "Video Player" disguise. */
object HideManager {
    private const val DEFAULT_ALIAS = "me.bmax.apatch.LauncherDefault"
    private const val DISGUISE_ALIAS = "me.bmax.apatch.LauncherDisguise"

    fun isHidden(context: Context): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(
            ComponentName(context.packageName, DISGUISE_ALIAS)
        )
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    fun setHidden(context: Context, hidden: Boolean) {
        val pm = context.packageManager
        val on = ComponentName(context.packageName, if (hidden) DISGUISE_ALIAS else DEFAULT_ALIAS)
        val off = ComponentName(context.packageName, if (hidden) DEFAULT_ALIAS else DISGUISE_ALIAS)
        pm.setComponentEnabledSetting(on, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        pm.setComponentEnabledSetting(off, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    }
}
