---
phase: 4
plan: 1
wave: 1
depends_on: []
files_modified:
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceState.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/ConsentRepository.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/AccessibilityStateRepository.kt
  - core/domain/src/main/kotlin/com/scrollguard/core/domain/accessibility/ShortVideoEventConsumer.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/repository/ConsentRepositoryImpl.kt
  - core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
  - app/src/main/res/xml/accessibility_service_config.xml
  - app/src/main/res/values/strings.xml
  - app/src/main/AndroidManifest.xml
  - core/domain/src/test/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceStateTest.kt
  - core/data/src/test/kotlin/com/scrollguard/core/data/repository/ConsentRepositoryImplTest.kt
autonomous: true
user_setup: []

must_haves:
  truths:
    - "AccessibilityServiceState defines immutable representations for ConsentPending, DisabledInSettings, Connected, and Disconnected"
    - "ConsentRepository manages persistent affirmative consent and disclosure timestamps in DataStore Preferences"
    - "accessibility_service_config.xml declares strict packageNames, minimal eventTypes, isAccessibilityTool=false, canPerformGestures=false, and canRetrieveWindowContent=true strictly for structural UI inspection"
    - "AndroidManifest.xml registers ScrollGuardAccessibilityService with exported=true, protected by android.permission.BIND_ACCESSIBILITY_SERVICE and the standard intent filter"
    - "Unit tests for state models and consent persistence pass cleanly on host JVM"
  artifacts:
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceState.kt exists"
    - "core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/ConsentRepository.kt exists"
    - "app/src/main/res/xml/accessibility_service_config.xml exists"
    - "core/data/src/main/kotlin/com/scrollguard/core/data/repository/ConsentRepositoryImpl.kt exists"
---

# Plan 4.1: Domain Contracts, Consent Persistence & Service Configuration (Wave 1)

<objective>
Establish the foundational domain models and repository contracts for accessibility service state and user consent, implement DataStore persistence for affirmative consent, define the future detector consumer contract, author the least-privilege `accessibility_service_config.xml`, and register `ScrollGuardAccessibilityService` in `AndroidManifest.xml` with `exported="true"` protected by `BIND_ACCESSIBILITY_SERVICE`.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/4/RESEARCH.md
- core/domain/src/main/kotlin/com/scrollguard/core/domain/model/ShortVideoApp.kt
- core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
</context>

<tasks>

<task type="auto">
  <name>Define Domain State Models, Repositories & Consumer Contract</name>
  <files>
    core/domain/src/main/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceState.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/ConsentRepository.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/repository/AccessibilityStateRepository.kt
    core/domain/src/main/kotlin/com/scrollguard/core/domain/accessibility/ShortVideoEventConsumer.kt
    core/domain/src/test/kotlin/com/scrollguard/core/domain/model/AccessibilityServiceStateTest.kt
  </files>
  <action>
    1. Implement `AccessibilityServiceState`:
       - Sealed class with states:
         - `ConsentPending`: User has not yet granted affirmative disclosure consent.
         - `DisabledInSettings`: Consent is granted, but service is toggled OFF in Android Accessibility Settings.
         - `Connected`: Service is enabled and actively running in the background.
         - `Disconnected`: Service was interrupted, crashed, or unbound.
    2. Implement `ConsentRepository`:
       - `observeConsentState(): Flow<Boolean>`
       - `suspend fun isConsentGranted(): Boolean`
       - `suspend fun grantConsent(timestamp: Long)`
       - `suspend fun revokeConsent()`
    3. Implement `AccessibilityStateRepository`:
       - `observeServiceState(): Flow<AccessibilityServiceState>`
       - `suspend fun getServiceState(): AccessibilityServiceState`
       - `fun updateConnectionState(isConnected: Boolean)`
    4. Implement `ShortVideoEventConsumer`:
       - Decoupled interface defining `onShortVideoEvent(app: ShortVideoApp, eventType: Int, timestamp: Long)`.
       - Decouples event routing from future Phase 5 detectors and Phase 6 presentation.
    5. Implement `AccessibilityServiceStateTest` validating state transitions.
  </action>
  <verify>
    .\gradlew.bat :core:domain:test
  </verify>
  <done>
    Domain contracts and state models are defined and unit tests pass.
  </done>
</task>

