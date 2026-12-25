<p align="center"><a href="README.md">中文</a> | <a href="README.zh-TW.md">繁體中文完整版</a></p>

<p align="center"><img src="website/logo-full.png" alt="NexAlarm" width="320"></p>

<h3 align="center">以可靠度為核心的 Android 鬧鐘：排程群組、週期鬧鐘、專注模式與 AI 整合</h3>

<p align="center">
  <a href="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml"><img alt="Android CI" src="https://github.com/yh11011/NexAlarm/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?logo=kotlin&logoColor=white">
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

> **發布狀態（目前版本 `1.2.0-beta.3`）**
> 既有的 `v1.0.0-beta` 檔案是歷史 debug 建置，不作為已驗證發布版本。待正式簽章發布流程與實機驗證完成後，才會重新開放公開下載。詳見[發布流程](docs/RELEASING.md)。

## 功能特色

| 面向 | 說明 |
| --- | --- |
| ⏰ 鬧鐘 | 單次與每週重複鬧鐘；貪睡、音量、僅震動模式 |
| 📁 排程群組 | 依群組（資料夾）整理鬧鐘；一鍵啟停或複製整組；系統保護群組 |
| 🎯 精準排程 | 優先使用 `setAlarmClock()`；Android 12+ 缺精準權限時明確降級為 `setAndAllowWhileIdle()` 並提示使用者 |
| 🔁 自動復原 | 重開機、App 升級與時區變更後自動重新排程 |
| 🛡️ 可靠度檢查 | App 內檢查通知、精準鬧鐘、全螢幕意圖與電池最佳化並提供建議 |
| 🧘 會議／專注模式 | 快速設定圖塊與專注排程，可在不動系統勿擾的情況下調整當日鬧鐘 |
| ⏱️ 計時器／碼表 | 內建計時器與碼表，支援即時動態通知 |
| 🧩 桌面小工具 | 多種版面模式的桌面時鐘小工具 |
| 🔗 Deep Link | 支援 `nexalarm://add`、`delete`、`toggle_folder` 供自動化工具呼叫 |
| 🤖 AI / MCP | Premium：雲端鬧鐘、各手機排程回報與同步診斷，詳見 [MCP 文件](docs/mcp/README.md) |
| 🎨 外觀與語系 | 繁體中文／英文、深淺色、主題包與自訂時區 |
| ☁️ 帳號與雲端 | 選用帳號登入、雲端同步、Crashlytics 與 Google Play Billing |
| ⬆️ App 內更新 | Beta 更新檢查、驗簽下載與安裝確認 |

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
├── data/        Room 資料庫、repositories、同步、設定、驗證
├── ui/          Compose 畫面、元件、主題
├── viewmodel/   Alarm / Folder / Timer / Stopwatch ViewModels
├── service/     AlarmService、會議圖塊、計時器與碼表即時動態
├── receiver/    AlarmReceiver、BootReceiver、FocusModeReceiver
├── worker/      WorkManager 雲端同步
├── widget/      桌面時鐘小工具
├── update/      App 內更新
└── util/        排程器、時間計算、可靠度檢查、Deep Link、計費
```

技術棧：Kotlin、Jetpack Compose + Material 3、MVVM、Room（schema v9，後續版本請以程式碼為準）、AlarmManager、WorkManager、Firebase（選用）。詳見 [ARCHITECTURE.md](docs/ARCHITECTURE.md) 與 [PROJECT_MAP.md](PROJECT_MAP.md)。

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
