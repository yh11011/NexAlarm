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
| `app/src/main/java/com/nexalarm/app/util/LiveUpdateSpec.kt` | Pure Kotlin Android 16 Live Updates chip text and timer progress policy | Changing island chip formatting, progress throttling, or SDK_INT_FULL formatting |
| `app/src/main/java/com/nexalarm/app/util/LiveUpdateNotificationBridge.kt` | Exception-isolated Android 16 Live Updates bridge and delayed NexAlarmIsland diagnostics | Changing promoted notification behavior, ProgressStyle, or island diagnostics |
| `app/src/main/java/com/nexalarm/app/receiver/` | Alarm and boot events | Changing delivery or rescheduling |
| `app/src/main/java/com/nexalarm/app/service/` | Ringing, meeting-mode, and timer/stopwatch live notification services | Changing sound, vibration, foreground behavior, or notification controls |
| `app/src/main/java/com/nexalarm/app/widget/` | Home screen stackable widget cards (clocks, flip clock, next alarm, alarm list, group/focus, timer/nap), glassmorphic config UI, and zero-level action receiver | Changing home screen widgets, HyperOS/One UI card stacking, or widget appearance/actions |
| `app/src/test/` | JVM regression tests | Changing domain or state logic |
| `app/src/androidTest/` | Device and reliability tests | Changing Android runtime behavior |
| `scripts/publish_local_release.sh` | Self-hosted alarm.nex11.me release packaging | Publishing local signed APKs |
| `promo/video/` | Remotion 4 60fps 運鏡模板引擎與示範宣傳片（9:16 & 16:9, 60fps, 120 BPM，含 `promo/video/src/motion/`、`promo/video/src/templates/`、`promo/video/MOTION_TEMPLATE_GUIDE.md`） | 更新宣傳片運鏡、轉場、場景母版或套版製作新片 |
| `promo-video/` | Remotion promo & Reels video workspace with audio/screenshot pipeline | Updating Reels or alternate promo cuts |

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

- Last map verification: 2026-12-30.
- Verified from: current `README.md`, Gradle version catalog, repository guidelines, and source layout.
- Runtime state is intentionally not claimed by this map; re-check the connected device for each device task.

## Recent Release Notes

- 2026-12-30（可靠度／同步／前景服務／小工具防護與 60fps 宣傳片模板引擎）：新增純 Kotlin 策略與單元測試——`ScheduleSyncPolicy`（常規／貪睡 PendingIntent 隔離、帳本有效版號與補排決策）、`SyncLifecyclePolicy`（401 清授權、取消註冊失敗重試、未登入短路同步）、`LiveActivityForegroundPolicy`（Android 12+ 計時／碼錶前景服務啟動預檢與早退契約）、`AlarmCoalescingPolicy`（重疊鬧鐘置換與響後處置狀態機）、`WidgetRefreshPolicy`（API 35+ 預覽去重與無小工具短路刷新）；移除未使用的 `RepeatAlarmScreen.kt`、`SingleAlarmScreen.kt` 與 `AlarmSyncHelper.kt`；`promo/video/` 升級為 Remotion 4 60fps / 120 BPM 運鏡模板引擎並新增 `website/promo/index.html` 預覽頁；同步更新 `README.md` 與 `README.zh-TW.md`。

- 2026-12-22（首頁啟動、條列式設定頁與啟用狀態分組；`1.2.0-beta.7` / `versionCode 83`）：預設啟動頁改為 `home`（`AppNavigation.kt`）；`SettingsScreen.kt` 重構為預設收合的分組條列式清單（鬧鐘可靠性／專注模式支援行內展開預覽、專注快速開關與獨立子頁 `settings/reliability`、`settings/focus_mode`；語言改下拉選單；同步狀態與更新支援展開檢視）；`ScheduleGroupPlanner` 新增 `standaloneAlarms`、`groupAlarms`、`partitionAlarmsByEnabled`、`partitionFoldersByEnabled`，並統一套用於 `HomeScreen`、`AlarmScreen`（單次／多次排除使用者群組鬧鐘）與 `FolderManageScreen` 的「啟用中／未啟用」分組；修正 `website/index.html` `.hero p`／`h2` 行高並簽章發佈 `NexAlarm-v1.2.0-beta.7.apk`。
- 2026-12-22（Pro 按日期排程與月曆）：Room 升至 v12（新增 `AlarmEntity.scheduledDates` 與 `FolderEntity.autoScheduleMode`、`autoActiveDates` 及 `MIGRATION_11_12`）；實作 Pro 專屬 Google 日曆風格月曆頁（`CalendarScreen` + `CalendarSchedulePlanner` 智慧降噪）並將 Pro 底部導覽收斂為 4 格（`鬧鐘｜日曆｜行程群組｜計時`，免費版維持原貌）；鬧鐘編輯與群組自動排程支援「依星期｜指定日期」互斥切換；同步協議與 MCP 升至 `capabilities=4`（支援多日期 `dates`、31 筆批次、群組日期排班 `set_group_schedule_dates` 與歷史月保留）。
- 2026-12-22：新增 `promo/video/` Remotion 4 程式化宣傳片專案（與 Gradle 隔離），完成主版 32 秒雙比例（9:16 / 16:9、30fps、120 BPM 靜音版）、繁英雙語設定檔、`lint-copy`/`verify` 自動驗證與 `LYRIA_CUES.md` 配樂節拍提示表。
- 2026-12-22：Room 升至 v11（新增群組 `autoScheduleEnabled`、`autoActiveDays`、`autoLastEvaluatedAt` 與 `MIGRATION_10_11`），實作 `FolderScheduleEngine`／`FolderScheduleController`／`FolderScheduleReceiver` 星期自動開關與響鈴前雙重防護；修復專注模式提早觸發寬限與排程續約（`FocusModeScheduler`／`FocusScheduleEngine`／`FocusModeReceiver`）；新增「墨韻三境」三套差異化館藏水墨全景主題（`pack_ink_song`、`pack_ink_night`、`pack_ink_gallery`）；版本升為 `1.2.0-beta.6`（`versionCode 82`）。
- 2026-12-10：啟用 alarm.nex11.me/downloads/ 正式簽章 APK 直接分發與 `scripts/publish_local_release.sh`，`UpdatePolicy` 支援本站下載來源並更新線上下載頁與 3 步安裝引導。
- 2026-12-08：Room 升至 v10（新增資料夾跨裝置同步欄位與 `MIGRATION_9_10`），支援 MCP 複合／群組指令（`capabilities=3`）與群組總開關排程連動；版本升為 1.2.0-beta.1（versionCode 4）。
