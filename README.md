<p align="center"><a href="README.md">中文</a> | <a href="README.zh-TW.md">繁體中文完整版</a></p>

<p align="center"><img src="website/logo-full.png" alt="NexAlarm" width="320"></p>

<h3 align="center">以可靠度為核心的 Android 鬧鐘：排程群組、週期鬧鐘、專注模式與 AI 整合</h3>

<p align="center">
  <a href="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml"><img alt="Android CI" src="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white">
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/License-MIT-blue.svg"></a>
</p>

<p align="center">
  <a href="http://nex11.me/NexAlarm/">網站</a> ·
  <a href="#快速開始">快速開始</a> ·
  <a href="docs/ARCHITECTURE.md">系統架構</a> ·
  <a href="TESTING.md">可靠度測試</a> ·
  <a href="https://github.com/yh11011/NexAlarm/issues/new?template=bug_report.yml">回報問題</a>
</p>

---

## 專案總覽

NexAlarm 不只是鬧鐘增刪改查範例，它正面處理鬧鐘工程最困難的部分：Doze 休眠模式、程序被殺、精準鬧鐘權限、重開機復原，以及當作業系統無法保證準時觸發時誠實告知使用者降級狀態。

> **發布狀態（目前版本 `1.2.0-beta.7`，`versionCode 83`）**
> 既有的 `v1.0.0-beta` 檔案是歷史 debug 建置，不作為已驗證發布版本。正式簽章 APK 須透過 [發布流程](docs/RELEASING.md) 或 `scripts/publish_local_release.sh` 簽章與校驗後再行分發。

## 功能特色

| 面向 | 說明 |
| --- | --- |
| ⏰ 鬧鐘與日曆 | 單次、每週重複與 Pro 指定日期排程（`CalendarScreen` 月曆檢視與智慧降噪）；貪睡、音量、僅震動、重疊鬧鐘置換與響後處置狀態機（`AlarmCoalescingPolicy`） |
| 📁 排程群組 | 依群組（資料夾）整理鬧鐘；一鍵啟停或複製整組、啟用中／未啟用分組、總開關排程連動；依星期或指定日期自動排程（含響鈴前雙重防護）與系統保護群組 |
| 🎯 精準排程 | 優先使用 `setAlarmClock()`；Android 12+ 缺精準權限時明確降級為 `setAndAllowWhileIdle()` 並提示使用者；常規排程與貪睡 `PendingIntent` 隔離與帳本一致（`ScheduleSyncPolicy`） |
| 🔁 自動復原 | 重開機、App 升級、精準鬧鐘權限變更與時區變更後自動重新排程 |
| 🛡️ 可靠度檢查 | 首頁啟動與預設收合的分組條列式設定頁，內建可靠度／專注模式行內預覽與獨立子頁，檢查通知、精準鬧鐘、全螢幕意圖與電池最佳化 |
| 🧘 會議／專注模式 | 快速設定圖塊與專注自動排程，可在不動系統勿擾的情況下調整當日鬧鐘 |
| ⏱️ 計時器／碼表與 Live Updates | 內建計時器與碼表，支援 Android 16 Live Updates 即時動態通知（`LiveUpdateSpec` / `LiveUpdateNotificationBridge`）與 Android 12+ 前景服務早退保護（`LiveActivityForegroundPolicy`） |
| 🧩 桌面小工具 | 可堆疊多模式桌面時鐘、翻頁時鐘、下一個鬧鐘、鬧鐘清單、群組／專注與計時／小睡卡片；支援 API 35+ 預覽去重與無小工具短路刷新（`WidgetRefreshPolicy`） |
| 🔗 Deep Link | 支援 `nexalarm://add`、`delete`、`toggle_folder` 供自動化工具呼叫 |
| 🤖 AI / MCP | Premium：雲端鬧鐘、批次／群組／指定日期排程（`capabilities=4`）、各手機排程回報、同步診斷與生命週期防護（`SyncLifecyclePolicy`），詳見 [MCP 文件](docs/mcp/README.md) |
| 🎨 外觀與語系 | 繁體中文／英文、深淺色、主題包（「墨韻三境」三套水墨全景主題等）與自訂時區 |
| ☁️ 帳號與雲端 | 選用帳號登入、雲端同步、Crashlytics 與 Google Play Billing |
| ⬆️ App 內更新 | Beta 更新檢查、驗簽下載與安裝確認 |
| 🎬 宣傳片工作區 | `promo/video/` Remotion 4 60fps / 120 BPM 運鏡模板引擎與示範宣傳片（與 Gradle 建置隔離） |

## 鬧鐘流程

```mermaid
flowchart LR
    UI["Compose UI / ViewModel"] --> Repo["Repository + Room"]
    Repo --> Sched["AlarmScheduler"]
    Sched -->|"setAlarmClock / fallback"| AM["AlarmManager"]
    AM --> Rcv["AlarmReceiver"]
    Rcv --> Svc["Foreground AlarmService"]
    Svc --> Ring["AlarmRingingActivity<br/>全螢幕通知"]
    Boot["BootReceiver<br/>開機 / 升級 / 時區"] --> Sched
    Sync["AlarmSyncWorker<br/>雲端同步"] --> Repo
```

## 專案結構

