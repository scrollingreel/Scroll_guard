---
phase: 2
researched_at: 2026-10-12
discovery_level: 2
---

# Phase 2 Research: Android Project Foundation (Amended)

## Objective
Establish the technical architecture for ScrollGuard's multi-module Gradle project, incorporating AGP 8.10.x, Gradle 8.11.1, JDK 17 toolchain, Kotlin 2.0.21 with the official Compose compiler plugin, Material 3, Hilt dependency injection, Navigation Compose, and integration of the existing `core:designsystem` module while enforcing the zero-INTERNET privacy policy.

## Discovery Level
**Level 2** — Standard Research on modern Android Gradle configurations, version catalog (`libs.versions.toml`), Android 16 (API 36) SDK targeting, Gradle wrapper setup, and local environment diagnostics.

---

## Key Decisions & Verified Version Matrix

### Decision 1: Version Matrix Compatibility Alignment
**Question:** What are the exact compatible versions for AGP, Gradle wrapper, JDK, Kotlin, and Compose?
**Official Compatibility Alignment:**
- **Android Gradle Plugin (AGP):** `8.10.2` (stable AGP 8.10.x patch release).
- **Gradle Wrapper:** `8.11.1` (fully supported by AGP 8.10.x).
- **Gradle Runtime JDK:** `JDK 17` (strictly required to run the Gradle daemon for AGP 8.10.x).
- **Kotlin:** `2.0.21` (using official `org.jetbrains.kotlin.plugin.compose`).
- **Compose BOM:** `2024.12.01` (stable Material 3 1.3.1, Foundation 1.7.6, Animation 1.7.6).
- **Hilt:** `2.54`.
- **Navigation Compose:** `2.8.5`.
- **SDK Targeting:** `compileSdk = 36`, `targetSdk = 36` (Android 16); `minSdk = 26` (Android 8.0 Oreo).
**Confidence:** High.

### Decision 2: Java 24 Host Issue & JDK 17 Gradle Daemon Requirement
**Finding:**
- The host system currently has **Java 24** installed (`C:\Program Files\Java\jdk-24`).
- Neither Gradle 8.11.1 nor AGP 8.10.2 supports running on Java 24 runtime (unsupported class file version 68, unstable JVM flags).
- The Gradle daemon must be executed with **JDK 17**.
- **Action:**
  1. Configure `org.gradle.java.home` in `gradle.properties` or set `JAVA_HOME` pointing to JDK 17.
  2. The diagnostic tool (`scripts/verify-android-env.ps1`) will check the actual JDK used by Gradle (not just the PATH Java) and warn if Java 24 is detected without JDK 17 configured.

### Decision 3: Android SDK Platform 36 & Build Tools Requirements
**Finding:**
- Targeting Android 16 (API 36) requires the Android SDK Platform 36 (`platforms;android-36`) and Build Tools (`build-tools;36.0.0` or `35.0.0`).
- To prevent fabricating build results, the project will:
  1. Check for `ANDROID_HOME`, `ANDROID_SDK_ROOT`, or `local.properties` (`sdk.dir=...`).
  2. Report missing SDK components as a transparent environment blocker with exact installation commands:
     `sdkmanager "platforms;android-36" "build-tools;36.0.0" "cmdline-tools;latest"`.

### Decision 4: Merged Manifest Security Verification
**Finding:**
- Verifying `app/src/main/AndroidManifest.xml` alone is insufficient because dependencies or plugins could inject permissions during manifest merging.
- **Action:**
  - Audit both source manifest and merged build outputs (or manifest merger rules).
  - Explicitly confirm:
    - Zero `android.permission.INTERNET`
    - Zero unnecessary background or overlay permissions
    - `MainActivity` is the sole exported component (`android:exported="true"`)
    - `android:allowBackup="false"` to prevent unencrypted local backup leaks.

### Decision 5: Existing Code Preservation
- All 19 Phase 1 Kotlin source files in `core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/` will be preserved untouched.
- `core/designsystem/build.gradle.kts` will define the library module around the existing directory structure.

---

## Patterns to Follow
- **Kotlin DSL (`.gradle.kts`) everywhere:** Type-safe build configurations with compiler assistance.
- **Compose Compiler 2.0 Plugin:** Use `id("org.jetbrains.kotlin.plugin.compose")` (standard since Kotlin 2.0, replacing the legacy separate compose compiler extension).
- **Hilt Application Scaffolding:** `ScrollGuardApplication` annotated with `@HiltAndroidApp` and `MainActivity` annotated with `@AndroidEntryPoint`.

## Anti-Patterns to Avoid
- **Never add `INTERNET` permission:** Violates core project privacy guarantee.
- **Never modify existing Phase 1 files:** Keep all 19 Kotlin files in `core/designsystem` untouched unless genuine compilation fixes are required.
- **Never run Gradle wrapper with Java 24:** Always ensure JDK 17 is configured for Gradle.
- **Never hardcode SDK paths in committed files:** Keep `local.properties` gitignored.
