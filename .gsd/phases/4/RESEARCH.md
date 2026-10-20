# Phase 4: AccessibilityService Foundation — Research, Architecture & Google Play Feasibility Gate

---

## 1. Google Play Policy Feasibility Review & Risk Assessment

### 1.1 Purpose & Narrow Scope of AccessibilityService in ScrollGuard
ScrollGuard is an on-device digital wellbeing application engineered to help smartphone users regulate short-form video consumption (specifically algorithmic feeds in Instagram Reels, YouTube Shorts, and Facebook Reels). 

The `AccessibilityService` is employed for one strictly delimited technical capability:
- **Detecting when the active foreground screen enters and transitions within short-form video container surfaces** in three specific third-party applications (`com.instagram.android`, `com.google.android.youtube`, and `com.facebook.katana`).
- The service does **not** automate user inputs, does **not** bypass security controls, does **not** capture audio/video, does **not** monitor private communications, and does **not** transmit any telemetry off the device.

---

### 1.2 Evaluation of Less Sensitive Alternatives (Why They Fall Short)

Google Play policy mandates that developers evaluate all less sensitive Android APIs before requesting AccessibilityService privileges. The following technical alternatives were evaluated in detail:

| Alternative API | Mechanism | Technical Feasibility for Short-Video Detection | Reason for Rejection |
|---|---|---|---|
| **`UsageStatsManager`** (`PACKAGE_USAGE_STATS`) | Provides aggregated foreground app timestamps and total duration at the package level. | **Completely Inadequate** | `UsageStatsManager` only indicates that Instagram or YouTube is open. It has **zero visibility into internal navigation**. It cannot distinguish between answering direct messages, viewing educational long-form videos, browsing static photos, and mindless algorithmic short-video scrolling. Using `UsageStatsManager` would force a blunt, full-app lockout, destroying legitimate communication utility. |
| **`MediaProjection` / Screen Capture** | Captures real-time screen display buffers for visual analysis. | **Rejected (Drastically More Invasive)** | Captures all visible pixels, including private messages, credentials, photos, and personal information. Requires continuous GPU/CPU rendering, creating massive battery drain and heat. Prohibited for background screen monitoring under Google Play policies. |
| **Local VPN / Packet Inspection** | Establishes a local `VpnService` TUN interface to monitor network traffic. | **Technically Impossible & Invasive** | Modern social media apps implement end-to-end TLS encryption and strict certificate pinning, preventing inspection of stream metadata without malicious root cert injection. Furthermore, local VPN processing introduces high latency, battery drain, and triggers user suspicion. |
| **`NotificationListenerService`** | Reads incoming system notifications and media session status. | **Completely Inadequate** | Short-form videos play directly inside in-app viewports and do not post individual per-reel playback notifications or media metadata to the OS. |
| **`AppOps` / Activity Tracking** | Detects top-level Activity component name changes. | **Inadequate** | Major social platforms host reels, feeds, messaging, and search within a single root Activity (e.g., `InstagramMainActivity`, `WatchWhileActivity`), relying on internal Fragments and dynamic Jetpack Compose/custom view hierarchies that do not trigger Activity lifecycle events. |

**Conclusion:** A narrowly scoped `AccessibilityService` configured with strict package-filtering and zero text inspection is the **only viable, least-invasive mechanism** capable of identifying sub-app short-video transitions without intercepting user communications or imposing full-app lockouts.

---

### 1.3 Data Access & Processing Boundary (What is Processed vs. Excluded)

ScrollGuard implements a zero-trust, structural-only inspection boundary:

#### What is Processed:
- Window and layout hierarchy structure (view class names and container resource IDs) solely to identify whether the active screen matches a short-video player container signature.
- Window transition events (`TYPE_WINDOW_CONTENT_CHANGED`, `TYPE_WINDOW_STATE_CHANGED`) emitted exclusively by the 3 target package names.
- Timestamps of confirmed item transitions to calculate local usage statistics.

#### What is Strictly Excluded (Zero Access / Zero Collection):
- **NO Text Content:** Text, subtitles, captions, and comments are never read, buffered, or stored.
- **NO Creator / Channel Data:** Account handles, channel names, usernames, and avatar imagery are never accessed.
- **NO URLs or Media Identifiers:** Video URLs, media identifiers, post links, or audio fingerprints are never accessed.
- **NO Personal Messages:** Direct messages, chat lists, private communications, and notifications are completely ignored (events outside short-video containers are dropped immediately).
- **NO Keystrokes or Input Fields:** Password fields, search inputs, and text editing views are never monitored or requested.
- **NO Audio / Video / Screenshots:** No pixel capturing, screen recording, or microphone access is ever requested.
- **NO Data Egress:** The application contains zero network permissions (`android.permission.INTERNET` is completely absent from `AndroidManifest.xml`).

