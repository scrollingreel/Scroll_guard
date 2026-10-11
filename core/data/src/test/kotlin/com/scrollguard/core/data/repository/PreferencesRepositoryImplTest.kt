package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.testutil.InMemoryDataStore
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.model.UsageLimit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class PreferencesRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var repository: PreferencesRepositoryImpl

    @Before
    fun setup() {
        dataStore = InMemoryDataStore()
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
        repository = PreferencesRepositoryImpl(preferencesDataSource)
    }

    @Test
    fun defaultLimits_matchDomainDefaults() = runTest(testDispatcher) {
        val limits = repository.getLimits()
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, limits.instagramLimit)
        assertEquals(UsageLimit.DEFAULT_YOUTUBE_LIMIT, limits.youtubeLimit)
        assertEquals(UsageLimit.DEFAULT_FACEBOOK_LIMIT, limits.facebookLimit)
        assertFalse(limits.globalLimitEnabled)
        assertEquals(UsageLimit.DEFAULT_GLOBAL_LIMIT, limits.globalLimitCount)
    }

    @Test
    fun setAppLimit_updatesLimitsFlow() = runTest(testDispatcher) {
        repository.setAppLimit(ShortVideoApp.INSTAGRAM, 120)
        val updated = repository.observeLimits().first()
        assertEquals(120, updated.instagramLimit)
    }

    @Test
    fun setGlobalLimit_updatesLimitsFlow() = runTest(testDispatcher) {
        repository.setGlobalLimit(enabled = true, limit = 200)
        val updated = repository.getLimits()
        assertTrue(updated.globalLimitEnabled)
        assertEquals(200, updated.globalLimitCount)
    }

    @Test
    fun timezone_persistsCorrectly() = runTest(testDispatcher) {
        repository.setLastKnownTimezone("Europe/London")
        assertEquals("Europe/London", repository.getLastKnownTimezone())
    }

    @Test
    fun reconciledDate_persistsCorrectly() = runTest(testDispatcher) {
        repository.setLastReconciledDate("2026-10-12")
        assertEquals("2026-10-12", repository.getLastReconciledDate())
    }

    @Test
    fun resetToDefaults_restoresDefaultState() = runTest(testDispatcher) {
        repository.setAppLimit(ShortVideoApp.INSTAGRAM, 250)
        repository.resetToDefaults()

        val limits = repository.getLimits()
        assertEquals(UsageLimit.DEFAULT_INSTAGRAM_LIMIT, limits.instagramLimit)
    }
}
