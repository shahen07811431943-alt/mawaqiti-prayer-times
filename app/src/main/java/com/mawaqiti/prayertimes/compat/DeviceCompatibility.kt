package com.mawaqiti.prayertimes.compat

import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager

/**
 * Runtime capability snapshot. Never assume a feature exists because of a brand name.
 * Optional hardware is detected and the UI must provide a graceful fallback.
 */
data class DeviceCompatibility(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val apiLevel: Int,
    val hasCompass: Boolean,
    val hasLocationFeature: Boolean,
    val notificationsEnabled: Boolean,
    val batteryOptimizationExempt: Boolean
) {
    companion object {
        fun inspect(context: Context): DeviceCompatibility {
            val packageManager = context.packageManager
            val notificationsEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.areNotificationsEnabled()
            } else {
                true
            }

            val batteryOptimizationExempt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } else {
                true
            }

            return DeviceCompatibility(
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                androidRelease = Build.VERSION.RELEASE.orEmpty(),
                apiLevel = Build.VERSION.SDK_INT,
                hasCompass = packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_COMPASS),
                hasLocationFeature = packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION),
                notificationsEnabled = notificationsEnabled,
                batteryOptimizationExempt = batteryOptimizationExempt
            )
        }
    }
}
