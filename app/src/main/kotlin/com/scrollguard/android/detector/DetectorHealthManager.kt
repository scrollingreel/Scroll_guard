package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.DetectionResult
import com.scrollguard.core.domain.model.DetectorHealth
import com.scrollguard.core.domain.model.ShortVideoApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Aggregator and coordinator for platform-specific [PlatformHealthObserver] instances.
 *
 * Exposes unified reactive health states across Instagram, YouTube, and Facebook detectors.
 */
@Singleton
class DetectorHealthManager @Inject constructor() {

    private val instagramObserver = PlatformHealthObserver(ShortVideoApp.INSTAGRAM)
    private val youtubeObserver = PlatformHealthObserver(ShortVideoApp.YOUTUBE)
    private val facebookObserver = PlatformHealthObserver(ShortVideoApp.FACEBOOK)

    private val _healthMap = MutableStateFlow(
        mapOf(
            ShortVideoApp.INSTAGRAM to instagramObserver.health.value,
            ShortVideoApp.YOUTUBE to youtubeObserver.health.value,
            ShortVideoApp.FACEBOOK to facebookObserver.health.value
        )
    )
    val healthMap: StateFlow<Map<ShortVideoApp, DetectorHealth>> = _healthMap.asStateFlow()

    /**
     * Resolves the dedicated [PlatformHealthObserver] for [app].
     */
    fun getObserver(app: ShortVideoApp): PlatformHealthObserver {
        return when (app) {
            ShortVideoApp.INSTAGRAM -> instagramObserver
            ShortVideoApp.YOUTUBE -> youtubeObserver
            ShortVideoApp.FACEBOOK -> facebookObserver
        }
    }

    /**
     * Records an evaluation outcome for [app] and updates the aggregated health state map.
     */
    fun recordEvaluation(app: ShortVideoApp, result: DetectionResult) {
        val observer = getObserver(app)
        observer.recordEvaluation(result)
        syncHealthMap()
    }

    /**
     * Synchronizes the aggregated health map with current individual observer states.
     */
    private fun syncHealthMap() {
        _healthMap.value = mapOf(
            ShortVideoApp.INSTAGRAM to instagramObserver.health.value,
            ShortVideoApp.YOUTUBE to youtubeObserver.health.value,
            ShortVideoApp.FACEBOOK to facebookObserver.health.value
        )
    }

    /**
     * Resets the evaluation history and health state for [app].
     */
    fun reset(app: ShortVideoApp) {
        getObserver(app).reset()
        syncHealthMap()
    }

    /**
     * Resets evaluation histories across all platforms.
     */
    fun resetAll() {
        instagramObserver.reset()
        youtubeObserver.reset()
        facebookObserver.reset()
        syncHealthMap()
    }
}
