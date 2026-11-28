package com.jarvispro.stark.core.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Real device state read from Android APIs. Reading these values needs no permission.
 * Values are read when requested; nothing is cached.
 */
data class SystemStatus(
    val microphoneGranted: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val versionName: String = "unknown",
)

fun readSystemStatus(context: Context): SystemStatus {
    val appContext = context.applicationContext

    val microphone = ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED

    val notifications = NotificationManagerCompat.from(appContext).areNotificationsEnabled()

    val ignoringBatteryOptimization = appContext
        .getSystemService(PowerManager::class.java)
        ?.isIgnoringBatteryOptimizations(appContext.packageName)
        ?: false

    val version = try {
        appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName ?: "unknown"
    } catch (e: PackageManager.NameNotFoundException) {
        "unknown"
    }

    return SystemStatus(
        microphoneGranted = microphone,
        notificationsEnabled = notifications,
        batteryOptimizationIgnored = ignoringBatteryOptimization,
        versionName = version,
    )
}