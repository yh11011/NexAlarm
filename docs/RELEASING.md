# Beta 發布流程

NexAlarm 使用預發布版本標籤，例如 `v1.1.0-beta.1`。Beta 標籤不代表已達正式上線標準或已通過 Google Play 審查。

## 必要的 Repository Secrets

- `ANDROID_SIGNING_KEYSTORE_BASE64`：Base64 編碼的正式簽章 keystore
- `ANDROID_SIGNING_KEY_ALIAS`
- `ANDROID_SIGNING_STORE_PASSWORD`
- `ANDROID_SIGNING_KEY_PASSWORD`

嚴禁提交 keystore 或印出上述機密值。請保留離線備份，並於儲存庫外妥善記錄金鑰持有方式。

## 發布檢核清單

1. 透過經審查的 PR 更新 `versionCode`、`versionName`、更新日誌、已知問題、支援的 Android 版本與驗證範圍。
2. 執行 lint、單元測試、debug 建置與相關實機可靠度測試矩陣。
3. 在經審查的 `main` commit 加上 `vMAJOR.MINOR.PATCH-beta.N` 標籤並推送。
4. 發布工作流會重新建置、簽章、以 `apksigner` 驗簽、產生 SHA-256 校驗碼，並建立 GitHub pre-release。
5. 若啟用人工核准，須先在全新裝置與升級路徑裝置上安裝附件 APK 驗證，再將版本從 draft 發布。

若缺少簽章 secret 或驗簽失敗，工作流必須直接失敗；未簽章 APK 僅作 CI 產物，不得掛載為公開下載。

## App 內更新

發布工作流會與已簽章 APK 及校驗碼一併發布 `update.json`。`scripts/release_metadata.py` 會在驗簽後擷取實際的 package、版本、`minSdk` 與簽章摘要。現有 auth 服務提供 `/api/v1/app/releases/latest?channel=beta`，僅接受符合本儲存庫已簽章 beta 命名規則的完整中繼資料，歷史 Debug APK 會被排除。App 在呼叫 Android 安裝程式前也會再次核對安裝包與既有簽章身分；若無經驗證版本，僅顯示狀態與官方來源，不會下載歷史建置。

請維持 `versionCode` 單調遞增並保留原簽章金鑰。本地 `1.1.0-beta.2` debug 建置與歷史 GitHub `1.0.0` APK 使用不同憑證，嘗試升級前請先確認裝置已安裝憑證。缺少原始簽章材料會阻斷相容發布交付，但不會阻擋更新 UI 的開發；在具備簽章 secret 與裝置驗證之前，請勿發布新版本。
