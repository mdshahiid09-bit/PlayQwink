package com.playqwink.free.core.security

import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PackageInstallHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun isPackageInstalled(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return try {
            context.packageManager.getPackageInfo(
                packageName.trim(),
                PackageManager.PackageInfoFlags.of(0)
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getFirstInstallTime(packageName: String): Long {
        if (packageName.isBlank()) return 0L
        return try {
            context.packageManager.getPackageInfo(
                packageName.trim(),
                PackageManager.PackageInfoFlags.of(0)
            ).firstInstallTime
        } catch (_: Exception) {
            0L
        }
    }
}
