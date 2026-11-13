package com.scrollguard.core.data.repository

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import com.scrollguard.core.domain.model.AccessibilityServiceState
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Concrete implementation of [AccessibilityStateRepository] that queries
 * Android's [AccessibilityManager], tracks live service connection status,
 * and observes affirmative consent from [ConsentRepository].
 */
@Singleton
class AccessibilityStateRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val consentRepository: ConsentRepository
) : AccessibilityStateRepository {

    private val _isConnected = MutableStateFlow(false)

    override fun observeServiceState(): Flow<AccessibilityServiceState> {
        return combine(
            consentRepository.observeConsentState(),
            _isConnected
        ) { consentGranted, isConnected ->
            resolveState(consentGranted, isConnected)
        }
    }

    override suspend fun getServiceState(): AccessibilityServiceState {
        val consentGranted = consentRepository.isConsentGranted()
        return resolveState(consentGranted, _isConnected.value)
    }

    override fun updateConnectionState(isConnected: Boolean) {
        _isConnected.value = isConnected
    }

    private fun resolveState(consentGranted: Boolean, isConnected: Boolean): AccessibilityServiceState {
        if (!consentGranted) {
            return AccessibilityServiceState.ConsentPending
        }
        if (isConnected) {
            return AccessibilityServiceState.Connected
        }
        return if (isServiceEnabledInSettings()) {
            AccessibilityServiceState.Disconnected
        } else {
            AccessibilityServiceState.DisabledInSettings
        }
    }

    internal fun isServiceEnabledInSettings(): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?: return false
        return enabledServices.any { serviceInfo ->
            val id = serviceInfo.id ?: ""
            val resolveInfo = serviceInfo.resolveInfo
            val packageName = resolveInfo?.serviceInfo?.packageName ?: ""
            val name = resolveInfo?.serviceInfo?.name ?: ""
            id.contains("ScrollGuardAccessibilityService") ||
                name.contains("ScrollGuardAccessibilityService") ||
                (packageName == context.packageName && name.contains("AccessibilityService"))
        }
    }
}
