package com.playqwink.free.core.security

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageStatsHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getForegroundSecondsInRange(packageName: String, startMillis: Long, endMillis: Long): Long {
        if (!hasUsageStatsPermission() || packageName.isBlank()) return 0L
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0L
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMillis, endMillis)
        if (stats.isNullOrEmpty()) return 0L
        val totalMs = stats
            .filter { it.packageName.equals(packageName.trim(), ignoreCase = true) }
            .sumOf { it.totalTimeInForeground }
        return totalMs / 1000L
    }
}
