<p align="center"><img src="https://i.loli.net/2020/05/02/hXfD1v6wEgLuUtW.png" /></p>
<h1 align="center">腕间图库 WearGallery</h1>
<p align="center">这也许是最棒的开源手表图库应用 (๑•ᴗ•๑)<br>
<p align="center">May be the best open source gallery on your watch (๑•ᴗ•๑)</p>
<p align="center">
   <a href="https://github.com/ichenhe/wear-gallery/releases"><img src="https://img.shields.io/github/release-pre/ichenhe/wear-gallery.svg?style=flat-square"></a>
   <a target="_blank" href="https://play.google.com/store/apps/details?id=cc.chenhe.weargallery"><img src="https://img.shields.io/badge/download-play%20store-green.svg?style=flat-square"></a>
   <a href="https://github.com/ichenhe/wear-gallery/blob/master/LICENSE"><img src="https://img.shields.io/github/license/liangchenhe55/wear-gallery.svg?style=flat-square"></a>
</p>



## Hollen9 Fork 說明（2026-12-23 修改）

本 fork 由 Hollen9 修改自 [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery)，依原專案 Wear Gallery Public License（AGPL-3.0 加額外條款，見 [LICENSE](LICENSE)）公開，保留原授權與限制。

Fork 原因：原版在新版 Wear OS（如 Pixel Watch 2）上出現問題，進入 AOD／ambient 模式後背景圖片會消失、自訂文字顏色被強制變成白色，錶面幾乎無法使用；同時圖庫選圖也會因新版媒體權限而崩潰。本 fork 修正這些問題，並擴充錶面自訂功能。

修改內容（提供更高自訂性）：

**AOD 修復**
- 修正 AOD／ambient 模式背景圖片消失與文字被強制變白，保留每個元件自己的顏色
- AOD 背景亮度可調（10%／30%／50%／75%／100%）
- AOD 防烙印：文字透明度上限＋每分鐘像素位移；含秒顯示在 AOD 自動隱藏秒，避免定格

**多元件錶面編輯器（新增）**
- 不再只能「時間、換行、日期」：可新增多個元件、任意位置拖曳擺放、刪除、回復原始版面
- 元件種類：時間（時：分）、時間（含秒）、小時、分鐘、上午／下午、日期、日、月、年、月／日、星期、自訂文字（支援 `{h}`、`{m}` 等標籤）、倒數（目標時間可設定）、下一個鬧鐘、手錶電量、天氣／氣溫、心率、步數、其他 complication 資訊
- 每個元件個別設定：顏色（含色碼）、字體、大小、位置、AOD 是否顯示；complication 元件各有獨立資料來源，點按可開啟來源 App
- 編輯器含圓形預覽、AOD 預覽切換、選取框

**類比錶面自訂（新增）**
- 時／分／秒針個別設定顏色（自動配色或指定色）、粗細（px 文字欄位填寫）、端點形狀（圓端點／方塊／尖形指針）
- 秒針顯示開關、基礎 12 刻度開關、詳細 60 刻度開關
- 刻度自訂：顏色、樣式（線條／圓點／數字 1–12）、線條長短與粗細、圓點粗細、數字大小與字體，皆可 px 填寫；詳細刻度也可選線條／圓點
- 類比錶面也可疊加資訊元件（日期、倒數、鬧鐘、電量等）

**相容性修復**
- 修正新版 Android 媒體權限（READ_MEDIA_IMAGES）與選圖設定背景時崩潰、背景遺失
- 圖庫直接掃描 Pictures/WearGallery 與 App 專屬目錄，新版 Wear OS 也看得到圖片
- Debug 版使用 `.custom` 套件後綴與名稱，可與原版並存、不覆蓋原版資料

This fork is modified by Hollen9 from ichenhe/wear-gallery under the Wear Gallery Public License (AGPL-3.0 with additional terms). Changes: AOD background/text-color fixes with adjustable AOD brightness, a multi-element watch-face editor (time with optional seconds hidden in ambient, date, countdown, alarm, battery, weather, heart rate, steps; per-element color/font/size/position), analog hand/tick customization with px inputs, and media-permission/gallery fixes for newer Android.

## 立即使用

- [支持设备](https://wg.chenhe.me/tutorials/compatibility/)

- [安装](https://wg.chenhe.me/tutorials/install/)

## 自我介绍

腕间图库是一个主要运行于 Wear OS 的图库应用。也有着配套的 Android 手机应用，但这不是必须的。目前已收获 20w+ 累计下载量，帮助无数学生逃离挂蝌魔掌（逃

有着以下特性：

- 实时显示手机图片（仅限 Android 手机，需要配套应用）
- 高清显示
- 支持双击缩放、按钮旋转
- 支持自定义表盘（由 COT表盘 提供技术支持）
- 支持局域网传输（IOS 手机可用）
- 支持保存离线查看

## 应用架构

从 v6.0.0-preview(220600000) 版本开始项目已完全重构，包括以下变化：

- 迁移至 Kotlin。
- 迁移至 AndroidX。
- 使用 [AAC](https://developer.android.com/topic/libraries/architecture) 组件与 MVVM 架构。

**欢迎 ISSUE，欢迎 PR，欢迎一切贡献~**

## 关于

高中时期开发的，~~现在已经是个大学狗啦~~，现在准备考研啦。

- 欢迎关注我的微博 [@0晨鹤0](https://weibo.com/liangchenhe55)
- 欢迎订阅腕间图库 [TG 频道](https://t.me/weargallery_news)
- 欢迎加入 QQ 群 [549321774](https://jq.qq.com/?_wv=1027&k=5lUanq2)

**想请我喝杯奶茶嘛 (≧∀≦)ゞ**

COT表盘是我作为联合创始人的创业项目，内有很多精品低价原创表盘，跨平台漫游。强大的DIY与分享功能快马加鞭开发中，欢迎使用，手表端应用商店搜索「COT表盘」即可安装。

同时欢迎有兴趣的同学签约设计师，我们有目前业内最高的分成比例，并且无强制指标。开心第一工作第二 ~\(≧▽≦)/~

![](https://i.loli.net/2018/12/05/5c0796f667cf3.png)

## Licence

本项目 **基本上** 在 AGPL-3.0 许可证下开源，**但有额外的条款** ，详情参阅 [LICENSE 文件](https://github.com/ichenhe/wear-gallery/blob/master/LICENSE)。

Wear Gallery project is **basically** open source under the AGPL-3.0 license, **but there are additional terms**. For details, see [LICENSE file](https://github.com/ichenhe/wear-gallery/blob/master/LICENSE).