---

### 1.4 Play Console Declaration & Disclosure Requirements

To satisfy Google Play's Accessibility API Policy and User Data Policy:

1. **`isAccessibilityTool` Attribute:**
   - Must be configured as **`android:isAccessibilityTool="false"`** in `accessibility_service_config.xml`.
   - *Rationale:* Under Google Play policy, `isAccessibilityTool=true` is legally reserved **only** for apps whose primary design and target audience are individuals with disabilities. Digital wellbeing and screen time tools that set `isAccessibilityTool=true` face immediate rejection and account suspension.
2. **Prominent In-App Disclosure (Prior to Permission Grant):**
   - The disclosure must be presented full-screen within the app **before** navigating the user to Android Accessibility Settings.
   - It cannot be buried in a Privacy Policy or Terms of Service.
   - It must explicitly specify:
     * That the app uses the AccessibilityService API.
     * What specific feature requires it (identifying when Instagram Reels, YouTube Shorts, or Facebook Reels are playing).
     * What data is processed (only view container layout signatures).
     * What data is NOT processed (no personal text, messages, passwords, or videos).
     * That no data is collected, stored remotely, or transmitted.
     * An affirmative action button (e.g., "Agree & Enable") with an option to decline.
3. **Play Console Accessibility Declaration Form:**
   - Category selected: *App functionality / Digital Wellbeing*.
   - Disclosure URL and exact in-app disclosure copy submitted.
   - Live demonstration video uploaded showing the in-app disclosure, affirmative user consent, system settings enablement, and subsequent digital wellbeing operation.
4. **Data Safety Section:**
   - Accurately declared as: *"No data collected"*, *"No data shared with third parties"*, and *"All processing occurs locally on device"*.

---

### 1.5 Policy Risks of Third-Party Content Blocking & Compliant Fallbacks

#### The Core Policy Risk:
Under Google Play's *Device and Network Abuse* and *Unwanted Software* policies:
- *"Apps must not interfere with, disrupt, damage, or provide unauthorized access to other apps or services."*
- *"Apps must not prevent users from navigating away from an app or trap the user."*
- Automatically rendering an un-dismissible, full-screen overlay over a third-party app (Instagram/YouTube) can trigger policy flags if the reviewer deems it "interface hijacking" or "interfering with normal operation of third-party software."

#### Risk Mitigation & Architectural Fallback Strategy:

```
                    ┌────────────────────────────────────────────────────────┐
                    │               Detection & Quota Exceeded               │
                    └───────────────────────────┬────────────────────────────┘
                                                │
                                    Is Hard Overlay Permitted?
                                                │
                        ┌───────────────────────┴───────────────────────┐
                        │ YES                                           │ NO (Policy Fallback)
                        ▼                                               ▼
       ┌─────────────────────────────────┐             ┌─────────────────────────────────┐
       │ Primary: Context-Aware Overlay  │             │ Compliant Fallback Strategies   │
       │                                 │             │                                 │
       │ • Covers ONLY reel viewport     │             │ A: Soft Intervention Banner     │
       │ • System back/home unobstructed │             │    • Non-blocking floating pill │
       │ • Explicit "Back to Feed" intent│             │    • Top nudge: "Limit reached" │
       │ • Immediate dismiss on nav away │             │    • Haptic & system alert      │
       └─────────────────────────────────┘             │                                 │
                                                       │ B: Home Launcher Redirect       │
                                                       │    • Explicit Home Intent       │
                                                       │    • Zero overlay over 3rd party│
                                                       └─────────────────────────────────┘
```

1. **Primary Compliant Design (Non-Trapping Context-Aware Overlay):**
   - Anchored via `TYPE_ACCESSIBILITY_OVERLAY` strictly over the video viewport.
   - Never blocks system navigation gestures, notification shade, or Android home bar.
   - Includes an explicit, prominent user action: *"Back to Feed"* / *"Exit Reels"*.
   - When the user taps the action or uses the system back gesture to leave the reel container, the overlay is dismissed within 16ms.
2. **Compliant Fallback A (Soft Intervention Nudge):**
   - If Play reviewers reject hard viewport blocking, the system shifts to a non-obstructive floating status badge and top warning banner (*"Daily limit reached — Time for a break"*), paired with haptic feedback and an Android system notification, without intercepting touch events.
3. **Compliant Fallback B (Home Launcher Redirect):**
   - When a limit is breached on a short-video surface, the app fires an explicit `Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)` intent, gracefully escorting the user back to their Android home screen rather than drawing over the third-party window.
