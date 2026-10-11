---
phase: 2
plan: 1
wave: 1
depends_on: []
files_modified:
  - gradle/libs.versions.toml
  - gradle/wrapper/gradle-wrapper.properties
  - gradlew
  - gradlew.bat
  - settings.gradle.kts
  - build.gradle.kts
  - gradle.properties
  - core/designsystem/build.gradle.kts
autonomous: true
user_setup: []

must_haves:
  truths:
    - "Gradle Version Catalog (libs.versions.toml) defines verified, compatible versions for AGP 8.10.2, Kotlin 2.0.21, Compose BOM 2024.12.01, Hilt 2.54, and Navigation Compose 2.8.5"
    - "Gradle wrapper uses version 8.11.1 configured for execution under JDK 17"
    - "Root settings.gradle.kts registers :app and :core:designsystem modules with Google and Maven Central repositories"
    - "core:designsystem module build script links existing Phase 1 tokens, components, and previews without modifying source files"
  artifacts:
    - "gradle/libs.versions.toml exists"
    - "settings.gradle.kts exists"
    - "core/designsystem/build.gradle.kts exists"
    - "gradle/wrapper/gradle-wrapper.properties exists"
---

# Plan 2.1: Gradle Build System, Version Catalog & Wrapper Setup

<objective>
Establish the multi-module Android Gradle build infrastructure for ScrollGuard. This defines the centralized version catalog (`gradle/libs.versions.toml`), root build scripts, Gradle wrapper configuration, and the library module build script for `:core:designsystem`, directly preserving all existing Phase 1 code.
</objective>

<context>
Load for context:
- .gsd/SPEC.md
- .gsd/REQUIREMENTS.md
- .gsd/phases/2/RESEARCH.md
- core/designsystem/src/main/kotlin/com/scrollguard/core/designsystem/theme/Theme.kt
</context>

<tasks>

<task type="auto">
  <name>Establish Root Gradle Build Configuration, Version Catalog, and Wrapper</name>
  <files>
    gradle/libs.versions.toml
    gradle/wrapper/gradle-wrapper.properties
    gradlew
    gradlew.bat
    settings.gradle.kts
    build.gradle.kts
    gradle.properties
  </files>
  <action>
    1. Create `gradle/libs.versions.toml` with version catalog:
       - Versions: `agp = "8.10.2"`, `kotlin = "2.0.21"`, `compose-bom = "2024.12.01"`, `hilt = "2.54"`, `navigation-compose = "2.8.5"`, `core-ktx = "1.15.0"`, `lifecycle-runtime-ktx = "2.8.7"`, `activity-compose = "1.9.3"`, `junit = "4.13.2"`, `kotlinx-coroutines = "1.9.0"`
       - Libraries: Compose BOM, Compose UI, UI Tooling, UI Tooling Preview, Foundation, Material 3, Activity Compose, Navigation Compose, Hilt Android, Hilt Navigation Compose, JUnit, Coroutines Test
       - Plugins: `android-application`, `android-library`, `kotlin-android`, `compose-compiler`, `hilt`
    2. Create `settings.gradle.kts` including `:app` and `:core:designsystem`, binding plugin and dependency repositories (`google()`, `mavenCentral()`).
    3. Create root `build.gradle.kts` declaring top-level plugins with `apply false`.
    4. Create `gradle.properties` configuring JVM memory, AndroidX (`android.useAndroidX=true`), and non-transitive R classes.
    5. Configure `gradle/wrapper/gradle-wrapper.properties` pointing to Gradle 8.11.1 distribution, and provide standard `gradlew` and `gradlew.bat` scripts.
    
    AVOID: Deprecated compose compiler extension versions; USE: Official Kotlin 2.0+ compose compiler plugin (`org.jetbrains.kotlin.plugin.compose`).
  </action>
  <verify>
    powershell -Command "Test-Path gradle/libs.versions.toml, settings.gradle.kts, build.gradle.kts, gradle.properties, gradle/wrapper/gradle-wrapper.properties"
  </verify>
  <done>
    Root build scripts, version catalog, and Gradle wrapper files created with consistent version alignments.
  </done>
</task>

<task type="auto">
  <name>Configure core:designsystem Module Build Script</name>
  <files>
    core/designsystem/build.gradle.kts
  </files>
  <action>
    1. Create `core/designsystem/build.gradle.kts` using `com.android.library` and `org.jetbrains.kotlin.plugin.compose` plugins.
    2. Set `namespace = "com.scrollguard.core.designsystem"`.
    3. Set `compileSdk = 36` and `minSdk = 26`.
    4. Enable `buildFeatures { compose = true }`.
    5. Configure Kotlin compile options (Java 17 compatibility).
    6. Declare dependencies using `libs` catalog:
       - Compose BOM, UI, UI Tooling Preview, UI Tooling (debugOnly), Foundation, Material 3.
       - Unit test dependencies (JUnit).
    
    AVOID: Moving, renaming, or refactoring Phase 1 files in `core/designsystem/src/main/kotlin/`.
    USE: Module build script that adopts the existing source folder structure cleanly.
  </action>
  <verify>
    powershell -Command "Test-Path core/designsystem/build.gradle.kts"
  </verify>
  <done>
    `:core:designsystem` module Gradle build script configured and ready to build existing design system components.
  </done>
</task>

</tasks>

<verification>
After all tasks complete, verify:
- [ ] Version catalog `libs.versions.toml` contains all required Compose, Hilt, and Navigation dependencies
- [ ] `settings.gradle.kts` registers both `:app` and `:core:designsystem`
- [ ] `core/designsystem/build.gradle.kts` specifies `namespace = "com.scrollguard.core.designsystem"`, `compileSdk = 36`, and Compose dependencies
</verification>

<success_criteria>
- [ ] Build files are syntactically valid Kotlin DSL
- [ ] Phase 1 source files in `core/designsystem` remain intact and unperturbed
</success_criteria>
