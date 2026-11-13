package com.scrollguard.android.di

import com.scrollguard.core.domain.model.PlatformDetectionConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module for short-video detection components.
 */
@Module
@InstallIn(SingletonComponent::class)
object DetectorModule {

    @Provides
    @Singleton
    fun provideDefaultPlatformDetectionConfig(): PlatformDetectionConfig {
        return PlatformDetectionConfig.Default
    }
}
