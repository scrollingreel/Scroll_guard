package com.scrollguard.android

import android.app.Application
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
    }
}
