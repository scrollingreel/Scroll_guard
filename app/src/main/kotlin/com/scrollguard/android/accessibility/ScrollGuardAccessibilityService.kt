package com.scrollguard.android.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.pm.ApplicationInfo
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.scrollguard.android.detector.ShortVideoDetectionPipeline
import com.scrollguard.android.detector.StructuralMatcher
import com.scrollguard.android.di.ApplicationScope
import com.scrollguard.android.overlay.AccessibilityOverlayManager
import com.scrollguard.android.overlay.OverlayCoordinator
import com.scrollguard.core.data.diagnostic.DiagnosticEventRingBuffer
import com.scrollguard.core.domain.model.ShortVideoApp
import com.scrollguard.core.domain.overlay.OverlayManager
import com.scrollguard.core.domain.repository.AccessibilityStateRepository
import com.scrollguard.core.domain.repository.ConsentRepository
import com.scrollguard.core.domain.repository.DiagnosticDevModeRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.FileDescriptor
import java.io.PrintWriter
import javax.inject.Inject

/**
 * Android AccessibilityService providing foundational lifecycle handling, event routing,
 * and overlay management for supported short-video applications.
 *
 * PRIVACY AND SECURITY CONSTRAINTS:
 * - Declared with android:exported="true" and strictly protected by signature-level
 *   android.permission.BIND_ACCESSIBILITY_SERVICE.
 * - Zero network permissions (INTERNET permission is strictly absent from the application).
 * - Zero retention of [android.view.accessibility.AccessibilityNodeInfo] instances.
 * - Zero logging or persistence of user messages, captions, comments, or URLs.
 * - Read-only FloatingCounterPill overlays hosted within TYPE_ACCESSIBILITY_OVERLAY with 100% touch passthrough.
 */
