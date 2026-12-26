# Wear Gallery Custom（腕間圖庫 Custom）

[安裝與使用圖文指南](docs/INSTALL.md)

[繁體中文](README.md) · [简体中文](README.zh-CN.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Tiếng Việt](README.vi.md) · [ภาษาไทย](README.th.md) · [Legacy README](README-LEGACY.md)

Hollen9 修改自 [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery) 的 fork，2026-12-23 修改。原作者的 README 保留在 [README-LEGACY.md](README-LEGACY.md)。

## 為什麼 fork

原版在新版 Wear OS 上出現問題：

- 進入 AOD／ambient 模式後背景圖片消失、自訂文字顏色被強制變成白色
- Android 13（API 33）起媒體權限改為 `READ_MEDIA_IMAGES` 後，圖庫選圖設定背景會崩潰、背景遺失
- Wear OS 5／Android 14（API 34）起，新裝置只支援 Watch Face Format 錶面，舊式錶面相容性受限

本 fork 修正上述問題，並大幅提高錶面自訂性。

## 新增與修改功能

### AOD 修復
- AOD 保留背景圖片與每個元件自己的顏色，不再強制白字
- AOD 背景亮度可調（10%／30%／50%／75%／100%）
- 防烙印：文字透明度上限＋每分鐘像素位移；含秒顯示在 AOD 自動隱藏秒，避免定格
- 動態背景：支援 GIF／APNG／動態 WebP 錶面背景動畫播放；設定可選 AOD 凍結動畫省電（預設開啟，關閉則 AOD 繼續播放）

### 多元件錶面編輯器
- 多個元件任意位置拖曳擺放、刪除、回復原始版面
- 元件種類：時間（時：分）、時間（含秒）、小時、分鐘、上午／下午、日期、日、月、年、月／日、星期、自訂文字（`{h}`、`{m}` 等標籤）、倒數（目標時間可設定）、下一個鬧鐘、手錶電量、天氣／氣溫、心率、步數、其他 complication 資訊
- 每元件個別設定顏色（含色碼）、字體、大小、位置、AOD 是否顯示；complication 各有獨立資料來源，點按開啟來源 App
- 圓形預覽、AOD 預覽切換、選取框

### 類比錶面自訂
- 時／分／秒針個別顏色、粗細（px 填寫）、端點形狀（圓／方／尖）
- 秒針、基礎 12 刻度、詳細 60 刻度開關
- 刻度顏色、樣式（線條／圓點／數字 1–12）、長短粗細、圓點粗細、數字大小與字體，px 填寫
- 類比錶面可疊加資訊元件

### 相容性
- 修正 `READ_MEDIA_IMAGES` 權限與選圖崩潰；圖庫掃描 Pictures/WearGallery 與 App 專屬目錄
- Debug 版 `.custom` 套件後綴，可與原版並存

## 已驗證裝置

- Pixel Watch 2（Android 17／API 37）：安裝、AOD 背景保留、類比與元件疊加、圖庫選圖已實機驗證
- Pixel 10：手機配套版安裝已驗證

步數／心率／天氣依 complication 資料來源而定，系統來源可能只提供圖示。

## 授權

Wear Gallery Public License（AGPL-3.0 加額外條款），見 [LICENSE](LICENSE)。衍生專案必須保留原授權與限制、公開原始碼並標明修改。
