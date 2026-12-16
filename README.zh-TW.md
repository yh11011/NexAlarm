<p align="center"><a href="README.md">English</a> | <b>繁體中文</b></p>

<p align="center"><img src="website/logo-full.png" alt="NexAlarm" width="320"></p>

<h3 align="center">以「可靠響鈴」為核心的 Android 鬧鐘:排程群組、週期重複、專注模式與 AI 整合</h3>

<p align="center">
  <a href="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml"><img alt="Android CI" src="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white">
  <a href="LICENSE"><img alt="MIT license" src="https://img.shields.io/badge/License-MIT-blue.svg"></a>
</p>

<p align="center">
  <a href="http://nex11.me/NexAlarm/">官方網站</a> ·
  <a href="#快速開始">快速開始</a> ·
  <a href="docs/ARCHITECTURE.md">架構</a> ·
  <a href="TESTING.md">測試</a> ·
  <a href="https://github.com/yh11011/NexAlarm/issues/new?template=bug_report.yml">回報問題</a>
</p>

---

## 簡介

NexAlarm 不只是一個鬧鐘 CRUD 範例,而是正面處理鬧鐘開發中最棘手的部分:Doze 省電模式、行程被系統終止、精確鬧鐘權限、重開機復原,以及系統無法保證準時時,對使用者誠實的降級提示。

> **發佈狀態(目前版本 `1.2.0-beta.3`)**
> 既有的 `v1.0.0-beta` 屬於歷史除錯版本,不視為已驗證的正式版。簽章發佈流程與實機驗證完成前,不提供下載按鈕。詳見 [發佈流程](docs/RELEASING.md)。

## 功能一覽

| 類別 | 說明 |
| --- | --- |
| ⏰ 鬧鐘 | 單次、週期(依星期)鬧鐘;貪睡、音量、僅震動模式 |
| 📁 排程群組 | 以群組(資料夾)整理鬧鐘,可整組啟用/停用、複製;系統群組受保護 |
| 🎯 精確排程 | 優先使用 `setAlarmClock()`;Android 12+ 無精確權限時明確降級為 `setAndAllowWhileIdle()` 並提示 |
| 🔁 自動復原 | 開機、App 更新、時區變更後自動重新排程 |
| 🛡️ 可靠度檢查 | App 內檢查通知、精確鬧鐘、全螢幕、電池最佳化等狀態並給出建議 |
| 🧘 會議 / 專注模式 | 快速設定磚(Quick Settings Tile)與專注排程,調整當日鬧鐘而不更動系統勿擾 |
| ⏱️ 計時器 / 碼錶 | 內建計時器與碼錶,支援即時活動通知 |
| 🧩 桌面小工具 | 桌面時鐘 Widget,多種版面模式 |
| 🔗 Deep Link | `nexalarm://add`、`delete`、`toggle_folder` 供自動化工具呼叫 |
| 🤖 AI / MCP 整合 | 付費功能:雲端鬧鐘、各手機排程回報與同步診斷,見 [MCP 文件](docs/mcp/README.md) |
| 🎨 外觀與在地化 | 繁體中文 / English、淺色 / 深色、主題包、可選時區 |
| ☁️ 帳號與雲端 | 選用的帳號、雲端同步、Crashlytics、Google Play Billing |
| ⬆️ App 內更新 | Beta 更新檢查、下載驗證與安裝確認 |

## 響鈴流程

```mermaid
flowchart LR
    UI["Compose UI / ViewModel"] --> Repo["Repository + Room"]
    Repo --> Sched["AlarmScheduler"]
    Sched -->|"setAlarmClock / 降級"| AM["AlarmManager"]
    AM --> Rcv["AlarmReceiver"]
    Rcv --> Svc["前景 AlarmService"]
    Svc --> Ring["AlarmRingingActivity<br/>全螢幕通知"]
    Boot["BootReceiver<br/>開機 / 更新 / 時區"] --> Sched
    Sync["AlarmSyncWorker<br/>雲端同步"] --> Repo
```

## 專案結構

```text
app/src/main/java/com/nexalarm/app/
├── data/        Room 資料庫、Repository、同步、設定、帳號
├── ui/          Compose 畫面、元件、主題(theme)
├── viewmodel/   Alarm / Folder / Timer / Stopwatch ViewModel
├── service/     AlarmService、Meeting 磚、計時器與碼錶即時活動
├── receiver/    AlarmReceiver、BootReceiver、FocusModeReceiver
├── worker/      WorkManager 雲端同步
├── widget/      桌面時鐘 Widget
├── update/      App 內更新
└── util/        排程器、時間計算、可靠度檢查、Deep Link、Billing
```