@AndroidEntryPoint
class ScrollGuardAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var accessibilityStateRepository: AccessibilityStateRepository

    @Inject
    lateinit var eventRouter: AccessibilityEventRouter

    @Inject
    lateinit var detectionPipeline: ShortVideoDetectionPipeline

    @Inject
    lateinit var overlayManager: OverlayManager

    @Inject
    lateinit var overlayCoordinator: OverlayCoordinator

    @Inject
    lateinit var consentRepository: ConsentRepository

    @Inject
    lateinit var ringBuffer: DiagnosticEventRingBuffer

    @Inject
    lateinit var devModeRepository: DiagnosticDevModeRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Volatile
    private var isConsentGranted: Boolean = false
    @Volatile
    private var lastStructuralSnapshot: String = "none"
    private var consentObserverJob: Job? = null
    private var devModeObserverJob: Job? = null
    private var lastStructuralLogTimeMs: Long = 0L

    internal var isDebuggableForTest: Boolean? = null
    internal var rootAcquisitionCountForTest: Int = 0

    private fun isDebuggableBuild(): Boolean {
        isDebuggableForTest?.let { return it }
        return try {
            (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        } catch (_: Exception) {
            false
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        try {
            PrivacySafeLogger.configureDebugLogging(isDebuggableBuild())
            accessibilityStateRepository.updateConnectionState(true)

            // Attach service context to overlay manager for WindowManager access
            (overlayManager as? AccessibilityOverlayManager)?.attachService(this)

            devModeObserverJob?.cancel()
            devModeObserverJob = applicationScope.launch {
                devModeRepository.isDevModeEnabled.collect { enabled ->
                    ringBuffer.setDiagnosticsEnabled(enabled)
                    if (!enabled) {
                        lastStructuralSnapshot = "none"
                        ringBuffer.clear()
                    }
                }
            }

            // Observe affirmative consent reactively so revoking consent in Privacy Center
            // immediately pauses event processing and hides overlays even if the OS switch remains on
            consentObserverJob?.cancel()
            consentObserverJob = applicationScope.launch {
                consentRepository.observeConsentState().collect { granted ->
                    val wasGranted = isConsentGranted
                    isConsentGranted = granted
                    if (!granted) {
                        lastStructuralSnapshot = "none"
                        ringBuffer.clear()
                        overlayCoordinator.stop()
                        overlayManager.hideAll()
                        detectionPipeline.resetAll()
                        PrivacySafeLogger.logLifecycle("Consent revoked: monitoring paused and overlays cleared")
                    } else {
                        overlayCoordinator.start()
                        if (!wasGranted) {
                            captureInitialBaselineSafely()
                        }
                    }
                }
            }

            PrivacySafeLogger.logLifecycle("Service connected and baseline observer started")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on connect: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
    }

    private fun captureInitialBaselineSafely() {
        try {
            val root = resolveRootForEvent(null) ?: return
            val packageName = root.packageName?.toString() ?: return
            val app = ShortVideoApp.fromPackageName(packageName) ?: return
            val evidence = ShortLivedNodeProcessor.extractStructure(root)
            detectionPipeline.establishBaseline(app, evidence)
        } catch (_: Exception) {
            // Safe no-op if active window unavailable during connect
        }
    }

    /**
     * Resolves the active [AccessibilityNodeInfo] root for [eventPackage], preferring a matching
     * [AccessibilityWindowInfo.TYPE_APPLICATION] window when [rootInActiveWindow] belongs to another
     * package (such as an overlay, dialog, or IME), and falling back safely to [eventSource].
     */
    private fun resolveRootForEvent(
        eventPackage: String?,
        eventSource: AccessibilityNodeInfo? = null
    ): AccessibilityNodeInfo? {
        rootAcquisitionCountForTest++
        val active = try {
            rootInActiveWindow
        } catch (_: Exception) {
            null
        }
        val activePkg = active?.packageName?.toString()
        if (active != null && (eventPackage == null || activePkg == eventPackage)) {
            return active
        }

        if (eventPackage != null) {
            val matchingWindowRoot = try {
                windows?.firstOrNull { win ->
                    win.type == AccessibilityWindowInfo.TYPE_APPLICATION &&
                        win.root?.packageName?.toString() == eventPackage
                }?.root ?: windows?.firstOrNull { win ->
                    win.root?.packageName?.toString() == eventPackage
                }?.root
            } catch (_: Exception) {
                null
            }
            if (matchingWindowRoot != null) {
                return matchingWindowRoot
            }
        }

        return active ?: eventSource
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        handleAccessibilityEvent(event)
    }

    internal fun setConsentGrantedForTest(granted: Boolean) {
        isConsentGranted = granted
    }

    internal fun handleAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val devMode = ringBuffer.isDiagnosticsEnabled()
        val eventPackage = try {
            event.packageName?.toString()
        } catch (_: Exception) {
            null
        }
        val targetApp = eventPackage?.let { ShortVideoApp.fromPackageName(it) }

        if (!isConsentGranted) {
            if (devMode) {
                ringBuffer.recordAccessibilityEvent(
                    eventType = event.eventType,
                    isTargetPackage = targetApp != null,
                    rootObtained = false
                )
                ringBuffer.recordZeroConfidenceReason("Accessibility consent not granted")
            }
            return
        }

        // Strict least-privilege boundary (SEC-06): exit BEFORE touching rootInActiveWindow, windows,
        // or event.source whenever the foreground package is not a configured short-video target.
        if (eventPackage == null || targetApp == null) {
            if (eventPackage != null) {
                overlayCoordinator.onAppExited()
            }
            if (devMode) {
                ringBuffer.recordAccessibilityEvent(
                    eventType = event.eventType,
                    isTargetPackage = false,
                    rootObtained = false
                )
            }
            return
        }

        try {
            val eventSource = event.source
            val root = resolveRootForEvent(eventPackage, eventSource)
            val rootPackage = try {
                root?.packageName?.toString()
            } catch (_: Exception) {
                null
            }

            if (root != null && rootPackage != null && rootPackage != eventPackage) {
                if (devMode) {
                    ringBuffer.recordAccessibilityEvent(
                        eventType = event.eventType,
                        isTargetPackage = true,
                        rootObtained = false
                    )
                    ringBuffer.recordZeroConfidenceReason("Active window package mismatch ($rootPackage != $eventPackage)")
                }
                if (ShortVideoApp.fromPackageName(rootPackage) == null) {
                    overlayCoordinator.onAppExited()
                }
                return
            }

            if (devMode) {
                ringBuffer.recordAccessibilityEvent(
                    eventType = event.eventType,
                    isTargetPackage = true,
                    rootObtained = root != null
                )
            }

            val evidence = ShortLivedNodeProcessor.extractStructure(root)
            val nodesInspected = StructuralMatcher.countNodes(evidence)
            val structuralFields = StructuralMatcher.countStructuralFieldsPopulated(evidence)
            val scrollableNodes = StructuralMatcher.countScrollableNodes(evidence)

            if (devMode) {
                ringBuffer.recordExtractionMetrics(
                    nodesInspected = nodesInspected,
                    structuralFieldsPopulated = structuralFields,
                    scrollableNodesFound = scrollableNodes
                )

                val now = System.currentTimeMillis()
                if (isDebuggableBuild() && now - lastStructuralLogTimeMs >= 300L) {
                    lastStructuralLogTimeMs = now
                    val deepProbe = ShortLivedNodeProcessor.probeDeepStructure(root)
                    val summary = "pkg=$eventPackage type=${event.eventType} rootNull=${root == null} rootPkg=${root?.packageName} nodes=$nodesInspected fields=$structuralFields scroll=$scrollableNodes deepTotal=${deepProbe.totalNodes} maxDepth=${deepProbe.maxDepthSeen} scrollSigs=${deepProbe.scrollableSignatures}"
                    lastStructuralSnapshot = "$summary | visIds=${deepProbe.viewIdsByDepth.filter { it.contains("[vis=true]") }.take(45)}"
                    PrivacySafeLogger.logStructuralTrace("PROBE", summary)
                }
            }

            if (root == null && devMode) {
                ringBuffer.recordZeroConfidenceReason("Root window and event source were null")
            }

            eventRouter.onAccessibilityEvent(event, evidence)
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Error dispatching accessibility event: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
    }

    override fun dump(fd: FileDescriptor?, writer: PrintWriter?, args: Array<out String>?) {
        super.dump(fd, writer, args)
        writeDiagnosticsDump(writer)
    }

    internal fun writeDiagnosticsDump(writer: PrintWriter?) {
        if (writer == null || !isDebuggableBuild()) return
        val counters = ringBuffer.counters.value
        writer.println("=== ScrollGuard AccessibilityService Diagnostics (Zero-PII) ===")
        writer.println("consentGranted=$isConsentGranted devMode=${ringBuffer.isDiagnosticsEnabled()}")
        writer.println("eventsReceived=${counters.accessibilityEventsReceived} targetPkgEvents=${counters.targetPackageEventsReceived} eventTypes=${counters.eventTypesReceived}")
        writer.println("rootsObtained=${counters.rootNodesObtained} rootsNull=${counters.rootNullCount} nodesInspected=${counters.nodesInspected} fieldsPopulated=${counters.structuralFieldsPopulated}")
        writer.println("resMatched=${counters.resourceIdsMatched} classMatched=${counters.classNamesMatched} scrollables=${counters.scrollableNodesFound}")
        writer.println("evaluations=${counters.detectorEvaluations} confirmed=${counters.confirmedCount} unknown=${counters.unknownCount} ignored=${counters.ignoredCount} evaluating=${counters.evaluatingCount}")
        writer.println("lastZeroConfidenceReason=${counters.lastZeroConfidenceReason} zeroReasons=${counters.zeroConfidenceReasons}")
        writer.println("lastStructuralSnapshot=$lastStructuralSnapshot")
        writer.println("--- Recent Ring Buffer Events (latest 10) ---")
        ringBuffer.getEvents().takeLast(10).forEach { e ->
            writer.println("  app=${e.app} type=${e.eventType} state=${e.state} conf=${(e.confidenceScore * 100).toInt()}% outcome=${e.outcome} reason=${e.reasonCode} nodes=${e.nodesInspected} fields=${e.structuralFieldsPopulated} res=${e.resourceIdsMatched} cls=${e.classNamesMatched} scroll=${e.scrollableNodesFound} id=${e.matchedContainerId}")
        }
    }

    override fun onInterrupt() {
        try {
            consentObserverJob?.cancel()
            consentObserverJob = null
            devModeObserverJob?.cancel()
            devModeObserverJob = null
            overlayCoordinator.stop()
            overlayManager.hideAll()
            (overlayManager as? AccessibilityOverlayManager)?.detachService()
            detectionPipeline.resetAll()
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service interrupted")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on interrupt: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
    }

    override fun onDestroy() {
        try {
            consentObserverJob?.cancel()
            consentObserverJob = null
            devModeObserverJob?.cancel()
            devModeObserverJob = null
            overlayCoordinator.stop()
            overlayManager.hideAll()
            (overlayManager as? AccessibilityOverlayManager)?.detachService()
            detectionPipeline.resetAll()
            accessibilityStateRepository.updateConnectionState(false)
            PrivacySafeLogger.logLifecycle("Service destroyed")
        } catch (e: Exception) {
            PrivacySafeLogger.logDiagnostic("Failed on destroy: ${PrivacySafeLogger.safeExceptionTag(e)}")
        }
        super.onDestroy()
    }
}
