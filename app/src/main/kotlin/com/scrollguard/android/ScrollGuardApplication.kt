package com.scrollguard.android

import android.app.Application
import android.content.pm.ApplicationInfo
import com.scrollguard.android.accessibility.PrivacySafeLogger
import dagger.hilt.android.HiltAndroidApp

/**
 * Application Entry Point for ScrollGuard.
 *
 * Configured with Hilt dependency injection.
 * Operates strictly local-first with zero internet or tracking SDK initialization.
 */
@HiltAndroidApp
class ScrollGuardApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        PrivacySafeLogger.configureDebugLogging(isDebuggable)
    }
}
