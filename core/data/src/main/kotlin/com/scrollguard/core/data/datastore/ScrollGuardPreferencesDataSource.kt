package com.scrollguard.core.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore Preferences data source for ScrollGuard.
 *
 * Persists user-defined daily limits, global cap settings, and timezone tracking.
 * Includes automatic corruption recovery via [emptyPreferences()] upon [IOException].
 */
@Singleton
class ScrollGuardPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    private val preferencesFlow: Flow<Preferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val usageLimitFlow: Flow<UsageLimit> = preferencesFlow.map { prefs ->
        mapPreferencesToUsageLimit(prefs)
    }

    val consentGrantedFlow: Flow<Boolean> = preferencesFlow.map { prefs ->
        prefs[KEY_ACCESSIBILITY_CONSENT_GRANTED] ?: false
    }

    val diagnosticDevModeEnabledFlow: Flow<Boolean> = preferencesFlow.map { prefs ->
        prefs[KEY_DIAGNOSTIC_DEV_MODE_ENABLED] ?: false
    }

    val onboardingCompletedFlow: Flow<Boolean> = preferencesFlow.map { prefs ->
        val explicitlyCompleted = prefs[KEY_ONBOARDING_COMPLETED]
        if (explicitlyCompleted != null) {
            explicitlyCompleted
        } else {
            // Backward compatibility: existing installs that previously granted consent bypass onboarding
            prefs[KEY_ACCESSIBILITY_CONSENT_GRANTED] ?: false
        }
    }

    suspend fun isOnboardingCompleted(): Boolean {
        val prefs = preferencesFlow.first()
        val explicitlyCompleted = prefs[KEY_ONBOARDING_COMPLETED]
        return explicitlyCompleted ?: (prefs[KEY_ACCESSIBILITY_CONSENT_GRANTED] ?: false)
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        editWithRetry { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun isDiagnosticDevModeEnabled(): Boolean {
        val prefs = preferencesFlow.first()
        return prefs[KEY_DIAGNOSTIC_DEV_MODE_ENABLED] ?: false
    }

    suspend fun setDiagnosticDevModeEnabled(enabled: Boolean) {
        editWithRetry { prefs ->
            prefs[KEY_DIAGNOSTIC_DEV_MODE_ENABLED] = enabled
        }
    }

    suspend fun isConsentGranted(): Boolean {
        val prefs = preferencesFlow.first()
        return prefs[KEY_ACCESSIBILITY_CONSENT_GRANTED] ?: false
    }

    suspend fun setConsentGranted(granted: Boolean, timestamp: Long) {
        editWithRetry { prefs ->
            val previouslyGranted = prefs[KEY_ACCESSIBILITY_CONSENT_GRANTED] ?: false
            if (!granted && previouslyGranted && prefs[KEY_ONBOARDING_COMPLETED] == null) {
                prefs[KEY_ONBOARDING_COMPLETED] = true
            }
            prefs[KEY_ACCESSIBILITY_CONSENT_GRANTED] = granted
            prefs[KEY_ACCESSIBILITY_CONSENT_TIMESTAMP] = timestamp
        }
    }

    suspend fun getConsentTimestamp(): Long {
        val prefs = preferencesFlow.first()
        return prefs[KEY_ACCESSIBILITY_CONSENT_TIMESTAMP] ?: 0L
    }

    suspend fun getLimits(): UsageLimit {
        val prefs = preferencesFlow.first()
        return mapPreferencesToUsageLimit(prefs)
    }

    suspend fun setAppLimit(app: ShortVideoApp, limit: Int) {
        require(limit > 0) { "Limit must be greater than 0" }
        editWithRetry { prefs ->
            when (app) {
                ShortVideoApp.INSTAGRAM -> prefs[KEY_LIMIT_INSTAGRAM] = limit
                ShortVideoApp.YOUTUBE -> prefs[KEY_LIMIT_YOUTUBE] = limit
                ShortVideoApp.FACEBOOK -> prefs[KEY_LIMIT_FACEBOOK] = limit
            }
        }
    }

    suspend fun setGlobalLimit(enabled: Boolean, limit: Int) {
        require(limit > 0) { "Limit must be greater than 0" }
        editWithRetry { prefs ->
            prefs[KEY_GLOBAL_LIMIT_ENABLED] = enabled
            prefs[KEY_GLOBAL_LIMIT_COUNT] = limit
        }
    }

    suspend fun getLastKnownTimezone(): String {
        val prefs = preferencesFlow.first()
        return prefs[KEY_LAST_KNOWN_TIMEZONE] ?: ZoneId.systemDefault().id
    }

    suspend fun setLastKnownTimezone(zoneId: String) {
        editWithRetry { prefs ->
            prefs[KEY_LAST_KNOWN_TIMEZONE] = zoneId
        }
    }

    suspend fun getLastReconciledDate(): String {
        val prefs = preferencesFlow.first()
        return prefs[KEY_LAST_RECONCILED_DATE] ?: ""
    }

    suspend fun setLastReconciledDate(dateKey: String) {
        editWithRetry { prefs ->
            prefs[KEY_LAST_RECONCILED_DATE] = dateKey
        }
    }

    suspend fun updateTimezoneAndReconciledDate(zoneId: String, dateKey: String) {
        editWithRetry { prefs ->
            prefs[KEY_LAST_KNOWN_TIMEZONE] = zoneId
            prefs[KEY_LAST_RECONCILED_DATE] = dateKey
        }
    }

    suspend fun resetToDefaults() {
        editWithRetry { prefs ->
            prefs.clear()
        }
    }

    suspend fun resetLimitsToDefaults() {
        editWithRetry { prefs ->
            prefs.remove(KEY_LIMIT_INSTAGRAM)
            prefs.remove(KEY_LIMIT_YOUTUBE)
            prefs.remove(KEY_LIMIT_FACEBOOK)
            prefs.remove(KEY_GLOBAL_LIMIT_ENABLED)
            prefs.remove(KEY_GLOBAL_LIMIT_COUNT)
        }
    }

    private suspend fun editWithRetry(transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        var attempts = 0
        while (true) {
            try {
                dataStore.edit(transform)
                return
            } catch (e: IOException) {
                attempts++
                if (attempts >= 5) throw e
                kotlinx.coroutines.yield()
                Thread.sleep(30L * attempts)
            }
        }
    }

    private fun mapPreferencesToUsageLimit(prefs: Preferences): UsageLimit {
        return UsageLimit(
            instagramLimit = prefs[KEY_LIMIT_INSTAGRAM] ?: UsageLimit.DEFAULT_INSTAGRAM_LIMIT,
            youtubeLimit = prefs[KEY_LIMIT_YOUTUBE] ?: UsageLimit.DEFAULT_YOUTUBE_LIMIT,
            facebookLimit = prefs[KEY_LIMIT_FACEBOOK] ?: UsageLimit.DEFAULT_FACEBOOK_LIMIT,
            globalLimitEnabled = prefs[KEY_GLOBAL_LIMIT_ENABLED] ?: false,
            globalLimitCount = prefs[KEY_GLOBAL_LIMIT_COUNT] ?: UsageLimit.DEFAULT_GLOBAL_LIMIT
        )
    }

    companion object {
        val KEY_LIMIT_INSTAGRAM = intPreferencesKey("limit_instagram")
        val KEY_LIMIT_YOUTUBE = intPreferencesKey("limit_youtube")
        val KEY_LIMIT_FACEBOOK = intPreferencesKey("limit_facebook")
        val KEY_GLOBAL_LIMIT_ENABLED = booleanPreferencesKey("global_limit_enabled")
        val KEY_GLOBAL_LIMIT_COUNT = intPreferencesKey("global_limit_count")
        val KEY_LAST_KNOWN_TIMEZONE = stringPreferencesKey("last_known_timezone")
        val KEY_LAST_RECONCILED_DATE = stringPreferencesKey("last_reconciled_date")
        val KEY_ACCESSIBILITY_CONSENT_GRANTED = booleanPreferencesKey("accessibility_consent_granted")
        val KEY_ACCESSIBILITY_CONSENT_TIMESTAMP = longPreferencesKey("accessibility_consent_timestamp")
        val KEY_DIAGNOSTIC_DEV_MODE_ENABLED = booleanPreferencesKey("diagnostic_dev_mode_enabled")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }
}