技術堆疊:Kotlin、Jetpack Compose + Material 3、MVVM、Room(schema v9)、AlarmManager、WorkManager、Firebase(選用)。細節請見 [ARCHITECTURE.md](docs/ARCHITECTURE.md) 與 [PROJECT_MAP.md](PROJECT_MAP.md)。

## 快速開始

**需求:** JDK 17、可編譯 API 36 的 Android SDK;App 最低支援 Android 8.0(API 26)。

```powershell
.\gradlew.bat :app:assembleDebug        # 建置 debug APK
.\gradlew.bat :app:lintDebug            # Android Lint
.\gradlew.bat :app:testDebugUnitTest    # JVM 單元測試
.\gradlew.bat :app:installDebug         # 就地更新安裝(保留使用者資料)
```

macOS / Linux 請改用 `./gradlew`。啟用 Firebase 的建置使用 `app/google-services.json`;請勿提交私密憑證或簽章金鑰。

> [!WARNING]
> `:app:connectedDebugAndroidTest` **只能**在模擬器或專用空白測試機上執行,絕不可用於個人手機,以免鬧鐘與資料被清除或修改。實機僅允許 `installDebug` / `adb install -r` 這類就地更新。

## Deep Link 範例

```powershell
# PowerShell 中含 & 的 URI 必須加引號
adb shell am start -a android.intent.action.VIEW -d "nexalarm://add?..."
```

參數格式請參考 [DeepLinkHandler.kt](app/src/main/java/com/nexalarm/app/util/DeepLinkHandler.kt)。

## 可靠度驗證

專案定義了 14 個儀器化情境:螢幕關閉、鎖定、模擬 Doze、行程被殺、kill -9、勿擾、省電模式、靜音 / 震動、並行鬧鐘、鬧鐘佇列檢查、長時間閒置等。

| 等級 | 觀測內容 |
| --- | --- |
| Level 0 | 觀察到 BroadcastReceiver 被觸發 |
| Level 1 | 觀察到前景服務與聲音 / 震動路徑 |
| Level 2 | 時間、服務存活、崩潰、音量、通知 / 全螢幕皆達標 |

失敗分類:遺漏、延遲、無聲、崩潰、系統延遲。以上是**測試定義,並非宣稱所有情境皆通過**;2026 年 3 月的探索性結果含提早觸發與誤響,僅作診斷依據。詳見 [TESTING.md](TESTING.md) 與 [歷史結果](docs/testing/results/README.md)。

## 已驗證與尚未驗證

| ✅ 已在儲存庫中確認 | ⏳ 尚未建立 |
| --- | --- |
| CI 要求 Lint、單元測試、Debug 建置 | 以目前 commit 完整重跑 14 個情境 |
| 14 個可靠度情境存在於測試原始碼 | 多裝置 / 多廠牌(OEM 省電機制)矩陣 |
| 精確 / 非精確排程分支、開機接收器、前景服務、Room 遷移皆在原始碼中 | 已簽章 Beta APK 與公開校驗碼 |
| 歷史實測結果連同失敗一併保留 | Google Play 審核與正式上架 |
| | 帳號、同步、計費、Crashlytics 的端到端驗證 |

## AI 輔助開發

本專案使用 AI 工具加速實作、審查、文件與除錯,但輸出不預設正確:所有變更皆對照 Android 行為、檢視原始碼,並以 Lint、測試、CI 及必要的實機測試驗證。已知缺口與矛盾結果均如實記錄。**AI 輔助開發,人工驗證工程。**

## 文件導覽

- [架構](docs/ARCHITECTURE.md) · [發佈流程](docs/RELEASING.md) · [Roadmap](docs/ROADMAP.md)
- [測試指南](TESTING.md) · [MCP 整合](docs/mcp/README.md) · [工程歷程](docs/ENGINEERING_JOURNEY.md)
- [Firebase 設定](FIREBASE_SETUP.md) · [隱私權政策](PRIVACY_POLICY.md) · [更新紀錄](CHANGELOG.md)

## 參與貢獻與安全

歡迎小而有佐證的 Pull Request,請先閱讀 [CONTRIBUTING.md](CONTRIBUTING.md)。安全漏洞請依 [SECURITY.md](SECURITY.md) 私下回報。

## 授權

以 [MIT License](LICENSE) 授權。
