package com.scrollguard.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.scrollguard.android.navigation.ScrollGuardNavHost
import com.scrollguard.core.designsystem.theme.ScrollGuardTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main Application Activity for ScrollGuard.
 *
 * Configured with Hilt Android entry point. Sets up edge-to-edge display and wraps
 * the application in the core design system's dark-first ScrollGuardTheme.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ScrollGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ScrollGuardTheme.colors.background
                ) {
                    ScrollGuardNavHost()
                }
            }
        }
    }
}
