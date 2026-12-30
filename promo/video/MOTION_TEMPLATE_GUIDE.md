# NexAlarm 宣傳片運鏡引擎與模板復刻指南（AI Agent Playbook）

> 本文件定義 `promo/video/` 的運鏡語彙、轉場邏輯與 6 大可復用場景母版。未來決定好最終腳本與要展示的功能後，AI 或開發者只需閱讀本指南與對應原始碼，即可快速產出維持同等流暢度與視覺質感的新宣傳片。

---

## 一、核心設計原則（不可破壞底線）

1. **全面時間驅動（60fps 與 30fps 無縫相容）**
   - 嚴禁在場景中硬編碼影格數（例如 `[42, 54]`）；一律使用 `src/motion/time.ts` 提供的 `useSceneTime()`、`progress(timeSec, startSec, endSec, easing)`、`springSec(timeSec, delaySec, fps, config)` 與 `staggerSec()`。
   - 現行基準：`FPS = 60`、`BPM = 120`（每拍 `0.5s = 30 格`、每小節 `2.0s = 120 格`）。
2. **拍點置中重疊轉場（Zero Hard Cuts）**
   - 每幕的音樂拍點區間由 `src/timeline.ts` 的 `MAIN_SCENES` 定義；每幕的轉場類型與重疊緩衝由 `src/director/storyboard.ts` 定義。
   - 系統透過 `SceneTimingProvider` 將場景內 `timeSec = 0` 鎖定在音樂拍點起點，前後各掛載 `enterOverlapSec` / `exitOverlapSec`（預設 `0.24s`），讓兩幕在拍點處平滑交棒，**且完全不偏移 120 BPM 配樂切點**。
3. **雙層景別對比與永不靜止原則（Macro ↔ Wide Contrast + Living Camera）**
   - 嚴禁整支片停在 `1.0x` 平鋪直敘。`CameraRig` 採**雙層架構**：世界舞台（`children`）獨立執行 `0.96x` 遠景 ↔ `1.7x–2.2x` 微距特寫、跟字橫移與速度感應傾角（`momentumTiltStrength`）；標題與字幕放於獨立的 `hud` 安全層（微距時自動附帶漸層遮罩防衝突），絕不因大幅縮放而被裁切。
   - 每個互動高潮都必須配對「遠景建立 → 1.7x–2.2x 微距聚焦／跟拍 → 動態拉遠揭示結果」三段節奏。
4. **克制高級的 3D 邊界（Legibility First）**
   - `PhoneStage3D` 強制將 3D 傾角限制在 `±14°` 內（常規運鏡建議 `±8°`），確保中文字型與時間數字始終銳利易讀；手機轉向時自動連動金屬高光與投影偏移。
5. **統一曲線語彙（`src/motion/easing.ts`）**
   - 優先使用 `EASE.appleOut`（進場落位）、`EASE.appleInOut`（推鏡與對調）、`EASE.cinematic`（長程緩推）與 `SPRING.heroPhone` / `SPRING.uiCard`，避免生硬線性移動或過度回彈。

---

## 二、檔案架構地圖

| 路徑 | 職責 | 換功能時是否需改動 |
| --- | --- | --- |
| `src/timeline.ts` | 60fps / 120 BPM 拍點時間軸與 `SceneId` | 增減幕次或調整秒數時修改 |
| `src/director/storyboard.ts` | 每幕對應的母版、進出場轉場、重疊秒數與導演備註 | 調整轉場節奏或新增幕次時修改 |
| `src/motion/time.ts` | `SceneTimingProvider`、`useSceneTime()`、秒數進度與彈簧工具 | 引擎層，通常不動 |
| `src/motion/easing.ts` | `EASE`、`SPRING` 與平滑鏡頭關鍵影格插值器 | 引擎層，通常不動 |
| `src/motion/CameraRig.tsx` | 鏡頭推拉、呼吸漂移與背景視差 Context | 引擎層，通常不動 |
| `src/motion/PhoneStage3D.tsx` | 3D 手機舞台（支援 React UI 或真實截圖／錄影雙軌插槽） | 引擎層，通常不動 |
| `src/motion/Transitions.tsx` | 7 種高動能重疊甩鏡／3D 翻機轉場（搭配根層共用連續背景零接縫） | 引擎層，通常不動 |
| `src/motion/Effects.tsx` | 視覺特效原語：`PaperAirplaneFx`、`WaterRippleFx`、`TapBurstFx`、`MidnightBeamFx`、`SpeedStreaksFx` | 引擎層，可於各場景組合呼叫 |
| `src/templates/*.tsx` | 6 大標準場景母版（自動處理 9:16 與 16:9 排版） | 引擎層，可直接套用 |
| `src/copy/zh-TW.ts`、`en.ts` | 雙語文案設定（受 `lint-copy` 禁詞把關） | 更換功能文案時修改 |
| `src/scenes/*.tsx` | 實際各幕內容實作（薄層，呼叫對應母版） | 換功能時主要修改區 |