4. **Architectural Decoupling Requirement:**
   - In Phase 4, the service foundation and event router must **never** be tightly coupled to an overlay window manager. The service routes events to an abstract consumer. This ensures switching between the primary overlay, soft nudge banner, or home redirect in Phase 6 requires zero alterations to the accessibility foundation.

---

## 2. Technical Architecture & Module Structure

Phase 4 establishes the accessibility infrastructure inside `:app` (or `:core:accessibility`), interfacing cleanly with the completed `:core:domain` and `:core:data` layers.

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                                    :app                                      │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │                    com.scrollguard.android.accessibility               │  │
│  │                                                                        │  │
│  │  ┌──────────────────────────────────┐  ┌────────────────────────────┐  │  │
│  │  │ ScrollGuardAccessibilityService  │  │  AccessibilityEventRouter  │  │  │
│  │  │ (Lifecycle, Bindings, ServiceInfo)│  │ (Strict Package Filter)    │  │  │
│  │  └────────────────┬─────────────────┘  └─────────────┬──────────────┘  │  │
│  │                   │                                  │                 │  │
│  │                   ▼                                  ▼                 │  │
│  │  ┌──────────────────────────────────┐  ┌────────────────────────────┐  │  │
│  │  │    AccessibilityNodeRecycler     │  │     PrivacySafeLogger      │  │  │
│  │  │    (Native Memory Safety Guard)  │  │ (Zero Raw Content Logging) │  │  │
│  │  └──────────────────────────────────┘  └────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────────────────────┘  │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────────┐  │
│  │                       com.scrollguard.android.ui                       │  │
│  │                                                                        │  │
│  │  ┌──────────────────────────────────┐  ┌────────────────────────────┐  │  │
│  │  │    ProminentDisclosureScreen     │  │   ServiceStatusComponent   │  │  │
│  │  │  (Affirmative Consent UI)        │  │ (Live Status & Settings Nav│  │  │
│  │  └──────────────────────────────────┘  └────────────────────────────┘  │  │
│  └────────────────────────────────────────────────────────────────────────┘  │
└───────────────────────┬───────────────────────────────┬──────────────────────┘
                        │                               │
                        ▼                               ▼
       ┌────────────────────────────────┐     ┌────────────────────────────────┐
       │          :core:domain          │     │           :core:data           │
       │                                │     │                                │
       │ • AccessibilityServiceState    │     │ • ConsentRepositoryImpl        │
       │ • AccessibilityStateRepository │     │ • AccessibilityStateRepoImpl   │
       │ • ConsentRepository            │     │ • DataStore Preferences        │
       │ • ShortVideoEventConsumer      │     │   (Consent flag, timestamp)    │
       └────────────────────────────────┘     └────────────────────────────────┘
```

---

## 3. Service Configuration & Manifest Specifications

### 3.1 `accessibility_service_config.xml`
Location: `app/src/main/res/xml/accessibility_service_config.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:description="@string/accessibility_service_description"
    android:packageNames="com.instagram.android,com.google.android.youtube,com.facebook.katana"
    android:accessibilityEventTypes="typeWindowContentChanged|typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:notificationTimeout="100"
    android:accessibilityFlags="flagReportViewIds|flagRetrieveInteractiveWindows"
    android:canRetrieveWindowContent="true"
    android:canPerformGestures="false"
    android:canTakeScreenshot="false"
    android:canRequestFilterKeyEvents="false"
    android:isAccessibilityTool="false" />
```

#### Key Attribute Rationale:
- `android:packageNames`: The Android OS discards accessibility events from all packages outside Instagram, YouTube, and Facebook before they reach ScrollGuard's process.
- `android:accessibilityEventTypes`: Limited strictly to `typeWindowContentChanged` and `typeWindowStateChanged`. `typeAllMask` is strictly prohibited.
- `android:notificationTimeout="100"`: Batches rapid window content mutations at 100ms intervals, mitigating UI thread jitter.
- `android:canPerformGestures="false"`: Ensures the service cannot inject touch events or automated back-presses.
- `android:canTakeScreenshot="false"`: Confirms no screenshot capability is requested.
- `android:isAccessibilityTool="false"`: Mandated by Google Play policy for digital wellbeing tools.

---

### 3.2 Manifest Declaration
Location: `app/src/main/AndroidManifest.xml`

```xml
<service
    android:name=".accessibility.ScrollGuardAccessibilityService"
    android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"
    android:exported="false"
    android:label="@string/accessibility_service_label">
    <intent-filter>
        <action android:name="android.accessibilityservice.AccessibilityService" />
    </intent-filter>
    <meta-data
        android:name="android.accessibilityservice"
        android:resource="@xml/accessibility_service_config" />
</service>
```

---

## 4. Consent & Service State Lifecycle

### 4.1 State Machine
The accessibility service state is represented as a formal sealed class in `:core:domain`:

```kotlin
sealed class AccessibilityServiceState {
    object ConsentPending : AccessibilityServiceState()
    object DisabledInSettings : AccessibilityServiceState()
    object Connected : AccessibilityServiceState()
    object Disconnected : AccessibilityServiceState()
}
```

### 4.2 Lifecycle Guarantees
1. **Never Enable Before Consent:** The application will **never** invoke `Settings.ACTION_ACCESSIBILITY_SETTINGS` until the user has clicked "Agree & Enable" on the Prominent Disclosure Screen, recording `isConsentGranted = true` in DataStore.
2. **Graceful Degradation:** If the user revokes consent or turns off the service in Android Settings:
   - `AccessibilityStateRepository` immediately updates to `DisabledInSettings`.
   - The app UI updates its status indicators gracefully.
   - No crash, no background retry loop, and no aggressive nag dialogs.
3. **Native Memory Safety:** `AccessibilityNodeInfo` instances are recycled immediately via `AccessibilityNodeRecycler.useNode { ... }` or `node.recycle()`. Native node handles are never retained in static or long-lived collections.

---

## 5. Testing Strategy & Tiered Execution

| Test Category | Target Component | Execution Environment | Verifications |
|---|---|---|---|
| **Unit Tests (Router)** | `AccessibilityEventRouterTest` | Host JVM / Robolectric | - Dispatches Instagram, YouTube, Facebook events.<br>- Rejects arbitrary third-party packages.<br>- Discards null, stale, or malformed events.<br>- Throttles duplicate rapid window events. |
| **Unit Tests (Consent & State)** | `ConsentRepositoryTest`, `AccessibilityStateRepositoryTest` | Host JVM / Robolectric | - Consent persistence and retrieval via in-memory DataStore.<br>- State mapping when service connects/disconnects.<br>- Service enabled check via `AccessibilityManager`. |
| **Privacy & Sanitization** | `PrivacySafeLoggerTest` | Host JVM | - Asserts logs contain only package name and event type.<br>- Asserts raw text, titles, URLs, and captions are stripped. |
| **Node Memory Safety** | `AccessibilityNodeRecyclerTest` | Host JVM / Robolectric | - Asserts all traversed `AccessibilityNodeInfo` objects are recycled.<br>- Zero memory leaks across simulated rapid event cycles. |
| **Integration & Build** | Full Project Build | Host JVM / Gradle | - `testDebugUnitTest` passes across all modules.<br>- `assembleDebug` builds valid debug APK.<br>- `lintDebug` passes with 0 errors.<br>- `verify-android-env.ps1` verifies ZERO INTERNET and valid service manifest declarations. |
| **Manual / On-Device (Documented)** | Service Binding & Settings Intent | Real Device / AVD | - Tapping "Enable" on Disclosure Screen opens Accessibility Settings.<br>- System Settings displays correct label and description.<br>- Toggling switch connects `ScrollGuardAccessibilityService`. |

---

## 6. Wave Breakdown & Plan Decompositions

Phase 4 is structured into **4 sequential waves**:

1. **Wave 1 — Plan 4.1: Domain Contracts, Consent Persistence & Service Configuration**
   - Policy review documentation in repository.
   - Define `AccessibilityServiceState`, `AccessibilityStateRepository`, and `ConsentRepository` in `:core:domain`.
   - Implement `ConsentRepositoryImpl` and DataStore keys in `:core:data`.
   - Author `accessibility_service_config.xml` and manifest service declaration.
2. **Wave 2 — Plan 4.2: Service Lifecycle, Package Router & Node Memory Safety Guard**
   - Implement `ScrollGuardAccessibilityService` with Hilt injection.
   - Implement `AccessibilityEventRouter` with package filtering and `ShortVideoEventConsumer` interface.
   - Implement `AccessibilityNodeRecycler` and `PrivacySafeLogger`.
3. **Wave 3 — Plan 4.3: Prominent Disclosure Screen, Affirmative Consent & Service Status UI**
   - Implement `ProminentDisclosureScreen` adhering to Google Play disclosure policy.
   - Implement `ServiceStatusCard` with live state observer and settings intent launcher.
   - Wire disclosure into navigation graph.
4. **Wave 4 — Plan 4.4: Concurrency, Routing, Privacy Tests & Full Verification**
   - Implement comprehensive Robolectric unit test suites.
   - Run `testDebugUnitTest`, `assembleDebug`, and `lintDebug`.
   - Audit merged manifest and update `scripts/verify-android-env.ps1`.
