package com.scrollguard.android.di

import com.scrollguard.android.overlay.AccessibilityOverlayManager
import com.scrollguard.core.domain.overlay.OverlayManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class OverlayModule {

    @Binds
    @Singleton
    abstract fun bindOverlayManager(
        impl: AccessibilityOverlayManager
    ): OverlayManager
}
