---
phase: 2
plan: 2
wave: 2
depends_on:
  - "01"
files_modified:
  - app/build.gradle.kts
  - app/src/main/AndroidManifest.xml
  - app/proguard-rules.pro
autonomous: true
user_setup: []

must_haves:
  truths:
    - "app/build.gradle.kts configures applicationId 'com.scrollguard.android', targetSdk 36, minSdk 26, Hilt, Compose, and depends on :core:designsystem"
    - "AndroidManifest.xml strictly excludes android.permission.INTERNET and declares single non-exported MainActivity"
    - "Release and debug merged manifests contain zero INTERNET permission, zero unnecessary permissions, and no unintended exported components"
    - "Release build type enables R8 code shrinking and resource shrinking with security-hardened proguard rules"
  artifacts:
    - "app/build.gradle.kts exists"
    - "app/src/main/AndroidManifest.xml exists"
    - "app/proguard-rules.pro exists"
---

# Plan 2.2: Application Module Scaffolding, Zero-Internet Manifest & R8 Rules

<objective>
Configure the `:app` module build definition, release/debug build types, R8 optimization rules, and the privacy-hardened Android Manifest with zero internet permission and minimal exported components.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/DECISIONS.md
- .gsd/phases/2/RESEARCH.md
- core/designsystem/build.gradle.kts
</context>

<tasks>

<task type="auto">
  <name>Configure app Module Build Script</name>
  <files>
    app/build.gradle.kts
  </files>
  <action>
    1. Create `app/build.gradle.kts` applying plugins:
       - `com.android.application`
       - `org.jetbrains.kotlin.android`
       - `org.jetbrains.kotlin.plugin.compose`
       - `com.google.dagger.hilt.android`
    2. Configure `android`:
       - `namespace = "com.scrollguard.android"`
       - `compileSdk = 36`
       - `defaultConfig`:
         - `applicationId = "com.scrollguard.android"`
         - `minSdk = 26`
         - `targetSdk = 36`
         - `versionCode = 1`
         - `versionName = "1.0.0"`
         - `testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"`
       - `buildTypes`:
         - `release`: `isMinifyEnabled = true`, `isShrinkResources = true`, `proguardFiles(...)`
         - `debug`: `applicationIdSuffix = ".debug"`, `isDebuggable = true`
       - `buildFeatures { compose = true }`
       - Java 17 compile options.
    3. Declare dependencies:
       - `implementation(project(":core:designsystem"))`
       - Compose BOM, UI, Material 3, Activity Compose, Navigation Compose
       - Hilt Android & Hilt Navigation Compose
       - Unit & Android test dependencies.
    
    AVOID: Declaring unnecessary external libraries or networking dependencies.
    USE: Clean dependency wiring linking `:core:designsystem` to `:app`.
  </action>
  <verify>
    powershell -Command "Test-Path app/build.gradle.kts"
  </verify>
  <done>
    `:app` build script configured with targetSdk 36, Hilt, Compose, and `:core:designsystem` dependency.
  </done>
</task>

<task type="auto">
  <name>Create Zero-Internet AndroidManifest.xml and ProGuard/R8 Rules</name>
  <files>
    app/src/main/AndroidManifest.xml
    app/proguard-rules.pro
  </files>
  <action>
    1. Create `app/src/main/AndroidManifest.xml`:
       - Zero `<uses-permission android:name="android.permission.INTERNET" />` declarations.
       - No analytics, background overlay, or AccessibilityService declarations yet (Phase 2 constraint).
       - `<application>` attributes:
         - `android:name=".ScrollGuardApplication"`
         - `android:label="ScrollGuard"`
         - `android:icon="@mipmap/ic_launcher"` (or standard system icon fallback)
         - `android:roundIcon="@mipmap/ic_launcher_round"`
         - `android:theme="@android:style/Theme.Material.NoActionBar"`
         - `android:allowBackup="false"` (privacy protection against unencrypted local ADB backups)
       - Single `<activity android:name=".MainActivity">`:
         - `android:exported="true"` (sole entry point for launcher)
         - `android:configChanges="orientation|screenSize|screenLayout|keyboardHidden"`
         - `<intent-filter>` with `android.intent.action.MAIN` and `android.intent.category.LAUNCHER`
    2. Create `app/proguard-rules.pro`:
       - Keep Compose rules, Hilt reflection preservation rules, and strip all logging statements (`android.util.Log.d`, `Log.v`) in release mode.
    
    AVOID: Adding `android.permission.INTERNET` or `android.permission.SYSTEM_ALERT_WINDOW`.
    USE: Strict offline application manifest with `allowBackup="false"`.
  </action>
  <verify>
    powershell -Command "Test-Path app/src/main/AndroidManifest.xml, app/proguard-rules.pro"
  </verify>
  <done>
    `AndroidManifest.xml` and `proguard-rules.pro` created with zero internet permission and hardened privacy settings.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] `app/src/main/AndroidManifest.xml` contains NO `android.permission.INTERNET`
- [ ] `app/build.gradle.kts` references `project(":core:designsystem")`
- [ ] `app/proguard-rules.pro` configures release optimizations
</verification>

<success_criteria>
- [ ] Application manifest strictly enforces offline guarantee (NFR-01)
- [ ] Module dependencies are properly configured
</success_criteria>
