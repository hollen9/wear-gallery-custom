# Wear Gallery Custom（腕间图库 Custom）

[繁體中文](README.md) · [简体中文](README.zh-CN.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · [Tiếng Việt](README.vi.md) · [ภาษาไทย](README.th.md) · [Legacy README](README-LEGACY.md)

Hollen9 修改自 [ichenhe/wear-gallery](https://github.com/ichenhe/wear-gallery) 的 fork，2026-12-23 修改。原作者 README 保留在 [README-LEGACY.md](README-LEGACY.md)。

## 为什么 fork

原版在新版 Wear OS 上出现问题：进入 AOD／ambient 模式后背景图片消失、自订文字颜色被强制变白；Android 13（API 33）起媒体权限改为 `READ_MEDIA_IMAGES` 后选图设背景会崩溃；Wear OS 5／Android 14（API 34）起新设备只支持 Watch Face Format 表盘，旧式表盘兼容性受限。本 fork 修正这些问题并大幅提高表盘自订性。

## 新增与修改功能

- **AOD 修复**：保留背景图与各元件颜色；AOD 背景亮度可调（10%–100%）；防烧屏像素位移；含秒显示在 AOD 自动隐藏秒；动态背景支持 GIF／APNG／动态 WebP 播放，AOD 冻结省电可选（默认开启）
- **多元件表盘编辑器**：任意位置拖拽多个元件；时间（时：分／含秒）、日期、月／日、星期、倒数、下一个闹钟、电量、天气、心率、步数、complication 信息；每元件个别颜色、字体、大小、位置、AOD 显示
- **模拟表盘自订**：时／分／秒针个别颜色、粗细（px 填写）、端点形状（圆／方／尖）；秒针与刻度开关；刻度颜色、样式（线条／圆点／数字）、长短粗细、数字字体大小；可叠加信息元件
- **兼容性**：修正媒体权限与选图崩溃；图库扫描 Pictures/WearGallery 与 App 专属目录；Debug 版 `.custom` 包名后缀与原版并存

## 已验证设备

Pixel Watch 2（Android 17／API 37）、Pixel 10（手机配套版安装）。步数／心率／天气取决于 complication 数据来源。

## 授权

Wear Gallery Public License（AGPL-3.0 加额外条款），见 [LICENSE](LICENSE)。
