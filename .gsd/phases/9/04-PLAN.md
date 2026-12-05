---
phase: 9
plan: 4
wave: 4
depends_on:
  - 9.2
  - 9.3
files_modified:
  - app/build.gradle.kts
  - app/proguard-rules.pro
  - core/data/consumer-rules.pro
  - .gitignore
  - gradle/verification-metadata.xml
  - scripts/verify-android-env.ps1
  - app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt
autonomous: true
user_setup:
  - "Configure release signing keystore locally via gitignored keystore.properties or SCROLLGUARD_STORE_FILE/PASSWORD env vars before signing release APKs/AABs"

must_haves:
  truths:
    - "app/build.gradle.kts release buildType NEVER falls back to signingConfigs.getByName(\"debug\")"
    - "Keystore credentials and .jks/.keystore files are excluded via .gitignore and externalized cleanly"
    - "assembleRelease and lintRelease execute cleanly under JDK 17.0.20.1, Gradle 8.11.1, AGP 8.10.1, Kotlin 2.0.21, KSP 2.0.21-1.0.28, compileSdk 36"
    - "Merged release manifest (processReleaseManifest/AndroidManifest.xml) contains zero PreviewActivity, zero debug ComponentActivity, zero INTERNET, and zero SYSTEM_ALERT_WINDOW"
    - "R8 proguard-rules.pro and core/data/consumer-rules.pro strip debug logs while keeping Room TypeConverter enum values (ShortVideoApp) and Hilt entry points intact"
    - "Gradle SHA-256 dependency verification metadata is generated cleanly without breaking offline/cache builds"
  artifacts:
    - "gradle/verification-metadata.xml exists"
    - "app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt exists"
    - "app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml verified by audit script"
---

# Plan 9.4: Dependency, Build & Release Security Audit (Wave 4)

## 1. Security Objectives
Eliminate release build/signing vulnerabilities, verify R8 obfuscation/stripping behavior on actual compiled release bytecode, close lint blind spots, and enforce reproducible supply-chain verification across the locked ScrollGuard toolchain (**JDK 17.0.20.1**, **Gradle 8.11.1**, **AGP 8.10.1**, **Kotlin 2.0.21**, **KSP 2.0.21-1.0.28** with `ksp.use.KSP2=false`, **`compileSdk = 36`**, **`targetSdk = 36`**):
1. Remove hardcoded debug signing key from `buildTypes.release` (`app/build.gradle.kts#L34`, **SEC-01**).
2. Verify R8 optimization & log stripping on real release artifacts (`app/proguard-rules.pro` & `core/data/consumer-rules.pro`, **SEC-02**, **IMP-09**).
3. Inspect generated **release** merged manifest (`processReleaseManifest/AndroidManifest.xml`) via `verify-android-env.ps1` (**T-07**, **POL-03**).
4. Audit Gradle dependency supply chain via SHA-256 verification metadata (`gradle/verification-metadata.xml`) and validate disabled lint rules (`MissingApplicationIcon`, `PropertyEscape`, **POL-02**).

## 2. Files to Create / Modify
- **Create:**
  - `gradle/verification-metadata.xml`
  - `app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt`
- **Modify:**
  - `app/build.gradle.kts`
  - `app/proguard-rules.pro`
  - `core/data/consumer-rules.pro`
  - `.gitignore`
  - `scripts/verify-android-env.ps1`

## 3. Existing Components to Reuse
- `gradle/libs.versions.toml` (locked version catalog — zero unauthorized upgrades or external dependency additions)
- `gradle.properties` (`org.gradle.java.home`, `ksp.use.KSP2=false`, `android.nonTransitiveRClass=true`)
- `core/data/src/main/kotlin/com/scrollguard/core/data/database/Converters.kt` (`ShortVideoApp.valueOf`)
- `core/data/schemas/com.scrollguard.core.data.database.ScrollGuardDatabase/1.json`

## 4. Threats Addressed
- **T-06:** Accidental Sensitive Logging (verifying R8 actually strips `Log.*` methods from release bytecode)
- **T-07:** Exported Android Components (auditing actual **release** merged manifest exclusions of `PreviewActivity`/`ComponentActivity`)
- **T-11:** Dependency, Supply-Chain & Release Build Risks (release signing separation, SHA-256 artifact checksums, R8 keep rules, lint enforcement)

## 5. Implementation Tasks

<context>
Load for context:
- .gsd/phases/9/THREAT_MODEL.md (T-06, T-07, T-11)
- .gsd/phases/9/SECURITY_AUDIT.md (Sections 1, 3, 6)
- app/build.gradle.kts
- app/proguard-rules.pro
- core/data/consumer-rules.pro
- gradle/libs.versions.toml
- gradle.properties
- .gitignore
</context>

