---
phase: 5
plan: 1
wave: 1
depends_on: []
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/NodeStructureEvidence.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectionConfidence.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectionResult.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectorState.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectorHealth.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DiagnosticDetectorEvent.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/detector/ShortVideoDetector.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/DiagnosticDevModeRepository.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/DiagnosticDevModeRepositoryImpl.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/model/DetectionConfidenceTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBufferTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/DiagnosticDevModeRepositoryImplTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "NodeStructureEvidence is defined in core/domain with zero Android framework dependencies"
    - "DetectionConfidence models numerical confidence scores between 0.0 and 1.0 with threshold evaluation against CONFIDENCE_THRESHOLD (0.75)"
    - "DetectionResult models Confirmed, Evaluating, and Ignored outcomes"
    - "ShortVideoDetector interface provides the contract for platform-specific state machines evaluating NodeStructureEvidence"
    - "DiagnosticDevModeRepository manages the persistent toggle for developer mode in DataStore Preferences"
    - "DiagnosticEventRingBuffer maintains an in-memory, thread-safe circular buffer of recent diagnostic events with strict zero-PII guarantees"
  artifacts:
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/NodeStructureEvidence.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/detector/ShortVideoDetector.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/repository/DiagnosticDevModeRepositoryImpl.kt exists"
---

# Plan 5.1: Core Detector Contracts, State Machine Engine & Developer Mode (Wave 1)

<objective>
Define pure domain abstractions for detection models, confidence evaluation, detector lifecycle states, and the `ShortVideoDetector` contract. Implement the privacy-safe `DiagnosticEventRingBuffer` and `DiagnosticDevModeRepository` for on-device calibration and developer diagnostics (REQ-07, REQ-17).
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/5/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
- app/src/main/kotlin/com/scrollguard/android/accessibility/ShortLivedNodeProcessor.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
</context>

<tasks>

<task type="auto">
  <name>Define Domain Detection Models & ShortVideoDetector Contract</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/NodeStructureEvidence.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectionConfidence.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectionResult.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectorState.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DetectorHealth.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/DiagnosticDetectorEvent.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/detector/ShortVideoDetector.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/DiagnosticDevModeRepository.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/model/DetectionConfidenceTest.kt
  </files>
  <action>
    1. Define pure domain `NodeStructureEvidence` (moving from `app` package into `:core:domain:model` so all modules can access structural representations without Android framework dependencies).
    2. Define `DetectionConfidence(val score: Float)` with validation `0.0f..1.0f`, `val isConfident: Boolean` (score >= 0.75f), and predefined constants (`ZERO`, `THRESHOLD = 0.75f`, `MAX = 1.0f`).
    3. Define `DetectionResult` sealed class:
       - `Confirmed(val app: ShortVideoApp, val eventId: String, val confidence: DetectionConfidence, val timestamp: Long)`
       - `Evaluating(val app: ShortVideoApp, val confidence: DetectionConfidence, val reason: String)`
       - `Ignored(val app: ShortVideoApp, val reason: String)`
    4. Define `DetectorState` sealed class: `Idle`, `InShortMode`, `CommentsOpen`, `DialogActive`.
    5. Define `DetectorHealth` enum: `Healthy`, `Degraded`, `Unavailable`.
    6. Define `DiagnosticDetectorEvent` containing metadata only (app, timestamp, eventType, state, confidenceScore, reasonCode, matchedContainerId). Explicitly ZERO user text/content.
    7. Define `ShortVideoDetector` interface with:
       - `val targetApp: ShortVideoApp`
       - `val currentState: DetectorState`
       - `fun onNodeHierarchyChanged(evidence: NodeStructureEvidence?, eventType: Int, timestamp: Long): DetectionResult`
       - `fun reset()`
    8. Define `DiagnosticDevModeRepository` interface (`isDevModeEnabled: Flow<Boolean>`, `setDevModeEnabled(enabled: Boolean)`).
    9. Write unit tests in `DetectionConfidenceTest` verifying threshold boundaries and clamping.
  </action>
  <verify>
    Run `.\gradlew.bat :core:domain:test` and verify that all domain unit tests pass.
  </verify>
  <done>
    Domain detection contracts, confidence evaluator, and state machine models are fully defined with clean JVM tests.
  </done>
</task>

<task type="auto">
  <name>Implement Diagnostic Dev Mode Repository & Privacy-Safe Ring Buffer</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/DiagnosticDevModeRepositoryImpl.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBuffer.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/diagnostic/DiagnosticEventRingBufferTest.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/DiagnosticDevModeRepositoryImplTest.kt
  </files>
  <action>
    1. Add `KEY_DIAGNOSTIC_DEV_MODE_ENABLED` boolean preference key and reactive `diagnosticDevModeEnabledFlow` to `ScrollGuardPreferencesDataSource`.
    2. Implement `DiagnosticDevModeRepositoryImpl` backed by `ScrollGuardPreferencesDataSource`.
    3. Bind `DiagnosticDevModeRepositoryImpl` to `DiagnosticDevModeRepository` in `DataModule`.
    4. Implement `DiagnosticEventRingBuffer(val capacity: Int = 50)`:
       - Thread-safe circular buffer (synchronized or `ReentrantLock`).
       - Method `record(event: DiagnosticDetectorEvent)`.
       - Method `getEvents(): List<DiagnosticDetectorEvent>`.
       - Method `clear()`.
       - Enforces strict zero-PII by taking strongly typed `DiagnosticDetectorEvent` instances.
    5. Write unit tests:
       - `DiagnosticEventRingBufferTest`: Tests capacity overflow, FIFO eviction, thread safety under concurrent writes.
       - `DiagnosticDevModeRepositoryImplTest`: Tests initial state, toggling, and preference observation.
  </action>
  <verify>
    Run `.\gradlew.bat :core:data:testDebugUnitTest` and verify all tests pass.
  </verify>
  <done>
    DataStore preference for developer mode and in-memory ring buffer are implemented, tested, and bound via Hilt.
  </done>
</task>

</tasks>
