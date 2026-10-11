package com.scrollguard.core.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Unit tests validating DataStore Preferences persistence, default limits,
 * updates, and corruption recovery.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PreferencesDataSourceTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var testScope: TestScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource

    @Before
    fun setup() {
        testScope = TestScope(testDispatcher)
        val testFile = File(tempFolder.newFolder(), "test_prefs_${UUID.randomUUID()}.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { testFile }
        )
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
    }

    @After
    fun teardown() {
        testScope.cancel()
    }

    @Test
    fun getLimits_returnsApplicationDefaults_onCleanLaunch() = runTest(testDispatcher) {
        val limits = preferencesDataSource.getLimits()

        assertEquals(100, limits.instagramLimit)
        assertEquals(75, limits.youtubeLimit)
        assertEquals(50, limits.facebookLimit)
        assertFalse(limits.globalLimitEnabled)
        assertEquals(150, limits.globalLimitCount)
    }

    @Test
    fun setAppLimit_updatesSpecificPlatformLimit() = runTest(testDispatcher) {
        preferencesDataSource.setAppLimit(ShortVideoApp.INSTAGRAM, 120)

        val updatedLimits = preferencesDataSource.getLimits()
        assertEquals(120, updatedLimits.instagramLimit)
        assertEquals(75, updatedLimits.youtubeLimit) // Untouched default
        assertEquals(50, updatedLimits.facebookLimit) // Untouched default
    }

    @Test
    fun setGlobalLimit_enablesAndUpdatesGlobalCap() = runTest(testDispatcher) {
        preferencesDataSource.setGlobalLimit(enabled = true, limit = 200)

        val updatedLimits = preferencesDataSource.getLimits()
        assertTrue(updatedLimits.globalLimitEnabled)
        assertEquals(200, updatedLimits.globalLimitCount)
    }

    @Test
    fun timezone_persistsAndRetrieves() = runTest(testDispatcher) {
        preferencesDataSource.setLastKnownTimezone("Asia/Tokyo")
        assertEquals("Asia/Tokyo", preferencesDataSource.getLastKnownTimezone())
    }

    @Test
    fun reconciledDate_persistsAndRetrieves() = runTest(testDispatcher) {
        preferencesDataSource.setLastReconciledDate("2026-10-12")
        assertEquals("2026-10-12", preferencesDataSource.getLastReconciledDate())
    }

    @Test
    fun resetToDefaults_clearsAllCustomPreferences() = runTest(testDispatcher) {
        preferencesDataSource.resetToDefaults()

        val resetLimits = preferencesDataSource.getLimits()
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, resetLimits.instagramLimit)
        assertFalse(resetLimits.globalLimitEnabled)
    }

    @Test
    fun corruptionRecovery_returnsDefaults_onIOException() = runTest(testDispatcher) {
        // Simulated corrupted DataStore throwing IOException
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow {
                throw IOException("Simulated disk read corruption")
            }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                throw IOException("Simulated disk write corruption")
            }
        }

        val corruptedDataSource = ScrollGuardPreferencesDataSource(failingDataStore)
        val recoveredLimits = corruptedDataSource.getLimits()

        // Verifies that emptyPreferences() was emitted gracefully without throwing
        assertEquals(100, recoveredLimits.instagramLimit)
        assertEquals(75, recoveredLimits.youtubeLimit)
        assertEquals(50, recoveredLimits.facebookLimit)
        assertFalse(recoveredLimits.globalLimitEnabled)
    }
}