<tasks>

<task type="auto">
  <name>Remove Release Debug-Key Signing & Protect Keystore Artifacts</name>
  <files>
    app/build.gradle.kts
    .gitignore
  </files>
  <action>
    1. Update `.gitignore`:
       - Add `*.jks`, `*.keystore`, `keystore.properties`, and `.signing/` so private release/upload keys can never be committed accidentally.
    2. Update `app/build.gradle.kts`:
       - Remove `signingConfig = signingConfigs.getByName("debug")` from `buildTypes.release` (**SEC-01**).
       - Configure conditional external release signing loading ONLY from gitignored root `keystore.properties` OR environment variables (`SCROLLGUARD_STORE_FILE`, `SCROLLGUARD_STORE_PASSWORD`, `SCROLLGUARD_KEY_ALIAS`, `SCROLLGUARD_KEY_PASSWORD`):
         - If present, populate `signingConfigs.create("release")` and assign it to `buildTypes.release`.
         - If absent (such as local CI / unsigned build verification), leave `signingConfig = null` so `assembleRelease` produces an explicitly unsigned release APK/AAB and NEVER silently signs release with `androiddebugkey`.
       - Explicitly set `isDebuggable = false` in `buildTypes.release` for defense-in-depth.
       - Review `lint { disable += ... }`: keep `abortOnError = true`; remove any unnecessary suppressions where practical (`MissingApplicationIcon` may be tracked or resolved cleanly if an adaptive launcher vector/mipmap is warranted in Phase 11, document clearly without breaking release lint gates).
  </action>
  <verify>
    Inspect `app/build.gradle.kts` & run `.\gradlew.bat :app:lintDebug :app:lintRelease` (or verify release manifest/lint configuration).
  </verify>
  <done>
    `buildTypes.release` never uses the debug signing keystore; missing release credentials produce an unsigned build safely rather than insecurely debug-signed binaries.
  </done>
</task>

<task type="auto">
  <name>Harden ProGuard / R8 Rules & Consumer Keep Rules for Release Minification</name>
  <files>
    app/proguard-rules.pro
    core/data/consumer-rules.pro
  </files>
  <action>
    1. Update `app/proguard-rules.pro`:
       - Extend `-assumenosideeffects class android.util.Log` to cover `v(...)`, `d(...)`, `i(...)`, `w(...)`, `println(...)`, and `isLoggable(...)` (**SEC-02**), plus add `-assumenosideeffects` for `PrivacySafeLogger` debug helper methods (`logEvent`, `logDiagnostic`, `logStructuralTrace`) if return values are `Unit`, ensuring R8 eliminates trace formatting strings cleanly in release builds.
       - Verify R8 `-keep` preserves Android manifest entry points (`MainActivity`, `ScrollGuardAccessibilityService`, `ScrollGuardApplication`), Hilt generated classes, Compose `@Composable` metadata, and Room database generated `_Impl` + `TypeConverters`.
    2. Update `core/data/consumer-rules.pro`:
       - Explicitly add `-keep class com.scrollguard.core.domain.model.ShortVideoApp { *; }` (preserving enum constants serialized as `"INSTAGRAM"`, `"YOUTUBE"`, `"FACEBOOK"` by `Converters.toShortVideoApp` / `ShortVideoApp.valueOf`), `-keep class * extends androidx.room.RoomDatabase`, and `-keep class com.scrollguard.core.data.database.entity.** { *; }` so R8 shrinking/obfuscation in `:app` never corrupts persisted Room strings or schema entities.
  </action>
  <verify>
    Run `.\gradlew.bat :app:assembleRelease` and inspect `app/build/outputs/mapping/release/mapping.txt` and `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`.
  </verify>
  <done>
    Release APK compiles cleanly with R8 (`isMinifyEnabled = true`, `isShrinkResources = true`); `ShortVideoApp` enum and Room/Hilt bindings remain intact while debug logs are stripped.
  </done>
</task>

