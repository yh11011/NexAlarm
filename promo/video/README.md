# NexAlarm 宣傳片專案（Remotion 4 · 60fps 運鏡模板引擎）

本專案以程式碼產生 NexAlarm 靜音宣傳片（**60fps**、**120 BPM** 拍點置中重疊轉場），內建可復用運鏡引擎與 6 大場景母版，與 Android Gradle 建置完全隔離。

- **AI 學習與換幕復刻手冊**：請先閱讀 [MOTION_TEMPLATE_GUIDE.md](./MOTION_TEMPLATE_GUIDE.md)
- **配樂對點表（Lyria 3.5）**：請參考自動產生的 [LYRIA_CUES.md](./LYRIA_CUES.md)

## 常用指令

```bash
cd promo/video
npm ci                    # 安裝鎖定版本套件
npm run sync-assets       # 從 App 專案複製水墨底圖、Logo、Lora 字型
npm run lint-copy         # 檢查禁詞（行程群組、群組、付費版、Premium、9:41、第三方 AI 品牌）
npm run verify            # 驗證 60fps / 120 BPM 拍點、分鏡完整性、字數與 WCAG 對比度
npm run typecheck         # TypeScript 檢查
npm run cues              # 產生 LYRIA_CUES.md 配樂節拍提示表（自動同步 FPS）
npm run studio            # 開啟 Remotion Studio 瀏覽器即時預覽
npm run still             # 輸出所有鏡頭與轉場中點關鍵影格 PNG
npm run render:main       # 渲染 60fps out/main-9x16.mp4 與 out/main-16x9.mp4
```

## 輸出英文版

文案已抽離至 `src/copy/zh-TW.ts` 與 `src/copy/en.ts`，一行指令即可輸出英文版：

```bash
npm run render:main:en    # 一鍵輸出 out/main-9x16-en.mp4 與 out/main-16x9-en.mp4
```
