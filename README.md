# Unscroll. — Your Attention. Your Control.

**Unscroll** is a privacy-focused, 100% offline Android digital accountability coach and active friction blocker for **Instagram Reels**, **YouTube Shorts**, and **TikTok**. Built with Kotlin, Jetpack Compose (Material 3), Room, and DataStore, it pairs **Nothing OS × Swiss Minimalism × Premium Bento** design with real-time on-device short-form feed detection and enforcement.

> **Zero Network. Zero Accounts. Zero Cloud.**  
> Unscroll declares no `INTERNET` permission and never persists raw screen text, captions, usernames, or messages.

---

## Table of Contents

- [Key Capabilities](#key-capabilities)
- [App Tour & Screenshots](#app-tour--screenshots)
- [How It Works — End-to-End Pipeline](#how-it-works--end-to-end-pipeline)
  - [1. Selective Surface Detection](#1-selective-surface-detection)
  - [2. Session & Video Deduplication](#2-session--video-deduplication)
  - [3. Active Friction, Mindful Delay & Hard Blocking](#3-active-friction-mindful-delay--hard-blocking)
  - [4. Strict Anti-Bypass Lock](#4-strict-anti-bypass-lock)
  - [5. Background Ticker, UsageStats Sync & Rollover](#5-background-ticker-usagestats-sync--rollover)
  - [6. Offline Accountability Coach & Verification Honesty](#6-offline-accountability-coach--verification-honesty)
- [Local Storage & Privacy Architecture](#local-storage--privacy-architecture)
- [Permissions](#permissions)
- [Module & Package Structure](#module--package-structure)
- [Tech Stack & Build Configuration](#tech-stack--build-configuration)
- [Building, Testing & Regenerating Screenshots](#building-testing--regenerating-screenshots)
- [Known OS & Platform Limitations](#known-os--platform-limitations)

---

## Key Capabilities

- **Selective Short-Form Tracking**: Separates **Instagram Reels**, **YouTube Shorts**, and **TikTok** feeds from Instagram DMs/Stories/Search, regular YouTube full-length videos (`watch_while` / `next_gen_watch`), and TikTok chat/profiles.
- **Hard Feed Blocker**: Automatically blocks short-form feeds when your daily video/time budget hits zero or during active **No-Scrolling Schedules** (Study Hours, Work Hours, Bedtime, or custom schedules) while keeping DMs, search, and long-form YouTube usable.
- **Mindful Opening Delay**: Displays an optional 5–15s breathing countdown and/or *"How long do you intend to watch?"* (`1m`, `3m`, `5m`, `10m`) prompt upon entering a short-form feed, plus live reminders when your chosen watch intention expires.
- **Strict Anti-Bypass Lock**: Guards pausing tracking, disabling platform monitoring, loosening limits/schedules/friction, deleting history, snoozing popups, and emergency block unlocks behind a **Math Challenge**, **Cooldown Timer** (5–60s), or **SHA-256 4-Digit PIN**.
- **Rich Local Analytics & Bento Dashboard**: Dot-matrix daily counter, 2×2 KPI bento grid, per-platform sparklines, hourly activity bar charts, platform donut breakdown (videos vs. time), peak scrolling window, and 7-day goal adherence tiles.
- **Live 7-Stage Pipeline Diagnostics**: Built-in **Tracking Test Mode** verifies every stage live from target app detection down to SQLite persistence and exports a privacy-safe diagnostic `.txt` report.
- **4 Coach Personalities & Automated Reports**: **Gentle**, **Direct**, **Strict**, and **Roast** coaching modes with daily and weekly accountability snapshots.

---

## App Tour & Screenshots

All screenshots below are rendered directly from the app's Jetpack Compose screens.

### Onboarding & Setup

| Intro Walkthrough | Permission Onboarding |
| :---: | :---: |
| <img src="docs/screenshots/01_intro_walkthrough.png" width="320" alt="Intro Walkthrough" /> | <img src="docs/screenshots/02_onboarding_permissions.png" width="320" alt="Permission Onboarding" /> |
| **4-page interactive onboarding** introducing short-form drift, live counting behavior, intervention tools, and on-device privacy guarantees (can be replayed anytime from Settings). | **5-item permission readiness gate** tracking mandatory **Usage Access** and **Accessibility Service** alongside optional **Notifications**, **Battery Exemption**, and **Display Over Other Apps**. |

After permissions, a first-run **Personalization** flow configures daily video/time limits, max session length, monitored platforms, Study Hours, coach personality, and alert preferences.

---

### Core Tabs: Home, Analytics, Goals & Settings

| Home Dashboard | Analytics |
| :---: | :---: |
| <img src="docs/screenshots/03_home_dashboard.png" width="320" alt="Home Dashboard" /> | <img src="docs/screenshots/04_analytics.png" width="320" alt="Analytics Screen" /> |
| **Home** displays the dot-matrix daily video counter, budget progress bar, 2×2 Bento metrics (Scrolling Time, Over Budget, Sessions, Longest Session), an **Active Friction** status bar, per-platform breakdown cards with sparklines (tap to open Platform Detail), coach feedback, and overall app usage. | **Analytics** filters across **Today**, **7 Days**, **30 Days**, **Yesterday**, or a **Custom Date Range**. Includes an interactive bar chart, a toggleable **Videos / Time** platform donut comparison, Peak Scrolling Time, app-vs-feed ratio, average seconds per video, and recent sessions. |

| Goals & Weekly Progress | Settings Hub |
| :---: | :---: |
| <img src="docs/screenshots/05_goals.png" width="320" alt="Goals Screen" /> | <img src="docs/screenshots/06_settings.png" width="320" alt="Settings Hub" /> |
| **Goals** tracks built-in limits (Daily Video Limit, Daily Time Limit, Max Continuous Session, Study Hours) plus user-created custom platform limits or No-Scrolling Schedules, paired with a 7-day color-coded calendar strip and improvement banner. | **Settings** organizes 11 sub-screens: Permission Manager, Tracking & Platforms, Tracking Diagnostics, Limits & Goals, Friction & Blocking, Accountability Coach, Notifications, Appearance, Data & Privacy, Export & Backup, and About Unscroll. |

---

### Active Friction, Mindful Delay & Anti-Bypass Lock

| Friction & Blocking Settings | Mindful Opening Delay Overlay |
| :---: | :---: |
| <img src="docs/screenshots/07_friction_blocking.png" width="320" alt="Friction and Blocking Settings" /> | <img src="docs/screenshots/08_mindful_delay_overlay.png" width="320" alt="Mindful Opening Delay Overlay" /> |
| Configure the **Hard Feed Blocker** (daily budget & schedule triggers), **Mindful Opening Delay** style (`Breathing`, `Intention`, `Both`) & duration (`5s–15s`), **Strict Anti-Bypass Lock**, and preview overlays immediately. | Appears on fresh entry into Reels, Shorts, or TikTok. Combines a pulsing breathing countdown with a *"How long do you intend to watch?"* selector (`1m`, `3m`, `5m`, `10m`) and a one-tap **Never Mind · Exit Feed** escape button. |

| Hard Feed Blocker Overlay | Strict Anti-Bypass PIN Lock |
| :---: | :---: |
| <img src="docs/screenshots/09_hard_block_overlay.png" width="320" alt="Hard Feed Blocker Overlay" /> | <img src="docs/screenshots/10_anti_bypass_pin_lock.png" width="320" alt="Anti-Bypass PIN Lock" /> |
| Blocks the feed once the daily limit reaches zero or a No-Scrolling Schedule is active. **Back Out of Feed** exits Reels/Shorts back to DMs or regular YouTube without closing the host app. | Protects emergency **5m Unlock** (as well as snoozing popups, pausing tracking, or relaxing rules) with a **4-Digit PIN**, **Math Challenge** (`a × b ± c`), or **Cooldown Timer**. Unlocking settings grants a 3-minute edit window that auto-relocks when leaving Unscroll. |

---

### Diagnostics & Accountability Reports

| Tracking Test Mode (7-Stage Pipeline) | Accountability Reports |
| :---: | :---: |
| <img src="docs/screenshots/11_tracking_diagnostics.png" width="320" alt="Tracking Test Mode" /> | <img src="docs/screenshots/12_accountability_reports.png" width="320" alt="Accountability Reports" /> |
| **Tracking Diagnostics & Test Mode** verifies all 7 stages live (App Detected → Short-Form UI Matched → Scroll Gesture → Video Transition → Counted → Duration Measured → Saved to Room DB) and copies or exports privacy-safe `.txt` diagnostic logs. | **Accountability Reports** summarizes Daily and Weekly totals (short-form vs. general app usage, sessions, longest session, over-budget time, and coach commentary), generated automatically on day rollover or on demand via **Generate**. |

---

## How It Works — End-to-End Pipeline

```
Instagram / YouTube / TikTok UI Events
   │  (TYPE_WINDOW_STATE_CHANGED, TYPE_WINDOW_CONTENT_CHANGED, TYPE_VIEW_SCROLLED)
   ▼
ShortFormAccessibilityService
   ├─► ShortFormDetector (In-memory structural UI classifier)
   │      • Distinguishes Reels / Shorts / TikTok feeds vs. DMs, Profiles, Search, Regular YT
   │      • Marks comment/share bottom-sheets as temporary overlays (pauses counting)
   │      • Computes ephemeral SHA-256 content signature (never stored as raw text)
   ▼
TrackingCoordinator ──► FrictionGuard (Policy Evaluation)
   │                      ├─ Hard Block active? ─► HardFeedBlockCard overlay / Auto-Back + Notification
   │                      └─ Fresh entry?       ─► MindfulOpeningDelayCard + Intention timer
   │
   ├─► ShortFormSessionTracker (Stateful deduplication)
   │      • 1,000 ms minimum dwell between clips
   │      • 450–5,000 ms settled vertical scroll confirmation
   │      • Rejects video loops, UI refreshes, & double counts
   ▼
UnscrollRepository ──► Room SQLite (unscroll_local.db) + DataStore (unscroll_prefs)
   │
   ▲
TrackingForegroundService (1s interactive ticker + UsageStatsHelper sync + Day Rollover)
```

### 1. Selective Surface Detection

`ShortFormAccessibilityService` declares `packageNames` scoped strictly to the four supported package IDs:
- **Instagram**: `com.instagram.android`
- **YouTube**: `com.google.android.youtube`
- **TikTok**: `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`

When an accessibility event fires, `ShortFormAccessibilityService` collects visible view resource IDs, class names, scrollable container flags, and short UI labels in memory (ignoring non-monitored overlays such as Android volume/system bars unless leaving the app) and passes them to `ShortFormDetector.classifySnapshot(...)`:

- **Instagram Reels**: Matches `clips_viewer`, `clips_pager`, `clips_ufi`, or scrollable Reels action clusters while explicitly excluding `direct_inbox` / `direct_thread` (DMs), `story_viewer`, `profile_header`, `search_edit_text`, and `explore_grid`.
- **YouTube Shorts**: Matches `reel_watch`, `reel_player`, `shorts_player`, `reel_recycler`, or Shorts action clusters while explicitly excluding `watch_while`, `next_gen_watch`, `player_fragment`, `search_results`, and `mini_player`.
- **TikTok**: Matches `feed_viewpager`, `aweme_main_feed`, `homepage_hot`, `digg`, or For You/Following action clusters while explicitly excluding `chat_message`, `im_chat`, `inbox_activity`, `profile_header`, and `search_bar`.
- **Temporary Overlays**: Comment drawers and share sheets (`comments_sheet`, `engagement_panel_content`, `comment_panel`, `share_sheet`) set `isTemporaryOverlay = true`, pausing video counting without terminating the active scrolling session.

### 2. Session & Video Deduplication

`ShortFormSessionTracker` prevents inflated counts caused by looping videos, playback controls, or rapid UI recompositions:
1. **Initial Feed Entry**: Counts clip #1 upon confirmed entry into a short-form feed.
2. **Dwell & Settled Scroll Guard**: Subsequent clips require at least `1,000 ms` dwell since the previous counted clip, plus either:
   - a distinct structural SHA-256 content signature (filtered against ~40 generic UI labels and numeric counters, capped at 500 signatures/day in memory) with `>= 450 ms` since scroll start, or
   - a confirmed vertical `TYPE_VIEW_SCROLLED` gesture that settles within `450 ms – 5,000 ms`.
3. **Overlay & Loop Immunity**: Re-rendering identical signatures (`Same video signature (loop/refresh)`) or viewing comments does not increment the counter; returning to a previously seen clip within the same day flags `isRevisited = true`.
4. **Session Finalization**: Leaving the short-form feed (entering DMs/search/long-form YouTube, switching apps, or locking the screen) persists a `ScrollingSessionEntity` record and rolls stats into `DailyPlatformStatEntity` and `HourlyStatEntity`.

### 3. Active Friction, Mindful Delay & Hard Blocking

Implemented in `FrictionGuard`, `TrackingCoordinator`, `InterventionOverlayManager`, and `FrictionOverlayCards`:

- **Hard Feed Blocker**: Checked on feed entry and every 1-second tick. Triggers if `hardFeedBlockerEnabled` is on and either:
  1. an active **No-Scrolling Schedule** matches the current minute-of-day (built-in Study Hours, Work Hours, Bedtime, or enabled custom `NO_SCROLLING_SCHEDULE` goals, supporting midnight-spanning windows like `23:00 – 07:00`), or
  2. daily short-form time or daily video count has reached the user's configured limit.
  - **Clean Exit Without Breaking Host Apps**: When *Display Over Other Apps* is granted, `HardFeedBlockCard` renders a full-focus `TYPE_APPLICATION_OVERLAY` card (`dimAmount = 0.85f`). Tapping **Back Out of Feed** invokes `GLOBAL_ACTION_BACK` for Instagram Reels and YouTube Shorts (dropping the user safely back to IG DMs/Home or regular YouTube) and `GLOBAL_ACTION_HOME` for TikTok. If overlay permission is omitted, Unscroll triggers an automatic back-out (throttled at 1.2s) and sends a high-priority notification.
  - **5-Minute Emergency Unlock**: Grants a temporary `hardBlockBypassUntilMs` window, gated by the configured Anti-Bypass Lock.
- **Mindful Opening Delay**: Runs on fresh entry into a feed when no hard block applies and no active watch intention for that platform is still valid (with a 15s anti-flicker cooldown). Users wait through a 5–15s animated breathing circle (`BREATHING` / `BOTH`) and/or pick a watch intention (`1m`, `3m`, `5m`, `10m`) (`INTENTION` / `BOTH`). When that intention timer expires mid-session, Unscroll alerts the user and prompts them to stop or intentionally extend.
- **Session Interventions**: `InterventionOverlayManager` also enforces continuous-session and video-threshold alerts (`Stop Scrolling`, `Take a Break`, `Continue for 5 Minutes`, `Dismiss`).

### 4. Strict Anti-Bypass Lock

Configurable in **Settings → Friction & Blocking** with four modes (`AntiBypassMode`):
- **Off**: Instant edits and dismissals.
- **Math Challenge**: Generates random two-step mental arithmetic (`a × b ± c = ?`, e.g., `17 × 6 + 11 = ?`) with an on-screen keypad.
- **Cooldown Timer**: Requires holding focus through a 5–60s countdown progress bar before the unlock button activates.
- **4-Digit PIN**: Stored strictly as a salted SHA-256 digest (`"unscroll:<pin>"`) in DataStore; falls back safely to Math Challenge if PIN mode is selected before setting a PIN.

`FrictionGuard.isWeakeningProtectionChange(...)` gates any action that pauses tracking, disables a monitored platform, turns off/weakens the blocker or opening delay, raises daily limits, extends schedules, deletes goals or history, or dismisses/snoozes mid-scroll interventions. Verified unlocks inside Unscroll grant a **3-minute edit session** that automatically re-arms on `Lifecycle.Event.ON_STOP`.

### 5. Background Ticker, UsageStats Sync & Rollover

`TrackingForegroundService` runs as a `specialUse` foreground service (`START_STICKY`) and listens for `ACTION_SCREEN_OFF`, `ACTION_SCREEN_ON`, and `ACTION_USER_PRESENT`. While the screen is interactive, a 1-second coroutine loop calls `TrackingCoordinator.onServiceTick()` to:
- Increment live session elapsed time, trigger continuous-session interventions, and fire newly reached Hard Blocks or watch-intention expirations;
- Cross-check the active foreground package via `UsageStatsHelper` (`UsageEvents`) to finalize sessions if an exit event was missed;
- Sync total daily foreground app usage (`totalAppUsageMs`) from `UsageStatsManager` every ~20 seconds;
- Detect midnight day rollover, finalize any open session, auto-generate **Daily** and **Weekly** `AccountabilityReportEntity` records, dispatch optional report notifications, and prune expired history per the configured retention window (30 / 90 / 365 days or Keep Forever).

`BootCompletedReceiver` restarts `TrackingForegroundService` after `BOOT_COMPLETED` or `MY_PACKAGE_REPLACED`.

### 6. Offline Accountability Coach & Verification Honesty

`AccountabilityCoachEngine` generates context-aware feedback across four personalities (**Gentle**, **Direct**, **Strict**, **Roast**) and three intensities (**Light**, **Balanced**, **Intense**). Crucially, if `UsageStatsManager` shows ≥ 2 minutes of monitored app usage (`totalAppUsageMs >= 120_000 ms`) while `videosToday == 0` and `lastDetectionMs == 0`, Unscroll refuses to claim a false "0 videos" victory—instead surfacing an **unverified tracking warning** linking directly to **Tracking Diagnostics**.

---

## Local Storage & Privacy Architecture

All data resides exclusively in app-private storage:

1. **Room Database (`unscroll_local.db`, `UnscrollDatabase`)**
   - `daily_platform_stats` — Daily video counts, revisited counts, scroll actions, short-form time, total app usage, sessions count, longest session, and over-budget time per `(dateKey, platformId)`.
   - `hourly_stats` — Per-hour video and duration buckets for hourly analytics charts and peak window calculation.
   - `scrolling_sessions` — Individual session start/end timestamps, duration, videos, transitions, scrolls, revisited count, and budget status.
   - `goals` — Built-in limits/schedules synced with preferences plus custom user goals.
   - `diagnostic_logs` — Capped ring buffer (last 200 entries) for pipeline debugging.
   - `accountability_reports` — Snapshots of `DAILY` (`yyyy-MM-dd`) and `WEEKLY` (`YYYY-'W'ww`) summaries.
2. **DataStore Preferences (`unscroll_prefs`)** — User preferences, limits, friction settings, active watch intention state, UI theme (`DARK`, `LIGHT`, `SYSTEM`), dot-matrix toggle, reduced motion, and hashed Anti-Bypass PIN.
3. **JSON Backup & Export** — `UnscrollRepository.exportDataAsJson(...)` and `importDataFromJson(...)` save/restore settings and/or full activity history using Android's Storage Access Framework (`CreateDocument` / `OpenDocument`) with zero broad storage permissions.

---

## Permissions

| Permission | Requirement | Purpose & Fallback |
| :--- | :--- | :--- |
| `PACKAGE_USAGE_STATS` | **Mandatory** | Queries `UsageStatsManager` for foreground app checks and daily total app usage. |
| `BIND_ACCESSIBILITY_SERVICE` | **Mandatory** | Inspects in-memory UI view IDs for IG, YouTube, and TikTok only; enables selective back-out during Hard Blocking. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | **Automatic** | Keeps the screen-aware 1-second session ticker alive (`TrackingForegroundService`). |
| `RECEIVE_BOOT_COMPLETED` | **Automatic** | Restores tracking automatically after device reboot or app update (`BootCompletedReceiver`). |
| `POST_NOTIFICATIONS` | **Optional** | Delivers threshold alerts, fallback block/delay alerts, and daily/weekly accountability reports. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | **Optional** | Prevents OEM battery savers from killing background tracking. |
| `SYSTEM_ALERT_WINDOW` | **Optional** | Renders Mindful Opening Delay, Hard Feed Blocker, and "Still scrolling?" overlays over feeds; falls back to notifications + back-out if denied. |

---

## Module & Package Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host activity & notification deep-link routing
├── UnscrollApplication.kt           # Holds UnscrollDatabase, UnscrollRepository, TrackingCoordinator
├── coach/
│   └── AccountabilityCoachEngine.kt # Offline coaching copy (Gentle / Direct / Strict / Roast)
├── data/local/
│   ├── Entities.kt                  # Room entities (stats, hourly, sessions, goals, logs, reports)
│   ├── UnscrollDao.kt               # Reactive Flow & transactional Room queries
│   ├── UnscrollDatabase.kt          # Room database singleton
│   ├── PreferencesDataStore.kt      # Typed DataStore Preferences wrapper
│   └── UnscrollRepository.kt        # Stats aggregation, goal sync, retention cleanup, JSON backup
├── model/
│   └── DomainModels.kt              # Enums (ShortFormPlatform, AntiBypassMode, OpeningDelayMode, etc.)
├── tracking/
│   ├── ShortFormAccessibilityService.kt # Scoped AccessibilityService + back/home enforcement
│   ├── ShortFormDetector.kt         # Structural feed vs. non-feed classifier
│   ├── ShortFormSessionTracker.kt   # Dwell, scroll & signature deduplication state machine
│   ├── TrackingCoordinator.kt       # Central orchestrator connecting detection, friction, & DB
│   ├── TrackingForegroundService.kt # Screen-aware specialUse service + UsageStats sync
│   ├── InterventionOverlayManager.kt# WindowManager Compose overlay lifecycle & priority queue
│   ├── FrictionOverlayCards.kt      # Mindful Delay, Hard Block, PIN/Math/Cooldown UI components
│   ├── AccountabilityNotifier.kt    # Notification channels & alert dispatchers
│   ├── UsageStatsHelper.kt          # UsageStatsManager queries
│   ├── PermissionChecker.kt         # Permission evaluation & system settings intents
│   └── BootCompletedReceiver.kt     # Boot/package-replace recovery
├── ui/
│   ├── UnscrollApp.kt               # Type-safe Compose Navigation + adaptive Bar/Rail + Dialogs
│   ├── UnscrollViewModel.kt         # StateFlows, analytics aggregation, anti-bypass gate
│   ├── components/                  # BentoCard, charts, dot-matrix counters, platform badges
│   ├── screens/                     # Home, Analytics, Goals, Settings, Friction, Onboarding, Reports
│   └── theme/                       # Nothing OS × Swiss Minimalism palette, typography & shapes
└── util/
    ├── DateUtils.kt                 # Date keys, week windows, duration & minute-of-day formatting
    └── FrictionGuard.kt             # Blocking rules, schedules, PIN SHA-256 hashing, math challenges
```

---

## Tech Stack & Build Configuration

- **Application ID**: `com.aistudio.unscroll.qwmzpk` (`namespace = "com.example"`)
- **Android SDK**: `minSdk = 24` · `targetSdk = 36` · `compileSdk = 36`
- **Language & UI**: Kotlin · Jetpack Compose (Material 3) · Navigation Compose
- **Typography**: Bundled local `.ttf` fonts (`Doto` dot-matrix display, `Space Grotesk` headings, `Inter` body, `JetBrains Mono` telemetry)
- **Persistence & Concurrency**: AndroidX Room (`2.7.0` + KSP) · DataStore Preferences (`1.1.7`) · Kotlin Coroutines & Flow
- **Testing**: JUnit 4 · Robolectric (`4.16.1`) · Jetpack Compose UI Test

---

## Building, Testing & Regenerating Screenshots

Use `gradle` directly from the project root:

```bash
# Build debug APK
gradle :app:assembleDebug

# Run all unit & Robolectric Compose UI tests
gradle :app:testDebugUnitTest

# Regenerate all 12 README screenshots into docs/screenshots/
gradle :app:testDebugUnitTest --tests "com.example.ScreenshotCaptureTest"
```

---

## Known OS & Platform Limitations

1. **Vendor UI / Obfuscation Changes**: Instagram, YouTube, and TikTok periodically update resource view IDs or accessibility node structures. Detection heuristics are isolated in `ShortFormDetector.kt` and `ShortFormSessionTracker.kt` for straightforward updates, and **Tracking Test Mode** helps diagnose mismatches on device.
2. **Android 13+ Restricted Settings (Sideloaded APKs)**: When installed outside Google Play on Android 13+, the system blocks enabling the Accessibility Service until the user taps **⋮ → Allow restricted settings** inside Android App Info for Unscroll.
3. **OEM Background Management**: Aggressive manufacturer power managers (e.g., HyperOS/MIUI, ColorOS/FuntouchOS, OneUI) may throttle or terminate background services unless **Unrestricted Background** (battery optimization exemption) is granted.
4. **Live Enforcement Verification**: All core detection rules, friction state machines, persistence, and UI flows are covered by 26+ unit and Robolectric tests, while real-world Accessibility and `WindowManager` overlay behavior inside third-party apps must be verified on a physical Android device or emulator.