```text
app/src/main/java/com/nexalarm/app/
├── data/        Room 資料庫（schema v12）、repositories、同步與生命週期策略、設定、驗證
├── ui/          Compose 畫面（首頁、鬧鐘、月曆、群組、計時工具、條列式設定）、元件、主題包
├── viewmodel/   Alarm / Folder / Timer / Stopwatch ViewModels
├── service/     AlarmService、會議圖塊、計時器／碼表即時動態與前景服務策略
├── receiver/    AlarmReceiver、BootReceiver、FocusModeReceiver、FolderScheduleReceiver
├── worker/      WorkManager 雲端同步
├── widget/      可堆疊桌面時鐘／鬧鐘／群組／計時小工具與刷新策略
├── update/      App 內更新
└── util/        排程器、重疊鬧鐘狀態機、群組自動排程、Live Updates 橋接、Deep Link、計費

promo/video/     Remotion 4 60fps / 120 BPM 運鏡模板引擎與宣傳片專案（與 Gradle 隔離）
promo-video/     Reels 與備選宣傳片工作區
website/         官方介紹頁與宣傳片預覽頁（website/promo/）
```

技術棧：Kotlin 2.2.10、AGP 9.3.1、Gradle 9.7.0、Jetpack Compose + Material 3、MVVM、Room 2.8.4（schema v12，`MIGRATION_1_2` … `MIGRATION_11_12`）、AlarmManager、WorkManager、Firebase（選用）。詳見 [ARCHITECTURE.md](docs/ARCHITECTURE.md) 與 [PROJECT_MAP.md](PROJECT_MAP.md)。

## 快速開始

**環境需求：** JDK 17 與可編譯 API 36 的 Android SDK；支援 Android 8.0（API 26）以上。

```powershell
.\gradlew.bat :app:assembleDebug        # 建置 debug APK
.\gradlew.bat :app:lintDebug            # Android lint
.\gradlew.bat :app:testDebugUnitTest    # JVM 單元測試
.\gradlew.bat :app:installDebug         # 原地覆蓋更新（保留使用者資料）
```

macOS／Linux 請改用 `./gradlew`。啟用 Firebase 的建置使用 `app/google-services.json`；嚴禁提交私人憑證或簽章材料。

> [!WARNING]
> `:app:connectedDebugAndroidTest` **僅能**於模擬器或專用空白測試機執行——嚴禁在個人手機執行，以免清空或改動鬧鐘與資料。實體手機一律只允許原地更新（`installDebug` / `adb install -r`）。

## Deep Link 範例

```powershell
# PowerShell 中含 & 的 URI 須加上引號
adb shell am start -a android.intent.action.VIEW -d "nexalarm://add?..."
```

參數詳見 [DeepLinkHandler.kt](app/src/main/java/com/nexalarm/app/util/DeepLinkHandler.kt)。

## 可靠度驗證

儲存庫定義了 14 個儀表化情境：螢幕關閉、裝置鎖定、模擬 Doze、程序被殺、`kill-9`、勿擾、省電、靜音／震動模式、同時鬧鐘、鬧鐘佇列檢查與長時間閒置。

| 等級 | 觀察項目 |
| --- | --- |
| Level 0 | 廣播 receiver 已觸發 |
| Level 1 | 前景服務與音效／震動路徑已執行 |
| Level 2 | 延遲、服務存活時間、無崩潰、音量與通知／全螢幕檢查皆達標 |

失敗分類包含漏響、遲響、無聲、崩潰與系統延遲。這些是**測試定義，不代表所有情境皆已通過**；2026 年 3 月探索性測試包含提早觸發與誤響，僅作診斷證據。詳見 [TESTING.md](TESTING.md) 與[封存結果](docs/testing/results/README.md)。

## 已驗證 vs. 尚未驗證

| ✅ 本儲存庫已確認 | ⏳ 尚未建立實證 |
| --- | --- |
| CI 強制執行 lint、單元測試與 debug 建置 | 目前 commit 下全數 14 情境的乾淨重跑 |
| 測試原始碼含 14 個可靠度情境 | 多裝置／OEM 矩陣（各廠牌電池管理） |
| 原始碼含精準／降級排程分支、boot receiver、前景服務與 Room migration | 含公開校驗碼的已簽章 beta APK |
| 保留歷史裝置結果與失敗案例 | Google Play 審查與商店上架 |
| | 帳號、同步、計費與 Crashlytics 的端對端驗證 |

## AI 輔助開發

NexAlarm 使用 AI 工具加速實作、審查、文件與除錯，但不假設 AI 輸出必然正確：所有變更皆對照 Android 行為、人工審查原始碼，並視需要透過 lint、測試、CI 與實機驗證。已知缺口皆據實記錄。**AI 輔助開發，人類驗證工程。**

## 相關文件

- [系統架構](docs/ARCHITECTURE.md) · [發布流程](docs/RELEASING.md) · [路線圖](docs/ROADMAP.md)
- [可靠度測試](TESTING.md) · [MCP 整合](docs/mcp/README.md) · [工程歷程](docs/ENGINEERING_JOURNEY.md)
- [Firebase 設定](FIREBASE_SETUP.md) · [隱私政策](PRIVACY_POLICY.md) · [更新日誌](CHANGELOG.md)

## 貢獻與資安

歡迎範圍精簡、附有實證的 pull request，提交前請先閱讀 [CONTRIBUTING.md](CONTRIBUTING.md)。資安漏洞請依 [SECURITY.md](SECURITY.md) 私密通報。

## 授權

採 [MIT License](LICENSE) 授權。
