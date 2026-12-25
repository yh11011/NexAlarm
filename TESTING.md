# NexAlarm 可靠度測試

NexAlarm 在 `AlarmReliabilityTest.kt` 中定義了 14 個儀表化測試情境方法。這些測試依賴真實 Android 系統行為，不包含在標準的純 JVM CI 流程中；測試程式存在並不代表目前全數通過。

## 情境清單

| # | 情境 | 主要觀察指標 |
|---:|---|---|
| 1 | 螢幕開啟（Screen on） | 基準觸發表現 |
| 2 | 螢幕關閉（Screen off） | 螢幕休眠時的觸發 |
| 3 | 裝置鎖定（Device locked） | 鎖定畫面／全螢幕通知行為 |
| 4 | 模擬 Doze（Synthetic Doze） | 閒置模式行為；優先於實機驗證 |
| 5 | 快速連續鬧鐘 | `PendingIntent` 碰撞／重疊檢查 |
| 6 | 程序被殺（Process killed） | 程序遭系統回收後的 `AlarmManager` 觸發 |
| 7 | `kill-9` | 異常強制終止程序 |
| 8 | 鬧鐘佇列（Alarm queue） | 透過系統檢視確認排程項目存在 |
| 9 | 勿擾模式（DND） | 勿擾狀態下的鬧鐘音訊行為 |
| 10 | 省電模式（Battery Saver） | 省電模式下的觸發時機 |
| 11 | 僅震動模式 | 確認不會誤播音效 |
| 12 | 同時鬧鐘 | 並發觸發行為 |
| 13 | 長時間待機 | 長時間閒置後的觸發 |
| 14 | 靜音模式 | 鈴聲靜音下的鬧鐘音訊串流行為 |

## 觀察等級與失敗分類

- **Level 0**：觀察到 receiver 觸發。
- **Level 1**：觀察到前景服務與音效／震動路徑執行。
- **Level 2**：延遲 ≤ 3 秒、服務存活 ≥ 5 秒、無崩潰、音量可用，並具備通知／全螢幕實證。
- **F1**：未觸發 receiver；**F2**：延遲 > 10 秒；**F3**：觸發但無預期音效；**F4**：立即崩潰；**F5**：3–10 秒系統延遲。

部分情境會更動螢幕、勿擾、鈴聲或省電狀態，請先檢視測試程式並使用專用測試裝置，結束後手動確認狀態已還原。

> **警告 — 個人裝置與使用者資料保護：**
> 嚴禁在個人實體手機上執行 `connectedDebugAndroidTest`（或 `adb uninstall`、`pm clear`、`scripts/test/` 下的破壞性腳本）。在含有真實使用者資料的手機上，**僅允許原地覆蓋更新 APK（`./gradlew :app:installDebug` 或 `adb install -r`）**，嚴禁修改或清空既有鬧鐘、群組、資料庫與 `shared_prefs`。`connectedDebugAndroidTest` 僅限於 Android 模擬器或專用空白測試機執行。

## 指令

不需裝置的本地檢查：

```bash
./gradlew lintDebug
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

於已連線的模擬器／專用測試機執行全部儀表化測試：

```bash
adb devices
./gradlew connectedDebugAndroidTest
```

執行單一情境：

```bash
./gradlew connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.nexalarm.app.test.AlarmReliabilityTest#test09_DoNotDisturbMode
```

Doze 與各家 OEM 省電行為應於實體硬體驗證。紀錄時請一併保存 commit SHA、App 版本、Android build、裝置／OEM、精準鬧鐘權限狀態、電池最佳化設定、情境名稱、原始時間戳與通過／失敗分類。

## 既有實證

[2026 年 3 月封存測試結果](docs/testing/results/README.md) 包含提早觸發與誤響案例，適合作為回歸證據，但並非目前版本的全數通過證明。請勿將其中的 `ring_success_rate` 欄位引述為整體可靠度。
