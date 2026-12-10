package com.scrollguard.android.navigation

import android.content.Context
import android.content.Intent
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
