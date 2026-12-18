# Google Play Store Listing Copy & Creative Asset Checklist

**Phase:** Phase 11 — Google Play Release Preparation (Plan 11.2)  
**Character Limits Checked Against:** Google Play Console Metadata Guidelines (`https://support.google.com/googleplay/android-developer/answer/9866151`)

---

## 1. Play Store Text Metadata (Length-Verified)

| Field | Google Play Limit | Approved Copy | Exact Length |
|---|---|---|---|
| **App Name** | Max `30` chars | `ScrollGuard: Short-Video Cap` | `28` chars ✅ |
| **Short Description** | Max `80` chars | `Track & limit Instagram Reels & YouTube Shorts offline with zero tracking.` | `74` chars ✅ |
| **Category** | — | `Health & Fitness` or `Tools` / `Productivity` *(Productivity recommended for Digital Wellbeing focus)* | — |
| **Privacy Policy URL** | Required (`https://...` HTML) | Deploy `docs/privacy-policy.html` to HTTPS domain before Console entry | — |

### 1.1 Full Description (Max `4,000` Chars)
```text
Take back your time from endless short-form video feeds — privately and offline.

ScrollGuard helps you stay mindful while watching Instagram Reels, YouTube Shorts, and Facebook Reels without disabling messaging, normal feeds, or long-form educational videos. Set custom daily caps per app or an optional combined global limit, monitor your progress with an unobtrusive floating pill counter, and pause thoughtfully when you hit your daily goal.

KEY FEATURES
• Smart Per-App & Global Limits: Set independent daily counts for Instagram Reels, YouTube Shorts, and Facebook Reels, plus an optional combined daily cap.
• Non-Intrusive Floating Counter Pill: Displays your real-time daily progress while letting every swipe and tap pass cleanly through to the video underneath.
• Gentle Limit Mindful Interventions: Shows a calm summary overlay when your daily allowance is reached, with a quick "Back to Feed" option that keeps your phone unlocked and you in control.
• On-Device Analytics & Wellbeing Profile: Track 7-day / 30-day viewing trends, daily streaks, and estimated reclaimed minutes with custom offline charts.
• Instant Reset & Full Data Deletion: Clear all local usage history anytime with one tap inside Settings.

100% ON-DEVICE PRIVACY — ZERO INTERNET PERMISSION
• Zero INTERNET Permission: ScrollGuard cannot connect to servers, upload usage logs, or run remote analytics.
• Zero Ads or Trackers: No advertising identifiers, crash SDKs, or cloud accounts.
• Local Storage Only: Your counts, limits, and preferences stay exclusively inside your phone's private storage with cloud backup disabled.

TRANSPARENCY ABOUT ACCESSIBILITY PERMISSION
ScrollGuard optionally uses Android's AccessibilityService API (marked isAccessibilityTool="false") solely to recognize when a short-form video player container is on screen in Instagram, YouTube, or Facebook.
• Inspected transiently in memory: layout container class names, view resource IDs, and scroll transitions.
• Never collected or stored: direct messages, comments, captions, usernames, passwords, keystrokes, audio, video, screenshots, or browser URLs.
• You remain in full control: Prominent Disclosure precedes Android Accessibility Settings, declining leaves the app usable offline, and consent can be revoked anytime in Privacy Center.
```
*Full description character count verified at `< 2,250` chars (`< 4,000` limit).*

---

## 2. Play Console Store Graphic & Screenshot Checklist

*(Note: Graphic marketing PNGs and device screenshots must be captured externally after live handset validation; adaptive vector launcher icons ship inside the `.aab` in `res/mipmap-anydpi-v26/`.)*

| Asset Requirement | Dimensions / Constraints | Status | Notes |
|---|---|---|---|
| **App Icon (Play Store Hi-Res)** | `512 x 512` px 32-bit PNG (alpha OK, up to `1024 KB`) | **PENDING PNG EXPORT** | Render directly from `res/drawable/ic_launcher_background.xml` + `ic_launcher_foreground.xml` (Obsidian `#0A0E17`, Violet Shield `#8B5CF6`, Mint Check `#10B981`). |
| **Feature Graphic** | `1024 x 500` px JPEG or 24-bit PNG (no alpha) | **PENDING DESIGN** | Showcase ScrollGuard Shield logo, `"Offline Short-Video Wellbeing"`, and zero-internet privacy badge. |
| **Phone Screenshots (Min 2, Target 4–6)** | `16:9` or `9:16` PNG/JPEG (`min 320px`, `max 3840px`) | **PENDING HARDWARE CAPTURE** | Recommended shots: (1) Today's Dashboard, (2) Analytics Bar/Donut Trends, (3) Onboarding / Prominent Disclosure, (4) Privacy Center, (5) Floating Pill over Reels/Shorts, (6) Limit Mindful Intervention. |
| **Content Rating Questionnaire (IARC)** | Play Console App Content | **PENDING CONSOLE** | Self-management utility (`Everyone / PEGI 3`); zero user-generated content, zero network ads/purchases. |
| **App Access / Government / Financial Declarations** | Play Console App Content | **PENDING CONSOLE** | No login wall required (open app straight through onboarding/dashboard); no financial/health-medical claims beyond digital wellbeing habits. |
