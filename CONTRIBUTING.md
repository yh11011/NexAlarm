# 參與 NexAlarm 開發（Contributing）

感謝你協助改進 NexAlarm。相較於大範圍重寫，我們更歡迎範圍集中且附有實證的 issue 或 pull request。

## 開啟 Pull Request 前

1. 若變更涉及可靠度，請說明測試時的 Android 版本、裝置／OEM 型號，以及精準鬧鐘／省電模式狀態。
2. 所有公開宣稱都必須對應到原始碼、CI 輸出或附上的裝置實測結果。
3. 嚴禁提交 keystore、密碼、API token、私人服務憑證或使用者鬧鐘資料。
4. 執行以下檢查：

   ```bash
   ./gradlew lintDebug testDebugUnitTest assembleDebug
   ```

5. 凡涉及鬧鐘觸發流程的改動，請盡可能在實機／模擬器上執行相關儀表化測試情境，並明確列出未測項目。

Commit 主旨請使用祈使語氣，並在 PR 中說明行為取捨。歡迎使用 AI 輔助開發，但貢獻者仍須親自審查並驗證最終結果。
