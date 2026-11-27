# NexAlarm Project Map

> Fast navigation for Codex. Verify task-relevant details against the current source and device.

## Product

NexAlarm is a Kotlin Android alarm application for dependable one-time, recurring, grouped, and context-sensitive schedules. The primary product outcome is that users can configure complex schedules and trust alarms to survive background restrictions and device restarts.

## Technical Foundation

- Kotlin 2.2.10, Android Gradle Plugin 9.3.1, Gradle 9.7.0.
- Jetpack Compose and Material 3 UI using ViewModel and repository patterns.
- Room 2.8.4 for persistence; Android `AlarmManager`, receivers, and foreground services for delivery.
- Minimum SDK 26, compile/target SDK 36, package `com.nexalarm.app`.

## Repository Navigation

| Path | Responsibility | Read when |
|---|---|---|
| `app/src/main/java/com/nexalarm/app/MainActivity.kt` | App entry and Deep Links | Changing navigation or URI flows |
| `app/src/main/java/com/nexalarm/app/data/` | Entities, Room database, repositories | Changing stored alarms or folders |
| `app/src/main/java/com/nexalarm/app/ui/` | Compose screens, components, themes | Changing user-visible behavior |
| `app/src/main/java/com/nexalarm/app/viewmodel/` | UI state and orchestration | Changing screen logic |
| `app/src/main/java/com/nexalarm/app/util/AlarmScheduler.kt` | Alarm scheduling policy | Changing trigger behavior |
| `app/src/main/java/com/nexalarm/app/receiver/` | Alarm and boot events | Changing delivery or rescheduling |
| `app/src/main/java/com/nexalarm/app/service/` | Ringing, meeting-mode, and timer/stopwatch live notification services | Changing sound, vibration, foreground behavior, or notification controls |
| `app/src/test/` | JVM regression tests | Changing domain or state logic |
| `app/src/androidTest/` | Device and reliability tests | Changing Android runtime behavior |

## Core Flow

`user or Deep Link -> ViewModel/repository -> Room -> AlarmScheduler -> AlarmManager -> AlarmReceiver -> AlarmService/AlarmRingingActivity -> dismiss or snooze -> reschedule`

## Commands

| Purpose | Command | Evidence of success |
|---|---|---|
| Unit tests | `.\gradlew.bat :app:testDebugUnitTest --console=plain` | Test task succeeds |
| Lint | `.\gradlew.bat :app:lintDebug --console=plain` | No blocking lint errors |
| Debug build | `.\gradlew.bat :app:assembleDebug --console=plain` | Debug APK is produced |
| Install | `.\gradlew.bat :app:installDebug --console=plain` | Target device accepts APK |
| Device tests | `.\gradlew.bat :app:connectedDebugAndroidTest --console=plain` | Relevant device tests pass |

## Risk Areas and Boundaries

- Exact-alarm permission, full-screen intent, notification permission, battery optimization, Doze, reboot, OEM behavior, and Android version differences require runtime evidence.
- A successful build does not prove that an alarm rings or that a Launcher widget behaves correctly.
- PowerShell can truncate unprotected Deep Link query parameters containing `&`.
- Never commit `local.properties`, signing material, secrets, APKs, local databases, or generated reports.

## Verification Metadata

- Last map verification: 2026-08-15.
- Verified from: current `README.md`, Gradle version catalog, repository guidelines, and source layout.
- Runtime state is intentionally not claimed by this map; re-check the connected device for each device task.
