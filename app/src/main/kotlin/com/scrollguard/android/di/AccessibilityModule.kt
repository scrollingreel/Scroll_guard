package com.scrollguard.android.di

import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AccessibilityModule {

    @Provides
    @Singleton
    fun provideShortVideoEventConsumer(
        pipeline: ShortVideoDetectionPipeline
    ): ShortVideoEventConsumer {
        return pipeline
    }
}
