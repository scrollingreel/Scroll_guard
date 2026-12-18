# Privacy Policy — ScrollGuard

**Effective Date:** December 16, 2026  
**Application:** ScrollGuard (`com.scrollguard.android`)  
**Developer / Entity Name:** `[DEVELOPER ENTITY NAME — Replace Before Store Submission]`  
**Privacy Contact:** `[PRIVACY CONTACT EMAIL — Replace Before Store Submission]`

> [!NOTE]
> **Play Store Publishing Notice:** Google Play requires this policy to be hosted on an active, publicly accessible, non-PDF HTTPS webpage (e.g., `docs/privacy-policy.html` published via GitHub Pages or your developer domain) and linked inside the Google Play Console Store Listing after replacing the developer name and email placeholders above.

---

## 1. Summary & Core Privacy Principle

ScrollGuard is an offline-first digital wellbeing Android application designed to help users monitor and limit their own short-form video consumption on **Instagram Reels**, **YouTube Shorts**, and **Facebook Reels**.

- **Zero `INTERNET` Permission:** ScrollGuard does **not** request or declare `android.permission.INTERNET` in its Android manifest or compiled APK/AAB binaries.
- **Zero Off-Device Transmission:** No usage statistics, accessibility structures, preferences, or crash traces ever leave your device.
- **Zero Third-Party Analytics, Crash, or Advertising SDKs:** ScrollGuard bundles no analytics trackers, advertising identifiers, or remote logging SDKs.

---

## 2. How ScrollGuard Uses Android's AccessibilityService API

ScrollGuard declares an optional Android `AccessibilityService` (`com.scrollguard.android.accessibility.ScrollGuardAccessibilityService`) marked `android:isAccessibilityTool="false"`. Activation requires **both**:
1. Your affirmative in-app consent on the full-screen **Prominent Disclosure** before Android Accessibility Settings is launched; and
2. Your manual activation of the ScrollGuard switch inside **Android System Settings → Accessibility**.

### 2.1 Scoped Packages & Least-Privilege Flags
ScrollGuard configures `accessibility_service_config.xml` with strict platform scoping:
- **Package scope (`android:packageNames`):** `com.instagram.android`, `com.google.android.youtube`, `com.facebook.katana` only. Browsers, banking apps, messaging apps, emails, and all other apps are excluded at both the OS configuration and application router layers.
- **Disabled capabilities:** `canPerformGestures="false"`, `canTakeScreenshot="false"`, `canRequestFilterKeyEvents="false"`.
- **Overlay safety:** Floating counters use `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY` with `FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE` so host app touches pass through unobstructed without requesting `SYSTEM_ALERT_WINDOW`.

### 2.2 What Structural Data Is Inspected (Ephemeral Only)
When consent has been granted and one of the three supported apps is in the foreground, ScrollGuard inspects strictly ephemeral structural UI metadata:
- Android view class names, view resource IDs (for container matching), child counts, `isScrollable`, `isVisibleToUser`, and hierarchy depth (bounded to depth `20`, `40` children per node, `450` total nodes).
- Short-video container hashes (fingerprints omitting scrubbing progress bars) and transition timestamps to avoid duplicate counting on a single video.

All `AccessibilityNodeInfo` objects are evaluated in volatile memory and never persisted to disk.

### 2.3 What Is NEVER Accessed, Collected, or Stored
ScrollGuard does **not** call `getText()` or `getContentDescription()` to persist or inspect user content and **never** accesses, collects, or stores:
- Personal direct messages, chats, emails, or SMS
- Post captions, video titles, comments, or hashtags
- Usernames, creator handles, contacts, or profile information
- Passwords, keystrokes, payment fields, audio, or video streams
- External URLs or browser history
- Screen captures (`canTakeScreenshot="false"`)

---

## 3. Local-Only Data Stored on Your Device

When monitoring is active, ScrollGuard stores only normalized numerical records in your app's private Android sandbox (`Context.filesDir` / internal SQLite):

### 3.1 Local Room SQLite Database (`scrollguard.db`)
1. `usage_events`: opaque generated `eventId`, platform enum (`INSTAGRAM` / `YOUTUBE` / `FACEBOOK`), UTC millisecond timestamp, and local calendar `dateKey` (`YYYY-MM-DD`).
2. `daily_stats`: aggregated per-day integer counters (`instagramCount`, `youtubeCount`, `facebookCount`, `totalCount`, `blockedAttempts`, `lastUpdatedTimestamp`).
3. `streaks`: integer `currentStreakDays`, `bestStreakDays`, and `lastActiveDateKey`.

### 3.2 Local Preferences DataStore (`scrollguard_preferences`)
Stores numeric daily limit values, optional global daily cap flags, `is_consent_granted` boolean, `onboarding_completed` boolean, and opt-in Developer Diagnostic mode boolean.

### 3.3 In-Memory Developer Diagnostic Buffer (Opt-In Only)
If Developer Diagnostic mode is manually enabled inside Settings, ScrollGuard maintains an in-memory-only bounded ring buffer (`capacity = 50` entries) holding platform name, confidence score, outcome label, zero-PII container structural hash, node/resource counts, and reason codes. It is never written to disk or sent off-device and clears automatically on consent revocation or when Diagnostic mode is disabled. In release builds (`isDebuggable = false`), `PrivacySafeLogger` debug/info/warning `Log.*` calls are stripped by R8 (`-assumenosideeffects`).

---

## 4. Data Retention, Backup Exclusions & Deletion Controls

- **30-Day Automatic Raw Event Pruning:** Raw `usage_events` rows older than 30 days are automatically purged during midnight boundary reconciliation (`PurgeOldUsageUseCase`), leaving aggregated daily totals and streaks intact until deleted by the user.
- **Immediate User Deletion:** Opening **Settings → Data Management → Clear History** permanently deletes all rows in `usage_events`, `daily_stats`, and `streaks` inside a SQLite transaction followed by `PRAGMA wal_checkpoint(TRUNCATE)` and `VACUUM`, while preserving your daily limit preferences and onboarding state unless you uninstall the app.
- **Cloud Backup & Device Transfer Disabled:** `AndroidManifest.xml` declares `android:allowBackup="false"`, `android:dataExtractionRules="@xml/data_extraction_rules"`, and `android:fullBackupContent="@xml/backup_rules"`, excluding all databases, files, shared preferences, and app root directories from Android cloud backups and cable device transfers.

---

## 5. Consent Revocation & Android System Settings

You can review the Prominent Disclosure or revoke ScrollGuard's accessibility consent at any time inside **Settings → Privacy Center**:
- Tapping **Revoke Consent** immediately sets ScrollGuard's consent record to `false`, halts all accessibility event processing, removes active overlays, resets in-memory detector baselines, and clears diagnostic telemetry.
- Because Android OS security prevents third-party apps from programmatically disabling system Accessibility services, **Privacy Center** transparently informs users and provides a direct **Android Settings** shortcut so you can turn off the system toggle manually.

---

## 6. Children's Privacy

ScrollGuard is a self-management digital wellbeing utility and collects zero personal information from users of any age. All application state stays strictly on your physical device.

---

## 7. Changes & Contact

Updates to this Privacy Policy will be reflected in the in-app release notes, repository `PRIVACY_POLICY.md`, and hosted Privacy Policy URL prior to Play Store publication.  
For privacy questions or feedback, contact: `[PRIVACY CONTACT EMAIL — Replace Before Store Submission]`