---

## 三、六大場景母版選擇決策樹

| 功能／敘事需求 | 推薦母版 | 內建運鏡與轉場特色 |
| --- | --- | --- |
| 開場痛點／混亂情境建立 | `HookGridTemplate` | 雙比例格網（2×4 / 4×2）、時間驅動快節奏切換、持續壓迫推鏡與穿鏡退場 |
| 單一核心功能聚焦展示（開關、設定、日曆、小工具） | `HeroPhoneTemplate` | 單機 3D 進場＋自訂焦點推鏡 `cameraKeyframes`，支援 React UI 或直接塞真實截圖／錄影 |
| 前後對比／自動切換／因果連動 | `SplitStateTemplate` | 鎖定與 `HeroPhoneTemplate` 完全一致的機身座標，專為 `phoneMatchCut` 同機 3D 翻腕無縫銜接打造 |
| 外部輸入／AI 指令 → App 結果呈現 | `PromptToResultTemplate` | 上半暗色輸入推鏡＋`LuminousWipeOverlay` 流金光幕平滑掃過＋下半亮白手機卡片瀑布流 |
| 多主題／多款式橫向巡禮（3–5 款） | `MultiShowcaseTemplate` | 9:16 為 3D Coverflow 橫向連續滑動；16:9 為三機中軸扇形展開＋聚光燈巡禮 |
| 品牌收尾／Slogan／下載呼籲 | `BrandOutroTemplate` | 緩慢拉遠定焦、呼吸金暈、App Icon 流金光澤掃描與遮罩文字展開 |

---

## 四、如何快速替換或新增一個功能幕

### 方式 A：直接套入真實 App 截圖或螢幕錄影（最快）

只需將 `screenshots/promo/` 的 PNG 或 MP4 複製進 `promo/video/public/assets/`，傳入 `HeroPhoneTemplate` 的 `media` 屬性即可自動獲得完整 3D 運鏡、高光、視差與雙比例排版：

```tsx
<HeroPhoneTemplate
  headline="月曆一眼掌握排班"
  sub="指定日期與週期排程同頁管理"
  phoneTheme="night"
  enter="phoneMatchCut"
  exit="depthPullToComposer"
  media={{ type: 'image', src: 'assets/calendar_screen.png' }}
  cameraKeyframes={[
    { atSec: 0, zoom: 1.0, tiltY: -3 },
    { atSec: 1.6, zoom: 1.14, panY: -40, tiltY: 2 },
    { atSec: 4.5, zoom: 1.01, panY: 0, tiltY: -1.5 },
  ]}
/>
```

### 方式 B：手刻可互動的 React UI 特寫（最精細）

如同現行 `GroupsIntroScene.tsx` 或 `FocusModeScene.tsx`，將畫面元件作為 `children` 傳入 `HeroPhoneTemplate` / `SplitStateTemplate`，以 `useSceneTime()` 驅動開關、數字跳動與卡片彈出，並讓 `cameraKeyframes` 的推鏡高點精準對齊互動秒數。

---

## 五、轉場銜接配對建議

- **痛點格網 → 單機功能**：`cameraPushThrough`
- **連續兩個單機功能頁（最順滑）**：`phoneMatchCut`（同機 3D 翻腕，完全不跳動）
- **單機功能 → 外部輸入／Prompt 卡片**：`depthPullToComposer`
- **幕內暗色輸入 → 亮色結果頁**：`PromptToResultTemplate` 內建 `LuminousWipeOverlay`
- **亮色結果頁 → 暗色靜謐功能頁**：`inkCurtainMorph`
- **單機功能 → 多機主題巡禮**：`galleryFanReveal`
- **多機巡禮 → 品牌收尾**：`heroResolve`

---

## 六、修改後的標準驗證閉環

```bash
cd promo/video
npm run typecheck      # 型別檢查
npm run lint-copy      # 禁詞檢查（統一稱呼與品牌中立）
npm run verify         # 60fps / 120 BPM 拍點、分鏡表完整性、字數與 WCAG 對比驗證
npm run cues           # 依 timeline.ts 重新產生 LYRIA_CUES.md
npm run still          # 輸出關鍵影格與轉場中點 PNG 檢驗構圖
npm run render:main    # 渲染 60fps out/main-9x16.mp4 與 out/main-16x9.mp4
```
