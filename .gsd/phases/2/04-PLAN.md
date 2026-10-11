---
phase: 2
plan: 4
wave: 3
depends_on:
  - "02"
files_modified:
  - app/src/test/kotlin/com/scrollguard/android/navigation/NavDestinationsTest.kt
  - core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/theme/ThemeTest.kt
  - scripts/verify-android-env.ps1
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Unit test verifies all navigation route constants and destination mappings"
    - "Unit test verifies color tokens and contrast thresholds mathematically in core:designsystem"
    - "Environment diagnostics script (verify-android-env.ps1) audits JDK, Gradle wrapper, Android SDK path, and guarantees manifest has zero INTERNET permission"
  artifacts:
    - "app/src/test/kotlin/com/scrollguard/android/navigation/NavDestinationsTest.kt exists"
    - "core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/theme/ThemeTest.kt exists"
    - "scripts/verify-android-env.ps1 exists"
---

# Plan 2.4: Unit Testing, Compose Testing & Environment Diagnostics

<objective>
Establish the unit testing foundation for `:app` and `:core:designsystem` and create an automated environment diagnostic tool (`scripts/verify-android-env.ps1`) that accurately audits JDK, Gradle wrapper, Android SDK presence, and manifest security compliance without fabricating build outcomes.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/2/RESEARCH.md
- app/src/main/AndroidManifest.xml
- app/src/main/kotlin/com/scrollguard/android/navigation/NavDestinations.kt
</context>

<tasks>

<task type="auto">
  <name>Implement Unit Tests for Navigation Routes and Design Tokens</name>
  <files>
    app/src/test/kotlin/com/scrollguard/android/navigation/NavDestinationsTest.kt
    core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/theme/ThemeTest.kt
  </files>
  <action>
    1. In `app/src/test/kotlin/com/scrollguard/android/navigation/NavDestinationsTest.kt`:
       - Verify destination routes (`dashboard`, `analytics`, `profile`, `settings`).
       - Test route uniqueness and parameter formatting.
    2. In `core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/theme/ThemeTest.kt`:
       - Verify `darkScrollGuardColors()` creates valid color tokens.
       - Assert that `PillBackground` has alpha value >= 0.90f (ensuring high opacity over video content).
       - Verify `PillUrgency.calculateUrgency` returns `Normal` for < 80%, `Warning` for 80-99%, and `Exceeded` for >= 100%.
    
    AVOID: Tautological assert tests or mocking frameworks where pure assertions are clearer.
    USE: Deterministic JUnit test cases verifying domain contracts.
  </action>
  <verify>
    powershell -Command "Test-Path app/src/test/kotlin/com/scrollguard/android/navigation/NavDestinationsTest.kt, core/designsystem/src/test/kotlin/com/scrollguard/core/designsystem/theme/ThemeTest.kt"
  </verify>
  <done>
    Unit tests implemented for navigation routes and design system state calculations.
  </done>
</task>

<task type="auto">
  <name>Create Environment Diagnostics and Manifest Audit Script</name>
  <files>
    scripts/verify-android-env.ps1
  </files>
  <action>
    1. Create `scripts/verify-android-env.ps1`:
       - Step 1: Check Java runtime version (verifying Java 17+ / Java 24 availability).
       - Step 2: Check Gradle wrapper files (`gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties`).
       - Step 3: Check Android SDK presence (`ANDROID_HOME`, `ANDROID_SDK_ROOT`, `local.properties`), outputting clear status and guidance for local development.
       - Step 4: Audit `app/src/main/AndroidManifest.xml` to verify:
         - ZERO `<uses-permission android:name="android.permission.INTERNET" />`
         - `MainActivity` has `android:exported="true"` with `MAIN`/`LAUNCHER` intent filter
         - All other components are non-exported
       - Step 5: Verify all Kotlin source files in `app/` and `core/designsystem/` have balanced braces.
    
    AVOID: Fabricating successful compilation when the Android SDK is not yet linked.
    USE: Honest, comprehensive environment diagnostic tool that gives transparent feedback.
  </action>
  <verify>
    powershell -ExecutionPolicy Bypass -File scripts/verify-android-env.ps1
  </verify>
  <done>
    `scripts/verify-android-env.ps1` executes and accurately reports environment status, manifest security, and code integrity.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] Both test files exist and define executable JUnit tests
- [ ] `scripts/verify-android-env.ps1` runs and audits manifest permissions and environment variables
</verification>

<success_criteria>
- [ ] Honest reporting of build environment and SDK status
- [ ] Automated verification of manifest security and offline guarantee
</success_criteria>
