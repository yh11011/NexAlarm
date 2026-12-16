<p align="center"><b>English</b> | <a href="README.zh-TW.md">繁體中文</a></p>

<p align="center"><img src="website/logo-full.png" alt="NexAlarm" width="320"></p>

<h3 align="center">A reliability-first Android alarm clock: schedule groups, recurring alarms, focus mode, and AI integration</h3>

<p align="center">
  <a href="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml"><img alt="Android CI" src="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white">
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/License-MIT-blue.svg"></a>
</p>

<p align="center">
  <a href="http://nex11.me/NexAlarm/">Website</a> ·
  <a href="#getting-started">Getting started</a> ·
  <a href="docs/ARCHITECTURE.md">Architecture</a> ·
  <a href="TESTING.md">Testing</a> ·
  <a href="https://github.com/yh11011/NexAlarm/issues/new?template=bug_report.yml">Report an issue</a>
</p>

---

## Overview

NexAlarm is more than an alarm CRUD demo. It tackles the hard parts of alarm engineering: Doze mode, process death, exact-alarm permission, reboot recovery, and honest user-facing fallbacks when the OS cannot guarantee on-time delivery.

> **Distribution status (current version `1.2.0-beta.3`)**
> The existing `v1.0.0-beta` asset is a historical debug build and is not presented as a verified release. A public download will return after the signed-release workflow and device verification are complete. See [Releasing](docs/RELEASING.md).

## Features

| Area | Description |
| --- | --- |
| ⏰ Alarms | One-time and weekday-recurring alarms; snooze, volume, vibration-only mode |
| 📁 Schedule groups | Organize alarms into groups (folders); enable/disable or duplicate a whole group; protected system groups |
| 🎯 Exact scheduling | Prefers `setAlarmClock()`; on Android 12+ without exact-alarm access, explicitly falls back to `setAndAllowWhileIdle()` and tells the user |
| 🔁 Auto recovery | Reschedules after reboot, app upgrade, and timezone change |
| 🛡️ Reliability checks | In-app checks and advice for notifications, exact alarms, full-screen intents, battery optimization |
| 🧘 Meeting / focus mode | Quick Settings tile and focus schedules that adjust today's alarms without changing system DND |
| ⏱️ Timer / stopwatch | Built-in timer and stopwatch with live-activity notifications |
| 🧩 Home-screen widget | Desktop clock widget with multiple layout modes |
| 🔗 Deep links | `nexalarm://add`, `delete`, `toggle_folder` for automation tools |
| 🤖 AI / MCP | Premium: cloud alarms, per-phone scheduling reports, sync diagnostics. See [MCP docs](docs/mcp/README.md) |
| 🎨 Look & locale | Traditional Chinese / English, light / dark, theme packs, selectable time zone |
| ☁️ Account & cloud | Optional account, cloud sync, Crashlytics, Google Play Billing |
| ⬆️ In-app updates | Beta update check, verified download, install confirmation |

## Alarm flow

```mermaid
flowchart LR
    UI["Compose UI / ViewModel"] --> Repo["Repository + Room"]
    Repo --> Sched["AlarmScheduler"]
    Sched -->|"setAlarmClock / fallback"| AM["AlarmManager"]
    AM --> Rcv["AlarmReceiver"]
    Rcv --> Svc["Foreground AlarmService"]
    Svc --> Ring["AlarmRingingActivity<br/>full-screen notification"]
    Boot["BootReceiver<br/>boot / upgrade / timezone"] --> Sched
    Sync["AlarmSyncWorker<br/>cloud sync"] --> Repo
```

## Project structure

```text
app/src/main/java/com/nexalarm/app/
├── data/        Room database, repositories, sync, settings, auth
├── ui/          Compose screens, components, theme
├── viewmodel/   Alarm / Folder / Timer / Stopwatch ViewModels
├── service/     AlarmService, meeting tile, timer & stopwatch live activities
├── receiver/    AlarmReceiver, BootReceiver, FocusModeReceiver
├── worker/      WorkManager cloud sync
├── widget/      Desktop clock widget
├── update/      In-app updates
└── util/        Scheduler, time math, reliability checks, deep links, billing
```

