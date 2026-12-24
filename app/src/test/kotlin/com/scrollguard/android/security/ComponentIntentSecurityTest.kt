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
import com.scrollguard.android.navigation.launchAppBatteryAndInfoSettings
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

    @Test
    fun launchAppBatteryAndInfoSettings_launchesAppDetailsAndFallsBackToBatteryList() {
        assertFalse(launchAppBatteryAndInfoSettings(context))

        val shadowPm = Shadows.shadowOf(context.packageManager)
        val batteryComponent = ComponentName("com.android.settings", "com.android.settings.Settings\$HighPowerApplicationsActivity")
        val batteryInfo = ActivityInfo().apply {
            packageName = batteryComponent.packageName
            name = batteryComponent.className
            exported = true
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = batteryComponent.packageName
            }
        }
        shadowPm.addOrUpdateActivity(batteryInfo)
        shadowPm.addIntentFilterForActivity(
            batteryComponent,
            IntentFilter(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            }
        )

        // Fallback when App Info activity is unavailable
        assertTrue(launchAppBatteryAndInfoSettings(context))
        val fallbackIntent = Shadows.shadowOf(context as android.app.Application).nextStartedActivity
        assertTrue(fallbackIntent?.action == Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        assertTrue((fallbackIntent!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        // App Info takes priority once registered
        val detailsComponent = ComponentName("com.android.settings", "com.android.settings.applications.InstalledAppDetails")
        val detailsInfo = ActivityInfo().apply {
            packageName = detailsComponent.packageName
            name = detailsComponent.className
            exported = true
            applicationInfo = android.content.pm.ApplicationInfo().apply {
                packageName = detailsComponent.packageName
            }
        }
        shadowPm.addOrUpdateActivity(detailsInfo)
        shadowPm.addIntentFilterForActivity(
            detailsComponent,
            IntentFilter(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("package")
            }
        )

        assertTrue(launchAppBatteryAndInfoSettings(context))
        val detailsIntent = Shadows.shadowOf(context as android.app.Application).nextStartedActivity
        assertTrue(detailsIntent?.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        assertTrue(detailsIntent?.data?.schemeSpecificPart == context.packageName)
        assertTrue((detailsIntent!!.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }
}
