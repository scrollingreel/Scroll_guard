package com.scrollguard.android.di

import com.scrollguard.core.domain.accessibility.ShortVideoEventConsumer
import com.scrollguard.core.domain.model.ShortVideoApp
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
    fun provideDefaultShortVideoEventConsumer(): ShortVideoEventConsumer {
        return object : ShortVideoEventConsumer {
            override fun onShortVideoEvent(app: ShortVideoApp, eventType: Int, eventTime: Long) {
                // Default consumer prior to Phase 5 app-specific detection wiring
            }
        }
    }
}
