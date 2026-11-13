package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.testutil.InMemoryDataStore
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
class ConsentRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var repository: ConsentRepositoryImpl

    @Before
    fun setup() {
        dataStore = InMemoryDataStore()
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
        repository = ConsentRepositoryImpl(preferencesDataSource)
    }

    @Test
    fun initialConsentState_isFalse() = runTest(testDispatcher) {
        assertFalse(repository.isConsentGranted())
        assertFalse(repository.observeConsentState().first())
    }

    @Test
    fun grantConsent_updatesStateAndTimestamp() = runTest(testDispatcher) {
        val testTimestamp = 1728700000000L
        repository.grantConsent(testTimestamp)

        assertTrue(repository.isConsentGranted())
        assertTrue(repository.observeConsentState().first())
        assertEquals(testTimestamp, preferencesDataSource.getConsentTimestamp())
    }

    @Test
    fun revokeConsent_resetsStateAndTimestamp() = runTest(testDispatcher) {
        val testTimestamp = 1728700000000L
        repository.grantConsent(testTimestamp)
        assertTrue(repository.isConsentGranted())

        repository.revokeConsent()

        assertFalse(repository.isConsentGranted())
        assertFalse(repository.observeConsentState().first())
        assertEquals(0L, preferencesDataSource.getConsentTimestamp())
    }
}
