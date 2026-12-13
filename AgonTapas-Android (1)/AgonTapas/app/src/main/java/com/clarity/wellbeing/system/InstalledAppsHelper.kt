package com.clarity.wellbeing.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.MediaStore
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.clarity.wellbeing.MainActivity
import com.clarity.wellbeing.data.local.PrefsManager

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean = false,
    val icon: Drawable? = null
)

object InstalledAppsHelper {

    const val MIN_PINNED_APPS = 1
    const val MAX_PINNED_APPS = 6
    private const val INITIAL_AUTO_SELECT_COUNT = 4

    /**
     * Queries PackageManager for every launchable app installed on the device
     * (ACTION_MAIN + CATEGORY_LAUNCHER), explicitly keeping the host package
     * (Agon Tapas) included so users can pin or launch it directly.
     */
    fun queryAllLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val appFlags = info.activityInfo?.applicationInfo?.flags ?: 0
                val isSystem = (appFlags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appFlags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                val label = runCatching { info.loadLabel(pm).toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: resolveLabel(context, pkg)
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isSystemApp = isSystem,
                    icon = icon
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Returns the persisted list of pinned package names filtered to apps that are
     * currently installed on the device. On first launch before any user customization,
     * auto-selects up to 4 common default apps actually present on the phone
     * (Agon Tapas, Phone, Camera, Clock, or first launchable apps available)
     * and persists them in SharedPreferences.
     */
    fun resolveOrInitPinnedPackages(
        context: Context,
        prefs: PrefsManager,
        installedApps: List<InstalledAppInfo> = queryAllLaunchableApps(context)
    ): List<String> {
        if (installedApps.isEmpty()) return emptyList()
        val installedSet = installedApps.map { it.packageName }.toSet()

        if (!prefs.hasPinnedLauncherSelection) {
            val defaults = pickInstalledDefaults(context, installedApps)
            prefs.saveInitialDefaultPinnedPackages(defaults)
            return defaults
        }

        val validSaved = prefs.pinnedLauncherPackages
            .filter { it in installedSet }
            .distinct()
            .take(MAX_PINNED_APPS)

        if (validSaved.isNotEmpty()) {
            return validSaved
        }

        // If previously pinned apps were all uninstalled, pick up to 4 currently installed defaults.
        val recovered = pickInstalledDefaults(context, installedApps)
        prefs.pinnedLauncherPackages = recovered
        return recovered
    }

    private fun pickInstalledDefaults(
        context: Context,
        installedApps: List<InstalledAppInfo>
    ): List<String> {
        val pm = context.packageManager
        val installedByPkg = installedApps.associateBy { it.packageName }
        val chosen = linkedSetOf<String>()

        fun addIfInstalled(pkg: String?) {
            if (chosen.size < INITIAL_AUTO_SELECT_COUNT && pkg != null && pkg in installedByPkg) {
                chosen.add(pkg)
            }
        }

        // 1. Agon Tapas itself
        addIfInstalled(context.packageName)

        // 2. Default Phone / Dialer app installed on the device
        val dialPkg = runCatching {
            pm.resolveActivity(Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
        }.getOrNull()
        addIfInstalled(dialPkg)
        if (dialPkg == null || dialPkg !in installedByPkg) {
            addIfInstalled(
                installedApps.firstOrNull {
                    it.packageName.contains("dialer", ignoreCase = true) ||
                        it.label.equals("Phone", ignoreCase = true)
                }?.packageName
            )
        }

        // 3. Default Camera app installed on the device
        val cameraPkg = runCatching {
            pm.resolveActivity(
                Intent(MediaStore.ACTION_IMAGE_CAPTURE),
                PackageManager.MATCH_DEFAULT_ONLY
            )?.activityInfo?.packageName
        }.getOrNull()
        addIfInstalled(cameraPkg)
        if (cameraPkg == null || cameraPkg !in installedByPkg) {
            addIfInstalled(
                installedApps.firstOrNull {
                    it.packageName.contains("camera", ignoreCase = true) ||
                        it.label.equals("Camera", ignoreCase = true)
                }?.packageName
            )
        }

        // 4. Default Clock app installed on the device
        addIfInstalled(
            installedApps.firstOrNull {
                it.packageName.contains("deskclock", ignoreCase = true) ||
                    it.packageName.contains("clock", ignoreCase = true) ||
                    it.label.equals("Clock", ignoreCase = true)
            }?.packageName
        )

        // Backfill from actually installed apps if fewer than 4 matched above
        for (app in installedApps) {
            if (chosen.size >= INITIAL_AUTO_SELECT_COUNT) break
            chosen.add(app.packageName)
        }

        return chosen.take(MAX_PINNED_APPS)
    }

    fun drawableToImageBitmap(drawable: Drawable?, sizePx: Int = 96): ImageBitmap? {
        if (drawable == null) return null
        return runCatching {
            drawable.toBitmap(width = sizePx, height = sizePx).asImageBitmap()
        }.getOrNull()
    }

    fun resolveLabel(context: Context, pkg: String): String {
        return runCatching {
            val info = context.packageManager.getApplicationInfo(pkg, 0)
            context.packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
    }

    fun launchPackage(context: Context, pkg: String) {
        if (pkg == context.packageName) {
            context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }
        }
    }
}
