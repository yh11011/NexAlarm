# 系統架構（Architecture）

NexAlarm 是一款以 Kotlin 撰寫、採用 Jetpack Compose UI 的單一 Android 應用程式。

## 鬧鐘生命週期

```text
Compose 畫面 / Deep Link
        ↓
ViewModel → Repository → Room
        ↓
AlarmScheduler → AlarmManager
        ↓
AlarmReceiver → 前景 AlarmService
        ↓
通知 / 全螢幕 AlarmRingingActivity
```

當系統允許精準鬧鐘（exact alarm）權限時，`AlarmScheduler` 會選用 `setAlarmClock()`；Android 12 以上裝置若未開啟精準鬧鐘權限，則改用 `setAndAllowWhileIdle()`（屬於明確的可靠度降級）。`BootReceiver` 會在支援的開機廣播後從 Room 重新載入所有已啟用的鬧鐘。

Room 目前採用 schema 第 8 版（註：各分支/新版本已演進至更高版本，以程式碼為準），並具備明確的 1 至 8 版 migration。UI 狀態由 ViewModel 與 repository 對外暴露；週期性的已登入鬧鐘同步透過 WorkManager 執行。

## 責任邊界

- 裝置端排程與響鈴屬於本地 Android 的職責。
- 帳號、同步、計費、Firebase 與網站行為依賴外部服務，需各自獨立做端對端驗證。
- 儀表化可靠度測試會調用系統層行為，因需要合適的 Android 裝置或模擬器，不會在標準託管 CI 中自動執行。
