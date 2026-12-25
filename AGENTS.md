# 專案開發規範（Repository Guidelines）

## 專案結構與模組組織

NexAlarm 是採用 Jetpack Compose、Room 與 Material 3 的 Kotlin Android 模組。正式程式碼位於 `app/src/main/java/com/nexalarm/app/`：
- `data/`：資料持久化層
- `ui/`：Compose 介面
- `viewmodel/`：狀態管理
- `service/`、`receiver/`：Android 系統元件
- `util/`：共用輔助工具

資源檔位於 `app/src/main/res/`；若變動相關元件，須同步更新 `AndroidManifest.xml`。JVM 單元測試與正式套件結構鏡像存放於 `app/src/test/`；實機／模擬器與可靠度測試位於 `app/src/androidTest/`。

## 建置、測試與開發指令

於 Windows 專案根目錄使用 Gradle Wrapper 執行：

```powershell
.\gradlew.bat :app:assembleDebug                 # 建置 debug APK
.\gradlew.bat :app:lintDebug                     # 執行 Android lint
.\gradlew.bat :app:testDebugUnitTest             # 執行 JVM 單元測試
.\gradlew.bat :app:installDebug                  # 僅原地覆蓋安裝（保留使用者資料）
.\gradlew.bat :app:connectedDebugAndroidTest     # 僅限模擬器或專用空白測試機 — 嚴禁在使用者手機執行！
```

CI 使用 JDK 17 並執行 lint、單元測試與 debug 建置。開發疊代時先跑範圍最小的指令，送審前務必跑完前三項。`connectedDebugAndroidTest` 僅能在 Android 模擬器或專用空白測試機上執行，嚴禁對使用者個人手機執行；鬧鐘可靠度測試矩陣請見 `TESTING.md`。

## 程式風格與命名慣例

沿用既有 Kotlin 與 Compose 寫法：四空格縮排、鄰近檔案有使用處維持 trailing comma，函式保持短小且命名明確。類別、composable 與測試類別採 `PascalCase`；函式、屬性與區域變數採 `camelCase`。畫面以 `Screen` 結尾、ViewModel 以 `ViewModel` 結尾、測試類別以 `<Subject>Test` 命名。優先使用不可變狀態（immutable state），勿將 UI 邏輯寫進 receiver、service 或 repository。靜態分析統一以 Android lint 把關。

## 測試規範

在 `app/src/test` 為排程器、策略、repository 或 UI 狀態行為補上精準的 JUnit 測試，方法名稱範例：`returnsNextWeekdayForPastOneTimeAlarm`。資料庫、UI 自動化與真實鬧鐘行為測試放在 `app/src/androidTest`。`androidTest` 預設只在 Android 模擬器（`emulator-*`）執行，或於使用者明確確認為專用空白測試機時執行；嚴禁在使用者個人手機執行儀表化測試。目前未設覆蓋率門檻，但每次行為變更皆應補齊回歸測試。

## 實機與使用者資料保護（強制規範 / Mandatory）

操作已連線的實體手機時，**僅允許非破壞性的原地更新**，手機上既有的使用者資料嚴禁觸碰：

- **僅原地覆蓋安裝（Update-Only Deployment）**：只能執行原地 APK 升級（`.\gradlew.bat :app:installDebug` 或 `adb install -r`）。嚴禁移除後重裝。
- **零使用者資料異動**：嚴禁 `adb uninstall`、`adb shell pm clear`、清空或竄改 Room 資料庫（`nexalarm.db`）、覆寫 `shared_prefs`（特別是 `nexalarm_auth_secure.xml` 或使用者偏好設定），也不得新增、修改或刪除使用者既有鬧鐘與排程群組。
- **個人手機嚴禁執行 `connectedDebugAndroidTest`**：除非使用者明確確認該裝置為專用空白測試機，否則不得對實體手機執行 `:app:connectedDebugAndroidTest`（或具破壞性的 `scripts/test/*` 腳本）。AGP／UTP 結束清理可能移除 `com.nexalarm.app` 並清空所有本地資料，可靠度測試也會改動即時鬧鐘與系統設定。
- **保留 AGP 清理防護設定**：務必在 `gradle.properties` 保留 `android.injected.androidTest.leaveApksInstalledAfterRun=true`，防止 UTP 清理流程移除 App APK。

## Commit 與 Pull Request 規範

近期 commit 採簡潔的祈使語氣主旨，例如 `add reliable desktop clock widget` 與 `reduce lint warnings`。保持每次 commit 範圍集中，勿混入產生的 APK、本地資料庫、測試報告或無關文件。PR 內容應說明使用者可見影響、列出執行的指令與結果、附上關聯 issue（若有），並在涉及 Compose、小工具或啟動器變更時附上截圖或裝置實證；若有僅限實機或 release 才能驗收的未測項目，須明確標出。

## 資安與設定檔

嚴禁提交金鑰、簽章憑證或正式環境 Firebase 認證檔。`local.properties` 視為機器專屬設定；變更 `google-services.json` 須審慎確認；涉及權限、exported 元件、deep link 與 exact alarm 的改動須仔細審查。

## 原生 ADB 驗證

直接使用已安裝的 `adb` CLI 即可，不需 ADB MCP。凡涉及鬧鐘、通知、小工具、權限、開機或背景行為變更，請將「原始碼建置實證」與「已安裝 APK 實證」分開驗證，並實測對應的實機路徑。常用檢查包含 `adb devices -l`、`adb shell dumpsys package com.nexalarm.app`、`adb shell dumpsys alarm`、過濾後的 `adb logcat`、截圖與 UI hierarchy dump。含 `&` 的 Deep Link URI 須加上引號或編碼，避免 PowerShell 截斷參數。驗證結束後移除測試鬧鐘，並還原所有變更過的省電、Doze、DND、音量或其他裝置狀態。