<task type="auto">
  <name>Enable Gradle SHA-256 Dependency Verification & Audit Merged Release Manifest</name>
  <files>
    gradle/verification-metadata.xml
    scripts/verify-android-env.ps1
    app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt
  </files>
  <action>
    1. Generate SHA-256 dependency checksum verification metadata (`.\gradlew.bat --write-verification-metadata sha256 help` — verify offline/local Gradle cache resolution works cleanly and inspect generated `gradle/verification-metadata.xml` so all dependencies in `libs.versions.toml` and buildscript plugins have pinned SHA-256 integrity hashes). Note: If `--write-verification-metadata` captures environment-specific artifacts or requires `--verification-mode=lenient` vs `strict` verification testing, verify `./gradlew.bat :core:domain:test :app:assembleDebug` succeeds with `verification-metadata.xml` present!
    2. Document Robolectric `4.14.1` API 35 test SDK ceiling vs `compileSdk = 36` in `ReleaseBuildConfigAuditTest.kt` / build checks without breaking offline tests (only propose upgrading Robolectric to `4.16+` in Phase 10/11 if API 36 Robolectric execution is explicitly desired).
    3. Update `scripts/verify-android-env.ps1` to fail if `app/build.gradle.kts` assigns `signingConfigs.getByName("debug")` to `release`, verify `proguard-rules.pro` covers `Log.println` / `Log.d` / `Log.v`, and require audit pass on `merged_manifests/release/processReleaseManifest/AndroidManifest.xml` when present (confirming zero `PreviewActivity`, zero `ComponentActivity`, zero `INTERNET`, zero `SYSTEM_ALERT_WINDOW`).
    4. Write `ReleaseBuildConfigAuditTest.kt`:
       - Verify `libs.versions.toml` contains zero network/analytics SDKs (`okhttp`, `retrofit`, `ktor`, `firebase`, `gms`, `crashlytics`, `sqlcipher` absent).
       - Verify `BuildConfig.DEBUG` / R8 configuration invariants and source verification checks pass cleanly.
  </action>
  <verify>
    Run:
    - `.\gradlew.bat :core:domain:test :app:testDebugUnitTest --tests "com.scrollguard.android.security.ReleaseBuildConfigAuditTest"`
    - `.\gradlew.bat :app:assembleRelease :app:lintRelease`
    - `powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1`
  </verify>
  <done>
    Gradle dependency checksums pinned cleanly, release build & release lint succeed under JDK 17 / AGP 8.10.1 / SDK 36, and merged release manifest passes XML DOM audit.
  </done>
</task>

</tasks>

## 6. Unit & Integration Tests
- `app/src/test/kotlin/com/scrollguard/android/security/ReleaseBuildConfigAuditTest.kt`
- Full release toolchain dry run: `:app:assembleRelease` + `:app:lintRelease` + release merged manifest verification

## 7. Exact Verification Commands
```powershell
.\gradlew.bat :app:assembleRelease
.\gradlew.bat :app:lintRelease
.\gradlew.bat :app:testDebugUnitTest --tests "com.scrollguard.android.security.*"
powershell -ExecutionPolicy Bypass -File .\scripts\verify-android-env.ps1
```

## 8. Measurable Acceptance Criteria
- `app/build.gradle.kts` has zero debug keystore references in `buildTypes.release`.
- `.\gradlew.bat :app:assembleRelease` exits `0` with R8 minification & resource shrinking active.
- `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml` exists after `assembleRelease` and contains ZERO `INTERNET`, ZERO `SYSTEM_ALERT_WINDOW`, ZERO `PreviewActivity`, and ZERO debug `ComponentActivity`.
- `gradle/verification-metadata.xml` exists cleanly and all existing Gradle builds succeed with checksum verification enabled.

## 9. Regression Risks
- **R8 Runtime Breakage Risk (Medium):** Over-aggressive R8 minification can strip Hilt bindings, Compose `@Preview` / runtime classes, Room `_Impl` generated classes, or `ShortVideoApp` enum names used in `Converters`. Mitigated via explicit `core/data/consumer-rules.pro` + mapping file review + release APK verification.
- **MissingApplicationIcon Lint Error:** If `MissingApplicationIcon` is removed from `lint.disable` before launcher mipmap icons are added, `lintRelease` will fail (`abortOnError = true`). Coordinate carefully: keep `MissingApplicationIcon` documented as a tracked Phase 11 release asset blocker OR add compliant adaptive vector launcher icons if authorized, so `lintRelease` reports exact truthful status.
- **Gradle Checksum Verification (`verification-metadata.xml`):** If any plugin/dependency checksum varies across transitive hosts, verify clean execution of all Gradle tasks (`assembleDebug`, `assembleRelease`, `testDebugUnitTest`, `:core:domain:test`) after generating `verification-metadata.xml`.

## 10. Wave Dependency Ordering
- **Depends on:** Waves 1, 2, and 3 (`9.1`, `9.2`, `9.3`) so all code changes in `app/` and `core/data/` are finalized prior to R8 release build verification and checksum locking.
- **Feeds into:** Wave 5 (`9.5`) final multi-module security regression test suite and full Phase 9 sign-off.
