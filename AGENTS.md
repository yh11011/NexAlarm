# Repository Guidelines

## Project Structure & Module Organization

NexAlarm is a Kotlin Android module using Jetpack Compose, Room, and Material 3. Production code is in `app/src/main/java/com/nexalarm/app/`: use `data/` for persistence, `ui/` for Compose, `viewmodel/` for state, `service/` and `receiver/` for Android components, and `util/` for helpers. Resources live in `app/src/main/res/`; update `AndroidManifest.xml` with related component changes. JVM tests mirror packages under `app/src/test/`; device and reliability tests are under `app/src/androidTest/`.

## Build, Test, and Development Commands

Use the Gradle wrapper from the repository root on Windows:

```powershell
.\gradlew.bat :app:assembleDebug                 # build the debug APK
.\gradlew.bat :app:lintDebug                     # run Android lint
.\gradlew.bat :app:testDebugUnitTest             # run JVM unit tests
.\gradlew.bat :app:installDebug                  # install on a connected device
.\gradlew.bat :app:connectedDebugAndroidTest     # run instrumented tests
```

CI uses JDK 17 and runs lint, unit tests, and a debug build. Run the narrowest relevant command while iterating, then run the first three before review. `connectedDebugAndroidTest` needs an emulator or USB-debuggable device; see `TESTING.md` for the alarm reliability matrix.

## Coding Style & Naming Conventions

Follow existing Kotlin and Compose patterns: four-space indentation, trailing commas where used nearby, and small functions with explicit names. Use `PascalCase` for classes, composables, and test classes; use `camelCase` for functions, properties, and locals. Name screens with `Screen`, ViewModels with `ViewModel`, and tests `<Subject>Test`. Prefer immutable state and keep UI logic out of receivers, services, and repositories. Android lint is the enforced static-analysis tool.

## Testing Guidelines

Add focused JUnit tests for scheduler, policy, repository, or UI-state behavior in `app/src/test`; use names like `returnsNextWeekdayForPastOneTimeAlarm`. Put database, UI automation, and real alarm behavior tests in `app/src/androidTest`. Run them on a device when changing alarms, permissions, boot handling, widgets, or notifications. No coverage threshold is configured; add regression coverage for each behavior change.

## Commit & Pull Request Guidelines

Recent commits use concise imperative subjects, for example `add reliable desktop clock widget` and `reduce lint warnings`. Keep commits focused; do not mix generated APKs, local databases, test reports, or unrelated documentation with source changes. Pull requests should state the user-visible effect, list commands and results, link the issue when available, and include screenshots or device evidence for Compose, widget, or launcher changes. Call out device-only or release-only validation left untested.

## Security & Configuration

Never commit keys, signing material, or production Firebase credentials. Treat `local.properties` as machine-specific, keep `google-services.json` changes intentional, and carefully review permission, exported-component, deep-link, and exact-alarm changes.

## Native ADB Verification

Use the installed `adb` CLI directly; no ADB MCP is required. For alarm, notification, widget, permission, boot, or background changes, separate source-build evidence from installed-APK evidence and test the relevant real-device path. Useful checks include `adb devices -l`, `adb shell dumpsys package com.nexalarm.app`, `adb shell dumpsys alarm`, filtered `adb logcat`, screenshots, and UI hierarchy dumps. Quote or encode Deep Link URIs containing `&` so PowerShell does not truncate parameters. Remove test alarms and restore any battery, Doze, DND, volume, or device state changed during verification.
