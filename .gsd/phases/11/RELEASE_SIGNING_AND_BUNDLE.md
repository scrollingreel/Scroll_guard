# Release Signing Config & Android App Bundle (.aab) Guide

**Phase:** Phase 11 — Google Play Release Preparation (Plan 11.3)  
**Verified Build Artifacts (`2026-12-18`):**
- `app/build/outputs/bundle/release/app-release.aab` (`3,470,003` bytes, `116` bundle entries)
- `app/build/outputs/apk/release/app-release-unsigned.apk` (`1,512,440` bytes)
- `app/build/outputs/mapping/release/mapping.txt` + embedded `BUNDLE-METADATA/com.android.tools.build.obfuscation/proguard.map`

---

## 1. Adaptive Vector Launcher Icon & Lint Resolution

Resolved the pre-existing `MissingApplicationIcon` lint suppression cleanly before Google Play packaging:
- Added adaptive vector icon layers aligned with ScrollGuard's Material 3 palette (`Obsidian #0A0E17`, `Surface #131B2E`, `Electric Violet #8B5CF6`, `Emerald Mint #10B981`, plus white monochrome vector layer for Android 13+ themed icons):
  - `app/src/main/res/drawable/ic_launcher_background.xml`
  - `app/src/main/res/drawable/ic_launcher_foreground.xml`
  - `app/src/main/res/drawable/ic_launcher_monochrome.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
  - `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Declared `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"` in `app/src/main/AndroidManifest.xml`.
- Removed `"MissingApplicationIcon"` from `app/build.gradle.kts` `lint.disable`, retaining `abortOnError = true`. Both `lintDebug` and `lintRelease` pass with `0` errors.
- Added automated regression checks in `ManifestSecurityAuditTest.kt` and `ReleaseBuildConfigAuditTest.kt`.

---

## 2. Externalized Upload Keystore Configuration (Zero Repo Secrets)

`app/build.gradle.kts` explicitly rejects fallback debug signing on release builds and reads upload key credentials from **gitignored** `keystore.properties` (see template `keystore.properties.example`) or environment variables:
- `SCROLLGUARD_STORE_FILE` (or `storeFile`)
- `SCROLLGUARD_STORE_PASSWORD` (or `storePassword`)
- `SCROLLGUARD_KEY_ALIAS` (or `keyAlias`)
- `SCROLLGUARD_KEY_PASSWORD` (or `keyPassword`)

`.gitignore` excludes `*.apk`, `*.aab`, `*.jks`, `*.keystore`, `keystore.properties`, and `.signing/`.

---

## 3. Publisher Pre-Upload Signing Instructions (External Step Before Console Upload)

Because repository security prohibits committing private signing keys, the checked-in workspace builds an **unsigned** `.aab` (`app-release.aab`) unless local credentials exist. Before uploading to Google Play Console (with **Play App Signing** enabled):

1. Generate an offline 2048-bit RSA/PKCS12 upload keystore outside Git (e.g., inside `.signing/scrollguard-upload.jks`):
   ```powershell
   keytool -genkeypair -v -keystore .signing/scrollguard-upload.jks -storetype PKCS12 -keyalg RSA -keysize 2048 -validity 10000 -alias scrollguard-upload
   ```
2. Copy `keystore.properties.example` to `keystore.properties` (or set the 4 `SCROLLGUARD_*` environment variables) with your local credentials.
3. Build the signed release App Bundle offline with Gradle SHA-256 verification active:
   ```powershell
   .\gradlew.bat --offline :app:bundleRelease
   ```
4. Verify the signed bundle signature locally with Android `jarsigner` (`jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab`) before uploading to Google Play Internal / Closed Testing.
5. Bump `versionCode` in `app/build.gradle.kts` (`1 -> 2`, etc.) for every subsequent Play Console upload.
