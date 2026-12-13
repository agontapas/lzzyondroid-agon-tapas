package com.clarity.wellbeing.system

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyUsagePoint(
    val dayLabel: String,
    val minutes: Int
)

object UsageStatsHelper {

    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun getWeeklyScreenTime(context: Context): List<DailyUsagePoint> {
        if (!hasUsageAccessPermission(context)) return emptyList()

        val usageStatsManager =
            context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val results = mutableListOf<DailyUsagePoint>()

        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        // Walk backwards 6 days to today (7 bars total)
        cal.add(Calendar.DAY_OF_YEAR, -6)

        for (i in 0 until 7) {
            val startMs = cal.timeInMillis
            val endMs = startMs + 86_400_000L - 1L
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                startMs,
                endMs
            )
            val totalForegroundMs = stats
                ?.filter { it.packageName != context.packageName }
                ?.sumOf { it.totalTimeInForeground }
                ?: 0L

            results.add(
                DailyUsagePoint(
                    dayLabel = dayFormat.format(cal.time),
                    minutes = (totalForegroundMs / 60_000L).toInt()
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }

        return results
    }
}
