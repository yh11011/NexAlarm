# NexAlarm 主版宣傳片配樂節拍提示表（對接 Lyria 3.5 純器樂）

> 本檔由 `scripts/cues.mjs` 依 `src/timeline.ts` 自動產生，確保所有時間點與實際成片完全一致。

## 基礎規格

- **目標版本**：主版（`Main-9x16` / `Main-16x9`）
- **總長度**：32.0 秒（1920 影格 @ 60fps）
- **節奏基準**：**120 BPM**（4/4 拍，每拍 0.5 秒 = 30 格，每小節 2.0 秒 = 120 格）
- **編制原則**：純器樂、無人聲、無歌詞，預留動態空間給畫面節奏

## 逐段切點與情緒表

| 時間（mm:ss） | 小節（120 BPM） | 鏡頭段落 | 能量 | 建議器樂與情緒 |
| --- | --- | --- | --- | --- |
| 00:00 – 00:02 | Bar 1–1 | 開場痛點 | rising | Crisp staccato pulse, rapid clockwork clicks building tension, immediate cut |
| 00:02 – 00:07 | Bar 2–3.5 | 組合① 一鍵整組開關 | medium | Clean modern percussive groove drops in, warm plucked mallet melody, crisp satisfaction |
| 00:07 – 00:12 | Bar 4.5–6 | 組合② 平日週末自動切換 | medium | Steady rhythmic flow, subtle midnight chime accent at the Friday-to-Saturday switch |
| 00:12 – 00:20 | Bar 7–10 | AI 一句話建組合 | peak | Light airy synth arpeggio for typing, short swell at send, bright uplifting drop as light UI opens |
| 00:20 – 00:25 | Bar 11–12.5 | 專注模式靜音提醒 | low | Filtered calm breakdown, muted pads and soft steady heartbeat pulse, serene focus |
| 00:25 – 00:28 | Bar 13.5–14 | 墨韻三境水墨介面 | medium | Subtle East-Asian guzheng harmonic flourish over modern ambient texture, understated elegance |
| 00:28 – 00:32 | Bar 15–16 | 片尾品牌收尾 | resolve | Warm resonant chord resolution, gentle shimmering tail fading smoothly to silence |

### 關鍵內拍重音（可對齊音效或鼓點）

- `00:03.4`（Frame 204）：組合①一鍵開啟「平日作息」開關（清脆 click／marimba 音頭）
- `00:09.0`（Frame 540，Bar 5.5）：組合②「週五 23:59 → 週六 00:00」午夜自動對調（輕柔午夜鐘聲泛音）
- `00:14.0 – 00:17.0`（Frame 840–1020）：AI 輸入框逐字打字（輕快短促 pluck／arpeggio）
- `00:17.5`（Frame 1050）：送出後切入「飛白寫意」留白 UI，卡片飛入（明亮開放的和弦 drop）
- `00:22.1`（Frame 1326）：專注模式靜音視覺提醒滑入（極柔和的 muted pad）

## Lyria 3.5 純器樂參考提示詞（英文可直接貼上微調）

```text
Modern minimalist instrumental tech product showcase track, 120 BPM, 4/4 time, 32 seconds total, strictly instrumental with zero vocals.
Clean crisp marimba and warm analog synth plucks over a refined soft electronic beat, subtle East-Asian guzheng harmonics in the final section.
0-2s rapid crisp clockwork pulse building tension;
2-12s clean satisfying percussive groove drops in with steady warm plucked rhythm;
12-17.5s airy rising synth arpeggio creating anticipation;
17.5-20s bright uplifting major-chord lift with crisp snaps;
20-25s calm filtered breakdown with soft muted pads and gentle heartbeat pulse;
25-28s refined modern guzheng harmonic accent over ambient bed;
28-32s warm resonant chord resolution fading cleanly to silence.
Polished Apple-grade modern commercial mix, crisp transients, no vocals, no crowd noise.
```

## 拿到實際配樂後的微調方式

1. 若配樂開頭有前奏空白（例如 180ms），只需調整 `src/timeline.ts` 中的 `BEAT_OFFSET_MS` 即可整支同步平移，不需逐格重改鏡頭。
2. 要直接把配樂混入輸出檔，可執行：
   ```bash
   ffmpeg -i out/main-9x16.mp4 -i lyria_track.wav -c:v copy -c:a aac -b:a 192k -shortest out/main-9x16-with-audio.mp4
   ```
