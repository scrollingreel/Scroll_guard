# Google Play Data Safety Declaration Mapping — ScrollGuard

**Phase:** Phase 11 — Google Play Release Preparation (Plan 11.1)  
**Verified Against:** `app/src/main/AndroidManifest.xml`, `core/data` Room/DataStore schemas, `gradle/libs.versions.toml`, `aapt2 dump permissions`  
**Policy Reference:** Google Play User Data & Data Safety Policy (`https://support.google.com/googleplay/android-developer/answer/10787469`, accessed `2026-12-16`)

---

## 1. Governing Google Play Data Safety Rule

Per Google Play Developer documentation on the **Data safety** section:
> *"User data accessed by your app that is only processed locally on the user's device and not sent off device does not need to be disclosed [as collected]."*

Google Play defines **Collection** as transmitting data off a user's device through the app, and **Sharing** as transferring user data collected from your app to a third party. Because ScrollGuard:
1. Excludes `android.permission.INTERNET` from source, merged manifests, and compiled APKs/AABs;
2. Stores Room (`usage_events`, `daily_stats`, `streaks`) and DataStore (`scrollguard_preferences`) strictly on-device;
3. Disables Android cloud backups (`allowBackup="false"` + `data_extraction_rules.xml` + `backup_rules.xml`); and
4. Contains **zero** network, analytics, crash-reporting, or ad SDKs in `gradle/libs.versions.toml`,

no user data ever leaves the user's Android device.

---

## 2. Play Console Data Safety Form Responses

| Play Console Prompt | Exact Form Selection | Technical Basis in ScrollGuard Codebase |
|---|---|---|
| **1. Overview: Does your app collect or share any of the required user data types?** | **No** | Zero `INTERNET` permission (`ManifestSecurityAuditTest`), zero remote API calls, strictly local Room + DataStore persistence. |
| **2. Is all of the user data collected by your app encrypted in transit?** | *(Disabled / Not applicable when Question 1 = No)* | No off-device network transmission occurs. |
| **3. Do you provide a way for users to request that their data be deleted?** | *(Not required when Question 1 = No, but implemented natively)* | Users can delete 100% of stored SQLite history immediately in **Settings → Data Management → Clear History** (`PRAGMA wal_checkpoint(TRUNCATE)` + `VACUUM`), or revoke consent / uninstall. |
| **4. Do you review Privacy Policy URL in Store Listing?** | **Required Action by Publisher** | Even zero-collection apps **must** publish an active non-PDF HTTPS Privacy Policy URL in **App Content → Privacy Policy** and **Main Store Listing** (`docs/privacy-policy.html` / `PRIVACY_POLICY.md`). |

---

## 3. On-Device Data Inventory (Audit Proof for Google Play Reviewer Inquiries)

| Artifact / Storage | Exact Fields Stored | Retention & Deletion | Leaves Device? |
|---|---|---|---|
| **Ephemeral `AccessibilityNodeInfo` Inspection** (`ShortLivedNodeProcessor.kt`) | Class name, view ID resource name, child count, `isScrollable`, `isVisibleToUser`, depth (`max 20`, `max 450` nodes). Zero `getText()`, zero `getContentDescription()`. | Discarded immediately after pipeline evaluation (`<= 0` framework nodes retained). | **Never** |
| **Room Table `usage_events`** (`UsageEventEntity.kt`) | `id`, opaque `eventId`, `app` enum, UTC `timestamp`, `dateKey` (`YYYY-MM-DD`). | Pruned automatically after **30 days** (`MidnightResetEngine` + `PurgeOldUsageUseCase`); wiped immediately on Clear History. | **Never** |
| **Room Table `daily_stats`** (`DailyStatEntity.kt`) | `dateKey`, integer counters (`instagramCount`, `youtubeCount`, `facebookCount`, `totalCount`, `blockedAttempts`, `lastUpdatedTimestamp`). | Retained locally until user runs Clear History or uninstalls. | **Never** |
| **Room Table `streaks`** (`StreakEntity.kt`) | `id=1`, `currentStreakDays`, `bestStreakDays`, `lastActiveDateKey`. | Retained locally until user runs Clear History or uninstalls. | **Never** |
| **Proto/Preferences DataStore** (`ScrollGuardPreferencesDataSource.kt`) | Integer daily caps, global cap boolean, `is_consent_granted`, `onboarding_completed`, diagnostic mode toggle boolean. | Retained locally inside private app sandbox until Clear App Data / uninstall; excluded from backup rules. | **Never** |
| **In-Memory Diagnostic Buffer** (`DiagnosticEventRingBuffer.kt`) | DevMode opt-in only, max `50` entries, structural hash + outcome + counters. Cleared immediately on DevMode disable or consent revocation. | Memory-only (non-persistent). R8 strips `Log.v/d/i/w` & logger calls in release builds. | **Never** |

---

## 4. Third-Party Dependency Verification (`gradle/libs.versions.toml`)

Verified via `ReleaseBuildConfigAuditTest.kt` (`--offline` with SHA-256 `gradle/verification-metadata.xml`):
- **Included runtime libraries:** AndroidX (`core-ktx`, `lifecycle-runtime-ktx`, `activity-compose`, `compose-bom`, `navigation-compose`, `room-*`, `datastore-*`), Dagger Hilt, Kotlinx Coroutines.
- **Excluded libraries:** Zero HTTP clients (`okhttp`, `retrofit`, `ktor`, `volley`, `apollo`), zero telemetry/crash SDKs (`firebase`, `crashlytics`, `sentry`), zero ad networks (`admob`, `play-services-ads`), zero web/tracker SDKs.
