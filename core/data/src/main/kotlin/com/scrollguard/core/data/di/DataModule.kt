package com.scrollguard.core.data.di

import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.data.repository.AccessibilityStateRepositoryImpl
import com.scrollguard.core.data.repository.ConsentRepositoryImpl
import com.scrollguard.core.data.repository.DiagnosticDevModeRepositoryImpl
import com.scrollguard.core.data.repository.PreferencesRepositoryImpl
import com.scrollguard.core.data.repository.UsageRepositoryImpl
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import com.scrollguard.core.domain.repository.PreferencesRepository
import com.scrollguard.core.domain.repository.UsageRepository
import com.scrollguard.core.domain.time.SystemTimeProvider
import com.scrollguard.core.domain.time.TimeProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(
        impl: PreferencesRepositoryImpl
    ): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindConsentRepository(
        impl: ConsentRepositoryImpl
    ): ConsentRepository

    @Binds
    @Singleton
    abstract fun bindAccessibilityStateRepository(
        impl: AccessibilityStateRepositoryImpl
    ): AccessibilityStateRepository

    @Binds
    @Singleton
    abstract fun bindUsageRepository(
        impl: UsageRepositoryImpl
    ): UsageRepository

    @Binds
    @Singleton
    abstract fun bindDiagnosticDevModeRepository(
        impl: DiagnosticDevModeRepositoryImpl
    ): DiagnosticDevModeRepository

    companion object {
        @Provides
        @Singleton
        fun provideTimeProvider(): TimeProvider {
            return SystemTimeProvider()
        }

        @Provides
        @Singleton
        fun provideDiagnosticEventRingBuffer(): DiagnosticEventRingBuffer {
            return DiagnosticEventRingBuffer()
        }
    }
}
