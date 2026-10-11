---
phase: 2
researched_at: 2026-10-12
discovery_level: 2
---

# Phase 2 Research: Android Project Foundation

## Objective
Establish the technical architecture for ScrollGuard's multi-module Gradle project, incorporating AGP, Kotlin 2.x with the official Compose compiler plugin, Material 3, Hilt dependency injection, Navigation Compose, and integration of the existing `core:designsystem` module while enforcing the zero-INTERNET privacy policy.

## Discovery Level
**Level 2** — Standard Research on modern Android Gradle configurations, version catalog (`libs.versions.toml`), Android 16 (API 36) SDK targeting, Gradle wrapper setup, and local environment diagnostics.

---

## Key Decisions

### Decision 1: Version Catalog (`gradle/libs.versions.toml`) Architecture
**Question:** How should dependencies and plugin versions be managed across modules?
**Options Considered:**
1. *Groovy/Kotlin DSL buildSrc*: Traditional, triggers full rebuilds on any version change.
2. *Gradle Version Catalog (`libs.versions.toml`)*: Official modern standard. Type-safe, centralized, shared cleanly between `:app` and `:core:designsystem`.
**Decision:** Option 2 (`gradle/libs.versions.toml`).
**Versions Selected:**
- AGP: `8.8.2`
- Kotlin: `2.0.21` (with `org.jetbrains.kotlin.plugin.compose`)
- Compose BOM: `2024.12.01` (providing stable Material 3 1.3.1, Foundation, Animation)
- Hilt: `2.54`
- Navigation Compose: `2.8.5`
- Compile / Target SDK: `36` (Android 16); Min SDK: `26` (Android 8.0)
**Confidence:** High.

### Decision 2: Multi-Module Structure & Existing Code Preservation
**Question:** How to integrate Phase 1 code without breaking or moving existing files?
**Options Considered:**
1. *Single flat `:app` module*: Moves Phase 1 files into `:app`, violating modularity and mixing presentation with application orchestration.
2. *Multi-module architecture (`:app` and `:core:designsystem`)*: Configures `core/designsystem/build.gradle.kts` around the existing `core/designsystem/src/main/kotlin/...` directory. Phase 1 files remain exactly where they are.
**Decision:** Option 2. `:core:designsystem` contains all tokens, components, and previews; `:app` depends on `:core:designsystem`.
**Confidence:** High.

### Decision 3: Manifest Security & Zero Internet
**Question:** How to guarantee the offline boundary at the build and manifest level?
**Decision:**
- `AndroidManifest.xml` explicitly omits `<uses-permission android:name="android.permission.INTERNET" />`.
- `MainActivity` is the sole exported component (`android:exported="true"` with `MAIN` / `LAUNCHER` intent filter).
- ProGuard rules (`app/proguard-rules.pro`) strip logging in release builds and prevent reflection leaks.
**Confidence:** High.

### Decision 4: Environment Status & Build Diagnostics
**Question:** How should environment constraints (Java 24 installed, Android SDK not configured in PATH) be handled?
**Findings:**
- Java 24 is installed at `C:\Program Files\Java\jdk-24`.
- Android SDK is not currently present on standard paths (`ANDROID_HOME`, `ANDROID_SDK_ROOT`, `%LOCALAPPDATA%\Android\Sdk`).
- Gradle wrapper scripts (`gradlew`, `gradlew.bat`, `gradle-wrapper.properties`) must be configured with Gradle 8.11.1 / 8.12.
- A dedicated diagnostic script (`scripts/verify-android-env.ps1`) will audit the environment (JDK, SDK, wrapper, manifest) and guide the developer on pointing `sdk.dir` in `local.properties` without fabricating build results.
**Confidence:** High.

---

## Patterns to Follow
- **Kotlin DSL (`.gradle.kts`) everywhere:** Type-safe build configurations with compiler assistance.
- **Compose Compiler 2.0 Plugin:** Use `id("org.jetbrains.kotlin.plugin.compose")` (standard since Kotlin 2.0, replacing the legacy separate compose compiler extension).
- **Hilt Application Scaffolding:** `ScrollGuardApplication` annotated with `@HiltAndroidApp` and `MainActivity` annotated with `@AndroidEntryPoint`.

## Anti-Patterns to Avoid
- **Never add `INTERNET` permission:** Violates core project privacy guarantee.
- **Never modify existing Phase 1 files:** Keep all 19 Kotlin files in `core/designsystem` untouched unless genuine compilation fixes are required.
- **Never hardcode SDK paths in committed files:** Keep `local.properties` gitignored.

---

## Risks & Mitigations
- **Risk:** Java 24 incompatibility with older AGP versions.  
  *Mitigation:* Use AGP 8.8.x and Gradle 8.11.1+, which officially support modern Java versions, and configure Java 17 toolchain compatibility.
- **Risk:** Android SDK missing on developer machine.  
  *Mitigation:* Create `scripts/verify-android-env.ps1` to detect and report missing SDK components honestly, with instructions for setting `local.properties`.
