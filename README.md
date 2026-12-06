# MindfulPace

An offline-first native Android app built with Kotlin and Jetpack Compose for mindful eating based on Wondr Health principles:

- **10-5-10 Meal Timer**: Three-phase sanctuary UI (10 min Eat Slowly → 5 min Mindful Pause → 10 min Mindful Finish) powered by a `ForegroundService` (`FOREGROUND_SERVICE_SPECIAL_USE`) anchored to `SystemClock.elapsedRealtime()`, with programmatic singing-bowl chimes (`AudioTrack`), gentle haptics, and post-meal quick logging.
- **Hourly Hunger Check-Ins (8 AM – 6 PM)**: 1–2 tap frictionless logging on the 0–5 hunger scale (highlighting ideal start/stop zones 2–3) plus quiet top-of-the-hour WorkManager reminders that skip hours already logged.
- **Hydration Pacing**: `+8 oz` / `+16 oz` / Undo logging, animated progress bar, linear 8 AM – 8 PM smart pace cues, and a notification with an inline `+8 oz` action handled directly by a `BroadcastReceiver`.
- **History & Local Backup**: 7-Day Snapshot, daily hunger timelines, configurable settings, Light/Dark/System Zen Material 3 themes, and 100% offline JSON export/import via Android Storage Access Framework.

## Debug APK

A prebuilt debug APK is included at [`apk/MindfulPace-debug.apk`](apk/MindfulPace-debug.apk).

## Build Locally

```bash
./gradlew assembleDebug testDebugUnitTest
```
