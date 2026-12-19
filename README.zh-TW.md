# 雲息 · Cloudbreath

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

雲息是為 **PICO Space Pro（PICO OS 6）** 設計的離線呼吸練習應用程式，適用於 Vibe Lab / PICO Space Program。主視窗的雲朵隨呼吸節奏舒展、收攏。你也可以從獨立的日曆視窗暫停或繼續同一次練習。介面預設為簡體中文，可切換成英文。

![呼吸練習主畫面](store/screens/real-stage-ready-zh.png)

## 第一次練習

1. 保留預設的共振呼吸，選擇 3 分鐘。注視雲朵並捏合手指，或用控制器指向雲朵並按下扳機。重複動作即可暫停或繼續。
2. 跟著畫面提示和倒數計時練習。雨聲、林間鳥鳴和風聲可以自由混搭，音量可分別調整，也能只留提示音。設定中可關閉觸覺回饋、減少動態效果、降低透明度或調整字級。
3. 開啟日曆，從頂端的控制列暫停，確認主視窗的倒數計時停止，再繼續到練習結束。日曆會自動新增一筆紀錄。點選日期查看當天明細，長條圖顯示最近 7 天的練習分鐘數。

提前結束時需要確認。單次練習扣除暫停時間後若未滿 **60 秒**，仍會留下紀錄並計入次數，但不會標記日期，也不計入累計分鐘或連續天數。

## 節奏與練習組合

開始前可選 3、5、10、15 或 20 分鐘。練習期間無法更換節奏或時長。在主視窗按空白鍵開始、暫停或繼續，按 C 開啟日曆，S 開啟設定，Esc 返回。

| 按鍵 | 節奏 | 一個週期（秒） |
| --- | --- | --- |
| 1 | 4-7-8 | 吸氣 4 → 閉氣 7 → 吐氣 8 |
| 2 | 方塊 | 吸氣 4 → 閉氣 4 → 吐氣 4 → 閉氣 4 |
| 3 | 共振 | 吸氣 5.5 → 吐氣 5.4 |

五組練習均無語音引導，會自動切換節奏。「再來一次」會重播同一組練習。

| 組合 | 各階段（分鐘） |
| --- | --- |
| 睡前放鬆 | 共振 (3) → 4-7-8 (5) |
| 快速調整 | 方塊 (3) → 4-7-8 (3) |
| 深度睡眠 | 共振 (5) → 4-7-8 (10) |
| 考前鎮定 | 4-7-8 (2) → 方塊 (3) |
| 專注準備 | 方塊 (5) |

## 本機資料

無須帳號。[應用程式資訊清單](app/src/main/AndroidManifest.xml)沒有宣告網路或其他權限。設定儲存在本機，練習紀錄採用不可分割的檔案更新方式並保留本機備份。可在設定的資料與隱私區確認兩次後清空紀錄。解除安裝會清除所有本機資料。

- `SharedPreferences("cloudbreath_settings")`
- `filesDir/cloudbreath/journal.json` · `journal.json.bak`

[隱私權政策](PRIVACY.md)

## 建置與驗證

專案採用 Kotlin 和 PICO Spatial SDK 6.3.4（Spatial Compose），僅支援 arm64-v8a。依照 CI 環境準備 JDK 17、Android SDK 35 和 Build Tools 35.0.0。首次建置需連網下載相依套件。

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew assembleRelease
```

第二個指令產生未簽署的 APK，交由 Vibe Lab 簽署。JVM 算繪結果無法驗證頭戴裝置上的注視、捏合與觸覺回饋。請由裝置使用者執行安裝、啟動、擷取畫面與 30 分鐘測試。

[貢獻與檢查](CONTRIBUTING.md) · [實機測試](docs/SOAK_CHECKLIST.md) · [產品規格](docs/SPEC.md) · [三分鐘展示](docs/ROADSHOW.md)

## 介面與圖庫

圖中介面由 JVM 上的 Compose 算繪。雲朵標誌與圖形皆為原創，五段音訊採用 CC0，海報使用 Noto Sans SC。

[介面與圖庫](docs/REFERENCE.md) · [商店素材](store/README.md) · [音訊來源](ASSET_CREDITS.md) · [CC0-1.0](https://creativecommons.org/publicdomain/zero/1.0/) · [Noto Sans SC (OFL 1.1)](tools/fonts/NotoSansSC-OFL.txt)

[MIT License](LICENSE) © 2026 Boulea7
