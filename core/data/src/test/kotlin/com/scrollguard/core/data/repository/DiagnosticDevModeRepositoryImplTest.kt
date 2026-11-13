package com.scrollguard.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.scrollguard.core.data.datastore.ScrollGuardPreferencesDataSource
import com.scrollguard.core.data.testutil.InMemoryDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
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
class DiagnosticDevModeRepositoryImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var preferencesDataSource: ScrollGuardPreferencesDataSource
    private lateinit var repository: DiagnosticDevModeRepositoryImpl

    @Before
    fun setup() {
        dataStore = InMemoryDataStore()
        preferencesDataSource = ScrollGuardPreferencesDataSource(dataStore)
        repository = DiagnosticDevModeRepositoryImpl(preferencesDataSource)
    }

    @Test
    fun initialDevModeState_isFalse() = runTest(testDispatcher) {
        assertFalse(repository.isDevModeEnabled.first())
    }

    @Test
    fun setDevModeEnabled_updatesFlow() = runTest(testDispatcher) {
        repository.setDevModeEnabled(true)
        assertTrue(repository.isDevModeEnabled.first())

        repository.setDevModeEnabled(false)
        assertFalse(repository.isDevModeEnabled.first())
    }
}