<task type="auto">
  <name>Implement Consent Persistence in DataStore & Repository</name>
  <files>
    core/data/src/main/kotlin/com/scrollguard/core/data/datastore/ScrollGuardPreferencesDataSource.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/repository/ConsentRepositoryImpl.kt
    core/data/src/main/kotlin/com/scrollguard/core/data/di/DataModule.kt
    core/data/src/test/kotlin/com/scrollguard/core/data/repository/ConsentRepositoryImplTest.kt
  </files>
  <action>
    1. Update `ScrollGuardPreferencesDataSource`:
       - Add preference keys: `KEY_ACCESSIBILITY_CONSENT_GRANTED = booleanPreferencesKey("accessibility_consent_granted")` and `KEY_ACCESSIBILITY_CONSENT_TIMESTAMP = longPreferencesKey("accessibility_consent_timestamp")`.
       - Add reactive flow `consentGrantedFlow: Flow<Boolean>`.
       - Add helper methods `setConsentGranted(granted: Boolean, timestamp: Long)` and `isConsentGranted(): Boolean`.
    2. Implement `ConsentRepositoryImpl`:
       - Implements `ConsentRepository` backed by `ScrollGuardPreferencesDataSource`.
    3. Update `DataModule` in `:core:data`:
       - Bind `ConsentRepositoryImpl` to `ConsentRepository`.
    4. Implement `ConsentRepositoryImplTest` using `InMemoryDataStore` to verify consent grant and revoke persistence.
  </action>
  <verify>
    .\gradlew.bat :core:data:testDebugUnitTest --tests "*ConsentRepositoryImplTest*"
  </verify>
  <done>
    Affirmative consent persistence is implemented and verified.
  </done>
</task>

<task type="auto">
  <name>Author Accessibility Configuration XML, Strings & Manifest Registration</name>
  <files>
    app/src/main/res/xml/accessibility_service_config.xml
    app/src/main/res/values/strings.xml
    app/src/main/AndroidManifest.xml
  </files>
  <action>
    1. Create `app/src/main/res/xml/accessibility_service_config.xml`:
       - Strict package filtering: `com.instagram.android,com.google.android.youtube,com.facebook.katana`.
       - Minimal event types: `typeWindowContentChanged|typeWindowStateChanged`.
       - Feedback type: `feedbackGeneric`.
       - Notification timeout: `100` ms.
       - Flags: `flagReportViewIds|flagRetrieveInteractiveWindows`.
       - `canRetrieveWindowContent="true"`: Enabled strictly for structural UI inspection of container signatures.
       - Explicitly set `canPerformGestures="false"`.
       - Explicitly set `canTakeScreenshot="false"`.
       - Explicitly set `canRequestFilterKeyEvents="false"`.
       - Explicitly set `isAccessibilityTool="false"` (Google Play requirement for digital wellbeing apps).
    2. Add service strings in `app/src/main/res/values/strings.xml`:
       - `accessibility_service_label`: "ScrollGuard Reel & Short Detector"
       - `accessibility_service_description`: Clear user-facing explanation of why the service is needed, what packages are monitored, that no text/video/messages are inspected, and that all data remains 100% on-device.
    3. Update `app/src/main/AndroidManifest.xml`:
       - Register `com.scrollguard.android.accessibility.ScrollGuardAccessibilityService`:
         - `android:name=".accessibility.ScrollGuardAccessibilityService"`
         - `android:exported="true"` (MANDATORY so the Android system server AccessibilityManagerService can bind to it)
         - `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"` (MANDATORY signature permission ensuring ONLY the Android OS can bind to the exported service)
         - `<intent-filter><action android:name="android.accessibilityservice.AccessibilityService" /></intent-filter>`
         - `<meta-data android:name="android.accessibilityservice" android:resource="@xml/accessibility_service_config" />`
       - Ensure `android.permission.INTERNET` remains completely absent.
  </action>
  <verify>
    .\gradlew.bat :app:processDebugMainManifest
  </verify>
  <done>
    Accessibility configuration XML and manifest declaration compile and merge cleanly with exported="true" and BIND_ACCESSIBILITY_SERVICE.
  </done>
</task>

</tasks>

<must_haves>
After all tasks complete, verify:
- [ ] `AccessibilityServiceState` represents all four lifecycle states accurately.
- [ ] `ConsentRepository` persists consent in DataStore Preferences without disk errors.
- [ ] `accessibility_service_config.xml` strictly targets the 3 supported packages with `isAccessibilityTool="false"`, `canPerformGestures="false"`, and `canRetrieveWindowContent="true"`.
- [ ] Merged manifest registers `ScrollGuardAccessibilityService` with `exported="true"`, protected by `android.permission.BIND_ACCESSIBILITY_SERVICE`, with ZERO internet permission.
</must_haves>

<success_criteria>
- [ ] Pure JVM and Robolectric tests for consent and domain models pass.
- [ ] Manifest and XML configurations validate cleanly.
</success_criteria>
