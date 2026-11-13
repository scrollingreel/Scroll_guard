package com.scrollguard.core.data.di

import com.scrollguard.core.data.repository.PreferencesRepositoryImpl
import com.scrollguard.core.data.repository.UsageRepositoryImpl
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
        impl: com.scrollguard.core.data.repository.ConsentRepositoryImpl
    ): com.scrollguard.core.domain.repository.ConsentRepository

    @Binds
    @Singleton
    abstract fun bindUsageRepository(
        impl: UsageRepositoryImpl
    ): UsageRepository

    companion object {
        @Provides
        @Singleton
        fun provideTimeProvider(): TimeProvider {
            return SystemTimeProvider()
        }
    }
}