Stack: Kotlin, Jetpack Compose + Material 3, MVVM, Room (schema v9), AlarmManager, WorkManager, Firebase (optional). See [ARCHITECTURE.md](docs/ARCHITECTURE.md) and [PROJECT_MAP.md](PROJECT_MAP.md).

## Getting started

**Requirements:** JDK 17 and an Android SDK that can compile API 36. The app supports Android 8.0 (API 26) and above.

```powershell
.\gradlew.bat :app:assembleDebug        # build the debug APK
.\gradlew.bat :app:lintDebug            # Android lint
.\gradlew.bat :app:testDebugUnitTest    # JVM unit tests
.\gradlew.bat :app:installDebug         # in-place update (preserves user data)
```

On macOS/Linux use `./gradlew`. Firebase-enabled builds use `app/google-services.json`; never commit private credentials or signing material.

> [!WARNING]
> `:app:connectedDebugAndroidTest` must **only** run on an emulator or a dedicated empty test device — never on a personal phone, since it can wipe or mutate alarms and data. On physical devices use only in-place updates (`installDebug` / `adb install -r`).

## Deep link example

```powershell
# Quote URIs containing & in PowerShell
adb shell am start -a android.intent.action.VIEW -d "nexalarm://add?..."
```

See [DeepLinkHandler.kt](app/src/main/java/com/nexalarm/app/util/DeepLinkHandler.kt) for the parameters.

## Reliability verification

The repository defines 14 instrumented scenarios: screen-off, locked device, synthetic Doze, process kill, kill-9, DND, Battery Saver, silent/vibration modes, concurrent alarms, alarm-queue inspection, and long idle.

| Level | What is observed |
| --- | --- |
| Level 0 | The broadcast receiver fired |
| Level 1 | The foreground service and sound/vibration path ran |
| Level 2 | Timing, service lifetime, crash, volume, and notification/full-screen checks met the threshold |

Failures are classified as missed, late, silent, crashed, or system-delayed. These are **test definitions, not a claim that every scenario passes**; the March 2026 exploratory runs contain early triggers and false rings and are treated as diagnostic evidence. See [TESTING.md](TESTING.md) and [archived results](docs/testing/results/README.md).

## Verified vs. not yet verified

| ✅ Confirmed in this repository | ⏳ Not yet established |
| --- | --- |
| CI requires lint, unit tests, and debug assembly | A clean rerun of all 14 scenarios on the current commit |
| 14 reliability scenarios exist in test source | A multi-device / OEM matrix (vendor battery management) |
| Exact/inexact scheduling branches, boot receiver, foreground service, and Room migrations are in source | A signed beta APK with published checksum |
| Historical device results are preserved with their failures | Google Play review and store release |
| | End-to-end verification of account, sync, billing, and Crashlytics |

## AI-assisted development

NexAlarm uses AI tools to accelerate implementation, review, documentation, and debugging. Output is not assumed correct: changes are checked against Android behavior, reviewed in source, and validated with lint, tests, CI, and physical-device testing where needed. Known gaps are documented. **AI-assisted development, human-verified engineering.**

## Documentation

- [Architecture](docs/ARCHITECTURE.md) · [Releasing](docs/RELEASING.md) · [Roadmap](docs/ROADMAP.md)
- [Testing](TESTING.md) · [MCP integration](docs/mcp/README.md) · [Engineering journey](docs/ENGINEERING_JOURNEY.md)
- [Firebase setup](FIREBASE_SETUP.md) · [Privacy policy](PRIVACY_POLICY.md) · [Changelog](CHANGELOG.md)

## Contributing & security

Small, evidence-backed pull requests are welcome; read [CONTRIBUTING.md](CONTRIBUTING.md) first. Report vulnerabilities privately per [SECURITY.md](SECURITY.md).

## License

Licensed under the [MIT License](LICENSE).
