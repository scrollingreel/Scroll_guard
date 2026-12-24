package com.scrollguard.android.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.scrollguard.android.accessibility.PrivacySafeLogger

/**
 * Resolves and launches system Accessibility Settings safely without crashing
 * when no matching Settings activity exists or on restricted profiles.
 */
internal fun launchAccessibilitySettings(context: Context): Boolean {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return tryLaunchIntent(context, intent)
}

/**
 * Opens ScrollGuard's App Info screen (where Battery -> Unrestricted and
 * "Pause app activity if unused" live), falling back to the system battery
 * optimization list if App Info is unavailable. Requires zero extra permissions.
 */
internal fun launchAppBatteryAndInfoSettings(context: Context): Boolean {
    val appDetailsIntent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    if (tryLaunchIntent(context, appDetailsIntent)) return true

    val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return tryLaunchIntent(context, batteryListIntent)
}

private fun tryLaunchIntent(context: Context, intent: Intent): Boolean {
    val resolved = try {
        intent.resolveActivity(context.packageManager)
    } catch (e: Exception) {
        PrivacySafeLogger.logDiagnostic("Settings resolve failed: ${PrivacySafeLogger.safeExceptionTag(e)}")
        return false
    } ?: return false

    return try {
        context.startActivity(intent)
        true
    } catch (e: Exception) {
        PrivacySafeLogger.logDiagnostic("Settings launch failed: ${PrivacySafeLogger.safeExceptionTag(e)}")
        false
    }
}
