# NexAlarm MCP

Premium 使用者可透過 OAuth 將 Codex 與 ChatGPT 連接到 **https://login.nex11.me/mcp**。Android App 須升級至包含 Room schema 10 的版本（`1.2.0-beta.1`+、`capabilities=3`）以支援鬧鐘群組與批次操作，並在每台目標手機登入開啟與完成註冊。

## 連線方式

```sh
codex mcp add nexalarm --url https://login.nex11.me/mcp
codex mcp login nexalarm
```

ChatGPT 使用者可在帳號／工作區支援開發者模式時，透過支援的自訂 MCP／Plugins OAuth 流程連線，詳見[連線指南](https://login.nex11.me/mcp-connect)。此為私人連線，不需提交 GPT Store 或公開目錄。指南提供可複製的名稱與 URL 欄位；OpenAI 目前不支援透過自訂 URL 預填新增 plugin 表單，請勿自行捏造安裝 URL 或承諾自動填入。嚴禁將密碼或 access token 貼進提示詞或 plugin 設定中。

## 工具與投遞機制

- `list_alarms`：回傳完整 `client_id`、所有雲端群組與鬧鐘（含手機本機建立的鬧鐘）、實際有效啟用狀態（`alarm.isEnabled && group.isEnabled`）、目前版本、裝置數，以及各手機的精準／降級／未確認數量與當地時鐘。已啟用不等於已排程實證。
- `list_groups`：回傳所有群組的輕量摘要（名稱、emoji、顏色、總開關 `is_enabled`、自動排程模式／星期／日期與鬧鐘數量）。
- `create_alarm` / `create_alarms`：單筆或批次（1–31 筆）建立鬧鐘，支援時／分、選填 `date`（`YYYY-MM-DD`）或 `dates`（`list[YYYY-MM-DD]`）或 `repeat_days`（Mon=1…Sun=7）、`group_id`/`group_name`、標題、音量、僅震動、貪睡（`snooze_enabled`、`snooze_delay`、`max_snooze_count`）與 `keep_after_ringing`（指定日期鬧鐘預設為 `true` 以保留 Pro 日曆紀錄）。請帶入唯一 `idempotency_key`，重試時沿用同一個鍵。
- `update_alarm`：傳入 `client_id`、`changes` 物件與 `idempotency_key`。未指定欄位維持不變；`date:null` / `dates:null` 清除日期，`group_id:null` 解除群組歸屬。
- `cancel_alarms`：**非破壞性**停用（將目標鬧鐘設為 `is_enabled=false`，或關閉群組總開關並保留各鬧鐘原本開關記憶）。口語「取消／關掉／停用」預設應呼叫此工具。
- `setup_alarm_group`：一次建立／更新完整群組（名稱、`emoji`、`#RRGGBB` 顏色、總開關 `is_enabled`、選填 `auto_schedule_enabled`/`auto_schedule_mode`/`auto_active_days`/`auto_active_dates`、選填 `defaults` 與 0–30 個鬧鐘；`unlisted_action` 預設為 `"keep"`，支援不刪除的 `"disable"`，僅在明確要求刪除時才用 `"delete"`）。
- `update_group`：依 `group_id` 或 `group_name` 切換群組總開關（`is_enabled`）、調整自動排程設定、改名或修改 emoji／顏色。
- `set_group_schedule_dates`：指派班表／輪班群組的特定啟用日期（`YYYY-MM-DD`）。預設 `operation="replace_range"`（更新目標月份／日期範圍並保留歷史月份）；亦支援 `"merge"`、`"remove"` 與 `"replace_all"`。需 `capabilities=4`（Room schema 12）。
- `delete_alarm` / `delete_alarms` / `delete_group`：**破壞性**移除，僅在使用者明確要求「刪除／刪掉」時呼叫。`delete_group` 預設保留鬧鐘並解除群組歸屬，除非明確傳入 `delete_alarms=true`。
- `get_delivery_status`：依操作 ID 查詢投遞狀態。

寫入操作會對目前註冊的手機拍下快照，最多等待 20 秒收集回執（並嘗試有上限的推播）。`complete:true` 代表所有手機都已確認精準排程、取消或中繼資料同步（`scheduled`/`cancelled`/`synced`）；`fallback` 為非精準排程；`pending`、`failed` 與 `superseded` 皆不算成功。若無註冊手機，雲端狀態仍會保存，但 `complete` 為 `false`。舊版 schema 9（`capabilities=2`）裝置仍支援單筆無群組鬧鐘，遇到群組／批次操作則回報需升級錯誤。

時間一律採用**各手機的當地時區**。指定日期鬧鐘會保留原日曆日期；已過期日期會被手機拒絕，不會滾到隔天。夏令時間（DST）缺口順延、重疊時段取第一次發生。相對日期須明確換算；若跨手機時區導致語意不明，請先向使用者確認。

推播僅是通知手機拉取驗證後指令的提示，不含鬧鐘內容或帳號憑證。前景與週期性同步會補齊遺漏指令。遭強制停止或離線的手機無法保證即時投遞。裝置回執僅證明已提交給 Android 排程器，不保證未來必然響鈴。

## 後端部署

既有 `nex11-auth.service` 執行相鄰 `auth` 儲存庫中的 Python 程式碼，負責 MCP、OAuth、裝置註冊與回執。請安裝該儲存庫對應版本的相依套件，將 `GOOGLE_APPLICATION_CREDENTIALS` 指向與 Android 同專案的私人 Firebase service-account 檔案，授予 FCM 發送權限並啟用 FCM HTTP v1 API。憑證與 Android 簽章材料不得進入 Git；缺乏憑證時，操作會停留在 `pending` 直到手機主動輪詢。

OAuth discovery 使用正式 login origin 與 MCP resource。新發放的 MCP 授權採 PKCE S256、1 小時 access token 與輪替式 30 天 refresh token；每次請求都會檢查撤銷狀態與 Premium 資格。既有 REST 用戶端與舊版 token 授權維持相容；舊同步用戶端不會收到指定日期鬧鐘，也無法抹除既有日期欄位。

## 驗證

- **後端**：在 `auth` 儲存庫執行隔離的 `pytest tests`（mock FCM）。
- **Android**：`./gradlew test assembleDebug`；migration 儀表化測試於專用測試機執行 `./gradlew connectedAndroidTest`。須涵蓋前景／背景、Doze、時區變更、過期日期、降級權限、雙手機、離線復原、token 輪替與登出。
- **使用者驗收**：以測試 Premium 帳號同時連接 Codex 與 ChatGPT，建立指定日期與每週重複鬧鐘，確認所有手機回執、更新、刪除與撤銷授權。切勿以正式鬧鐘作為健康檢查。

## 目前驗證限制

實作當下無連線 Android 裝置、Tabbit 瀏覽器啟動器或 Firebase 伺服器發送憑證，因此真實 FCM 投遞、Doze 行為、UI 截圖與帳號級 Codex／ChatGPT OAuth 互動尚待對應環境實測。協定與 OAuth 行為已做隔離測試，但不可將未測項目描述為已完成端對端驗證。

## 手機診斷與更新

「設定」頁面顯示帳號、已安裝版本、上次成功同步時間、註冊／同步錯誤與「立即同步」。新安裝會在登入後／啟動時自動註冊；雲端權益由伺服器決定，而非本地快取計費狀態。`AlarmScheduler` 會將成功排程／取消、降級與失敗持久記錄於專屬私人 preferences 帳本（Room schema 維持 9），Worker 會分批上傳綁定版本的回報；過期／缺漏／陳舊證據絕不算精準排程，且與 AI 回執分開計算。Android WorkManager 執行時機與未來響鈴不因回報存在而獲保證。

「設定 → App 更新」會查詢公開 beta 中繼資料端點、下載較新且相容的 APK、驗證 package／版本／`minSdk`／校驗碼／簽章者並開啟 Android 安裝確認；使用者首次須允許此安裝來源。官方來源為 GitHub Releases。歷史 `v1.0.0-beta` Debug APK 與目前本地 debug 建置使用不同憑證，無法直接覆蓋安裝；切勿移除重裝繞過，應找回原金鑰或另行規劃保留資料的遷移。目前尚無發布含驗證中繼資料的正式版本，且缺少發布簽章 secrets，不得以 debug／未簽章 APK 冒充已驗證更新。
