package com.scrollguard.android.security

import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.net.Uri
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.scrollguard.android.MainActivity
import com.scrollguard.android.navigation.launchAccessibilitySettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComponentIntentSecurityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun mainActivity_sanitizeIncomingIntentStripsExtrasDataUriAndClipData() {
        val maliciousIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://evil.example.com/phish")).apply {
            putExtra("spoofed_route", "secret_admin")
            putExtra("bypass_consent", true)
            clipData = ClipData.newPlainText("payload", "untrusted")
        }

        val activity = Robolectric.buildActivity(MainActivity::class.java, maliciousIntent).get()
        activity.sanitizeIncomingIntent(activity.intent)

        assertNull(activity.intent.data)
        assertNull(activity.intent.clipData)
        assertTrue(activity.intent.extras == null || activity.intent.extras!!.isEmpty)

        val secondMalicious = Intent(Intent.ACTION_SEND, Uri.parse("javascript:alert(1)")).apply {
            putExtra("injected_token", "abc")
        }
        activity.handleNewIntent(secondMalicious)

        assertNull(activity.intent.data)
        assertTrue(activity.intent.extras == null || activity.intent.extras!!.isEmpty)
    }

    @Test
    fun launchAccessibilitySettings_handlesUnresolvedGracefullyAndLaunchesWhenAvailable() {
        // Default Robolectric environment has no registered Settings handler
        val failedResult = launchAccessibilitySettings(context)
        assertFalse(failedResult)

        // Register Settings.ACTION_ACCESSIBILITY_SETTINGS activity in ShadowPackageManager
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val settingsComponent = ComponentName("com.android.settings", "com.android.settings.Settings\$AccessibilitySettingsActivity")
        val activityInfo = ActivityInfo().apply {
            packageName = settingsComponent.packageName
            name = settingsComponent.className
            exported = true
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = settingsComponent.packageName
            }
        }
        shadowPm.addOrUpdateActivity(activityInfo)
        shadowPm.addIntentFilterForActivity(
            settingsComponent,
            IntentFilter(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            }
        )

        val succeededResult = launchAccessibilitySettings(context)
        assertTrue(succeededResult)

        val launchedIntent = Shadows.shadowOf(context as android.app.Application).nextStartedActivity
        assertTrue(launchedIntent?.action == Settings.ACTION_ACCESSIBILITY_SETTINGS)
        assertTrue((launchedIntent!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }
}
